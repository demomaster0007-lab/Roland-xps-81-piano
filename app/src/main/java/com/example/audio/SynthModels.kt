package com.example.audio

enum class ToneCategory(val label: String, val shortLabel: String) {
    PIANO("Piano & Keys", "PNO"),
    E_PIANO("Electric Piano", "E.PNO"),
    INDIAN_LIVE("Indian Live", "I.LIVE"),
    INDIAN("Indian Classical", "IND"),
    ORGAN("Organ & Harmonium", "ORG"),
    STRINGS("Strings & Orch", "STR"),
    BRASS_WIND("Wind & Brass", "BRASS"),
    SYNTH("Synthesizer", "SYN"),
    PADS("Pads & Atmosphere", "PAD"),
    GUITAR_PLUCK("Guitar & Bass", "GTR"),
    CHOIR_FX("Choir & Vocal", "CHOIR"),
    MALLETS("Mallets & Bells", "MAL"),
    KEYBOARD_FX("Electronic & Keys", "KEYS"),
    DRUMS("Drums & Percussion", "DRM"),
    OTHER("World & Studio", "OTH")
}

enum class LibrarySection(val label: String, val shortLabel: String) {
    ALL("All Instruments", "All"),
    FAVORITES("Favourite Sounds", "★ Favourites"),
    RECENT("Recently Played", "Recent"),
    DOWNLOADED("Downloaded Sounds", "Downloaded"),
    CUSTOM("Custom Sounds", "Custom"),
    PIANO("Piano", "Piano"),
    KEYBOARD("Keyboard & Electronic", "Keyboard"),
    ORGAN("Organ & Harmonium", "Organ"),
    STRINGS("Strings", "Strings"),
    SYNTHESIZER("Synthesizer & Pads", "Synth"),
    GUITAR("Guitar & Bass", "Guitar"),
    INDIAN("Indian Instruments", "Indian"),
    ORCHESTRA("Orchestra & Wind", "Orchestra"),
    DRUMS("Drums & Percussion", "Drums")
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
    DRUM_KIT,
    BANJO_PLUCK,
    ACCORDION,
    BELL_CHIME,
    ORCH_HIT,
    CLAVINET,
    MALLET_WOOD,
    MALLET_METAL,
    BASS_ACOUSTIC,
    BASS_SLAP,
    SAXOPHONE,
    WOODWIND_REED,
    FRENCH_HORN,
    MELODIC_PERC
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
    MAIN_B("MAIN B"),
    MAIN_C("MAIN C"),
    MAIN_D("MAIN D"),
    FILL("FILL"),
    BREAK("BREAK"),
    ENDING("ENDING")
}

enum class InterfaceMode(val label: String) {
    FULL_KEYBOARD("Full Keys"),
    PRO_SYNTH("Pro Synth"),
    INDIAN_ARRANGER("Arranger")
}

enum class ChordInputMode(val label: String) {
    ONE_FINGER("1-Finger"),
    FINGERED("Fingered")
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
    val isFavoriteDefault: Boolean = false,
    val subCategory: String = "",
    val inspirationTag: String = "",
    val packId: String? = null,
    val harmonicVariant: Int = 0
)

