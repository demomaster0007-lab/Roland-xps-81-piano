package com.example.ui

import android.app.Application
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ArpPattern
import com.example.audio.AudioExportFormat
import com.example.audio.AudioPadItem
import com.example.audio.AudioStorageManager
import com.example.audio.ChordInputMode
import com.example.audio.DelayMode
import com.example.audio.DrumKitCatalog
import com.example.audio.EffectsConfig
import com.example.audio.HandMode
import com.example.audio.InterfaceMode
import com.example.audio.KeyboardShortcutAction
import com.example.audio.KeyboardZone
import com.example.audio.LibrarySection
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
import com.example.audio.ProgressionPreset
import com.example.audio.ReverbType
import com.example.audio.RhythmPattern
import com.example.audio.SongCatalog
import com.example.audio.SongItem
import com.example.audio.SongNote
import com.example.audio.SongSection
import com.example.audio.SoundPackManager
import com.example.audio.SynthAudioEngine
import com.example.audio.SynthCatalog
import com.example.audio.SynthDesignConfig
import com.example.audio.SynthTone
import com.example.audio.ToneCategory
import com.example.audio.TrackMixerState
import com.example.audio.VelocityCurve
import com.example.data.AiComposerRepository
import com.example.data.AiCompositionResult
import com.example.data.CustomCollectionEntity
import com.example.data.CustomSongEntity
import com.example.data.MidiMappingEntity
import com.example.data.PadPresetEntity
import com.example.data.PracticeRecordEntity
import com.example.data.RecordingEntity
import com.example.data.SequencerProjectEntity
import com.example.data.SetlistEntryEntity
import com.example.data.StudioConfigEntity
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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow

enum class AppSection(val label: String, val shortLabel: String) {
    HOME("Music Studio", "HOME"),
    KEYBOARD("Piano", "PIANO"),
    GUITAR("Guitar", "GTR"),
    BASS("Bass", "BASS"),
    STRINGS_STUDIO("Violin & Strings", "STR"),
    WIND_STUDIO("Flute & Wind", "WIND"),
    ORGAN_STUDIO("Organ", "ORG"),
    INSTRUMENTS("Instruments", "TONES"),
    SYNTH_LAB("Synthesizer", "SYNTH"),
    SOUND_EDITOR("Effects Rack", "FX"),
    AUDIO_PADS("Drums", "DRUMS"),
    RHYTHM("Beat Maker", "BEAT"),
    ARRANGER("Song Maker", "SONG"),
    MUSIC_STUDIO("Production Studio", "DAW"),
    SAMPLER("Sample Workshop", "SAMP"),
    ACADEMY("Piano Academy", "LEARN"),
    RECORDING_STUDIO("Recording Studio", "REC"),
    MIDI("MIDI Studio", "MIDI"),
    SOUND_LIBRARY("Sound Library", "LIB"),
    MY_PROJECTS("My Projects", "PROJ"),
    MY_RECORDINGS("My Recordings", "RECS"),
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
    val currentSection: AppSection = AppSection.HOME,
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
    val isRecordingPaused: Boolean = false,
    val recordingElapsedMs: Long = 0L,
    val recordingWithMetronome: Boolean = false,
    val recoveredRecordingBanner: String? = null,
    val lastExportedPath: String? = null,
    val isExportingAudio: Boolean = false,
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
    val samplesBytes: Long = 0L,
    // Multi-Track Studio Mixer
    val studioTracks: List<TrackMixerState> = listOf(
        TrackMixerState(0, "Keys", 1.0f),
        TrackMixerState(1, "Layer / Bass", 0.90f),
        TrackMixerState(2, "Drums / Rhythm", 0.90f),
        TrackMixerState(3, "Overdub Loop", 0.85f)
    ),
    val overdubLoopEnabled: Boolean = false,
    // Music Library & Falling Notes Player
    val activeSong: SongItem? = null,
    val isSongPlaying: Boolean = false,
    val songPaused: Boolean = false,
    val songPositionMs: Long = 0L,
    val songWaitMode: Boolean = false,
    val songSpeedRatio: Float = 1.0f,
    // Practice Speed & Interactive Academy Trainers
    val practiceSpeedRatio: Float = 1.0f,
    val trainerMode: String = "NOTES",
    val trainerQuestionPrompt: String = "",
    val trainerTargetNotes: List<Int> = emptyList(),
    val trainerChoices: List<String> = emptyList(),
    val trainerFeedback: String? = null,
    val trainerScore: Int = 0,
    val trainerAttempts: Int = 0,
    // Hardware Routing & MIDI Scan
    val audioOutputRoute: String = "Built-in Speaker",
    val midiScanSummary: String = "",
    // Dedicated Workspaces & Drum Kits
    val activeDrumKitId: String = "kit_studio",
    val drumVelocity: Float = 0.88f,
    val pianoSimpleMode: Boolean = true,
    // Floating Instrument Switcher & Pack Management
    val instrumentDropdownOpen: Boolean = false,
    val librarySection: LibrarySection = LibrarySection.ALL,
    val downloadingPackId: String? = null,
    val downloadProgress: Float = 0f,
    val packStorageBytes: Long = 0L,
    val availableStorageBytes: Long = 0L
)

class SynthViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SynthRepository(application)
    private val packManager = SoundPackManager(application)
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

    val favoriteSongIds: StateFlow<List<String>> = repository.favoriteSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSongIds: StateFlow<List<String>> = repository.recentSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customSongs: StateFlow<List<CustomSongEntity>> = repository.customSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studioConfigs: StateFlow<List<StudioConfigEntity>> = repository.studioConfigs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customCollections: StateFlow<List<CustomCollectionEntity>> = repository.customCollections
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
    private var songJob: Job? = null
    private var lessonDemoJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var overdubPlayer: MediaPlayer? = null
    private var tapTimes = mutableListOf<Long>()
    private val recentPitchClasses = LinkedHashSet<Int>()
    private val activeArpPool = linkedSetOf<Int>()
    private var heldChordNotes = emptySet<Int>()
    private var pendingWaitNotes = mutableSetOf<Int>()
    private var arpStepIdx = 0
    private var nextPianoRollId = 100L
    private var recordedMidiEvents = mutableListOf<MidiEventRecord>()
    private var recordStartMs = 0L
    private var recordPauseStartedMs = 0L
    private var recordPausedAccumulatedMs = 0L

    init {
        audioEngine.start()
        audioEngine.updateEffects(_uiState.value.effects)
        audioEngine.updateSynthDesign(_uiState.value.synthDesign)
        audioEngine.keyboardVolume = _uiState.value.keyboardVolume
        audioEngine.drumVolume = _uiState.value.drumVolume
        audioEngine.bassVolume = _uiState.value.bassVolume
        audioEngine.accompVolume = _uiState.value.accompVolume
        midiEngine.midiChannelFilter = initialSettings.midiRxChannel
        midiEngine.midiOutputChannel = initialSettings.midiTxChannel
        syncStudioTrackGains(_uiState.value.studioTracks)
        restoreLastToneAndPacks()
        refreshStorageStats()
        refreshAudioOutputRoute()
        viewModelScope.launch {
            delay(350)
            repository.seedDefaultFavoritesIfEmpty(favoriteToneIds.value)
            syncDiskInstalledPacks()
            _uiState.update { it.copy(lastAutosaveMs = repository.getLastBackupTimestamp()) }
            recoverPendingRecordingIfAny()
        }
    }

    private fun restoreLastToneAndPacks() {
        val installedOnDisk = packManager.listInstalledPackIdsOnDisk()
        installedOnDisk.forEach { packId ->
            val wavs = packManager.loadPackWavetables(packId)
            audioEngine.installPackWavetables(wavs)
        }
        val savedToneId = repository.getLastSelectedToneId() ?: return
        val tone = SynthCatalog.findById(savedToneId)
        val packOk = tone.packId == null ||
            SynthCatalog.findPackById(tone.packId)?.isCoreBundled == true ||
            tone.packId in installedOnDisk
        if (packOk) {
            _uiState.update {
                it.copy(
                    primaryTone = tone,
                    activeCategory = tone.category,
                    presetName = tone.name
                )
            }
        }
    }

    private suspend fun syncDiskInstalledPacks() {
        val diskIds = packManager.listInstalledPackIdsOnDisk()
        diskIds.forEach { packId ->
            repository.markPackInstalled(packId)
        }
        refreshStorageStats()
    }

    override fun onCleared() {
        super.onCleared()
        stopRhythm()
        stopArp()
        stopSongPlayback()
        lessonDemoJob?.cancel()
        stopRecordingPlayback()
        stopOverdubPlayer()
        midiEngine.release()
        audioEngine.stop()
    }

    fun navigateTo(section: AppSection) {
        _uiState.update { it.copy(currentSection = section, instrumentDropdownOpen = false) }
    }

    fun openWorkspace(section: AppSection) {
        val defaultToneId = when (section) {
            AppSection.KEYBOARD -> if (_uiState.value.primaryTone.category == ToneCategory.PIANO || _uiState.value.primaryTone.category == ToneCategory.E_PIANO) null else "pno_grand"
            AppSection.GUITAR -> "oth_aguitar"
            AppSection.BASS -> "oth_bass"
            AppSection.SYNTH_LAB -> "syn_analog"
            AppSection.STRINGS_STUDIO -> "str_violin"
            AppSection.WIND_STUDIO -> "ind_bansuri"
            AppSection.ORGAN_STUDIO -> "org_hammond"
            else -> null
        }
        if (defaultToneId != null) {
            val tone = SynthCatalog.findById(defaultToneId)
            audioEngine.useCustomSample = false
            _uiState.update {
                it.copy(
                    currentSection = section,
                    primaryTone = tone,
                    activeCategory = tone.category,
                    presetName = tone.name,
                    instrumentDropdownOpen = false,
                    pianoSimpleMode = if (section == AppSection.KEYBOARD) true else it.pianoSimpleMode
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    currentSection = section,
                    instrumentDropdownOpen = false,
                    pianoSimpleMode = if (section == AppSection.KEYBOARD) true else it.pianoSimpleMode
                )
            }
        }
    }

    fun togglePianoSimpleMode() {
        _uiState.update { it.copy(pianoSimpleMode = !it.pianoSimpleMode) }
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

    // --- TONES, INSTANT SWITCHING & COLLECTIONS ---
    fun toggleInstrumentDropdown() {
        _uiState.update { it.copy(instrumentDropdownOpen = !it.instrumentDropdownOpen) }
    }

    fun setInstrumentDropdownOpen(open: Boolean) {
        _uiState.update { it.copy(instrumentDropdownOpen = open) }
    }

    fun selectLibrarySection(section: LibrarySection) {
        _uiState.update { it.copy(librarySection = section) }
    }

    fun isToneInstalled(tone: SynthTone): Boolean {
        val pId = tone.packId ?: return true
        val pack = SynthCatalog.findPackById(pId) ?: return true
        if (pack.isCoreBundled) return true
        return pId in installedPackIds.value || packManager.isPackInstalledOnDisk(pId)
    }

    fun selectCategory(cat: ToneCategory) {
        val first = SynthCatalog.tones.firstOrNull { it.category == cat && isToneInstalled(it) }
            ?: SynthCatalog.tones.firstOrNull { it.category == cat }
            ?: return
        selectPrimaryTone(first, preview = true, autoCloseDropdown = false)
    }

    fun selectPrimaryTone(
        tone: SynthTone,
        preview: Boolean = true,
        autoCloseDropdown: Boolean = true
    ) {
        if (!isToneInstalled(tone)) {
            val packName = tone.packId?.let { SynthCatalog.findPackById(it)?.name } ?: "Expansion Pack"
            postToast("Download '$packName' to play ${tone.name}")
            return
        }
        audioEngine.useCustomSample = false
        repository.setLastSelectedToneId(tone.id)
        _uiState.update {
            it.copy(
                primaryTone = tone,
                activeCategory = tone.category,
                presetName = tone.name,
                customSampleName = null,
                instrumentDropdownOpen = if (autoCloseDropdown) false else it.instrumentDropdownOpen
            )
        }
        viewModelScope.launch { repository.recordRecentTone(tone.id) }
        if (preview) previewNote(60)
    }

    fun selectSecondaryTone(tone: SynthTone) {
        if (!isToneInstalled(tone)) {
            val packName = tone.packId?.let { SynthCatalog.findPackById(it)?.name } ?: "Expansion Pack"
            postToast("Download '$packName' to use ${tone.name}")
            return
        }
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

    fun createCustomCollection(name: String, initialToneIds: List<String> = emptyList()) {
        val tones = if (initialToneIds.isNotEmpty()) initialToneIds else listOf(_uiState.value.primaryTone.id)
        viewModelScope.launch {
            repository.createCustomCollection(name, tones)
            postToast("Created collection \"$name\"")
        }
    }

    fun toggleToneInCollection(collectionId: Long, toneId: String) {
        val col = customCollections.value.firstOrNull { it.id == collectionId } ?: return
        val current = col.toneIdsCsv.split(",").filter { it.isNotBlank() }.toMutableList()
        val added = if (toneId in current) {
            current.remove(toneId)
            false
        } else {
            current.add(toneId)
            true
        }
        viewModelScope.launch {
            repository.updateCollectionTones(collectionId, current)
            postToast(if (added) "Added to ${col.name}" else "Removed from ${col.name}")
        }
    }

    fun deleteCustomCollection(collectionId: Long) {
        viewModelScope.launch { repository.deleteCustomCollection(collectionId) }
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
            maybeAutoBackup()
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
        midiEngine.sendControlChange(64, if (next) 127 else 0)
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
        midiEngine.sendPitchBend(n)
        _uiState.update { it.copy(pitchBend = n) }
    }

    fun setModWheel(value: Float) {
        val v = value.coerceIn(0f, 1f)
        audioEngine.setModWheel(v)
        midiEngine.sendControlChange(1, (v * 127f).toInt())
        _uiState.update { it.copy(modWheel = v) }
    }

    fun setAftertouch(value: Float) {
        val v = value.coerceIn(0f, 1f)
        audioEngine.setAftertouch(v)
        _uiState.update { it.copy(aftertouchLevel = v) }
    }

    fun executeShortcut(slotIndex: Int) {
        val action = _uiState.value.settings.shortcutSlots.getOrNull(slotIndex) ?: return
        when (action) {
            KeyboardShortcutAction.TOGGLE_RHYTHM -> toggleRhythmPlayback()
            KeyboardShortcutAction.TOGGLE_SUSTAIN -> toggleSustain()
            KeyboardShortcutAction.TOGGLE_SPLIT -> {
                val next = if (_uiState.value.playMode == PlayMode.SPLIT) PlayMode.SINGLE else PlayMode.SPLIT
                setPlayMode(next)
                postToast("Play Mode: ${next.label}")
            }
            KeyboardShortcutAction.TOGGLE_DUAL -> {
                val next = if (_uiState.value.playMode == PlayMode.DUAL) PlayMode.SINGLE else PlayMode.DUAL
                setPlayMode(next)
                postToast("Play Mode: ${next.label}")
            }
            KeyboardShortcutAction.OCTAVE_RESET -> {
                _uiState.update { it.copy(octaveShift = 0, transpose = 0) }
                postToast("Octave & Transpose reset")
            }
            KeyboardShortcutAction.PANIC -> panicAllNotes()
            KeyboardShortcutAction.SYNC_START -> toggleSyncStart()
            KeyboardShortcutAction.ACCOMP -> toggleAutoAccompaniment()
            KeyboardShortcutAction.METRONOME -> toggleMetronome()
        }
    }

    fun assignShortcut(slotIndex: Int, action: KeyboardShortcutAction) {
        if (slotIndex !in 0..3) return
        updateSettings { s ->
            val next = s.shortcutSlots.toMutableList()
            while (next.size < 4) next.add(KeyboardShortcutAction.PANIC)
            next[slotIndex] = action
            s.copy(shortcutSlots = next)
        }
        postToast("Shortcut F${slotIndex + 1} → ${action.label}")
    }

    fun updateEffects(transform: (EffectsConfig) -> EffectsConfig) {
        val updated = transform(_uiState.value.effects)
        audioEngine.updateEffects(updated)
        _uiState.update { it.copy(effects = updated) }
    }

    fun setFineTuneCents(cents: Int) {
        val clamped = cents.coerceIn(-50, 50)
        updateEffects { it.copy(fineTuneCents = clamped) }
    }

    fun toggleMonoOutput() {
        val nextMono = !_uiState.value.effects.monoOutput
        updateEffects { it.copy(monoOutput = nextMono) }
        postToast(if (nextMono) "Output Mode: Mono" else "Output Mode: Stereo")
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
        val curvedVel = (applyVelocityCurve(touchVelocity, st.settings.velocityCurve) * st.settings.keySensitivity)
            .coerceIn(0.08f, 1.0f)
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
        if (st.activeSong != null && st.songWaitMode && pendingWaitNotes.isNotEmpty()) {
            val matched = pendingWaitNotes.firstOrNull { it == target || (it % 12) == (target % 12) }
            if (matched != null) {
                pendingWaitNotes.remove(matched)
                if (pendingWaitNotes.isEmpty()) {
                    _uiState.update { it.copy(highlightedGuideNotes = emptySet()) }
                } else {
                    _uiState.update { it.copy(highlightedGuideNotes = pendingWaitNotes.toSet()) }
                }
            }
        }
        if (st.trainerTargetNotes.isNotEmpty() && st.trainerMode == "NOTES") {
            evaluateTrainerNoteHit(target)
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

    // --- AUDIO PADS & DRUM KITS ---
    fun setDrumVelocity(velocity: Float) {
        _uiState.update { it.copy(drumVelocity = velocity.coerceIn(0.2f, 1.0f)) }
    }

    fun loadDrumKit(kitId: String) {
        val kit = DrumKitCatalog.findById(kitId)
        _uiState.update {
            it.copy(activeDrumKitId = kit.id, pads = kit.pads, activePadIndices = emptySet())
        }
        postToast("Drum Kit: ${kit.name}")
    }

    fun triggerPad(index: Int) {
        triggerPadWithVelocity(index, _uiState.value.drumVelocity)
    }

    fun triggerPadWithVelocity(index: Int, velocity: Float) {
        val pad = _uiState.value.pads.getOrNull(index) ?: return
        val vel = velocity.coerceIn(0.15f, 1.0f)
        val scaled = pad.copy(volume = (pad.volume * vel).coerceIn(0.05f, 1.0f))
        audioEngine.triggerPad(scaled)
        if (_uiState.value.isRecording) {
            val midiNote = 36 + index
            recordedMidiEvents.add(
                MidiEventRecord(
                    timestampMs = System.currentTimeMillis() - recordStartMs,
                    type = 0x90,
                    data1 = midiNote,
                    data2 = (vel * 127f).toInt().coerceIn(1, 127)
                )
            )
        }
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

    fun strumChord(midiNotes: List<Int>, upward: Boolean = false, staggerMs: Long = 28L) {
        val ordered = if (upward) midiNotes.sortedDescending() else midiNotes.sorted()
        val tone = _uiState.value.primaryTone
        val vel = (_uiState.value.baseVelocity * _uiState.value.settings.keySensitivity).coerceIn(0.25f, 1.0f)
        viewModelScope.launch {
            ordered.forEach { n ->
                audioEngine.noteOn(n.coerceIn(28, 96), vel, tone)
                if (_uiState.value.isRecording) {
                    recordedMidiEvents.add(
                        MidiEventRecord(
                            timestampMs = System.currentTimeMillis() - recordStartMs,
                            type = 0x90,
                            data1 = n,
                            data2 = (vel * 127f).toInt().coerceIn(1, 127)
                        )
                    )
                }
                delay(staggerMs)
            }
            delay(520L)
            ordered.forEach { n ->
                audioEngine.noteOff(n.coerceIn(28, 96), tone.id)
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

    fun generateOfflineProgression(preset: ProgressionPreset, rootPc: Int, applyToArranger: Boolean = true) {
        val baseRoot = 60 + ((rootPc % 12) + 12) % 12
        val generatedNotes = mutableListOf<PianoRollNote>()
        val chordPreview = mutableListOf<List<Int>>()
        preset.degrees.forEachIndexed { idx, (semiOffset, intervals) ->
            val chordRoot = (baseRoot + semiOffset).coerceIn(48, 76)
            val step = (idx * 4).coerceAtMost(15)
            val voicing = intervals.map { (chordRoot + it).coerceIn(36, 88) }
            chordPreview.add(voicing)
            if (applyToArranger) {
                voicing.forEach { n ->
                    generatedNotes.add(
                        PianoRollNote(
                            id = nextPianoRollId++,
                            midi = n,
                            startStep = step,
                            lengthSteps = 4,
                            velocity = 0.80f,
                            trackIndex = 0
                        )
                    )
                }
                val bassNote = (chordRoot - 24).coerceIn(28, 48)
                generatedNotes.add(
                    PianoRollNote(
                        id = nextPianoRollId++,
                        midi = bassNote,
                        startStep = step,
                        lengthSteps = 4,
                        velocity = 0.88f,
                        trackIndex = 1
                    )
                )
            }
        }
        val firstDegree = preset.degrees.firstOrNull()
        val firstRootMidi = (36 + rootPc + (firstDegree?.first ?: 0)).coerceIn(28, 52)
        val firstIntervals = firstDegree?.second ?: listOf(0, 4, 7)
        if (applyToArranger) {
            _uiState.update {
                it.copy(
                    pianoRollNotes = generatedNotes,
                    lastChordRootMidi = firstRootMidi,
                    lastChordIntervals = firstIntervals
                )
            }
        }
        viewModelScope.launch {
            val tone = _uiState.value.primaryTone
            for (notes in chordPreview) {
                _uiState.update { it.copy(highlightedGuideNotes = notes.toSet(), detectedChord = MusicTheory.detectChord(notes.toSet())) }
                notes.forEach { n -> audioEngine.noteOn(n, 0.78f, tone) }
                delay(460L)
                notes.forEach { n -> audioEngine.noteOff(n, tone.id) }
            }
            _uiState.update { it.copy(highlightedGuideNotes = emptySet()) }
        }
        postToast("${preset.name} (${MusicTheory.pitchClassName(rootPc)}) loaded")
    }

    fun clearPianoRoll() {
        _uiState.update { it.copy(pianoRollNotes = emptyList()) }
    }

    fun saveSequencerProject(name: String, folder: String = "Stage") {
        val st = _uiState.value
        val clean = name.trim().ifEmpty { "${st.selectedRhythm.name} Proj" }
        val json = buildFullProjectJson()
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
            maybeAutoBackup()
            _uiState.update { it.copy(lastAutosaveMs = System.currentTimeMillis()) }
            postToast("Saved project \"$clean\"")
        }
    }

    fun loadSequencerProject(project: SequencerProjectEntity) {
        if (importProjectJson(project.dataJson)) {
            postToast("Loaded project \"${project.name}\"")
        } else {
            _uiState.update { it.copy(bpm = project.bpm, timeSignature = project.timeSignature) }
            postToast("Loaded tempo for \"${project.name}\"")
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

    // --- PIANO ACADEMY PEDAGOGY & INTERACTIVE TRAINERS ---
    fun setPracticeSpeed(speed: Float) {
        _uiState.update { it.copy(practiceSpeedRatio = speed.coerceIn(0.5f, 1.5f)) }
    }

    fun startLesson(lesson: PianoLesson) {
        lessonDemoJob?.cancel()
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

    fun playLessonDemo() {
        val st = _uiState.value
        val lesson = st.activeLesson ?: return
        lessonDemoJob?.cancel()
        lessonDemoJob = viewModelScope.launch {
            val tone = _uiState.value.primaryTone
            val speed = _uiState.value.practiceSpeedRatio.coerceIn(0.5f, 1.5f)
            val stepMs = (60_000f / (lesson.bpm.coerceIn(40, 200) * speed)).toLong()
            for (note in lesson.targetNotes) {
                if (!isActive) break
                _uiState.update { it.copy(highlightedGuideNotes = setOf(note)) }
                audioEngine.noteOn(note, 0.80f, tone)
                delay((stepMs * 0.78f).toLong().coerceAtLeast(90L))
                audioEngine.noteOff(note, tone.id)
                delay((stepMs * 0.22f).toLong().coerceAtLeast(30L))
            }
            val currentIdx = _uiState.value.lessonStepIdx
            val nextHighlight = _uiState.value.activeLesson?.targetNotes?.getOrNull(currentIdx)
            _uiState.update {
                it.copy(highlightedGuideNotes = if (nextHighlight != null) setOf(nextHighlight) else emptySet())
            }
        }
    }

    fun stopLesson() {
        lessonDemoJob?.cancel()
        _uiState.update {
            it.copy(activeLesson = null, highlightedGuideNotes = emptySet(), lessonCompletedBanner = null)
        }
    }

    fun startTrainer(mode: String) {
        when (mode) {
            "NOTES" -> {
                val targetMidi = (48..72).random()
                val noteLabel = MusicTheory.noteName(targetMidi)
                val distractors = ((0..11).shuffled().take(4).map { MusicTheory.pitchClassName(it) } + MusicTheory.pitchClassName(targetMidi % 12))
                    .distinct().take(4).shuffled()
                _uiState.update {
                    it.copy(
                        trainerMode = "NOTES",
                        trainerQuestionPrompt = "Hear or play Note: $noteLabel (tap on piano or pick pitch)",
                        trainerTargetNotes = listOf(targetMidi),
                        trainerChoices = distractors,
                        trainerFeedback = null,
                        highlightedGuideNotes = setOf(targetMidi)
                    )
                }
                previewNote(targetMidi)
            }
            "CHORDS" -> {
                val roots = listOf("C", "D", "E", "F", "G", "A")
                val kinds = listOf("", "m", "7", "maj7", "m7")
                val root = roots.random()
                val kind = kinds.random()
                val symbol = "$root$kind"
                val targetNotes = MusicTheory.parseChordSymbolToMidi(symbol, octave = 4)
                val choices = kinds.shuffled().take(4).map { "$root$it" }.let { list ->
                    if (symbol in list) list else (list.drop(1) + symbol).shuffled()
                }
                _uiState.update {
                    it.copy(
                        trainerMode = "CHORDS",
                        trainerQuestionPrompt = "Identify this Chord (${targetNotes.joinToString(" ") { m -> MusicTheory.noteName(m) }})",
                        trainerTargetNotes = targetNotes,
                        trainerChoices = choices,
                        trainerFeedback = null,
                        highlightedGuideNotes = targetNotes.toSet()
                    )
                }
                auditionChordSymbol(symbol)
            }
            else -> {
                val scales = listOf(
                    MusicalScale.MAJOR,
                    MusicalScale.MINOR,
                    MusicalScale.PENTATONIC_MAJ,
                    MusicalScale.BLUES,
                    MusicalScale.RAGA_YAMAN
                )
                val chosen = scales.random()
                val rootPc = listOf(0, 2, 5, 7, 9).random()
                val notes = chosen.intervals.sorted().map { 60 + rootPc + it }
                val choices = scales.shuffled().take(4).let { list ->
                    if (chosen in list) list else (list.drop(1) + chosen).shuffled()
                }.map { "${MusicTheory.pitchClassName(rootPc)} ${it.label}" }
                _uiState.update {
                    it.copy(
                        trainerMode = "SCALES",
                        trainerQuestionPrompt = "Identify Scale: ${MusicTheory.pitchClassName(rootPc)} ${chosen.intervals.size}-note motif",
                        trainerTargetNotes = notes,
                        trainerChoices = choices,
                        trainerFeedback = null,
                        highlightedGuideNotes = notes.toSet()
                    )
                }
                viewModelScope.launch {
                    val tone = _uiState.value.primaryTone
                    notes.forEach { n ->
                        audioEngine.noteOn(n, 0.78f, tone)
                        delay(210L)
                        audioEngine.noteOff(n, tone.id)
                    }
                }
            }
        }
    }

    fun replayTrainerPrompt() {
        val st = _uiState.value
        if (st.trainerTargetNotes.isEmpty()) return
        viewModelScope.launch {
            val tone = st.primaryTone
            when (st.trainerMode) {
                "CHORDS" -> {
                    st.trainerTargetNotes.forEach { audioEngine.noteOn(it, 0.80f, tone) }
                    delay(800L)
                    st.trainerTargetNotes.forEach { audioEngine.noteOff(it, tone.id) }
                }
                else -> {
                    st.trainerTargetNotes.forEach { n ->
                        audioEngine.noteOn(n, 0.80f, tone)
                        delay(220L)
                        audioEngine.noteOff(n, tone.id)
                    }
                }
            }
        }
    }

    private fun evaluateTrainerNoteHit(midiNote: Int) {
        val st = _uiState.value
        val expected = st.trainerTargetNotes.firstOrNull() ?: return
        val hit = (midiNote % 12) == (expected % 12)
        val newAttempts = st.trainerAttempts + 1
        val newScore = if (hit) st.trainerScore + 1 else st.trainerScore
        val feedback = if (hit) "Correct! ${MusicTheory.noteName(midiNote)}" else "Try ${MusicTheory.noteName(expected)}"
        _uiState.update {
            it.copy(
                trainerAttempts = newAttempts,
                trainerScore = newScore,
                trainerFeedback = feedback,
                highlightedGuideNotes = if (hit) emptySet() else it.highlightedGuideNotes
            )
        }
        if (hit && newAttempts % 5 == 0) {
            val acc = ((newScore * 100f) / newAttempts.coerceAtLeast(1)).toInt().coerceIn(0, 100)
            viewModelScope.launch {
                repository.savePracticeRecord(
                    PracticeRecordEntity(
                        lessonId = "trainer_${st.trainerMode}",
                        title = "${st.trainerMode} Drill",
                        scorePct = acc,
                        accuracyPct = acc,
                        durationSec = 30
                    )
                )
            }
        }
    }

    fun submitTrainerAnswer(choice: String) {
        val st = _uiState.value
        val targets = st.trainerTargetNotes
        if (targets.isEmpty()) return
        val correct = when (st.trainerMode) {
            "NOTES" -> MusicTheory.pitchClassName(targets.first() % 12) == choice
            "CHORDS" -> {
                val expected = MusicTheory.parseChordSymbolToMidi(choice, octave = 4).map { it % 12 }.toSet()
                expected == targets.map { it % 12 }.toSet()
            }
            else -> st.trainerQuestionPrompt.contains(choice.substringBefore(' ')) &&
                MusicalScale.entries.firstOrNull { choice.endsWith(it.label) }?.intervals ==
                targets.map { (it - targets.first() + 12) % 12 }.toSet()
        }
        val attempts = st.trainerAttempts + 1
        val score = if (correct) st.trainerScore + 1 else st.trainerScore
        _uiState.update {
            it.copy(
                trainerAttempts = attempts,
                trainerScore = score,
                trainerFeedback = if (correct) "Correct ($choice)!" else "Missed — try replaying prompt"
            )
        }
        if (attempts % 4 == 0) {
            val acc = ((score * 100f) / attempts.coerceAtLeast(1)).toInt().coerceIn(0, 100)
            viewModelScope.launch {
                repository.savePracticeRecord(
                    PracticeRecordEntity(
                        lessonId = "trainer_${st.trainerMode}",
                        title = "${st.trainerMode} Drill",
                        scorePct = acc,
                        accuracyPct = acc,
                        durationSec = 30
                    )
                )
            }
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

    // --- 4-TRACK STUDIO MIXER & RECORDING ---
    fun updateStudioTrackVolume(trackIdx: Int, vol: Float) {
        val c = vol.coerceIn(0f, 1.2f)
        _uiState.update { st ->
            val updated = st.studioTracks.map { if (it.id == trackIdx) it.copy(volume = c) else it }
            syncStudioTrackGains(updated)
            st.copy(studioTracks = updated)
        }
    }

    fun toggleStudioTrackMute(trackIdx: Int) {
        _uiState.update { st ->
            val updated = st.studioTracks.map { if (it.id == trackIdx) it.copy(muted = !it.muted) else it }
            syncStudioTrackGains(updated)
            st.copy(studioTracks = updated)
        }
    }

    fun toggleStudioTrackSolo(trackIdx: Int) {
        _uiState.update { st ->
            val updated = st.studioTracks.map { if (it.id == trackIdx) it.copy(solo = !it.solo) else it }
            syncStudioTrackGains(updated)
            st.copy(studioTracks = updated)
        }
    }

    fun toggleOverdubLoop() {
        val next = !_uiState.value.overdubLoopEnabled
        _uiState.update { it.copy(overdubLoopEnabled = next) }
        postToast(if (next) "Track 4 Overdub Loop armed" else "Overdub Loop off")
    }

    private fun syncStudioTrackGains(tracks: List<TrackMixerState>) {
        val anySolo = tracks.any { it.solo }
        fun gainFor(idx: Int): Float {
            val t = tracks.getOrNull(idx) ?: return 1f
            val active = if (anySolo) t.solo else !t.muted
            return if (active) t.volume else 0f
        }
        audioEngine.studioKeysGain = gainFor(0)
        audioEngine.studioLayerGain = gainFor(1)
        audioEngine.studioDrumsGain = gainFor(2)
        val overdubGain = gainFor(3)
        audioEngine.studioOverdubGain = overdubGain
        val clampedPlayerVol = overdubGain.coerceIn(0f, 1f)
        runCatching { overdubPlayer?.setVolume(clampedPlayerVol, clampedPlayerVol) }
    }

    private fun startOverdubPlaybackIfNeeded() {
        if (!_uiState.value.overdubLoopEnabled) return
        val latestRec = recordings.value.firstOrNull() ?: return
        stopOverdubPlayer()
        runCatching {
            val overdubVol = audioEngine.studioOverdubGain.coerceIn(0f, 1f)
            overdubPlayer = MediaPlayer().apply {
                setDataSource(latestRec.wavPath)
                isLooping = true
                setVolume(overdubVol, overdubVol)
                prepare()
                start()
            }
        }
    }

    private fun stopOverdubPlayer() {
        runCatching {
            overdubPlayer?.stop()
            overdubPlayer?.release()
        }
        overdubPlayer = null
    }

    fun toggleRecordWithMetronome() {
        _uiState.update { it.copy(recordingWithMetronome = !it.recordingWithMetronome) }
    }

    fun toggleRecording() {
        if (_uiState.value.isRecording) stopRecording() else startRecording()
    }

    fun togglePauseResumeRecording() {
        val st = _uiState.value
        if (!st.isRecording) return
        if (st.isRecordingPaused) resumeRecording() else pauseRecording()
    }

    fun pauseRecording() {
        if (!_uiState.value.isRecording || _uiState.value.isRecordingPaused) return
        audioEngine.pauseAudioRecording()
        recordPauseStartedMs = System.currentTimeMillis()
        _uiState.update { it.copy(isRecordingPaused = true) }
        postToast("Recording paused")
    }

    fun resumeRecording() {
        if (!_uiState.value.isRecording || !_uiState.value.isRecordingPaused) return
        if (recordPauseStartedMs > 0L) {
            recordPausedAccumulatedMs += (System.currentTimeMillis() - recordPauseStartedMs).coerceAtLeast(0L)
            recordPauseStartedMs = 0L
        }
        audioEngine.resumeAudioRecording()
        _uiState.update { it.copy(isRecordingPaused = false) }
        postToast("Recording resumed")
    }

    fun dismissRecoveredBanner() {
        _uiState.update { it.copy(recoveredRecordingBanner = null) }
    }

    private fun startRecording() {
        stopRecordingPlayback()
        recordedMidiEvents = mutableListOf()
        recordStartMs = System.currentTimeMillis()
        recordPauseStartedMs = 0L
        recordPausedAccumulatedMs = 0L
        val st = _uiState.value
        val metaJson = org.json.JSONObject().apply {
            put("toneName", st.primaryTone.name)
            put("bpm", st.bpm)
            put("sampleRate", st.settings.sampleRate)
            put("startedAt", recordStartMs)
        }.toString()
        audioEngine.startAudioRecording(
            tempPcm = repository.tempRecordingPcmFile,
            metaFile = repository.tempRecordingMetaFile,
            metaJson = metaJson
        )
        startOverdubPlaybackIfNeeded()
        if (st.recordingWithMetronome && !st.metronomeOn) {
            _uiState.update { it.copy(metronomeOn = true) }
            if (!st.isRhythmPlaying) startRhythm()
        }
        _uiState.update { it.copy(isRecording = true, isRecordingPaused = false, recordingElapsedMs = 0L) }
        recTimerJob = viewModelScope.launch {
            while (isActive && _uiState.value.isRecording) {
                delay(120)
                if (!_uiState.value.isRecordingPaused) {
                    val elapsed = (System.currentTimeMillis() - recordStartMs - recordPausedAccumulatedMs).coerceAtLeast(0L)
                    _uiState.update { it.copy(recordingElapsedMs = elapsed) }
                }
            }
        }
    }

    private fun stopRecording() {
        recTimerJob?.cancel()
        recTimerJob = null
        stopOverdubPlayer()
        val st = _uiState.value
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val title = "${st.primaryTone.name} Take"
        val wavFile = File(repository.recordingsDir, "rec_$ts.wav")
        val midFile = File(repository.recordingsDir, "rec_$ts.mid")
        val eventsSnapshot = recordedMidiEvents.toList()
        _uiState.update { it.copy(isRecording = false, isRecordingPaused = false, recordingElapsedMs = 0L) }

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
                if (st.overdubLoopEnabled) append(" + Overdub")
            }
            val sizeBytes = wavFile.length()
            repository.saveRecording(
                RecordingEntity(
                    title = title,
                    durationMs = durMs.coerceAtLeast(100),
                    bpm = st.bpm,
                    toneName = st.primaryTone.name,
                    wavPath = wavFile.absolutePath,
                    midiPath = midFile.absolutePath,
                    eventCount = eventsSnapshot.size,
                    tracksSummary = tracks,
                    fileSizeBytes = sizeBytes,
                    format = "WAV",
                    folder = AudioStorageManager.MUSIC_STUDIO_FOLDER
                )
            )
            refreshStorageStats()
            maybeAutoBackup()
            postToast("Saved \"$title\" (${AudioStorageManager.formatFileSize(sizeBytes)})")
        }
    }

    private fun recoverPendingRecordingIfAny() {
        val tempPcm = repository.tempRecordingPcmFile
        val metaFile = repository.tempRecordingMetaFile
        if (!tempPcm.exists() || tempPcm.length() <= 1024L || _uiState.value.isRecording) return
        viewModelScope.launch {
            val recovered = withContext(Dispatchers.IO) {
                try {
                    val meta = if (metaFile.exists()) {
                        runCatching { org.json.JSONObject(metaFile.readText()) }.getOrNull()
                    } else null
                    val toneName = meta?.optString("toneName", "Recovered Take") ?: "Recovered Take"
                    val bpm = meta?.optInt("bpm", _uiState.value.bpm) ?: _uiState.value.bpm
                    val sr = meta?.optInt("sampleRate", _uiState.value.settings.sampleRate)
                        ?: _uiState.value.settings.sampleRate
                    val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                    val outWav = File(repository.recordingsDir, "rec_recovered_$ts.wav")
                    val durMs = audioEngine.convertPcmFileToWav(tempPcm, outWav, sr, 2, 16)
                    runCatching { tempPcm.delete() }
                    runCatching { metaFile.delete() }
                    val entity = RecordingEntity(
                        title = "$toneName (Recovered)",
                        durationMs = durMs.coerceAtLeast(100),
                        bpm = bpm,
                        toneName = toneName,
                        wavPath = outWav.absolutePath,
                        midiPath = "",
                        eventCount = 0,
                        tracksSummary = "Recovered from interrupted session",
                        fileSizeBytes = outWav.length(),
                        format = "WAV",
                        folder = AudioStorageManager.MUSIC_STUDIO_FOLDER
                    )
                    repository.saveRecording(entity)
                    entity
                } catch (_: Exception) {
                    null
                }
            }
            if (recovered != null) {
                refreshStorageStats()
                _uiState.update {
                    it.copy(
                        recoveredRecordingBanner = "Recovered \"${recovered.title}\" (${AudioStorageManager.formatDuration(recovered.durationMs)})"
                    )
                }
            }
        }
    }

    fun exportRecordingToMusicStudio(rec: RecordingEntity, format: AudioExportFormat) {
        val app = getApplication<Application>()
        _uiState.update { it.copy(isExportingAudio = true) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                val src = if (format == AudioExportFormat.MIDI) File(rec.midiPath) else File(rec.wavPath)
                AudioStorageManager.saveToPublicMusicStudio(
                    context = app,
                    sourceFile = src,
                    baseTitle = rec.title,
                    format = format
                )
            }
            if (res.success && !res.uriString.isNullOrBlank()) {
                repository.updateRecordingExportInfo(rec.id, res.uriString, format.label)
                _uiState.update {
                    it.copy(isExportingAudio = false, lastExportedPath = res.displayPath)
                }
                postToast("Saved ${format.label} → ${res.displayPath}")
            } else {
                _uiState.update { it.copy(isExportingAudio = false) }
                postToast(res.error ?: "${format.label} export failed")
            }
        }
    }

    fun exportRecordingWavToUri(rec: RecordingEntity, uri: Uri) {
        val app = getApplication<Application>()
        _uiState.update { it.copy(isExportingAudio = true) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                AudioStorageManager.exportToSafUri(app, File(rec.wavPath), uri, AudioExportFormat.WAV)
            }
            if (res.success && !res.uriString.isNullOrBlank()) {
                repository.updateRecordingExportInfo(rec.id, res.uriString, "WAV")
                _uiState.update { it.copy(isExportingAudio = false, lastExportedPath = res.displayPath) }
                postToast("Exported WAV: ${rec.title}")
            } else {
                _uiState.update { it.copy(isExportingAudio = false) }
                postToast(res.error ?: "WAV export failed")
            }
        }
    }

    fun exportRecordingMp3ToUri(rec: RecordingEntity, uri: Uri) {
        val app = getApplication<Application>()
        _uiState.update { it.copy(isExportingAudio = true) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                AudioStorageManager.exportToSafUri(app, File(rec.wavPath), uri, AudioExportFormat.MP3)
            }
            if (res.success && !res.uriString.isNullOrBlank()) {
                repository.updateRecordingExportInfo(rec.id, res.uriString, "MP3")
                _uiState.update { it.copy(isExportingAudio = false, lastExportedPath = res.displayPath) }
                postToast("Exported MP3: ${rec.title}.mp3")
            } else {
                _uiState.update { it.copy(isExportingAudio = false) }
                postToast(res.error ?: "MP3 export failed")
            }
        }
    }

    fun exportRecordingMidiToUri(rec: RecordingEntity, uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val src = File(rec.midiPath)
                    val bytes = if (src.exists()) src.readBytes() else midiEngine.exportStandardMidiBytes(emptyList(), rec.bpm)
                    app.contentResolver.openOutputStream(uri)?.use { out -> out.write(bytes) } != null
                } catch (_: Exception) {
                    false
                }
            }
            postToast(if (ok) "Exported MIDI: ${rec.title}.mid" else "MIDI export failed")
        }
    }

    fun copyRecording(rec: RecordingEntity, newTitle: String) {
        viewModelScope.launch {
            val copied = withContext(Dispatchers.IO) {
                repository.copyRecording(rec, newTitle)
            }
            refreshStorageStats()
            postToast(if (copied != null) "Copied as \"${copied.title}\"" else "Failed to copy recording")
        }
    }

    fun moveRecordingToUri(rec: RecordingEntity, uri: Uri, format: AudioExportFormat, removeInternalAfter: Boolean) {
        val app = getApplication<Application>()
        _uiState.update { it.copy(isExportingAudio = true) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                AudioStorageManager.exportToSafUri(app, File(rec.wavPath), uri, format)
            }
            if (res.success && !res.uriString.isNullOrBlank()) {
                if (removeInternalAfter) {
                    if (_uiState.value.playingRecordingId == rec.id) stopRecordingPlayback()
                    repository.deleteRecording(rec)
                    refreshStorageStats()
                } else {
                    repository.updateRecordingExportInfo(rec.id, res.uriString, format.label)
                }
                _uiState.update { it.copy(isExportingAudio = false, lastExportedPath = res.displayPath) }
                postToast("Moved ${format.label} to chosen folder")
            } else {
                _uiState.update { it.copy(isExportingAudio = false) }
                postToast(res.error ?: "Move failed")
            }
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

    fun replayRecording(rec: RecordingEntity) {
        stopRecordingPlayback()
        playOrPauseRecording(rec)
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
        viewModelScope.launch {
            repository.renameRecording(id, newTitle.trim())
            postToast("Renamed to \"${newTitle.trim()}\"")
        }
    }

    fun deleteRecording(rec: RecordingEntity) {
        if (_uiState.value.playingRecordingId == rec.id) stopRecordingPlayback()
        viewModelScope.launch {
            repository.deleteRecording(rec)
            refreshStorageStats()
            postToast("Deleted \"${rec.title}\"")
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

    fun setMidiRxChannel(channel: Int) {
        val c = channel.coerceIn(-1, 15)
        midiEngine.midiChannelFilter = c
        updateSettings { it.copy(midiRxChannel = c) }
        postToast(if (c == -1) "MIDI Input: OMNI (All Ch)" else "MIDI Input: Channel ${c + 1}")
    }

    fun setMidiTxChannel(channel: Int) {
        val c = channel.coerceIn(0, 15)
        midiEngine.midiOutputChannel = c
        updateSettings { it.copy(midiTxChannel = c) }
        postToast("MIDI Output: Channel ${c + 1}")
    }

    fun scanMidiHardware() {
        val msg = midiEngine.scanAllMidiDevices()
        _uiState.update { it.copy(midiScanSummary = msg) }
        postToast(msg)
    }

    fun sendMidiTestMessage() {
        val tx = _uiState.value.settings.midiTxChannel
        viewModelScope.launch {
            midiEngine.sendNoteOn(60, 100, tx)
            midiEngine.sendControlChange(1, 64, tx)
            delay(250L)
            midiEngine.sendNoteOff(60, tx)
            midiEngine.sendControlChange(1, 0, tx)
            postToast("Sent MIDI Test C4 + Mod on Ch ${tx + 1}")
        }
    }

    // --- MUSIC LIBRARY & FALLING NOTES PLAYER ---
    fun toggleFavoriteSong(songId: String) {
        val isFav = songId in favoriteSongIds.value
        viewModelScope.launch { repository.toggleFavoriteSong(songId, isFav) }
    }

    fun toSongItem(entity: CustomSongEntity): SongItem = SongItem(
        id = entity.id,
        title = entity.title,
        composer = "Imported MIDI",
        genre = "Custom",
        bpm = entity.bpm,
        difficulty = "Custom",
        notes = repository.decodeSongNotes(entity.eventsJson),
        isCustomImported = true
    )

    fun deleteCustomSong(id: String) {
        if (_uiState.value.activeSong?.id == id) stopSongPlayback()
        viewModelScope.launch { repository.deleteCustomSong(id) }
    }

    fun selectAndPlaySong(song: SongItem, waitMode: Boolean = false) {
        stopSongPlayback()
        viewModelScope.launch { repository.recordRecentSong(song.id) }
        _uiState.update {
            it.copy(
                activeSong = song,
                isSongPlaying = true,
                songPaused = false,
                songPositionMs = 0L,
                songWaitMode = waitMode,
                bpm = song.bpm
            )
        }
        startSongLoop(song)
    }

    fun toggleSongPlayPause() {
        val st = _uiState.value
        val song = st.activeSong ?: return
        if (!st.isSongPlaying) {
            selectAndPlaySong(song, st.songWaitMode)
            return
        }
        _uiState.update { it.copy(songPaused = !it.songPaused) }
    }

    fun stopSongPlayback() {
        songJob?.cancel()
        songJob = null
        pendingWaitNotes.clear()
        _uiState.update {
            it.copy(
                isSongPlaying = false,
                songPaused = false,
                songPositionMs = 0L,
                highlightedGuideNotes = emptySet()
            )
        }
    }

    fun seekSongMs(ms: Long) {
        val song = _uiState.value.activeSong ?: return
        val maxMs = (song.notes.maxOfOrNull { it.startMs + it.durationMs } ?: 4000L)
        _uiState.update { it.copy(songPositionMs = ms.coerceIn(0L, maxMs)) }
    }

    fun setSongSpeedRatio(speed: Float) {
        _uiState.update { it.copy(songSpeedRatio = speed.coerceIn(0.5f, 1.5f)) }
    }

    fun toggleSongWaitMode() {
        val next = !_uiState.value.songWaitMode
        if (!next) pendingWaitNotes.clear()
        _uiState.update { it.copy(songWaitMode = next, highlightedGuideNotes = if (!next) emptySet() else it.highlightedGuideNotes) }
    }

    private fun startSongLoop(song: SongItem) {
        songJob?.cancel()
        pendingWaitNotes.clear()
        songJob = viewModelScope.launch {
            val totalMs = (song.notes.maxOfOrNull { it.startMs + it.durationMs } ?: 4000L) + 600L
            val triggeredIdx = mutableSetOf<Int>()
            val activeReleaseList = mutableListOf<Pair<Int, Long>>() // midi to releaseAtSongMs
            var posMs = _uiState.value.songPositionMs
            var lastTickWall = System.currentTimeMillis()
            val tickDelayMs = 30L
            while (isActive && _uiState.value.isSongPlaying) {
                val st = _uiState.value
                val nowWall = System.currentTimeMillis()
                val wallDelta = (nowWall - lastTickWall).coerceIn(0L, 120L)
                lastTickWall = nowWall

                if (st.songPaused || (st.songWaitMode && pendingWaitNotes.isNotEmpty())) {
                    delay(tickDelayMs)
                    continue
                }

                // Detect external manual seek backwards
                if (posMs > st.songPositionMs + 400L || posMs + 400L < st.songPositionMs) {
                    posMs = st.songPositionMs
                    triggeredIdx.clear()
                    song.notes.forEachIndexed { i, n -> if (n.startMs < posMs) triggeredIdx.add(i) }
                }

                val nextPosMs = posMs + (wallDelta * st.songSpeedRatio).toLong()
                val hMode = st.settings.handMode
                val tone = st.primaryTone

                song.notes.forEachIndexed { idx, note ->
                    if (idx !in triggeredIdx && note.startMs <= nextPosMs) {
                        triggeredIdx.add(idx)
                        val isPracticeTargetHand = when (hMode) {
                            HandMode.BOTH -> true
                            HandMode.LEFT_HAND -> note.hand == 1
                            HandMode.RIGHT_HAND -> note.hand == 0
                        }
                        if (st.songWaitMode && isPracticeTargetHand) {
                            pendingWaitNotes.add(note.midi)
                            _uiState.update { it.copy(highlightedGuideNotes = pendingWaitNotes.toSet()) }
                        } else {
                            audioEngine.noteOn(note.midi, note.velocity, tone, gainMultiplier = if (isPracticeTargetHand) 0.9f else 0.58f)
                            activeReleaseList.add(note.midi to (note.startMs + note.durationMs))
                        }
                    }
                }

                val iterator = activeReleaseList.iterator()
                while (iterator.hasNext()) {
                    val (midi, endAt) = iterator.next()
                    if (nextPosMs >= endAt) {
                        audioEngine.noteOff(midi, tone.id)
                        iterator.remove()
                    }
                }

                posMs = nextPosMs
                _uiState.update { it.copy(songPositionMs = posMs) }
                if (posMs >= totalMs) {
                    stopSongPlayback()
                    break
                }
                delay(tickDelayMs)
            }
            activeReleaseList.forEach { (midi, _) -> audioEngine.noteOff(midi) }
        }
    }

    fun importMidiFile(uri: Uri) {
        importCustomMidiSong(uri, playImmediately = true)
    }

    fun importCustomMidiSong(uri: Uri, playImmediately: Boolean = false) {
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
            // Convert raw noteOn/noteOff MIDI events into SongNotes
            val openNotes = mutableMapOf<Int, Pair<Long, Float>>()
            val songNotes = mutableListOf<SongNote>()
            for (ev in events) {
                if (ev.type == 0x90 && ev.data2 > 0) {
                    openNotes[ev.data1] = ev.timestampMs to (ev.data2 / 127f)
                } else if (ev.type == 0x80 || (ev.type == 0x90 && ev.data2 == 0)) {
                    val started = openNotes.remove(ev.data1) ?: continue
                    val dur = (ev.timestampMs - started.first).coerceIn(120L, 4000L)
                    songNotes.add(
                        SongNote(
                            midi = ev.data1,
                            startMs = started.first,
                            durationMs = dur,
                            velocity = started.second,
                            hand = if (ev.data1 < 60) 1 else 0
                        )
                    )
                }
            }
            openNotes.forEach { (midi, started) ->
                songNotes.add(SongNote(midi = midi, startMs = started.first, durationMs = 400L, velocity = started.second, hand = if (midi < 60) 1 else 0))
            }
            val sortedNotes = songNotes.sortedBy { it.startMs }
            val rawName = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Imported MIDI"
            val songId = "custom_${System.currentTimeMillis()}"
            repository.saveCustomSong(
                CustomSongEntity(
                    id = songId,
                    title = rawName.ifBlank { "Imported MIDI" },
                    bpm = _uiState.value.bpm,
                    eventsJson = repository.encodeSongNotes(sortedNotes)
                )
            )
            val song = SongItem(
                id = songId,
                title = rawName.ifBlank { "Imported MIDI" },
                composer = "Imported MIDI",
                genre = "Custom",
                bpm = _uiState.value.bpm,
                difficulty = "Custom",
                notes = sortedNotes,
                isCustomImported = true
            )
            postToast("Imported MIDI song \"$rawName\" (${sortedNotes.size} notes)")
            if (playImmediately && sortedNotes.isNotEmpty()) {
                selectAndPlaySong(song, waitMode = false)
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
        val pack = SynthCatalog.findPackById(packId)
        if (pack?.isCoreBundled == true) {
            postToast("${pack.name} is core bundled")
            return
        }
        val installed = packId in installedPackIds.value || packManager.isPackInstalledOnDisk(packId)
        if (installed) {
            deleteSoundPack(packId)
        } else {
            downloadSoundPack(packId)
        }
    }

    fun downloadSoundPack(packId: String) {
        val pack = SynthCatalog.findPackById(packId) ?: return
        if (_uiState.value.downloadingPackId != null) {
            postToast("Another pack download is in progress")
            return
        }
        val packTones = SynthCatalog.tones.filter { it.packId == packId }
        viewModelScope.launch {
            _uiState.update { it.copy(downloadingPackId = packId, downloadProgress = 0.05f) }
            val ok = packManager.downloadAndInstallPack(pack, packTones) { progress ->
                _uiState.update { it.copy(downloadProgress = progress) }
            }
            if (ok) {
                val wavs = withContext(Dispatchers.IO) { packManager.loadPackWavetables(packId) }
                audioEngine.installPackWavetables(wavs)
                repository.markPackInstalled(packId)
                refreshStorageStats()
                _uiState.update { it.copy(downloadingPackId = null, downloadProgress = 0f) }
                postToast("Installed ${pack.name} (${packTones.size} instruments)")
            } else {
                _uiState.update { it.copy(downloadingPackId = null, downloadProgress = 0f) }
                postToast("Download failed — check available storage")
            }
        }
    }

    fun deleteSoundPack(packId: String) {
        val pack = SynthCatalog.findPackById(packId) ?: return
        if (pack.isCoreBundled) {
            postToast("Core sound bank cannot be deleted")
            return
        }
        viewModelScope.launch {
            val packTones = SynthCatalog.tones.filter { it.packId == packId }
            val packToneIds = packTones.map { it.id }
            withContext(Dispatchers.IO) { packManager.deletePackFiles(packId) }
            audioEngine.removePackWavetables(packToneIds)
            repository.markPackRemoved(packId)
            val fallbackTone = SynthCatalog.findById("pno_grand")
            if (_uiState.value.primaryTone.id in packToneIds) {
                repository.setLastSelectedToneId(fallbackTone.id)
                _uiState.update {
                    it.copy(
                        primaryTone = fallbackTone,
                        activeCategory = fallbackTone.category,
                        presetName = fallbackTone.name
                    )
                }
            }
            refreshStorageStats()
            postToast("Deleted ${pack.name} pack")
        }
    }

    // --- STUDIO CONFIGS, PROJECT BACKUP & HARDWARE ROUTING ---
    fun saveStudioConfig(name: String) {
        val clean = name.trim().ifEmpty { "${_uiState.value.primaryTone.name} Studio Setup" }
        val json = buildFullProjectJson()
        viewModelScope.launch {
            repository.saveStudioConfig(clean, json)
            maybeAutoBackup()
            postToast("Saved Studio Configuration \"$clean\"")
        }
    }

    fun loadStudioConfig(cfg: StudioConfigEntity) {
        if (importProjectJson(cfg.configJson)) {
            postToast("Loaded Studio Configuration: ${cfg.name}")
        } else {
            postToast("Could not load configuration")
        }
    }

    fun deleteStudioConfig(id: Long) {
        viewModelScope.launch { repository.deleteStudioConfig(id) }
    }

    fun buildFullProjectJson(): String {
        val st = _uiState.value
        val prArr = JSONArray()
        st.pianoRollNotes.forEach { n ->
            prArr.put(JSONObject().apply {
                put("midi", n.midi)
                put("startStep", n.startStep)
                put("lengthSteps", n.lengthSteps)
                put("velocity", n.velocity.toDouble())
                put("trackIndex", n.trackIndex)
            })
        }
        val mixArr = JSONArray()
        st.studioTracks.forEach { t ->
            mixArr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("volume", t.volume.toDouble())
                put("muted", t.muted)
                put("solo", t.solo)
            })
        }
        return JSONObject().apply {
            put("version", 3)
            put("primaryToneId", st.primaryTone.id)
            put("secondaryToneId", st.secondaryTone.id)
            put("playMode", st.playMode.name)
            put("splitNote", st.splitNote)
            put("octaveShift", st.octaveShift)
            put("transpose", st.transpose)
            put("bpm", st.bpm)
            put("timeSignature", st.timeSignature)
            put("swingPct", st.swingPct)
            put("rhythmId", st.selectedRhythm.id)
            put("effects", JSONObject(repository.encodeEffects(st.effects)))
            put("synthDesign", JSONObject(repository.encodeSynthDesign(st.synthDesign)))
            put("pianoRoll", prArr)
            put("studioMixer", mixArr)
            put("timestamp", System.currentTimeMillis())
        }.toString()
    }

    fun importProjectJson(json: String): Boolean {
        return try {
            val o = JSONObject(json)
            val pTone = SynthCatalog.findById(o.optString("primaryToneId", _uiState.value.primaryTone.id))
            val sTone = SynthCatalog.findById(o.optString("secondaryToneId", _uiState.value.secondaryTone.id))
            val mode = runCatching { PlayMode.valueOf(o.optString("playMode")) }.getOrDefault(PlayMode.SINGLE)
            val fx = o.optJSONObject("effects")?.let { repository.decodeEffects(it.toString()) } ?: _uiState.value.effects
            val sd = o.optJSONObject("synthDesign")?.let { repository.decodeSynthDesign(it.toString()) } ?: _uiState.value.synthDesign
            val rId = o.optString("rhythmId", _uiState.value.selectedRhythm.id)
            val rhythm = SynthCatalog.defaultRhythms.firstOrNull { it.id == rId } ?: _uiState.value.selectedRhythm
            val prList = o.optJSONArray("pianoRoll")?.let { arr ->
                List(arr.length()) { idx ->
                    val n = arr.getJSONObject(idx)
                    PianoRollNote(
                        id = nextPianoRollId++,
                        midi = n.optInt("midi", 60),
                        startStep = n.optInt("startStep", 0),
                        lengthSteps = n.optInt("lengthSteps", 1),
                        velocity = n.optDouble("velocity", 0.8).toFloat(),
                        trackIndex = n.optInt("trackIndex", 0)
                    )
                }
            } ?: _uiState.value.pianoRollNotes
            val mixer = o.optJSONArray("studioMixer")?.let { arr ->
                List(arr.length()) { idx ->
                    val t = arr.getJSONObject(idx)
                    TrackMixerState(
                        id = t.optInt("id", idx),
                        name = t.optString("name", "Track ${idx + 1}"),
                        volume = t.optDouble("volume", 1.0).toFloat(),
                        muted = t.optBoolean("muted", false),
                        solo = t.optBoolean("solo", false)
                    )
                }
            } ?: _uiState.value.studioTracks
            audioEngine.updateEffects(fx)
            audioEngine.updateSynthDesign(sd)
            syncStudioTrackGains(mixer)
            _uiState.update {
                it.copy(
                    primaryTone = pTone,
                    secondaryTone = sTone,
                    activeCategory = pTone.category,
                    presetName = pTone.name,
                    playMode = mode,
                    splitNote = o.optInt("splitNote", it.splitNote),
                    octaveShift = o.optInt("octaveShift", it.octaveShift),
                    transpose = o.optInt("transpose", it.transpose),
                    bpm = o.optInt("bpm", it.bpm).coerceIn(40, 220),
                    timeSignature = o.optString("timeSignature", it.timeSignature),
                    swingPct = o.optInt("swingPct", it.swingPct),
                    selectedRhythm = rhythm,
                    effects = fx,
                    synthDesign = sd,
                    pianoRollNotes = prList,
                    studioTracks = mixer
                )
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun exportProjectToUri(uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val json = buildFullProjectJson()
            val ok = withContext(Dispatchers.IO) {
                try {
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray())
                    } != null
                } catch (_: Exception) {
                    false
                }
            }
            postToast(if (ok) "Exported project JSON" else "Project export failed")
        }
    }

    fun importProjectFromUri(uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val json = withContext(Dispatchers.IO) {
                try {
                    app.contentResolver.openInputStream(uri)?.use { String(it.readBytes()) }
                } catch (_: Exception) {
                    null
                }
            }
            if (json != null && importProjectJson(json)) {
                postToast("Imported workstation project!")
            } else {
                postToast("Invalid project file")
            }
        }
    }

    private fun maybeAutoBackup() {
        if (!_uiState.value.settings.autoBackupEnabled) return
        repository.saveCrashRecoverySnapshot(buildFullProjectJson())
        _uiState.update { it.copy(lastAutosaveMs = System.currentTimeMillis()) }
    }

    fun onAudioFocusChanged(focusChange: Int) {
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                audioEngine.focusDuckGain = 0.25f
            }
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                audioEngine.focusDuckGain = 0f
                if (_uiState.value.isRhythmPlaying) _uiState.update { it.copy(isRhythmPaused = true) }
                if (_uiState.value.isSongPlaying) _uiState.update { it.copy(songPaused = true) }
                audioEngine.panic()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                audioEngine.focusDuckGain = 1.0f
            }
        }
    }

    fun onAppLifecycleChanged(isForeground: Boolean) {
        if (isForeground) {
            audioEngine.start()
            refreshAudioOutputRoute()
        } else {
            // Always auto-save unfinished workspace state locally when leaving the app
            runCatching {
                repository.saveCrashRecoverySnapshot(buildFullProjectJson())
                _uiState.update { it.copy(lastAutosaveMs = System.currentTimeMillis()) }
            }
            if (!_uiState.value.settings.backgroundAudio) {
                if (_uiState.value.isRhythmPlaying) stopRhythm()
                if (_uiState.value.isSongPlaying) stopSongPlayback()
                audioEngine.panic()
                audioEngine.stop()
            }
        }
    }

    fun refreshAudioOutputRoute() {
        val mgr = getApplication<Application>().getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val route = if (mgr == null) {
            "Audio Device Unavailable"
        } else {
            val outputs = mgr.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val bt = outputs.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    (Build.VERSION.SDK_INT >= 31 && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
            }
            val usb = outputs.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
            }
            val wired = outputs.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
            }
            when {
                usb != null -> "USB Audio (${usb.productName})"
                bt != null -> "Bluetooth Audio (${bt.productName})"
                wired != null -> "Wired Headphones"
                else -> "Built-in Speaker"
            }
        }
        _uiState.update { it.copy(audioOutputRoute = route) }
    }

    fun triggerCrashRecoverySnapshot() {
        val json = buildFullProjectJson()
        repository.saveCrashRecoverySnapshot(json)
        _uiState.update { it.copy(lastAutosaveMs = System.currentTimeMillis()) }
        postToast("Workspace backup snapshot saved")
    }

    // --- SETTINGS ---
    fun updateSettings(transform: (SynthSettings) -> SynthSettings) {
        val next = transform(_uiState.value.settings)
        repository.saveSettings(next)
        audioEngine.maxPolyphony = next.polyphony
        midiEngine.midiChannelFilter = next.midiRxChannel
        midiEngine.midiOutputChannel = next.midiTxChannel
        if (next.sampleRate != audioEngine.sampleRate || next.bufferFrames != audioEngine.bufferFrames) {
            audioEngine.reconfigure(next.sampleRate, next.bufferFrames)
        }
        _uiState.update { it.copy(settings = next) }
    }

    fun resetAllSettings() {
        val defaults = repository.resetSettings()
        audioEngine.maxPolyphony = defaults.polyphony
        midiEngine.midiChannelFilter = defaults.midiRxChannel
        midiEngine.midiOutputChannel = defaults.midiTxChannel
        audioEngine.reconfigure(defaults.sampleRate, defaults.bufferFrames)
        _uiState.update { it.copy(settings = defaults) }
        postToast("Settings reset to factory defaults")
    }

    fun refreshStorageStats() {
        val (recB, sampB) = repository.getStorageStats()
        val packB = packManager.getInstalledPacksTotalBytes()
        val availB = packManager.getAvailableDeviceBytes()
        _uiState.update {
            it.copy(
                recordingsBytes = recB,
                samplesBytes = sampB,
                packStorageBytes = packB,
                availableStorageBytes = availB
            )
        }
    }
}
