package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.DrumKitCatalog
import com.example.audio.PadSoundType
import com.example.data.PadPresetEntity
import com.example.ui.AppSection
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.components.HardwareLedButton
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
fun AudioPadsScreen(
    state: SynthUiState,
    padPresets: List<PadPresetEntity>,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    var selectedPadIdx by remember { mutableIntStateOf(0) }
    var editMode by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }

    val selectedPad = state.pads.getOrNull(selectedPadIdx) ?: state.pads.first()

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
                Column {
                    Text("DRUM PADS & KITS", style = MaterialTheme.typography.headlineMedium, color = chassis.screenTitleColor)
                    Text(
                        if (editMode) "TAP PAD TO EDIT · ${selectedPad.label}" else DrumKitCatalog.findById(state.activeDrumKitId).name.uppercase(),
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 10.sp,
                        color = if (editMode) LedAmberOn else chassis.screenSubTextColor
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = { editMode = !editMode }, modifier = Modifier.testTag("pad_edit_toggle")) {
                        Icon(Icons.Default.Edit, contentDescription = "Toggle pad edit mode", tint = if (editMode) LedAmberOn else chassis.screenTitleColor)
                    }
                    Button(
                        onClick = { showSaveDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonBright),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("KIT")
                    }
                }
            }
        }

        // Multiple Drum Kits Switcher
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("DRUM KITS", style = MaterialTheme.typography.labelLarge, color = chassis.screenSubTextColor)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DrumKitCatalog.allKits.forEach { kit ->
                        HardwareLedButton(
                            label = kit.name.uppercase(),
                            active = state.activeDrumKitId == kit.id,
                            onClick = { viewModel.loadDrumKit(kit.id) },
                            ledColor = LedAmberOn,
                            modifier = Modifier.width(136.dp),
                            testTag = "drum_kit_${kit.id}"
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(PanelMatte)
                        .border(1.dp, MetalBezel, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("VELOCITY", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = LedCyanOn)
                    Slider(
                        value = state.drumVelocity,
                        onValueChange = viewModel::setDrumVelocity,
                        valueRange = 0.2f..1.0f,
                        modifier = Modifier.weight(1f).testTag("drum_velocity_slider")
                    )
                    Text("${(state.drumVelocity * 100).toInt()}%", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = SilkScreenWhite)
                }
            }
        }

        // 4 x 4 Tactile Drum Pad Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.pads.chunked(4).forEach { rowPads ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPads.forEach { pad ->
                            val isActive = pad.index in state.activePadIndices
                            val isSelectedForEdit = editMode && pad.index == selectedPadIdx
                            val accent = when (pad.colorGroup) {
                                0 -> LedRedOn
                                1 -> LedCyanOn
                                2 -> LedAmberOn
                                else -> LedGreenOn
                            }
                            val bg by animateColorAsState(
                                targetValue = if (isActive) accent else Color(0xFF281F21),
                                label = "padColor"
                            )
                            val shape = RoundedCornerShape(10.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.12f)
                                    .shadow(if (isActive) 8.dp else 2.dp, shape)
                                    .clip(shape)
                                    .background(bg)
                                    .border(
                                        width = if (isSelectedForEdit || isActive) 2.dp else 1.2.dp,
                                        color = if (isSelectedForEdit) Color.White else accent.copy(alpha = 0.8f),
                                        shape = shape
                                    )
                                    .clickable {
                                        selectedPadIdx = pad.index
                                        viewModel.triggerPad(pad.index)
                                    }
                                    .testTag("audio_pad_${pad.index}")
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = "P${pad.index + 1}",
                                    fontFamily = ShareTechMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = if (isActive) Color.Black else accent,
                                    modifier = Modifier.align(Alignment.TopStart)
                                )
                                if (pad.isLoop) {
                                    Text(
                                        text = "LOOP",
                                        fontFamily = ShareTechMonoFontFamily,
                                        fontSize = 8.sp,
                                        color = if (isActive) Color.Black else LedGreenOn,
                                        modifier = Modifier.align(Alignment.TopEnd)
                                    )
                                }
                                Text(
                                    text = pad.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isActive) Color.Black else SilkScreenWhite,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Per-Pad Parameter Inspector
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(PanelMatte)
                    .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("PAD ${selectedPad.index + 1} · ${selectedPad.soundType.label.uppercase()}", style = MaterialTheme.typography.labelLarge, color = LedAmberOn)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("LOOP", style = MaterialTheme.typography.labelMedium, color = SilkScreenDim)
                        Switch(
                            checked = selectedPad.isLoop,
                            onCheckedChange = { loop -> viewModel.updatePad(selectedPad.index) { it.copy(isLoop = loop) } }
                        )
                    }
                }

                // Sound assignment strip
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PadSoundType.entries.forEach { st ->
                        val chosen = selectedPad.soundType == st
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (chosen) CrimsonBright else Color(0xFF1A1415))
                                .border(1.dp, if (chosen) Color.White.copy(alpha = 0.4f) else MetalBezel, RoundedCornerShape(6.dp))
                                .clickable {
                                    viewModel.updatePad(selectedPad.index) {
                                        it.copy(soundType = st, label = st.label.uppercase().take(10))
                                    }
                                    viewModel.triggerPad(selectedPad.index)
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Text(st.label, style = MaterialTheme.typography.labelMedium, color = SilkScreenWhite)
                        }
                    }
                }

                PadParamRow("Volume", "${(selectedPad.volume * 100).toInt()}%", selectedPad.volume) { v ->
                    viewModel.updatePad(selectedPad.index) { it.copy(volume = v) }
                }
                PadParamRow("Pitch", "${if (selectedPad.pitchSemi >= 0) "+" else ""}${selectedPad.pitchSemi} st", (selectedPad.pitchSemi + 12) / 24f) { v ->
                    viewModel.updatePad(selectedPad.index) { it.copy(pitchSemi = (v * 24f - 12f).toInt()) }
                }
                PadParamRow("FX Send", "${(selectedPad.fxSend * 100).toInt()}%", selectedPad.fxSend) { v ->
                    viewModel.updatePad(selectedPad.index) { it.copy(fxSend = v) }
                }
            }
        }

        // Saved Pad Kits
        if (padPresets.isNotEmpty()) {
            item {
                Text("SAVED PAD KITS", style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    padPresets.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(PanelMatte)
                                .border(1.dp, MetalBezel, RoundedCornerShape(8.dp))
                                .clickable { viewModel.loadPadPreset(preset) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(preset.name, style = MaterialTheme.typography.titleSmall, color = SilkScreenWhite, modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.deletePadPreset(preset.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete pad kit", tint = LedRedOn)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf("Stage Pad Kit") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom Pad Kit") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Kit Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.savePadPreset(name)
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
private fun PadParamRow(label: String, text: String, value: Float, onValueChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SilkScreenDim, modifier = Modifier.width(64.dp))
        Slider(value = value.coerceIn(0f, 1f), onValueChange = onValueChange, modifier = Modifier.weight(1f))
        Text(text, fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, color = SilkScreenWhite, modifier = Modifier.width(48.dp))
    }
}
