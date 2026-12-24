package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.MusicTheory
import com.example.audio.SynthCatalog
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.components.HardwareLedButton
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.LedAmberOn
import com.example.ui.theme.LedCyanOn
import com.example.ui.theme.LedGreenOn
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.MetalBezel
import com.example.ui.theme.PanelMatte
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenDim
import com.example.ui.theme.SilkScreenWhite

private data class GuitarChordShape(
    val name: String,
    val offsets: List<Int> // 6 strings from low E to high e; -1 = muted
)

private val GuitarChords = listOf(
    GuitarChordShape("C", listOf(-1, 3, 2, 0, 1, 0)),
    GuitarChordShape("G", listOf(3, 2, 0, 0, 0, 3)),
    GuitarChordShape("D", listOf(-1, -1, 0, 2, 3, 2)),
    GuitarChordShape("Em", listOf(0, 2, 2, 0, 0, 0)),
    GuitarChordShape("Am", listOf(-1, 0, 2, 2, 1, 0)),
    GuitarChordShape("F", listOf(1, 3, 3, 2, 1, 1)),
    GuitarChordShape("A", listOf(-1, 0, 2, 2, 2, 0)),
    GuitarChordShape("E", listOf(0, 2, 2, 1, 0, 0)),
    GuitarChordShape("Dm", listOf(-1, -1, 0, 2, 3, 1)),
    GuitarChordShape("Bm", listOf(-1, 2, 4, 4, 3, 2)),
    GuitarChordShape("G7", listOf(3, 2, 0, 0, 0, 1)),
    GuitarChordShape("Cmaj7", listOf(-1, 3, 2, 0, 0, 0))
)

