package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.MidiDeviceUi
import com.example.data.MidiMappingEntity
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
fun MidiScreen(
    state: SynthUiState,
    devices: List<MidiDeviceUi>,
    midiStatus: String,
    monitorLog: List<String>,
    mappings: List<MidiMappingEntity>,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val midiPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importMidiFile(uri)
    }

    val learnTargets = listOf(
        "cutoff" to "Filter Cutoff",
        "resonance" to "Filter Reso",
        "reverb" to "Reverb Level",
        "chorus" to "Chorus Level",
        "volume" to "Master Volume",
        "mod" to "Mod Wheel",
        "sustain" to "Sustain Pedal"
    )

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
                    Text("MIDI CONSOLE", style = MaterialTheme.typography.headlineMedium, color = chassis.screenTitleColor)
                    Text(midiStatus.uppercase(), fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = if (midiStatus.startsWith("Connected")) LedGreenOn else chassis.screenSubTextColor)
                }
                Row {
                    IconButton(onClick = { viewModel.scanMidiHardware() }, modifier = Modifier.testTag("midi_refresh_btn")) {
                        Icon(Icons.Default.Refresh, contentDescription = "Scan USB and BLE MIDI devices", tint = chassis.screenTitleColor)
                    }
                    OutlinedButton(onClick = { midiPicker.launch(arrayOf("audio/midi", "audio/x-midi", "*/*")) }) {
                        Icon(Icons.Default.FileOpen, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("IMPORT .MID")
                    }
                }
            }
        }

        // MIDI Channel Routing (RX Input + TX Output) & Bluetooth/USB Scan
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
                Text("MIDI CHANNELS & BLE / USB PORT ROUTING", style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
                Text("MIDI Input Channel (RX)", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HardwareLedButton(
                        label = "OMNI",
                        active = state.settings.midiRxChannel == -1,
                        onClick = { viewModel.setMidiRxChannel(-1) },
                        ledColor = LedCyanOn,
                        modifier = Modifier.width(64.dp),
                        testTag = "midi_rx_omni"
                    )
                    for (ch in 0..15) {
                        HardwareLedButton(
                            label = "CH ${ch + 1}",
                            active = state.settings.midiRxChannel == ch,
                            onClick = { viewModel.setMidiRxChannel(ch) },
                            ledColor = LedCyanOn,
                            modifier = Modifier.width(58.dp)
                        )
                    }
                }
                Text("MIDI Output Channel (TX)", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (ch in 0..15) {
                        HardwareLedButton(
                            label = "CH ${ch + 1}",
                            active = state.settings.midiTxChannel == ch,
                            onClick = { viewModel.setMidiTxChannel(ch) },
                            ledColor = LedAmberOn,
                            modifier = Modifier.width(58.dp),
                            testTag = "midi_tx_${ch + 1}"
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.scanMidiHardware() },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonBright),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("SCAN USB / BLE MIDI")
                    }
                    OutlinedButton(
                        onClick = { viewModel.sendMidiTestMessage() },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("SEND TEST TX")
                    }
                }
                if (state.midiScanSummary.isNotBlank()) {
                    Text(state.midiScanSummary, fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = LedGreenOn)
                }
            }
        }

        // USB / BLE MIDI Device List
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
                Text("USB & BLUETOOTH MIDI DEVICES", style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
                if (devices.isEmpty()) {
                    Text(
                        "Connect a USB MIDI keyboard or BLE controller via OTG, then tap Refresh.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SilkScreenDim
                    )
                } else {
                    devices.forEach { dev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(chassis.lcdBg)
                                .border(1.dp, if (dev.isConnected) LedGreenOn else MetalBezel, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Usb, contentDescription = null, tint = if (dev.isConnected) LedGreenOn else LedCyanOn)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.name, style = MaterialTheme.typography.titleSmall, color = SilkScreenWhite)
                                Text("${dev.manufacturer} · IN:${dev.outputPorts} OUT:${dev.inputPorts}", fontFamily = ShareTechMonoFontFamily, fontSize = 9.sp, color = chassis.lcdTextDim)
                            }
                            Button(
                                onClick = {
                                    if (dev.isConnected) viewModel.midiEngine.disconnect()
                                    else viewModel.midiEngine.connect(dev.id)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (dev.isConnected) LedRedOn else CrimsonBright
                                )
                            ) {
                                Text(if (dev.isConnected) "DROP" else "LINK")
                            }
                        }
                    }
                }
            }
        }

        // MIDI Learn CC Mapper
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
                Text("MIDI LEARN (CC MAPPING)", style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
                Text(
                    if (state.learnTargetKey != null) "Move any knob/slider on your controller to map → ${state.learnTargetKey.uppercase()}"
                    else "Tap a control below, then turn a hardware knob on your connected MIDI controller.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.learnTargetKey != null) LedAmberOn else SilkScreenDim
                )
                learnTargets.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { (key, label) ->
                            val learning = state.learnTargetKey == key
                            val mappedCc = mappings.firstOrNull { it.targetKey == key }?.ccNumber
                            HardwareLedButton(
                                label = if (learning) "WAITING..." else "$label ${if (mappedCc != null) "CC$mappedCc" else ""}",
                                active = learning || mappedCc != null,
                                onClick = { viewModel.startMidiLearn(key) },
                                ledColor = if (learning) LedAmberOn else LedGreenOn,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Real-time MIDI Monitor Log
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(chassis.lcdBg)
                    .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("MIDI MONITOR", fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, color = chassis.lcdText)
                if (monitorLog.isEmpty()) {
                    Text("Awaiting MIDI messages...", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = chassis.lcdTextDim)
                } else {
                    monitorLog.take(12).forEach { line ->
                        Text(line, fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = LedCyanOn)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
