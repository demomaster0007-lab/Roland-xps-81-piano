package com.example.ui

import android.app.Application
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ArpPattern
import com.example.audio.AudioPadItem
import com.example.audio.ChordInputMode
import com.example.audio.DelayMode
import com.example.audio.EffectsConfig
import com.example.audio.InterfaceMode
import com.example.audio.KeyboardZone
import com.example.audio.MidiEngine
import com.example.audio.MidiEventRecord
import com.example.audio.MusicTheory
import com.example.audio.MusicalScale
import com.example.audio.PadSoundType
import com.example.audio.PerformanceSceneMode
import com.example.audio.PianoLesson
import com.example.audio.PianoRollNote
import com.example.audio.PlayMode
import com.example.audio.PresetCategory
import com.example.audio.ReverbType
import com.example.audio.RhythmPattern
import com.example.audio.SongSection
import com.example.audio.SynthAudioEngine
import com.example.audio.SynthCatalog
import com.example.audio.SynthDesignConfig
import com.example.audio.SynthTone
import com.example.audio.ToneCategory
import com.example.audio.VelocityCurve
import com.example.data.AiComposerRepository
import com.example.data.AiCompositionResult
import com.example.data.MidiMappingEntity
import com.example.data.PadPresetEntity
import com.example.data.PracticeRecordEntity
import com.example.data.RecordingEntity
import com.example.data.SequencerProjectEntity
import com.example.data.SetlistEntryEntity
import com.example.data.SynthPatchEntity
import com.example.data.SynthRepository
import com.example.data.SynthSettings
import com.example.data.UserPresetEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow

enum class AppSection(val label: String, val shortLabel: String) {
    HOME("Home", "HOME"),
    KEYBOARD("Keyboard", "KEYS"),
    INSTRUMENTS("Instruments", "TONES"),
    SYNTH_LAB("Synth Lab", "LAB"),
    SOUND_EDITOR("Effects Rack", "FX"),
    AUDIO_PADS("Audio Pads", "PADS"),
    RHYTHM("Rhythm", "BEAT"),
    ARRANGER("Arranger", "SEQ"),
    SAMPLER("Sampler", "SAMP"),
    ACADEMY("Academy", "LEARN"),
    RECORDING_STUDIO("Studio", "REC"),
    MIDI("MIDI", "MIDI"),
    SOUND_LIBRARY("Library", "LIB"),
    AI_COMPOSER("AI Studio", "AI"),
    DIAGNOSTICS("Diagnostics", "DIAG"),
    SETTINGS("Settings", "SETUP")
}

sealed interface AiComposerUiState {
    data object Idle : AiComposerUiState
    data object Loading : AiComposerUiState
    data class Success(val result: AiCompositionResult) : AiComposerUiState
    data class Error(val message: String) : AiComposerUiState
}

data class SynthUiState(
    val currentSection: AppSection = AppSection.KEYBOARD,
    val primaryTone: SynthTone = SynthCatalog.findById("pno_grand"),
    val secondaryTone: SynthTone = SynthCatalog.findById("str_ensemble"),
    val activeCategory: ToneCategory = ToneCategory.PIANO,
    val presetName: String = "Concert Grand Hall",
    val playMode: PlayMode = PlayMode.SINGLE,
    val sceneMode: PerformanceSceneMode = PerformanceSceneMode.LIVE_STAGE,
    val multiZoneEnabled: Boolean = false,
    val zones: List<KeyboardZone> = SynthCatalog.defaultZones,
    val splitNote: Int = 60,
    val octaveShift: Int = 0,
    val transpose: Int = 0,
    val sustainOn: Boolean = false,
    val chordModeOn: Boolean = false,
    val chordHoldOn: Boolean = false,
    val chordInversion: Int = 0,
    val chordTypeIndex: Int = 0,
    val arpPattern: ArpPattern = ArpPattern.OFF,
    val scaleLock: MusicalScale = MusicalScale.CHROMATIC,
    val scaleRootPc: Int = 0,
    val keyLockEnabled: Boolean = false,
    val immersiveKeyboard: Boolean = false,
    val keyWidthScale: Float = 1.0f,
    val baseVelocity: Float = 0.82f,
    val pitchBend: Float = 0f,
    val modWheel: Float = 0f,
    val aftertouchLevel: Float = 0f,
    val effects: EffectsConfig = EffectsConfig(),
    val synthDesign: SynthDesignConfig = SynthDesignConfig(),
    val activeNotes: Set<Int> = emptySet(),
    val detectedChord: String = "--",
    val detectedScales: List<String> = listOf("Play 3+ distinct notes"),
    val highlightedGuideNotes: Set<Int> = emptySet(),
    val pads: List<AudioPadItem> = SynthCatalog.defaultPads,
    val activePadIndices: Set<Int> = emptySet(),
    val selectedRhythm: RhythmPattern = SynthCatalog.defaultRhythms.first(),
    val songSection: SongSection = SongSection.MAIN_A,
    val swingPct: Int = 0,
    val pianoRollNotes: List<PianoRollNote> = listOf(
        PianoRollNote(1L, 60, 0, 2, 0.85f, 0),
        PianoRollNote(2L, 64, 4, 2, 0.80f, 0),
        PianoRollNote(3L, 67, 8, 2, 0.84f, 0),
        PianoRollNote(4L, 71, 12, 3, 0.78f, 0),
        PianoRollNote(5L, 48, 0, 4, 0.90f, 1),
        PianoRollNote(6L, 43, 8, 4, 0.88f, 1)
    ),
    val isRhythmPlaying: Boolean = false,
    val isRhythmPaused: Boolean = false,
    val syncStart: Boolean = false,
    val autoFill: Boolean = false,
    val autoVariation: Boolean = false,
    val autoAccompanimentOn: Boolean = false,
    val chordInputMode: ChordInputMode = ChordInputMode.ONE_FINGER,
    val lastChordRootMidi: Int = 48,
    val lastChordIntervals: List<Int> = listOf(0, 4, 7),
    val interfaceMode: InterfaceMode = InterfaceMode.PRO_SYNTH,
    val visibleKeysTarget: Int = 0,
    val showControlPanels: Boolean = true,
    val keyboardVolume: Float = 1.0f,
    val drumVolume: Float = 0.90f,
    val bassVolume: Float = 0.85f,
    val accompVolume: Float = 0.72f,
    val currentStep: Int = -1,
    val bpm: Int = 108,
    val timeSignature: String = "4/4",
    val metronomeOn: Boolean = false,
    val isRecording: Boolean = false,
    val recordingElapsedMs: Long = 0L,
    val recordingWithMetronome: Boolean = false,
    val playingRecordingId: Long? = null,
    val isPlaybackPaused: Boolean = false,
    val loopPlayback: Boolean = false,
    val learnTargetKey: String? = null,
    // Sample Workshop
    val customSampleName: String? = null,
    val isMicSampling: Boolean = false,
    val sampleStartTrim: Float = 0.0f,
    val sampleEndTrim: Float = 1.0f,
    val sampleLoopEnabled: Boolean = false,
    val sampleSpeedRatio: Float = 1.0f,
    val sampleRootMidi: Int = 60,
    // Piano Academy Pedagogy
    val activeLesson: PianoLesson? = null,
    val lessonStepIdx: Int = 0,
    val lessonHits: Int = 0,
    val lessonMisses: Int = 0,
    val lessonStartMs: Long = 0L,
    val lessonCompletedBanner: String? = null,
    // Diagnostics & System
    val latencyTestResultMs: Float? = null,
    val sampleIntegrityText: String = "OK (bundled)",
    val lastAutosaveMs: Long = 0L,
    val toastMessage: String? = null,
    val settings: SynthSettings = SynthSettings(),
    val recordingsBytes: Long = 0L,
    val samplesBytes: Long = 0L
)

class SynthViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SynthRepository(application)
    private val aiRepository = AiComposerRepository()
    private val initialSettings = repository.loadSettings()

    val audioEngine = SynthAudioEngine(
        initialSampleRate = initialSettings.sampleRate,
        initialBufferFrames = initialSettings.bufferFrames
    ).apply {
        maxPolyphony = initialSettings.polyphony
    }

    private val _uiState = MutableStateFlow(SynthUiState(settings = initialSettings))
    val uiState: StateFlow<SynthUiState> = _uiState.asStateFlow()

    val userPresets: StateFlow<List<UserPresetEntity>> = repository.presets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recordings: StateFlow<List<RecordingEntity>> = repository.recordings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteToneIds: StateFlow<List<String>> = repository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentToneIds: StateFlow<List<String>> = repository.recentTones
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val midiMappings: StateFlow<List<MidiMappingEntity>> = repository.midiMappings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val padPresets: StateFlow<List<PadPresetEntity>> = repository.padPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val setlistEntries: StateFlow<List<SetlistEntryEntity>> = repository.setlistEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val synthPatches: StateFlow<List<SynthPatchEntity>> = repository.synthPatches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val practiceRecords: StateFlow<List<PracticeRecordEntity>> = repository.practiceRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sequencerProjects: StateFlow<List<SequencerProjectEntity>> = repository.sequencerProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val installedPackIds: StateFlow<List<String>> = repository.installedPacks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _aiState = MutableStateFlow<AiComposerUiState>(AiComposerUiState.Idle)
    val aiState: StateFlow<AiComposerUiState> = _aiState.asStateFlow()

    val midiEngine = MidiEngine(
        context = application,
        onNoteOn = { note, vel, _ -> triggerMidiNoteOn(note, vel, sendOut = false) },
        onNoteOff = { note, _ -> triggerMidiNoteOff(note, sendOut = false) },
        onControlChange = { cc, value -> handleIncomingCc(cc, value) },
        onPitchBend = { norm -> setPitchBend(norm) }
    )

    private var rhythmJob: Job? = null
    private var arpJob: Job? = null
    private var recTimerJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var tapTimes = mutableListOf<Long>()
    private val recentPitchClasses = LinkedHashSet<Int>()
    private val activeArpPool = linkedSetOf<Int>()
    private var heldChordNotes = emptySet<Int>()
    private var arpStepIdx = 0
    private var nextPianoRollId = 100L
    private var recordedMidiEvents = mutableListOf<MidiEventRecord>()
    private var recordStartMs = 0L

    init {
        audioEngine.start()
        audioEngine.updateEffects(_uiState.value.effects)
        audioEngine.updateSynthDesign(_uiState.value.synthDesign)
        audioEngine.keyboardVolume = _uiState.value.keyboardVolume
        audioEngine.drumVolume = _uiState.value.drumVolume
        audioEngine.bassVolume = _uiState.value.bassVolume
        audioEngine.accompVolume = _uiState.value.accompVolume
        refreshStorageStats()
        viewModelScope.launch {
            delay(350)
            repository.seedDefaultFavoritesIfEmpty(favoriteToneIds.value)
            _uiState.update { it.copy(lastAutosaveMs = repository.getLastBackupTimestamp()) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopRhythm()
        stopArp()
        stopRecordingPlayback()
        midiEngine.release()
        audioEngine.stop()
    }

    fun navigateTo(section: AppSection) {
        _uiState.update { it.copy(currentSection = section) }
    }

    fun toggleImmersiveKeyboard() {
        _uiState.update { it.copy(immersiveKeyboard = !it.immersiveKeyboard) }
    }

    fun toggleControlPanels() {
        _uiState.update { it.copy(showControlPanels = !it.showControlPanels) }
    }

    fun setVisibleKeysTarget(keys: Int) {
        _uiState.update { it.copy(visibleKeysTarget = keys.coerceIn(0, 88)) }
    }

    fun setInterfaceMode(mode: InterfaceMode) {
        _uiState.update {
            when (mode) {
                InterfaceMode.FULL_KEYBOARD -> it.copy(
                    interfaceMode = mode,
                    showControlPanels = false,
                    immersiveKeyboard = false
                )
                InterfaceMode.PRO_SYNTH -> it.copy(
                    interfaceMode = mode,
                    showControlPanels = true,
                    immersiveKeyboard = false
                )
                InterfaceMode.INDIAN_ARRANGER -> it.copy(
                    interfaceMode = mode,
                    showControlPanels = true,
                    autoAccompanimentOn = true,
                    immersiveKeyboard = false
                )
            }
        }
    }

    fun setKeyboardVolume(v: Float) {
        val c = v.coerceIn(0f, 1.2f)
        audioEngine.keyboardVolume = c
        _uiState.update { it.copy(keyboardVolume = c) }
    }

    fun setDrumVolume(v: Float) {
        val c = v.coerceIn(0f, 1.2f)
        audioEngine.drumVolume = c
        _uiState.update { it.copy(drumVolume = c) }
    }

    fun setBassVolume(v: Float) {
        val c = v.coerceIn(0f, 1.2f)
        audioEngine.bassVolume = c
        _uiState.update { it.copy(bassVolume = c) }
    }

    fun setAccompVolume(v: Float) {
        val c = v.coerceIn(0f, 1.2f)
        audioEngine.accompVolume = c
        _uiState.update { it.copy(accompVolume = c) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun postToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    // --- TONES & PRESETS ---
    fun selectCategory(cat: ToneCategory) {
        val first = SynthCatalog.tones.firstOrNull { it.category == cat } ?: return
        _uiState.update {
            it.copy(activeCategory = cat, primaryTone = first, presetName = first.name)
        }
        viewModelScope.launch { repository.recordRecentTone(first.id) }
        previewNote(60)
    }

    fun selectPrimaryTone(tone: SynthTone, preview: Boolean = true) {
        audioEngine.useCustomSample = false
        _uiState.update {
            it.copy(
                primaryTone = tone,
                activeCategory = tone.category,
                presetName = tone.name,
                customSampleName = null
            )
        }
        viewModelScope.launch { repository.recordRecentTone(tone.id) }
        if (preview) previewNote(60)
    }

    fun selectSecondaryTone(tone: SynthTone) {
        _uiState.update {
            it.copy(
                secondaryTone = tone,
                playMode = if (it.playMode == PlayMode.SINGLE) PlayMode.DUAL else it.playMode
            )
        }
        postToast("Layer/Split Lower set to ${tone.name}")
    }

    fun toggleFavorite(toneId: String) {
        val isFav = toneId in favoriteToneIds.value
        viewModelScope.launch { repository.toggleFavorite(toneId, isFav) }
    }

    fun previewNote(midi: Int) {
        viewModelScope.launch {
            val st = _uiState.value
            audioEngine.noteOn(midi, 0.8f, st.primaryTone)
            delay(360)
            audioEngine.noteOff(midi, st.primaryTone.id)
        }
    }

    fun loadFactoryPreset(presetId: String) {
        val fp = SynthCatalog.factoryPresets.firstOrNull { it.id == presetId } ?: return
        val pTone = SynthCatalog.findById(fp.primaryToneId)
        val sTone = SynthCatalog.findById(fp.secondaryToneId)
        audioEngine.useCustomSample = false
        audioEngine.updateEffects(fp.effects)
        _uiState.update {
            it.copy(
                primaryTone = pTone,
                secondaryTone = sTone,
                activeCategory = pTone.category,
                presetName = fp.name,
                playMode = fp.playMode,
                splitNote = fp.splitNote,
                octaveShift = fp.octaveShift,
                transpose = fp.transpose,
                effects = fp.effects,
                customSampleName = null
            )
        }
        postToast("Loaded preset: ${fp.name}")
    }

    fun loadUserPreset(preset: UserPresetEntity) {
        val pTone = SynthCatalog.findById(preset.primaryToneId)
        val sTone = SynthCatalog.findById(preset.secondaryToneId)
        val fx = repository.decodeEffects(preset.effectsJson)
        val mode = runCatching { PlayMode.valueOf(preset.playModeName) }.getOrDefault(PlayMode.SINGLE)
        audioEngine.useCustomSample = false
        audioEngine.updateEffects(fx)
        _uiState.update {
            it.copy(
                primaryTone = pTone,
                secondaryTone = sTone,
                activeCategory = pTone.category,
                presetName = preset.name,
                playMode = mode,
                splitNote = preset.splitNote,
                octaveShift = preset.octaveShift,
                transpose = preset.transpose,
                effects = fx
            )
        }
        postToast("Loaded user preset: ${preset.name}")
    }

    fun saveCurrentAsPreset(name: String, category: PresetCategory) {
        val clean = name.trim().ifEmpty { "My Synth Patch" }
        val st = _uiState.value
        viewModelScope.launch {
            repository.savePreset(
                UserPresetEntity(
                    name = clean,
                    categoryName = category.name,
                    primaryToneId = st.primaryTone.id,
                    secondaryToneId = st.secondaryTone.id,
                    playModeName = st.playMode.name,
                    splitNote = st.splitNote,
                    octaveShift = st.octaveShift,
                    transpose = st.transpose,
                    effectsJson = repository.encodeEffects(st.effects)
                )
            )
            _uiState.update { it.copy(presetName = clean) }
            postToast("Saved preset \"$clean\"")
        }
    }

    fun renameUserPreset(id: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch { repository.renamePreset(id, newName.trim()) }
    }

    fun deleteUserPreset(id: Long) {
        viewModelScope.launch { repository.deletePreset(id) }
    }

    // --- SYNTH LAB DESIGN ---
    fun updateSynthDesign(transform: (SynthDesignConfig) -> SynthDesignConfig) {
        val next = transform(_uiState.value.synthDesign)
        audioEngine.updateSynthDesign(next)
        _uiState.update { it.copy(synthDesign = next) }
    }

    fun saveSynthPatch(name: String) {
        val clean = name.trim().ifEmpty { "${_uiState.value.synthDesign.engineMode.shortLabel} Patch" }
        viewModelScope.launch {
            repository.saveSynthPatch(clean, _uiState.value.synthDesign)
            postToast("Saved synth patch \"$clean\"")
        }
    }

    fun loadSynthPatch(patch: SynthPatchEntity) {
        val cfg = repository.decodeSynthDesign(patch.configJson)
        audioEngine.updateSynthDesign(cfg)
        _uiState.update { it.copy(synthDesign = cfg, presetName = patch.name) }
        postToast("Loaded patch: ${patch.name}")
    }

    fun deleteSynthPatch(id: Long) {
        viewModelScope.launch { repository.deleteSynthPatch(id) }
    }

    // --- PERFORMANCE SCENES, ZONES & SETLIST ---
    fun applyPerformanceScene(scene: PerformanceSceneMode) {
        val fx = _uiState.value.effects
        val tunedFx = when (scene) {
            PerformanceSceneMode.LIVE_STAGE -> fx.copy(reverbLevel = 0.28f, reverbType = ReverbType.PLATE, compressor = 0.40f, eqHigh = 0.62f, limiterOn = true)
            PerformanceSceneMode.STUDIO -> fx.copy(reverbLevel = 0.16f, reverbType = ReverbType.ROOM, stereoWidth = 0.90f, compressor = 0.15f, eqLow = 0.5f, eqMid = 0.5f, eqHigh = 0.5f)
            PerformanceSceneMode.PRACTICE -> fx.copy(reverbLevel = 0.18f, delayLevel = 0.0f, distortion = 0.0f, compressor = 0.10f)
            PerformanceSceneMode.WORSHIP -> fx.copy(reverbLevel = 0.72f, reverbType = ReverbType.HALL, delayLevel = 0.28f, delayMode = DelayMode.PING_PONG, chorusLevel = 0.35f)
            PerformanceSceneMode.DJ -> fx.copy(compressor = 0.65f, eqLow = 0.70f, delayLevel = 0.24f, delayMode = DelayMode.MULTI_TAP, limiterOn = true)
            PerformanceSceneMode.BAND -> fx.copy(eqMid = 0.68f, eqHigh = 0.62f, reverbLevel = 0.20f, exciter = 0.35f)
        }
        audioEngine.updateEffects(tunedFx)
        _uiState.update { it.copy(sceneMode = scene, effects = tunedFx) }
        postToast("Scene: ${scene.label}")
    }

    fun toggleMultiZone() {
        _uiState.update { it.copy(multiZoneEnabled = !it.multiZoneEnabled) }
    }

    fun updateZone(zoneId: Int, transform: (KeyboardZone) -> KeyboardZone) {
        _uiState.update { st ->
            st.copy(zones = st.zones.map { if (it.id == zoneId) transform(it) else it })
        }
    }

    fun saveSetlistEntry(title: String, keySignature: String, notes: String) {
        val st = _uiState.value
        val clean = title.trim().ifEmpty { st.presetName }
        viewModelScope.launch {
            repository.saveSetlistEntry(
                SetlistEntryEntity(
                    title = clean,
                    presetId = "",
                    toneId = st.primaryTone.id,
                    bpm = st.bpm,
                    keySignature = keySignature.ifBlank { "C Major" },
                    sceneMode = st.sceneMode.name,
                    notes = notes.trim(),
                    sortOrder = setlistEntries.value.size
                )
            )
            postToast("Added \"$clean\" to Setlist")
        }
    }

    fun loadSetlistEntry(entry: SetlistEntryEntity) {
        val tone = SynthCatalog.findById(entry.toneId)
        val scene = runCatching { PerformanceSceneMode.valueOf(entry.sceneMode) }
            .getOrDefault(PerformanceSceneMode.LIVE_STAGE)
        selectPrimaryTone(tone, preview = false)
        setBpm(entry.bpm)
        applyPerformanceScene(scene)
        postToast("Setlist loaded: ${entry.title}")
    }

    fun deleteSetlistEntry(id: Long) {
        viewModelScope.launch { repository.deleteSetlistEntry(id) }
    }

    // --- PERFORMANCE CONTROLS ---
    fun setPlayMode(mode: PlayMode) = _uiState.update { it.copy(playMode = mode) }
    fun setSplitNote(midi: Int) = _uiState.update { it.copy(splitNote = midi.coerceIn(36, 84)) }
    fun shiftOctave(delta: Int) = _uiState.update { it.copy(octaveShift = (it.octaveShift + delta).coerceIn(-3, 3)) }
    fun setTranspose(delta: Int) = _uiState.update { it.copy(transpose = (it.transpose + delta).coerceIn(-12, 12)) }
    fun setKeyWidthScale(scale: Float) = _uiState.update { it.copy(keyWidthScale = scale.coerceIn(0.72f, 1.55f)) }
    fun setBaseVelocity(v: Float) = _uiState.update { it.copy(baseVelocity = v.coerceIn(0.15f, 1f)) }

    fun toggleSustain() {
        val next = !_uiState.value.sustainOn
        audioEngine.setSustain(next)
        _uiState.update { it.copy(sustainOn = next) }
    }

    fun toggleChordMode() = _uiState.update { it.copy(chordModeOn = !it.chordModeOn) }
    fun toggleChordHold() {
        val next = !_uiState.value.chordHoldOn
        if (!next && heldChordNotes.isNotEmpty()) {
            heldChordNotes.forEach { triggerMidiNoteOff(it, sendOut = true) }
            heldChordNotes = emptySet()
        }
        _uiState.update { it.copy(chordHoldOn = next) }
    }
    fun setChordInversion(inv: Int) = _uiState.update { it.copy(chordInversion = inv.coerceIn(0, 3)) }
    fun setChordType(idx: Int) = _uiState.update {
        it.copy(chordTypeIndex = idx.coerceIn(0, MusicTheory.libraryChords.lastIndex))
    }

    fun setScaleLock(scale: MusicalScale) = _uiState.update { it.copy(scaleLock = scale) }
    fun setScaleRoot(pc: Int) = _uiState.update { it.copy(scaleRootPc = ((pc % 12) + 12) % 12) }
    fun toggleKeyLock() = _uiState.update { it.copy(keyLockEnabled = !it.keyLockEnabled) }

    fun setArpPattern(pattern: ArpPattern) {
        _uiState.update { it.copy(arpPattern = pattern) }
        if (pattern == ArpPattern.OFF) stopArp() else ensureArpRunning()
    }

    fun setPitchBend(normalized: Float) {
        val n = normalized.coerceIn(-1f, 1f)
        audioEngine.setPitchBend(n * 2f)
        _uiState.update { it.copy(pitchBend = n) }
    }

    fun setModWheel(value: Float) {
        val v = value.coerceIn(0f, 1f)
        audioEngine.setModWheel(v)
        _uiState.update { it.copy(modWheel = v) }
    }

    fun setAftertouch(value: Float) {
        val v = value.coerceIn(0f, 1f)
        audioEngine.setAftertouch(v)
        _uiState.update { it.copy(aftertouchLevel = v) }
    }

    fun updateEffects(transform: (EffectsConfig) -> EffectsConfig) {
        val updated = transform(_uiState.value.effects)
        audioEngine.updateEffects(updated)
        _uiState.update { it.copy(effects = updated) }
    }

    fun applyFxPreset(name: String) {
        val fx = when (name) {
            "Dry Studio" -> EffectsConfig(reverbLevel = 0.08f, delayLevel = 0.0f, chorusLevel = 0.0f, distortion = 0.0f, compressor = 0.15f)
            "Lush Hall" -> EffectsConfig(reverbLevel = 0.72f, reverbType = ReverbType.CONVOLUTION, delayLevel = 0.22f, delayMode = DelayMode.PING_PONG, chorusLevel = 0.28f)
            "Lo-Fi Tape" -> EffectsConfig(lofiWear = 0.65f, bitCrusher = 0.28f, delayLevel = 0.24f, delayMode = DelayMode.TAPE, cutoff = 0.56f, eqHigh = 0.35f)
            "Arena Lead" -> EffectsConfig(distortion = 0.35f, cabinetSim = 0.45f, exciter = 0.50f, delayLevel = 0.30f, delayMode = DelayMode.PING_PONG, compressor = 0.55f)
            "Funk Wah" -> EffectsConfig(autoWah = 0.62f, transientPunch = 0.55f, compressor = 0.45f, eqMid = 0.68f)
            else -> EffectsConfig()
        }
        audioEngine.updateEffects(fx)
        _uiState.update { it.copy(effects = fx) }
        postToast("FX Preset: $name")
    }

    fun panicAllNotes() {
        audioEngine.panic()
        activeArpPool.clear()
        heldChordNotes = emptySet()
        _uiState.update {
            it.copy(activeNotes = emptySet(), activePadIndices = emptySet(), detectedChord = "--")
        }
        postToast("All voices silenced")
    }

    // --- KEYBOARD NOTE TRIGGERING ---
    fun onKeyPressed(rawMidiNote: Int, touchVelocity: Float = _uiState.value.baseVelocity) {
        val st = _uiState.value
        val curvedVel = applyVelocityCurve(touchVelocity, st.settings.velocityCurve)
        var target = rawMidiNote + st.octaveShift * 12 + st.transpose
        if (st.keyLockEnabled && st.scaleLock != MusicalScale.CHROMATIC) {
            target = MusicTheory.snapToScale(target, st.scaleRootPc, st.scaleLock)
        }
        target = target.coerceIn(21, 108)

        val notesToPlay = if (st.chordModeOn) {
            val chord = MusicTheory.libraryChords[st.chordTypeIndex]
            val rawChord = chord.intervals.map { (target + it).coerceIn(21, 108) }
            MusicTheory.applyInversion(rawChord, st.chordInversion)
        } else {
            listOf(target)
        }

        if (st.chordHoldOn && st.chordModeOn) {
            heldChordNotes.forEach { triggerMidiNoteOff(it, sendOut = true) }
            heldChordNotes = notesToPlay.toSet()
        }

        if (st.arpPattern != ArpPattern.OFF) {
            activeArpPool.addAll(notesToPlay)
            ensureArpRunning()
        } else {
            notesToPlay.forEach { n -> triggerMidiNoteOn(n, curvedVel, sendOut = true) }
        }

        if (st.activeLesson != null) {
            evaluateLessonNote(target)
        }

        // Sync Start: trigger rhythm automatically on first key press
        if (st.syncStart && !st.isRhythmPlaying) {
            startRhythm()
        }

        _uiState.update {
            val merged = it.activeNotes + rawMidiNote
            recentPitchClasses.add(((target % 12) + 12) % 12)
            while (recentPitchClasses.size > 7) {
                recentPitchClasses.iterator().let { iter -> iter.next(); iter.remove() }
            }
            val updateChordRoot = it.autoAccompanimentOn && (
                it.chordInputMode == ChordInputMode.ONE_FINGER || target < it.splitNote || merged.size >= 2
                )
            val newRoot = if (updateChordRoot) 36 + (((target % 12) + 12) % 12) else it.lastChordRootMidi
            val pcs = merged.map { m -> ((m % 12) + 12) % 12 }.toSet()
            val rootPc = newRoot % 12
            val newIntervals = if (it.chordInputMode == ChordInputMode.FINGERED && pcs.size >= 2) {
                when {
                    ((rootPc + 3) % 12) in pcs -> listOf(0, 3, 7)
                    ((rootPc + 10) % 12) in pcs -> listOf(0, 4, 7, 10)
                    else -> listOf(0, 4, 7)
                }
            } else {
                listOf(0, 4, 7)
            }
            it.copy(
                activeNotes = merged,
                detectedChord = MusicTheory.detectChord(notesToPlay.toSet() + it.activeNotes),
                detectedScales = MusicTheory.detectScaleCandidates(recentPitchClasses),
                lastChordRootMidi = newRoot,
                lastChordIntervals = if (updateChordRoot) newIntervals else it.lastChordIntervals
            )
        }
    }

    fun onKeyReleased(rawMidiNote: Int) {
        val st = _uiState.value
        var target = rawMidiNote + st.octaveShift * 12 + st.transpose
        if (st.keyLockEnabled && st.scaleLock != MusicalScale.CHROMATIC) {
            target = MusicTheory.snapToScale(target, st.scaleRootPc, st.scaleLock)
        }
        target = target.coerceIn(21, 108)
        val notesToStop = if (st.chordModeOn) {
            val chord = MusicTheory.libraryChords[st.chordTypeIndex]
            MusicTheory.applyInversion(chord.intervals.map { (target + it).coerceIn(21, 108) }, st.chordInversion)
        } else {
            listOf(target)
        }

        if (st.chordHoldOn && st.chordModeOn) {
            // Keep chord ringing until next press or hold turned off
        } else if (st.arpPattern != ArpPattern.OFF) {
            activeArpPool.removeAll(notesToStop.toSet())
        } else {
            notesToStop.forEach { n -> triggerMidiNoteOff(n, sendOut = true) }
        }

        _uiState.update {
            val remaining = it.activeNotes - rawMidiNote
            it.copy(activeNotes = remaining, detectedChord = MusicTheory.detectChord(remaining))
        }
    }

    private fun triggerMidiNoteOn(midiNote: Int, velocity: Float, sendOut: Boolean) {
        val st = _uiState.value
        if (st.multiZoneEnabled) {
            var matched = false
            st.zones.forEach { z ->
                if (z.enabled && midiNote in z.startMidi..z.endMidi) {
                    val zoneTone = SynthCatalog.findById(z.toneId)
                    audioEngine.noteOn(
                        midiNote = (midiNote + z.transpose).coerceIn(21, 108),
                        velocity = velocity,
                        tone = zoneTone,
                        gainMultiplier = z.volume
                    )
                    matched = true
                }
            }
            if (!matched) audioEngine.noteOn(midiNote, velocity, st.primaryTone)
        } else {
            when (st.playMode) {
                PlayMode.SINGLE -> audioEngine.noteOn(midiNote, velocity, st.primaryTone)
                PlayMode.DUAL, PlayMode.LAYER -> {
                    audioEngine.noteOn(midiNote, velocity * 0.85f, st.primaryTone)
                    audioEngine.noteOn(midiNote, velocity * 0.68f, st.secondaryTone)
                }
                PlayMode.SPLIT -> {
                    if (midiNote < st.splitNote) {
                        audioEngine.noteOn(midiNote, velocity, st.secondaryTone)
                    } else {
                        audioEngine.noteOn(midiNote, velocity, st.primaryTone)
                    }
                }
            }
        }
        if (sendOut) midiEngine.sendNoteOn(midiNote, (velocity * 127).toInt().coerceIn(1, 127))
        if (st.isRecording) {
            recordedMidiEvents.add(
                MidiEventRecord(
                    timestampMs = System.currentTimeMillis() - recordStartMs,
                    type = 0x90,
                    data1 = midiNote,
                    data2 = (velocity * 127).toInt().coerceIn(1, 127)
                )
            )
        }
    }

    private fun triggerMidiNoteOff(midiNote: Int, sendOut: Boolean) {
        audioEngine.noteOff(midiNote)
        if (sendOut) midiEngine.sendNoteOff(midiNote)
        if (_uiState.value.isRecording) {
            recordedMidiEvents.add(
                MidiEventRecord(
                    timestampMs = System.currentTimeMillis() - recordStartMs,
                    type = 0x80,
                    data1 = midiNote,
                    data2 = 0
                )
            )
        }
    }

    private fun applyVelocityCurve(raw: Float, curve: VelocityCurve): Float {
        val v = raw.coerceIn(0.1f, 1f)
        return when (curve) {
            VelocityCurve.SOFT -> v.pow(0.65f)
            VelocityCurve.MEDIUM -> v
            VelocityCurve.HARD -> v.pow(1.45f)
            VelocityCurve.FIXED -> 0.86f
        }
    }

    private fun ensureArpRunning() {
        if (arpJob?.isActive == true) return
        arpJob = viewModelScope.launch {
            while (isActive && _uiState.value.arpPattern != ArpPattern.OFF) {
                val st = _uiState.value
                val pool = activeArpPool.toList().sorted()
                if (pool.isNotEmpty()) {
                    val note = when (st.arpPattern) {
                        ArpPattern.UP -> pool[arpStepIdx % pool.size]
                        ArpPattern.DOWN -> pool.reversed()[arpStepIdx % pool.size]
                        ArpPattern.UP_DOWN -> {
                            val seq = if (pool.size <= 1) pool else pool + pool.drop(1).dropLast(1).reversed()
                            seq[arpStepIdx % seq.size]
                        }
                        ArpPattern.RANDOM -> pool.random()
                        ArpPattern.OFF -> pool.first()
                    }
                    arpStepIdx++
                    triggerMidiNoteOn(note, st.baseVelocity * 0.88f, sendOut = true)
                    val stepMs = (60_000L / (st.bpm.coerceIn(40, 240) * 2L))
                    delay((stepMs * 0.72f).toLong().coerceAtLeast(40))
                    triggerMidiNoteOff(note, sendOut = true)
                    delay((stepMs * 0.28f).toLong().coerceAtLeast(20))
                } else {
                    delay(40)
                }
            }
        }
    }

    private fun stopArp() {
        arpJob?.cancel()
        arpJob = null
        activeArpPool.clear()
    }

    // --- AUDIO PADS ---
    fun triggerPad(index: Int) {
        val pad = _uiState.value.pads.getOrNull(index) ?: return
        audioEngine.triggerPad(pad)
        if (pad.isLoop) {
            _uiState.update {
                val next = if (index in it.activePadIndices) it.activePadIndices - index else it.activePadIndices + index
                it.copy(activePadIndices = next)
            }
        } else {
            _uiState.update { it.copy(activePadIndices = it.activePadIndices + index) }
            viewModelScope.launch {
                delay(150)
                _uiState.update { it.copy(activePadIndices = it.activePadIndices - index) }
            }
        }
    }

    fun updatePad(index: Int, transform: (AudioPadItem) -> AudioPadItem) {
        _uiState.update { st ->
            val updated = st.pads.toMutableList()
            if (index in updated.indices) updated[index] = transform(updated[index])
            st.copy(pads = updated)
        }
    }

    fun savePadPreset(name: String) {
        val clean = name.trim().ifEmpty { "Custom Pad Kit" }
        viewModelScope.launch {
            repository.savePadPreset(clean, _uiState.value.pads)
            postToast("Saved pad preset \"$clean\"")
        }
    }

    fun loadPadPreset(preset: PadPresetEntity) {
        val parsed = repository.parsePadPreset(preset.padsJson)
        _uiState.update { it.copy(pads = parsed, activePadIndices = emptySet()) }
        postToast("Loaded pads: ${preset.name}")
    }

    fun deletePadPreset(id: Long) {
        viewModelScope.launch { repository.deletePadPreset(id) }
    }

    // --- RHYTHM, ARRANGER & PIANO ROLL ---
    fun selectRhythm(pattern: RhythmPattern) {
        _uiState.update {
            it.copy(selectedRhythm = pattern, bpm = pattern.bpm, timeSignature = pattern.timeSignature)
        }
    }

    fun setSongSection(section: SongSection) {
        _uiState.update { it.copy(songSection = section) }
        postToast("Section: ${section.label}")
    }

    fun setSwing(pct: Int) {
        _uiState.update { it.copy(swingPct = pct.coerceIn(0, 65)) }
    }

    fun toggleDrumMute(trackIndex: Int) {
        _uiState.update { st ->
            val rows = st.selectedRhythm.tracks.mapIndexed { idx, row ->
                if (idx == trackIndex) row.copy(muted = !row.muted) else row
            }
            st.copy(selectedRhythm = st.selectedRhythm.copy(tracks = rows))
        }
    }

    fun toggleDrumSolo(trackIndex: Int) {
        _uiState.update { st ->
            val rows = st.selectedRhythm.tracks.mapIndexed { idx, row ->
                if (idx == trackIndex) row.copy(solo = !row.solo) else row
            }
            st.copy(selectedRhythm = st.selectedRhythm.copy(tracks = rows))
        }
    }

    fun toggleRhythmStep(trackIndex: Int, stepIndex: Int) {
        _uiState.update { st ->
            val rows = st.selectedRhythm.tracks.toMutableList()
            if (trackIndex in rows.indices) {
                val steps = rows[trackIndex].steps.toMutableList()
                if (stepIndex in steps.indices) steps[stepIndex] = !steps[stepIndex]
                rows[trackIndex] = rows[trackIndex].copy(steps = steps)
            }
            st.copy(selectedRhythm = st.selectedRhythm.copy(tracks = rows))
        }
    }

    fun togglePianoRollNote(midi: Int, step: Int) {
        _uiState.update { st ->
            val existing = st.pianoRollNotes.firstOrNull { it.midi == midi && it.startStep == step }
            val next = if (existing != null) {
                st.pianoRollNotes.filterNot { it.id == existing.id }
            } else {
                st.pianoRollNotes + PianoRollNote(
                    id = nextPianoRollId++,
                    midi = midi,
                    startStep = step,
                    lengthSteps = 1,
                    velocity = st.baseVelocity,
                    trackIndex = if (midi < 54) 1 else 0
                )
            }
            st.copy(pianoRollNotes = next)
        }
    }

    fun generateBasslineForArranger() {
        val st = _uiState.value
        val rootMidi = 36 + st.scaleRootPc
        val generated = MusicTheory.generateBassline(rootMidi, st.scaleLock, 16)
        _uiState.update { current ->
            val melodic = current.pianoRollNotes.filter { it.trackIndex != 1 }
            current.copy(pianoRollNotes = melodic + generated)
        }
        postToast("Generated bassline in ${MusicTheory.pitchClassName(st.scaleRootPc)}")
    }

    fun clearPianoRoll() {
        _uiState.update { it.copy(pianoRollNotes = emptyList()) }
    }

    fun saveSequencerProject(name: String, folder: String = "Stage") {
        val st = _uiState.value
        val clean = name.trim().ifEmpty { "${st.selectedRhythm.name} Proj" }
        val json = JSONObject().apply {
            put("bpm", st.bpm)
            put("timeSignature", st.timeSignature)
            put("swingPct", st.swingPct)
            put("rhythmId", st.selectedRhythm.id)
            put("toneId", st.primaryTone.id)
            put("notesCount", st.pianoRollNotes.size)
        }.toString()
        viewModelScope.launch {
            repository.saveSequencerProject(
                SequencerProjectEntity(
                    name = clean,
                    bpm = st.bpm,
                    timeSignature = st.timeSignature,
                    folder = folder,
                    dataJson = json
                )
            )
            repository.saveCrashRecoverySnapshot(json)
            _uiState.update { it.copy(lastAutosaveMs = System.currentTimeMillis()) }
            postToast("Saved project \"$clean\"")
        }
    }

    fun deleteSequencerProject(id: Long) {
        viewModelScope.launch { repository.deleteSequencerProject(id) }
    }

    fun setBpm(bpm: Int) {
        _uiState.update { it.copy(bpm = bpm.coerceIn(40, 220)) }
    }

    fun tapTempo() {
        val now = System.currentTimeMillis()
        tapTimes.removeAll { now - it > 2500 }
        tapTimes.add(now)
        if (tapTimes.size >= 2) {
            val diffs = tapTimes.zipWithNext { a, b -> b - a }
            val avgMs = diffs.average()
            if (avgMs > 200) setBpm((60_000.0 / avgMs).toInt())
        }
    }

    fun setTimeSignature(sig: String) = _uiState.update { it.copy(timeSignature = sig) }
    fun toggleMetronome() = _uiState.update { it.copy(metronomeOn = !it.metronomeOn) }

    fun pauseOrResumeRhythm() {
        val st = _uiState.value
        if (!st.isRhythmPlaying) return
        _uiState.update { it.copy(isRhythmPaused = !it.isRhythmPaused) }
    }

    fun toggleSyncStart() = _uiState.update { it.copy(syncStart = !it.syncStart) }
    fun toggleAutoFill() = _uiState.update { it.copy(autoFill = !it.autoFill) }
    fun toggleAutoVariation() = _uiState.update { it.copy(autoVariation = !it.autoVariation) }
    fun toggleAutoAccompaniment() = _uiState.update { it.copy(autoAccompanimentOn = !it.autoAccompanimentOn) }
    fun setChordInputMode(mode: ChordInputMode) = _uiState.update { it.copy(chordInputMode = mode) }

    fun toggleRhythmPlayback() {
        if (_uiState.value.isRhythmPlaying) stopRhythm() else startRhythm()
    }

    fun startRhythm() {
        if (rhythmJob?.isActive == true) return
        _uiState.update { it.copy(isRhythmPlaying = true, isRhythmPaused = false, currentStep = 0) }
        rhythmJob = viewModelScope.launch {
            var step = 0
            var barCount = 0
            val bassTone = SynthCatalog.findById("oth_bass")
            val padTone = SynthCatalog.findById("syn_pad")
            while (isActive && _uiState.value.isRhythmPlaying) {
                val st = _uiState.value
                if (st.isRhythmPaused) {
                    delay(60L)
                    continue
                }
                val totalSteps = when (st.timeSignature) {
                    "3/4" -> 12
                    "6/8" -> 12
                    "7/8" -> 14
                    else -> 16
                }
                val sIdx = step % totalSteps
                if (sIdx == 0 && step > 0) {
                    barCount++
                    if (st.autoVariation && barCount % 4 == 0) {
                        val nextSec = when (st.songSection) {
                            SongSection.MAIN_A -> SongSection.MAIN_B
                            SongSection.MAIN_B -> SongSection.MAIN_C
                            SongSection.MAIN_C -> SongSection.MAIN_D
                            else -> SongSection.MAIN_A
                        }
                        _uiState.update { it.copy(songSection = nextSec) }
                    }
                }
                val liveSt = _uiState.value
                _uiState.update { it.copy(currentStep = sIdx) }
                val anySolo = liveSt.selectedRhythm.tracks.any { it.solo }
                val inAutoFill = liveSt.autoFill && (barCount % 4 == 3) && (sIdx >= totalSteps - 4)

                liveSt.selectedRhythm.tracks.forEachIndexed { tIdx, row ->
                    val audible = if (anySolo) row.solo else !row.muted
                    val baseOn = sIdx < row.steps.size && row.steps[sIdx]
                    val sectionHit = if (inAutoFill) {
                        (tIdx == 1 || tIdx == 2) || baseOn
                    } else {
                        when (liveSt.songSection) {
                            SongSection.INTRO -> tIdx == 3 || sIdx == 0
                            SongSection.BREAK -> sIdx == 0 || sIdx == totalSteps / 2
                            SongSection.FILL -> (sIdx >= totalSteps - 4 && (tIdx == 1 || tIdx == 2)) || baseOn
                            SongSection.ENDING -> sIdx == 0
                            SongSection.MAIN_A -> baseOn
                            SongSection.MAIN_B -> baseOn || (tIdx == 3 && sIdx % 2 == 1)
                            SongSection.MAIN_C -> baseOn || (tIdx == 2 && (sIdx == 4 || sIdx == 12)) || (tIdx == 3 && sIdx % 2 == 0)
                            SongSection.MAIN_D -> baseOn || (tIdx == 1 && sIdx >= totalSteps - 2) || (tIdx == 2 && sIdx % 4 == 2) || (tIdx == 3)
                        }
                    }
                    if (audible && sectionHit) {
                        audioEngine.triggerDrum(row.soundType, volume = 0.85f, fxSend = 0.16f)
                    }
                }

                // Auto Bass & Chord Accompaniment (independent bass & accomp channel volumes)
                if (liveSt.autoAccompanimentOn && liveSt.songSection != SongSection.BREAK) {
                    val root = liveSt.lastChordRootMidi
                    if (sIdx == 0 || sIdx == 6 || sIdx == 8 || sIdx == 12) {
                        val bMidi = if (sIdx == 6 || sIdx == 12) (root + 7).coerceIn(28, 60) else root.coerceIn(28, 55)
                        audioEngine.noteOn(bMidi, 0.82f, bassTone, gainMultiplier = liveSt.bassVolume, isKeyboardVoice = false)
                        launch {
                            delay(200)
                            audioEngine.noteOff(bMidi, bassTone.id)
                        }
                    }
                    val chordBeat = when (liveSt.songSection) {
                        SongSection.MAIN_B, SongSection.MAIN_C, SongSection.MAIN_D -> (sIdx == 0 || sIdx == 4 || sIdx == 8 || sIdx == 12 || sIdx == 14)
                        SongSection.ENDING -> sIdx == 0
                        else -> (sIdx == 0 || sIdx == 8)
                    }
                    if (chordBeat && liveSt.accompVolume > 0.02f) {
                        val chordBase = (root + 12).coerceIn(48, 72)
                        val chordNotes = liveSt.lastChordIntervals.map { (chordBase + it).coerceIn(36, 84) }
                        chordNotes.forEach { cn ->
                            audioEngine.noteOn(cn, 0.52f, padTone, gainMultiplier = liveSt.accompVolume * 0.42f, isKeyboardVoice = false)
                        }
                        launch {
                            delay(if (liveSt.songSection == SongSection.ENDING) 700L else 280L)
                            chordNotes.forEach { cn -> audioEngine.noteOff(cn, padTone.id) }
                        }
                    }
                }

                // Play piano roll notes matching this step
                liveSt.pianoRollNotes.filter { it.startStep == sIdx }.forEach { pr ->
                    val tone = if (pr.trackIndex == 1) bassTone else liveSt.primaryTone
                    val gMul = if (pr.trackIndex == 1) liveSt.bassVolume else liveSt.accompVolume
                    audioEngine.noteOn(pr.midi, pr.velocity * 0.72f, tone, gainMultiplier = gMul, isKeyboardVoice = false)
                    launch {
                        delay(160)
                        audioEngine.noteOff(pr.midi, tone.id)
                    }
                }

                if (liveSt.metronomeOn && sIdx % 4 == 0) {
                    audioEngine.triggerMetronome(accent = sIdx == 0)
                }

                val baseStepMs = (60_000f / (liveSt.bpm.coerceIn(40, 220) * 4f))
                val swingFactor = liveSt.swingPct / 100f * 0.45f
                val stepMs = (if (sIdx % 2 == 0) baseStepMs * (1f + swingFactor) else baseStepMs * (1f - swingFactor))
                    .toLong().coerceAtLeast(45L)
                delay(stepMs)
                step++
            }
        }
    }

    fun stopRhythm() {
        rhythmJob?.cancel()
        rhythmJob = null
        _uiState.update { it.copy(isRhythmPlaying = false, isRhythmPaused = false, currentStep = -1) }
    }

    // --- PIANO ACADEMY PEDAGOGY ---
    fun startLesson(lesson: PianoLesson) {
        _uiState.update {
            it.copy(
                activeLesson = lesson,
                lessonStepIdx = 0,
                lessonHits = 0,
                lessonMisses = 0,
                lessonStartMs = System.currentTimeMillis(),
                lessonCompletedBanner = null,
                highlightedGuideNotes = setOf(lesson.targetNotes.first())
            )
        }
        postToast("Started: ${lesson.title}")
    }

    fun stopLesson() {
        _uiState.update {
            it.copy(activeLesson = null, highlightedGuideNotes = emptySet(), lessonCompletedBanner = null)
        }
    }

    private fun evaluateLessonNote(midiNote: Int) {
        val st = _uiState.value
        val lesson = st.activeLesson ?: return
        val expected = lesson.targetNotes.getOrNull(st.lessonStepIdx) ?: return
        val hit = (midiNote == expected) || ((midiNote % 12) == (expected % 12))
        if (hit) {
            val nextIdx = st.lessonStepIdx + 1
            val hits = st.lessonHits + 1
            if (nextIdx >= lesson.targetNotes.size) {
                val total = (hits + st.lessonMisses).coerceAtLeast(1)
                val acc = ((hits * 100f) / total).toInt().coerceIn(0, 100)
                val durSec = ((System.currentTimeMillis() - st.lessonStartMs) / 1000L).toInt().coerceAtLeast(1)
                viewModelScope.launch {
                    repository.savePracticeRecord(
                        PracticeRecordEntity(
                            lessonId = lesson.id,
                            title = lesson.title,
                            scorePct = acc,
                            accuracyPct = acc,
                            durationSec = durSec
                        )
                    )
                }
                _uiState.update {
                    it.copy(
                        activeLesson = null,
                        highlightedGuideNotes = emptySet(),
                        lessonCompletedBanner = "${lesson.title} Complete! Accuracy: $acc% (${durSec}s)"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        lessonStepIdx = nextIdx,
                        lessonHits = hits,
                        highlightedGuideNotes = setOf(lesson.targetNotes[nextIdx])
                    )
                }
            }
        } else {
            _uiState.update { it.copy(lessonMisses = it.lessonMisses + 1) }
        }
    }

    // --- SAMPLE WORKSHOP ---
    fun setMicSampling(active: Boolean) {
        _uiState.update { it.copy(isMicSampling = active) }
    }

    fun setRawMicSample(samples: FloatArray, sr: Int) {
        audioEngine.loadRawFloatSample(samples, sr, _uiState.value.sampleRootMidi)
        _uiState.update {
            it.copy(
                customSampleName = "Mic Sample (${samples.size / sr.coerceAtLeast(1)}s)",
                presetName = "Mic Sampler",
                sampleStartTrim = 0f,
                sampleEndTrim = 1f,
                isMicSampling = false
            )
        }
        postToast("Captured mic sample onto keybed!")
    }

    fun setSampleTrimRange(start: Float, end: Float) {
        _uiState.update {
            it.copy(
                sampleStartTrim = start.coerceIn(0f, 0.85f),
                sampleEndTrim = end.coerceIn((start + 0.1f).coerceAtMost(1f), 1f)
            )
        }
    }

    fun applySampleTrim() {
        val st = _uiState.value
        if (audioEngine.trimCustomSample(st.sampleStartTrim, st.sampleEndTrim)) {
            _uiState.update { it.copy(sampleStartTrim = 0f, sampleEndTrim = 1f) }
            postToast("Sample trimmed")
        }
    }

    fun normalizeSample() {
        if (audioEngine.normalizeCustomSample()) postToast("Sample normalized to 96%")
    }

    fun fadeSample() {
        if (audioEngine.applyFadeCustomSample()) postToast("Applied Fade In/Out")
    }

    fun reverseSample() {
        if (audioEngine.reverseCustomSample()) postToast("Sample reversed")
    }

    fun toggleSampleLoop() {
        val next = !_uiState.value.sampleLoopEnabled
        audioEngine.customLoopEnabled = next
        _uiState.update { it.copy(sampleLoopEnabled = next) }
    }

    fun setSampleSpeed(speed: Float) {
        val s = speed.coerceIn(0.5f, 2.0f)
        audioEngine.customSpeedRatio = s
        _uiState.update { it.copy(sampleSpeedRatio = s) }
    }

    fun setSampleRootMidi(midi: Int) {
        val m = midi.coerceIn(36, 84)
        audioEngine.customSampleRootMidi = m
        _uiState.update { it.copy(sampleRootMidi = m) }
    }

    // --- RECORDING STUDIO ---
    fun toggleRecordWithMetronome() {
        _uiState.update { it.copy(recordingWithMetronome = !it.recordingWithMetronome) }
    }

    fun toggleRecording() {
        if (_uiState.value.isRecording) stopRecording() else startRecording()
    }

    private fun startRecording() {
        stopRecordingPlayback()
        recordedMidiEvents = mutableListOf()
        recordStartMs = System.currentTimeMillis()
        audioEngine.startAudioRecording()
        if (_uiState.value.recordingWithMetronome && !_uiState.value.metronomeOn) {
            _uiState.update { it.copy(metronomeOn = true) }
            if (!_uiState.value.isRhythmPlaying) startRhythm()
        }
        _uiState.update { it.copy(isRecording = true, recordingElapsedMs = 0L) }
        recTimerJob = viewModelScope.launch {
            while (isActive && _uiState.value.isRecording) {
                delay(120)
                _uiState.update { it.copy(recordingElapsedMs = System.currentTimeMillis() - recordStartMs) }
            }
        }
    }

    private fun stopRecording() {
        recTimerJob?.cancel()
        recTimerJob = null
        val st = _uiState.value
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val title = "${st.primaryTone.name} Take"
        val wavFile = File(repository.recordingsDir, "rec_$ts.wav")
        val midFile = File(repository.recordingsDir, "rec_$ts.mid")
        val eventsSnapshot = recordedMidiEvents.toList()
        _uiState.update { it.copy(isRecording = false, recordingElapsedMs = 0L) }

        viewModelScope.launch {
            val durMs = withContext(Dispatchers.IO) {
                val ms = audioEngine.stopAudioRecordingToWav(wavFile)
                midiEngine.exportStandardMidiFile(eventsSnapshot, st.bpm, midFile)
                ms
            }
            val tracks = buildString {
                append(st.primaryTone.name)
                if (st.playMode != PlayMode.SINGLE) append(" + ${st.secondaryTone.name}")
                if (st.isRhythmPlaying) append(" + Rhythm")
            }
            repository.saveRecording(
                RecordingEntity(
                    title = title,
                    durationMs = durMs.coerceAtLeast(100),
                    bpm = st.bpm,
                    toneName = st.primaryTone.name,
                    wavPath = wavFile.absolutePath,
                    midiPath = midFile.absolutePath,
                    eventCount = eventsSnapshot.size,
                    tracksSummary = tracks
                )
            )
            refreshStorageStats()
            postToast("Saved \"$title\" (WAV + MIDI)")
        }
    }

    fun playOrPauseRecording(rec: RecordingEntity) {
        val current = _uiState.value.playingRecordingId
        if (current == rec.id && mediaPlayer != null) {
            val mp = mediaPlayer!!
            if (mp.isPlaying) {
                mp.pause()
                _uiState.update { it.copy(isPlaybackPaused = true) }
            } else {
                mp.start()
                _uiState.update { it.copy(isPlaybackPaused = false) }
            }
            return
        }
        stopRecordingPlayback()
        try {
            val mp = MediaPlayer().apply {
                setDataSource(rec.wavPath)
                isLooping = _uiState.value.loopPlayback
                setOnCompletionListener {
                    if (!it.isLooping) stopRecordingPlayback()
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            _uiState.update { it.copy(playingRecordingId = rec.id, isPlaybackPaused = false) }
        } catch (e: Exception) {
            postToast("Playback error: ${e.localizedMessage}")
        }
    }

    fun stopRecordingPlayback() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _uiState.update { it.copy(playingRecordingId = null, isPlaybackPaused = false) }
    }

    fun toggleLoopPlayback() {
        val next = !_uiState.value.loopPlayback
        mediaPlayer?.isLooping = next
        _uiState.update { it.copy(loopPlayback = next) }
    }

    fun renameRecording(id: Long, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch { repository.renameRecording(id, newTitle.trim()) }
    }

    fun deleteRecording(rec: RecordingEntity) {
        if (_uiState.value.playingRecordingId == rec.id) stopRecordingPlayback()
        viewModelScope.launch {
            repository.deleteRecording(rec)
            refreshStorageStats()
        }
    }

    // --- MIDI LEARN & IMPORT ---
    fun startMidiLearn(targetKey: String) {
        _uiState.update {
            it.copy(learnTargetKey = if (it.learnTargetKey == targetKey) null else targetKey)
        }
    }

    private fun handleIncomingCc(cc: Int, value: Float) {
        val learnKey = _uiState.value.learnTargetKey
        if (learnKey != null) {
            viewModelScope.launch {
                repository.saveMidiMapping(learnKey, learnKey.replaceFirstChar { it.uppercase() }, cc)
                _uiState.update { it.copy(learnTargetKey = null) }
                postToast("Mapped CC#$cc → $learnKey")
            }
            return
        }
        val mappings = midiMappings.value.associate { it.ccNumber to it.targetKey }
        val target = mappings[cc] ?: when (cc) {
            1 -> "mod"
            7 -> "volume"
            11 -> "expression"
            64 -> "sustain"
            71 -> "resonance"
            74 -> "cutoff"
            91 -> "reverb"
            93 -> "chorus"
            else -> null
        }
        when (target) {
            "cutoff" -> updateEffects { it.copy(cutoff = value) }
            "resonance" -> updateEffects { it.copy(resonance = value * 0.9f) }
            "reverb" -> updateEffects { it.copy(reverbLevel = value) }
            "chorus" -> updateEffects { it.copy(chorusLevel = value) }
            "volume" -> updateEffects { it.copy(masterVolume = value) }
            "expression" -> updateEffects { it.copy(expression = value) }
            "mod" -> setModWheel(value)
            "sustain" -> {
                val on = value >= 0.5f
                audioEngine.setSustain(on)
                _uiState.update { it.copy(sustainOn = on) }
            }
        }
    }

    fun importCustomSample(uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                try {
                    val bytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext false
                    val saved = File(repository.samplesDir, "sample_${System.currentTimeMillis()}.wav")
                    saved.writeBytes(bytes)
                    audioEngine.loadCustomWavBytes(bytes, _uiState.value.sampleRootMidi)
                } catch (_: Exception) {
                    false
                }
            }
            if (loaded) {
                _uiState.update {
                    it.copy(
                        customSampleName = uri.lastPathSegment ?: "Custom WAV",
                        presetName = "User Sample",
                        sampleStartTrim = 0f,
                        sampleEndTrim = 1f
                    )
                }
                refreshStorageStats()
                postToast("Loaded custom WAV sample onto keybed!")
            } else {
                postToast("Could not decode WAV sample (use 16/24-bit PCM WAV)")
            }
        }
    }

    fun importMidiFile(uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val events = withContext(Dispatchers.IO) {
                try {
                    val bytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext emptyList()
                    midiEngine.parseSimpleMidiFile(bytes)
                } catch (_: Exception) {
                    emptyList()
                }
            }
            if (events.isEmpty()) {
                postToast("No playable notes found in MIDI file")
                return@launch
            }
            postToast("Playing imported MIDI (${events.size} events)")
            val start = System.currentTimeMillis()
            for (ev in events.take(240)) {
                val waitMs = (ev.timestampMs - (System.currentTimeMillis() - start)).coerceAtLeast(0L)
                if (waitMs > 0) delay(waitMs.coerceAtMost(1500L))
                if (ev.type == 0x90 && ev.data2 > 0) {
                    triggerMidiNoteOn(ev.data1, ev.data2 / 127f, sendOut = false)
                } else if (ev.type == 0x80 || (ev.type == 0x90 && ev.data2 == 0)) {
                    triggerMidiNoteOff(ev.data1, sendOut = false)
                }
            }
        }
    }

    // --- AI STUDIO ---
    fun generateAiComposition(
        mode: String,
        keyRoot: String,
        scaleName: String,
        styleMood: String,
        customPrompt: String = ""
    ) {
        viewModelScope.launch {
            _aiState.value = AiComposerUiState.Loading
            try {
                val result = aiRepository.generateIdea(
                    mode = mode,
                    keyRoot = keyRoot,
                    scaleName = scaleName,
                    styleMood = styleMood,
                    currentChord = _uiState.value.detectedChord,
                    customPrompt = customPrompt
                )
                _aiState.value = AiComposerUiState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SynthViewModel", "AI Studio failed", e)
                _aiState.value = AiComposerUiState.Error(
                    e.localizedMessage ?: "AI suggestion failed. Verify internet connection and try again."
                )
            }
        }
    }

    fun auditionChordSymbol(symbol: String) {
        val midiNotes = MusicTheory.parseChordSymbolToMidi(symbol, octave = 4, inversion = _uiState.value.chordInversion)
        if (midiNotes.isEmpty()) return
        _uiState.update { it.copy(highlightedGuideNotes = midiNotes.toSet(), detectedChord = symbol) }
        viewModelScope.launch {
            val tone = _uiState.value.primaryTone
            midiNotes.forEach { audioEngine.noteOn(it, 0.80f, tone) }
            delay(900)
            midiNotes.forEach { audioEngine.noteOff(it, tone.id) }
        }
    }

    fun auditionAiProgression(result: AiCompositionResult) {
        viewModelScope.launch {
            val beatMs = (60_000L / result.bpm.coerceIn(60, 180))
            val tone = _uiState.value.primaryTone
            for (step in result.chords) {
                val notes = MusicTheory.parseChordSymbolToMidi(step.symbol, octave = 4)
                _uiState.update { it.copy(highlightedGuideNotes = notes.toSet(), detectedChord = step.symbol) }
                notes.forEach { audioEngine.noteOn(it, 0.78f, tone) }
                delay(beatMs * step.beats.coerceIn(1, 4))
                notes.forEach { audioEngine.noteOff(it, tone.id) }
            }
            _uiState.update { it.copy(highlightedGuideNotes = emptySet()) }
        }
    }

    fun auditionAiMelody(result: AiCompositionResult) {
        viewModelScope.launch {
            val beatMs = (60_000L / result.bpm.coerceIn(60, 180))
            val tone = _uiState.value.primaryTone
            for (note in result.melody) {
                _uiState.update { it.copy(highlightedGuideNotes = setOf(note.midi)) }
                audioEngine.noteOn(note.midi, 0.84f, tone)
                val dur = (beatMs * note.durationBeats).toLong().coerceIn(120L, 1800L)
                delay((dur * 0.85f).toLong())
                audioEngine.noteOff(note.midi, tone.id)
                delay((dur * 0.15f).toLong())
            }
            _uiState.update { it.copy(highlightedGuideNotes = emptySet()) }
        }
    }

    fun clearGuideNotes() = _uiState.update { it.copy(highlightedGuideNotes = emptySet()) }

    // --- DIAGNOSTICS, PACKS & BACKUP ---
    fun runLatencyTest() {
        val est = audioEngine.estimateLatencyMs()
        _uiState.update { it.copy(latencyTestResultMs = est) }
        postToast("Est. audio output latency: ${"%.1f".format(est)} ms")
    }

    fun runSampleIntegrityCheck() {
        val (valid, total) = repository.verifySampleIntegrity()
        val msg = if (total == 0) "Core engine intact (${SynthCatalog.tones.size} tones)"
        else "$valid/$total user WAV files verified"
        _uiState.update { it.copy(sampleIntegrityText = msg) }
        postToast(msg)
    }

    fun togglePackInstalled(packId: String) {
        val installed = packId in installedPackIds.value
        viewModelScope.launch {
            repository.togglePackInstalled(packId, installed)
            postToast(if (installed) "Removed offline pack flag" else "Pack enabled for offline use")
        }
    }

    fun triggerCrashRecoverySnapshot() {
        val st = _uiState.value
        val json = JSONObject().apply {
            put("toneId", st.primaryTone.id)
            put("bpm", st.bpm)
            put("scene", st.sceneMode.name)
            put("timestamp", System.currentTimeMillis())
        }.toString()
        repository.saveCrashRecoverySnapshot(json)
        _uiState.update { it.copy(lastAutosaveMs = System.currentTimeMillis()) }
        postToast("Workspace backup snapshot saved")
    }

    // --- SETTINGS ---
    fun updateSettings(transform: (SynthSettings) -> SynthSettings) {
        val next = transform(_uiState.value.settings)
        repository.saveSettings(next)
        audioEngine.maxPolyphony = next.polyphony
        if (next.sampleRate != audioEngine.sampleRate || next.bufferFrames != audioEngine.bufferFrames) {
            audioEngine.reconfigure(next.sampleRate, next.bufferFrames)
        }
        _uiState.update { it.copy(settings = next) }
    }

    fun resetAllSettings() {
        val defaults = repository.resetSettings()
        audioEngine.maxPolyphony = defaults.polyphony
        audioEngine.reconfigure(defaults.sampleRate, defaults.bufferFrames)
        _uiState.update { it.copy(settings = defaults) }
        postToast("Settings reset to factory defaults")
    }

    fun refreshStorageStats() {
        val (recB, sampB) = repository.getStorageStats()
        _uiState.update { it.copy(recordingsBytes = recB, samplesBytes = sampB) }
    }
}
