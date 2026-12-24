package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Switch
import com.example.audio.DelayMode
import com.example.audio.EffectsConfig
import com.example.audio.FilterMode
import com.example.audio.PresetCategory
import com.example.audio.ReverbType
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.components.HardwareLedButton
import com.example.ui.components.SynthRotaryKnob
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.LedAmberOn
import com.example.ui.theme.LedCyanOn
import com.example.ui.theme.LedGreenOn
import com.example.ui.theme.LedRedOn
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.MetalBezel
import com.example.ui.theme.PanelMatte
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenDim
import com.example.ui.theme.SilkScreenWhite

@Composable
fun SoundEditorScreen(
    state: SynthUiState,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val fx = state.effects
    val chassis = LocalSynthChassis.current
    var showSaveDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("SOUND & FX EDITOR", style = MaterialTheme.typography.headlineMedium, color = chassis.screenTitleColor)
                    Text(
                        "${state.primaryTone.name} · ${state.primaryTone.arch.name.replace('_', ' ')}",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 10.sp,
                        color = chassis.screenSubTextColor
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { viewModel.previewNote(60) }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Text("TEST")
                    }
                    Button(
                        onClick = { showSaveDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonBright),
                        modifier = Modifier.testTag("save_preset_btn")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("SAVE")
                    }
                }
            }
        }

        // ADSR Interactive Envelope Visualizer + Knobs
        item {
            EditorPanelCard(title = "ADSR ENVELOPE") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(chassis.lcdBg)
                        .border(1.dp, MetalBezel, RoundedCornerShape(6.dp))
                        .padding(8.dp)
                ) {
                    val atk = (state.primaryTone.attack + fx.attackOffset).coerceIn(0.01f, 2f)
                    val dec = (state.primaryTone.decay + fx.decayOffset).coerceIn(0.05f, 2.5f)
                    val sus = fx.sustainLevel.coerceIn(0f, 1f)
                    val rel = (state.primaryTone.release + fx.releaseOffset).coerceIn(0.05f, 2.5f)

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val p0 = Offset(0f, h)
                        val p1 = Offset(w * (0.04f + atk * 0.14f).coerceAtMost(0.32f), 4f)
                        val p2 = Offset(p1.x + w * (0.06f + dec * 0.10f).coerceAtMost(0.28f), h * (1f - sus))
                        val p3 = Offset(w * 0.72f, h * (1f - sus))
                        val p4 = Offset((p3.x + w * (0.05f + rel * 0.11f)).coerceAtMost(w), h)

                        val path = Path().apply {
                            moveTo(p0.x, p0.y)
                            lineTo(p1.x, p1.y)
                            lineTo(p2.x, p2.y)
                            lineTo(p3.x, p3.y)
                            lineTo(p4.x, p4.y)
                        }
                        drawPath(path, color = chassis.lcdText, style = Stroke(width = 3.dp.toPx()))
                        drawCircle(LedAmberOn, 4.dp.toPx(), p1)
                        drawCircle(LedAmberOn, 4.dp.toPx(), p2)
                        drawCircle(LedGreenOn, 4.dp.toPx(), p3)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SynthRotaryKnob("ATK", ((fx.attackOffset + 0.3f) / 1.8f).coerceIn(0f, 1f), { v ->
                        viewModel.updateEffects { it.copy(attackOffset = v * 1.8f - 0.3f) }
                    }, accentColor = LedAmberOn)
                    SynthRotaryKnob("DEC", ((fx.decayOffset + 0.3f) / 1.8f).coerceIn(0f, 1f), { v ->
                        viewModel.updateEffects { it.copy(decayOffset = v * 1.8f - 0.3f) }
                    }, accentColor = LedAmberOn)
                    SynthRotaryKnob("SUS", fx.sustainLevel, { v ->
                        viewModel.updateEffects { it.copy(sustainLevel = v) }
                    }, accentColor = LedGreenOn)
                    SynthRotaryKnob("REL", ((fx.releaseOffset + 0.25f) / 2.25f).coerceIn(0f, 1f), { v ->
                        viewModel.updateEffects { it.copy(releaseOffset = v * 2.25f - 0.25f) }
                    }, accentColor = LedCyanOn)
                }
            }
        }

        // Filter & Drive Panel
        item {
            EditorPanelCard(title = "FILTER & EXPRESSION") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterMode.entries.forEach { mode ->
                        HardwareLedButton(
                            label = mode.label,
                            active = fx.filterMode == mode,
                            onClick = { viewModel.updateEffects { it.copy(filterMode = mode) } },
                            ledColor = LedCyanOn,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SynthRotaryKnob("CUTOFF", fx.cutoff, { v -> viewModel.updateEffects { it.copy(cutoff = v) } }, accentColor = LedCyanOn)
                    SynthRotaryKnob("RESO", fx.resonance, { v -> viewModel.updateEffects { it.copy(resonance = v * 0.9f) } }, accentColor = LedCyanOn)
                    SynthRotaryKnob("DRIVE", fx.distortion, { v -> viewModel.updateEffects { it.copy(distortion = v) } }, accentColor = LedRedOn)
                    SynthRotaryKnob("EXPR", fx.expression, { v -> viewModel.updateEffects { it.copy(expression = v) } }, accentColor = LedAmberOn)
                }
            }
        }

        // Space & Time FX (Reverb, Chorus, Delay/Echo)
        item {
            EditorPanelCard(title = "REVERB · CHORUS · DELAY") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReverbType.entries.forEach { rt ->
                        HardwareLedButton(
                            label = rt.label,
                            active = fx.reverbType == rt,
                            onClick = { viewModel.updateEffects { it.copy(reverbType = rt) } },
                            ledColor = LedGreenOn,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SynthRotaryKnob("REVERB", fx.reverbLevel, { v -> viewModel.updateEffects { it.copy(reverbLevel = v) } }, accentColor = LedGreenOn)
                    SynthRotaryKnob("CHORUS", fx.chorusLevel, { v -> viewModel.updateEffects { it.copy(chorusLevel = v) } }, accentColor = LedCyanOn)
                    SynthRotaryKnob("DELAY", fx.delayLevel, { v -> viewModel.updateEffects { it.copy(delayLevel = v) } }, accentColor = LedAmberOn)
                    SynthRotaryKnob("FDBK", fx.delayFeedback, { v -> viewModel.updateEffects { it.copy(delayFeedback = v * 0.82f) } }, accentColor = LedAmberOn)
                }
                FxSliderRow("Delay Time", "${fx.delayTimeMs.toInt()} ms", (fx.delayTimeMs - 60f) / 740f) { v ->
                    viewModel.updateEffects { it.copy(delayTimeMs = 60f + v * 740f) }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DelayMode.entries.forEach { dm ->
                        HardwareLedButton(
                            label = dm.label,
                            active = fx.delayMode == dm,
                            onClick = { viewModel.updateEffects { it.copy(delayMode = dm) } },
                            ledColor = LedAmberOn,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Studio Rack FX Presets & Character Processors
        item {
            EditorPanelCard(title = "STUDIO FX RACK & CHARACTER") {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Dry Studio", "Lush Hall", "Lo-Fi Tape", "Arena Lead", "Funk Wah").forEach { name ->
                        OutlinedButton(onClick = { viewModel.applyFxPreset(name) }) {
                            Text(name, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SynthRotaryKnob("CAB SIM", fx.cabinetSim, { v -> viewModel.updateEffects { it.copy(cabinetSim = v) } }, accentColor = LedAmberOn)
                    SynthRotaryKnob("AUTO-WAH", fx.autoWah, { v -> viewModel.updateEffects { it.copy(autoWah = v) } }, accentColor = LedCyanOn)
                    SynthRotaryKnob("CRUSHER", fx.bitCrusher, { v -> viewModel.updateEffects { it.copy(bitCrusher = v) } }, accentColor = LedRedOn)
                    SynthRotaryKnob("LO-FI", fx.lofiWear, { v -> viewModel.updateEffects { it.copy(lofiWear = v) } }, accentColor = LedAmberOn)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SynthRotaryKnob("EXCITER", fx.exciter, { v -> viewModel.updateEffects { it.copy(exciter = v) } }, accentColor = LedGreenOn)
                    SynthRotaryKnob("PUNCH", fx.transientPunch, { v -> viewModel.updateEffects { it.copy(transientPunch = v) } }, accentColor = LedRedOn)
                    SynthRotaryKnob("GATE", fx.noiseGate, { v -> viewModel.updateEffects { it.copy(noiseGate = v) } }, accentColor = LedCyanOn)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Brickwall Master Limiter", style = MaterialTheme.typography.bodyMedium, color = SilkScreenWhite)
                    Switch(checked = fx.limiterOn, onCheckedChange = { on -> viewModel.updateEffects { it.copy(limiterOn = on) } })
                }
            }
        }

        // Modulation FX (Flanger, Phaser, Vibrato, Tremolo)
        item {
            EditorPanelCard(title = "MODULATION & PITCH SHIFT") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SynthRotaryKnob("FLANGER", fx.flangerLevel, { v -> viewModel.updateEffects { it.copy(flangerLevel = v) } }, accentColor = LedCyanOn)
                    SynthRotaryKnob("PHASER", fx.phaserLevel, { v -> viewModel.updateEffects { it.copy(phaserLevel = v) } }, accentColor = LedCyanOn)
                    SynthRotaryKnob("VIBRATO", fx.vibratoDepth, { v -> viewModel.updateEffects { it.copy(vibratoDepth = v) } }, accentColor = LedAmberOn)
                    SynthRotaryKnob("TREMOLO", fx.tremoloDepth, { v -> viewModel.updateEffects { it.copy(tremoloDepth = v) } }, accentColor = LedRedOn)
                }
                FxSliderRow("Pitch Shifter", "${if (fx.pitchShiftSemis >= 0) "+" else ""}${fx.pitchShiftSemis} st", (fx.pitchShiftSemis + 12) / 24f) { v ->
                    viewModel.updateEffects { it.copy(pitchShiftSemis = ((v * 24f) - 12f).toInt()) }
                }
                FxSliderRow("Fine Tuning", "${if (fx.fineTuneCents > 0) "+" else ""}${fx.fineTuneCents} ct", (fx.fineTuneCents + 50) / 100f) { v ->
                    viewModel.setFineTuneCents(((v * 100f) - 50f).toInt())
                }
            }
        }

        // Mastering EQ, Compressor & Stereo Width
        item {
            EditorPanelCard(title = "3-BAND EQ · COMPRESSOR · STEREO") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SynthRotaryKnob("EQ LOW", fx.eqLow, { v -> viewModel.updateEffects { it.copy(eqLow = v) } }, accentColor = LedRedOn)
                    SynthRotaryKnob("EQ MID", fx.eqMid, { v -> viewModel.updateEffects { it.copy(eqMid = v) } }, accentColor = LedAmberOn)
                    SynthRotaryKnob("EQ HIGH", fx.eqHigh, { v -> viewModel.updateEffects { it.copy(eqHigh = v) } }, accentColor = LedCyanOn)
                    SynthRotaryKnob("COMP", fx.compressor, { v -> viewModel.updateEffects { it.copy(compressor = v) } }, accentColor = LedGreenOn)
                }
                FxSliderRow("Stereo Width", "${(fx.stereoWidth * 100).toInt()}%", fx.stereoWidth) { v ->
                    viewModel.updateEffects { it.copy(stereoWidth = v) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (fx.monoOutput) "Output Mode: Mono" else "Output Mode: Stereo", style = MaterialTheme.typography.bodyMedium, color = SilkScreenWhite)
                    Switch(checked = fx.monoOutput, onCheckedChange = { viewModel.toggleMonoOutput() })
                }
                OutlinedButton(
                    onClick = { viewModel.updateEffects { EffectsConfig(masterVolume = it.masterVolume) } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("RESET EFFECTS FLAT")
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf("${state.primaryTone.name} Custom") }
        var cat by remember { mutableStateOf(PresetCategory.CUSTOM) }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Sound Preset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Preset Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Category: ${cat.label}", style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(PresetCategory.CUSTOM, PresetCategory.LIVE_PERFORMANCE, PresetCategory.BOLLYWOOD, PresetCategory.WORSHIP).forEach { c ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (cat == c) CrimsonBright else PanelMatte)
                                    .clickable { cat = c }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(c.label.take(6), fontSize = 9.sp, color = SilkScreenWhite, maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCurrentAsPreset(name, cat)
                    showSaveDialog = false
                }) { Text("SAVE") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("CANCEL") }
            }
        )
    }
}

@Composable
private fun EditorPanelCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PanelMatte)
            .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun FxSliderRow(label: String, valueText: String, value: Float, onValueChange: (Float) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SilkScreenDim, modifier = Modifier.width(84.dp))
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(thumbColor = CrimsonBright, activeTrackColor = CrimsonBright),
            modifier = Modifier.weight(1f)
        )
        Text(valueText, fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, color = SilkScreenWhite, modifier = Modifier.width(56.dp))
    }
}
