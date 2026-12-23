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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioTelemetry
import com.example.audio.SynthCatalog
import com.example.ui.SynthUiState
import com.example.ui.components.OscilloscopeCard
import com.example.ui.components.SpectrumAnalyzerCard
import com.example.ui.components.StereoVuStrip
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenDim
import com.example.ui.theme.SilkScreenWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiagnosticsScreen(
    uiState: SynthUiState,
    telemetry: AudioTelemetry,
    installedPackIds: List<String>,
    onRunLatencyTest: () -> Unit,
    onRunIntegrityCheck: () -> Unit,
    onSaveBackupSnapshot: () -> Unit,
    onTogglePack: (String) -> Unit,
    onPreviewPackTone: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val backupText = if (uiState.lastAutosaveMs > 0L) {
        SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(uiState.lastAutosaveMs))
    } else "Not saved yet"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("DIAGNOSTICS & SOUND PACKS", style = MaterialTheme.typography.titleLarge, color = chassis.screenTitleColor)
        Text(
            "Engine: ${uiState.settings.sampleRate} Hz · ${uiState.settings.bufferFrames} frames · Max ${uiState.settings.polyphony} voices",
            fontFamily = ShareTechMonoFontFamily,
            fontSize = 11.sp,
            color = chassis.screenSubTextColor
        )

        // Full Telemetry Visualizers
        OscilloscopeCard(telemetry = telemetry)
        SpectrumAnalyzerCard(telemetry = telemetry)
        StereoVuStrip(
            peakL = telemetry.peakL,
            peakR = telemetry.peakR,
            rms = telemetry.rms,
            correlation = telemetry.correlation,
            cpuLoadPct = telemetry.cpuLoadPct
        )

        // System Diagnostics Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, chassis.chassisBevel.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141112))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SYSTEM HEALTH & RECOVERY", style = MaterialTheme.typography.titleSmall, color = chassis.secondaryLed)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Audio Output Route", color = SilkScreenDim)
                    Text(uiState.audioOutputRoute, fontFamily = ShareTechMonoFontFamily, color = chassis.lcdText)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Estimated Latency", color = SilkScreenDim)
                    Text(
                        uiState.latencyTestResultMs?.let { "${"%.1f".format(it)} ms" } ?: "Untested",
                        fontFamily = ShareTechMonoFontFamily,
                        color = chassis.lcdText
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Sample Integrity", color = SilkScreenDim)
                    Text(uiState.sampleIntegrityText, fontFamily = ShareTechMonoFontFamily, color = SilkScreenWhite)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Recordings Storage", color = SilkScreenDim)
                    Text("${uiState.recordingsBytes / 1024} KB", fontFamily = ShareTechMonoFontFamily, color = SilkScreenWhite)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Last Backup Snapshot", color = SilkScreenDim)
                    Text(backupText, fontFamily = ShareTechMonoFontFamily, color = SilkScreenWhite)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onRunLatencyTest,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("diag_latency_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = chassis.accentLed)
                    ) {
                        Icon(Icons.Default.Speed, contentDescription = "Latency test")
                        Spacer(Modifier.width(4.dp))
                        Text("Latency")
                    }
                    OutlinedButton(onClick = onRunIntegrityCheck, modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Default.Verified, contentDescription = "Check samples")
                        Spacer(Modifier.width(4.dp))
                        Text("Verify")
                    }
                }
                OutlinedButton(
                    onClick = onSaveBackupSnapshot,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Backup, contentDescription = "Save backup snapshot")
                    Spacer(Modifier.width(6.dp))
                    Text("Save Recovery Snapshot")
                }
            }
        }

        // 14 Expansion Sound Packs
        Text("SOUND LIBRARY EXPANSION PACKS (${SynthCatalog.soundPacks.size})", style = MaterialTheme.typography.titleSmall, color = chassis.secondaryLed)
        SynthCatalog.soundPacks.forEach { pack ->
            val installed = pack.id in installedPackIds || pack.isCoreBundled
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161315))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pack.name, color = SilkScreenWhite, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${pack.tonesCount} tones · ${pack.sizeMb} MB · ${if (installed) "Offline Ready" else "Available"}",
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 10.sp,
                                color = if (installed) Color(0xFF69F0AE) else chassis.lcdTextDim
                            )
                        }
                        if (installed) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Offline ready", tint = Color(0xFF69F0AE))
                        }
                    }
                    Text(pack.description, style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onPreviewPackTone(pack.sampleToneId) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Preview pack tone")
                            Spacer(Modifier.width(4.dp))
                            Text("Preview")
                        }
                        Button(
                            onClick = { onTogglePack(pack.id) },
                            modifier = Modifier.height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (pack.id in installedPackIds) Color(0xFF2E7D32) else chassis.accentLed
                            )
                        ) {
                            Icon(
                                if (pack.id in installedPackIds) Icons.Default.CheckCircle else Icons.Default.Download,
                                contentDescription = "Toggle pack offline state"
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (pack.id in installedPackIds) "Pinned" else "Pin Offline")
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
