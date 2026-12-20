package com.example.ui

import android.app.Application
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ArpPattern
import com.example.audio.AudioPadItem
import com.example.audio.EffectsConfig
import com.example.audio.MidiEngine
import com.example.audio.MidiEventRecord
import com.example.audio.MusicTheory
import com.example.audio.MusicalScale
import com.example.audio.PadSoundType
import com.example.audio.PlayMode
import com.example.audio.PresetCategory
import com.example.audio.RhythmPattern
import com.example.audio.SynthAudioEngine
import com.example.audio.SynthCatalog
import com.example.audio.SynthTone
import com.example.audio.ToneCategory
import com.example.audio.VelocityCurve
import com.example.data.AiComposerRepository
import com.example.data.AiCompositionResult
import com.example.data.MidiMappingEntity
import com.example.data.PadPresetEntity
import com.example.data.RecordingEntity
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow

enum class AppSection(val label: String, val shortLabel: String) {
    HOME("Home", "HOME"),
    KEYBOARD("Keyboard", "KEYS"),
    INSTRUMENTS("Instruments", "TONES"),
    SOUND_EDITOR("Sound Editor", "EDIT"),
    AUDIO_PADS("Audio Pads", "PADS"),
    RHYTHM("Rhythm", "RHYTHM"),
    RECORDING_STUDIO("Studio", "REC"),
    MIDI("MIDI", "MIDI"),
    SOUND_LIBRARY("Library", "LIB"),
    AI_COMPOSER("AI Studio", "AI"),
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
    val splitNote: Int = 60, // C4
    val octaveShift: Int = 0, // -3..+3
    val transpose: Int = 0,   // -12..+12
    val sustainOn: Boolean = false,
    val chordModeOn: Boolean = false,
    val chordTypeIndex: Int = 0, // index into MusicTheory.libraryChords
    val arpPattern: ArpPattern = ArpPattern.OFF,
    val scaleLock: MusicalScale = MusicalScale.CHROMATIC,
    val scaleRootPc: Int = 0, // C
    val keyLockEnabled: Boolean = false,
    val immersiveKeyboard: Boolean = false,
    val keyWidthScale: Float = 1.0f, // 0.7..1.6
    val baseVelocity: Float = 0.82f,
    val pitchBend: Float = 0f, // -1..+1
    val modWheel: Float = 0f,  // 0..1
    val effects: EffectsConfig = EffectsConfig(),
    val activeNotes: Set<Int> = emptySet(),
    val detectedChord: String = "--",
    val detectedScales: List<String> = listOf("Play 3+ distinct notes"),
    val highlightedGuideNotes: Set<Int> = emptySet(),
    val pads: List<AudioPadItem> = SynthCatalog.defaultPads,
    val activePadIndices: Set<Int> = emptySet(),
    val selectedRhythm: RhythmPattern = SynthCatalog.defaultRhythms.first(),
    val isRhythmPlaying: Boolean = false,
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
    val customSampleName: String? = null,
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
    private var arpStepIdx = 0
    private var recordedMidiEvents = mutableListOf<MidiEventRecord>()
    private var recordStartMs = 0L

