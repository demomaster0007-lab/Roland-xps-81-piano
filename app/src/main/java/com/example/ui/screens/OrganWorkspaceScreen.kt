package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SynthCatalog
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.components.HardwareLedButton
import com.example.ui.components.SynthKeyboard
import com.example.ui.components.SynthVerticalFader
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
fun OrganWorkspaceScreen(
    state: SynthUiState,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val organTones = remember {
        listOf(
            "org_hammond", "org_church", "org_pipe", "org_jazz",
            "org_rock", "org_gospel", "org_drawbar", "org_80s",
            "org_reed", "ind_harmonium", "org_accordion"
        ).map { SynthCatalog.findById(it) }
    }
    val drawbarLabels = listOf("16'", "5⅓'", "8'", "4'", "2⅔'", "2'", "1⅗'", "1⅓'", "1'")
    val drawbarValues = remember { mutableStateListOf(0.85f, 0.35f, 0.90f, 0.62f, 0.25f, 0.45f, 0.15f, 0.10f, 0.20f) }
    var rotaryFast by remember { mutableStateOf(false) }

    fun applyDrawbarToAudio() {
        val avgLow = (drawbarValues[0] + drawbarValues[1] + drawbarValues[2]) / 3f
        val avgMid = (drawbarValues[3] + drawbarValues[4] + drawbarValues[5]) / 3f
        val avgHigh = (drawbarValues[6] + drawbarValues[7] + drawbarValues[8]) / 3f
        val cutoff = (0.45f + avgHigh * 0.35f + avgMid * 0.2f).coerceIn(0.35f, 1.0f)
        viewModel.updateEffects {
            it.copy(
                eqLow = (0.35f + avgLow * 0.55f).coerceIn(0f, 1f),
                eqMid = (0.35f + avgMid * 0.55f).coerceIn(0f, 1f),
                eqHigh = (0.35f + avgHigh * 0.60f).coerceIn(0f, 1f),
                cutoff = cutoff
            )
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
        // Organ Voice Selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("ORGAN & HARMONIUM VOICES", style = MaterialTheme.typography.labelLarge, color = chassis.screenSubTextColor)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                organTones.forEach { tone ->
                    HardwareLedButton(
                        label = tone.name.uppercase(),
                        active = state.primaryTone.id == tone.id,
                        onClick = { viewModel.selectPrimaryTone(tone, preview = true) },
                        ledColor = LedAmberOn,
                        modifier = Modifier.width(126.dp),
                        testTag = "organ_tone_${tone.id}"
                    )
                }
            }
        }

        // 9-Drawbar Console
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(PanelMatte)
                .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("9-DRAWBAR TONEWHEEL CONSOLE", style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
                HardwareLedButton(
                    label = if (rotaryFast) "ROTARY: FAST" else "ROTARY: SLOW",
                    active = rotaryFast,
                    onClick = {
                        rotaryFast = !rotaryFast
                        viewModel.setModWheel(if (rotaryFast) 0.72f else 0.16f)
                        viewModel.updateEffects {
                            it.copy(
                                chorusLevel = if (rotaryFast) 0.65f else 0.22f,
                                tremoloDepth = if (rotaryFast) 0.45f else 0.10f
                            )
                        }
                    },
                    ledColor = LedCyanOn,
                    modifier = Modifier.width(116.dp),
                    testTag = "organ_rotary_toggle"
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                drawbarLabels.forEachIndexed { idx, lbl ->
                    val accent = when {
                        idx == 0 || idx == 1 -> Color(0xFFA0522D)
                        idx == 2 || idx == 3 || idx == 5 -> SilkScreenWhite
                        else -> LedAmberOn
                    }
                    SynthVerticalFader(
                        label = lbl,
                        value = drawbarValues[idx],
                        onValueChange = { v ->
                            drawbarValues[idx] = v
                            applyDrawbarToAudio()
                        },
                        height = 96.dp,
                        accentColor = accent
                    )
                }
            }
        }

        // Playable Organ Keybed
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

        // Drive & Reverb Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(PanelMatte)
                .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("DRIVE, CHORUS & HALL", style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
            OrganSliderRow("Drive", state.effects.distortion, LedRedOn) { v ->
                viewModel.updateEffects { it.copy(distortion = v) }
            }
            OrganSliderRow("Chorus", state.effects.chorusLevel, LedCyanOn) { v ->
                viewModel.updateEffects { it.copy(chorusLevel = v) }
            }
            OrganSliderRow("Reverb", state.effects.reverbLevel, LedGreenOn) { v ->
                viewModel.updateEffects { it.copy(reverbLevel = v) }
            }
        }
    }
}

@Composable
private fun OrganSliderRow(label: String, value: Float, accent: Color, onValueChange: (Float) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = accent, modifier = Modifier.width(56.dp))
        Slider(value = value.coerceIn(0f, 1f), onValueChange = onValueChange, modifier = Modifier.weight(1f))
        Text("${(value * 100).toInt()}%", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = SilkScreenWhite, modifier = Modifier.width(36.dp))
    }
}
