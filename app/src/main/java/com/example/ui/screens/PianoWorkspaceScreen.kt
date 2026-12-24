package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.KeyboardLayout
import com.example.audio.MusicTheory
import com.example.audio.MusicalScale
import com.example.audio.PlayMode
import com.example.audio.SynthCatalog
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.components.HardwareLedButton
import com.example.ui.components.KeyboardOctaveMiniMap
import com.example.ui.components.SynthKeyboard
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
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
fun PianoWorkspaceScreen(
    state: SynthUiState,
    viewModel: SynthViewModel,
    onOpenProConsole: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    var showSettings by remember { mutableStateOf(false) }
    var scrollRequestMidi by remember { mutableIntStateOf(60) }

    val pianoTones = remember {
        listOf(
            "pno_grand", "pno_concert", "pno_studio", "pno_digital",
            "pno_warm", "pno_bright", "pno_soft", "pno_egrand",
            "pno_upright", "pno_vintage", "ep_rhodes", "ep_wurli",
            "ep_dx", "pno_harpsichord"
        ).map { SynthCatalog.findById(it) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E090A))
    ) {
        // Clean Piano Sound Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PanelMatte)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(GoldDeep)
                    .border(1.dp, GoldAccent, RoundedCornerShape(8.dp))
                    .clickable { viewModel.toggleInstrumentDropdown() }
                    .testTag("piano_all_sounds_btn")
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LibraryMusic,
                    contentDescription = "Browse all ${SynthCatalog.tones.size} sounds",
                    tint = GoldBright
                )
                Text(
                    text = "ALL ${SynthCatalog.tones.size} SOUNDS ▾",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldBright,
                    maxLines = 1
                )
            }
            pianoTones.forEach { tone ->
                val active = state.primaryTone.id == tone.id
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) CrimsonBright else Color(0xFF211A1B))
                        .border(1.dp, if (active) Color.White.copy(alpha = 0.35f) else MetalBezel, RoundedCornerShape(8.dp))
                        .clickable { viewModel.selectPrimaryTone(tone, preview = true) }
                        .testTag("piano_tone_${tone.id}")
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tone.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = SilkScreenWhite,
                        maxLines = 1
                    )
                }
            }
        }

        // Focused Piano Performance Bar (Octave, Sustain, Size, Keybed Settings)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF171112))
                .border(0.5.dp, MetalBezel)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = { viewModel.shiftOctave(-1) }, modifier = Modifier.testTag("piano_oct_down")) {
                Icon(Icons.Default.Remove, contentDescription = "Octave down", tint = SilkScreenWhite)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("OCT ${if (state.octaveShift >= 0) "+" else ""}${state.octaveShift}", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = chassis.lcdText)
                Text(state.detectedChord, fontFamily = ShareTechMonoFontFamily, fontSize = 9.sp, color = LedAmberOn)
            }
            IconButton(onClick = { viewModel.shiftOctave(1) }, modifier = Modifier.testTag("piano_oct_up")) {
                Icon(Icons.Default.Add, contentDescription = "Octave up", tint = SilkScreenWhite)
            }

            HardwareLedButton(
                label = "SUSTAIN",
                active = state.sustainOn,
                onClick = viewModel::toggleSustain,
                ledColor = LedGreenOn,
                modifier = Modifier.width(74.dp),
                testTag = "piano_sustain_btn"
            )
            HardwareLedButton(
                label = "CLICK",
                active = state.metronomeOn,
                onClick = viewModel::toggleMetronome,
                ledColor = LedAmberOn,
                modifier = Modifier.width(60.dp)
            )
            HardwareLedButton(
                label = state.settings.keyboardLayout.label.uppercase(),
                active = false,
                onClick = {
                    val layouts = KeyboardLayout.entries
                    val next = layouts[(layouts.indexOf(state.settings.keyboardLayout) + 1) % layouts.size]
                    viewModel.updateSettings { it.copy(keyboardLayout = next) }
                },
                ledColor = LedCyanOn,
                modifier = Modifier.width(68.dp),
                testTag = "piano_layout_cycle"
            )
            IconButton(onClick = { showSettings = true }, modifier = Modifier.testTag("piano_settings_btn")) {
                Icon(Icons.Default.Settings, contentDescription = "Piano Settings", tint = chassis.lcdText)
            }
            IconButton(onClick = onOpenProConsole, modifier = Modifier.testTag("piano_pro_console_btn")) {
                Icon(Icons.Default.DashboardCustomize, contentDescription = "Open Pro Synth Console", tint = LedAmberOn)
            }
        }

        // Compact Scroll Mini-Map + Size slider
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF120C0D))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KeyboardOctaveMiniMap(
                layout = state.settings.keyboardLayout,
                activeNotes = state.activeNotes,
                onSelectCenterMidi = { scrollRequestMidi = it },
                modifier = Modifier.weight(1f).height(26.dp)
            )
            Text("SIZE", fontFamily = ShareTechMonoFontFamily, fontSize = 9.sp, color = SilkScreenDim)
            Slider(
                value = state.keyWidthScale,
                onValueChange = viewModel::setKeyWidthScale,
                valueRange = 0.72f..1.55f,
                modifier = Modifier.width(96.dp).testTag("piano_size_slider")
            )
        }

        // Dominant Realistic Multi-Touch Piano Keybed
        SynthKeyboard(
            layout = state.settings.keyboardLayout,
            activeNotes = state.activeNotes,
            playMode = state.playMode,
            splitNote = state.splitNote,
            scaleLock = state.scaleLock,
            scaleRootPc = state.scaleRootPc,
            guideNotes = state.highlightedGuideNotes,
            keyWidthScale = state.keyWidthScale,
            visibleKeysTarget = state.visibleKeysTarget,
            showLabels = state.settings.showKeyLabels,
            hapticEnabled = state.settings.hapticFeedback,
            scrollRequestKey = scrollRequestMidi,
            onNoteDown = { midi, vel -> viewModel.onKeyPressed(midi, vel) },
            onNoteUp = { midi -> viewModel.onKeyReleased(midi) },
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Piano Settings") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Keyboard Size (Keys)", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        KeyboardLayout.entries.forEach { layout ->
                            HardwareLedButton(
                                label = "${layout.keyCount}",
                                active = state.settings.keyboardLayout == layout,
                                onClick = { viewModel.updateSettings { it.copy(keyboardLayout = layout) } },
                                ledColor = LedCyanOn,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text("Play Mode", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        PlayMode.entries.forEach { mode ->
                            HardwareLedButton(
                                label = mode.label.uppercase(),
                                active = state.playMode == mode,
                                onClick = { viewModel.setPlayMode(mode) },
                                ledColor = LedAmberOn,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Transpose: ${if (state.transpose >= 0) "+" else ""}${state.transpose} st")
                        Row {
                            IconButton(onClick = { viewModel.setTranspose(-1) }) {
                                Icon(Icons.Default.Remove, contentDescription = "Transpose down")
                            }
                            IconButton(onClick = { viewModel.setTranspose(1) }) {
                                Icon(Icons.Default.Add, contentDescription = "Transpose up")
                            }
                        }
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val ct = state.effects.fineTuneCents
                            Text("Fine Tuning: ${if (ct > 0) "+" else ""}$ct cents", style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { viewModel.setFineTuneCents(0) }) { Text("0 ct") }
                        }
                        Slider(
                            value = (state.effects.fineTuneCents + 50) / 100f,
                            onValueChange = { v -> viewModel.setFineTuneCents(((v * 100f) - 50f).toInt()) }
                        )
                    }

                    Column {
                        Text("Key Sensitivity: ${(state.settings.keySensitivity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = state.settings.keySensitivity,
                            onValueChange = { v -> viewModel.updateSettings { it.copy(keySensitivity = v) } },
                            valueRange = 0.5f..1.5f
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mono Output Mode")
                        Switch(
                            checked = state.effects.monoOutput,
                            onCheckedChange = { viewModel.toggleMonoOutput() }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Key Labels")
                        Switch(
                            checked = state.settings.showKeyLabels,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(showKeyLabels = v) } }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Haptic Touch Feedback")
                        Switch(
                            checked = state.settings.hapticFeedback,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(hapticFeedback = v) } }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            showSettings = false
                            onOpenProConsole()
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Open Full Synth Console & Wheels")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showSettings = false }) { Text("DONE") }
            }
        )
    }
}
