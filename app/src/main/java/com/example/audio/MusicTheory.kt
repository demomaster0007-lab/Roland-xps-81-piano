package com.example.audio

import kotlin.math.pow

enum class MusicalScale(val label: String, val intervals: Set<Int>) {
    CHROMATIC("Chromatic (Free)", (0..11).toSet()),
    MAJOR("Major (Ionian)", setOf(0, 2, 4, 5, 7, 9, 11)),
    MINOR("Natural Minor", setOf(0, 2, 3, 5, 7, 8, 10)),
    HARMONIC_MINOR("Harmonic Minor", setOf(0, 2, 3, 5, 7, 8, 11)),
    DORIAN("Dorian", setOf(0, 2, 3, 5, 7, 9, 10)),
    MIXOLYDIAN("Mixolydian", setOf(0, 2, 4, 5, 7, 9, 10)),
    PENTATONIC_MAJ("Major Pentatonic", setOf(0, 2, 4, 7, 9)),
    PENTATONIC_MIN("Minor Pentatonic", setOf(0, 3, 5, 7, 10)),
    BLUES("Blues", setOf(0, 3, 5, 6, 7, 10)),
    RAGA_YAMAN("Raga Yaman", setOf(0, 2, 4, 6, 7, 9, 11)),
    RAGA_BHAIRAV("Raga Bhairav", setOf(0, 1, 4, 5, 7, 8, 11)),
    RAGA_BHUPALI("Raga Bhupali", setOf(0, 2, 4, 7, 9))
}

data class ChordDefinition(
    val symbol: String,
    val name: String,
    val intervals: List<Int>
)

object MusicTheory {
    val noteNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

    private val chordTemplates = listOf(
        ChordDefinition("maj", "Major", listOf(0, 4, 7)),
        ChordDefinition("m", "Minor", listOf(0, 3, 7)),
        ChordDefinition("7", "Dominant 7th", listOf(0, 4, 7, 10)),
        ChordDefinition("maj7", "Major 7th", listOf(0, 4, 7, 11)),
        ChordDefinition("m7", "Minor 7th", listOf(0, 3, 7, 10)),
        ChordDefinition("9", "Dominant 9th", listOf(0, 4, 7, 10, 14)),
        ChordDefinition("maj9", "Major 9th", listOf(0, 4, 7, 11, 14)),
        ChordDefinition("m9", "Minor 9th", listOf(0, 3, 7, 10, 14)),
        ChordDefinition("11", "Eleventh", listOf(0, 4, 7, 10, 14, 17)),
        ChordDefinition("13", "Thirteenth", listOf(0, 4, 7, 10, 14, 21)),
        ChordDefinition("sus4", "Suspended 4th", listOf(0, 5, 7)),
        ChordDefinition("sus2", "Suspended 2nd", listOf(0, 2, 7)),
        ChordDefinition("dim", "Diminished", listOf(0, 3, 6)),
        ChordDefinition("aug", "Augmented", listOf(0, 4, 8)),
        ChordDefinition("add9", "Add 9", listOf(0, 2, 4, 7)),
        ChordDefinition("6", "Major 6th", listOf(0, 4, 7, 9)),
        ChordDefinition("m6", "Minor 6th", listOf(0, 3, 7, 9))
    )

    val libraryChords: List<ChordDefinition> = chordTemplates

    fun applyInversion(notes: List<Int>, inversion: Int): List<Int> {
        if (notes.isEmpty() || inversion <= 0) return notes
        val mut = notes.sorted().toMutableList()
        repeat(inversion.coerceAtMost(mut.size - 1)) {
            val lowest = mut.removeAt(0)
            mut.add((lowest + 12).coerceAtMost(108))
        }
        return mut
    }

    fun generateBassline(rootMidi: Int, scale: MusicalScale, steps: Int = 16): List<PianoRollNote> {
        val base = (rootMidi.coerceIn(36, 48))
        val degs = scale.intervals.toList().sorted().ifEmpty { listOf(0, 4, 7) }
        val fifth = degs.firstOrNull { it == 7 } ?: degs.last()
        return listOf(0, 3, 6, 8, 10, 12, 14).filter { it < steps }.mapIndexed { idx, step ->
            val offset = when (idx % 4) {
                0 -> 0
                1 -> fifth
                2 -> degs.getOrElse(2) { 7 }
                else -> if (idx % 2 == 0) 12 else fifth
            }
            PianoRollNote(
                id = 5000L + idx,
                midi = (base + offset).coerceIn(28, 55),
                startStep = step,
                lengthSteps = if (idx % 3 == 0) 2 else 1,
                velocity = 0.88f,
                trackIndex = 1
            )
        }
    }

    fun midiToFrequency(midiNote: Int, pitchBendSemitones: Float = 0f): Float {
        return (440.0 * 2.0.pow((midiNote + pitchBendSemitones - 69.0) / 12.0)).toFloat()
    }

    fun noteName(midiNote: Int): String {
        val pc = ((midiNote % 12) + 12) % 12
        val oct = (midiNote / 12) - 1
        return "${noteNames[pc]}$oct"
    }

    fun pitchClassName(pc: Int): String = noteNames[((pc % 12) + 12) % 12]

    fun isBlackKey(midiNote: Int): Boolean {
        val pc = ((midiNote % 12) + 12) % 12
        return pc == 1 || pc == 3 || pc == 6 || pc == 8 || pc == 10
    }

    fun isInScale(midiNote: Int, rootPc: Int, scale: MusicalScale): Boolean {
        if (scale == MusicalScale.CHROMATIC) return true
        val rel = ((midiNote - rootPc) % 12 + 12) % 12
        return rel in scale.intervals
    }

