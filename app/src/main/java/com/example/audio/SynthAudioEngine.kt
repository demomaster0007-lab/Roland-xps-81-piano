package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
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
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Real-time, zero-GC low-latency stereo polyphonic DSP synthesizer engine.
 * Runs on an URGENT_AUDIO background thread backed by AudioTrack PERFORMANCE_MODE_LOW_LATENCY
 * (routes directly to AAudio on modern Android devices).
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
    }

    @Volatile var sampleRate: Int = initialSampleRate
        private set
    @Volatile var bufferFrames: Int = initialBufferFrames
        private set
    @Volatile var maxPolyphony: Int = 24

    @Volatile private var effects = EffectsConfig()
    @Volatile private var pitchBendSemis: Float = 0f // -2..+2
    @Volatile private var modWheel: Float = 0f       // 0..1
    @Volatile private var sustainPedal: Boolean = false

    private val voiceLock = ReentrantLock()
    private val running = AtomicBoolean(false)
    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    private val _activeVoicesCount = MutableStateFlow(0)
    val activeVoicesCount: StateFlow<Int> = _activeVoicesCount.asStateFlow()

    private val _peakLevel = MutableStateFlow(0f)
    val peakLevel: StateFlow<Float> = _peakLevel.asStateFlow()

    private val _audioError = MutableStateFlow<String?>(null)
    val audioError: StateFlow<String?> = _audioError.asStateFlow()

    // Live audio WAV recording buffer (guarded by recordLock)
    private val isRecordingAudio = AtomicBoolean(false)
    private val recordLock = ReentrantLock()
    private var recordedPcm = ByteArrayOutputStream()
    private val recordedSampleFrames = AtomicInteger(0)

    // Custom loaded WAV sample for user SFZ/WAV playback (mono normalized float -1..1)
    @Volatile private var customSampleData: FloatArray? = null
    @Volatile private var customSampleRate: Int = 44100
    @Volatile private var customSampleRootMidi: Int = 60
    @Volatile var useCustomSample: Boolean = false

    // Fast deterministic PRNG for real-time noise (zero allocation)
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
        var pan = 0f // -1..1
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
        var noteGain = 0f
        var toneDecayRate = 1f
        var isReleased = false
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
        var lpState = 0f
        var hpState = 0f
        var prevNoise = 0f
    }

    private val voices = Array(MAX_VOICES) { Voice() }
    private val percVoices = Array(MAX_PERC_VOICES) { PercVoice() }
    private var voiceAgeCounter = 0L

    // DSP Filter (State Variable Filter stereo)
    private var svfLowL = 0f; private var svfBandL = 0f
    private var svfLowR = 0f; private var svfBandR = 0f

    // 3-Band EQ states
    private var eqLowL = 0f; private var eqHighL = 0f
    private var eqLowR = 0f; private var eqHighR = 0f

    // Delay / Echo stereo buffer
    private var delayBufL = FloatArray(48000)
    private var delayBufR = FloatArray(48000)
    private var delayIdx = 0

    // Chorus stereo buffer
    private val chorusBufL = FloatArray(CHORUS_BUF_SIZE)
    private val chorusBufR = FloatArray(CHORUS_BUF_SIZE)
    private var chorusIdx = 0
    private var chorusLfoPhase = 0f

    // Flanger stereo buffer
    private val flangerBufL = FloatArray(FLANGER_BUF_SIZE)
    private val flangerBufR = FloatArray(FLANGER_BUF_SIZE)
    private var flangerIdx = 0
    private var flangerLfoPhase = 0f

    // Phaser all-pass states
    private var phaserPhase = 0f
    private var phaserL = FloatArray(4)
    private var phaserR = FloatArray(4)

    // Schroeder Reverb comb + all-pass banks (per ear slight spread)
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

    // Tremolo LFO
    private var tremoloPhase = 0f
    private var compEnv = 1f

    // Loop pad scheduler
    private val activeLoopPads = mutableSetOf<Int>()
    private val loopPadSamples = IntArray(16)
    private val loopPadConfigs = arrayOfNulls<AudioPadItem>(16)

    // Metronome click trigger
    @Volatile private var metronomeTrigger = 0 // 0=none, 1=accent, 2=beat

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
                val blockPeak = renderBlock(pcmShort, framesPerBlock)
                try {
                    track.write(pcmShort, 0, pcmShort.size)
                } catch (_: Exception) {
                    break
                }

                if (isRecordingAudio.get()) {
                    var bi = 0
                    for (i in pcmShort.indices) {
                        val s = pcmShort[i].toInt()
                        recordBytes[bi++] = (s and 0xFF).toByte()
                        recordBytes[bi++] = ((s ushr 8) and 0xFF).toByte()
                    }
                    recordLock.withLock {
                        recordedPcm.write(recordBytes, 0, recordBytes.size)
                        recordedSampleFrames.addAndGet(framesPerBlock)
                    }
                }

                uiCounter++
                if (uiCounter >= 4) {
                    uiCounter = 0
                    _peakLevel.value = blockPeak
                    var active = 0
                    for (v in voices) if (v.active) active++
                    for (pv in percVoices) if (pv.active) active++
                    _activeVoicesCount.value = active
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

    fun setPitchBend(semis: Float) {
        pitchBendSemis = semis.coerceIn(-2f, 2f)
    }

    fun setModWheel(value: Float) {
        modWheel = value.coerceIn(0f, 1f)
    }

    fun setSustain(enabled: Boolean) {
        sustainPedal = enabled
        if (!enabled) {
            voiceLock.withLock {
                for (v in voices) {
                    if (v.active && v.sustainHeld) {
                        v.sustainHeld = false
                        v.stage = EnvStage.RELEASE
                        v.isReleased = true
                    }
                }
            }
        }
    }

    fun noteOn(midiNote: Int, velocity: Float, tone: SynthTone) {
        val vel = velocity.coerceIn(0.08f, 1f)
        voiceLock.withLock {
            // Re-trigger same note cleanly
            var chosen: Voice? = voices.firstOrNull { it.active && it.midiNote == midiNote && it.tone.id == tone.id }
            if (chosen == null) {
                chosen = voices.firstOrNull { !it.active }
            }
            if (chosen == null) {
                // Voice stealing: oldest released, else oldest active
                val limit = maxPolyphony.coerceIn(4, MAX_VOICES)
                chosen = voices.take(limit).filter { it.isReleased }.minByOrNull { it.age }
                    ?: voices.take(limit).minByOrNull { it.age }
                    ?: voices.first()
            }
            chosen.apply {
                active = true
                this.midiNote = midiNote
                this.velocity = vel
                this.tone = tone
                frequency = MusicTheory.midiToFrequency(midiNote + effects.pitchShiftSemis)
                stage = EnvStage.ATTACK
                env = max(env * 0.15f, 0f)
                sustainHeld = false
                isReleased = false
                age = ++voiceAgeCounter
                // Natural stereo keybed panning (low notes slightly left, high notes slightly right)
                pan = ((midiNote - 60).toFloat() / 36f).coerceIn(-0.65f, 0.65f)
                phase1 = 0f
                phase2 = 0.25f
                phase3 = 0.5f
                phase4 = 0.75f
                phaseMod = 0f
                clickEnv = 1f
                samplePos = 0.0
                isCustomSample = useCustomSample && customSampleData != null
                noteGain = (0.38f + vel * 0.62f)
                // Higher piano notes decay faster naturally
                toneDecayRate = (1.35f - ((midiNote - 24).toFloat() / 72f) * 0.75f).coerceIn(0.55f, 1.85f)
            }
        }
    }

    fun noteOff(midiNote: Int, toneId: String? = null) {
        voiceLock.withLock {
            for (v in voices) {
                if (v.active && v.midiNote == midiNote && (toneId == null || v.tone.id == toneId)) {
                    if (sustainPedal) {
                        v.sustainHeld = true
                    } else if (v.stage != EnvStage.RELEASE) {
                        v.stage = EnvStage.RELEASE
                        v.isReleased = true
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
        pv.lpState = 0f
        pv.hpState = 0f
        pv.prevNoise = 0f
        pv.durationSamples = when (soundType) {
            PadSoundType.HIHAT_CLOSED, PadSoundType.SHAKER -> (sr * 0.09f).toInt()
            PadSoundType.CLAP_HALL, PadSoundType.SNARE_CRISPY -> (sr * 0.24f).toInt()
            PadSoundType.HIHAT_OPEN, PadSoundType.TABLA_NA -> (sr * 0.42f).toInt()
            PadSoundType.KICK_STAGE, PadSoundType.DHOL_TREBLE -> (sr * 0.34f).toInt()
            PadSoundType.KICK_808, PadSoundType.DHOL_BASS, PadSoundType.TABLA_DHA -> (sr * 0.56f).toInt()
            PadSoundType.CRASH_CYM -> (sr * 1.15f).toInt()
            PadSoundType.CHORD_HIT_MAJ -> (sr * 0.65f).toInt()
            PadSoundType.TANPURA_LOOP -> (sr * 2.4f).toInt()
            else -> (sr * 0.38f).toInt()
        }
    }

    fun startAudioRecording() {
        recordLock.withLock {
            recordedPcm = ByteArrayOutputStream()
            recordedSampleFrames.set(0)
        }
        isRecordingAudio.set(true)
    }

    fun stopAudioRecordingToWav(outputFile: File): Long {
        isRecordingAudio.set(false)
        val pcmBytes: ByteArray
        val frames: Int
        recordLock.withLock {
            pcmBytes = recordedPcm.toByteArray()
            frames = recordedSampleFrames.get()
            recordedPcm.reset()
        }
        writeWavFile(outputFile, pcmBytes, sampleRate, 2, 16)
        return (frames.toLong() * 1000L) / sampleRate.toLong()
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
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun renderBlock(outPcm: ShortArray, frames: Int): Float {
        val sr = sampleRate.toFloat()
        val invSr = 1f / sr
        val fx = effects
        val bendRatio = 2.0.pow(pitchBendSemis / 12.0).toFloat()
        val masterGain = (fx.masterVolume * fx.expression).coerceIn(0f, 1.2f)
        val vibGlobal = (fx.vibratoDepth + modWheel * 0.5f).coerceIn(0f, 1f)

        // Filter coefficients (Chamberlin SVF)
        val cutoffHz = (120f * (140f).pow(fx.cutoff.coerceIn(0f, 1f))).coerceIn(80f, sr * 0.42f)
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
        }
        val revDamp = when (fx.reverbType) {
            ReverbType.HALL -> 0.25f
            ReverbType.PLATE -> 0.12f
            ReverbType.ROOM -> 0.42f
        }

        val eqLowGain = 0.5f + fx.eqLow
        val eqMidGain = 0.5f + fx.eqMid
        val eqHighGain = 0.5f + fx.eqHigh
        val distDrive = 1f + fx.distortion * 12f
        val width = fx.stereoWidth.coerceIn(0f, 1f)

        // Loop pad update (outside sample loop for efficiency)
        val loopPeriod = (sr * 2.2f).toInt()

        var blockPeak = 0f
        var metroVal = metronomeTrigger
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

                // Handle loop pad retriggers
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

                // Synthesize active melodic voices
                for (v in voices) {
                    if (!v.active) continue
                    val tone = v.tone

                    // ADSR envelope
                    val atk = (tone.attack + fx.attackOffset).coerceIn(0.001f, 3.0f)
                    val dec = ((tone.decay * v.toneDecayRate) + fx.decayOffset).coerceIn(0.02f, 5.0f)
                    val sus = (tone.sustain * 0.55f + fx.sustainLevel * 0.45f).coerceIn(0.0f, 1.0f)
                    val rel = (tone.release + fx.releaseOffset).coerceIn(0.02f, 4.0f)

                    when (v.stage) {
                        EnvStage.ATTACK -> {
                            v.env += invSr / atk
                            if (v.env >= 1f) {
                                v.env = 1f
                                v.stage = EnvStage.DECAY
                            }
                        }
                        EnvStage.DECAY -> {
                            val decStep = (invSr / dec) * (1.2f + v.env * 1.5f)
                            v.env -= decStep
                            if (v.env <= sus) {
                                v.env = sus
                                v.stage = if (sus < 0.015f) EnvStage.RELEASE else EnvStage.SUSTAIN
                            }
                        }
                        EnvStage.SUSTAIN -> {
                            // Natural slow acoustic decay for pianos/plucks
                            if (tone.arch == SynthArchitecture.ACOUSTIC_PIANO ||
                                tone.arch == SynthArchitecture.PLUCKED_SITAR ||
                                tone.arch == SynthArchitecture.GUITAR_PLUCK ||
                                tone.arch == SynthArchitecture.SANTOOR
                            ) {
                                v.env *= (1f - invSr * 0.6f)
                                if (v.env < 0.003f) {
                                    v.active = false
                                    v.stage = EnvStage.IDLE
                                    continue
                                }
                            }
                        }
                        EnvStage.RELEASE -> {
                            v.env -= invSr / rel
                            if (v.env <= 0.001f) {
                                v.env = 0f
                                v.active = false
                                v.stage = EnvStage.IDLE
                                continue
                            }
                        }
                        EnvStage.IDLE -> {
                            v.active = false
                            continue
                        }
                    }

                    // Vibrato LFO
                    v.lfoPhase += tone.vibratoRate * invSr
                    if (v.lfoPhase >= 1f) v.lfoPhase -= 1f
                    val vibDepth = (tone.vibratoDepth + vibGlobal * 0.65f)
                    val vibMult = 1f + sin(TWO_PI * v.lfoPhase) * vibDepth * 0.014f

                    val freq = v.frequency * bendRatio * vibMult
                    val inc = freq * invSr
                    v.phase1 += inc; if (v.phase1 >= 1f) v.phase1 -= 1f
                    val det = tone.detune * 0.014f
                    v.phase2 += inc * (1f + det); if (v.phase2 >= 1f) v.phase2 -= 1f
                    v.phase3 += inc * (1f - det * 0.9f); if (v.phase3 >= 1f) v.phase3 -= 1f
                    v.phase4 += inc * (1f + det * 1.9f); if (v.phase4 >= 1f) v.phase4 -= 1f
                    v.phaseMod += inc * tone.fmRatio; if (v.phaseMod >= 1f) v.phaseMod -= 1f
                    v.clickEnv *= 0.992f

                    val sig = if (v.isCustomSample && customSampleData != null) {
                        val buf = customSampleData!!
                        val rateRatio = (customSampleRate.toFloat() / sr) *
                            2.0.pow((v.midiNote - customSampleRootMidi + effects.pitchShiftSemis) / 12.0).toFloat() * bendRatio
                        val idx = v.samplePos.toInt()
                        if (idx >= buf.size - 1) {
                            v.active = false
                            0f
                        } else {
                            val frac = (v.samplePos - idx).toFloat()
                            v.samplePos += rateRatio
                            buf[idx] * (1f - frac) + buf[idx + 1] * frac
                        }
                    } else {
                        synthesizeVoiceSample(v, inc)
                    }

                    // Per-voice brightness smoothing (velocity-sensitive warmth)
                    val voiceCut = (0.12f + tone.brightness * 0.55f + v.velocity * 0.25f + modWheel * 0.2f).coerceIn(0.08f, 0.95f)
                    v.lpState += (sig - v.lpState) * voiceCut
                    val outSample = v.lpState * v.env * v.noteGain * 0.34f

                    val gainL = (1f - v.pan * 0.5f * width)
                    val gainR = (1f + v.pan * 0.5f * width)
                    sumL += outSample * gainL
                    sumR += outSample * gainR
                    fxSendSum += outSample
                }

                // Synthesize active percussion / pad voices
                for (pv in percVoices) {
                    if (!pv.active) continue
                    val pSig = synthesizePercSample(pv, sr, invSr)
                    sumL += pSig * pv.volume * 0.52f
                    sumR += pSig * pv.volume * 0.52f
                    fxSendSum += pSig * pv.volume * pv.fxSend
                    pv.ageSamples++
                    if (pv.ageSamples >= pv.durationSamples) pv.active = false
                }

                // Metronome click
                if (metroEnv > 0.002f) {
                    val mFreq = if (metroVal == 1) 1320f else 880f
                    metroPhase += mFreq * invSr
                    if (metroPhase >= 1f) metroPhase -= 1f
                    val click = sin(TWO_PI * metroPhase) * metroEnv * 0.32f
                    sumL += click
                    sumR += click
                    metroEnv *= 0.992f
                }

                // Distortion / Warm Saturation
                if (fx.distortion > 0.01f) {
                    sumL = tanh(sumL * distDrive) / sqrt(distDrive * 0.5f + 0.5f)
                    sumR = tanh(sumR * distDrive) / sqrt(distDrive * 0.5f + 0.5f)
                }

                // Global State Variable Filter (LPF / HPF)
                svfLowL += f * svfBandL
                val hpL = sumL - svfLowL - q * svfBandL
                svfBandL += f * hpL
                svfLowR += f * svfBandR
                val hpR = sumR - svfLowR - q * svfBandR
                svfBandR += f * hpR

                if (fx.filterMode == FilterMode.LOW_PASS) {
                    sumL = svfLowL; sumR = svfLowR
                } else {
                    sumL = hpL; sumR = hpR
                }

                // Tremolo
                if (fx.tremoloDepth > 0.01f) {
                    tremoloPhase += 4.8f * invSr
                    if (tremoloPhase >= 1f) tremoloPhase -= 1f
                    val trem = 1f - fx.tremoloDepth * 0.5f * (0.5f + 0.5f * sin(TWO_PI * tremoloPhase))
                    sumL *= trem; sumR *= trem
                }

                // Stereo Chorus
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

                // Stereo Flanger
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

                // Phaser (4-stage subtle notch sweep)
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

                // Stereo Ping-Pong Delay / Echo
                if (delayMix > 0.01f) {
                    val readIdx = (delayIdx - delaySamples + delayBufL.size) % delayBufL.size
                    val dL = delayBufL[readIdx]
                    val dR = delayBufR[readIdx]
                    delayBufL[delayIdx] = sumL + dR * delayFb
                    delayBufR[delayIdx] = sumR + dL * delayFb
                    sumL += dL * delayMix * 0.58f
                    sumR += dR * delayMix * 0.58f
                } else {
                    delayBufL[delayIdx] = 0f
                    delayBufR[delayIdx] = 0f
                }
                delayIdx = (delayIdx + 1) % delayBufL.size

                // Schroeder Reverb (Hall / Room / Plate)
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
                        apL[iL] = rL + bufOutL * 0.5f
                        rL = bufOutL - rL * 0.5f
                        apIdxL[i] = (iL + 1) % apL.size

                        val apR = apBufsR[i]; val iR = apIdxR[i]
                        val bufOutR = apR[iR]
                        apR[iR] = rR + bufOutR * 0.5f
                        rR = bufOutR - rR * 0.5f
                        apIdxR[i] = (iR + 1) % apR.size
                    }
                    sumL += rL * revMix * 0.52f
                    sumR += rR * revMix * 0.52f
                }

                // 3-Band EQ (Low Shelf / Mid / High)
                eqLowL += (sumL - eqLowL) * 0.045f
                eqHighL += (sumL - eqHighL) * 0.32f
                val midL = eqHighL - eqLowL
                val topL = sumL - eqHighL
                sumL = eqLowL * eqLowGain + midL * eqMidGain + topL * eqHighGain

                eqLowR += (sumR - eqLowR) * 0.045f
                eqHighR += (sumR - eqHighR) * 0.32f
                val midR = eqHighR - eqLowR
                val topR = sumR - eqHighR
                sumR = eqLowR * eqLowGain + midR * eqMidGain + topR * eqHighGain

                // Master gain + gentle bus compressor + soft limiter
                sumL *= masterGain
                sumR *= masterGain
                val instAbs = max(abs(sumL), abs(sumR))
                if (fx.compressor > 0.05f) {
                    val thresh = 0.65f - fx.compressor * 0.30f
                    val targetGain = if (instAbs > thresh) thresh / (instAbs + 0.0001f) else 1f
                    compEnv += (targetGain - compEnv) * (if (targetGain < compEnv) 0.02f else 0.0015f)
                    val makeup = 1f + fx.compressor * 0.35f
                    sumL *= compEnv * makeup
                    sumR *= compEnv * makeup
                }

                val outL = tanh(sumL * 1.1f).coerceIn(-1f, 1f)
                val outR = tanh(sumR * 1.1f).coerceIn(-1f, 1f)
                val pk = max(abs(outL), abs(outR))
                if (pk > blockPeak) blockPeak = pk

                val idx = n * 2
                outPcm[idx] = (outL * 32767f).toInt().toShort()
                outPcm[idx + 1] = (outR * 32767f).toInt().toShort()
            }
        } finally {
            voiceLock.unlock()
        }
        return blockPeak
    }

    private fun synthesizeVoiceSample(v: Voice, inc: Float): Float {
        val p1 = v.phase1
        val p2 = v.phase2
        val p3 = v.phase3
        val p4 = v.phase4
        val pm = v.phaseMod
        val t = v.tone
        val vel = v.velocity

        return when (t.arch) {
            SynthArchitecture.ACOUSTIC_PIANO -> {
                // Multi-partial acoustic piano modeling with harmonic tilt + subtle hammer transient
                val fund = sin(TWO_PI * p1) * 0.52f + sin(TWO_PI * p2) * 0.24f
                val h2 = sin(TWO_PI * (p1 * 2f + 0.003f)) * (0.28f + vel * 0.14f) * t.brightness
                val h3 = sin(TWO_PI * (p1 * 3f + 0.008f)) * (0.14f + vel * 0.10f) * t.brightness
                val h4 = sin(TWO_PI * (p1 * 4f + 0.014f)) * 0.07f * t.brightness * v.env
                val h5 = sin(TWO_PI * (p1 * 5f)) * 0.04f * t.brightness * v.env
                val hammer = nextNoise() * v.clickEnv * v.clickEnv * t.noiseAmt * (0.6f + vel * 0.7f)
                fund + h2 + h3 + h4 + h5 + hammer
            }

            SynthArchitecture.FM_EPIANO -> {
                // Authentic FM Rhodes / Wurlitzer / DX tine synthesis
                val modIdx = t.fmIndex * (1.5f * v.env + 0.35f) * (0.6f + vel * 0.9f)
                val mod = sin(TWO_PI * pm) * modIdx
                val carrier = sin(TWO_PI * p1 + mod)
                val warmBody = sin(TWO_PI * p2) * 0.32f
                val bark = if (t.id == "ep_wurli") tanh(carrier * 2.2f) * 0.25f else 0f
                val tine = sin(TWO_PI * (p1 * 4f)) * v.clickEnv * 0.18f * t.brightness
                carrier * 0.65f + warmBody + tine + bark
            }

            SynthArchitecture.DRAWBAR_ORGAN -> {
                // 9-Drawbar additive organ with rotary modulation + percussive key click
                val d16 = sin(TWO_PI * (p1 * 0.5f)) * 0.34f
                val d8 = sin(TWO_PI * p1) * 0.38f
                val d5 = sin(TWO_PI * (p1 * 1.5f)) * 0.18f
                val d4 = sin(TWO_PI * (p1 * 2f)) * 0.24f * t.brightness
                val d2 = sin(TWO_PI * (p1 * 4f)) * 0.14f * t.brightness
                val d1 = sin(TWO_PI * (p1 * 8f)) * 0.06f * t.brightness
                val click = nextNoise() * v.clickEnv * 0.15f
                d16 + d8 + d5 + d4 + d2 + d1 + click
            }

            SynthArchitecture.ENSEMBLE_STRINGS -> {
                // Multi-oscillator detuned bow-saw ensemble
                val s1 = (p1 * 2f - 1f)
                val s2 = (p2 * 2f - 1f)
                val s3 = (p3 * 2f - 1f)
                val s4 = (p4 * 2f - 1f)
                val bow = nextNoise() * 0.04f * t.noiseAmt * (0.4f + v.clickEnv)
                (s1 + s2 + s3 + s4) * 0.24f + sin(TWO_PI * p1) * 0.22f + bow
            }

            SynthArchitecture.ANALOG_SYNTH -> {
                val saw = (p1 * 2f - 1f) * 0.45f + (p2 * 2f - 1f) * 0.35f
                val sub = (if (p1 < 0.5f) 1f else -1f) * 0.22f
                val pulse = (if (p3 < 0.36f) 0.8f else -0.8f) * 0.20f * t.brightness
                saw + sub + pulse
            }

            SynthArchitecture.SUPER_SAW -> {
                // Huge 4-voice detuned hypersaw + sub punch
                val ss = ((p1 * 2f - 1f) + (p2 * 2f - 1f) + (p3 * 2f - 1f) + (p4 * 2f - 1f)) * 0.28f
                val sub = sin(TWO_PI * (p1 * 0.5f)) * 0.26f
                ss + sub
            }

            SynthArchitecture.PAD_ATMOSPHERE -> {
                val drift = sin(TWO_PI * v.lfoPhase) * 0.25f
                val w1 = sin(TWO_PI * p1) * 0.32f
                val w2 = (p2 * 2f - 1f) * 0.20f * t.brightness
                val w3 = (p3 * 2f - 1f) * 0.20f * t.brightness
                val shimmer = sin(TWO_PI * (p4 * 2f + drift * 0.1f)) * 0.16f * t.brightness
                w1 + w2 + w3 + shimmer
            }

            SynthArchitecture.HARMONIUM -> {
                // Double-reed bellows warmth with rich odd/even harmonics
                val reed1 = (p1 * 2f - 1f) * 0.42f
                val reed2 = (p2 * 2f - 1f) * 0.38f
                val nasal = sin(TWO_PI * (p1 * 3f)) * 0.22f * t.brightness
                val air = nextNoise() * t.noiseAmt * 0.08f
                (reed1 + reed2) * 0.55f + nasal + air
            }

            SynthArchitecture.PLUCKED_SITAR -> {
                // Signature sitar jawari buzz via wave-folded harmonics + sympathetic drone shimmer
                val raw = sin(TWO_PI * p1) + sin(TWO_PI * (p1 * 2f)) * 0.65f + sin(TWO_PI * (p1 * 3f)) * 0.48f
                val jawari = sin(raw * (1.8f + v.env * 1.4f)) * 0.55f
                val drone = sin(TWO_PI * (p2 * 1.5f)) * 0.14f * v.env
                val pluck = nextNoise() * v.clickEnv * 0.35f
                jawari + drone + pluck
            }

            SynthArchitecture.SANTOOR -> {
                // Shimmering struck-string cluster with glassy metallic upper partials
                val s1 = sin(TWO_PI * p1) * 0.44f
                val s2 = sin(TWO_PI * p2 * 2f) * 0.32f * t.brightness
                val s3 = sin(TWO_PI * p3 * 3.01f) * 0.20f * v.env
                val s4 = sin(TWO_PI * p4 * 4.02f) * 0.12f * v.clickEnv
                val strike = nextNoise() * v.clickEnv * 0.25f
                s1 + s2 + s3 + s4 + strike
            }

            SynthArchitecture.BREATH_FLUTE -> {
                // Pure woody bansuri/flute with soft breath chiff
                val core = sin(TWO_PI * p1) * 0.72f + sin(TWO_PI * p1 * 2f) * 0.16f * t.brightness
                val breath = nextNoise() * t.noiseAmt * (0.12f + v.clickEnv * 0.42f)
                core + breath
            }

            SynthArchitecture.REED_SHEHNAI -> {
                // Expressive double-reed nasal formant wave
                val sq = if (p1 < 0.42f) 0.75f else -0.75f
                val saw = (p2 * 2f - 1f) * 0.48f
                val formant = sin(TWO_PI * p1 * 3f) * 0.32f * t.brightness
                val breath = nextNoise() * t.noiseAmt * 0.12f
                (sq * 0.4f + saw * 0.35f + formant) + breath
            }

            SynthArchitecture.TANPURA_DRONE -> {
                val g1 = sin(TWO_PI * p1) * 0.35f
                val g2 = sin(TWO_PI * p2 * 1.5f) * 0.28f
                val g3 = sin(TWO_PI * p3 * 2.0f) * 0.24f
                val jawari = sin((p1 * 5f + sin(TWO_PI * v.lfoPhase) * 0.2f) * TWO_PI) * 0.14f
                g1 + g2 + g3 + jawari
            }

            SynthArchitecture.GUITAR_PLUCK -> {
                val body = sin(TWO_PI * p1) * 0.50f + sin(TWO_PI * p1 * 2f) * 0.28f * t.brightness
                val stringBite = (p1 * 2f - 1f) * v.env * 0.35f * t.brightness
                val pick = nextNoise() * v.clickEnv * 0.28f
                body + stringBite + pick
            }

            SynthArchitecture.BRASS_SECTION -> {
                val bl = (p1 * 2f - 1f) * 0.42f + (p2 * 2f - 1f) * 0.34f + (p3 * 2f - 1f) * 0.28f
                val puff = nextNoise() * v.clickEnv * 0.16f
                tanh((bl * (0.8f + v.env * 1.2f)) + puff) * 0.72f
            }

            SynthArchitecture.CHOIR_FORMANT -> {
                val aah = sin(TWO_PI * p1) * 0.42f + sin(TWO_PI * p2 * 2f) * 0.26f + sin(TWO_PI * p3 * 3f) * 0.20f
                val ooh = sin(TWO_PI * p4 * 1.004f) * 0.26f
                val air = nextNoise() * 0.05f
                aah + ooh + air
            }

            SynthArchitecture.TABLA_PERC, SynthArchitecture.DRUM_KIT -> {
                // Pitched melodic membrane/drum synth for keyboard drum kit & tabla keys
                val pitchEnv = 1f + v.clickEnv * (if (t.id == "ind_dhol") 1.8f else 0.9f)
                val toneHit = sin(TWO_PI * p1 * pitchEnv) * 0.72f
                val noiseHit = nextNoise() * v.clickEnv * 0.55f
                toneHit + noiseHit
            }
        }
    }

    private fun synthesizePercSample(pv: PercVoice, sr: Float, invSr: Float): Float {
        val tSec = pv.ageSamples * invSr
        val dur = pv.durationSamples * invSr
        val progress = (tSec / max(dur, 0.001f)).coerceIn(0f, 1f)
        val envFast = exp(-tSec * 22f)
        val envMed = exp(-tSec * 10f)
        val envSlow = exp(-tSec * 4.5f)
        val white = nextNoise()

        return when (pv.soundType) {
            PadSoundType.KICK_808 -> {
                val freq = (48f + 135f * exp(-tSec * 36f)) * pv.pitchRatio
                pv.phase += freq * invSr
                sin(TWO_PI * pv.phase) * envSlow * 1.1f
            }
            PadSoundType.KICK_STAGE -> {
                val freq = (62f + 190f * exp(-tSec * 48f)) * pv.pitchRatio
                pv.phase += freq * invSr
                val click = white * exp(-tSec * 140f) * 0.35f
                tanh((sin(TWO_PI * pv.phase) * 1.3f + click)) * envMed
            }
            PadSoundType.SNARE_CRISPY -> {
                val freq = 185f * pv.pitchRatio
                pv.phase += freq * invSr
                val body = sin(TWO_PI * pv.phase) * exp(-tSec * 26f) * 0.55f
                val snap = (white - pv.prevNoise * 0.6f) * exp(-tSec * 18f) * 0.72f
                pv.prevNoise = white
                body + snap
            }
            PadSoundType.CLAP_HALL -> {
                val burst = if (tSec < 0.045f) (sin(tSec * 520f) * 0.5f + 0.5f) else 1f
                val hp = white - pv.prevNoise * 0.7f
                pv.prevNoise = white
                hp * envFast * burst * 0.85f
            }
            PadSoundType.HIHAT_CLOSED -> {
                val hp = white - pv.prevNoise * 0.92f
                pv.prevNoise = white
                hp * exp(-tSec * 55f) * 0.58f
            }
            PadSoundType.HIHAT_OPEN -> {
                val hp = white - pv.prevNoise * 0.90f
                pv.prevNoise = white
                hp * exp(-tSec * 9.5f) * 0.48f
            }
            PadSoundType.TOM_HIGH, PadSoundType.TOM_LOW -> {
                val baseF = if (pv.soundType == PadSoundType.TOM_HIGH) 220f else 110f
                val freq = (baseF + baseF * 0.8f * exp(-tSec * 22f)) * pv.pitchRatio
                pv.phase += freq * invSr
                sin(TWO_PI * pv.phase) * envMed * 0.95f
            }
            PadSoundType.TABLA_NA -> {
                val freq = 315f * pv.pitchRatio
                pv.phase += freq * invSr
                pv.phase2 += freq * 1.98f * invSr
                (sin(TWO_PI * pv.phase) * 0.72f + sin(TWO_PI * pv.phase2) * 0.34f + white * exp(-tSec * 95f) * 0.25f) * exp(-tSec * 8.5f)
            }
            PadSoundType.TABLA_DHA -> {
                // Classic Bayan bass pitch glide ("Ghe") + bright Na strike
                val bassF = (108f + 56f * sin(min(progress * 3.5f, 1f) * PI.toFloat())) * pv.pitchRatio
                pv.phase += bassF * invSr
                pv.phase2 += (310f * pv.pitchRatio) * invSr
                val ghe = sin(TWO_PI * pv.phase) * exp(-tSec * 6.5f) * 0.82f
                val na = sin(TWO_PI * pv.phase2) * exp(-tSec * 14f) * 0.42f
                ghe + na + white * exp(-tSec * 90f) * 0.16f
            }
            PadSoundType.DHOL_BASS -> {
                val freq = (88f + 85f * exp(-tSec * 24f)) * pv.pitchRatio
                pv.phase += freq * invSr
                tanh(sin(TWO_PI * pv.phase) * 1.4f) * exp(-tSec * 7.5f) * 0.95f
            }
            PadSoundType.DHOL_TREBLE -> {
                val freq = (390f + 160f * exp(-tSec * 40f)) * pv.pitchRatio
                pv.phase += freq * invSr
                (sin(TWO_PI * pv.phase) * 0.55f + white * exp(-tSec * 40f) * 0.45f) * exp(-tSec * 16f)
            }
            PadSoundType.CRASH_CYM -> {
                val hp = white - pv.prevNoise * 0.88f
                pv.prevNoise = white
                hp * exp(-tSec * 3.2f) * 0.52f
            }
            PadSoundType.SHAKER -> {
                val envS = sin(progress * PI.toFloat())
                (white - pv.prevNoise * 0.82f).also { pv.prevNoise = white } * envS * 0.34f
            }
            PadSoundType.CHORD_HIT_MAJ -> {
                val r = pv.pitchRatio
                pv.phase += 261.63f * r * invSr
                pv.phase2 += 329.63f * r * invSr
                val p3 = (pv.phase * 1.498f) % 1f
                (((pv.phase % 1f) * 2f - 1f) + ((pv.phase2 % 1f) * 2f - 1f) + (p3 * 2f - 1f)) * 0.28f * envSlow
            }
            PadSoundType.TANPURA_LOOP -> {
                val r = pv.pitchRatio
                pv.phase += 130.81f * r * invSr
                pv.phase2 += 196.0f * r * invSr
                val envT = sin(progress * PI.toFloat()).pow(0.4f)
                (sin(TWO_PI * pv.phase) * 0.35f + sin(TWO_PI * pv.phase2) * 0.28f + sin(TWO_PI * pv.phase * 2f) * 0.22f) * envT * 0.55f
            }
        }
    }

    private fun writeWavFile(file: File, pcmData: ByteArray, sampleRate: Int, channels: Int, bitsPerSample: Int) {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val totalDataLen = pcmData.size + 36
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(totalDataLen)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1.toShort()) // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * bitsPerSample / 8).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray())
            putInt(pcmData.size)
        }.array()
        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmData)
        }
    }
}
