package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Workstation-grade zero-GC low-latency stereo polyphonic DSP synthesizer engine.
 * Supports:
 * - Multi-sample + Virtual Analog + FM + Wavetable + Additive + Subtractive + Granular engines
 * - Osc Sync, Ring Mod, Unison, LFO Matrix, Filter Envelope, Key-Release & Pedal mechanical noise
 * - Extended FX rack (LPF/HPF/BPF, Conv/Hall/Room/Plate Reverb, Tape/Ping-Pong/Multi-Tap Delay,
 *   Auto-Wah, Bit Crusher, Lo-Fi, Cabinet Sim, Exciter, Transient Shaper, Noise Gate, Limiter, 3-Band EQ)
 * - Real-time Telemetry: Oscilloscope, 24-band Spectrum Analyzer, L/R Peak, RMS, Stereo Correlation, CPU %
 * - Editable Custom Sample Workshop (trim, normalize, fade, reverse, loop, mic capture)
 */
class SynthAudioEngine(
    initialSampleRate: Int = 48000,
    initialBufferFrames: Int = 256
) {
    companion object {
        private const val TWO_PI = (2.0 * PI).toFloat()
        private const val MAX_VOICES = 32
        private const val MAX_PERC_VOICES = 12
        private const val MAX_DELAY_SECONDS = 1.0f
        private const val CHORUS_BUF_SIZE = 4096
        private const val FLANGER_BUF_SIZE = 2048
        private const val SCOPE_SIZE = 128
        private const val SPECTRUM_BANDS = 24
    }

    @Volatile var sampleRate: Int = initialSampleRate
        private set
    @Volatile var bufferFrames: Int = initialBufferFrames
        private set
    @Volatile var maxPolyphony: Int = 24
    @Volatile var keyboardVolume: Float = 1.0f
    @Volatile var drumVolume: Float = 0.90f
    @Volatile var bassVolume: Float = 0.85f
    @Volatile var accompVolume: Float = 0.72f
    @Volatile var studioKeysGain: Float = 1.0f
    @Volatile var studioLayerGain: Float = 1.0f
    @Volatile var studioDrumsGain: Float = 1.0f
    @Volatile var studioOverdubGain: Float = 1.0f
    @Volatile var focusDuckGain: Float = 1.0f

    @Volatile private var effects = EffectsConfig()
    @Volatile private var synthDesign = SynthDesignConfig()
    @Volatile private var pitchBendSemis: Float = 0f
    @Volatile private var modWheel: Float = 0f
    @Volatile private var sustainPedal: Boolean = false
    @Volatile private var aftertouch: Float = 0f
    @Volatile private var lastNoteFreqHz: Float = 0f

    private val voiceLock = ReentrantLock()
    private val running = AtomicBoolean(false)
    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    private val _activeVoicesCount = MutableStateFlow(0)
    val activeVoicesCount: StateFlow<Int> = _activeVoicesCount.asStateFlow()

    private val _peakLevel = MutableStateFlow(0f)
    val peakLevel: StateFlow<Float> = _peakLevel.asStateFlow()

    private val _telemetry = MutableStateFlow(AudioTelemetry())
    val telemetry: StateFlow<AudioTelemetry> = _telemetry.asStateFlow()

    private val _audioError = MutableStateFlow<String?>(null)
    val audioError: StateFlow<String?> = _audioError.asStateFlow()

    // Live audio WAV recording buffer + crash-safe temp file stream
    private val isRecordingAudio = AtomicBoolean(false)
    private val isRecordingPaused = AtomicBoolean(false)
    private val recordLock = ReentrantLock()
    private var recordedPcm = ByteArrayOutputStream()
    private val recordedSampleFrames = AtomicInteger(0)
    private var tempRecordingFile: File? = null
    private var tempMetaFile: File? = null
    private var tempPcmOut: BufferedOutputStream? = null

    // Editable custom sample workshop buffer
    @Volatile private var customSampleData: FloatArray? = null
    @Volatile private var customSampleRate: Int = 44100
    @Volatile var customSampleRootMidi: Int = 60
    @Volatile var customLoopEnabled: Boolean = false
    @Volatile var customLoopStartNorm: Float = 0.2f
    @Volatile var customLoopEndNorm: Float = 0.85f
    @Volatile var customSpeedRatio: Float = 1.0f
    @Volatile var useCustomSample: Boolean = false

    private val _sampleWaveform = MutableStateFlow<FloatArray>(FloatArray(0))
    val sampleWaveform: StateFlow<FloatArray> = _sampleWaveform.asStateFlow()

    // Loaded wavetable frames for downloaded expansion sound packs (toneId -> 3 layers * 512 floats)
    private val loadedPackWavetables = ConcurrentHashMap<String, FloatArray>()

    fun installPackWavetables(map: Map<String, FloatArray>) {
        if (map.isNotEmpty()) loadedPackWavetables.putAll(map)
    }

    fun removePackWavetables(toneIds: List<String>) {
        toneIds.forEach { loadedPackWavetables.remove(it) }
    }

    private var roundRobinIdx = 0
    private var rngState = 0x13579BDF

    private fun nextNoise(): Float {
        rngState = rngState xor (rngState shl 13)
        rngState = rngState xor (rngState ushr 17)
        rngState = rngState xor (rngState shl 5)
        return (rngState.toFloat() / Int.MAX_VALUE.toFloat())
    }

    private enum class EnvStage { IDLE, ATTACK, DECAY, SUSTAIN, RELEASE }

    private class Voice {
        var active = false
        var midiNote = 60
        var velocity = 0.8f
        var frequency = 440f
        var tone: SynthTone = SynthCatalog.tones.first()
        var stage = EnvStage.IDLE
        var env = 0f
        var sustainHeld = false
        var age = 0L
        var pan = 0f
        var phase1 = 0f
        var phase2 = 0f
        var phase3 = 0f
        var phase4 = 0f
        var phaseMod = 0f
        var lfoPhase = 0f
        var lpState = 0f
        var samplePos = 0.0
        var isCustomSample = false
        var clickEnv = 0f
        var releaseClickEnv = 0f
        var noteGain = 0f
        var toneDecayRate = 1f
        var isReleased = false
        var rrDetune = 1f
        var grainPhase = 0f
        var isKeyboardVoice = true
    }

    private class PercVoice {
        var active = false
        var soundType: PadSoundType = PadSoundType.KICK_808
        var volume = 0.85f
        var pitchRatio = 1f
        var fxSend = 0.25f
        var phase = 0f
        var phase2 = 0f
        var ageSamples = 0
        var durationSamples = 24000
        var prevNoise = 0f
    }

    private val voices = Array(MAX_VOICES) { Voice() }
    private val percVoices = Array(MAX_PERC_VOICES) { PercVoice() }
    private var voiceAgeCounter = 0L

    // Filter & EQ states
    private var svfLowL = 0f; private var svfBandL = 0f
    private var svfLowR = 0f; private var svfBandR = 0f
    private var eqLowL = 0f; private var eqHighL = 0f
    private var eqLowR = 0f; private var eqHighR = 0f
    private var cabStateL = 0f; private var cabStateR = 0f

    // Delay / Chorus / Flanger / Phaser
    private var delayBufL = FloatArray(48000)
    private var delayBufR = FloatArray(48000)
    private var delayIdx = 0
    private val chorusBufL = FloatArray(CHORUS_BUF_SIZE)
    private val chorusBufR = FloatArray(CHORUS_BUF_SIZE)
    private var chorusIdx = 0
    private var chorusLfoPhase = 0f
    private val flangerBufL = FloatArray(FLANGER_BUF_SIZE)
    private val flangerBufR = FloatArray(FLANGER_BUF_SIZE)
    private var flangerIdx = 0
    private var flangerLfoPhase = 0f
    private var phaserPhase = 0f
    private var phaserL = FloatArray(4)
    private var phaserR = FloatArray(4)
    private var wahPhase = 0f
    private var bitHoldL = 0f; private var bitHoldR = 0f; private var bitCounter = 0

    // Schroeder Reverb banks
    private val combDelaysL = intArrayOf(1557, 1617, 1491, 1422)
    private val combDelaysR = intArrayOf(1617 + 23, 1557 + 19, 1422 + 29, 1491 + 17)
    private var combBufsL = Array(4) { FloatArray(combDelaysL[it]) }
    private var combBufsR = Array(4) { FloatArray(combDelaysR[it]) }
    private var combIdxL = IntArray(4)
    private var combIdxR = IntArray(4)
    private val apDelays = intArrayOf(225, 556)
    private var apBufsL = Array(2) { FloatArray(apDelays[it]) }
    private var apBufsR = Array(2) { FloatArray(apDelays[it] + 19) }
    private var apIdxL = IntArray(2)
    private var apIdxR = IntArray(2)

    private var tremoloPhase = 0f
    private var compEnv = 1f
    private var transientEnv = 0f
    private var pedalNoiseEnv = 0f

    // Loop pad scheduler
    private val activeLoopPads = mutableSetOf<Int>()
    private val loopPadSamples = IntArray(16)
    private val loopPadConfigs = arrayOfNulls<AudioPadItem>(16)

    // Metronome click trigger
    @Volatile private var metronomeTrigger = 0

    // Pre-allocated telemetry buffers (zero-GC)
    private val scopeRing = FloatArray(SCOPE_SIZE)
    private val spectrumWork = FloatArray(SPECTRUM_BANDS)
    private val spectrumBandStates = FloatArray(SPECTRUM_BANDS)

    fun start() {
        if (running.getAndSet(true)) return
        _audioError.value = null
        val sr = sampleRate
        val delayLen = max(48000, (sr * MAX_DELAY_SECONDS).toInt())
        delayBufL = FloatArray(delayLen)
        delayBufR = FloatArray(delayLen)

        val minBufBytes = AudioTrack.getMinBufferSize(
            sr,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(bufferFrames * 4 * 2)
        val requestedBytes = (bufferFrames * 4 * 3).coerceAtLeast(minBufBytes)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sr)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(requestedBytes)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build()
        } catch (e: Exception) {
            _audioError.value = "Audio engine fallback: ${e.localizedMessage}"
            try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sr)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(minBufBytes)
                    .build()
            } catch (e2: Exception) {
                running.set(false)
                _audioError.value = "Unable to start audio output: ${e2.localizedMessage}"
                return
            }
        }

        audioTrack = track
        track.play()

        audioThread = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            val framesPerBlock = bufferFrames.coerceIn(128, 1024)
            val pcmShort = ShortArray(framesPerBlock * 2)
            val recordBytes = ByteArray(framesPerBlock * 4)
            var uiCounter = 0

            while (running.get()) {
                val t0 = System.nanoTime()
                val telemetrySnapshot = renderBlock(pcmShort, framesPerBlock)
                val renderNs = System.nanoTime() - t0
                val budgetNs = (framesPerBlock * 1_000_000_000L) / sr
                val cpuPct = ((renderNs.toFloat() / budgetNs.coerceAtLeast(1L)) * 100f).coerceIn(0f, 100f)

                try {
                    track.write(pcmShort, 0, pcmShort.size)
                } catch (_: Exception) {
                    break
                }

                if (isRecordingAudio.get() && !isRecordingPaused.get()) {
                    var bi = 0
                    for (i in pcmShort.indices) {
                        val s = pcmShort[i].toInt()
                        recordBytes[bi++] = (s and 0xFF).toByte()
                        recordBytes[bi++] = ((s ushr 8) and 0xFF).toByte()
                    }
                    recordLock.withLock {
                        val stream = tempPcmOut
                        if (stream != null) {
                            runCatching { stream.write(recordBytes, 0, recordBytes.size) }
                        } else {
                            recordedPcm.write(recordBytes, 0, recordBytes.size)
                        }
                        recordedSampleFrames.addAndGet(framesPerBlock)
                    }
                }

                uiCounter++
                if (uiCounter >= 4) {
                    uiCounter = 0
                    val pk = max(telemetrySnapshot.peakL, telemetrySnapshot.peakR)
                    _peakLevel.value = pk
                    _activeVoicesCount.value = telemetrySnapshot.activeVoices
                    _telemetry.value = telemetrySnapshot.copy(cpuLoadPct = cpuPct)
                }
            }
        }, "RedStageAudioDSP").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        if (!running.getAndSet(false)) return
        audioThread?.join(500)
        audioThread = null
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }

    fun reconfigure(newSampleRate: Int, newBufferFrames: Int) {
        if (newSampleRate == sampleRate && newBufferFrames == bufferFrames && running.get()) return
        val wasRunning = running.get()
        stop()
        sampleRate = newSampleRate.coerceIn(22050, 48000)
        bufferFrames = newBufferFrames.coerceIn(128, 1024)
        if (wasRunning) start()
    }

    fun updateEffects(config: EffectsConfig) {
        effects = config
    }

    fun updateSynthDesign(config: SynthDesignConfig) {
        synthDesign = config
    }

    fun setPitchBend(semis: Float) {
        pitchBendSemis = semis.coerceIn(-2f, 2f)
    }

    fun setModWheel(value: Float) {
        modWheel = value.coerceIn(0f, 1f)
    }

    fun setAftertouch(value: Float) {
        aftertouch = value.coerceIn(0f, 1f)
    }

    fun setSustain(enabled: Boolean) {
        if (enabled != sustainPedal && synthDesign.pedalNoise > 0.02f) {
            pedalNoiseEnv = synthDesign.pedalNoise * 0.4f
        }
        sustainPedal = enabled
        if (!enabled) {
            voiceLock.withLock {
                for (v in voices) {
                    if (v.active && v.sustainHeld) {
                        v.sustainHeld = false
                        v.stage = EnvStage.RELEASE
                        v.isReleased = true
                        v.releaseClickEnv = synthDesign.keyReleaseNoise * 0.45f
                    }
                }
            }
        }
    }

    fun noteOn(
        midiNote: Int,
        velocity: Float,
        tone: SynthTone,
        gainMultiplier: Float = 1.0f,
        isKeyboardVoice: Boolean = true
    ) {
        val vel = velocity.coerceIn(0.08f, 1f)
        val sd = synthDesign
        voiceLock.withLock {
            var chosen: Voice? = voices.firstOrNull { it.active && it.midiNote == midiNote && it.tone.id == tone.id }
            if (chosen == null) chosen = voices.firstOrNull { !it.active }
            if (chosen == null) {
                val pool = voices.take(maxPolyphony.coerceIn(4, MAX_VOICES))
                chosen = when (sd.voiceStealPolicy) {
                    VoiceStealPolicy.OLDEST -> pool.filter { it.isReleased }.minByOrNull { it.age } ?: pool.minByOrNull { it.age }
                    VoiceStealPolicy.QUIETEST -> pool.minByOrNull { it.env }
                    VoiceStealPolicy.LOWEST -> pool.minByOrNull { it.midiNote }
                } ?: voices.first()
            }
            val rrFactor = if (sd.roundRobinEnabled) {
                roundRobinIdx = (roundRobinIdx + 1) % 4
                1f + (roundRobinIdx - 1.5f) * 0.0014f
            } else 1f
            val freq = MusicTheory.midiToFrequency(midiNote + effects.pitchShiftSemis) * rrFactor
            lastNoteFreqHz = freq
            chosen.apply {
                active = true
                this.midiNote = midiNote
                this.velocity = vel
                this.tone = tone
                frequency = freq
                stage = EnvStage.ATTACK
                env = max(env * 0.15f, 0f)
                sustainHeld = false
                isReleased = false
                age = ++voiceAgeCounter
                pan = ((midiNote - 60).toFloat() / 36f).coerceIn(-0.65f, 0.65f)
                phase1 = 0f
                phase2 = 0.25f
                phase3 = 0.5f
                phase4 = 0.75f
                phaseMod = 0f
                clickEnv = 1f
                releaseClickEnv = 0f
                grainPhase = 0f
                rrDetune = rrFactor
                samplePos = 0.0
                isCustomSample = useCustomSample && customSampleData != null && isKeyboardVoice
                this.isKeyboardVoice = isKeyboardVoice
                noteGain = (0.38f + vel * 0.62f) * gainMultiplier
                toneDecayRate = (1.35f - ((midiNote - 24).toFloat() / 72f) * 0.75f).coerceIn(0.55f, 1.85f)
            }
        }
    }

    fun noteOff(midiNote: Int, toneId: String? = null) {
        val relNoise = synthDesign.keyReleaseNoise
        voiceLock.withLock {
            for (v in voices) {
                if (v.active && v.midiNote == midiNote && (toneId == null || v.tone.id == toneId)) {
                    if (sustainPedal) {
                        v.sustainHeld = true
                    } else if (v.stage != EnvStage.RELEASE) {
                        v.stage = EnvStage.RELEASE
                        v.isReleased = true
                        v.releaseClickEnv = relNoise * 0.35f
                    }
                }
            }
        }
    }

    fun allNotesOff() {
        voiceLock.withLock {
            for (v in voices) {
                if (v.active) {
                    v.sustainHeld = false
                    v.stage = EnvStage.RELEASE
                    v.isReleased = true
                }
            }
            activeLoopPads.clear()
        }
    }

    fun panic() {
        voiceLock.withLock {
            for (v in voices) {
                v.active = false
                v.env = 0f
                v.stage = EnvStage.IDLE
            }
            for (pv in percVoices) pv.active = false
            activeLoopPads.clear()
        }
    }

    fun triggerPad(pad: AudioPadItem) {
        if (pad.isLoop) {
            voiceLock.withLock {
                if (pad.index in activeLoopPads) {
                    activeLoopPads.remove(pad.index)
                } else {
                    loopPadConfigs[pad.index] = pad
                    loopPadSamples[pad.index] = 0
                    activeLoopPads.add(pad.index)
                    triggerPercInternal(pad.soundType, pad.volume, pad.pitchSemi, pad.fxSend)
                }
            }
        } else {
            voiceLock.withLock {
                triggerPercInternal(pad.soundType, pad.volume, pad.pitchSemi, pad.fxSend)
            }
        }
    }

    fun triggerDrum(soundType: PadSoundType, volume: Float = 0.85f, pitchSemi: Int = 0, fxSend: Float = 0.22f) {
        voiceLock.withLock {
            triggerPercInternal(soundType, volume, pitchSemi, fxSend)
        }
    }

    fun triggerMetronome(accent: Boolean) {
        metronomeTrigger = if (accent) 1 else 2
    }

    private fun triggerPercInternal(soundType: PadSoundType, volume: Float, pitchSemi: Int, fxSend: Float) {
        val pv = percVoices.firstOrNull { !it.active } ?: percVoices.maxByOrNull { it.ageSamples } ?: return
        val sr = sampleRate
        pv.active = true
        pv.soundType = soundType
        pv.volume = volume.coerceIn(0f, 1f)
        pv.pitchRatio = 2.0.pow(pitchSemi / 12.0).toFloat()
        pv.fxSend = fxSend
        pv.phase = 0f
        pv.phase2 = 0f
        pv.ageSamples = 0
        pv.prevNoise = 0f
        pv.durationSamples = when (soundType) {
            PadSoundType.HIHAT_CLOSED, PadSoundType.SHAKER -> (sr * 0.09f).toInt()
            PadSoundType.CLAP_HALL, PadSoundType.SNARE_CRISPY -> (sr * 0.24f).toInt()
            PadSoundType.HIHAT_OPEN, PadSoundType.TABLA_NA -> (sr * 0.42f).toInt()
            PadSoundType.KICK_STAGE, PadSoundType.DHOL_TREBLE, PadSoundType.TOM_HIGH -> (sr * 0.34f).toInt()
            PadSoundType.KICK_808, PadSoundType.DHOL_BASS, PadSoundType.TABLA_DHA, PadSoundType.TOM_LOW -> (sr * 0.56f).toInt()
            PadSoundType.CRASH_CYM -> (sr * 1.15f).toInt()
            PadSoundType.CHORD_HIT_MAJ -> (sr * 0.65f).toInt()
            PadSoundType.TANPURA_LOOP -> (sr * 2.4f).toInt()
            PadSoundType.DHAMSA -> (sr * 0.68f).toInt()
            PadSoundType.MADOL -> (sr * 0.34f).toInt()
            PadSoundType.DHAK -> (sr * 0.48f).toInt()
            PadSoundType.DHOLAK_BASS -> (sr * 0.42f).toInt()
            PadSoundType.DHOLAK_TREB -> (sr * 0.24f).toInt()
            PadSoundType.MANJIRA -> (sr * 0.38f).toInt()
            PadSoundType.CHENDA -> (sr * 0.36f).toInt()
        }
    }

    // --- RECORDING (PAUSE / RESUME / CRASH-SAFE STREAMING) ---
    fun startAudioRecording(
        tempPcm: File? = null,
        metaFile: File? = null,
        metaJson: String? = null
    ) {
        recordLock.withLock {
            runCatching { tempPcmOut?.close() }
            tempPcmOut = null
            tempRecordingFile = tempPcm
            tempMetaFile = metaFile
            recordedPcm = ByteArrayOutputStream()
            recordedSampleFrames.set(0)
            if (tempPcm != null) {
                runCatching {
                    tempPcm.parentFile?.mkdirs()
                    tempPcmOut = BufferedOutputStream(FileOutputStream(tempPcm, false), 16 * 1024)
                    if (metaFile != null && !metaJson.isNullOrBlank()) {
                        metaFile.writeText(metaJson)
                    }
                }
            }
        }
        isRecordingPaused.set(false)
        isRecordingAudio.set(true)
    }

    fun pauseAudioRecording() {
        if (!isRecordingAudio.get()) return
        isRecordingPaused.set(true)
        recordLock.withLock {
            runCatching { tempPcmOut?.flush() }
        }
    }

    fun resumeAudioRecording() {
        if (!isRecordingAudio.get()) return
        isRecordingPaused.set(false)
    }

    fun isAudioRecordingPaused(): Boolean = isRecordingPaused.get()

    fun cancelAudioRecording() {
        isRecordingAudio.set(false)
        isRecordingPaused.set(false)
        recordLock.withLock {
            runCatching { tempPcmOut?.close() }
            tempPcmOut = null
            recordedPcm.reset()
            recordedSampleFrames.set(0)
            runCatching { tempRecordingFile?.delete() }
            runCatching { tempMetaFile?.delete() }
            tempRecordingFile = null
            tempMetaFile = null
        }
    }

    fun stopAudioRecordingToWav(outputFile: File): Long {
        isRecordingAudio.set(false)
        isRecordingPaused.set(false)
        val frames: Int
        val tempFile: File?
        val metaFile: File?
        val memBytes: ByteArray?
        val sr = sampleRate
        recordLock.withLock {
            runCatching {
                tempPcmOut?.flush()
                tempPcmOut?.close()
            }
            tempPcmOut = null
            tempFile = tempRecordingFile
            metaFile = tempMetaFile
            tempRecordingFile = null
            tempMetaFile = null
            frames = recordedSampleFrames.get()
            recordedSampleFrames.set(0)
            memBytes = if (tempFile != null && tempFile.exists()) null else recordedPcm.toByteArray()
            recordedPcm.reset()
        }
        outputFile.parentFile?.mkdirs()
        return if (tempFile != null && tempFile.exists()) {
            val durMs = convertPcmFileToWav(tempFile, outputFile, sr, 2, 16)
            runCatching { tempFile.delete() }
            runCatching { metaFile?.delete() }
            durMs
        } else {
            val bytes = memBytes ?: ByteArray(0)
            writeWavFile(outputFile, bytes, sr, 2, 16)
            (frames.toLong() * 1000L) / sr.toLong()
        }
    }

    fun convertPcmFileToWav(
        pcmFile: File,
        outputFile: File,
        sampleRate: Int,
        channels: Int = 2,
        bitsPerSample: Int = 16
    ): Long {
        val rawSize = pcmFile.length().coerceAtLeast(0L)
        val bytesPerFrame = (channels * bitsPerSample) / 8
        val alignedSize = (rawSize / bytesPerFrame) * bytesPerFrame
        val dataBytesInt = alignedSize.coerceAtMost(Int.MAX_VALUE.toLong() - 44L).toInt()
        val byteRate = sampleRate * bytesPerFrame
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(dataBytesInt + 36); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1.toShort()); putShort(channels.toShort())
            putInt(sampleRate); putInt(byteRate); putShort(bytesPerFrame.toShort())
            putShort(bitsPerSample.toShort()); put("data".toByteArray()); putInt(dataBytesInt)
        }.array()
        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { out ->
            out.write(header)
            if (alignedSize > 0L) {
                FileInputStream(pcmFile).use { inp ->
                    val buf = ByteArray(16 * 1024)
                    var remaining = alignedSize
                    while (remaining > 0L) {
                        val toRead = min(buf.size.toLong(), remaining).toInt()
                        val read = inp.read(buf, 0, toRead)
                        if (read <= 0) break
                        out.write(buf, 0, read)
                        remaining -= read
                    }
                }
            }
        }
        val frames = alignedSize / bytesPerFrame.coerceAtLeast(1)
        return (frames * 1000L) / sampleRate.coerceAtLeast(1).toLong()
    }

    // --- SAMPLE WORKSHOP ---
    fun loadRawFloatSample(samples: FloatArray, sr: Int, rootMidi: Int = 60) {
        if (samples.isEmpty()) return
        customSampleData = samples.copyOf()
        customSampleRate = sr.coerceIn(8000, 96000)
        customSampleRootMidi = rootMidi
        useCustomSample = true
        publishSampleWaveform()
    }

    fun loadCustomWavBytes(bytes: ByteArray, rootMidi: Int = 60): Boolean {
        return try {
            if (bytes.size < 44) return false
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val channels = bb.getShort(22).toInt().coerceAtLeast(1)
            val sr = bb.getInt(24).coerceIn(8000, 96000)
            val bits = bb.getShort(34).toInt()
            var dataOffset = 12
            var dataSize = 0
            while (dataOffset + 8 <= bytes.size) {
                val id = String(bytes, dataOffset, 4)
                val sz = bb.getInt(dataOffset + 4)
                if (id == "data") {
                    dataOffset += 8
                    dataSize = min(sz, bytes.size - dataOffset)
                    break
                }
                dataOffset += 8 + sz.coerceAtLeast(0)
            }
            if (dataSize <= 0) return false
            val frameBytes = (bits / 8) * channels
            if (frameBytes <= 0) return false
            val numFrames = min(dataSize / frameBytes, sr * 10)
            val out = FloatArray(numFrames)
            for (i in 0 until numFrames) {
                val pos = dataOffset + i * frameBytes
                out[i] = when (bits) {
                    16 -> bb.getShort(pos) / 32768f
                    24 -> {
                        val b0 = bytes[pos].toInt() and 0xFF
                        val b1 = bytes[pos + 1].toInt() and 0xFF
                        val b2 = bytes[pos + 2].toInt()
                        ((b2 shl 16) or (b1 shl 8) or b0) / 8388608f
                    }
                    else -> ((bytes[pos].toInt() and 0xFF) - 128) / 128f
                }
            }
            customSampleData = out
            customSampleRate = sr
            customSampleRootMidi = rootMidi
            useCustomSample = true
            publishSampleWaveform()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun trimCustomSample(startNorm: Float, endNorm: Float): Boolean {
        val data = customSampleData ?: return false
        val s = (startNorm.coerceIn(0f, 0.9f) * data.size).toInt()
        val e = (endNorm.coerceIn(0.1f, 1f) * data.size).toInt().coerceAtLeast(s + 256).coerceAtMost(data.size)
        customSampleData = data.copyOfRange(s, e)
        publishSampleWaveform()
        return true
    }

    fun normalizeCustomSample(): Boolean {
        val data = customSampleData ?: return false
        val maxAbs = data.maxOfOrNull { abs(it) } ?: 0f
        if (maxAbs < 0.001f) return false
        val scale = 0.96f / maxAbs
        for (i in data.indices) data[i] = (data[i] * scale).coerceIn(-1f, 1f)
        customSampleData = data.copyOf()
        publishSampleWaveform()
        return true
    }

    fun applyFadeCustomSample(fadeInNorm: Float = 0.08f, fadeOutNorm: Float = 0.14f): Boolean {
        val data = customSampleData ?: return false
        val inLen = (data.size * fadeInNorm).toInt().coerceAtLeast(1)
        val outLen = (data.size * fadeOutNorm).toInt().coerceAtLeast(1)
        for (i in 0 until min(inLen, data.size)) {
            data[i] *= (i.toFloat() / inLen)
        }
        for (i in 0 until min(outLen, data.size)) {
            val idx = data.size - 1 - i
            data[idx] *= (i.toFloat() / outLen)
        }
        customSampleData = data.copyOf()
        publishSampleWaveform()
        return true
    }

    fun reverseCustomSample(): Boolean {
        val data = customSampleData ?: return false
        data.reverse()
        customSampleData = data.copyOf()
        publishSampleWaveform()
        return true
    }

    private fun publishSampleWaveform() {
        val data = customSampleData ?: run {
            _sampleWaveform.value = FloatArray(0)
            return
        }
        val bins = 128
        val out = FloatArray(bins)
        val step = max(1, data.size / bins)
        for (b in 0 until bins) {
            var peak = 0f
            val start = b * step
            val end = min(start + step, data.size)
            for (i in start until end) {
                val a = abs(data[i])
                if (a > peak) peak = a
            }
            out[b] = peak
        }
        _sampleWaveform.value = out
    }

    fun estimateLatencyMs(): Float {
        return (bufferFrames * 3f * 1000f) / sampleRate.toFloat()
    }

    internal fun renderTestBuffer(frames: Int = 256): ShortArray {
        val pcm = ShortArray(frames * 2)
        renderBlock(pcm, frames)
        return pcm
    }

    private fun renderBlock(outPcm: ShortArray, frames: Int): AudioTelemetry {
        val sr = sampleRate.toFloat()
        val invSr = 1f / sr
        val fx = effects
        val sd = synthDesign
        val bendRatio = 2.0.pow(pitchBendSemis / 12.0).toFloat()
        val fineRatio = if (fx.fineTuneCents != 0) 2.0.pow(fx.fineTuneCents / 1200.0).toFloat() else 1f
        val masterGain = (fx.masterVolume * fx.expression * focusDuckGain).coerceIn(0f, 1.25f)
        val vibGlobal = (fx.vibratoDepth + modWheel * 0.5f + aftertouch * 0.3f).coerceIn(0f, 1f)

        // Filter coefficients (Chamberlin SVF)
        val baseCut = fx.cutoff.coerceIn(0f, 1f)
        val autoWahSweep = if (fx.autoWah > 0.02f) {
            wahPhase += 2.2f * invSr * frames
            if (wahPhase >= 1f) wahPhase -= 1f
            sin(TWO_PI * wahPhase) * fx.autoWah * 0.35f
        } else 0f
        val cutNorm = (baseCut + autoWahSweep).coerceIn(0.05f, 0.99f)
        val cutoffHz = (110f * (145f).pow(cutNorm)).coerceIn(80f, sr * 0.42f)
        val f = (2f * sin(PI.toFloat() * cutoffHz / sr)).coerceIn(0.01f, 0.92f)
        val q = (1.0f - fx.resonance.coerceIn(0f, 0.90f)).coerceIn(0.10f, 1.0f)

        // Delay params
        val delaySamples = (fx.delayTimeMs * 0.001f * sr).toInt().coerceIn(64, delayBufL.size - 1)
        val delayMix = fx.delayLevel.coerceIn(0f, 0.85f)
        val delayFb = fx.delayFeedback.coerceIn(0f, 0.82f)

        // Reverb params
        val revMix = fx.reverbLevel.coerceIn(0f, 0.88f)
        val revFb = when (fx.reverbType) {
            ReverbType.HALL -> 0.86f
            ReverbType.PLATE -> 0.80f
            ReverbType.ROOM -> 0.68f
            ReverbType.CONVOLUTION -> 0.90f
        }
        val revDamp = when (fx.reverbType) {
            ReverbType.HALL -> 0.25f
            ReverbType.PLATE -> 0.12f
            ReverbType.ROOM -> 0.42f
            ReverbType.CONVOLUTION -> 0.18f
        }

        val eqLowGain = 0.5f + fx.eqLow
        val eqMidGain = 0.5f + fx.eqMid
        val eqHighGain = 0.5f + fx.eqHigh
        val distDrive = 1f + fx.distortion * 12f
        val width = if (fx.monoOutput) 0f else fx.stereoWidth.coerceIn(0f, 1f)
        val bitSkip = (1 + (fx.bitCrusher * 14f).toInt()).coerceAtLeast(1)
        val bitLevels = (2f.pow((16f - fx.bitCrusher * 12f).coerceIn(3f, 16f)))
        val loopPeriod = (sr * 2.2f).toInt()

        var peakL = 0f
        var peakR = 0f
        var sumSq = 0f
        var corrNum = 0f
        var corrDenL = 0.0001f
        var corrDenR = 0.0001f
        var activeVoices = 0
        val metroVal = metronomeTrigger
        var metroEnv = 0f
        var metroPhase = 0f
        if (metroVal != 0) {
            metronomeTrigger = 0
            metroEnv = 1f
        }

        voiceLock.lock()
        try {
            for (n in 0 until frames) {
                var sumL = 0f
                var sumR = 0f
                var fxSendSum = 0f

                if (activeLoopPads.isNotEmpty()) {
                    for (idx in activeLoopPads) {
                        loopPadSamples[idx]++
                        if (loopPadSamples[idx] >= loopPeriod) {
                            loopPadSamples[idx] = 0
                            loopPadConfigs[idx]?.let {
                                triggerPercInternal(it.soundType, it.volume, it.pitchSemi, it.fxSend)
                            }
                        }
                    }
                }

                // Pedal mechanical noise
                if (pedalNoiseEnv > 0.002f) {
                    val pn = nextNoise() * pedalNoiseEnv * 0.25f
                    sumL += pn; sumR += pn
                    pedalNoiseEnv *= 0.992f
                }

                // Synthesize melodic voices
                for (v in voices) {
                    if (!v.active) continue
                    val tone = v.tone
                    val atk = (tone.attack + fx.attackOffset).coerceIn(0.001f, 3.0f)
                    val dec = ((tone.decay * v.toneDecayRate) + fx.decayOffset).coerceIn(0.02f, 5.0f)
                    val sus = (tone.sustain * 0.55f + fx.sustainLevel * 0.45f).coerceIn(0f, 1f)
                    val rel = (tone.release + fx.releaseOffset).coerceIn(0.02f, 4.0f)

                    when (v.stage) {
                        EnvStage.ATTACK -> {
                            v.env += invSr / atk
                            if (v.env >= 1f) { v.env = 1f; v.stage = EnvStage.DECAY }
                        }
                        EnvStage.DECAY -> {
                            v.env -= (invSr / dec) * (1.2f + v.env * 1.5f)
                            if (v.env <= sus) {
                                v.env = sus
                                v.stage = if (sus < 0.015f) EnvStage.RELEASE else EnvStage.SUSTAIN
                            }
                        }
                        EnvStage.SUSTAIN -> {
                            if (sd.engineMode == SynthEngineMode.MULTI_SAMPLE &&
                                (tone.arch == SynthArchitecture.ACOUSTIC_PIANO ||
                                    tone.arch == SynthArchitecture.PLUCKED_SITAR ||
                                    tone.arch == SynthArchitecture.GUITAR_PLUCK ||
                                    tone.arch == SynthArchitecture.SANTOOR ||
                                    tone.arch == SynthArchitecture.MALLET_WOOD ||
                                    tone.arch == SynthArchitecture.MALLET_METAL ||
                                    tone.arch == SynthArchitecture.BASS_ACOUSTIC ||
                                    tone.arch == SynthArchitecture.BASS_SLAP ||
                                    tone.arch == SynthArchitecture.DRUM_KIT ||
                                    tone.arch == SynthArchitecture.MELODIC_PERC)
                            ) {
                                v.env *= (1f - invSr * 0.6f)
                                if (v.env < 0.003f) { v.active = false; v.stage = EnvStage.IDLE; continue }
                            }
                        }
                        EnvStage.RELEASE -> {
                            v.env -= invSr / rel
                            if (v.env <= 0.001f) { v.env = 0f; v.active = false; v.stage = EnvStage.IDLE; continue }
                        }
                        EnvStage.IDLE -> { v.active = false; continue }
                    }

                    // Per-voice LFO
                    val lfoRate = if (sd.lfoDepth > 0.01f) sd.lfoRateHz else tone.vibratoRate
                    v.lfoPhase += lfoRate * invSr
                    if (v.lfoPhase >= 1f) v.lfoPhase -= 1f
                    val lfoVal = sin(TWO_PI * v.lfoPhase)
                    val vibDepth = tone.vibratoDepth + vibGlobal * 0.65f +
                        if (sd.lfoDestination == LfoDestination.PITCH) sd.lfoDepth * 0.8f else 0f
                    val vibMult = 1f + lfoVal * vibDepth * 0.015f

                    val freq = v.frequency * bendRatio * fineRatio * vibMult
                    val inc = freq * invSr
                    v.phase1 += inc
                    val wrapped = v.phase1 >= 1f
                    if (wrapped) v.phase1 -= 1f
                    val osc2Mult = 2.0.pow(sd.osc2Semitone / 12.0).toFloat()
                    val det = (tone.detune + sd.unisonDetune * 0.5f) * 0.016f
                    if (sd.oscSync && wrapped) {
                        v.phase2 = 0f
                    } else {
                        v.phase2 += inc * osc2Mult * (1f + det); if (v.phase2 >= 1f) v.phase2 -= 1f
                    }
                    v.phase3 += inc * (1f - det * 0.9f); if (v.phase3 >= 1f) v.phase3 -= 1f
                    v.phase4 += inc * (1f + det * 1.9f); if (v.phase4 >= 1f) v.phase4 -= 1f
                    v.phaseMod += inc * sd.fmRatio; if (v.phaseMod >= 1f) v.phaseMod -= 1f
                    v.grainPhase += inc * (0.25f + sd.grainDensity * 2.5f); if (v.grainPhase >= 1f) v.grainPhase -= 1f
                    v.clickEnv *= 0.992f

                    val sig = if (v.isCustomSample && customSampleData != null) {
                        val buf = customSampleData!!
                        val rateRatio = (customSampleRate.toFloat() / sr) * customSpeedRatio *
                            2.0.pow((v.midiNote - customSampleRootMidi + effects.pitchShiftSemis) / 12.0).toFloat() * bendRatio * fineRatio
                        val idx = v.samplePos.toInt()
                        if (idx >= buf.size - 1) {
                            if (customLoopEnabled) {
                                v.samplePos = (buf.size * customLoopStartNorm).toDouble()
                                buf[v.samplePos.toInt().coerceIn(0, buf.lastIndex)]
                            } else {
                                v.active = false; 0f
                            }
                        } else {
                            val frac = (v.samplePos - idx).toFloat()
                            v.samplePos += rateRatio
                            if (customLoopEnabled && v.samplePos >= buf.size * customLoopEndNorm) {
                                v.samplePos = (buf.size * customLoopStartNorm).toDouble()
                            }
                            buf[idx] * (1f - frac) + buf[idx + 1] * frac
                        }
                    } else if (sd.engineMode == SynthEngineMode.MULTI_SAMPLE) {
                        synthesizeVoiceSample(v)
                    } else {
                        synthesizeAdvancedEngine(v, sd, lfoVal)
                    }

                    // Key-release damper felt click
                    var damper = 0f
                    if (v.releaseClickEnv > 0.002f) {
                        damper = nextNoise() * v.releaseClickEnv * 0.25f
                        v.releaseClickEnv *= 0.985f
                    }

                    // Per-voice filter env & LFO cutoff modulation
                    val lfoCut = if (sd.lfoDestination == LfoDestination.CUTOFF) lfoVal * sd.lfoDepth * 0.35f else 0f
                    val envCut = v.env * sd.filterEnvAmount * 0.45f
                    val voiceCut = (0.12f + tone.brightness * 0.50f + v.velocity * 0.22f + envCut + lfoCut + modWheel * 0.2f).coerceIn(0.06f, 0.96f)
                    v.lpState += (sig - v.lpState) * voiceCut

                    var ampMod = 1f
                    if (sd.lfoDestination == LfoDestination.AMP) {
                        ampMod = 1f - sd.lfoDepth * 0.45f * (0.5f + 0.5f * lfoVal)
                    }
                    val panMod = if (sd.lfoDestination == LfoDestination.PAN) lfoVal * sd.lfoDepth * 0.6f else 0f
                    val effPan = (v.pan + panMod).coerceIn(-0.9f, 0.9f)

                    val micColor = (sd.micCloseMix * 0.7f + sd.micRoomMix * 0.3f).coerceIn(0.4f, 1.2f)
                    val chGain = if (v.isKeyboardVoice) {
                        (keyboardVolume * studioKeysGain).coerceIn(0f, 1.3f)
                    } else {
                        (studioLayerGain * accompVolume).coerceIn(0f, 1.3f)
                    }
                    val outSample = (v.lpState + damper) * v.env * v.noteGain * 0.34f * ampMod * micColor * chGain

                    sumL += outSample * (1f - effPan * 0.5f * width)
                    sumR += outSample * (1f + effPan * 0.5f * width)
                    fxSendSum += outSample * (0.5f + sd.micRoomMix * 0.6f)
                }

                // Percussion / Pads
                val dVol = (drumVolume * studioDrumsGain).coerceIn(0f, 1.3f)
                for (pv in percVoices) {
                    if (!pv.active) continue
                    val pSig = synthesizePercSample(pv, invSr)
                    val pg = pv.volume * dVol
                    sumL += pSig * pg * 0.52f
                    sumR += pSig * pg * 0.52f
                    fxSendSum += pSig * pg * pv.fxSend
                    pv.ageSamples++
                    if (pv.ageSamples >= pv.durationSamples) pv.active = false
                }

                // Metronome
                if (metroEnv > 0.002f) {
                    val mFreq = if (metroVal == 1) 1320f else 880f
                    metroPhase += mFreq * invSr
                    if (metroPhase >= 1f) metroPhase -= 1f
                    val click = sin(TWO_PI * metroPhase) * metroEnv * 0.32f
                    sumL += click; sumR += click
                    metroEnv *= 0.992f
                }

                // Noise Gate
                if (fx.noiseGate > 0.01f) {
                    val gateThresh = fx.noiseGate * 0.06f
                    if (max(abs(sumL), abs(sumR)) < gateThresh) { sumL *= 0.1f; sumR *= 0.1f }
                }

                // Transient punch & Exciter
                if (fx.transientPunch > 0.02f) {
                    val cur = max(abs(sumL), abs(sumR))
                    val diff = (cur - transientEnv).coerceAtLeast(0f)
                    transientEnv += (cur - transientEnv) * 0.05f
                    val boost = 1f + diff * fx.transientPunch * 2.5f
                    sumL *= boost; sumR *= boost
                }

                // Distortion / Saturation / Cabinet Sim
                if (fx.distortion > 0.01f) {
                    sumL = tanh(sumL * distDrive) / sqrt(distDrive * 0.5f + 0.5f)
                    sumR = tanh(sumR * distDrive) / sqrt(distDrive * 0.5f + 0.5f)
                }
                if (fx.cabinetSim > 0.02f) {
                    cabStateL += (sumL - cabStateL) * (0.28f - fx.cabinetSim * 0.12f)
                    cabStateR += (sumR - cabStateR) * (0.28f - fx.cabinetSim * 0.12f)
                    sumL = sumL * (1f - fx.cabinetSim * 0.65f) + cabStateL * fx.cabinetSim * 0.95f
                    sumR = sumR * (1f - fx.cabinetSim * 0.65f) + cabStateR * fx.cabinetSim * 0.95f
                }

                // Bit Crusher / Lo-Fi
                if (fx.bitCrusher > 0.02f || fx.lofiWear > 0.02f) {
                    bitCounter++
                    if (bitCounter >= bitSkip) {
                        bitCounter = 0
                        bitHoldL = (sumL * bitLevels).roundToInt() / bitLevels
                        bitHoldR = (sumR * bitLevels).roundToInt() / bitLevels
                    }
                    val hiss = if (fx.lofiWear > 0.02f) nextNoise() * fx.lofiWear * 0.012f else 0f
                    sumL = bitHoldL + hiss
                    sumR = bitHoldR + hiss
                }

                // Global SVF Filter (LPF / HPF / BPF)
                svfLowL += f * svfBandL
                val hpL = sumL - svfLowL - q * svfBandL
                svfBandL += f * hpL
                svfLowR += f * svfBandR
                val hpR = sumR - svfLowR - q * svfBandR
                svfBandR += f * hpR
                when (fx.filterMode) {
                    FilterMode.LOW_PASS -> { sumL = svfLowL; sumR = svfLowR }
                    FilterMode.HIGH_PASS -> { sumL = hpL; sumR = hpR }
                    FilterMode.BAND_PASS -> { sumL = svfBandL; sumR = svfBandR }
                }

                // Tremolo
                if (fx.tremoloDepth > 0.01f) {
                    tremoloPhase += 4.8f * invSr
                    if (tremoloPhase >= 1f) tremoloPhase -= 1f
                    val trem = 1f - fx.tremoloDepth * 0.5f * (0.5f + 0.5f * sin(TWO_PI * tremoloPhase))
                    sumL *= trem; sumR *= trem
                }

                // Chorus
                chorusBufL[chorusIdx] = sumL
                chorusBufR[chorusIdx] = sumR
                if (fx.chorusLevel > 0.01f) {
                    chorusLfoPhase += 0.85f * invSr
                    if (chorusLfoPhase >= 1f) chorusLfoPhase -= 1f
                    val lfoC = sin(TWO_PI * chorusLfoPhase)
                    val tapL = (chorusIdx - (320 + (lfoC * 120f).toInt()) + CHORUS_BUF_SIZE) % CHORUS_BUF_SIZE
                    val tapR = (chorusIdx - (380 - (lfoC * 120f).toInt()) + CHORUS_BUF_SIZE) % CHORUS_BUF_SIZE
                    sumL = sumL * (1f - fx.chorusLevel * 0.35f) + chorusBufL[tapL] * fx.chorusLevel * 0.45f
                    sumR = sumR * (1f - fx.chorusLevel * 0.35f) + chorusBufR[tapR] * fx.chorusLevel * 0.45f
                }
                chorusIdx = (chorusIdx + 1) % CHORUS_BUF_SIZE

                // Flanger
                flangerBufL[flangerIdx] = sumL
                flangerBufR[flangerIdx] = sumR
                if (fx.flangerLevel > 0.01f) {
                    flangerLfoPhase += 0.45f * invSr
                    if (flangerLfoPhase >= 1f) flangerLfoPhase -= 1f
                    val fTap = (flangerIdx - (90 + (sin(TWO_PI * flangerLfoPhase) * 70f).toInt()) + FLANGER_BUF_SIZE) % FLANGER_BUF_SIZE
                    sumL += flangerBufL[fTap] * fx.flangerLevel * 0.45f
                    sumR += flangerBufR[fTap] * fx.flangerLevel * 0.45f
                }
                flangerIdx = (flangerIdx + 1) % FLANGER_BUF_SIZE

                // Phaser
                if (fx.phaserLevel > 0.01f) {
                    phaserPhase += 0.55f * invSr
                    if (phaserPhase >= 1f) phaserPhase -= 1f
                    val a = 0.25f + 0.55f * (0.5f + 0.5f * sin(TWO_PI * phaserPhase))
                    var pL = sumL; var pR = sumR
                    for (s in 0..3) {
                        val oldL = phaserL[s]; phaserL[s] = pL + oldL * a; pL = oldL - phaserL[s] * a
                        val oldR = phaserR[s]; phaserR[s] = pR + oldR * a; pR = oldR - phaserR[s] * a
                    }
                    sumL += pL * fx.phaserLevel * 0.40f
                    sumR += pR * fx.phaserLevel * 0.40f
                }

                // Multi-mode Delay (Stereo / Ping-Pong / Tape / Multi-Tap)
                if (delayMix > 0.01f) {
                    val readIdx = (delayIdx - delaySamples + delayBufL.size) % delayBufL.size
                    val tap2Idx = (delayIdx - (delaySamples / 2) + delayBufL.size) % delayBufL.size
                    val dL = delayBufL[readIdx]
                    val dR = delayBufR[readIdx]
                    when (fx.delayMode) {
                        DelayMode.PING_PONG -> {
                            delayBufL[delayIdx] = sumL + dR * delayFb
                            delayBufR[delayIdx] = sumR + dL * delayFb
                        }
                        DelayMode.TAPE -> {
                            val satL = tanh(dL * 1.15f)
                            val satR = tanh(dR * 1.15f)
                            delayBufL[delayIdx] = sumL + satL * delayFb * 0.92f
                            delayBufR[delayIdx] = sumR + satR * delayFb * 0.92f
                        }
                        DelayMode.MULTI_TAP -> {
                            delayBufL[delayIdx] = sumL + (dL * 0.6f + delayBufL[tap2Idx] * 0.4f) * delayFb
                            delayBufR[delayIdx] = sumR + (dR * 0.6f + delayBufR[tap2Idx] * 0.4f) * delayFb
                        }
                        DelayMode.STEREO -> {
                            delayBufL[delayIdx] = sumL + dL * delayFb
                            delayBufR[delayIdx] = sumR + dR * delayFb
                        }
                    }
                    sumL += dL * delayMix * 0.58f
                    sumR += dR * delayMix * 0.58f
                } else {
                    delayBufL[delayIdx] = 0f; delayBufR[delayIdx] = 0f
                }
                delayIdx = (delayIdx + 1) % delayBufL.size

                // Reverb
                if (revMix > 0.01f) {
                    val revIn = (sumL + sumR + fxSendSum * 0.4f) * 0.16f
                    var rL = 0f; var rR = 0f
                    for (i in 0..3) {
                        val bL = combBufsL[i]; val idxL = combIdxL[i]
                        val outL = bL[idxL]
                        bL[idxL] = revIn + outL * revFb * (1f - revDamp * 0.35f)
                        combIdxL[i] = (idxL + 1) % bL.size
                        rL += outL
                        val bR = combBufsR[i]; val idxR = combIdxR[i]
                        val outR = bR[idxR]
                        bR[idxR] = revIn + outR * revFb * (1f - revDamp * 0.35f)
                        combIdxR[i] = (idxR + 1) % bR.size
                        rR += outR
                    }
                    for (i in 0..1) {
                        val apL = apBufsL[i]; val iL = apIdxL[i]
                        val bufOutL = apL[iL]
                        apL[iL] = rL + bufOutL * 0.5f; rL = bufOutL - rL * 0.5f
                        apIdxL[i] = (iL + 1) % apL.size
                        val apR = apBufsR[i]; val iR = apIdxR[i]
                        val bufOutR = apR[iR]
                        apR[iR] = rR + bufOutR * 0.5f; rR = bufOutR - rR * 0.5f
                        apIdxR[i] = (iR + 1) % apR.size
                    }
                    sumL += rL * revMix * 0.52f
                    sumR += rR * revMix * 0.52f
                }

                // 3-Band EQ + Exciter Air
                eqLowL += (sumL - eqLowL) * 0.045f
                eqHighL += (sumL - eqHighL) * 0.32f
                val midL = eqHighL - eqLowL
                val topL = sumL - eqHighL
                sumL = eqLowL * eqLowGain + midL * eqMidGain + topL * (eqHighGain + fx.exciter * 0.5f)

                eqLowR += (sumR - eqLowR) * 0.045f
                eqHighR += (sumR - eqHighR) * 0.32f
                val midR = eqHighR - eqLowR
                val topR = sumR - eqHighR
                sumR = eqLowR * eqLowGain + midR * eqMidGain + topR * (eqHighGain + fx.exciter * 0.5f)

                // Master gain + Mono collapse + Compressor + Limiter
                if (fx.monoOutput) {
                    val m = (sumL + sumR) * 0.5f
                    sumL = m
                    sumR = m
                }
                sumL *= masterGain; sumR *= masterGain
                val instAbs = max(abs(sumL), abs(sumR))
                if (fx.compressor > 0.05f) {
                    val thresh = 0.65f - fx.compressor * 0.30f
                    val targetGain = if (instAbs > thresh) thresh / (instAbs + 0.0001f) else 1f
                    compEnv += (targetGain - compEnv) * (if (targetGain < compEnv) 0.02f else 0.0015f)
                    val makeup = 1f + fx.compressor * 0.35f
                    sumL *= compEnv * makeup; sumR *= compEnv * makeup
                }

                val outL = if (fx.limiterOn) tanh(sumL * 1.1f).coerceIn(-1f, 1f) else sumL.coerceIn(-1f, 1f)
                val outR = if (fx.limiterOn) tanh(sumR * 1.1f).coerceIn(-1f, 1f) else sumR.coerceIn(-1f, 1f)

                val al = abs(outL); val ar = abs(outR)
                if (al > peakL) peakL = al
                if (ar > peakR) peakR = ar
                val mono = (outL + outR) * 0.5f
                sumSq += mono * mono
                corrNum += outL * outR
                corrDenL += outL * outL
                corrDenR += outR * outR

                // Fill oscilloscope buffer evenly across block
                val scopeIdx = (n * SCOPE_SIZE) / frames
                if (scopeIdx in 0 until SCOPE_SIZE) scopeRing[scopeIdx] = mono

                val idx = n * 2
                outPcm[idx] = (outL * 32767f).toInt().toShort()
                outPcm[idx + 1] = (outR * 32767f).toInt().toShort()
            }

            // Compute pseudo-spectrum energy bands from active voices + harmonic tilt
            spectrumWork.fill(0f)
            for (v in voices) {
                if (!v.active) continue
                activeVoices++
                val baseBand = (((v.midiNote - 24).toFloat() / 78f) * (SPECTRUM_BANDS - 1)).toInt().coerceIn(0, SPECTRUM_BANDS - 1)
                val energy = (v.env * v.noteGain).coerceIn(0f, 1f)
                spectrumWork[baseBand] += energy * 0.9f
                if (baseBand + 3 < SPECTRUM_BANDS) spectrumWork[baseBand + 3] += energy * 0.45f * v.tone.brightness
                if (baseBand + 6 < SPECTRUM_BANDS) spectrumWork[baseBand + 6] += energy * 0.25f * v.tone.brightness
            }
            for (pv in percVoices) {
                if (!pv.active) continue
                activeVoices++
                val b = when (pv.soundType) {
                    PadSoundType.KICK_808, PadSoundType.KICK_STAGE, PadSoundType.DHOL_BASS, PadSoundType.DHAMSA, PadSoundType.DHOLAK_BASS -> 1
                    PadSoundType.SNARE_CRISPY, PadSoundType.TABLA_DHA, PadSoundType.MADOL, PadSoundType.DHAK, PadSoundType.CHENDA -> 8
                    PadSoundType.HIHAT_CLOSED, PadSoundType.HIHAT_OPEN, PadSoundType.SHAKER, PadSoundType.MANJIRA -> 20
                    PadSoundType.DHOLAK_TREB -> 15
                    else -> 13
                }
                spectrumWork[b] += pv.volume * 0.85f
            }
            for (i in 0 until SPECTRUM_BANDS) {
                val target = spectrumWork[i].coerceIn(0f, 1f)
                spectrumBandStates[i] = spectrumBandStates[i] * 0.65f + target * 0.35f
            }
        } finally {
            voiceLock.unlock()
        }

        val rms = sqrt(sumSq / frames.coerceAtLeast(1)).coerceIn(0f, 1f)
        val corr = (corrNum / sqrt(corrDenL * corrDenR)).coerceIn(-1f, 1f)

        return AudioTelemetry(
            peakL = peakL,
            peakR = peakR,
            rms = rms,
            correlation = corr,
            activeVoices = activeVoices,
            lastFreqHz = lastNoteFreqHz,
            scopeSamples = scopeRing.copyOf(),
            spectrumBands = spectrumBandStates.copyOf()
        )
    }

    private fun evalOsc(waveform: OscWaveform, phase: Float): Float = when (waveform) {
        OscWaveform.SINE -> sin(TWO_PI * phase)
        OscWaveform.SAW -> phase * 2f - 1f
        OscWaveform.SQUARE -> if (phase < 0.5f) 0.85f else -0.85f
        OscWaveform.TRIANGLE -> 1f - 4f * abs(phase - 0.5f)
        OscWaveform.NOISE -> nextNoise() * 0.8f
    }

    private fun synthesizeAdvancedEngine(v: Voice, sd: SynthDesignConfig, lfoVal: Float): Float {
        val o1 = evalOsc(sd.osc1Waveform, v.phase1)
        val o2 = evalOsc(sd.osc2Waveform, v.phase2)
        val ringMix = (sd.ringMod + if (sd.lfoDestination == LfoDestination.RING) lfoVal * sd.lfoDepth * 0.5f else 0f).coerceIn(0f, 1f)

        val core = when (sd.engineMode) {
            SynthEngineMode.VIRTUAL_ANALOG, SynthEngineMode.SUBTRACTIVE -> {
                var sum = o1 * (1f - sd.osc2Mix * 0.5f) + o2 * sd.osc2Mix
                if (sd.unisonVoices >= 3) sum = (sum + evalOsc(sd.osc1Waveform, v.phase3) * 0.5f + evalOsc(sd.osc1Waveform, v.phase4) * 0.5f) * 0.58f
                sum
            }
            SynthEngineMode.FM -> {
                val mod = sin(TWO_PI * v.phaseMod) * sd.fmDepth * (2.6f * v.env + 0.4f)
                sin(TWO_PI * v.phase1 + mod) * 0.8f + o2 * sd.osc2Mix * 0.3f
            }
            SynthEngineMode.WAVETABLE -> {
                val wt = sd.wavetablePos
                val s = sin(TWO_PI * v.phase1)
                val tri = 1f - 4f * abs(v.phase1 - 0.5f)
                val saw = v.phase1 * 2f - 1f
                val sq = if (v.phase1 < 0.5f) 0.8f else -0.8f
                when {
                    wt < 0.33f -> s * (1f - wt * 3f) + tri * (wt * 3f)
                    wt < 0.66f -> tri * (1f - (wt - 0.33f) * 3f) + saw * ((wt - 0.33f) * 3f)
                    else -> saw * (1f - (wt - 0.66f) * 3f) + sq * ((wt - 0.66f) * 3f)
                }
            }
            SynthEngineMode.ADDITIVE -> {
                val h1 = sin(TWO_PI * v.phase1) * 0.50f
                val h2 = sin(TWO_PI * v.phase1 * 2f) * 0.28f * (0.3f + sd.wavetablePos)
                val h3 = sin(TWO_PI * v.phase1 * 3f) * 0.20f * v.env
                val h4 = sin(TWO_PI * v.phase1 * 4f) * 0.14f * sd.fmDepth
                val h5 = sin(TWO_PI * v.phase1 * 5f) * 0.09f * sd.grainDensity
                h1 + h2 + h3 + h4 + h5
            }
            SynthEngineMode.GRANULAR -> {
                val grainEnv = sin(PI.toFloat() * v.grainPhase).coerceAtLeast(0f)
                val texture = (o1 * 0.55f + o2 * 0.45f) * grainEnv
                texture + sin(TWO_PI * v.phase3) * 0.25f * (1f - grainEnv)
            }
            SynthEngineMode.MULTI_SAMPLE -> synthesizeVoiceSample(v)
        }
        return if (ringMix > 0.01f) core * (1f - ringMix) + (o1 * o2) * ringMix else core
    }

    private fun samplePackWavetable(wav: FloatArray, phase: Float, velocity: Float): Float {
        val frameLen = 512
        if (wav.size < frameLen * 3) return 0f
        val p = ((phase % 1f) + 1f) % 1f
        val idxFloat = p * frameLen
        val i0 = idxFloat.toInt().coerceIn(0, frameLen - 1)
        val i1 = (i0 + 1) % frameLen
        val frac = idxFloat - i0

        val scaledVel = (velocity.coerceIn(0f, 1f) * 2f)
        val layerA = scaledVel.toInt().coerceIn(0, 1)
        val layerB = (layerA + 1).coerceAtMost(2)
        val lMix = (scaledVel - layerA).coerceIn(0f, 1f)

        val offA = layerA * frameLen
        val offB = layerB * frameLen
        val sA = wav[offA + i0] * (1f - frac) + wav[offA + i1] * frac
        val sB = wav[offB + i0] * (1f - frac) + wav[offB + i1] * frac
        return sA * (1f - lMix) + sB * lMix
    }

    private fun synthesizeVoiceSample(v: Voice): Float {
        val p1 = v.phase1; val p2 = v.phase2; val p3 = v.phase3; val p4 = v.phase4; val pm = v.phaseMod
        val t = v.tone; val vel = v.velocity
        val baseSig = when (t.arch) {
            SynthArchitecture.ACOUSTIC_PIANO -> {
                val variantDetune = when (t.harmonicVariant) {
                    1 -> 0.008f // Honky-Tonk / Upright detune
                    2 -> 0.002f // C7/Yamaha Bright clarity
                    3 -> 0.004f // Warm Bosendorfer body
                    else -> 0.003f
                }
                val fund = sin(TWO_PI * p1) * 0.50f + sin(TWO_PI * (p2 + variantDetune)) * (0.24f + (t.harmonicVariant % 2) * 0.05f)
                val h2 = sin(TWO_PI * (p1 * 2f + 0.003f)) * (0.26f + vel * 0.16f) * t.brightness
                val h3 = sin(TWO_PI * (p1 * 3f + 0.008f)) * (0.14f + vel * 0.11f) * t.brightness
                val h4 = sin(TWO_PI * (p1 * 4f + 0.014f)) * (0.07f + vel * 0.06f) * t.brightness * v.env
                val h5 = sin(TWO_PI * (p1 * 5f)) * 0.04f * t.brightness * v.env
                val hammer = nextNoise() * v.clickEnv * v.clickEnv * t.noiseAmt * (0.6f + vel * 0.7f)
                fund + h2 + h3 + h4 + h5 + hammer
            }
            SynthArchitecture.FM_EPIANO -> {
                val modIdx = t.fmIndex * (1.5f * v.env + 0.35f) * (0.6f + vel * 0.9f)
                val carrier = sin(TWO_PI * p1 + sin(TWO_PI * pm) * modIdx)
                val warmBody = sin(TWO_PI * p2) * 0.32f
                val bark = if (t.id.contains("wurli") || t.harmonicVariant == 2) tanh(carrier * 2.2f) * 0.25f else 0f
                val tine = sin(TWO_PI * (p1 * 4f)) * v.clickEnv * 0.18f * t.brightness
                carrier * 0.65f + warmBody + tine + bark
            }
            SynthArchitecture.DRAWBAR_ORGAN -> {
                val perc = if (t.harmonicVariant == 1) sin(TWO_PI * (p1 * 3f)) * v.clickEnv * 0.28f else 0f
                val d = sin(TWO_PI * (p1 * 0.5f)) * 0.34f + sin(TWO_PI * p1) * 0.38f +
                    sin(TWO_PI * (p1 * 1.5f)) * 0.18f + sin(TWO_PI * (p1 * 2f)) * 0.24f * t.brightness +
                    sin(TWO_PI * (p1 * 4f)) * 0.14f * t.brightness + sin(TWO_PI * (p1 * 8f)) * 0.06f * t.brightness
                d + perc + nextNoise() * v.clickEnv * 0.15f
            }
            SynthArchitecture.ENSEMBLE_STRINGS ->
                ((p1 * 2f - 1f) + (p2 * 2f - 1f) + (p3 * 2f - 1f) + (p4 * 2f - 1f)) * 0.24f +
                    sin(TWO_PI * p1) * (if (t.harmonicVariant == 2) 0.32f else 0.22f) +
                    nextNoise() * 0.04f * t.noiseAmt * (0.4f + v.clickEnv)
            SynthArchitecture.ANALOG_SYNTH ->
                (p1 * 2f - 1f) * 0.45f + (p2 * 2f - 1f) * 0.35f +
                    (if (p1 < 0.5f) 1f else -1f) * 0.22f + (if (p3 < 0.36f) 0.8f else -0.8f) * 0.20f * t.brightness
            SynthArchitecture.SUPER_SAW ->
                ((p1 * 2f - 1f) + (p2 * 2f - 1f) + (p3 * 2f - 1f) + (p4 * 2f - 1f)) * 0.28f + sin(TWO_PI * (p1 * 0.5f)) * 0.26f
            SynthArchitecture.PAD_ATMOSPHERE ->
                sin(TWO_PI * p1) * 0.32f + (p2 * 2f - 1f) * 0.20f * t.brightness +
                    (p3 * 2f - 1f) * 0.20f * t.brightness + sin(TWO_PI * (p4 * 2f)) * 0.16f * t.brightness
            SynthArchitecture.HARMONIUM ->
                ((p1 * 2f - 1f) * 0.42f + (p2 * 2f - 1f) * 0.38f) * 0.55f + sin(TWO_PI * (p1 * 3f)) * 0.22f * t.brightness + nextNoise() * t.noiseAmt * 0.08f
            SynthArchitecture.PLUCKED_SITAR -> {
                val raw = sin(TWO_PI * p1) + sin(TWO_PI * (p1 * 2f)) * 0.65f + sin(TWO_PI * (p1 * 3f)) * 0.48f
                sin(raw * (1.8f + v.env * 1.4f)) * 0.55f + sin(TWO_PI * (p2 * 1.5f)) * 0.14f * v.env + nextNoise() * v.clickEnv * 0.35f
            }
            SynthArchitecture.SANTOOR ->
                sin(TWO_PI * p1) * 0.44f + sin(TWO_PI * p2 * 2f) * 0.32f * t.brightness +
                    sin(TWO_PI * p3 * 3.01f) * 0.20f * v.env + sin(TWO_PI * p4 * 4.02f) * 0.12f * v.clickEnv + nextNoise() * v.clickEnv * 0.25f
            SynthArchitecture.BREATH_FLUTE ->
                sin(TWO_PI * p1) * 0.72f + sin(TWO_PI * p1 * 2f) * 0.16f * t.brightness + nextNoise() * t.noiseAmt * (0.12f + v.clickEnv * 0.42f)
            SynthArchitecture.REED_SHEHNAI ->
                (if (p1 < 0.42f) 0.75f else -0.75f) * 0.4f + (p2 * 2f - 1f) * 0.35f + sin(TWO_PI * p1 * 3f) * 0.32f * t.brightness + nextNoise() * t.noiseAmt * 0.12f
            SynthArchitecture.TANPURA_DRONE ->
                sin(TWO_PI * p1) * 0.35f + sin(TWO_PI * p2 * 1.5f) * 0.28f + sin(TWO_PI * p3 * 2.0f) * 0.24f + sin(p1 * 5f * TWO_PI) * 0.14f
            SynthArchitecture.GUITAR_PLUCK -> {
                val grit = if (t.harmonicVariant == 2) tanh(((p1 * 2f - 1f) + (p2 * 2f - 1f)) * (1.8f + vel)) * 0.55f else 0f
                sin(TWO_PI * p1) * 0.48f + sin(TWO_PI * p1 * 2f) * 0.28f * t.brightness +
                    (p1 * 2f - 1f) * v.env * 0.34f * t.brightness + grit + nextNoise() * v.clickEnv * 0.28f
            }
            SynthArchitecture.BRASS_SECTION ->
                tanh((((p1 * 2f - 1f) * 0.42f + (p2 * 2f - 1f) * 0.34f + (p3 * 2f - 1f) * 0.28f) * (0.8f + v.env * 1.2f)) + nextNoise() * v.clickEnv * 0.16f) * 0.72f
            SynthArchitecture.CHOIR_FORMANT ->
                sin(TWO_PI * p1) * 0.42f + sin(TWO_PI * p2 * 2f) * 0.26f + sin(TWO_PI * p3 * 3f) * 0.20f + sin(TWO_PI * p4 * 1.004f) * 0.26f + nextNoise() * 0.05f
            SynthArchitecture.TABLA_PERC ->
                sin(TWO_PI * p1 * (1f + v.clickEnv * (if (t.id == "ind_dhol") 1.8f else 0.9f))) * 0.72f + nextNoise() * v.clickEnv * 0.55f
            SynthArchitecture.DRUM_KIT -> {
                val isElec = t.harmonicVariant == 1
                val snap = v.clickEnv * v.clickEnv
                when (v.midiNote % 12) {
                    0, 1, 5 -> // Kick / Low Hit
                        tanh(sin(TWO_PI * p1 * (0.42f + snap * (if (isElec) 2.4f else 1.7f))) * 1.5f) * 0.85f + nextNoise() * snap * 0.20f
                    2, 4 -> // Snare
                        sin(TWO_PI * p1 * (0.85f + snap * 0.8f)) * 0.45f + nextNoise() * v.clickEnv * 0.72f
                    3 -> // Clap
                        (nextNoise() * (0.5f + 0.5f * sin(p1 * 18f))) * v.clickEnv * 0.78f
                    6, 8, 10 -> // Closed / Open Hi-Hat
                        (nextNoise() * 0.7f + sin(TWO_PI * p1 * 7.3f) * 0.2f) * (if (v.midiNote % 12 == 10) 0.52f else v.clickEnv * 0.65f)
                    else -> // Toms / Rim / Perc / Crash
                        sin(TWO_PI * p1 * (0.7f + snap * 1.1f)) * 0.62f + nextNoise() * v.clickEnv * 0.38f
                }
            }
            SynthArchitecture.BANJO_PLUCK -> {
                val twang = tanh((sin(TWO_PI * p1) + sin(TWO_PI * p1 * 2.01f) * 0.85f + sin(TWO_PI * p1 * 3.02f) * 0.65f + (p2 * 2f - 1f) * 0.4f) * (1.2f + v.clickEnv * 1.4f))
                twang * 0.65f + sin(TWO_PI * p1 * 4f) * v.clickEnv * 0.30f * t.brightness + nextNoise() * v.clickEnv * 0.32f
            }
            SynthArchitecture.ACCORDION -> {
                val reed1 = (p1 * 2f - 1f) * 0.36f + (if (p1 < 0.46f) 0.55f else -0.55f) * 0.30f
                val reed2 = (p2 * 2f - 1f) * 0.34f + sin(TWO_PI * p3 * 2f) * 0.20f * t.brightness
                (reed1 + reed2) * 0.62f + nextNoise() * t.noiseAmt * 0.08f
            }
            SynthArchitecture.BELL_CHIME -> {
                val mod = sin(TWO_PI * p1 * 3.5f) * (1.4f * v.env + 0.35f) * t.fmIndex
                sin(TWO_PI * p1 + mod) * 0.55f + sin(TWO_PI * p2 * 2.0f) * 0.28f * v.env + sin(TWO_PI * p3 * 5.02f) * 0.16f * v.clickEnv
            }
            SynthArchitecture.ORCH_HIT -> {
                val stack = ((p1 * 2f - 1f) + (p2 * 2f - 1f) + sin(TWO_PI * p3 * 1.498f) * 0.7f + (p4 * 2f - 1f) * 0.6f) * 0.32f
                tanh(stack * (1.3f + v.clickEnv * 1.2f)) * 0.85f + nextNoise() * v.clickEnv * 0.22f
            }
            SynthArchitecture.CLAVINET -> {
                if (t.id == "pno_harpsichord") {
                    val pluck = (p1 * 2f - 1f) * 0.36f + sin(TWO_PI * p1 * 2f) * 0.28f + sin(TWO_PI * p1 * 3f) * 0.20f + sin(TWO_PI * p1 * 4f) * 0.14f
                    pluck * 0.72f + nextNoise() * v.clickEnv * 0.22f
                } else {
                    val pulse = if (p1 < 0.22f) 0.9f else -0.35f
                    val bite = (p2 * 2f - 1f) * 0.45f * t.brightness + sin(TWO_PI * p1 * 3f) * 0.28f
                    tanh((pulse + bite) * (1.1f + vel * 0.8f)) * 0.55f + nextNoise() * v.clickEnv * 0.24f
                }
            }
            SynthArchitecture.MALLET_WOOD -> {
                val bar = sin(TWO_PI * p1) * 0.68f + sin(TWO_PI * p1 * 4.0f) * 0.26f * v.clickEnv * t.brightness
                val knock = nextNoise() * v.clickEnv * v.clickEnv * 0.34f
                bar + knock
            }
            SynthArchitecture.MALLET_METAL -> {
                val ring = sin(TWO_PI * p1) * 0.54f + sin(TWO_PI * p2 * 3.98f) * 0.24f * v.env +
                    sin(TWO_PI * p3 * 6.02f) * 0.14f * v.clickEnv * t.brightness
                ring + nextNoise() * v.clickEnv * 0.14f
            }
            SynthArchitecture.BASS_ACOUSTIC -> {
                val body = sin(TWO_PI * p1) * 0.74f + sin(TWO_PI * p2 * 2f) * 0.22f * v.env +
                    sin(TWO_PI * p1 * 3f) * 0.10f * t.brightness
                body + nextNoise() * v.clickEnv * 0.18f
            }
            SynthArchitecture.BASS_SLAP -> {
                val pop = sin(TWO_PI * p1) * 0.45f + (p1 * 2f - 1f) * (0.28f + vel * 0.25f) * t.brightness +
                    sin(TWO_PI * p1 * 3.0f) * 0.22f * v.clickEnv
                tanh(pop * (1.15f + vel * 0.7f)) * 0.68f + nextNoise() * v.clickEnv * 0.26f
            }
            SynthArchitecture.SAXOPHONE -> {
                val reed = tanh(((p1 * 2f - 1f) * 0.55f + (if (p1 < 0.44f) 0.5f else -0.5f) * 0.35f) * (1.1f + vel * 0.6f))
                reed * 0.62f + sin(TWO_PI * p2 * 2f) * 0.24f * t.brightness + nextNoise() * t.noiseAmt * (0.25f + v.clickEnv * 0.35f)
            }
            SynthArchitecture.WOODWIND_REED -> {
                val hollow = (if (p1 < 0.50f) 0.65f else -0.65f) * 0.42f + sin(TWO_PI * p1) * 0.46f +
                    sin(TWO_PI * p1 * 3f) * 0.22f * t.brightness
                hollow + nextNoise() * t.noiseAmt * (0.20f + v.clickEnv * 0.30f)
            }
            SynthArchitecture.FRENCH_HORN -> {
                val warmBrass = sin(TWO_PI * p1) * 0.52f + (p2 * 2f - 1f) * 0.28f * (0.35f + v.env * 0.65f) +
                    sin(TWO_PI * p3 * 2f) * 0.22f * t.brightness
                tanh(warmBrass * 1.15f) * 0.74f + nextNoise() * v.clickEnv * 0.12f
            }
            SynthArchitecture.MELODIC_PERC -> {
                val snap = v.clickEnv * v.clickEnv
                when (t.harmonicVariant) {
                    10 -> tanh(sin(TWO_PI * p1 * (0.45f + snap * 2.0f)) * 1.4f) * 0.86f
                    11 -> sin(TWO_PI * p1 * (0.9f + snap * 0.6f)) * 0.44f + nextNoise() * v.clickEnv * 0.72f
                    12 -> (nextNoise() * (0.5f + 0.5f * sin(p1 * 20f))) * v.clickEnv * 0.80f
                    13 -> (nextNoise() * 0.72f + sin(TWO_PI * p1 * 6.5f) * 0.18f) * v.clickEnv * 0.68f
                    14 -> (nextNoise() * 0.78f + sin(TWO_PI * p1 * 5.2f) * 0.24f) * (0.3f + v.env * 0.7f)
                    else -> sin(TWO_PI * p1 * (1f + snap * 1.1f)) * 0.70f + nextNoise() * v.clickEnv * 0.36f
                }
            }
        }
        val packWav = loadedPackWavetables[t.id]
        return if (packWav != null) {
            baseSig * 0.55f + samplePackWavetable(packWav, p1, vel) * 0.45f
        } else {
            baseSig
        }
    }

    private fun synthesizePercSample(pv: PercVoice, invSr: Float): Float {
        val tSec = pv.ageSamples * invSr
        val dur = pv.durationSamples * invSr
        val progress = (tSec / max(dur, 0.001f)).coerceIn(0f, 1f)
        val envFast = exp(-tSec * 22f)
        val envMed = exp(-tSec * 10f)
        val envSlow = exp(-tSec * 4.5f)
        val white = nextNoise()
        return when (pv.soundType) {
            PadSoundType.KICK_808 -> { pv.phase += (48f + 135f * exp(-tSec * 36f)) * pv.pitchRatio * invSr; sin(TWO_PI * pv.phase) * envSlow * 1.1f }
            PadSoundType.KICK_STAGE -> { pv.phase += (62f + 190f * exp(-tSec * 48f)) * pv.pitchRatio * invSr; tanh(sin(TWO_PI * pv.phase) * 1.3f + white * exp(-tSec * 140f) * 0.35f) * envMed }
            PadSoundType.SNARE_CRISPY -> { pv.phase += 185f * pv.pitchRatio * invSr; val snap = (white - pv.prevNoise * 0.6f) * exp(-tSec * 18f) * 0.72f; pv.prevNoise = white; sin(TWO_PI * pv.phase) * exp(-tSec * 26f) * 0.55f + snap }
            PadSoundType.CLAP_HALL -> { val burst = if (tSec < 0.045f) (sin(tSec * 520f) * 0.5f + 0.5f) else 1f; val hp = white - pv.prevNoise * 0.7f; pv.prevNoise = white; hp * envFast * burst * 0.85f }
            PadSoundType.HIHAT_CLOSED -> { val hp = white - pv.prevNoise * 0.92f; pv.prevNoise = white; hp * exp(-tSec * 55f) * 0.58f }
            PadSoundType.HIHAT_OPEN -> { val hp = white - pv.prevNoise * 0.90f; pv.prevNoise = white; hp * exp(-tSec * 9.5f) * 0.48f }
            PadSoundType.TOM_HIGH, PadSoundType.TOM_LOW -> { val b = if (pv.soundType == PadSoundType.TOM_HIGH) 220f else 110f; pv.phase += (b + b * 0.8f * exp(-tSec * 22f)) * pv.pitchRatio * invSr; sin(TWO_PI * pv.phase) * envMed * 0.95f }
            PadSoundType.TABLA_NA -> { val f = 315f * pv.pitchRatio; pv.phase += f * invSr; pv.phase2 += f * 1.98f * invSr; (sin(TWO_PI * pv.phase) * 0.72f + sin(TWO_PI * pv.phase2) * 0.34f + white * exp(-tSec * 95f) * 0.25f) * exp(-tSec * 8.5f) }
            PadSoundType.TABLA_DHA -> { val bf = (108f + 56f * sin(min(progress * 3.5f, 1f) * PI.toFloat())) * pv.pitchRatio; pv.phase += bf * invSr; pv.phase2 += 310f * pv.pitchRatio * invSr; sin(TWO_PI * pv.phase) * exp(-tSec * 6.5f) * 0.82f + sin(TWO_PI * pv.phase2) * exp(-tSec * 14f) * 0.42f + white * exp(-tSec * 90f) * 0.16f }
            PadSoundType.DHOL_BASS -> { pv.phase += (88f + 85f * exp(-tSec * 24f)) * pv.pitchRatio * invSr; tanh(sin(TWO_PI * pv.phase) * 1.4f) * exp(-tSec * 7.5f) * 0.95f }
            PadSoundType.DHOL_TREBLE -> { pv.phase += (390f + 160f * exp(-tSec * 40f)) * pv.pitchRatio * invSr; (sin(TWO_PI * pv.phase) * 0.55f + white * exp(-tSec * 40f) * 0.45f) * exp(-tSec * 16f) }
            PadSoundType.CRASH_CYM -> { val hp = white - pv.prevNoise * 0.88f; pv.prevNoise = white; hp * exp(-tSec * 3.2f) * 0.52f }
            PadSoundType.SHAKER -> { (white - pv.prevNoise * 0.82f).also { pv.prevNoise = white } * sin(progress * PI.toFloat()) * 0.34f }
            PadSoundType.CHORD_HIT_MAJ -> { pv.phase += 261.63f * pv.pitchRatio * invSr; pv.phase2 += 329.63f * pv.pitchRatio * invSr; val p3 = (pv.phase * 1.498f) % 1f; (((pv.phase % 1f) * 2f - 1f) + ((pv.phase2 % 1f) * 2f - 1f) + (p3 * 2f - 1f)) * 0.28f * envSlow }
            PadSoundType.TANPURA_LOOP -> { pv.phase += 130.81f * pv.pitchRatio * invSr; pv.phase2 += 196.0f * pv.pitchRatio * invSr; (sin(TWO_PI * pv.phase) * 0.35f + sin(TWO_PI * pv.phase2) * 0.28f + sin(TWO_PI * pv.phase * 2f) * 0.22f) * sin(progress * PI.toFloat()).pow(0.4f) * 0.55f }
            PadSoundType.DHAMSA -> { pv.phase += (56f + 78f * exp(-tSec * 18f)) * pv.pitchRatio * invSr; pv.phase2 += 118f * pv.pitchRatio * invSr; tanh(sin(TWO_PI * pv.phase) * 1.55f + sin(TWO_PI * pv.phase2) * 0.35f * envMed + white * exp(-tSec * 60f) * 0.22f) * exp(-tSec * 4.2f) * 1.05f }
            PadSoundType.MADOL -> { val f = (165f + 125f * exp(-tSec * 30f)) * pv.pitchRatio; pv.phase += f * invSr; pv.phase2 += f * 1.52f * invSr; (sin(TWO_PI * pv.phase) * 0.70f + sin(TWO_PI * pv.phase2) * 0.28f + white * exp(-tSec * 70f) * 0.28f) * exp(-tSec * 9.5f) * 0.92f }
            PadSoundType.DHAK -> { val f = (118f + 165f * exp(-tSec * 28f)) * pv.pitchRatio; pv.phase += f * invSr; pv.phase2 += 280f * pv.pitchRatio * invSr; tanh(sin(TWO_PI * pv.phase) * 1.35f + sin(TWO_PI * pv.phase2) * 0.32f * envFast + white * exp(-tSec * 45f) * 0.36f) * exp(-tSec * 6.8f) * 0.98f }
            PadSoundType.DHOLAK_BASS -> { val bf = (94f + 68f * sin(min(progress * 2.8f, 1f) * PI.toFloat())) * pv.pitchRatio; pv.phase += bf * invSr; tanh(sin(TWO_PI * pv.phase) * 1.3f) * exp(-tSec * 7.2f) * 0.94f }
            PadSoundType.DHOLAK_TREB -> { val tf = (325f + 145f * exp(-tSec * 42f)) * pv.pitchRatio; pv.phase += tf * invSr; pv.phase2 += tf * 1.92f * invSr; (sin(TWO_PI * pv.phase) * 0.60f + sin(TWO_PI * pv.phase2) * 0.26f + white * exp(-tSec * 65f) * 0.35f) * exp(-tSec * 14f) * 0.85f }
            PadSoundType.MANJIRA -> { pv.phase += 4220f * pv.pitchRatio * invSr; pv.phase2 += 6710f * pv.pitchRatio * invSr; val ring = sin(TWO_PI * pv.phase) * 0.45f + sin(TWO_PI * pv.phase2) * 0.35f; (ring + (white - pv.prevNoise * 0.85f).also { pv.prevNoise = white } * 0.25f) * exp(-tSec * 7.8f) * 0.62f }
            PadSoundType.CHENDA -> { val f = (145f + 190f * exp(-tSec * 36f)) * pv.pitchRatio; pv.phase += f * invSr; tanh(sin(TWO_PI * pv.phase) * 1.4f + white * exp(-tSec * 38f) * 0.52f) * exp(-tSec * 10.5f) * 0.96f }
        }
    }

    private fun writeWavFile(file: File, pcmData: ByteArray, sampleRate: Int, channels: Int, bitsPerSample: Int) {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(pcmData.size + 36); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1.toShort()); putShort(channels.toShort())
            putInt(sampleRate); putInt(byteRate); putShort((channels * bitsPerSample / 8).toShort())
            putShort(bitsPerSample.toShort()); put("data".toByteArray()); putInt(pcmData.size)
        }.array()
        FileOutputStream(file).use { out -> out.write(header); out.write(pcmData) }
    }
}