    init {
        audioEngine.start()
        audioEngine.updateEffects(_uiState.value.effects)
        refreshStorageStats()
        viewModelScope.launch {
            delay(350)
            repository.seedDefaultFavoritesIfEmpty(favoriteToneIds.value)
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
        viewModelScope.launch {
            repository.toggleFavorite(toneId, isFav)
        }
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
    fun setChordType(idx: Int) = _uiState.update {
        it.copy(chordTypeIndex = idx.coerceIn(0, MusicTheory.libraryChords.lastIndex))
    }

    fun setScaleLock(scale: MusicalScale) = _uiState.update { it.copy(scaleLock = scale) }
    fun setScaleRoot(pc: Int) = _uiState.update { it.copy(scaleRootPc = ((pc % 12) + 12) % 12) }
    fun toggleKeyLock() = _uiState.update { it.copy(keyLockEnabled = !it.keyLockEnabled) }

    fun setArpPattern(pattern: ArpPattern) {
        _uiState.update { it.copy(arpPattern = pattern) }
        if (pattern == ArpPattern.OFF) {
            stopArp()
        } else {
            ensureArpRunning()
        }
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

    fun updateEffects(transform: (EffectsConfig) -> EffectsConfig) {
        val updated = transform(_uiState.value.effects)
        audioEngine.updateEffects(updated)
        _uiState.update { it.copy(effects = updated) }
    }

    fun panicAllNotes() {
        audioEngine.panic()
        activeArpPool.clear()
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
            chord.intervals.map { (target + it).coerceIn(21, 108) }
        } else {
            listOf(target)
        }

        if (st.arpPattern != ArpPattern.OFF) {
            activeArpPool.addAll(notesToPlay)
            ensureArpRunning()
        } else {
            notesToPlay.forEach { n -> triggerMidiNoteOn(n, curvedVel, sendOut = true) }
        }

        _uiState.update {
            val merged = it.activeNotes + rawMidiNote
            recentPitchClasses.add(((target % 12) + 12) % 12)
            while (recentPitchClasses.size > 7) {
                recentPitchClasses.iterator().let { iter -> iter.next(); iter.remove() }
            }
            it.copy(
                activeNotes = merged,
                detectedChord = MusicTheory.detectChord(
                    (it.activeNotes + notesToPlay).map { m -> (m + it.transpose).coerceIn(21, 108) }.toSet()
                        .let { _ -> notesToPlay.toSet() + it.activeNotes }
                ),
                detectedScales = MusicTheory.detectScaleCandidates(recentPitchClasses)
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
            chord.intervals.map { (target + it).coerceIn(21, 108) }
        } else {
            listOf(target)
        }

        if (st.arpPattern != ArpPattern.OFF) {
            activeArpPool.removeAll(notesToStop.toSet())
        } else {
            notesToStop.forEach { n -> triggerMidiNoteOff(n, sendOut = true) }
        }

        _uiState.update {
            val remaining = it.activeNotes - rawMidiNote
            it.copy(
                activeNotes = remaining,
                detectedChord = MusicTheory.detectChord(remaining)
            )
        }
    }

    private fun triggerMidiNoteOn(midiNote: Int, velocity: Float, sendOut: Boolean) {
        val st = _uiState.value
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

    // --- RHYTHM & ACCOMPANIMENT ---
    fun selectRhythm(pattern: RhythmPattern) {
        _uiState.update {
            it.copy(selectedRhythm = pattern, bpm = pattern.bpm, timeSignature = pattern.timeSignature)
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

    fun toggleRhythmPlayback() {
        if (_uiState.value.isRhythmPlaying) stopRhythm() else startRhythm()
    }

    fun startRhythm() {
        if (rhythmJob?.isActive == true) return
        _uiState.update { it.copy(isRhythmPlaying = true, currentStep = 0) }
        rhythmJob = viewModelScope.launch {
            var step = 0
            while (isActive && _uiState.value.isRhythmPlaying) {
                val st = _uiState.value
                val totalSteps = when (st.timeSignature) {
                    "3/4" -> 12
                    "6/8" -> 12
                    "7/8" -> 14
                    else -> 16
                }
                val sIdx = step % totalSteps
                _uiState.update { it.copy(currentStep = sIdx) }
                st.selectedRhythm.tracks.forEach { row ->
                    if (sIdx < row.steps.size && row.steps[sIdx]) {
                        audioEngine.triggerDrum(row.soundType, volume = 0.85f, fxSend = 0.16f)
                    }
                }
                if (st.metronomeOn && sIdx % 4 == 0) {
                    audioEngine.triggerMetronome(accent = sIdx == 0)
                }
                val sixteenthMs = (60_000L / (st.bpm.coerceIn(40, 220) * 4L)).coerceAtLeast(45L)
                delay(sixteenthMs)
                step = (step + 1) % totalSteps
            }
        }
    }

    fun stopRhythm() {
        rhythmJob?.cancel()
        rhythmJob = null
        _uiState.update { it.copy(isRhythmPlaying = false, currentStep = -1) }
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
                    audioEngine.loadCustomWavBytes(bytes)
                } catch (_: Exception) {
                    false
                }
            }
            if (loaded) {
                _uiState.update { it.copy(customSampleName = uri.lastPathSegment ?: "Custom WAV", presetName = "User Sample") }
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

    // --- AI CHORD / MELODY COMPOSER ---
    fun generateAiComposition(mode: String, keyRoot: String, scaleName: String, styleMood: String) {
        viewModelScope.launch {
            _aiState.value = AiComposerUiState.Loading
            try {
                val result = aiRepository.generateIdea(
                    mode = mode,
                    keyRoot = keyRoot,
                    scaleName = scaleName,
                    styleMood = styleMood,
                    currentChord = _uiState.value.detectedChord
                )
                _aiState.value = AiComposerUiState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SynthViewModel", "AI Composer failed", e)
                _aiState.value = AiComposerUiState.Error(
                    e.localizedMessage ?: "AI suggestion failed. Verify internet connection and try again."
                )
            }
        }
    }

    fun auditionChordSymbol(symbol: String) {
        val midiNotes = MusicTheory.parseChordSymbolToMidi(symbol, octave = 4)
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
