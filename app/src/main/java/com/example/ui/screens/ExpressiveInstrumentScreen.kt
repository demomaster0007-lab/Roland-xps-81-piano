package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.MusicalScale
import com.example.audio.SynthCatalog
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.components.HardwareLedButton
import com.example.ui.components.SynthKeyboard
import com.example.ui.theme.LedAmberOn
import com.example.ui.theme.LedCyanOn
import com.example.ui.theme.LedGreenOn
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.MetalBezel
import com.example.ui.theme.PanelMatte
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenDim
import com.example.ui.theme.SilkScreenWhite

@Composable
fun ExpressiveInstrumentScreen(
    isStrings: Boolean,
    state: SynthUiState,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val toneIds = remember(isStrings) {
        if (isStrings) {
            listOf("str_violin", "str_viola", "str_cello", "str_contra", "str_ensemble", "str_cinema", "str_solo", "str_pizz", "ind_strings", "str_grand", "str_slow", "il_sarangi")
        } else {
            listOf("ind_bansuri", "oth_flute", "bw_panflute", "bw_piccolo", "oth_sax", "bw_altosax", "oth_clarinet", "bw_oboe", "ind_shehnai", "oth_trumpet", "oth_trombone", "oth_brass")
        }
    }
    val tones = remember(toneIds) { toneIds.map { SynthCatalog.findById(it) } }
    var exprLevel by remember { mutableFloatStateOf(0.75f) }
    var lastStatus by remember { mutableStateOf(if (isStrings) "Drag ribbon to swell bow expression" else "Drag ribbon to shape breath & vibrato") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Instrument Tone Bank
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (isStrings) "VIOLIN, CELLO & STRINGS" else "FLUTE, SAX, REED & BRASS",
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
                        ledColor = if (isStrings) LedAmberOn else LedCyanOn,
                        modifier = Modifier.width(126.dp),
                        testTag = "expr_tone_${tone.id}"
                    )
                }
            }
        }

        // Expressive Bow / Breath Ribbon Controller
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.horizontalGradient(
                        if (isStrings) listOf(Color(0xFF3E1C16), Color(0xFF7D331E), Color(0xFFD17A34))
                        else listOf(Color(0xFF0C2A36), Color(0xFF135870), Color(0xFF39A9C9))
                    )
                )
                .border(1.dp, if (isStrings) LedAmberOn else LedCyanOn, RoundedCornerShape(10.dp))
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        val norm = (pos.x / size.width).coerceIn(0f, 1f)
                        exprLevel = norm
                        viewModel.setAftertouch(norm)
                        viewModel.setModWheel((norm * 0.8f).coerceIn(0f, 1f))
                        lastStatus = "${if (isStrings) "Bow Expression" else "Breath"}: ${(norm * 100).toInt()}%"
                    }
                }
                .testTag("expression_ribbon")
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column {
                Text(
                    text = if (isStrings) "BOW EXPRESSION & VIBRATO STRIP" else "BREATH PRESSURE & VIBRATO STRIP",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(lastStatus, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
            }
            Text(
                text = "${(exprLevel * 100).toInt()}%",
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }

        // Scale Filter & Octave Strip
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                MusicalScale.CHROMATIC,
                MusicalScale.MAJOR,
                MusicalScale.MINOR,
                MusicalScale.PENTATONIC_MAJ,
                MusicalScale.RAGA_YAMAN
            ).forEach { scale ->
                HardwareLedButton(
                    label = scale.label.uppercase(),
                    active = state.scaleLock == scale,
                    onClick = { viewModel.setScaleLock(scale) },
                    ledColor = LedGreenOn,
                    modifier = Modifier.width(88.dp)
                )
            }
            IconButton(onClick = { viewModel.shiftOctave(-1) }) {
                Icon(Icons.Default.Remove, contentDescription = "Octave down", tint = chassis.screenTitleColor)
            }
            Text("O${if (state.octaveShift >= 0) "+" else ""}${state.octaveShift}", fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, color = chassis.screenTitleColor)
            IconButton(onClick = { viewModel.shiftOctave(1) }) {
                Icon(Icons.Default.Add, contentDescription = "Octave up", tint = chassis.screenTitleColor)
            }
        }

        // Playable Multi-Touch Keybed
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.5.dp, MetalBezel, RoundedCornerShape(10.dp))
        ) {
            SynthKeyboard(
                layout = state.settings.keyboardLayout,
                activeNotes = state.activeNotes,
                playMode = state.playMode,
                splitNote = state.splitNote,
                scaleLock = state.scaleLock,
                scaleRootPc = state.scaleRootPc,
                guideNotes = state.highlightedGuideNotes,
                keyWidthScale = state.keyWidthScale,
                visibleKeysTarget = if (state.visibleKeysTarget > 0) state.visibleKeysTarget else 24,
                showLabels = state.settings.showKeyLabels,
                hapticEnabled = state.settings.hapticFeedback,
                scrollRequestKey = 60,
                onNoteDown = viewModel::onKeyPressed,
                onNoteUp = viewModel::onKeyReleased,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Articulation & Space Controls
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
                text = if (isStrings) "BOW & HALL CONTROLS" else "BREATH & AMBIENCE",
                style = MaterialTheme.typography.labelLarge,
                color = SilkScreenDim
            )
            ExprSliderRow("Attack", (state.effects.attackOffset + 0.2f).coerceIn(0f, 1f)) { v ->
                viewModel.updateEffects { it.copy(attackOffset = v - 0.2f) }
            }
            ExprSliderRow("Release", (state.effects.releaseOffset + 0.2f).coerceIn(0f, 1f)) { v ->
                viewModel.updateEffects { it.copy(releaseOffset = v - 0.2f) }
            }
            ExprSliderRow("Vibrato", state.modWheel) { v -> viewModel.setModWheel(v) }
            ExprSliderRow("Reverb", state.effects.reverbLevel) { v ->
                viewModel.updateEffects { it.copy(reverbLevel = v) }
            }
        }
    }
}

@Composable
private fun ExprSliderRow(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SilkScreenDim, modifier = Modifier.width(68.dp))
        Slider(value = value.coerceIn(0f, 1f), onValueChange = onValueChange, modifier = Modifier.weight(1f))
        Text("${(value * 100).toInt()}%", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = SilkScreenWhite, modifier = Modifier.width(36.dp))
    }
}