@Composable
fun StringFretboardScreen(
    isBass: Boolean,
    state: SynthUiState,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val view = LocalView.current

    val toneIds = if (isBass) {
        listOf("oth_bass", "syn_bass", "str_contra")
    } else {
        listOf("oth_aguitar", "oth_nguitar", "gtr_steel", "gtr_clean", "gtr_rock", "oth_eguitar", "gtr_mandolin", "gtr_harp")
    }
    val tones = remember(isBass) { toneIds.map { SynthCatalog.findById(it) } }
    val openStrings = remember(isBass) {
        if (isBass) listOf(28, 33, 38, 43) // E1 A1 D2 G2
        else listOf(40, 45, 50, 55, 59, 64) // E2 A2 D3 G3 B3 E4
    }
    val stringLabels = remember(isBass) {
        if (isBass) listOf("E", "A", "D", "G") else listOf("E", "A", "D", "G", "B", "e")
    }

    var capoFret by remember { mutableIntStateOf(0) }
    var strumMode by remember { mutableStateOf(false) }
    var selectedChordIdx by remember { mutableIntStateOf(0) }
    var lastPluckedLabel by remember { mutableStateOf(if (isBass) "Tap any string fret to play" else "Tap frets or switch to Strum mode") }
    var activeCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val selectedChord = GuitarChords[selectedChordIdx]
    val chordMidiNotes = remember(selectedChord, capoFret) {
        selectedChord.offsets.mapIndexedNotNull { sIdx, fret ->
            if (fret < 0) null else (openStrings[sIdx] + fret + capoFret).coerceIn(28, 96)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tone Selector Strip
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (isBass) "BASS GUITAR VOICE" else "GUITAR VOICE",
                style = MaterialTheme.typography.labelLarge,
                color = chassis.screenSubTextColor
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tones.forEach { tone ->
                    HardwareLedButton(
                        label = tone.name.uppercase(),
                        active = state.primaryTone.id == tone.id,
                        onClick = { viewModel.selectPrimaryTone(tone, preview = true) },
                        ledColor = if (isBass) LedCyanOn else LedAmberOn,
                        modifier = Modifier.width(126.dp),
                        testTag = "fret_tone_${tone.id}"
                    )
                }
            }
        }

        // Mode & Capo / Octave Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(PanelMatte)
                .border(1.dp, MetalBezel, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lastPluckedLabel,
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 11.sp,
                    color = chassis.lcdText,
                    maxLines = 1
                )
                Text(
                    text = if (isBass) "4-STRING · OCT ${if (state.octaveShift >= 0) "+" else ""}${state.octaveShift}"
                    else "6-STRING · CAPO $capoFret",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 9.sp,
                    color = SilkScreenDim
                )
            }
            if (!isBass) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    HardwareLedButton(
                        label = "FRETS",
                        active = !strumMode,
                        onClick = { strumMode = false },
                        ledColor = LedCyanOn,
                        modifier = Modifier.width(64.dp),
                        testTag = "guitar_mode_frets"
                    )
                    HardwareLedButton(
                        label = "STRUM",
                        active = strumMode,
                        onClick = { strumMode = true },
                        ledColor = LedGreenOn,
                        modifier = Modifier.width(64.dp),
                        testTag = "guitar_mode_strum"
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.shiftOctave(-1) }) {
                        Icon(Icons.Default.Remove, contentDescription = "Octave down", tint = SilkScreenWhite)
                    }
                    Text("OCT", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = SilkScreenDim)
                    IconButton(onClick = { viewModel.shiftOctave(1) }) {
                        Icon(Icons.Default.Add, contentDescription = "Octave up", tint = SilkScreenWhite)
                    }
                }
            }
        }

        if (!isBass && strumMode) {
            // Guitar Chord Buttons
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SELECT CHORD (${selectedChord.name})", style = MaterialTheme.typography.labelLarge, color = chassis.screenSubTextColor)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("CAPO", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = chassis.screenSubTextColor)
                        IconButton(onClick = { capoFret = (capoFret - 1).coerceAtLeast(0) }) {
                            Icon(Icons.Default.Remove, contentDescription = "Capo down", tint = chassis.screenTitleColor)
                        }
                        Text("$capoFret", fontFamily = ShareTechMonoFontFamily, fontSize = 12.sp, color = chassis.screenTitleColor)
                        IconButton(onClick = { capoFret = (capoFret + 1).coerceAtMost(7) }) {
                            Icon(Icons.Default.Add, contentDescription = "Capo up", tint = chassis.screenTitleColor)
                        }
                    }
                }
                GuitarChords.chunked(4).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { chord ->
                            val idx = GuitarChords.indexOf(chord)
                            val active = idx == selectedChordIdx
                            HardwareLedButton(
                                label = chord.name,
                                active = active,
                                onClick = {
                                    selectedChordIdx = idx
                                    val notes = chord.offsets.mapIndexedNotNull { s, f ->
                                        if (f < 0) null else (openStrings[s] + f + capoFret).coerceIn(28, 96)
                                    }
                                    lastPluckedLabel = "Chord ${chord.name}: ${notes.joinToString(" ") { MusicTheory.noteName(it) }}"
                                    viewModel.strumChord(notes, upward = false)
                                },
                                ledColor = LedAmberOn,
                                modifier = Modifier.weight(1f),
                                testTag = "guitar_chord_${chord.name}"
                            )
                        }
                    }
                }
            }

            // Interactive Strum Area
            var lastStrumString by remember { mutableIntStateOf(-1) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF3E2414), Color(0xFF23130B), Color(0xFF1A0E08))
                        )
                    )
                    .border(1.5.dp, LedAmberOn.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .pointerInput(chordMidiNotes) {
                        detectVerticalDragGestures(
                            onDragStart = { lastStrumString = -1 },
                            onDragEnd = { lastStrumString = -1 }
                        ) { change, _ ->
                            val count = chordMidiNotes.size.coerceAtLeast(1)
                            val idx = ((change.position.y / size.height) * count).toInt().coerceIn(0, count - 1)
                            if (idx != lastStrumString) {
                                lastStrumString = idx
                                val note = chordMidiNotes[idx]
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                viewModel.onKeyPressed(note, 0.86f)
                                lastPluckedLabel = "Strum ${selectedChord.name} · ${MusicTheory.noteName(note)}"
                            }
                        }
                    }
                    .testTag("guitar_strum_zone")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val count = 6
                    for (i in 0 until count) {
                        val y = size.height * (i + 0.5f) / count
                        val stroke = (5.2f - i * 0.65f).dp.toPx()
                        drawLine(
                            color = Color(0xFFD6B58B).copy(alpha = 0.82f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = stroke
                        )
                    }
                }
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, tint = LedAmberOn.copy(alpha = 0.7f))
                    Text(
                        text = "SWIPE VERTICALLY TO STRUM ${selectedChord.name}",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SilkScreenWhite
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        lastPluckedLabel = "Down Strum ${selectedChord.name}"
                        viewModel.strumChord(chordMidiNotes, upward = false)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonBright),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("DOWN STRUM ↓")
                }
                Button(
                    onClick = {
                        lastPluckedLabel = "Up Strum ${selectedChord.name}"
                        viewModel.strumChord(chordMidiNotes, upward = true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LedAmberOn),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("UP STRUM ↑", color = Color.Black)
                }
            }
        } else {
            // Realistic Scrollable Multi-Fret Interactive Fretboard (Frets 0..10)
            val frets = 0..10
            val fretColors = listOf(Color(0xFF3E2618), Color(0xFF2E1B11))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF24150D))
                    .border(1.5.dp, Color(0xFF8C6239), RoundedCornerShape(12.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Fret numbers header
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Spacer(Modifier.width(34.dp))
                    frets.forEach { fret ->
                        Box(
                            modifier = Modifier.width(62.dp).height(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (fret == 0) "OPEN" else "$fret",
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 9.sp,
                                color = if (fret in listOf(3, 5, 7, 9)) LedAmberOn else SilkScreenDim
                            )
                        }
                    }
                }
                // Strings top-to-bottom (high string on top for intuitive playing)
                openStrings.indices.reversed().forEach { sIdx ->
                    val baseMidi = openStrings[sIdx] + capoFret
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height(48.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(PanelMatte),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringLabels[sIdx],
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isBass) LedCyanOn else LedAmberOn
                            )
                        }
                        frets.forEach { fret ->
                            val midi = (baseMidi + fret).coerceIn(21, 108)
                            val isHit = activeCell == (sIdx to fret)
                            val thickDp = if (isBass) (6.0f - sIdx * 1.1f).dp else (3.8f - sIdx * 0.45f).dp
                            Box(
                                modifier = Modifier
                                    .width(62.dp)
                                    .height(48.dp)
                                    .background(if (fret == 0) Color(0xFF1A100B) else fretColors[fret % 2])
                                    .border(
                                        width = if (fret == 0) 2.dp else 0.8.dp,
                                        color = if (fret == 0) Color(0xFFD9C7A7) else Color(0xFF8E7B68).copy(alpha = 0.7f)
                                    )
                                    .clickable {
                                        activeCell = sIdx to fret
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        val noteLabel = MusicTheory.noteName(midi)
                                        lastPluckedLabel = "${stringLabels[sIdx]} String · Fret $fret ($noteLabel)"
                                        viewModel.previewNote(midi + state.octaveShift * 12)
                                    }
                                    .testTag("fret_${sIdx}_$fret"),
                                contentAlignment = Alignment.Center
                            ) {
                                // Metallic wound string visual
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(thickDp)
                                        .background(
                                            if (isHit) LedGreenOn
                                            else if (isBass) Color(0xFFBDC5CC)
                                            else Color(0xFFE0C398)
                                        )
                                )
                                // Fret inlay dot indicator
                                if (sIdx == openStrings.size / 2 && fret in listOf(3, 5, 7, 9)) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 2.dp)
                                            .width(6.dp)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color.White.copy(alpha = 0.45f))
                                    )
                                }
                                if (isHit || fret == 0) {
                                    Text(
                                        text = MusicTheory.noteName(midi),
                                        fontFamily = ShareTechMonoFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isHit) Color.Black else SilkScreenWhite,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (isHit) LedGreenOn else Color.Black.copy(alpha = 0.5f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Shared Tone Controls Card (Reverb, Brightness, Volume)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(PanelMatte)
                .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (isBass) "BASS TONE & PUNCH" else "GUITAR TONE & SPACE",
                style = MaterialTheme.typography.labelLarge,
                color = SilkScreenDim
            )
            FretParamSlider("Volume", state.effects.masterVolume) { v ->
                viewModel.updateEffects { it.copy(masterVolume = v) }
            }
            FretParamSlider("Brightness", state.effects.cutoff) { v ->
                viewModel.updateEffects { it.copy(cutoff = v) }
            }
            FretParamSlider("Reverb", state.effects.reverbLevel) { v ->
                viewModel.updateEffects { it.copy(reverbLevel = v) }
            }
            FretParamSlider("Drive", state.effects.distortion) { v ->
                viewModel.updateEffects { it.copy(distortion = v) }
            }
        }
    }
}

@Composable
private fun FretParamSlider(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SilkScreenDim, modifier = Modifier.width(74.dp))
        Slider(value = value.coerceIn(0f, 1f), onValueChange = onValueChange, modifier = Modifier.weight(1f))
        Text("${(value * 100).toInt()}%", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = SilkScreenWhite, modifier = Modifier.width(36.dp))
    }
}