fun SynthTone.matchesLibrarySection(
    section: LibrarySection,
    favoriteIds: Set<String>,
    recentIds: Set<String>,
    installedPacks: Set<String>,
    customToneIds: Set<String>
): Boolean = when (section) {
    LibrarySection.ALL -> true
    LibrarySection.FAVORITES -> id in favoriteIds
    LibrarySection.RECENT -> id in recentIds
    LibrarySection.DOWNLOADED -> packId != null && packId in installedPacks
    LibrarySection.CUSTOM -> id in customToneIds
    LibrarySection.PIANO -> category == ToneCategory.PIANO || category == ToneCategory.E_PIANO
    LibrarySection.KEYBOARD -> category == ToneCategory.E_PIANO || category == ToneCategory.KEYBOARD_FX || category == ToneCategory.MALLETS
    LibrarySection.ORGAN -> category == ToneCategory.ORGAN || id.contains("harmonium")
    LibrarySection.STRINGS -> category == ToneCategory.STRINGS
    LibrarySection.SYNTHESIZER -> category == ToneCategory.SYNTH || category == ToneCategory.PADS || category == ToneCategory.KEYBOARD_FX
    LibrarySection.GUITAR -> category == ToneCategory.GUITAR_PLUCK || id in setOf("oth_aguitar", "oth_eguitar", "oth_nguitar", "oth_bass")
    LibrarySection.INDIAN -> category == ToneCategory.INDIAN || category == ToneCategory.INDIAN_LIVE
    LibrarySection.ORCHESTRA -> category == ToneCategory.BRASS_WIND || category == ToneCategory.CHOIR_FX || category == ToneCategory.STRINGS ||
        id in setOf("oth_flute", "oth_sax", "oth_trumpet", "oth_trombone", "oth_clarinet", "oth_brass", "oth_choir")
    LibrarySection.DRUMS -> category == ToneCategory.DRUMS || arch == SynthArchitecture.DRUM_KIT || arch == SynthArchitecture.TABLA_PERC || arch == SynthArchitecture.MELODIC_PERC || id in setOf("oth_drums", "oth_perc")
}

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
    val monoOutput: Boolean = false,
    val pitchShiftSemis: Int = 0,
    val fineTuneCents: Int = 0,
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
    TANPURA_LOOP("Tanpura Drone", 130.81f, false),
    DHAMSA("Purulia Dhamsa", 62f, true),
    MADOL("Purulia Madol", 172f, true),
    DHAK("Bengali Dhak", 125f, true),
    DHOLAK_BASS("Dholak Bass", 96f, true),
    DHOLAK_TREB("Dholak Treble", 330f, true),
    MANJIRA("Manjira", 6800f, true),
    CHENDA("Kerala Chenda", 150f, true)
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
            vr: Float = 5.2f, vd: Float = 0f, n: Float = 0.05f, fav: Boolean = false,
            sub: String = "", insp: String = "", packId: String? = null, variant: Int = 0
        ) {
            add(
                SynthTone(
                    id = id, number = idx++, name = name, category = cat, arch = arch,
                    brightness = b, detune = d, fmIndex = fm, fmRatio = fr,
                    attack = a, decay = dc, sustain = s, release = r,
                    vibratoRate = vr, vibratoDepth = vd, noiseAmt = n,
                    isFavoriteDefault = fav, subCategory = sub, inspirationTag = insp,
                    packId = packId, harmonicVariant = variant
                )
            )
        }

        // === A. ACOUSTIC & GRAND PIANO (Existing + Complete Family A) ===
        p("pno_grand", "Grand Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.68f, 0.05f, 0.28f, 2f, 0.004f, 1.35f, 0.20f, 0.42f, 4.5f, 0f, 0.14f, fav = true, sub = "Acoustic Grand", insp = "Stage Studio")
        p("pno_concert", "Concert Grand Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.74f, 0.07f, 0.30f, 2f, 0.005f, 1.75f, 0.24f, 0.58f, 4.5f, 0f, 0.16f, fav = true, sub = "Concert Hall", insp = "CFX Style")
        p("pno_studio", "Studio Grand", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.64f, 0.04f, 0.22f, 2f, 0.004f, 1.25f, 0.18f, 0.35f, 4.5f, 0f, 0.11f, sub = "Studio", insp = "Close Mic")
        p("pno_digital", "Digital Piano", ToneCategory.PIANO, SynthArchitecture.FM_EPIANO, 0.80f, 0.06f, 0.44f, 3.0f, 0.003f, 1.35f, 0.24f, 0.44f, 4.8f, 0.02f, 0.06f, sub = "Digital", insp = "90s Workstation")
        p("pno_warm", "Warm Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.44f, 0.05f, 0.18f, 2f, 0.010f, 1.55f, 0.22f, 0.54f, 4.5f, 0f, 0.07f, sub = "Warm Grand", variant = 2)
        p("pno_bright", "Bright Grand", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.90f, 0.06f, 0.42f, 3f, 0.003f, 1.15f, 0.22f, 0.34f, 4.5f, 0f, 0.18f, sub = "Bright", variant = 1)
        p("pno_soft", "Soft Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.38f, 0.03f, 0.14f, 2f, 0.014f, 1.50f, 0.16f, 0.52f, 4.5f, 0f, 0.08f, sub = "Soft Felt", variant = 2)
        p("pno_egrand", "Electric Grand", ToneCategory.PIANO, SynthArchitecture.FM_EPIANO, 0.72f, 0.09f, 0.50f, 2f, 0.004f, 1.10f, 0.26f, 0.42f, 4.8f, 0.04f, 0.10f, sub = "CP Stage")
        p("pno_upright", "Upright Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.58f, 0.12f, 0.25f, 2f, 0.005f, 0.98f, 0.14f, 0.30f, 4.5f, 0f, 0.16f, sub = "Upright", variant = 3)
        p("pno_honky", "Honky-Tonk Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.78f, 0.42f, 0.35f, 2f, 0.003f, 1.05f, 0.18f, 0.28f, 4.5f, 0f, 0.18f, sub = "Detuned Upright", variant = 3)
        p("pno_vintage", "Vintage Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.50f, 0.18f, 0.30f, 2f, 0.007f, 1.15f, 0.16f, 0.38f, 4.5f, 0.03f, 0.15f, sub = "Vintage", variant = 3)
        p("pno_harpsichord", "Harpsichord", ToneCategory.PIANO, SynthArchitecture.CLAVINET, 0.94f, 0.05f, 0.64f, 4f, 0.001f, 0.95f, 0.10f, 0.22f, 4.0f, 0f, 0.18f, sub = "Baroque")
        p("pno_pop", "Pop Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.88f, 0.06f, 0.36f, 2f, 0.002f, 1.18f, 0.22f, 0.32f, 4.5f, 0f, 0.16f, sub = "Pop Stage", variant = 1)
        p("pno_jazz", "Jazz Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.54f, 0.05f, 0.22f, 2f, 0.006f, 1.32f, 0.18f, 0.40f, 4.5f, 0f, 0.10f, sub = "Jazz Club", variant = 2)
        p("pno_classical", "Classical Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.66f, 0.05f, 0.26f, 2f, 0.005f, 1.70f, 0.24f, 0.56f, 4.5f, 0f, 0.12f, sub = "Recital Hall", insp = "SuperNATURAL Style")
        p("pno_cfx_pro", "CFX Master Concert", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.78f, 0.06f, 0.34f, 2f, 0.004f, 1.95f, 0.26f, 0.66f, 4.5f, 0f, 0.15f, sub = "Concert", insp = "CFX Concert Style", packId = "pk_concert_pro", variant = 0)
        p("pno_felt_pro", "Felt Intimate Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.32f, 0.04f, 0.12f, 2f, 0.018f, 1.40f, 0.18f, 0.58f, 4.2f, 0f, 0.06f, sub = "Felt", insp = "Cinematic Felt", packId = "pk_concert_pro", variant = 2)
        p("pno_montage_gr", "Montage Acoustic Grand", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.80f, 0.07f, 0.36f, 2f, 0.004f, 1.65f, 0.25f, 0.52f, 4.5f, 0f, 0.15f, sub = "Workstation Grand", insp = "Motif/Montage Style", packId = "pk_concert_pro", variant = 1)
        p("xps_pno_cine", "Cinematic Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.70f, 0.09f, 0.28f, 2f, 0.006f, 1.85f, 0.32f, 0.72f, 4.5f, 0f, 0.12f, sub = "Score", insp = "Fantom Style")
        p("xps_pno_90s", "90s Stage Piano", ToneCategory.PIANO, SynthArchitecture.ACOUSTIC_PIANO, 0.86f, 0.08f, 0.40f, 2f, 0.003f, 1.25f, 0.20f, 0.36f, 4.5f, 0f, 0.15f, sub = "M1/Stage", insp = "M1 Classic Style", variant = 1)
        p("xps_pno_str", "Piano + Strings", ToneCategory.PIANO, SynthArchitecture.ENSEMBLE_STRINGS, 0.72f, 0.20f, 0.36f, 1f, 0.025f, 1.35f, 0.72f, 0.82f, 4.8f, 0.08f, 0.08f, fav = true, sub = "Dual Layer", insp = "XPS Stage")
        p("xps_pno_choir", "Piano + Choir", ToneCategory.PIANO, SynthArchitecture.CHOIR_FORMANT, 0.68f, 0.22f, 0.32f, 1f, 0.045f, 1.40f, 0.76f, 0.90f, 4.6f, 0.10f, 0.06f, sub = "Layer")
        p("xps_pno_pad", "Piano + Pads", ToneCategory.PIANO, SynthArchitecture.PAD_ATMOSPHERE, 0.60f, 0.26f, 0.26f, 1f, 0.038f, 1.50f, 0.78f, 1.10f, 4.2f, 0.12f, 0.05f, sub = "Worship Layer")

        // === B. ELECTRIC PIANO (Existing + Complete Family B) ===
        p("ep_rhodes", "Fender Rhodes Style", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.56f, 0.06f, 0.42f, 3.0f, 0.006f, 1.35f, 0.30f, 0.45f, 4.2f, 0.08f, 0.06f, fav = true, sub = "Tine EP", insp = "Nord Stage Style")
        p("ep_suitcase", "Suitcase Electric Piano", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.58f, 0.08f, 0.44f, 3.0f, 0.005f, 1.40f, 0.32f, 0.48f, 4.0f, 0.22f, 0.05f, sub = "Suitcase Trem")
        p("ep_fender", "Classic Tine EP", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.64f, 0.08f, 0.48f, 3.5f, 0.005f, 1.25f, 0.28f, 0.48f, 4.5f, 0.10f, 0.05f, sub = "Mk1 Tine")
        p("ep_wurli", "Wurlitzer Style", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.72f, 0.05f, 0.62f, 2.0f, 0.004f, 0.90f, 0.25f, 0.32f, 5.8f, 0.14f, 0.09f, sub = "Reed EP")
        p("ep_dx", "DX Electric Piano", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.85f, 0.10f, 0.72f, 14.0f, 0.003f, 1.45f, 0.36f, 0.62f, 5.0f, 0.06f, 0.04f, fav = true, sub = "DX FM", insp = "DX7 FM Style")
        p("ep_fm", "FM Piano", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.70f, 0.07f, 0.58f, 7.0f, 0.005f, 1.60f, 0.34f, 0.70f, 4.6f, 0.08f, 0.03f, sub = "FM Ballad", insp = "DX7 FM Style")
        p("ep_stage", "Stage Piano", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.78f, 0.09f, 0.52f, 3.5f, 0.004f, 1.30f, 0.30f, 0.44f, 4.8f, 0.08f, 0.07f, sub = "Stage EP", insp = "Nord Stage Style")
        p("ep_1", "Electric Piano 1", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.62f, 0.06f, 0.46f, 3.0f, 0.005f, 1.28f, 0.28f, 0.42f, 4.4f, 0.06f, 0.05f, sub = "GM EP1", insp = "GM Bank")
        p("ep_2", "Electric Piano 2", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.82f, 0.11f, 0.68f, 12.0f, 0.003f, 1.42f, 0.34f, 0.56f, 5.0f, 0.08f, 0.04f, sub = "GM EP2", insp = "GM Bank")
        p("ep_vintage", "Vintage Electric Piano", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.48f, 0.09f, 0.36f, 3.0f, 0.008f, 1.10f, 0.24f, 0.40f, 3.8f, 0.18f, 0.07f, sub = "Vintage EP")
        p("xps_clav", "Funk Clavinet", ToneCategory.E_PIANO, SynthArchitecture.CLAVINET, 0.90f, 0.04f, 0.56f, 3f, 0.002f, 0.48f, 0.18f, 0.14f, 4.0f, 0f, 0.12f, sub = "Clavinet")
        p("ep_nord_mk2", "Stage Tine MkII", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.70f, 0.08f, 0.55f, 4.0f, 0.004f, 1.38f, 0.32f, 0.50f, 4.4f, 0.14f, 0.06f, sub = "Nord Style", insp = "Nord Stage Style", packId = "pk_stage_ep")
        p("ep_dx7_bell", "80s FM Crystal Bell EP", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.90f, 0.12f, 0.80f, 14.0f, 0.002f, 1.55f, 0.38f, 0.68f, 5.2f, 0.06f, 0.04f, sub = "FM Tine", insp = "DX7 FM Style", packId = "pk_stage_ep")
        p("ep_wurli_amp", "Driven Reed EP", ToneCategory.E_PIANO, SynthArchitecture.FM_EPIANO, 0.76f, 0.06f, 0.68f, 2.0f, 0.004f, 0.96f, 0.28f, 0.34f, 5.6f, 0.18f, 0.10f, sub = "Amped EP", insp = "Nord Stage Style", packId = "pk_stage_ep")

        // === C. ORGAN & HARMONIUM (Complete Family C) ===
        p("org_church", "Church Organ", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.68f, 0.14f, 0.65f, 2f, 0.045f, 0.25f, 0.95f, 0.65f, 5.0f, 0.05f, 0.04f, sub = "Cathedral")
        p("org_pipe", "Pipe Organ", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.78f, 0.18f, 0.78f, 2f, 0.055f, 0.25f, 0.95f, 0.85f, 4.8f, 0.06f, 0.05f, sub = "Great Pipe")
        p("org_rock", "Rock Organ", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.86f, 0.16f, 0.88f, 2f, 0.005f, 0.14f, 0.95f, 0.16f, 7.2f, 0.24f, 0.08f, sub = "Overdrive")
        p("org_jazz", "Jazz Organ", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.60f, 0.12f, 0.42f, 3f, 0.006f, 0.15f, 0.90f, 0.14f, 6.2f, 0.16f, 0.06f, sub = "Bebop")
        p("org_hammond", "Hammond Style Organ", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.72f, 0.20f, 0.56f, 2f, 0.008f, 0.18f, 0.92f, 0.18f, 6.8f, 0.22f, 0.07f, fav = true, sub = "Rotary B3")
        p("org_drawbar", "Drawbar Organ", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.80f, 0.14f, 0.72f, 2f, 0.006f, 0.16f, 0.93f, 0.18f, 5.8f, 0.14f, 0.05f, sub = "Full 9-Bar")
        p("org_perc", "Percussive Organ", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.82f, 0.10f, 0.60f, 3f, 0.002f, 0.12f, 0.88f, 0.15f, 6.0f, 0.12f, 0.14f, sub = "Click 3rd")
        p("org_gospel", "Gospel Drawbar", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.76f, 0.18f, 0.68f, 2f, 0.008f, 0.18f, 0.94f, 0.22f, 6.5f, 0.20f, 0.06f, sub = "Gospel")
        p("org_80s", "80s Synth Organ", ToneCategory.ORGAN, SynthArchitecture.DRAWBAR_ORGAN, 0.82f, 0.16f, 0.68f, 2f, 0.006f, 0.16f, 0.92f, 0.20f, 6.0f, 0.16f, 0.05f, sub = "M1 Organ", insp = "M1 Classic Style")
        p("org_trad_harmonium", "Traditional Harmonium", ToneCategory.ORGAN, SynthArchitecture.HARMONIUM, 0.68f, 0.16f, 0.56f, 1f, 0.030f, 0.20f, 0.93f, 0.28f, 5.0f, 0.08f, 0.07f, sub = "Bellows Reed")
        p("org_reed", "Reed Organ", ToneCategory.ORGAN, SynthArchitecture.HARMONIUM, 0.66f, 0.14f, 0.54f, 1f, 0.028f, 0.20f, 0.92f, 0.26f, 5.0f, 0.08f, 0.06f, sub = "Harmonium")
        p("org_accordion", "Live Accordion", ToneCategory.ORGAN, SynthArchitecture.ACCORDION, 0.78f, 0.26f, 0.62f, 1f, 0.018f, 0.16f, 0.94f, 0.22f, 5.4f, 0.12f, 0.08f, fav = true, sub = "Musette")
        p("org_mouth", "Mouth Organ", ToneCategory.ORGAN, SynthArchitecture.ACCORDION, 0.80f, 0.18f, 0.58f, 1f, 0.014f, 0.18f, 0.90f, 0.20f, 5.8f, 0.18f, 0.10f, sub = "Harmonica")
        p("org_bluesharp", "Blues Harp", ToneCategory.ORGAN, SynthArchitecture.ACCORDION, 0.84f, 0.14f, 0.66f, 1f, 0.012f, 0.16f, 0.88f, 0.18f, 6.4f, 0.24f, 0.14f, sub = "Harmonica")

        // === D. STRINGS & ORCHESTRA (Complete Family D) ===
        p("str_violin", "Violin", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.72f, 0.06f, 0.35f, 1f, 0.09f, 0.28f, 0.86f, 0.38f, 5.8f, 0.22f, 0.08f, sub = "Solo Violin")
        p("str_solo_violin", "Solo Violin", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.76f, 0.05f, 0.38f, 1f, 0.07f, 0.25f, 0.88f, 0.35f, 6.0f, 0.26f, 0.09f, sub = "Concert Solo", insp = "SuperNATURAL Style")
        p("str_viola", "Viola", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.56f, 0.06f, 0.28f, 1f, 0.10f, 0.30f, 0.84f, 0.42f, 5.2f, 0.18f, 0.07f, sub = "Solo Viola")
        p("str_cello", "Cello", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.48f, 0.07f, 0.30f, 1f, 0.12f, 0.35f, 0.86f, 0.50f, 4.8f, 0.20f, 0.06f, sub = "Solo Cello")
        p("str_contra", "Double Bass", ToneCategory.STRINGS, SynthArchitecture.BASS_ACOUSTIC, 0.36f, 0.05f, 0.25f, 1f, 0.11f, 0.40f, 0.82f, 0.55f, 4.2f, 0.12f, 0.06f, sub = "Orchestra Bass")
        p("str_ensemble", "String Ensemble", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.68f, 0.24f, 0.40f, 1f, 0.24f, 0.35f, 0.90f, 0.75f, 5.2f, 0.14f, 0.04f, fav = true, sub = "Ensemble")
        p("str_warm", "Warm Strings", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.52f, 0.26f, 0.32f, 1f, 0.32f, 0.40f, 0.90f, 0.88f, 4.8f, 0.12f, 0.04f, sub = "Warm Section")
        p("str_slow", "Slow Strings", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.58f, 0.28f, 0.36f, 1f, 0.58f, 0.48f, 0.92f, 1.32f, 4.6f, 0.14f, 0.04f, sub = "Slow Swell")
        p("str_orchestral", "Orchestral Strings", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.74f, 0.32f, 0.48f, 1f, 0.22f, 0.38f, 0.92f, 0.85f, 5.0f, 0.16f, 0.05f, sub = "Full Orch", insp = "Motif/Montage Style")
        p("str_pizz", "Pizzicato Strings", ToneCategory.STRINGS, SynthArchitecture.GUITAR_PLUCK, 0.72f, 0.08f, 0.25f, 2f, 0.003f, 0.32f, 0.04f, 0.18f, 4.5f, 0f, 0.10f, sub = "Plucked")
        p("str_tremolo", "Tremolo Strings", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.78f, 0.24f, 0.44f, 1f, 0.12f, 0.30f, 0.90f, 0.62f, 11.5f, 0.34f, 0.06f, sub = "Tremolo", packId = "pk_cinema_orch", variant = 1)
        p("str_symphonic", "Symphonic Orchestra", ToneCategory.STRINGS, SynthArchitecture.ORCH_HIT, 0.82f, 0.34f, 0.56f, 1f, 0.16f, 0.44f, 0.92f, 0.98f, 4.8f, 0.14f, 0.06f, sub = "Symphony", insp = "Kronos Style", packId = "pk_cinema_orch")
        p("str_cinema", "Cinematic Strings", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.74f, 0.30f, 0.48f, 1f, 0.34f, 0.45f, 0.92f, 0.95f, 4.8f, 0.16f, 0.05f, sub = "Film Score")
        p("str_solo", "Chamber Strings", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.62f, 0.14f, 0.32f, 1f, 0.15f, 0.30f, 0.85f, 0.58f, 5.4f, 0.16f, 0.05f, sub = "Chamber")
        p("str_grand", "Grand Strings", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.72f, 0.28f, 0.44f, 1f, 0.22f, 0.35f, 0.92f, 0.82f, 5.2f, 0.14f, 0.05f, sub = "Grand Orch")
        p("str_heavy", "Heavy Strings", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.82f, 0.34f, 0.58f, 1f, 0.14f, 0.32f, 0.94f, 0.72f, 5.0f, 0.16f, 0.06f, sub = "Stage Cut")
        p("str_90s", "90s Strings", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.76f, 0.30f, 0.48f, 1f, 0.18f, 0.34f, 0.90f, 0.76f, 5.6f, 0.18f, 0.05f, sub = "Classic XPS", insp = "XPS/Fantom Style")
        p("str_group", "Group Violins", ToneCategory.STRINGS, SynthArchitecture.ENSEMBLE_STRINGS, 0.78f, 0.26f, 0.46f, 1f, 0.12f, 0.28f, 0.88f, 0.54f, 5.8f, 0.20f, 0.07f, sub = "Section")
        p("str_choir", "Strings + Choir", ToneCategory.STRINGS, SynthArchitecture.CHOIR_FORMANT, 0.68f, 0.32f, 0.36f, 1f, 0.28f, 0.42f, 0.92f, 0.98f, 4.8f, 0.14f, 0.05f, sub = "Layer")
        p("str_flute", "Strings + Flute", ToneCategory.STRINGS, SynthArchitecture.BREATH_FLUTE, 0.62f, 0.22f, 0.30f, 1f, 0.14f, 0.30f, 0.88f, 0.64f, 5.0f, 0.18f, 0.14f, sub = "Layer")

        // === E. SYNTHESIZER (Complete Family E) ===
        p("syn_lead", "Synth Lead", ToneCategory.SYNTH, SynthArchitecture.SUPER_SAW, 0.90f, 0.20f, 0.68f, 1f, 0.010f, 0.28f, 0.82f, 0.28f, 6.2f, 0.14f, 0.03f, fav = true, sub = "Lead", insp = "Triton Style")
        p("syn_bass", "Synth Bass", ToneCategory.SYNTH, SynthArchitecture.ANALOG_SYNTH, 0.58f, 0.10f, 0.72f, 1f, 0.004f, 0.26f, 0.48f, 0.16f, 4.0f, 0f, 0.04f, sub = "Bass")
        p("syn_analog", "Analog Synth", ToneCategory.SYNTH, SynthArchitecture.ANALOG_SYNTH, 0.76f, 0.16f, 0.48f, 1f, 0.015f, 0.38f, 0.68f, 0.35f, 5.5f, 0.06f, 0.03f, sub = "Analog", insp = "JUNO Style")
        p("syn_digital", "Digital Synth", ToneCategory.SYNTH, SynthArchitecture.ANALOG_SYNTH, 0.86f, 0.14f, 0.62f, 2f, 0.008f, 0.45f, 0.62f, 0.42f, 5.8f, 0.05f, 0.04f, sub = "Digital", insp = "Fantom Style")
        p("syn_supersaw", "Super Saw", ToneCategory.SYNTH, SynthArchitecture.SUPER_SAW, 0.96f, 0.48f, 0.82f, 1f, 0.012f, 0.30f, 0.86f, 0.44f, 5.0f, 0.06f, 0.04f, fav = true, sub = "7-Saw Unison", insp = "JUNO/JP Style")
        p("syn_square_lead", "Square Lead", ToneCategory.SYNTH, SynthArchitecture.ANALOG_SYNTH, 0.82f, 0.10f, 0.52f, 2f, 0.006f, 0.25f, 0.80f, 0.22f, 5.6f, 0.10f, 0.02f, sub = "Square", variant = 1)
        p("syn_sine_lead", "Sine Lead", ToneCategory.SYNTH, SynthArchitecture.FM_EPIANO, 0.42f, 0.03f, 0.12f, 1f, 0.018f, 0.28f, 0.86f, 0.30f, 5.4f, 0.14f, 0.01f, sub = "Pure Lead")
        p("syn_vintage", "Vintage Synth", ToneCategory.SYNTH, SynthArchitecture.ANALOG_SYNTH, 0.66f, 0.22f, 0.52f, 1f, 0.040f, 0.42f, 0.76f, 0.48f, 4.6f, 0.10f, 0.03f, sub = "Brass Poly", insp = "JUNO Style")
        p("syn_retro", "Retro Synth", ToneCategory.SYNTH, SynthArchitecture.ANALOG_SYNTH, 0.72f, 0.24f, 0.54f, 1f, 0.020f, 0.35f, 0.72f, 0.38f, 4.8f, 0.08f, 0.04f, sub = "80s Poly", insp = "M1 Classic Style", packId = "pk_synth_legends")
        p("syn_fm", "FM Synth", ToneCategory.SYNTH, SynthArchitecture.FM_EPIANO, 0.84f, 0.12f, 0.84f, 5.0f, 0.006f, 0.55f, 0.56f, 0.42f, 5.0f, 0.06f, 0.03f, sub = "FM Metallic", insp = "DX7 FM Style")
        p("syn_ambient", "Ambient Synth", ToneCategory.SYNTH, SynthArchitecture.PAD_ATMOSPHERE, 0.62f, 0.42f, 0.40f, 2f, 0.75f, 0.80f, 0.92f, 1.65f, 3.2f, 0.22f, 0.05f, sub = "Shimmer")
        p("syn_soft_synth", "Soft Synth", ToneCategory.SYNTH, SynthArchitecture.PAD_ATMOSPHERE, 0.44f, 0.16f, 0.24f, 1f, 0.048f, 0.38f, 0.78f, 0.46f, 4.8f, 0.14f, 0.03f, sub = "Warm Synth")
        p("syn_electro_lead", "Electronic Lead", ToneCategory.SYNTH, SynthArchitecture.SUPER_SAW, 0.94f, 0.28f, 0.74f, 1f, 0.006f, 0.24f, 0.84f, 0.28f, 6.0f, 0.12f, 0.03f, sub = "Club Lead", packId = "pk_synth_legends")
        p("syn_warm", "Warm Poly Synth", ToneCategory.SYNTH, SynthArchitecture.ANALOG_SYNTH, 0.46f, 0.18f, 0.26f, 1f, 0.045f, 0.50f, 0.74f, 0.58f, 4.8f, 0.08f, 0.02f, sub = "Poly")
        p("syn_edm", "EDM Anthem", ToneCategory.SYNTH, SynthArchitecture.SUPER_SAW, 0.94f, 0.36f, 0.76f, 1f, 0.008f, 0.32f, 0.80f, 0.38f, 5.4f, 0.08f, 0.04f, sub = "Festival")
        p("syn_arp", "Arpeggio Pulse", ToneCategory.SYNTH, SynthArchitecture.ANALOG_SYNTH, 0.82f, 0.12f, 0.54f, 2f, 0.004f, 0.22f, 0.25f, 0.22f, 6.0f, 0.04f, 0.03f, sub = "Pulse")
        p("syn_live", "Live Synth", ToneCategory.SYNTH, SynthArchitecture.SUPER_SAW, 0.90f, 0.24f, 0.68f, 1f, 0.008f, 0.28f, 0.84f, 0.28f, 5.8f, 0.10f, 0.03f, sub = "Stage Lead")
        p("syn_smooth", "Smooth Lead", ToneCategory.SYNTH, SynthArchitecture.ANALOG_SYNTH, 0.58f, 0.14f, 0.38f, 1f, 0.022f, 0.32f, 0.82f, 0.34f, 5.2f, 0.16f, 0.02f, sub = "Solo Lead")
        p("syn_fast", "Fast Lead", ToneCategory.SYNTH, SynthArchitecture.SUPER_SAW, 0.94f, 0.18f, 0.72f, 1f, 0.003f, 0.20f, 0.78f, 0.18f, 6.4f, 0.08f, 0.03f, sub = "Quick Lead")
        p("syn_soft", "Soft Lead", ToneCategory.SYNTH, SynthArchitecture.PAD_ATMOSPHERE, 0.44f, 0.16f, 0.24f, 1f, 0.048f, 0.38f, 0.78f, 0.46f, 4.8f, 0.14f, 0.03f, sub = "Lead")
        p("syn_flanger", "Flanger Lead", ToneCategory.SYNTH, SynthArchitecture.SUPER_SAW, 0.88f, 0.32f, 0.66f, 1f, 0.012f, 0.28f, 0.84f, 0.34f, 5.6f, 0.20f, 0.04f, sub = "Mod Lead")
        p("syn_fantasy", "Fantasia Pad", ToneCategory.SYNTH, SynthArchitecture.BELL_CHIME, 0.84f, 0.28f, 0.56f, 3f, 0.012f, 1.45f, 0.58f, 1.15f, 4.4f, 0.14f, 0.05f, fav = true, sub = "D-50/Fantasy")

        // === F. PADS & ATMOSPHERE (Complete Family F) ===
        p("pad_warm", "Warm Pad", ToneCategory.PADS, SynthArchitecture.PAD_ATMOSPHERE, 0.46f, 0.28f, 0.26f, 1f, 0.42f, 0.65f, 0.88f, 1.10f, 4.0f, 0.14f, 0.03f, sub = "Warm")
        p("syn_pad", "Dream Pad", ToneCategory.PADS, SynthArchitecture.PAD_ATMOSPHERE, 0.44f, 0.32f, 0.25f, 1f, 0.52f, 0.70f, 0.88f, 1.25f, 3.8f, 0.18f, 0.04f, sub = "Dream")
        p("pad_analog", "Analog Pad", ToneCategory.PADS, SynthArchitecture.PAD_ATMOSPHERE, 0.58f, 0.30f, 0.34f, 1f, 0.38f, 0.60f, 0.86f, 1.05f, 4.2f, 0.12f, 0.03f, sub = "Juno Wash", insp = "JUNO Style")
        p("pad_choir", "Choir Pad", ToneCategory.PADS, SynthArchitecture.CHOIR_FORMANT, 0.56f, 0.34f, 0.28f, 1f, 0.46f, 0.62f, 0.90f, 1.20f, 4.0f, 0.16f, 0.06f, sub = "Vocal Wash")
        p("pad_atmo", "Atmospheric Pad", ToneCategory.PADS, SynthArchitecture.PAD_ATMOSPHERE, 0.64f, 0.40f, 0.42f, 2f, 0.64f, 0.85f, 0.90f, 1.50f, 3.4f, 0.20f, 0.06f, sub = "Evolving")
        p("pad_ambient", "Ambient Pad", ToneCategory.PADS, SynthArchitecture.PAD_ATMOSPHERE, 0.54f, 0.36f, 0.32f, 2f, 0.70f, 0.80f, 0.92f, 1.60f, 3.0f, 0.18f, 0.05f, sub = "Deep Space")
        p("pad_dark", "Dark Pad", ToneCategory.PADS, SynthArchitecture.PAD_ATMOSPHERE, 0.30f, 0.26f, 0.22f, 1f, 0.55f, 0.75f, 0.86f, 1.35f, 3.5f, 0.10f, 0.04f, sub = "Sub Dark", packId = "pk_synth_legends")
        p("pad_space", "Space Pad", ToneCategory.PADS, SynthArchitecture.BELL_CHIME, 0.70f, 0.42f, 0.48f, 2.5f, 0.68f, 0.90f, 0.90f, 1.75f, 2.8f, 0.24f, 0.06f, sub = "Cosmic", packId = "pk_synth_legends")
        p("pad_cinema", "Cinematic Pad", ToneCategory.PADS, SynthArchitecture.PAD_ATMOSPHERE, 0.68f, 0.38f, 0.44f, 1.5f, 0.50f, 0.75f, 0.92f, 1.45f, 3.6f, 0.16f, 0.05f, sub = "Score Pad", packId = "pk_cinema_orch")
        p("pad_ethereal", "Ethereal Pad", ToneCategory.PADS, SynthArchitecture.CHOIR_FORMANT, 0.72f, 0.44f, 0.38f, 2f, 0.72f, 0.88f, 0.94f, 1.80f, 3.2f, 0.22f, 0.05f, sub = "Airy", packId = "pk_cinema_orch")
        p("pad_vintage", "Vintage Pad", ToneCategory.PADS, SynthArchitecture.PAD_ATMOSPHERE, 0.50f, 0.34f, 0.30f, 1f, 0.44f, 0.68f, 0.85f, 1.15f, 4.4f, 0.14f, 0.04f, sub = "80s Analog", insp = "JUNO Style")

        // === G. GUITAR & BASS (Complete Family G) ===
        p("oth_aguitar", "Acoustic Guitar", ToneCategory.GUITAR_PLUCK, SynthArchitecture.GUITAR_PLUCK, 0.74f, 0.06f, 0.34f, 2f, 0.003f, 0.95f, 0.06f, 0.30f, 4.5f, 0.03f, 0.12f, sub = "Steel Acoustic", variant = 0)
        p("oth_nguitar", "Nylon Guitar", ToneCategory.GUITAR_PLUCK, SynthArchitecture.GUITAR_PLUCK, 0.52f, 0.04f, 0.22f, 2f, 0.004f, 0.88f, 0.05f, 0.28f, 4.4f, 0.04f, 0.10f, sub = "Classical", variant = 1)
        p("gtr_steel", "Steel Guitar", ToneCategory.GUITAR_PLUCK, SynthArchitecture.GUITAR_PLUCK, 0.84f, 0.08f, 0.42f, 2f, 0.002f, 1.05f, 0.08f, 0.32f, 4.5f, 0.04f, 0.14f, sub = "Bright Steel", variant = 0)
        p("gtr_classical", "Classical Guitar", ToneCategory.GUITAR_PLUCK, SynthArchitecture.GUITAR_PLUCK, 0.48f, 0.04f, 0.20f, 2f, 0.004f, 0.92f, 0.05f, 0.30f, 4.2f, 0.04f, 0.09f, sub = "Nylon", variant = 1)
        p("oth_eguitar", "Electric Clean Guitar", ToneCategory.GUITAR_PLUCK, SynthArchitecture.GUITAR_PLUCK, 0.82f, 0.09f, 0.52f, 2f, 0.003f, 1.15f, 0.28f, 0.34f, 5.2f, 0.08f, 0.08f, sub = "Clean Strat", variant = 2)
        p("gtr_clean", "Clean Guitar", ToneCategory.GUITAR_PLUCK, SynthArchitecture.GUITAR_PLUCK, 0.72f, 0.06f, 0.36f, 2f, 0.003f, 1.15f, 0.22f, 0.34f, 4.6f, 0.06f, 0.08f, sub = "Studio Clean", variant = 2)
        p("gtr_distort", "Electric Distortion Guitar", ToneCategory.GUITAR_PLUCK, SynthArchitecture.GUITAR_PLUCK, 0.94f, 0.16f, 0.88f, 2f, 0.003f, 1.35f, 0.68f, 0.38f, 5.4f, 0.14f, 0.12f, sub = "Heavy Lead", variant = 3)
        p("gtr_overdrive", "Overdrive Guitar", ToneCategory.GUITAR_PLUCK, SynthArchitecture.GUITAR_PLUCK, 0.88f, 0.12f, 0.74f, 2f, 0.003f, 1.22f, 0.54f, 0.34f, 5.2f, 0.10f, 0.10f, sub = "Crunch", variant = 3)
        p("gtr_rock", "Rock Guitar", ToneCategory.GUITAR_PLUCK, SynthArchitecture.GUITAR_PLUCK, 0.92f, 0.14f, 0.82f, 2f, 0.003f, 1.25f, 0.55f, 0.36f, 5.4f, 0.12f, 0.10f, sub = "Arena Rock", variant = 3)
        p("gtr_jazz", "Jazz Guitar", ToneCategory.GUITAR_PLUCK, SynthArchitecture.GUITAR_PLUCK, 0.44f, 0.04f, 0.20f, 2f, 0.005f, 0.90f, 0.14f, 0.28f, 4.4f, 0.04f, 0.06f, sub = "Hollowbody", variant = 2)
        p("gtr_muted", "Muted Guitar", ToneCategory.GUITAR_PLUCK, SynthArchitecture.GUITAR_PLUCK, 0.70f, 0.04f, 0.32f, 2f, 0.002f, 0.20f, 0.02f, 0.10f, 4.0f, 0f, 0.22f, sub = "Palm Mute", variant = 4)
        p("gtr_12string", "12-String Guitar", ToneCategory.GUITAR_PLUCK, SynthArchitecture.GUITAR_PLUCK, 0.90f, 0.28f, 0.46f, 2f, 0.002f, 1.12f, 0.08f, 0.36f, 4.8f, 0.04f, 0.14f, sub = "Chorus 12-Str", variant = 0)
        p("gtr_mandolin", "Mandolin", ToneCategory.GUITAR_PLUCK, SynthArchitecture.BANJO_PLUCK, 0.90f, 0.22f, 0.58f, 2f, 0.002f, 0.72f, 0.08f, 0.22f, 6.8f, 0.12f, 0.16f, sub = "Folk Pluck")
        p("gtr_dulcimer", "Dulcimer", ToneCategory.GUITAR_PLUCK, SynthArchitecture.SANTOOR, 0.86f, 0.22f, 0.56f, 3f, 0.002f, 1.20f, 0.06f, 0.56f, 4.0f, 0.04f, 0.10f, sub = "Folk Hammer")
        p("gtr_koto", "Koto Pluck", ToneCategory.GUITAR_PLUCK, SynthArchitecture.BANJO_PLUCK, 0.84f, 0.10f, 0.62f, 2f, 0.002f, 0.92f, 0.04f, 0.34f, 4.6f, 0.06f, 0.16f, sub = "World Pluck")
        p("gtr_harp", "Concert Harp", ToneCategory.GUITAR_PLUCK, SynthArchitecture.GUITAR_PLUCK, 0.66f, 0.06f, 0.26f, 2f, 0.004f, 1.65f, 0.08f, 0.85f, 4.2f, 0.04f, 0.06f, sub = "Orchestral", variant = 1)
        p("gtr_acoustic_bass", "Acoustic Bass", ToneCategory.GUITAR_PLUCK, SynthArchitecture.BASS_ACOUSTIC, 0.40f, 0.04f, 0.28f, 1f, 0.006f, 0.68f, 0.26f, 0.26f, 4.0f, 0f, 0.08f, sub = "Upright Bass")
        p("gtr_elec_bass", "Electric Bass", ToneCategory.GUITAR_PLUCK, SynthArchitecture.BASS_SLAP, 0.54f, 0.04f, 0.40f, 1f, 0.004f, 0.62f, 0.34f, 0.22f, 4.0f, 0f, 0.07f, sub = "Pick/Finger")
        p("gtr_slap_bass", "Slap Bass", ToneCategory.GUITAR_PLUCK, SynthArchitecture.BASS_SLAP, 0.88f, 0.06f, 0.72f, 2f, 0.002f, 0.44f, 0.24f, 0.18f, 4.2f, 0f, 0.16f, sub = "Funk Slap", variant = 1)
        p("oth_bass", "Finger Bass", ToneCategory.GUITAR_PLUCK, SynthArchitecture.BASS_ACOUSTIC, 0.46f, 0.04f, 0.36f, 1f, 0.005f, 0.55f, 0.32f, 0.22f, 4.0f, 0f, 0.07f, sub = "Fingered Bass")

        // === H. INDIAN CLASSICAL & LIVE INSTRUMENTS (Complete Family H) ===
        p("ind_bansuri", "Bansuri", ToneCategory.INDIAN, SynthArchitecture.BREATH_FLUTE, 0.52f, 0.04f, 0.22f, 1f, 0.075f, 0.25f, 0.86f, 0.34f, 4.8f, 0.24f, 0.26f, fav = true, sub = "Bamboo Flute")
        p("ind_indian_flute", "Indian Flute", ToneCategory.INDIAN, SynthArchitecture.BREATH_FLUTE, 0.58f, 0.05f, 0.24f, 1f, 0.068f, 0.24f, 0.88f, 0.32f, 5.2f, 0.26f, 0.24f, sub = "Bansuri Bright")
        p("ind_sitar", "Sitar", ToneCategory.INDIAN, SynthArchitecture.PLUCKED_SITAR, 0.92f, 0.20f, 0.84f, 1f, 0.004f, 1.35f, 0.12f, 0.55f, 4.6f, 0.14f, 0.14f, fav = true, sub = "Concert Sitar")
        p("ind_tanpura", "Tanpura", ToneCategory.INDIAN, SynthArchitecture.TANPURA_DRONE, 0.78f, 0.28f, 0.64f, 1f, 0.18f, 1.80f, 0.78f, 1.45f, 2.2f, 0.12f, 0.08f, sub = "Drone")
        p("ind_santoor", "Santoor", ToneCategory.INDIAN, SynthArchitecture.SANTOOR, 0.88f, 0.24f, 0.62f, 3f, 0.002f, 1.15f, 0.08f, 0.58f, 4.0f, 0.04f, 0.12f, sub = "Kashmiri")
        p("ind_sarod", "Sarod", ToneCategory.INDIAN, SynthArchitecture.PLUCKED_SITAR, 0.80f, 0.12f, 0.66f, 1f, 0.003f, 1.10f, 0.10f, 0.42f, 4.4f, 0.12f, 0.18f, sub = "Fretless Lute")
        p("ind_shehnai", "Shehnai", ToneCategory.INDIAN, SynthArchitecture.REED_SHEHNAI, 0.84f, 0.09f, 0.76f, 1f, 0.055f, 0.22f, 0.88f, 0.28f, 5.6f, 0.26f, 0.10f, sub = "Royal Reed")
        p("ind_veena", "Veena", ToneCategory.INDIAN, SynthArchitecture.PLUCKED_SITAR, 0.82f, 0.15f, 0.72f, 1f, 0.004f, 1.45f, 0.14f, 0.62f, 4.4f, 0.16f, 0.14f, sub = "Carnatic")
        p("ind_sarangi", "Sarangi", ToneCategory.INDIAN, SynthArchitecture.ENSEMBLE_STRINGS, 0.70f, 0.09f, 0.42f, 1f, 0.068f, 0.25f, 0.88f, 0.34f, 6.0f, 0.28f, 0.12f, sub = "Bowed Classical")
        p("ind_harmonium", "Harmonium", ToneCategory.INDIAN, SynthArchitecture.HARMONIUM, 0.70f, 0.16f, 0.58f, 1f, 0.032f, 0.18f, 0.92f, 0.26f, 5.2f, 0.09f, 0.07f, fav = true, sub = "Classical")
        p("ind_tabla", "Tabla", ToneCategory.INDIAN, SynthArchitecture.TABLA_PERC, 0.76f, 0.06f, 0.68f, 1f, 0.002f, 0.58f, 0.02f, 0.24f, 4.0f, 0f, 0.22f, sub = "Bayan + Dayan")
        p("ind_dholak", "Dholak", ToneCategory.INDIAN, SynthArchitecture.MELODIC_PERC, 0.68f, 0.06f, 0.74f, 1f, 0.002f, 0.46f, 0.02f, 0.20f, 4.0f, 0f, 0.26f, sub = "Folk Drum", variant = 1)
        p("ind_dhol", "Punjabi Dhol", ToneCategory.INDIAN, SynthArchitecture.TABLA_PERC, 0.64f, 0.08f, 0.82f, 1f, 0.002f, 0.45f, 0.01f, 0.20f, 4.0f, 0f, 0.30f, sub = "Stage Dhol")
        p("ind_mridangam", "Mridangam", ToneCategory.INDIAN, SynthArchitecture.MELODIC_PERC, 0.74f, 0.07f, 0.78f, 1f, 0.002f, 0.52f, 0.02f, 0.22f, 4.0f, 0f, 0.24f, sub = "Carnatic Drum", packId = "pk_indian_maestro", variant = 2)
        p("ind_pakhawaj", "Pakhawaj", ToneCategory.INDIAN, SynthArchitecture.MELODIC_PERC, 0.62f, 0.08f, 0.84f, 1f, 0.002f, 0.62f, 0.02f, 0.26f, 4.0f, 0f, 0.26f, sub = "Dhrupad Barrel", packId = "pk_indian_maestro", variant = 3)
        p("ind_perc", "Indian Percussion", ToneCategory.INDIAN, SynthArchitecture.DRUM_KIT, 0.78f, 0.06f, 0.72f, 1f, 0.001f, 0.42f, 0.02f, 0.20f, 4.0f, 0f, 0.28f, sub = "Multi Perc", variant = 1)
        p("ind_strings", "Bollywood Strings", ToneCategory.INDIAN, SynthArchitecture.ENSEMBLE_STRINGS, 0.80f, 0.28f, 0.50f, 1f, 0.16f, 0.35f, 0.90f, 0.70f, 6.2f, 0.26f, 0.05f, sub = "Film Section")
        // Indian Live Stage Collection (Existing IDs + Maestro Pack)
        p("il_banjo", "Indian Banjo", ToneCategory.INDIAN_LIVE, SynthArchitecture.BANJO_PLUCK, 0.92f, 0.12f, 0.70f, 2f, 0.002f, 0.82f, 0.06f, 0.24f, 5.2f, 0.08f, 0.22f, fav = true, sub = "Bulbul Tarang")
        p("il_benju", "Stage Benju", ToneCategory.INDIAN_LIVE, SynthArchitecture.BANJO_PLUCK, 0.96f, 0.16f, 0.78f, 2f, 0.002f, 0.94f, 0.08f, 0.28f, 5.8f, 0.12f, 0.24f, fav = true, sub = "Live Stage")
        p("il_harmonium", "Live Harmonium", ToneCategory.INDIAN_LIVE, SynthArchitecture.HARMONIUM, 0.74f, 0.18f, 0.62f, 1f, 0.025f, 0.18f, 0.94f, 0.28f, 5.2f, 0.08f, 0.08f, fav = true, sub = "Kirtan/Live")
        p("il_tutti", "Indian Tutti", ToneCategory.INDIAN_LIVE, SynthArchitecture.BRASS_SECTION, 0.88f, 0.26f, 0.72f, 1f, 0.015f, 0.35f, 0.86f, 0.32f, 5.4f, 0.10f, 0.10f, sub = "Film Punch")
        p("il_lead", "Indian Lead", ToneCategory.INDIAN_LIVE, SynthArchitecture.REED_SHEHNAI, 0.90f, 0.12f, 0.74f, 1f, 0.018f, 0.22f, 0.88f, 0.24f, 6.2f, 0.22f, 0.08f, sub = "Stage Lead")
        p("il_pluck", "Indian Pluck", ToneCategory.INDIAN_LIVE, SynthArchitecture.SANTOOR, 0.88f, 0.18f, 0.58f, 3f, 0.002f, 0.76f, 0.06f, 0.34f, 4.5f, 0.06f, 0.14f, sub = "Film Pluck")
        p("il_vibes", "Indian Vibes", ToneCategory.INDIAN_LIVE, SynthArchitecture.MALLET_METAL, 0.82f, 0.10f, 0.48f, 3f, 0.004f, 1.35f, 0.12f, 0.68f, 5.0f, 0.16f, 0.04f, sub = "Vibra Stage")
        p("il_sarangi", "Solo Sarangi", ToneCategory.INDIAN_LIVE, SynthArchitecture.ENSEMBLE_STRINGS, 0.72f, 0.10f, 0.44f, 1f, 0.065f, 0.25f, 0.88f, 0.34f, 6.0f, 0.28f, 0.12f, sub = "Solo Bowed")
        p("il_sarod", "Classical Sarod", ToneCategory.INDIAN_LIVE, SynthArchitecture.PLUCKED_SITAR, 0.82f, 0.14f, 0.68f, 1f, 0.003f, 1.15f, 0.10f, 0.44f, 4.6f, 0.12f, 0.18f, sub = "Concert", packId = "pk_indian_maestro")
        p("il_esraj", "Bengali Esraj", ToneCategory.INDIAN_LIVE, SynthArchitecture.ENSEMBLE_STRINGS, 0.64f, 0.12f, 0.38f, 1f, 0.095f, 0.30f, 0.86f, 0.48f, 5.4f, 0.24f, 0.10f, sub = "Rabindra Sangeet", packId = "pk_indian_maestro")
        p("il_swarmandal", "Swarmandal", ToneCategory.INDIAN_LIVE, SynthArchitecture.SANTOOR, 0.90f, 0.26f, 0.60f, 3f, 0.002f, 1.65f, 0.12f, 0.95f, 4.2f, 0.06f, 0.10f, sub = "Classical Harp", packId = "pk_indian_maestro")
        p("il_tumbi", "Punjabi Tumbi", ToneCategory.INDIAN_LIVE, SynthArchitecture.BANJO_PLUCK, 0.94f, 0.08f, 0.64f, 2f, 0.002f, 0.56f, 0.04f, 0.18f, 4.5f, 0.04f, 0.20f, sub = "Bhangra Pluck")
        p("il_dotara", "Baul Dotara", ToneCategory.INDIAN_LIVE, SynthArchitecture.GUITAR_PLUCK, 0.84f, 0.12f, 0.52f, 2f, 0.003f, 0.88f, 0.06f, 0.28f, 4.4f, 0.06f, 0.16f, sub = "Folk String", packId = "pk_indian_maestro")
        p("il_ektara", "Folk Ektara", ToneCategory.INDIAN_LIVE, SynthArchitecture.PLUCKED_SITAR, 0.78f, 0.06f, 0.56f, 1f, 0.004f, 1.05f, 0.12f, 0.42f, 3.8f, 0.10f, 0.14f, sub = "Baul Drone", packId = "pk_indian_maestro")
        p("il_veena", "Saraswati Veena", ToneCategory.INDIAN_LIVE, SynthArchitecture.PLUCKED_SITAR, 0.84f, 0.16f, 0.74f, 1f, 0.004f, 1.48f, 0.14f, 0.64f, 4.4f, 0.16f, 0.14f, sub = "Concert", packId = "pk_indian_maestro")

        // === I. WIND & BRASS INSTRUMENTS (Complete Family I) ===
        p("oth_flute", "Concert Flute", ToneCategory.BRASS_WIND, SynthArchitecture.BREATH_FLUTE, 0.60f, 0.05f, 0.20f, 1f, 0.065f, 0.22f, 0.88f, 0.28f, 5.2f, 0.18f, 0.22f, sub = "Woodwind")
        p("bw_piccolo", "Piccolo", ToneCategory.BRASS_WIND, SynthArchitecture.BREATH_FLUTE, 0.78f, 0.04f, 0.24f, 1f, 0.038f, 0.18f, 0.86f, 0.20f, 5.8f, 0.18f, 0.18f, sub = "High Flute")
        p("bw_recorder", "Recorder", ToneCategory.BRASS_WIND, SynthArchitecture.BREATH_FLUTE, 0.50f, 0.03f, 0.14f, 1f, 0.042f, 0.18f, 0.86f, 0.22f, 4.8f, 0.10f, 0.15f, sub = "Baroque Flute")
        p("bw_oboe", "Oboe", ToneCategory.BRASS_WIND, SynthArchitecture.WOODWIND_REED, 0.70f, 0.04f, 0.52f, 2f, 0.042f, 0.24f, 0.86f, 0.24f, 5.4f, 0.16f, 0.10f, sub = "Double Reed")
        p("oth_clarinet", "Clarinet", ToneCategory.BRASS_WIND, SynthArchitecture.WOODWIND_REED, 0.54f, 0.05f, 0.38f, 2f, 0.038f, 0.24f, 0.85f, 0.24f, 4.8f, 0.10f, 0.11f, sub = "Single Reed", variant = 1)
        p("bw_bassoon", "Bassoon", ToneCategory.BRASS_WIND, SynthArchitecture.WOODWIND_REED, 0.44f, 0.04f, 0.46f, 2f, 0.050f, 0.26f, 0.84f, 0.28f, 4.4f, 0.10f, 0.10f, sub = "Low Reed", variant = 2)
        p("oth_trumpet", "Trumpet", ToneCategory.BRASS_WIND, SynthArchitecture.BRASS_SECTION, 0.86f, 0.08f, 0.62f, 1f, 0.032f, 0.20f, 0.88f, 0.22f, 5.8f, 0.12f, 0.09f, sub = "Brass")
        p("oth_trombone", "Trombone", ToneCategory.BRASS_WIND, SynthArchitecture.BRASS_SECTION, 0.62f, 0.09f, 0.48f, 1f, 0.048f, 0.24f, 0.86f, 0.26f, 5.0f, 0.08f, 0.08f, sub = "Slide Brass")
        p("bw_french_horn", "French Horn", ToneCategory.BRASS_WIND, SynthArchitecture.FRENCH_HORN, 0.58f, 0.12f, 0.40f, 1f, 0.070f, 0.28f, 0.88f, 0.38f, 4.4f, 0.08f, 0.06f, sub = "Orchestra Brass", packId = "pk_cinema_orch")
        p("bw_tuba", "Tuba", ToneCategory.BRASS_WIND, SynthArchitecture.FRENCH_HORN, 0.40f, 0.06f, 0.46f, 1f, 0.060f, 0.32f, 0.84f, 0.34f, 3.8f, 0.06f, 0.07f, sub = "Low Brass", variant = 1)
        p("bw_saxophone", "Saxophone", ToneCategory.BRASS_WIND, SynthArchitecture.SAXOPHONE, 0.74f, 0.06f, 0.54f, 1f, 0.038f, 0.24f, 0.85f, 0.24f, 5.6f, 0.22f, 0.14f, sub = "Jazz Sax")
        p("bw_altosax", "Alto Sax", ToneCategory.BRASS_WIND, SynthArchitecture.SAXOPHONE, 0.78f, 0.06f, 0.56f, 1f, 0.034f, 0.24f, 0.84f, 0.22f, 5.8f, 0.22f, 0.14f, sub = "Alto")
        p("oth_sax", "Tenor Sax", ToneCategory.BRASS_WIND, SynthArchitecture.SAXOPHONE, 0.70f, 0.07f, 0.54f, 1f, 0.042f, 0.26f, 0.84f, 0.24f, 5.5f, 0.20f, 0.14f, sub = "Tenor", variant = 1)
        p("bw_barisax", "Baritone Sax", ToneCategory.BRASS_WIND, SynthArchitecture.SAXOPHONE, 0.56f, 0.06f, 0.60f, 1f, 0.046f, 0.28f, 0.86f, 0.28f, 4.8f, 0.16f, 0.12f, sub = "Bari", variant = 2)
        p("bw_livetpt", "Live Trumpet", ToneCategory.BRASS_WIND, SynthArchitecture.BRASS_SECTION, 0.88f, 0.08f, 0.64f, 1f, 0.022f, 0.20f, 0.88f, 0.22f, 5.8f, 0.14f, 0.09f, sub = "Stage")
        p("bw_synthtpt", "Synth Trumpet", ToneCategory.BRASS_WIND, SynthArchitecture.ANALOG_SYNTH, 0.86f, 0.16f, 0.68f, 1f, 0.018f, 0.24f, 0.84f, 0.24f, 5.5f, 0.10f, 0.04f, sub = "Synth")
        p("bw_heavybrs", "Heavy Brass", ToneCategory.BRASS_WIND, SynthArchitecture.BRASS_SECTION, 0.90f, 0.30f, 0.78f, 1f, 0.032f, 0.24f, 0.90f, 0.32f, 5.0f, 0.08f, 0.08f, sub = "Section")
        p("bw_orchbrs", "Orchestra Brass", ToneCategory.BRASS_WIND, SynthArchitecture.BRASS_SECTION, 0.80f, 0.26f, 0.66f, 1f, 0.055f, 0.28f, 0.88f, 0.42f, 4.8f, 0.08f, 0.07f, sub = "Symphonic", packId = "pk_cinema_orch")
        p("bw_bandbrs", "Band Brass", ToneCategory.BRASS_WIND, SynthArchitecture.BRASS_SECTION, 0.86f, 0.22f, 0.70f, 1f, 0.020f, 0.22f, 0.86f, 0.26f, 5.4f, 0.10f, 0.08f, sub = "Pop Brass")
        p("oth_brass", "Brass Ensemble", ToneCategory.BRASS_WIND, SynthArchitecture.BRASS_SECTION, 0.84f, 0.26f, 0.68f, 1f, 0.045f, 0.28f, 0.86f, 0.34f, 5.0f, 0.08f, 0.07f, sub = "Ensemble")
        p("bw_panflute", "Pan Flute", ToneCategory.BRASS_WIND, SynthArchitecture.BREATH_FLUTE, 0.56f, 0.06f, 0.22f, 1f, 0.068f, 0.26f, 0.84f, 0.36f, 5.0f, 0.16f, 0.30f, sub = "Andean Wind")

        // === J. CHOIR & VOCAL SOUNDS (Complete Family J) ===
        p("oth_choir", "Choir Aahs", ToneCategory.CHOIR_FX, SynthArchitecture.CHOIR_FORMANT, 0.64f, 0.28f, 0.30f, 1f, 0.28f, 0.42f, 0.90f, 0.82f, 4.6f, 0.14f, 0.06f, sub = "Choir Aahs")
        p("cfx_choir_oohs", "Choir Oohs", ToneCategory.CHOIR_FX, SynthArchitecture.CHOIR_FORMANT, 0.46f, 0.26f, 0.24f, 1f, 0.30f, 0.44f, 0.90f, 0.88f, 4.4f, 0.14f, 0.05f, sub = "Soft Oohs", variant = 1)
        p("cfx_classical_choir", "Classical Choir", ToneCategory.CHOIR_FX, SynthArchitecture.CHOIR_FORMANT, 0.60f, 0.32f, 0.32f, 1f, 0.34f, 0.45f, 0.92f, 1.05f, 4.6f, 0.16f, 0.06f, sub = "Cathedral", packId = "pk_cinema_orch")
        p("cfx_gospel_choir", "Gospel Choir", ToneCategory.CHOIR_FX, SynthArchitecture.CHOIR_FORMANT, 0.76f, 0.30f, 0.40f, 1f, 0.18f, 0.36f, 0.92f, 0.78f, 5.2f, 0.18f, 0.07f, sub = "Soulful Choir")
        p("oth_vocalpad", "Human Voice Pad", ToneCategory.CHOIR_FX, SynthArchitecture.CHOIR_FORMANT, 0.50f, 0.36f, 0.24f, 1f, 0.48f, 0.65f, 0.92f, 1.15f, 4.0f, 0.16f, 0.07f, sub = "Voice Pad")
        p("cfx_vocal_synth", "Vocal Synth", ToneCategory.CHOIR_FX, SynthArchitecture.CHOIR_FORMANT, 0.72f, 0.24f, 0.46f, 2f, 0.14f, 0.38f, 0.88f, 0.68f, 5.0f, 0.12f, 0.05f, sub = "Formant Synth")
        p("cfx_ethereal_voice", "Ethereal Voice", ToneCategory.CHOIR_FX, SynthArchitecture.CHOIR_FORMANT, 0.68f, 0.38f, 0.34f, 1.5f, 0.42f, 0.60f, 0.92f, 1.30f, 3.8f, 0.20f, 0.06f, sub = "Ambient Voice", packId = "pk_cinema_orch")
        p("cfx_solo_vocal", "Solo Vocal Texture", ToneCategory.CHOIR_FX, SynthArchitecture.CHOIR_FORMANT, 0.62f, 0.10f, 0.28f, 1f, 0.16f, 0.34f, 0.86f, 0.58f, 5.6f, 0.22f, 0.08f, sub = "Solo Vocal", packId = "pk_cinema_orch")
        p("cfx_female", "Female Choir", ToneCategory.CHOIR_FX, SynthArchitecture.CHOIR_FORMANT, 0.66f, 0.26f, 0.30f, 1f, 0.22f, 0.38f, 0.90f, 0.86f, 5.0f, 0.16f, 0.06f, sub = "Soprano/Alto")
        p("cfx_film", "Film Choir", ToneCategory.CHOIR_FX, SynthArchitecture.CHOIR_FORMANT, 0.74f, 0.34f, 0.38f, 1f, 0.36f, 0.44f, 0.94f, 1.12f, 4.4f, 0.14f, 0.07f, sub = "Epic Choir", insp = "Kronos Style")
        p("cfx_orchhit", "Orchestra Hit", ToneCategory.CHOIR_FX, SynthArchitecture.ORCH_HIT, 0.94f, 0.36f, 0.86f, 1f, 0.004f, 0.48f, 0.08f, 0.28f, 4.5f, 0f, 0.16f, sub = "Stab")
        p("cfx_cinefx", "Cinematic FX", ToneCategory.CHOIR_FX, SynthArchitecture.PAD_ATMOSPHERE, 0.76f, 0.48f, 0.64f, 2.5f, 0.45f, 0.95f, 0.88f, 1.85f, 2.8f, 0.28f, 0.18f, sub = "Atmosphere")

        // === K. MALLET & SPECIAL INSTRUMENTS (Complete Family K) ===
        p("cfx_musicbox", "Music Box", ToneCategory.MALLETS, SynthArchitecture.MALLET_METAL, 0.88f, 0.06f, 0.50f, 3.0f, 0.002f, 1.15f, 0.04f, 0.68f, 4.0f, 0f, 0.04f, sub = "Clockwork")
        p("mal_glockenspiel", "Glockenspiel", ToneCategory.MALLETS, SynthArchitecture.MALLET_METAL, 0.94f, 0.08f, 0.62f, 3.5f, 0.001f, 0.95f, 0.04f, 0.52f, 4.0f, 0f, 0.05f, sub = "Orchestra Bells")
        p("mal_celesta", "Celesta", ToneCategory.MALLETS, SynthArchitecture.MALLET_METAL, 0.80f, 0.05f, 0.38f, 2.5f, 0.003f, 1.25f, 0.08f, 0.65f, 4.2f, 0f, 0.04f, sub = "Keys Bell")
        p("mal_marimba", "Marimba", ToneCategory.MALLETS, SynthArchitecture.MALLET_WOOD, 0.54f, 0.04f, 0.26f, 4.0f, 0.002f, 0.58f, 0.02f, 0.26f, 4.0f, 0f, 0.08f, sub = "Wooden Bar")
        p("mal_vibraphone", "Vibraphone", ToneCategory.MALLETS, SynthArchitecture.MALLET_METAL, 0.68f, 0.06f, 0.36f, 2.0f, 0.003f, 1.55f, 0.14f, 0.82f, 5.0f, 0.22f, 0.04f, sub = "Motor Vibes")
        p("mal_xylophone", "Xylophone", ToneCategory.MALLETS, SynthArchitecture.MALLET_WOOD, 0.86f, 0.04f, 0.44f, 3.0f, 0.001f, 0.34f, 0.01f, 0.16f, 4.0f, 0f, 0.14f, sub = "Bright Wood", variant = 1)
        p("mal_tubular_bells", "Tubular Bells", ToneCategory.MALLETS, SynthArchitecture.BELL_CHIME, 0.88f, 0.18f, 0.78f, 3.5f, 0.002f, 1.90f, 0.14f, 1.35f, 4.0f, 0.05f, 0.05f, sub = "Chimes")
        p("mal_kalimba", "Kalimba", ToneCategory.MALLETS, SynthArchitecture.MALLET_WOOD, 0.72f, 0.04f, 0.30f, 2.0f, 0.002f, 0.82f, 0.04f, 0.34f, 4.0f, 0f, 0.12f, sub = "Thumb Piano", variant = 2)
        p("mal_steel_drum", "Steel Drum", ToneCategory.MALLETS, SynthArchitecture.MALLET_METAL, 0.84f, 0.12f, 0.56f, 2.0f, 0.002f, 0.76f, 0.06f, 0.32f, 4.2f, 0.06f, 0.08f, sub = "Caribbean Pan", variant = 1)
        p("mal_dulcimer", "Hammered Dulcimer", ToneCategory.MALLETS, SynthArchitecture.SANTOOR, 0.88f, 0.22f, 0.58f, 3.0f, 0.002f, 1.30f, 0.06f, 0.62f, 4.0f, 0.04f, 0.10f, sub = "Struck String")
        p("cfx_bells", "Stage Bells", ToneCategory.MALLETS, SynthArchitecture.BELL_CHIME, 0.90f, 0.16f, 0.74f, 3.5f, 0.002f, 1.55f, 0.14f, 1.10f, 4.2f, 0.06f, 0.04f, sub = "Bell")
        p("cfx_chimes", "Wind Chimes", ToneCategory.MALLETS, SynthArchitecture.BELL_CHIME, 0.95f, 0.30f, 0.68f, 4.2f, 0.002f, 1.85f, 0.06f, 1.40f, 4.0f, 0.04f, 0.08f, sub = "Chimes")

        // === L. POPULAR KEYBOARD & ELECTRONIC TONES (Complete Family L + Famous Keyboard Inspirations) ===
        p("key_dance_pno", "Dance Piano", ToneCategory.KEYBOARD_FX, SynthArchitecture.ACOUSTIC_PIANO, 0.94f, 0.10f, 0.48f, 2f, 0.001f, 0.85f, 0.18f, 0.24f, 4.5f, 0f, 0.18f, sub = "M1 House Piano", insp = "M1 Classic Style", variant = 1)
        p("key_pop_kbd", "Pop Keyboard", ToneCategory.KEYBOARD_FX, SynthArchitecture.FM_EPIANO, 0.82f, 0.12f, 0.54f, 3f, 0.003f, 1.15f, 0.38f, 0.40f, 4.8f, 0.06f, 0.06f, sub = "Pop Workstation", insp = "Motif/Montage Style")
        p("key_synth_brass", "Synth Brass", ToneCategory.KEYBOARD_FX, SynthArchitecture.ANALOG_SYNTH, 0.86f, 0.26f, 0.66f, 1f, 0.025f, 0.36f, 0.80f, 0.36f, 4.8f, 0.08f, 0.04f, sub = "80s Brass", insp = "JUNO Style")
        p("key_synth_str", "Synth Strings", ToneCategory.KEYBOARD_FX, SynthArchitecture.ENSEMBLE_STRINGS, 0.72f, 0.34f, 0.44f, 1f, 0.18f, 0.40f, 0.90f, 0.82f, 4.8f, 0.12f, 0.03f, sub = "Analog String", insp = "JUNO Style")
        p("key_dig_bells", "Digital Bells", ToneCategory.KEYBOARD_FX, SynthArchitecture.BELL_CHIME, 0.92f, 0.14f, 0.72f, 4.0f, 0.002f, 1.40f, 0.16f, 0.95f, 4.4f, 0.08f, 0.04f, sub = "FM Bell", insp = "DX7 FM Style")
        p("key_cryst_bells", "Crystal Bells", ToneCategory.KEYBOARD_FX, SynthArchitecture.BELL_CHIME, 0.96f, 0.20f, 0.66f, 5.0f, 0.002f, 1.65f, 0.20f, 1.15f, 4.2f, 0.10f, 0.03f, sub = "Sparkle", insp = "Fantom Style")
        p("key_fantasy_snd", "Fantasy Sound", ToneCategory.KEYBOARD_FX, SynthArchitecture.BELL_CHIME, 0.88f, 0.30f, 0.60f, 3.0f, 0.010f, 1.50f, 0.62f, 1.15f, 4.4f, 0.14f, 0.04f, sub = "Classic Stack", insp = "Triton Style", packId = "pk_synth_legends")
        p("key_pluck_syn", "Pluck Synth", ToneCategory.KEYBOARD_FX, SynthArchitecture.GUITAR_PLUCK, 0.86f, 0.16f, 0.56f, 2f, 0.002f, 0.42f, 0.08f, 0.22f, 4.5f, 0.02f, 0.06f, sub = "EDM Pluck")
        p("key_elec_piano", "Electronic Piano", ToneCategory.KEYBOARD_FX, SynthArchitecture.FM_EPIANO, 0.80f, 0.10f, 0.60f, 4f, 0.003f, 1.25f, 0.34f, 0.48f, 5.0f, 0.08f, 0.05f, sub = "Electronic")
        p("key_retro80s", "Retro 80s Keyboard", ToneCategory.KEYBOARD_FX, SynthArchitecture.ANALOG_SYNTH, 0.78f, 0.26f, 0.58f, 1f, 0.018f, 0.40f, 0.72f, 0.44f, 5.2f, 0.10f, 0.04f, sub = "80s Poly", insp = "JUNO Style", packId = "pk_synth_legends")
        p("key_house_syn", "House Synth", ToneCategory.KEYBOARD_FX, SynthArchitecture.DRAWBAR_ORGAN, 0.86f, 0.18f, 0.70f, 2f, 0.003f, 0.22f, 0.56f, 0.20f, 5.6f, 0.10f, 0.06f, sub = "Deep Chord", insp = "M1 Classic Style", packId = "pk_synth_legends")
        p("key_trance_lead", "Trance Lead", ToneCategory.KEYBOARD_FX, SynthArchitecture.SUPER_SAW, 0.96f, 0.44f, 0.80f, 1f, 0.006f, 0.30f, 0.86f, 0.38f, 5.2f, 0.08f, 0.04f, sub = "Uplifting", packId = "pk_synth_legends")
        p("key_edm_lead", "EDM Lead", ToneCategory.KEYBOARD_FX, SynthArchitecture.SUPER_SAW, 0.95f, 0.38f, 0.78f, 1f, 0.004f, 0.26f, 0.84f, 0.30f, 5.6f, 0.08f, 0.04f, sub = "Big Room", packId = "pk_synth_legends")
        p("key_cinematic_keys", "Cinematic Keys", ToneCategory.KEYBOARD_FX, SynthArchitecture.PAD_ATMOSPHERE, 0.72f, 0.28f, 0.46f, 2f, 0.025f, 1.55f, 0.68f, 1.15f, 4.2f, 0.14f, 0.06f, sub = "Score Hybrid", insp = "Kronos Style", packId = "pk_cinema_orch")
        p("key_gm_grand", "GM Studio Keys", ToneCategory.KEYBOARD_FX, SynthArchitecture.ACOUSTIC_PIANO, 0.70f, 0.06f, 0.30f, 2f, 0.004f, 1.25f, 0.22f, 0.40f, 4.5f, 0f, 0.10f, sub = "GM Standard", insp = "GM Bank")

        // === M. DRUM & PERCUSSION SOUNDS (Complete Family M - Playable across Keyboard & Pads) ===
        p("oth_drums", "Studio Drum Kit", ToneCategory.DRUMS, SynthArchitecture.DRUM_KIT, 0.80f, 0.04f, 0.72f, 1f, 0.001f, 0.38f, 0.01f, 0.16f, 4.0f, 0f, 0.32f, sub = "Full Kit")
        p("drm_acoustic_kit", "Acoustic Drum Kit", ToneCategory.DRUMS, SynthArchitecture.DRUM_KIT, 0.82f, 0.04f, 0.70f, 1f, 0.001f, 0.40f, 0.01f, 0.18f, 4.0f, 0f, 0.30f, sub = "Acoustic Kit", variant = 0)
        p("drm_electro_kit", "Electronic Drum Kit", ToneCategory.DRUMS, SynthArchitecture.DRUM_KIT, 0.88f, 0.04f, 0.84f, 1f, 0.001f, 0.42f, 0.01f, 0.20f, 4.0f, 0f, 0.34f, sub = "808/909 Kit", variant = 1)
        p("drm_rock_kit", "Rock Kit", ToneCategory.DRUMS, SynthArchitecture.DRUM_KIT, 0.86f, 0.05f, 0.78f, 1f, 0.001f, 0.38f, 0.01f, 0.18f, 4.0f, 0f, 0.34f, sub = "Arena Rock", packId = "pk_pro_drums", variant = 2)
        p("drm_jazz_kit", "Jazz Kit", ToneCategory.DRUMS, SynthArchitecture.DRUM_KIT, 0.74f, 0.03f, 0.56f, 1f, 0.001f, 0.34f, 0.01f, 0.16f, 4.0f, 0f, 0.24f, sub = "Brush & Ride", packId = "pk_pro_drums", variant = 0)
        p("drm_pop_kit", "Pop Kit", ToneCategory.DRUMS, SynthArchitecture.DRUM_KIT, 0.84f, 0.04f, 0.72f, 1f, 0.001f, 0.36f, 0.01f, 0.16f, 4.0f, 0f, 0.30f, sub = "Pop Stage")
        p("drm_hiphop_kit", "Hip-Hop Kit", ToneCategory.DRUMS, SynthArchitecture.DRUM_KIT, 0.78f, 0.04f, 0.86f, 1f, 0.001f, 0.48f, 0.01f, 0.22f, 4.0f, 0f, 0.32f, sub = "Boom Bap", packId = "pk_pro_drums", variant = 1)
        p("drm_trap_kit", "Trap Kit", ToneCategory.DRUMS, SynthArchitecture.DRUM_KIT, 0.90f, 0.04f, 0.90f, 1f, 0.001f, 0.54f, 0.01f, 0.24f, 4.0f, 0f, 0.36f, sub = "808 Sub Trap", packId = "pk_pro_drums", variant = 1)
        p("drm_edm_kit", "EDM Kit", ToneCategory.DRUMS, SynthArchitecture.DRUM_KIT, 0.92f, 0.05f, 0.88f, 1f, 0.001f, 0.40f, 0.01f, 0.20f, 4.0f, 0f, 0.34f, sub = "Festival", packId = "pk_pro_drums", variant = 2)
        p("drm_vintage_kit", "Vintage Drum Kit", ToneCategory.DRUMS, SynthArchitecture.DRUM_KIT, 0.72f, 0.04f, 0.68f, 1f, 0.001f, 0.36f, 0.01f, 0.18f, 4.0f, 0f, 0.28f, sub = "70s Analog", packId = "pk_pro_drums", variant = 1)
        p("drm_kick", "Kick Drum", ToneCategory.DRUMS, SynthArchitecture.MELODIC_PERC, 0.48f, 0.02f, 0.80f, 1f, 0.001f, 0.36f, 0.01f, 0.14f, 4.0f, 0f, 0.18f, sub = "Drum Piece", variant = 10)
        p("drm_snare", "Snare Drum", ToneCategory.DRUMS, SynthArchitecture.MELODIC_PERC, 0.86f, 0.03f, 0.66f, 1f, 0.001f, 0.24f, 0.01f, 0.12f, 4.0f, 0f, 0.48f, sub = "Drum Piece", variant = 11)
        p("drm_clap", "Hand Clap", ToneCategory.DRUMS, SynthArchitecture.MELODIC_PERC, 0.88f, 0.04f, 0.50f, 1f, 0.001f, 0.22f, 0.01f, 0.14f, 4.0f, 0f, 0.58f, sub = "Drum Piece", variant = 12)
        p("drm_hihat", "Hi-Hat", ToneCategory.DRUMS, SynthArchitecture.MELODIC_PERC, 0.96f, 0.02f, 0.40f, 1f, 0.001f, 0.14f, 0.01f, 0.08f, 4.0f, 0f, 0.72f, sub = "Drum Piece", variant = 13)
        p("drm_cymbal", "Crash Cymbal", ToneCategory.DRUMS, SynthArchitecture.MELODIC_PERC, 0.96f, 0.06f, 0.50f, 1f, 0.002f, 0.95f, 0.01f, 0.65f, 4.0f, 0f, 0.78f, sub = "Cymbal", variant = 14)
        p("drm_toms", "Acoustic Toms", ToneCategory.DRUMS, SynthArchitecture.MELODIC_PERC, 0.58f, 0.03f, 0.64f, 1f, 0.001f, 0.42f, 0.01f, 0.18f, 4.0f, 0f, 0.14f, sub = "Toms", variant = 15)
        p("drm_conga", "Conga", ToneCategory.DRUMS, SynthArchitecture.MELODIC_PERC, 0.68f, 0.03f, 0.60f, 1f, 0.001f, 0.34f, 0.01f, 0.16f, 4.0f, 0f, 0.16f, sub = "Latin Perc", variant = 4)
        p("drm_bongo", "Bongo", ToneCategory.DRUMS, SynthArchitecture.MELODIC_PERC, 0.74f, 0.03f, 0.58f, 1f, 0.001f, 0.26f, 0.01f, 0.14f, 4.0f, 0f, 0.18f, sub = "Latin Perc", variant = 5)
        p("drm_tambourine", "Tambourine", ToneCategory.DRUMS, SynthArchitecture.MELODIC_PERC, 0.94f, 0.04f, 0.42f, 1f, 0.001f, 0.22f, 0.01f, 0.12f, 4.0f, 0f, 0.66f, sub = "Hand Perc", variant = 13)
        p("drm_shaker", "Shaker", ToneCategory.DRUMS, SynthArchitecture.MELODIC_PERC, 0.92f, 0.02f, 0.30f, 1f, 0.005f, 0.14f, 0.01f, 0.08f, 4.0f, 0f, 0.70f, sub = "Hand Perc", variant = 13)
        p("oth_perc", "World Percussion", ToneCategory.DRUMS, SynthArchitecture.MELODIC_PERC, 0.72f, 0.08f, 0.58f, 1f, 0.002f, 0.40f, 0.02f, 0.18f, 4.0f, 0f, 0.28f, sub = "World Perc", packId = "pk_pro_drums")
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

    val defaultRhythms: List<RhythmPattern> = RhythmCatalog.allRhythms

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
        // Optional Offline Download Expansion Packs (Not pre-downloaded; installable into local storage)
        SoundPackInfo("pk_concert_pro", "CFX & Felt Concert Grand Pro", 18, 3, "Multi-velocity CFX-style Grand, Felt Intimate & Montage Piano.", "pno_cfx_pro", isCoreBundled = false),
        SoundPackInfo("pk_stage_ep", "Nord & DX7 Stage EP Pack", 16, 3, "Classic stage tines, FM crystal bells & driven reed EP.", "ep_nord_mk2", isCoreBundled = false),
        SoundPackInfo("pk_cinema_orch", "Symphonic Cinema & Choir", 26, 10, "Tremolo strings, French horn, cathedral/ethereal choirs & cinema pads.", "str_symphonic", isCoreBundled = false),
        SoundPackInfo("pk_indian_maestro", "Indian Classical Maestro", 22, 8, "Mridangam, Pakhawaj, Veena, Sarod, Esraj, Swarmandal & Folk Ektara.", "ind_mridangam", isCoreBundled = false),
        SoundPackInfo("pk_synth_legends", "Workstation & Synth Legends", 20, 9, "Retro 80s poly, Fantasy stack, Space pads, Trance & House synths.", "key_fantasy_snd", isCoreBundled = false),
        SoundPackInfo("pk_pro_drums", "Pro Studio & Trap Drum Kits", 15, 7, "Rock, Jazz, Hip-Hop, Trap 808, EDM, Vintage & World Percussion kits.", "drm_trap_kit", isCoreBundled = false),
        // Core Pre-Bundled Banks (Always Available Offline)
        SoundPackInfo("pk_concert", "Core Concert Grand Bank", 42, 19, "Built-in close/room stereo pianos with key-release damper modeling.", "pno_concert", isCoreBundled = true),
        SoundPackInfo("pk_ep", "Core Electric Piano Bank", 28, 11, "Tine Rhodes, Wurlitzer bark, and FM DX ballad keys.", "ep_rhodes", isCoreBundled = true),
        SoundPackInfo("pk_organ", "Core Professional Organ", 19, 14, "9-drawbar rotary, church pipe, harmonium, accordion & gospel.", "org_hammond", isCoreBundled = true),
        SoundPackInfo("pk_indian", "Core Indian Instrument Bank", 36, 18, "Harmonium, Sitar, Santoor, Bansuri, Shehnai, Tabla & Tanpura.", "ind_sitar", isCoreBundled = true),
        SoundPackInfo("pk_edm", "Core Synthesizer & Leads", 26, 22, "Hyper supersaws, analog synths, pulse arps & stage leads.", "syn_supersaw", isCoreBundled = true),
        SoundPackInfo("pk_world", "Core Guitar, Brass & Mallets", 29, 40, "Acoustic/electric guitars, saxophones, brass, marimba & bells.", "oth_aguitar", isCoreBundled = true)
    )

    fun findPackById(packId: String): SoundPackInfo? = soundPacks.firstOrNull { it.id == packId }
}

enum class HandMode(val label: String, val shortLabel: String) {
    BOTH("Both Hands", "BOTH"),
    LEFT_HAND("Left Hand", "L-HAND"),
    RIGHT_HAND("Right Hand", "R-HAND")
}

enum class KeyboardShortcutAction(val label: String, val shortLabel: String) {
    TOGGLE_RHYTHM("Toggle Rhythm", "BEAT"),
    TOGGLE_SUSTAIN("Toggle Sustain", "SUS"),
    TOGGLE_SPLIT("Toggle Split", "SPLIT"),
    TOGGLE_DUAL("Toggle Dual", "DUAL"),
    OCTAVE_RESET("Octave Reset", "OCT=0"),
    PANIC("All Notes Off", "PANIC"),
    SYNC_START("Sync Start", "SYNC"),
    ACCOMP("Auto Accomp", "ACCOMP"),
    METRONOME("Metronome", "CLICK")
}

data class TrackMixerState(
    val id: Int,
    val name: String,
    val volume: Float = 1.0f,
    val muted: Boolean = false,
    val solo: Boolean = false
)

data class SongNote(
    val midi: Int,
    val startMs: Long,
    val durationMs: Long,
    val velocity: Float = 0.82f,
    val hand: Int = 0 // 0 = Right, 1 = Left
)

data class SongItem(
    val id: String,
    val title: String,
    val composer: String,
    val genre: String,
    val bpm: Int,
    val difficulty: String,
    val notes: List<SongNote>,
    val isCustomImported: Boolean = false
)

data class ProgressionPreset(
    val id: String,
    val name: String,
    val style: String,
    val numerals: String,
    val degrees: List<Pair<Int, List<Int>>> // semitone offset from root, chord intervals
)

object SongCatalog {
    private fun seq(bpm: Int, entries: List<Triple<Int, Float, Float>>, hand: Int = 0): List<SongNote> {
        val beatMs = 60_000f / bpm.coerceIn(40, 220)
        return entries.map { (midi, startBeat, durBeats) ->
            SongNote(
                midi = midi,
                startMs = (startBeat * beatMs).toLong(),
                durationMs = (durBeats * beatMs).toLong().coerceAtLeast(120L),
                velocity = if (hand == 1) 0.72f else 0.85f,
                hand = hand
            )
        }
    }

    val builtInSongs: List<SongItem> = listOf(
        SongItem(
            id = "song_ode_joy",
            title = "Ode to Joy Theme",
            composer = "L. van Beethoven",
            genre = "Classical",
            bpm = 108,
            difficulty = "Beginner",
            notes = (
                seq(108, listOf(
                    Triple(64, 0f, 0.9f), Triple(64, 1f, 0.9f), Triple(65, 2f, 0.9f), Triple(67, 3f, 0.9f),
                    Triple(67, 4f, 0.9f), Triple(65, 5f, 0.9f), Triple(64, 6f, 0.9f), Triple(62, 7f, 0.9f),
                    Triple(60, 8f, 0.9f), Triple(60, 9f, 0.9f), Triple(62, 10f, 0.9f), Triple(64, 11f, 0.9f),
                    Triple(64, 12f, 1.4f), Triple(62, 13.5f, 0.45f), Triple(62, 14f, 1.8f)
                ), hand = 0) +
                seq(108, listOf(
                    Triple(48, 0f, 3.8f), Triple(55, 4f, 3.8f), Triple(48, 8f, 3.8f), Triple(55, 12f, 3.8f)
                ), hand = 1)
            ).sortedBy { it.startMs }
        ),
        SongItem(
            id = "song_fur_elise",
            title = "Fur Elise (Motif)",
            composer = "L. van Beethoven",
            genre = "Classical",
            bpm = 112,
            difficulty = "Intermediate",
            notes = (
                seq(112, listOf(
                    Triple(76, 0f, 0.48f), Triple(75, 0.5f, 0.48f), Triple(76, 1f, 0.48f), Triple(75, 1.5f, 0.48f),
                    Triple(76, 2f, 0.48f), Triple(71, 2.5f, 0.48f), Triple(74, 3f, 0.48f), Triple(72, 3.5f, 0.48f),
                    Triple(69, 4f, 1.4f), Triple(60, 5.5f, 0.48f), Triple(64, 6f, 0.48f), Triple(69, 6.5f, 0.48f),
                    Triple(71, 7f, 1.4f), Triple(64, 8.5f, 0.48f), Triple(68, 9f, 0.48f), Triple(71, 9.5f, 0.48f),
                    Triple(72, 10f, 1.8f)
                ), hand = 0) +
                seq(112, listOf(
                    Triple(45, 4f, 0.5f), Triple(52, 4.5f, 0.5f), Triple(57, 5f, 0.8f),
                    Triple(40, 7f, 0.5f), Triple(52, 7.5f, 0.5f), Triple(56, 8f, 0.8f),
                    Triple(45, 10f, 0.5f), Triple(52, 10.5f, 0.5f), Triple(57, 11f, 1.2f)
                ), hand = 1)
            ).sortedBy { it.startMs }
        ),
        SongItem(
            id = "song_canon_c",
            title = "Canon in C Arpeggio",
            composer = "J. Pachelbel",
            genre = "Baroque",
            bpm = 88,
            difficulty = "Intermediate",
            notes = (
                seq(88, listOf(
                    Triple(64, 0f, 1.8f), Triple(62, 2f, 1.8f), Triple(60, 4f, 1.8f), Triple(59, 6f, 1.8f),
                    Triple(57, 8f, 1.8f), Triple(55, 10f, 1.8f), Triple(57, 12f, 1.8f), Triple(59, 14f, 1.8f)
                ), hand = 0) +
                seq(88, listOf(
                    Triple(48, 0f, 1.8f), Triple(43, 2f, 1.8f), Triple(45, 4f, 1.8f), Triple(40, 6f, 1.8f),
                    Triple(41, 8f, 1.8f), Triple(36, 10f, 1.8f), Triple(41, 12f, 1.8f), Triple(43, 14f, 1.8f)
                ), hand = 1)
            ).sortedBy { it.startMs }
        ),
        SongItem(
            id = "song_desh_motif",
            title = "Raga Desh / Patriotic Flow",
            composer = "Indian Classical",
            genre = "Indian",
            bpm = 96,
            difficulty = "Beginner",
            notes = (
                seq(96, listOf(
                    Triple(60, 0f, 0.9f), Triple(62, 1f, 0.9f), Triple(65, 2f, 0.9f), Triple(67, 3f, 0.9f),
                    Triple(71, 4f, 1.4f), Triple(72, 5.5f, 1.4f), Triple(70, 7f, 0.9f), Triple(69, 8f, 0.9f),
                    Triple(67, 9f, 0.9f), Triple(65, 10f, 0.9f), Triple(64, 11f, 0.9f), Triple(62, 12f, 0.9f),
                    Triple(60, 13f, 2.5f)
                ), hand = 0) +
                seq(96, listOf(
                    Triple(48, 0f, 3.8f), Triple(55, 4f, 3.8f), Triple(53, 8f, 3.8f), Triple(48, 12f, 3.8f)
                ), hand = 1)
            ).sortedBy { it.startMs }
        ),
        SongItem(
            id = "song_jazz_autumn",
            title = "Midnight ii-V-I Jazz",
            composer = "Stage Standard",
            genre = "Jazz",
            bpm = 100,
            difficulty = "Advanced",
            notes = (
                seq(100, listOf(
                    Triple(65, 0f, 0.9f), Triple(69, 1f, 0.9f), Triple(72, 2f, 0.9f), Triple(76, 3f, 0.9f),
                    Triple(74, 4f, 1.4f), Triple(71, 5.5f, 0.9f), Triple(69, 6.5f, 1.4f),
                    Triple(67, 8f, 1.4f), Triple(64, 9.5f, 0.9f), Triple(67, 10.5f, 1.4f),
                    Triple(71, 12f, 2.8f)
                ), hand = 0) +
                seq(100, listOf(
                    Triple(50, 0f, 3.8f), Triple(43, 4f, 3.8f), Triple(48, 8f, 3.8f), Triple(45, 12f, 3.8f)
                ), hand = 1)
            ).sortedBy { it.startMs }
        ),
        SongItem(
            id = "song_blues_shuffle",
            title = "Chicago Blues 12-Bar Motif",
            composer = "Studio Grooves",
            genre = "Blues",
            bpm = 116,
            difficulty = "Intermediate",
            notes = (
                seq(116, listOf(
                    Triple(60, 0f, 0.9f), Triple(63, 1f, 0.9f), Triple(65, 2f, 0.9f), Triple(66, 3f, 0.9f),
                    Triple(67, 4f, 1.4f), Triple(70, 5.5f, 0.9f), Triple(67, 6.5f, 1.4f),
                    Triple(65, 8f, 0.9f), Triple(63, 9f, 0.9f), Triple(60, 10f, 1.8f)
                ), hand = 0) +
                seq(116, listOf(
                    Triple(48, 0f, 1.8f), Triple(55, 2f, 1.8f), Triple(53, 4f, 1.8f),
                    Triple(48, 6f, 1.8f), Triple(55, 8f, 1.8f), Triple(48, 10f, 1.8f)
                ), hand = 1)
            ).sortedBy { it.startMs }
        ),
        SongItem(
            id = "song_pop_anthem",
            title = "Stage Anthem I-V-vi-IV",
            composer = "RedStage Studio",
            genre = "Pop",
            bpm = 120,
            difficulty = "Beginner",
            notes = (
                seq(120, listOf(
                    Triple(67, 0f, 1.8f), Triple(64, 2f, 1.8f), Triple(62, 4f, 1.8f), Triple(59, 6f, 1.8f),
                    Triple(60, 8f, 1.8f), Triple(64, 10f, 1.8f), Triple(65, 12f, 1.8f), Triple(64, 14f, 1.8f)
                ), hand = 0) +
                seq(120, listOf(
                    Triple(48, 0f, 3.8f), Triple(43, 4f, 3.8f), Triple(45, 8f, 3.8f), Triple(41, 12f, 3.8f)
                ), hand = 1)
            ).sortedBy { it.startMs }
        ),
        SongItem(
            id = "song_yaman_etude",
            title = "Raga Yaman Kalyan Etude",
            composer = "Hindustani Classical",
            genre = "Indian",
            bpm = 92,
            difficulty = "Intermediate",
            notes = (
                seq(92, listOf(
                    Triple(59, 0f, 0.9f), Triple(62, 1f, 0.9f), Triple(64, 2f, 0.9f), Triple(66, 3f, 0.9f),
                    Triple(69, 4f, 0.9f), Triple(71, 5f, 0.9f), Triple(72, 6f, 1.8f),
                    Triple(71, 8f, 0.9f), Triple(69, 9f, 0.9f), Triple(67, 10f, 0.9f), Triple(66, 11f, 0.9f),
                    Triple(64, 12f, 0.9f), Triple(62, 13f, 0.9f), Triple(60, 14f, 1.8f)
                ), hand = 0) +
                seq(92, listOf(
                    Triple(48, 0f, 7.6f), Triple(55, 8f, 7.6f)
                ), hand = 1)
            ).sortedBy { it.startMs }
        )
    )

    val progressionPresets: List<ProgressionPreset> = listOf(
        ProgressionPreset(
            id = "prog_pop",
            name = "Pop Anthem",
            style = "Pop / Worship",
            numerals = "I – V – vi – IV",
            degrees = listOf(0 to listOf(0, 4, 7), 7 to listOf(0, 4, 7), 9 to listOf(0, 3, 7), 5 to listOf(0, 4, 7))
        ),
        ProgressionPreset(
            id = "prog_jazz",
            name = "Jazz ii–V–I–vi",
            style = "Jazz Lounge",
            numerals = "ii7 – V7 – Imaj7 – vi7",
            degrees = listOf(2 to listOf(0, 3, 7, 10), 7 to listOf(0, 4, 7, 10), 0 to listOf(0, 4, 7, 11), 9 to listOf(0, 3, 7, 10))
        ),
        ProgressionPreset(
            id = "prog_bollywood",
            name = "Bollywood Minor",
            style = "Romantic Ballad",
            numerals = "i – VII – VI – V",
            degrees = listOf(0 to listOf(0, 3, 7), 10 to listOf(0, 4, 7), 8 to listOf(0, 4, 7), 7 to listOf(0, 4, 7))
        ),
        ProgressionPreset(
            id = "prog_blues",
            name = "12-Bar Turnaround",
            style = "Blues / Rock",
            numerals = "I7 – IV7 – I7 – V7",
            degrees = listOf(0 to listOf(0, 4, 7, 10), 5 to listOf(0, 4, 7, 10), 0 to listOf(0, 4, 7, 10), 7 to listOf(0, 4, 7, 10))
        ),
        ProgressionPreset(
            id = "prog_raga",
            name = "Raga Yaman Motion",
            style = "Indian Fusion",
            numerals = "I – II – V – I",
            degrees = listOf(0 to listOf(0, 4, 7), 2 to listOf(0, 4, 7), 7 to listOf(0, 4, 7), 0 to listOf(0, 4, 7, 14))
        )
    )
}

data class DrumKitPreset(
    val id: String,
    val name: String,
    val style: String,
    val pads: List<AudioPadItem>
)

object DrumKitCatalog {
    private fun pad(i: Int, label: String, type: PadSoundType, group: Int, pitch: Int = 0, loop: Boolean = false) =
        AudioPadItem(index = i, label = label, soundType = type, volume = 0.88f, pitchSemi = pitch, isLoop = loop, colorGroup = group)

    val allKits: List<DrumKitPreset> = listOf(
        DrumKitPreset(
            id = "kit_studio",
            name = "Studio Acoustic",
            style = "Pop / Rock / Stage",
            pads = SynthCatalog.defaultPads
        ),
        DrumKitPreset(
            id = "kit_trap808",
            name = "808 Trap & Hip-Hop",
            style = "Sub Boom & Crispy Hats",
            pads = listOf(
                pad(0, "808 SUB", PadSoundType.KICK_808, 0, -2),
                pad(1, "808 PUNCH", PadSoundType.KICK_808, 0, 2),
                pad(2, "TRAP SNARE", PadSoundType.SNARE_CRISPY, 0, 2),
                pad(3, "CLAP STACK", PadSoundType.CLAP_HALL, 0, 1),
                pad(4, "HH TIGHT", PadSoundType.HIHAT_CLOSED, 1, 2),
                pad(5, "HH ROLL", PadSoundType.HIHAT_CLOSED, 1, 5),
                pad(6, "HH OPEN", PadSoundType.HIHAT_OPEN, 1, 0),
                pad(7, "SHAKER", PadSoundType.SHAKER, 1, 3),
                pad(8, "LOW TOM", PadSoundType.TOM_LOW, 2, -2),
                pad(9, "MID TOM", PadSoundType.TOM_HIGH, 2, -2),
                pad(10, "HI TOM", PadSoundType.TOM_HIGH, 2, 3),
                pad(11, "RIM SHOT", PadSoundType.CLAP_HALL, 2, 6),
                pad(12, "CRASH", PadSoundType.CRASH_CYM, 3, -1),
                pad(13, "SYNTH HIT", PadSoundType.CHORD_HIT_MAJ, 3, -3),
                pad(14, "HIT HIGH", PadSoundType.CHORD_HIT_MAJ, 3, 4),
                pad(15, "SUB DRONE", PadSoundType.TANPURA_LOOP, 3, -5, loop = true)
            )
        ),
        DrumKitPreset(
            id = "kit_edm",
            name = "EDM Club Kit",
            style = "House / Dance / Festival",
            pads = listOf(
                pad(0, "CLUB KICK", PadSoundType.KICK_STAGE, 0, 0),
                pad(1, "BIG KICK", PadSoundType.KICK_808, 0, 1),
                pad(2, "SNARE SNAP", PadSoundType.SNARE_CRISPY, 0, 3),
                pad(3, "BIG CLAP", PadSoundType.CLAP_HALL, 0, 0),
                pad(4, "CHH 1", PadSoundType.HIHAT_CLOSED, 1, 1),
                pad(5, "OHH LIFT", PadSoundType.HIHAT_OPEN, 1, 1),
                pad(6, "SHAKER", PadSoundType.SHAKER, 1, 0),
                pad(7, "RIDE BELL", PadSoundType.MANJIRA, 1, -2),
                pad(8, "TOM 1", PadSoundType.TOM_HIGH, 2, 2),
                pad(9, "TOM 2", PadSoundType.TOM_HIGH, 2, -1),
                pad(10, "TOM 3", PadSoundType.TOM_LOW, 2, 1),
                pad(11, "SUB DROP", PadSoundType.KICK_808, 2, -6),
                pad(12, "CRASH FX", PadSoundType.CRASH_CYM, 3, 2),
                pad(13, "STAB C", PadSoundType.CHORD_HIT_MAJ, 3, 0),
                pad(14, "STAB G", PadSoundType.CHORD_HIT_MAJ, 3, 7),
                pad(15, "AMBIENT", PadSoundType.TANPURA_LOOP, 3, 0, loop = true)
            )
        ),
        DrumKitPreset(
            id = "kit_indian",
            name = "Indian Tabla & Dhol",
            style = "Classical / Folk / Live",
            pads = listOf(
                pad(0, "TABLA DHA", PadSoundType.TABLA_DHA, 0, 0),
                pad(1, "TABLA NA", PadSoundType.TABLA_NA, 0, 0),
                pad(2, "DHOL BASS", PadSoundType.DHOL_BASS, 0, 0),
                pad(3, "DHOL TREB", PadSoundType.DHOL_TREBLE, 0, 0),
                pad(4, "DHOLAK LO", PadSoundType.DHOLAK_BASS, 1, 0),
                pad(5, "DHOLAK HI", PadSoundType.DHOLAK_TREB, 1, 0),
                pad(6, "DHAK", PadSoundType.DHAK, 1, 0),
                pad(7, "DHAMSA", PadSoundType.DHAMSA, 1, 0),
                pad(8, "MADOL", PadSoundType.MADOL, 2, 0),
                pad(9, "CHENDA", PadSoundType.CHENDA, 2, 0),
                pad(10, "MANJIRA", PadSoundType.MANJIRA, 2, 0),
                pad(11, "SHAKER", PadSoundType.SHAKER, 2, 2),
                pad(12, "TABLA HI", PadSoundType.TABLA_NA, 3, 4),
                pad(13, "CHORD HIT", PadSoundType.CHORD_HIT_MAJ, 3, 0),
                pad(14, "MANJIRA HI", PadSoundType.MANJIRA, 3, 5),
                pad(15, "TANPURA", PadSoundType.TANPURA_LOOP, 3, 0, loop = true)
            )
        ),
        DrumKitPreset(
            id = "kit_world",
            name = "World Percussion",
            style = "Acoustic & Global",
            pads = listOf(
                pad(0, "DHAMSA", PadSoundType.DHAMSA, 0, 1),
                pad(1, "FRAME KICK", PadSoundType.KICK_STAGE, 0, -2),
                pad(2, "CHENDA", PadSoundType.CHENDA, 0, 2),
                pad(3, "CLAP DRY", PadSoundType.CLAP_HALL, 0, -2),
                pad(4, "SHAKER LO", PadSoundType.SHAKER, 1, -2),
                pad(5, "SHAKER HI", PadSoundType.SHAKER, 1, 3),
                pad(6, "MANJIRA", PadSoundType.MANJIRA, 1, -1),
                pad(7, "HH OPEN", PadSoundType.HIHAT_OPEN, 1, -2),
                pad(8, "MADOL LO", PadSoundType.MADOL, 2, -2),
                pad(9, "MADOL HI", PadSoundType.MADOL, 2, 3),
                pad(10, "DHOLAK HI", PadSoundType.DHOLAK_TREB, 2, 1),
                pad(11, "TOM FLOOR", PadSoundType.TOM_LOW, 2, -3),
                pad(12, "CRASH", PadSoundType.CRASH_CYM, 3, -3),
                pad(13, "TABLA DHA", PadSoundType.TABLA_DHA, 3, 2),
                pad(14, "SNARE RIM", PadSoundType.SNARE_CRISPY, 3, 4),
                pad(15, "DRONE", PadSoundType.TANPURA_LOOP, 3, -2, loop = true)
            )
        )
    )

    fun findById(id: String): DrumKitPreset = allKits.firstOrNull { it.id == id } ?: allKits.first()
}

