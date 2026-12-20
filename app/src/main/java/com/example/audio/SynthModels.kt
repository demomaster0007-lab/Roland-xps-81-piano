package com.example.audio

enum class ToneCategory(val label: String, val shortLabel: String) {
    PIANO("Piano", "PNO"),
    E_PIANO("Electric Piano", "E.PNO"),
    ORGAN("Organ", "ORG"),
    STRINGS("Strings", "STR"),
    SYNTH("Synthesizer", "SYN"),
    INDIAN("Indian Instruments", "IND"),
    OTHER("Guitar / Winds / Drums", "OTH")
}

enum class SynthArchitecture {
    ACOUSTIC_PIANO,
    FM_EPIANO,
    DRAWBAR_ORGAN,
    ENSEMBLE_STRINGS,
    ANALOG_SYNTH,
    SUPER_SAW,
    PAD_ATMOSPHERE,
    HARMONIUM,
    PLUCKED_SITAR,
    SANTOOR,
    BREATH_FLUTE,
    REED_SHEHNAI,
    TABLA_PERC,
    TANPURA_DRONE,
    GUITAR_PLUCK,
    BRASS_SECTION,
    CHOIR_FORMANT,
    DRUM_KIT
}

// Section 22: Advanced Synth Engines
enum class SynthEngineMode(val label: String, val shortLabel: String) {
    MULTI_SAMPLE("Sample Engine", "SMP"),
    VIRTUAL_ANALOG("Virtual Analog", "VA"),
    FM("FM Synth", "FM"),
    WAVETABLE("Wavetable", "WT"),
    ADDITIVE("Additive", "ADD"),
    SUBTRACTIVE("Subtractive", "SUB"),
    GRANULAR("Granular", "GRN")
}

enum class OscWaveform(val label: String) {
    SINE("Sine"),
    SAW("Saw"),
    SQUARE("Square"),
    TRIANGLE("Tri"),
    NOISE("Noise")
}

enum class LfoDestination(val label: String) {
    OFF("Off"),
    PITCH("Pitch"),
    CUTOFF("Cutoff"),
    AMP("Amp"),
    PAN("Pan"),
    RING("Ring")
}

enum class VoiceStealPolicy(val label: String) {
    OLDEST("Oldest"),
    QUIETEST("Quietest"),
    LOWEST("Lowest")
}

enum class DelayMode(val label: String) {
    STEREO("Stereo"),
    PING_PONG("Ping-Pong"),
    TAPE("Tape"),
    MULTI_TAP("Multi-Tap")
}

enum class PerformanceSceneMode(val label: String, val description: String) {
    LIVE_STAGE("Live Stage", "Punchy stage mix, bright EQ, quick splits"),
    STUDIO("Studio", "Flat reference dynamics, wide stereo field"),
    PRACTICE("Practice", "Warm tone, metronome ready, guide dots"),
    WORSHIP("Worship", "Lush hall reverb, soft pad layer, swell"),
    DJ("DJ Set", "Tight limiter, driving sub, stutter delay"),
    BAND("Band", "Mid-forward cut through guitars & drums")
}

enum class SongSection(val label: String) {
    INTRO("INTRO"),
    MAIN_A("MAIN A"),
    FILL("FILL"),
    BREAK("BREAK"),
    ENDING("ENDING")
}

enum class ReverbType(val label: String) {
    HALL("Hall"),
    ROOM("Room"),
    PLATE("Plate"),
    CONVOLUTION("Conv")
}

enum class FilterMode(val label: String) {
    LOW_PASS("LPF"),
    HIGH_PASS("HPF"),
    BAND_PASS("BPF")
}

enum class KeyboardLayout(val label: String, val keyCount: Int, val startMidi: Int) {
    KEYS_49("49-Key", 49, 36),
    KEYS_61("61-Key", 61, 36),
    KEYS_76("76-Key", 76, 28),
    KEYS_88("88-Key", 88, 21)
}

enum class PlayMode(val label: String) {
    SINGLE("Single"),
    DUAL("Dual"),
    SPLIT("Split"),
    LAYER("Layer")
}

enum class ArpPattern(val label: String) {
    OFF("Off"),
    UP("Up"),
    DOWN("Down"),
    UP_DOWN("Up/Down"),
    RANDOM("Random")
}

enum class VelocityCurve(val label: String) {
    SOFT("Soft"),
    MEDIUM("Medium"),
    HARD("Hard"),
    FIXED("Fixed")
}

enum class PresetCategory(val label: String) {
    CONCERT_PIANO("Concert Piano"),
    STAGE_PIANO("Stage Piano"),
    LIVE_PERFORMANCE("Live Performance"),
    WORSHIP("Worship"),
    BOLLYWOOD("Bollywood"),
    CLASSICAL("Classical"),
    CINEMATIC("Cinematic"),
    ELECTRONIC("Electronic"),
    AMBIENT("Ambient"),
    JAZZ("Jazz"),
    ROCK("Rock"),
    DANCE("Dance"),
    CUSTOM("Custom")
}

data class SynthDesignConfig(
    val engineMode: SynthEngineMode = SynthEngineMode.MULTI_SAMPLE,
    val osc1Waveform: OscWaveform = OscWaveform.SAW,
    val osc2Waveform: OscWaveform = OscWaveform.SQUARE,
    val osc2Mix: Float = 0.35f,
    val osc2Semitone: Int = 0,
    val oscSync: Boolean = false,
    val ringMod: Float = 0.0f,
    val fmDepth: Float = 0.35f,
    val fmRatio: Float = 2.0f,
    val wavetablePos: Float = 0.3f,
    val grainDensity: Float = 0.5f,
    val unisonVoices: Int = 1,          // 1..5
    val unisonDetune: Float = 0.16f,
    val lfoRateHz: Float = 4.2f,
    val lfoDepth: Float = 0.0f,
    val lfoDestination: LfoDestination = LfoDestination.PITCH,
    val filterEnvAmount: Float = 0.25f,
    val keyReleaseNoise: Float = 0.18f, // Mechanical piano damper release
    val pedalNoise: Float = 0.20f,
    val roundRobinEnabled: Boolean = true,
    val velocityCrossfade: Boolean = true,
    val voiceStealPolicy: VoiceStealPolicy = VoiceStealPolicy.OLDEST,
    val micCloseMix: Float = 0.72f,     // Close vs Room mic balance
    val micRoomMix: Float = 0.35f
)

