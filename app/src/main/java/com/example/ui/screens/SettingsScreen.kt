package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.HandMode
import com.example.audio.KeyboardLayout
import com.example.audio.KeyboardShortcutAction
import com.example.audio.VelocityCurve
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.components.HardwareLedButton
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
import com.example.ui.theme.SynthThemeMode

@Composable
fun SettingsScreen(
    state: SynthUiState,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val s = state.settings

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("SYSTEM SETTINGS", style = MaterialTheme.typography.headlineMedium, color = chassis.screenTitleColor)
        }

        // Audio Engine Quality & Latency
        item {
            SettingsCard("AUDIO ENGINE & LATENCY") {
                Text("Sample Rate", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(44100 to "44.1 kHz", 48000 to "48 kHz").forEach { (sr, label) ->
                        HardwareLedButton(label, s.sampleRate == sr, {
                            viewModel.updateSettings { it.copy(sampleRate = sr) }
                        }, Modifier.weight(1f), LedCyanOn)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Buffer Size (Latency)", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(128 to "ULTRA 128", 256 to "LOW 256", 512 to "SAFE 512").forEach { (buf, label) ->
                        HardwareLedButton(label, s.bufferFrames == buf, {
                            viewModel.updateSettings { it.copy(bufferFrames = buf) }
                        }, Modifier.weight(1f), LedGreenOn)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Max Polyphony", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(8, 16, 24, 32).forEach { poly ->
                        HardwareLedButton("${poly}V", s.polyphony == poly, {
                            viewModel.updateSettings { it.copy(polyphony = poly) }
                        }, Modifier.weight(1f), LedAmberOn)
                    }
                }
                Spacer(Modifier.height(6.dp))
                val ct = state.effects.fineTuneCents
                Text("Fine Tuning: ${if (ct > 0) "+" else ""}$ct cents", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                Slider(
                    value = (ct + 50) / 100f,
                    onValueChange = { v -> viewModel.setFineTuneCents(((v * 100f) - 50f).toInt()) }
                )
                ToggleRow("Mono Output Mode (Off = Stereo)", state.effects.monoOutput) {
                    viewModel.toggleMonoOutput()
                }
            }
        }

        // Keyboard Layout & Sensitivity
        item {
            SettingsCard("KEYBOARD & VELOCITY") {
                Text("Keybed Range", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KeyboardLayout.entries.forEach { kl ->
                        HardwareLedButton("${kl.keyCount}K", s.keyboardLayout == kl, {
                            viewModel.updateSettings { it.copy(keyboardLayout = kl) }
                        }, Modifier.weight(1f), LedRedOn)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Velocity Curve", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VelocityCurve.entries.forEach { vc ->
                        HardwareLedButton(vc.label, s.velocityCurve == vc, {
                            viewModel.updateSettings { it.copy(velocityCurve = vc) }
                        }, Modifier.weight(1f), LedCyanOn)
                    }
                }
                Text("Key Sensitivity: ${"%.2f".format(s.keySensitivity)}x", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                Slider(
                    value = s.keySensitivity,
                    onValueChange = { v -> viewModel.updateSettings { it.copy(keySensitivity = v) } },
                    valueRange = 0.5f..1.8f
                )
                Text("Hand Focus Mode", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HandMode.entries.forEach { hm ->
                        HardwareLedButton(hm.shortLabel, s.handMode == hm, {
                            viewModel.updateSettings { it.copy(handMode = hm) }
                        }, Modifier.weight(1f), LedAmberOn)
                    }
                }
                ToggleRow("Show Key Note Labels", s.showKeyLabels) { on ->
                    viewModel.updateSettings { it.copy(showKeyLabels = on) }
                }
                ToggleRow("Haptic Touch Feedback", s.hapticFeedback) { on ->
                    viewModel.updateSettings { it.copy(hapticFeedback = on) }
                }
                ToggleRow("Keep Audio Alive in Background", s.backgroundAudio) { on ->
                    viewModel.updateSettings { it.copy(backgroundAudio = on) }
                }
            }
        }

        // Theme Selection
        item {
            SettingsCard("HARDWARE CHASSIS THEME") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SynthThemeMode.entries.forEach { tm ->
                        HardwareLedButton(tm.displayName.substringBefore(" "), s.themeMode == tm, {
                            viewModel.updateSettings { it.copy(themeMode = tm) }
                        }, Modifier.weight(1f), LedAmberOn, "theme_${tm.name.lowercase()}")
                    }
                }
            }
        }

        // Assignable Keyboard Shortcut Slots (F1-F4)
        item {
            SettingsCard("HARDWARE SHORTCUTS (F1 – F4)") {
                Text("Tap any slot to cycle assigned workstation action:", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    s.shortcutSlots.forEachIndexed { idx, action ->
                        HardwareLedButton(
                            label = "F${idx + 1}:${action.shortLabel}",
                            active = true,
                            onClick = {
                                val all = KeyboardShortcutAction.entries
                                val next = all[(all.indexOf(action) + 1) % all.size]
                                viewModel.assignShortcut(idx, next)
                            },
                            modifier = Modifier.weight(1f),
                            ledColor = LedGreenOn
                        )
                    }
                }
            }
        }

        // Accessibility & Ergonomics
        item {
            SettingsCard("ACCESSIBILITY & CONNECTIVITY") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Audio Output Route", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                        Text(state.audioOutputRoute, fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, color = LedCyanOn)
                    }
                    OutlinedButton(onClick = viewModel::refreshAudioOutputRoute) {
                        Text("DETECT")
                    }
                }
                ToggleRow("Automatic Project Backup", s.autoBackupEnabled) { on ->
                    viewModel.updateSettings { it.copy(autoBackupEnabled = on) }
                }
                ToggleRow("High-Contrast Stage Mode", s.highContrast) { on ->
                    viewModel.updateSettings { it.copy(highContrast = on) }
                }
                ToggleRow("Large Touch Controls", s.largeButtons) { on ->
                    viewModel.updateSettings { it.copy(largeButtons = on) }
                }
                ToggleRow("Left-Handed Rail Layout", s.leftHanded) { on ->
                    viewModel.updateSettings { it.copy(leftHanded = on) }
                }
                ToggleRow("MIDI Clock Sync Out", s.midiClockSync) { on ->
                    viewModel.updateSettings { it.copy(midiClockSync = on) }
                }
                ToggleRow("Safe Audio Mode (Extra Buffer)", s.safeMode) { on ->
                    viewModel.updateSettings {
                        it.copy(safeMode = on, bufferFrames = if (on) 512 else 256)
                    }
                }
                Text("UI Scale: ${(s.uiScale * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                Slider(
                    value = (s.uiScale - 0.85f) / 0.35f,
                    onValueChange = { v -> viewModel.updateSettings { it.copy(uiScale = (0.85f + v * 0.35f)) } }
                )
                Text("LED Animation Intensity: ${(s.animationIntensity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                Slider(
                    value = s.animationIntensity,
                    onValueChange = { v -> viewModel.updateSettings { it.copy(animationIntensity = v) } }
                )
            }
        }

        // Storage & Diagnostics
        item {
            SettingsCard("STORAGE & RESET") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Recorded Audio", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                    Text("${state.recordingsBytes / 1024} KB", fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, color = SilkScreenWhite)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Custom Samples", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                    Text("${state.samplesBytes / 1024} KB", fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, color = SilkScreenWhite)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Sound Expansion Packs", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                    Text("${state.packStorageBytes / 1024} KB", fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, color = SilkScreenWhite)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Available Device Space", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                    Text("${state.availableStorageBytes / (1024L * 1024L)} MB", fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, color = LedGreenOn)
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = viewModel::resetAllSettings,
                    colors = ButtonDefaults.buttonColors(containerColor = LedRedOn),
                    modifier = Modifier.fillMaxWidth().testTag("reset_settings_btn")
                ) {
                    Text("RESET ALL SETTINGS")
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PanelMatte)
            .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
        content()
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SilkScreenWhite)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
