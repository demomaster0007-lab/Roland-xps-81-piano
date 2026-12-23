package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RecordingEntity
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
import java.io.File

@Composable
fun RecordingStudioScreen(
    state: SynthUiState,
    recordings: List<RecordingEntity>,
    peakLevel: Float,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val context = LocalContext.current
    var renameTarget by remember { mutableStateOf<RecordingEntity?>(null) }
    var pendingExportRec by remember { mutableStateOf<RecordingEntity?>(null) }

    val wavExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/wav")) { uri ->
        val rec = pendingExportRec
        if (uri != null && rec != null) {
            viewModel.exportRecordingWavToUri(rec, uri)
        }
        pendingExportRec = null
    }
    val midiExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/midi")) { uri ->
        val rec = pendingExportRec
        if (uri != null && rec != null) {
            viewModel.exportRecordingMidiToUri(rec, uri)
        }
        pendingExportRec = null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("RECORDING STUDIO", style = MaterialTheme.typography.headlineMedium, color = chassis.screenTitleColor)

        // Transport Deck Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(PanelMatte)
                .border(1.dp, if (state.isRecording) LedRedOn else MetalBezel, RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (state.isRecording) "● RECORDING WAV + MIDI" else "READY TO CAPTURE",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 11.sp,
                        color = if (state.isRecording) LedRedOn else chassis.lcdText
                    )
                    Text(
                        text = formatDuration(state.recordingElapsedMs),
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 28.sp,
                        color = SilkScreenWhite
                    )
                }
                Button(
                    onClick = viewModel::toggleRecording,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isRecording) Color(0xFF3D191E) else LedRedOn
                    ),
                    shape = CircleShape,
                    modifier = Modifier.size(64.dp).testTag("studio_record_btn")
                ) {
                    Icon(
                        imageVector = if (state.isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                        contentDescription = if (state.isRecording) "Stop recording" else "Start recording",
                        tint = if (state.isRecording) LedRedOn else Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // Live Stereo VU Level Meter
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF0B090A))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(peakLevel.coerceIn(0f, 1f))
                        .background(
                            when {
                                peakLevel > 0.85f -> LedRedOn
                                peakLevel > 0.55f -> LedAmberOn
                                else -> LedGreenOn
                            }
                        )
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HardwareLedButton(
                    label = "METRO REC",
                    active = state.recordingWithMetronome,
                    onClick = viewModel::toggleRecordWithMetronome,
                    ledColor = LedAmberOn,
                    modifier = Modifier.weight(1f)
                )
                HardwareLedButton(
                    label = "OVERDUB",
                    active = state.overdubLoopEnabled,
                    onClick = viewModel::toggleOverdubLoop,
                    ledColor = LedGreenOn,
                    modifier = Modifier.weight(1f),
                    testTag = "studio_overdub_btn"
                )
                HardwareLedButton(
                    label = "LOOP PLAY",
                    active = state.loopPlayback,
                    onClick = viewModel::toggleLoopPlayback,
                    ledColor = LedCyanOn,
                    modifier = Modifier.weight(1f)
                )
                HardwareLedButton(
                    label = "STOP PLAY",
                    active = false,
                    onClick = viewModel::stopRecordingPlayback,
                    ledColor = LedRedOn,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4-Track Live & Overdub Studio Mixer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(PanelMatte)
                .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("4-TRACK STUDIO MIXER", style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
            state.studioTracks.forEach { track ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = track.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = SilkScreenWhite,
                        modifier = Modifier.width(86.dp),
                        maxLines = 1
                    )
                    Slider(
                        value = track.volume,
                        onValueChange = { viewModel.updateStudioTrackVolume(track.id, it) },
                        valueRange = 0f..1.2f,
                        modifier = Modifier.weight(1f)
                    )
                    HardwareLedButton(
                        label = "M",
                        active = track.muted,
                        onClick = { viewModel.toggleStudioTrackMute(track.id) },
                        ledColor = LedRedOn,
                        modifier = Modifier.width(44.dp),
                        testTag = "mix_mute_${track.id}"
                    )
                    HardwareLedButton(
                        label = "S",
                        active = track.solo,
                        onClick = { viewModel.toggleStudioTrackSolo(track.id) },
                        ledColor = LedAmberOn,
                        modifier = Modifier.width(44.dp),
                        testTag = "mix_solo_${track.id}"
                    )
                }
            }
        }

        // Recorded Multi-Track Takes List
        Text("SAVED TAKES (${recordings.size})", style = MaterialTheme.typography.labelLarge, color = chassis.screenSubTextColor)

        if (recordings.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PanelMatte)
                    .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.FiberManualRecord, contentDescription = null, tint = SilkScreenDim, modifier = Modifier.size(36.dp))
                    Text("No recordings yet", style = MaterialTheme.typography.titleMedium, color = SilkScreenWhite)
                    Text(
                        "Tap Record, switch to Keyboard to perform, and stop to export both stereo WAV audio and MIDI.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SilkScreenDim
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(recordings, key = { it.id }) { rec ->
                    val isPlaying = state.playingRecordingId == rec.id && !state.isPlaybackPaused
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(PanelMatte)
                            .border(1.dp, if (isPlaying) LedGreenOn else MetalBezel, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.playOrPauseRecording(rec) }) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play or pause recording",
                                    tint = if (isPlaying) LedGreenOn else LedCyanOn
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.title, style = MaterialTheme.typography.titleSmall, color = SilkScreenWhite, maxLines = 1)
                                Text(
                                    "${formatDuration(rec.durationMs)} · ${rec.bpm} BPM · ${rec.eventCount} MIDI ev",
                                    fontFamily = ShareTechMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = chassis.lcdTextDim
                                )
                                Text(rec.tracksSummary, style = MaterialTheme.typography.bodySmall, color = SilkScreenDim, maxLines = 1)
                            }
                            IconButton(onClick = { renameTarget = rec }) {
                                Icon(Icons.Default.Edit, contentDescription = "Rename take", tint = SilkScreenDim)
                            }
                            IconButton(onClick = {
                                val file = File(rec.wavPath)
                                if (file.exists()) {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, rec.title)
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "RedStage X Take: ${rec.title}\nDuration: ${formatDuration(rec.durationMs)}\nBPM: ${rec.bpm}\nTracks: ${rec.tracksSummary}\nMIDI events: ${rec.eventCount}"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share Take Info"))
                                }
                            }) {
                                Icon(Icons.Default.Share, contentDescription = "Share recording details", tint = LedCyanOn)
                            }
                            IconButton(onClick = { viewModel.deleteRecording(rec) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete recording", tint = LedRedOn)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    pendingExportRec = rec
                                    val clean = rec.title.replace("[^A-Za-z0-9_\\-]".toRegex(), "_")
                                    wavExportLauncher.launch("${clean}.wav")
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = "Export WAV", tint = LedGreenOn)
                                Spacer(Modifier.width(4.dp))
                                Text("EXPORT WAV")
                            }
                            OutlinedButton(
                                onClick = {
                                    pendingExportRec = rec
                                    val clean = rec.title.replace("[^A-Za-z0-9_\\-]".toRegex(), "_")
                                    midiExportLauncher.launch("${clean}.mid")
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = "Export MIDI", tint = LedAmberOn)
                                Spacer(Modifier.width(4.dp))
                                Text("EXPORT MIDI")
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Recording") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameRecording(target.id, newName)
                    renameTarget = null
                }) { Text("RENAME") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("CANCEL") }
            }
        )
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    val tenths = (ms % 1000L) / 100L
    return "%02d:%02d.%d".format(min, sec, tenths)
}