    fun snapToScale(midiNote: Int, rootPc: Int, scale: MusicalScale): Int {
        if (isInScale(midiNote, rootPc, scale)) return midiNote
        for (offset in 1..6) {
            if (isInScale(midiNote + offset, rootPc, scale)) return midiNote + offset
            if (isInScale(midiNote - offset, rootPc, scale)) return midiNote - offset
        }
        return midiNote
    }

    fun detectChord(activeNotes: Set<Int>): String {
        if (activeNotes.isEmpty()) return "--"
        if (activeNotes.size == 1) return noteName(activeNotes.first())
        val pcs = activeNotes.map { ((it % 12) + 12) % 12 }.toSet()
        if (pcs.size == 2) {
            val sorted = activeNotes.sorted()
            val root = noteNames[sorted.first() % 12]
            val interval = (sorted.last() - sorted.first()) % 12
            return when (interval) {
                7 -> "${root}5"
                3 -> "$root m3"
                4 -> "$root M3"
                else -> "$root/${noteNames[sorted.last() % 12]}"
            }
        }
        var bestMatch = ""
        var bestScore = -1
        for (root in pcs) {
            val intervals = pcs.map { (it - root + 12) % 12 }.toSet()
            for (template in chordTemplates) {
                val tplSet = template.intervals.map { it % 12 }.toSet()
                val matches = intervals.intersect(tplSet).size
                if (matches == tplSet.size && matches > bestScore) {
                    bestScore = matches
                    bestMatch = "${noteNames[root]}${if (template.symbol == "maj") "" else template.symbol}"
                }
            }
        }
        return bestMatch.ifEmpty { activeNotes.sorted().take(3).joinToString("-") { noteNames[it % 12] } }
    }

    fun detectScaleCandidates(recentPitchClasses: Set<Int>): List<String> {
        if (recentPitchClasses.size < 3) return listOf("Play 3+ distinct notes")
        val matches = mutableListOf<Pair<String, Int>>()
        for (scale in MusicalScale.entries) {
            if (scale == MusicalScale.CHROMATIC) continue
            for (root in 0..11) {
                val scalePcs = scale.intervals.map { (it + root) % 12 }.toSet()
                val overlap = recentPitchClasses.intersect(scalePcs).size
                if (overlap == recentPitchClasses.size) {
                    matches.add("${noteNames[root]} ${scale.label}" to scale.intervals.size)
                }
            }
        }
        return matches.sortedBy { it.second }.take(4).map { it.first }
            .ifEmpty { listOf("Chromatic / Modulating") }
    }

    fun parseChordSymbolToMidi(symbol: String, octave: Int = 4, inversion: Int = 0): List<Int> {
        val trimmed = symbol.trim()
        if (trimmed.isEmpty()) return emptyList()
        val rootChar = trimmed[0].uppercaseChar()
        var rootIdx = when (rootChar) {
            'C' -> 0
            'D' -> 2
            'E' -> 4
            'F' -> 5
            'G' -> 7
            'A' -> 9
            'B' -> 11
            else -> 0
        }
        var restIdx = 1
        if (trimmed.length > 1) {
            when (trimmed[1]) {
                '#' -> { rootIdx = (rootIdx + 1) % 12; restIdx = 2 }
                'b' -> { rootIdx = (rootIdx + 11) % 12; restIdx = 2 }
            }
        }
        val suffix = trimmed.substring(restIdx).substringBefore('/').lowercase()
        val intervals = when {
            suffix.startsWith("13") -> listOf(0, 4, 7, 10, 14, 21)
            suffix.startsWith("11") -> listOf(0, 4, 7, 10, 14, 17)
            suffix.startsWith("maj9") -> listOf(0, 4, 7, 11, 14)
            suffix.startsWith("maj7") || suffix == "m7+" -> listOf(0, 4, 7, 11)
            suffix.startsWith("m7b5") -> listOf(0, 3, 6, 10)
            suffix.startsWith("dim7") -> listOf(0, 3, 6, 9)
            suffix.startsWith("dim") -> listOf(0, 3, 6)
            suffix.startsWith("aug") -> listOf(0, 4, 8)
            suffix.startsWith("sus4") -> listOf(0, 5, 7)
            suffix.startsWith("sus2") -> listOf(0, 2, 7)
            suffix.startsWith("add9") -> listOf(0, 2, 4, 7)
            suffix.startsWith("m9") || suffix.startsWith("min9") -> listOf(0, 3, 7, 10, 14)
            suffix.startsWith("m7") || suffix.startsWith("min7") -> listOf(0, 3, 7, 10)
            suffix.startsWith("m6") || suffix.startsWith("min6") -> listOf(0, 3, 7, 9)
            suffix.startsWith("m") && !suffix.startsWith("maj") -> listOf(0, 3, 7)
            suffix.startsWith("9") -> listOf(0, 4, 7, 10, 14)
            suffix.startsWith("7") -> listOf(0, 4, 7, 10)
            suffix.startsWith("6") -> listOf(0, 4, 7, 9)
            else -> listOf(0, 4, 7)
        }
        val base = (octave + 1) * 12 + rootIdx
        return applyInversion(intervals.map { base + it }, inversion)
    }

    fun midiToStaffStep(midiNote: Int): Int {
        val pc = ((midiNote % 12) + 12) % 12
        val oct = (midiNote / 12) - 1
        val diatonicInOct = when (pc) {
            0, 1 -> 0
            2, 3 -> 1
            4 -> 2
            5, 6 -> 3
            7, 8 -> 4
            9, 10 -> 5
            else -> 6
        }
        return (oct - 4) * 7 + diatonicInOct
    }
}