data class KeyboardZone(
    val id: Int,
    val name: String,
    val startMidi: Int,
    val endMidi: Int,
    val toneId: String,
    val volume: Float = 0.9f,
    val transpose: Int = 0,
    val midiChannel: Int = 0,
    val enabled: Boolean = true
)

data class SynthTone(
    val id: String,
    val number: Int,
    val name: String,
    val category: ToneCategory,
    val arch: SynthArchitecture,
    val brightness: Float = 0.7f,
    val detune: Float = 0.08f,
    val fmIndex: Float = 0.35f,
    val fmRatio: Float = 2.0f,
    val attack: Float = 0.01f,
    val decay: Float = 0.45f,
    val sustain: Float = 0.55f,
    val release: Float = 0.38f,
    val vibratoRate: Float = 5.2f,
    val vibratoDepth: Float = 0.0f,
    val noiseAmt: Float = 0.05f,
    val isFavoriteDefault: Boolean = false
)

data class EffectsConfig(
    val cutoff: Float = 0.88f,
    val resonance: Float = 0.14f,
    val filterMode: FilterMode = FilterMode.LOW_PASS,
    val attackOffset: Float = 0.0f,
    val decayOffset: Float = 0.0f,
    val sustainLevel: Float = 0.65f,
    val releaseOffset: Float = 0.0f,
    val reverbLevel: Float = 0.28f,
    val reverbType: ReverbType = ReverbType.HALL,
    val chorusLevel: Float = 0.18f,
    val delayLevel: Float = 0.08f,
    val delayMode: DelayMode = DelayMode.PING_PONG,
    val delayTimeMs: Float = 320f,
    val delayFeedback: Float = 0.32f,
    val flangerLevel: Float = 0.0f,
    val phaserLevel: Float = 0.0f,
    val distortion: Float = 0.0f,
    val cabinetSim: Float = 0.0f,
    val autoWah: Float = 0.0f,
    val bitCrusher: Float = 0.0f,
    val lofiWear: Float = 0.0f,
    val exciter: Float = 0.12f,
    val transientPunch: Float = 0.15f,
    val noiseGate: Float = 0.0f,
    val compressor: Float = 0.25f,
    val limiterOn: Boolean = true,
    val eqLow: Float = 0.5f,
    val eqMid: Float = 0.5f,
    val eqHigh: Float = 0.55f,
    val stereoWidth: Float = 0.72f,
    val pitchShiftSemis: Int = 0,
    val vibratoDepth: Float = 0.0f,
    val tremoloDepth: Float = 0.0f,
    val masterVolume: Float = 0.82f,
    val expression: Float = 0.92f
)

enum class PadSoundType(val label: String, val baseFreq: Float, val isPercussion: Boolean) {
    KICK_808("Kick 808", 55f, true),
    KICK_STAGE("Stage Kick", 68f, true),
    SNARE_CRISPY("Crisp Snare", 185f, true),
    CLAP_HALL("Hall Clap", 1200f, true),
    HIHAT_CLOSED("Closed HH", 8500f, true),
    HIHAT_OPEN("Open HH", 7200f, true),
    TOM_HIGH("High Tom", 210f, true),
    TOM_LOW("Low Tom", 105f, true),
    TABLA_NA("Tabla Na", 310f, true),
    TABLA_DHA("Tabla Dha", 145f, true),
    DHOL_BASS("Dhol Bass", 92f, true),
    DHOL_TREBLE("Dhol Treble", 360f, true),
    CRASH_CYM("Crash Cymbal", 6200f, true),
    SHAKER("Shaker", 9600f, true),
    CHORD_HIT_MAJ("Synth Hit Maj", 261.63f, false),
    TANPURA_LOOP("Tanpura Drone", 130.81f, false)
}

data class AudioPadItem(
    val index: Int,
    val label: String,
    val soundType: PadSoundType,
    val volume: Float = 0.85f,
    val pitchSemi: Int = 0,
    val isLoop: Boolean = false,
    val fxSend: Float = 0.25f,
    val colorGroup: Int = 0
)

data class DrumTrackRow(
    val name: String,
    val soundType: PadSoundType,
    val steps: List<Boolean>,
    val muted: Boolean = false,
    val solo: Boolean = false
)

data class RhythmPattern(
    val id: String,
    val name: String,
    val genre: String,
    val bpm: Int,
    val timeSignature: String,
    val tracks: List<DrumTrackRow>
)

data class PianoRollNote(
    val id: Long,
    val midi: Int,
    val startStep: Int,    // 0..15
    val lengthSteps: Int,  // 1..8
    val velocity: Float = 0.82f,
    val trackIndex: Int = 0
)

data class FactoryPreset(
    val id: String,
    val name: String,
    val category: PresetCategory,
    val primaryToneId: String,
    val secondaryToneId: String,
    val playMode: PlayMode,
    val splitNote: Int,
    val octaveShift: Int,
    val transpose: Int,
    val effects: EffectsConfig
)

data class PianoLesson(
    val id: String,
    val title: String,
    val level: String,      // Beginner, Intermediate, Advanced
    val hand: String,       // Right, Left, Both
    val focus: String,      // Notes, Chords, Rhythm, Sight-Reading
    val bpm: Int,
    val targetNotes: List<Int>
)

data class SoundPackInfo(
    val id: String,
    val name: String,
    val sizeMb: Int,
    val tonesCount: Int,
    val description: String,
    val sampleToneId: String,
    val isCoreBundled: Boolean = true
)

data class AudioTelemetry(
    val peakL: Float = 0f,
    val peakR: Float = 0f,
    val rms: Float = 0f,
    val correlation: Float = 1f,
    val cpuLoadPct: Float = 0f,
    val activeVoices: Int = 0,
    val lastFreqHz: Float = 0f,
    val scopeSamples: FloatArray = FloatArray(128),
    val spectrumBands: FloatArray = FloatArray(24)
)

object SynthCatalog {
    val tones: List<SynthTone> = buildList {
        var idx = 1
        fun p(
            id: String, name: String, cat: ToneCategory, arch: SynthArchitecture,
            b: Float = 0.7f, d: Float = 0.08f, fm: Float = 0.35f, fr: Float = 2f,
            a: Float = 0.01f, dc: Float = 0.45f, s: Float = 0.55f, r: Float = 0.38f,
            vr: Float = 5.2f, vd: Float = 0f, n: Float = 0.05f, fav: Boolean = false
        ) {
            add(SynthTone(id, idx++, name, cat, arch, b, d, fm, fr, a, dc, s, r, vr, vd, n, fav))
        }

        // PIANO (9)
        p("pno_grand", "Grand Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.68f, 0.05f, 0.28f, 2f, 0.004f, 1.35f, 0.20f, 0.42f, 4.5f, 0f, 0.14f, fav = true)
        p("pno_concert", "Concert Grand", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.74f, 0.07f, 0.30f, 2f, 0.005f, 1.75f, 0.24f, 0.58f, 4.5f, 0f, 0.16f, fav = true)
        p("pno_studio", "Studio Grand", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.64f, 0.04f, 0.22f, 2f, 0.004f, 1.25f, 0.18f, 0.35f, 4.5f, 0f, 0.11f)
        p("pno_bright", "Bright Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.90f, 0.06f, 0.42f, 3f, 0.003f, 1.15f, 0.22f, 0.34f, 4.5f, 0f, 0.18f)
        p("pno_soft", "Soft Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.38f, 0.03f, 0.14f, 2f, 0.014f, 1.50f, 0.16f, 0.52f, 4.5f, 0f, 0.08f)
        p("pno_egrand", "Electric Grand", ToneCategory.PIANO, SynthArchitecture.FM_EPIANO, 0.72f, 0.09f, 0.50f, 2f, 0.004f, 1.10f, 0.26f, 0.42f, 4.8f, 0.04f, 0.10f)
        p("pno_upright", "Upright Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.58f, 0.12f, 0.25f, 2f, 0.005f, 0.98f, 0.14f, 0.30f, 4.5f, 0f, 0.16f)
        p("pno_honky", "Honky Tonk", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.78f, 0.42f, 0.35f, 2f, 0.003f, 1.05f, 0.18f, 0.28f, 4.5f, 0f, 0.18f)
        p("pno_vintage", "Vintage Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.50f, 0.18f, 0.30f, 2f, 0.007f, 1.15f, 0.16f, 0.38f, 4.5f, 0.03f, 0.15f)

        // ELECTRIC PIANO (6)
        p("ep_rhodes", "Rhodes Stage", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.56f, 0.06f, 0.42f, 3.0f, 0.006f, 1.35f, 0.30f, 0.45f, 4.2f, 0.08f, 0.06f, fav = true)
        p("ep_fender", "Classic Tine EP", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.64f, 0.08f, 0.48f, 3.5f, 0.005f, 1.25f, 0.28f, 0.48f, 4.5f, 0.10f, 0.05f)
        p("ep_wurli", "Wurlitzer 200", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.72f, 0.05f, 0.62f, 2.0f, 0.004f, 0.90f, 0.25f, 0.32f, 5.8f, 0.14f, 0.09f)
        p("ep_dx", "DX Crystal EP", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.85f, 0.10f, 0.72f, 14.0f, 0.003f, 1.45f, 0.36f, 0.62f, 5.0f, 0.06f, 0.04f, fav = true)
        p("ep_fm", "FM Ballad EP", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.70f, 0.07f, 0.58f, 7.0f, 0.005f, 1.60f, 0.34f, 0.70f, 4.6f, 0.08f, 0.03f)
        p("ep_vintage", "Vintage Suit EP", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.48f, 0.09f, 0.36f, 3.0f, 0.008f, 1.10f, 0.24f, 0.40f, 3.8f, 0.18f, 0.07f)

        // ORGAN (7)
        p("org_church", "Church Organ", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.68f, 0.14f, 0.65f, 2f, 0.045f, 0.25f, 0.95f, 0.65f, 5.0f, 0.05f, 0.04f)
        p("org_pipe", "Cathedral Pipe", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.78f, 0.18f, 0.78f, 2f, 0.055f, 0.25f, 0.95f, 0.85f, 4.8f, 0.06f, 0.05f)
        p("org_jazz", "Jazz Organ", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.60f, 0.12f, 0.42f, 3f, 0.006f, 0.15f, 0.90f, 0.14f, 6.2f, 0.16f, 0.06f)
        p("org_hammond", "Rotary B-Organ", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.72f, 0.20f, 0.56f, 2f, 0.008f, 0.18f, 0.92f, 0.18f, 6.8f, 0.22f, 0.07f, fav = true)
        p("org_rock", "Rock Drive Org", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.86f, 0.16f, 0.88f, 2f, 0.005f, 0.14f, 0.95f, 0.16f, 7.2f, 0.24f, 0.08f)
        p("org_gospel", "Gospel Drawbar", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.76f, 0.18f, 0.68f, 2f, 0.008f, 0.18f, 0.94f, 0.22f, 6.5f, 0.20f, 0.06f)
        p("org_drawbar", "Full Drawbar", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.80f, 0.14f, 0.72f, 2f, 0.006f, 0.16f, 0.93f, 0.18f, 5.8f, 0.14f, 0.05f)

        // STRINGS (8)
        p("str_violin", "Solo Violin", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.72f, 0.06f, 0.35f, 1f, 0.09f, 0.28f, 0.86f, 0.38f, 5.8f, 0.22f, 0.08f)
        p("str_viola", "Warm Viola", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.56f, 0.06f, 0.28f, 1f, 0.10f, 0.30f, 0.84f, 0.42f, 5.2f, 0.18f, 0.07f)
        p("str_cello", "Expressive Cello", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.48f, 0.07f, 0.30f, 1f, 0.12f, 0.35f, 0.86f, 0.50f, 4.8f, 0.20f, 0.06f)
        p("str_contra", "Contrabass", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.36f, 0.05f, 0.25f, 1f, 0.14f, 0.40f, 0.82f, 0.55f, 4.2f, 0.12f, 0.06f)
        p("str_ensemble", "String Ensemble", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.68f, 0.24f, 0.40f, 1f, 0.24f, 0.35f, 0.90f, 0.75f, 5.2f, 0.14f, 0.04f, fav = true)
        p("str_cinema", "Cinematic Str", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.74f, 0.30f, 0.48f, 1f, 0.34f, 0.45f, 0.92f, 0.95f, 4.8f, 0.16f, 0.05f)
        p("str_solo", "Chamber Strings", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.62f, 0.14f, 0.32f, 1f, 0.15f, 0.30f, 0.85f, 0.58f, 5.4f, 0.16f, 0.05f)
        p("str_pizz", "Pizzicato Str", ToneCategory.STRINGS, SynthArchitecture.GUITAR_PLUCK, 0.72f, 0.08f, 0.25f, 2f, 0.003f, 0.32f, 0.04f, 0.18f, 4.5f, 0f, 0.10f)

        // SYNTHESIZER (11)
        p("syn_analog", "Analog Synth", ToneCategory.SYNTH, SynthArchitecture.ANALOG_SYNTH, 0.76f, 0.16f, 0.48f, 1f, 0.015f, 0.38f, 0.68f, 0.35f, 5.5f, 0.06f, 0.03f)
        p("syn_digital", "Digital Synth", ToneCategory.SYNTH, SynthArchitecture.ANALOG_SYNTH, 0.86f, 0.14f, 0.62f, 2f, 0.008f, 0.45f, 0.62f, 0.42f, 5.8f, 0.05f, 0.04f)
        p("syn_warm", "Warm Poly Synth", ToneCategory.SYNTH, SynthArchitecture.ANALOG_SYNTH, 0.46f, 0.18f, 0.26f, 1f, 0.045f, 0.50f, 0.74f, 0.58f, 4.8f, 0.08f, 0.02f)
        p("syn_lead", "Stage Lead", ToneCategory.SYNTH, SynthArchitecture.SUPER_SAW, 0.90f, 0.20f, 0.68f, 1f, 0.010f, 0.28f, 0.82f, 0.28f, 6.2f, 0.14f, 0.03f, fav = true)
        p("syn_bass", "Punch Synth Bass", ToneCategory.SYNTH, SynthArchitecture.ANALOG_SYNTH, 0.58f, 0.10f, 0.72f, 1f, 0.004f, 0.26f, 0.48f, 0.16f, 4.0f, 0f, 0.04f)
        p("syn_pad", "Dream Synth Pad", ToneCategory.SYNTH, SynthArchitecture.PAD_ATMOSPHERE, 0.44f, 0.32f, 0.25f, 1f, 0.52f, 0.70f, 0.88f, 1.25f, 3.8f, 0.18f, 0.04f)
        p("syn_ambient", "Ambient Shimmer", ToneCategory.SYNTH, SynthArchitecture.PAD_ATMOSPHERE, 0.62f, 0.42f, 0.40f, 2f, 0.75f, 0.80f, 0.92f, 1.65f, 3.2f, 0.22f, 0.05f)
        p("syn_vintage", "Vintage BrassSyn", ToneCategory.SYNTH, SynthArchitecture.ANALOG_SYNTH, 0.66f, 0.22f, 0.52f, 1f, 0.040f, 0.42f, 0.76f, 0.48f, 4.6f, 0.10f, 0.03f)
        p("syn_edm", "EDM Anthem", ToneCategory.SYNTH, SynthArchitecture.SUPER_SAW, 0.94f, 0.36f, 0.76f, 1f, 0.008f, 0.32f, 0.80f, 0.38f, 5.4f, 0.08f, 0.04f)
        p("syn_supersaw", "Hyper SuperSaw", ToneCategory.SYNTH, SynthArchitecture.SUPER_SAW, 0.96f, 0.48f, 0.82f, 1f, 0.012f, 0.30f, 0.86f, 0.44f, 5.0f, 0.06f, 0.04f, fav = true)
        p("syn_arp", "Arpeggio Pulse", ToneCategory.SYNTH, SynthArchitecture.ANALOG_SYNTH, 0.82f, 0.12f, 0.54f, 2f, 0.004f, 0.22f, 0.25f, 0.22f, 6.0f, 0.04f, 0.03f)

        // INDIAN INSTRUMENTS (9)
        p("ind_harmonium", "Indian Harmonium", ToneCategory.INDIAN, SynthArchitecture.HARMONIUM, 0.70f, 0.16f, 0.58f, 1f, 0.032f, 0.18f, 0.92f, 0.26f, 5.2f, 0.09f, 0.07f, fav = true)
        p("ind_sitar", "Concert Sitar", ToneCategory.INDIAN, SynthArchitecture.PLUCKED_SITAR, 0.92f, 0.20f, 0.84f, 1f, 0.004f, 1.35f, 0.12f, 0.55f, 4.6f, 0.14f, 0.14f, fav = true)
        p("ind_santoor", "Kashmir Santoor", ToneCategory.INDIAN, SynthArchitecture.SANTOOR, 0.88f, 0.24f, 0.62f, 3f, 0.002f, 1.15f, 0.08f, 0.58f, 4.0f, 0.04f, 0.12f)
        p("ind_bansuri", "Bansuri Flute", ToneCategory.INDIAN, SynthArchitecture.BREATH_FLUTE, 0.52f, 0.04f, 0.22f, 1f, 0.075f, 0.25f, 0.86f, 0.34f, 4.8f, 0.24f, 0.26f, fav = true)
        p("ind_shehnai", "Royal Shehnai", ToneCategory.INDIAN, SynthArchitecture.REED_SHEHNAI, 0.84f, 0.09f, 0.76f, 1f, 0.055f, 0.22f, 0.88f, 0.28f, 5.6f, 0.26f, 0.10f)
        p("ind_tabla", "Tabla Set", ToneCategory.INDIAN, SynthArchitecture.TABLA_PERC, 0.76f, 0.06f, 0.68f, 1f, 0.002f, 0.58f, 0.02f, 0.24f, 4.0f, 0f, 0.22f)
        p("ind_dhol", "Punjabi Dhol", ToneCategory.INDIAN, SynthArchitecture.TABLA_PERC, 0.64f, 0.08f, 0.82f, 1f, 0.002f, 0.45f, 0.01f, 0.20f, 4.0f, 0f, 0.30f)
        p("ind_tanpura", "Tanpura Drone", ToneCategory.INDIAN, SynthArchitecture.TANPURA_DRONE, 0.78f, 0.28f, 0.64f, 1f, 0.18f, 1.80f, 0.78f, 1.45f, 2.2f, 0.12f, 0.08f)
        p("ind_strings", "Bollywood Strings", ToneCategory.INDIAN, SynthArchitecture.ENSEMBLE_STRINGS, 0.80f, 0.28f, 0.50f, 1f, 0.16f, 0.35f, 0.90f, 0.70f, 6.2f, 0.26f, 0.05f)

        // OTHER INSTRUMENTS (14)
        p("oth_aguitar", "Acoustic Guitar", ToneCategory.OTHER, SynthArchitecture.GUITAR_PLUCK, 0.74f, 0.06f, 0.34f, 2f, 0.003f, 0.95f, 0.06f, 0.30f, 4.5f, 0.03f, 0.12f)
        p("oth_eguitar", "Electric Guitar", ToneCategory.OTHER, SynthArchitecture.GUITAR_PLUCK, 0.86f, 0.10f, 0.68f, 2f, 0.004f, 1.15f, 0.35f, 0.34f, 5.4f, 0.10f, 0.09f)
        p("oth_nguitar", "Nylon Guitar", ToneCategory.OTHER, SynthArchitecture.GUITAR_PLUCK, 0.52f, 0.04f, 0.22f, 2f, 0.004f, 0.88f, 0.05f, 0.28f, 4.4f, 0.04f, 0.10f)
        p("oth_bass", "Finger Bass Gtr", ToneCategory.OTHER, SynthArchitecture.ANALOG_SYNTH, 0.42f, 0.04f, 0.36f, 1f, 0.005f, 0.55f, 0.32f, 0.22f, 4.0f, 0f, 0.07f)
        p("oth_flute", "Concert Flute", ToneCategory.OTHER, SynthArchitecture.BREATH_FLUTE, 0.60f, 0.05f, 0.20f, 1f, 0.065f, 0.22f, 0.88f, 0.28f, 5.2f, 0.18f, 0.22f)
        p("oth_sax", "Tenor Sax", ToneCategory.OTHER, SynthArchitecture.REED_SHEHNAI, 0.72f, 0.07f, 0.54f, 1f, 0.042f, 0.26f, 0.84f, 0.24f, 5.5f, 0.20f, 0.14f)
        p("oth_trumpet", "Stage Trumpet", ToneCategory.OTHER, SynthArchitecture.BRASS_SECTION, 0.86f, 0.08f, 0.62f, 1f, 0.032f, 0.20f, 0.88f, 0.22f, 5.8f, 0.12f, 0.09f)
        p("oth_trombone", "Warm Trombone", ToneCategory.OTHER, SynthArchitecture.BRASS_SECTION, 0.62f, 0.09f, 0.48f, 1f, 0.048f, 0.24f, 0.86f, 0.26f, 5.0f, 0.08f, 0.08f)
        p("oth_clarinet", "Wood Clarinet", ToneCategory.OTHER, SynthArchitecture.REED_SHEHNAI, 0.54f, 0.05f, 0.38f, 2f, 0.038f, 0.24f, 0.85f, 0.24f, 4.8f, 0.10f, 0.11f)
        p("oth_choir", "Heavenly Choir", ToneCategory.OTHER, SynthArchitecture.CHOIR_FORMANT, 0.62f, 0.28f, 0.30f, 1f, 0.28f, 0.42f, 0.90f, 0.82f, 4.6f, 0.14f, 0.06f)
        p("oth_vocalpad", "Vocal Pad", ToneCategory.OTHER, SynthArchitecture.CHOIR_FORMANT, 0.50f, 0.36f, 0.24f, 1f, 0.48f, 0.65f, 0.92f, 1.15f, 4.0f, 0.16f, 0.07f)
        p("oth_brass", "Brass Ensemble", ToneCategory.OTHER, SynthArchitecture.BRASS_SECTION, 0.84f, 0.26f, 0.68f, 1f, 0.045f, 0.28f, 0.86f, 0.34f, 5.0f, 0.08f, 0.07f)
        p("oth_perc", "World Percussion", ToneCategory.OTHER, SynthArchitecture.TABLA_PERC, 0.72f, 0.08f, 0.58f, 1f, 0.002f, 0.40f, 0.02f, 0.18f, 4.0f, 0f, 0.28f)
        p("oth_drums", "Studio Drum Kit", ToneCategory.OTHER, SynthArchitecture.DRUM_KIT, 0.80f, 0.04f, 0.72f, 1f, 0.001f, 0.38f, 0.01f, 0.16f, 4.0f, 0f, 0.32f)
    }

    fun findById(id: String): SynthTone = tones.firstOrNull { it.id == id } ?: tones.first()

    val defaultZones: List<KeyboardZone> = listOf(
        KeyboardZone(0, "Bass / Lower", 21, 52, "oth_bass", 0.88f, 0, 0, true),
        KeyboardZone(1, "Keys / Main", 53, 83, "pno_grand", 0.95f, 0, 0, true),
        KeyboardZone(2, "Lead / Upper", 84, 108, "syn_lead", 0.82f, 0, 1, true)
    )

    val defaultPads: List<AudioPadItem> = listOf(
        AudioPadItem(0, "KICK 808", PadSoundType.KICK_808, colorGroup = 0),
        AudioPadItem(1, "STAGE KICK", PadSoundType.KICK_STAGE, colorGroup = 0),
        AudioPadItem(2, "SNARE", PadSoundType.SNARE_CRISPY, colorGroup = 0),
        AudioPadItem(3, "HALL CLAP", PadSoundType.CLAP_HALL, colorGroup = 0),
        AudioPadItem(4, "HH CLOSED", PadSoundType.HIHAT_CLOSED, colorGroup = 1),
        AudioPadItem(5, "HH OPEN", PadSoundType.HIHAT_OPEN, colorGroup = 1),
        AudioPadItem(6, "TOM HI", PadSoundType.TOM_HIGH, colorGroup = 1),
        AudioPadItem(7, "TOM LO", PadSoundType.TOM_LOW, colorGroup = 1),
        AudioPadItem(8, "TABLA NA", PadSoundType.TABLA_NA, colorGroup = 2),
        AudioPadItem(9, "TABLA DHA", PadSoundType.TABLA_DHA, colorGroup = 2),
        AudioPadItem(10, "DHOL BASS", PadSoundType.DHOL_BASS, colorGroup = 2),
        AudioPadItem(11, "DHOL TREB", PadSoundType.DHOL_TREBLE, colorGroup = 2),
        AudioPadItem(12, "CRASH", PadSoundType.CRASH_CYM, colorGroup = 3),
        AudioPadItem(13, "SHAKER", PadSoundType.SHAKER, colorGroup = 3),
        AudioPadItem(14, "SYNTH HIT", PadSoundType.CHORD_HIT_MAJ, colorGroup = 3),
        AudioPadItem(15, "TANPURA", PadSoundType.TANPURA_LOOP, isLoop = true, colorGroup = 3)
    )

    private fun s(pattern: String): List<Boolean> = pattern.map { it == 'x' || it == 'X' }

    val defaultRhythms: List<RhythmPattern> = listOf(
        RhythmPattern(
            id = "rhy_bollywood", name = "Bollywood Groove", genre = "Indian / Film", bpm = 108, timeSignature = "4/4",
            tracks = listOf(
                DrumTrackRow("Dhol Bass", PadSoundType.DHOL_BASS, s("x..x..x.x..x..x.")),
                DrumTrackRow("Tabla Na", PadSoundType.TABLA_NA, s("..x.x..x..x.x..x")),
                DrumTrackRow("Tabla Dha", PadSoundType.TABLA_DHA, s("x...x...x...x...")),
                DrumTrackRow("Shaker", PadSoundType.SHAKER, s("x.x.x.x.x.x.x.x."))
            )
        ),
        RhythmPattern(
            id = "rhy_keherwa", name = "Keherwa Taal", genre = "Indian Classical", bpm = 116, timeSignature = "4/4",
            tracks = listOf(
                DrumTrackRow("Tabla Dha", PadSoundType.TABLA_DHA, s("x...x...x...x...")),
                DrumTrackRow("Tabla Na", PadSoundType.TABLA_NA, s("..x...x...x...x.")),
                DrumTrackRow("Dhol Bass", PadSoundType.DHOL_BASS, s("x.....x.x.....x.")),
                DrumTrackRow("Shaker", PadSoundType.SHAKER, s("x.x.x.x.x.x.x.x."))
            )
        ),
        RhythmPattern(
            id = "rhy_bhangra", name = "Punjabi Dhol", genre = "Indian Folk", bpm = 126, timeSignature = "4/4",
            tracks = listOf(
                DrumTrackRow("Dhol Bass", PadSoundType.DHOL_BASS, s("x..x..x.x..x..x.")),
                DrumTrackRow("Dhol Treble", PadSoundType.DHOL_TREBLE, s(".xx.x.xx.xx.x.xx")),
                DrumTrackRow("Hall Clap", PadSoundType.CLAP_HALL, s("....x.......x...")),
                DrumTrackRow("Shaker", PadSoundType.SHAKER, s("xxxxxxxxxxxxxxxx"))
            )
        ),
        RhythmPattern(
            id = "rhy_pop", name = "Modern Pop", genre = "Pop", bpm = 118, timeSignature = "4/4",
            tracks = listOf(
                DrumTrackRow("Stage Kick", PadSoundType.KICK_STAGE, s("x...x...x...x...")),
                DrumTrackRow("Snare", PadSoundType.SNARE_CRISPY, s("....x.......x...")),
                DrumTrackRow("Closed HH", PadSoundType.HIHAT_CLOSED, s("x.x.x.x.x.x.x.x.")),
                DrumTrackRow("Hall Clap", PadSoundType.CLAP_HALL, s("....x.......x..x"))
            )
        ),
        RhythmPattern(
            id = "rhy_rock", name = "Stage Rock", genre = "Rock", bpm = 132, timeSignature = "4/4",
            tracks = listOf(
                DrumTrackRow("Stage Kick", PadSoundType.KICK_STAGE, s("x..x..x.x..x....")),
                DrumTrackRow("Snare", PadSoundType.SNARE_CRISPY, s("....x.......x...")),
                DrumTrackRow("Closed HH", PadSoundType.HIHAT_CLOSED, s("x.x.x.x.x.x.x.x.")),
                DrumTrackRow("Crash", PadSoundType.CRASH_CYM, s("x..............."))
            )
        ),
        RhythmPattern(
            id = "rhy_jazz", name = "Jazz Swing", genre = "Jazz", bpm = 138, timeSignature = "4/4",
            tracks = listOf(
                DrumTrackRow("Kick 808", PadSoundType.KICK_808, s("x.....x...x.....")),
                DrumTrackRow("Snare", PadSoundType.SNARE_CRISPY, s("....x..x....x...")),
                DrumTrackRow("Open HH", PadSoundType.HIHAT_OPEN, s("x..xx..xx..xx..x")),
                DrumTrackRow("Shaker", PadSoundType.SHAKER, s("..x...x...x...x."))
            )
        ),
        RhythmPattern(
            id = "rhy_latin", name = "Latin Bossa", genre = "Latin", bpm = 122, timeSignature = "4/4",
            tracks = listOf(
                DrumTrackRow("Kick 808", PadSoundType.KICK_808, s("x..x.x..x..x.x..")),
                DrumTrackRow("Tom High", PadSoundType.TOM_HIGH, s("x..x..x...x..x..")),
                DrumTrackRow("Shaker", PadSoundType.SHAKER, s("xxxxxxxxxxxxxxxx")),
                DrumTrackRow("Closed HH", PadSoundType.HIHAT_CLOSED, s("..x...x...x...x."))
            )
        ),
        RhythmPattern(
            id = "rhy_edm", name = "Electronic / EDM", genre = "Electronic", bpm = 128, timeSignature = "4/4",
            tracks = listOf(
                DrumTrackRow("Kick 808", PadSoundType.KICK_808, s("x...x...x...x...")),
                DrumTrackRow("Hall Clap", PadSoundType.CLAP_HALL, s("....x.......x...")),
                DrumTrackRow("Open HH", PadSoundType.HIHAT_OPEN, s("..x...x...x...x.")),
                DrumTrackRow("Closed HH", PadSoundType.HIHAT_CLOSED, s("x.x.x.x.x.x.x.xx"))
            )
        ),
        RhythmPattern(
            id = "rhy_dance", name = "Club Dance", genre = "Dance", bpm = 124, timeSignature = "4/4",
            tracks = listOf(
                DrumTrackRow("Stage Kick", PadSoundType.KICK_STAGE, s("x...x...x...x..x")),
                DrumTrackRow("Snare", PadSoundType.SNARE_CRISPY, s("....x..x....x...")),
                DrumTrackRow("Open HH", PadSoundType.HIHAT_OPEN, s("..x...x...x...x.")),
                DrumTrackRow("Shaker", PadSoundType.SHAKER, s("x.xxx.xxx.xxx.xx"))
            )
        )
    )

    val factoryPresets: List<FactoryPreset> = listOf(
        FactoryPreset("fp_concert", "Concert Grand Hall", PresetCategory.CONCERT_PIANO, "pno_concert", "str_ensemble", PlayMode.SINGLE, 60, 0, 0, EffectsConfig(reverbLevel = 0.42f, reverbType = ReverbType.HALL, chorusLevel = 0.08f, cutoff = 0.90f)),
        FactoryPreset("fp_stage", "Stage Bright Grand", PresetCategory.STAGE_PIANO, "pno_bright", "ep_rhodes", PlayMode.SINGLE, 60, 0, 0, EffectsConfig(reverbLevel = 0.28f, reverbType = ReverbType.PLATE, eqHigh = 0.65f, compressor = 0.45f)),
        FactoryPreset("fp_live", "Live Dual Piano+Str", PresetCategory.LIVE_PERFORMANCE, "pno_grand", "str_ensemble", PlayMode.DUAL, 60, 0, 0, EffectsConfig(reverbLevel = 0.38f, chorusLevel = 0.25f, stereoWidth = 0.85f)),
        FactoryPreset("fp_worship", "Worship Warm Pad", PresetCategory.WORSHIP, "pno_soft", "syn_ambient", PlayMode.LAYER, 60, 0, 0, EffectsConfig(reverbLevel = 0.68f, reverbType = ReverbType.HALL, delayLevel = 0.28f, chorusLevel = 0.35f, releaseOffset = 0.6f)),
        FactoryPreset("fp_bollywood", "Bollywood Stage", PresetCategory.BOLLYWOOD, "ind_harmonium", "ind_strings", PlayMode.SPLIT, 55, 0, 0, EffectsConfig(reverbLevel = 0.35f, reverbType = ReverbType.ROOM, chorusLevel = 0.22f)),
        FactoryPreset("fp_classical", "Raga Yaman Sitar", PresetCategory.CLASSICAL, "ind_sitar", "ind_tanpura", PlayMode.LAYER, 54, 0, 0, EffectsConfig(reverbLevel = 0.48f, delayLevel = 0.20f, cutoff = 0.92f)),
        FactoryPreset("fp_cinema", "Cinematic Horizon", PresetCategory.CINEMATIC, "str_cinema", "oth_choir", PlayMode.LAYER, 60, 0, 0, EffectsConfig(reverbLevel = 0.72f, stereoWidth = 0.95f, attackOffset = 0.25f)),
        FactoryPreset("fp_electronic", "SuperSaw Festival", PresetCategory.ELECTRONIC, "syn_supersaw", "syn_bass", PlayMode.SPLIT, 53, 0, 0, EffectsConfig(reverbLevel = 0.34f, delayLevel = 0.26f, chorusLevel = 0.44f, resonance = 0.32f, distortion = 0.14f)),
        FactoryPreset("fp_ambient", "Cloud Nine Pad", PresetCategory.AMBIENT, "syn_ambient", "oth_vocalpad", PlayMode.DUAL, 60, 0, 0, EffectsConfig(reverbLevel = 0.82f, delayLevel = 0.42f, delayFeedback = 0.55f, cutoff = 0.68f)),
        FactoryPreset("fp_jazz", "Midnight Rhodes", PresetCategory.JAZZ, "ep_rhodes", "oth_bass", PlayMode.SPLIT, 52, 0, 0, EffectsConfig(reverbLevel = 0.28f, reverbType = ReverbType.ROOM, tremoloDepth = 0.24f, chorusLevel = 0.22f)),
        FactoryPreset("fp_rock", "Arena Drive Organ", PresetCategory.ROCK, "org_rock", "syn_lead", PlayMode.SINGLE, 60, 0, 0, EffectsConfig(distortion = 0.32f, reverbLevel = 0.26f, chorusLevel = 0.28f, eqMid = 0.68f)),
        FactoryPreset("fp_dance", "Night Club Anthem", PresetCategory.DANCE, "syn_edm", "ep_dx", PlayMode.DUAL, 55, 0, 0, EffectsConfig(delayLevel = 0.30f, compressor = 0.55f, resonance = 0.28f, cutoff = 0.92f))
    )

    val lessons: List<PianoLesson> = listOf(
        PianoLesson("les_cmaj", "C Major Scale Ascend", "Beginner", "Right", "Notes", 84, listOf(60, 62, 64, 65, 67, 69, 71, 72)),
        PianoLesson("les_triads", "Primary Major Triads", "Beginner", "Both", "Chords", 78, listOf(60, 64, 67, 65, 69, 72, 67, 71, 74)),
        PianoLesson("les_left_bass", "Left-Hand Fifths", "Beginner", "Left", "Rhythm", 88, listOf(48, 55, 53, 60, 55, 62, 48, 55)),
        PianoLesson("les_pop4", "I–V–vi–IV Progression", "Intermediate", "Both", "Chords", 96, listOf(60, 64, 67, 55, 59, 62, 57, 60, 64, 53, 57, 60)),
        PianoLesson("les_yaman", "Raga Yaman Aroha", "Intermediate", "Right", "Sight-Reading", 92, listOf(59, 62, 64, 66, 67, 69, 71, 72)),
        PianoLesson("les_jazz251", "Jazz ii–V–I Voicings", "Advanced", "Both", "Chords", 104, listOf(62, 65, 69, 72, 67, 71, 74, 77, 60, 64, 67, 71)),
        PianoLesson("les_arp_hanon", "Velocity Arpeggio Run", "Advanced", "Right", "Rhythm", 112, listOf(60, 64, 67, 72, 67, 64, 60, 62, 65, 69, 74, 69))
    )

    val soundPacks: List<SoundPackInfo> = listOf(
        SoundPackInfo("pk_concert", "Concert Grand Collection", 42, 9, "Close/room stereo pianos with key-release damper modeling.", "pno_concert"),
        SoundPackInfo("pk_ep", "Vintage Electric Piano", 28, 6, "Tine Rhodes, Wurlitzer bark, and FM DX ballad keys.", "ep_rhodes"),
        SoundPackInfo("pk_organ", "Professional Organ", 19, 7, "9-drawbar rotary, church pipe, rock drive & gospel organs.", "org_hammond"),
        SoundPackInfo("pk_cinema", "Cinematic Orchestra", 54, 8, "Wide ensemble strings, solo cello, violin & pizzicato.", "str_cinema"),
        SoundPackInfo("pk_indian", "Indian Instrument Pack", 36, 9, "Harmonium, Sitar, Santoor, Bansuri, Shehnai, Tabla & Tanpura.", "ind_sitar"),
        SoundPackInfo("pk_bollywood", "Bollywood Keyboard Pack", 24, 6, "Film strings, lead reeds, dhol percussion & stage layers.", "ind_strings"),
        SoundPackInfo("pk_worship", "Worship Keyboard Pack", 31, 6, "Warm felt pianos, shimmer pads & cathedral hall tails.", "pno_soft"),
        SoundPackInfo("pk_synthwave", "Synthwave Collection", 22, 5, "Analog brass, arpeggiator pulses & vintage poly leads.", "syn_vintage"),
        SoundPackInfo("pk_edm", "EDM Synth Collection", 26, 6, "Hyper supersaws, punchy basses & festival anthems.", "syn_supersaw"),
        SoundPackInfo("pk_analog", "Vintage Analog Pack", 18, 5, "Raw VA oscillators, warm detuned stacks & sub layers.", "syn_analog"),
        SoundPackInfo("pk_drums", "Professional Drum Pack", 16, 4, "808 kicks, crispy snares, world percussion & cymbals.", "oth_drums"),
        SoundPackInfo("pk_world", "World Music Collection", 29, 6, "Acoustic/nylon guitars, flutes, clarinet & world drums.", "oth_aguitar"),
        SoundPackInfo("pk_ambient", "Ambient Sound Collection", 34, 5, "Evolving drones, choral formants & shimmering textures.", "syn_ambient"),
        SoundPackInfo("pk_acoustic", "Acoustic Instrument Pack", 27, 7, "Solo winds, brass ensemble, saxophone & plucked guitars.", "oth_sax")
    )
}
