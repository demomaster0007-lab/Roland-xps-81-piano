package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.audio.AudioExportFormat
import com.example.audio.AudioStorageManager
import com.example.data.RecordingEntity
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.components.HardwareLedButton
import com.example.ui.components.RecordingItemCard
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
    var copyTarget by remember { mutableStateOf<RecordingEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<RecordingEntity?>(null) }
    var moveTarget by remember { mutableStateOf<RecordingEntity?>(null) }
    var moveFormat by remember { mutableStateOf(AudioExportFormat.WAV) }
    var pendingExportRec by remember { mutableStateOf<RecordingEntity?>(null) }

    val wavExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/wav")) { uri ->
        val rec = pendingExportRec
        if (uri != null && rec != null) viewModel.exportRecordingWavToUri(rec, uri)
        pendingExportRec = null
    }
    val mp3ExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/mpeg")) { uri ->
        val rec = pendingExportRec
        if (uri != null && rec != null) viewModel.exportRecordingMp3ToUri(rec, uri)
        pendingExportRec = null
    }
    val midiExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/midi")) { uri ->
        val rec = pendingExportRec
        if (uri != null && rec != null) viewModel.exportRecordingMidiToUri(rec, uri)
        pendingExportRec = null
    }
    val moveWavLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/wav")) { uri ->
        val rec = moveTarget
        if (uri != null && rec != null) viewModel.moveRecordingToUri(rec, uri, AudioExportFormat.WAV, removeInternalAfter = false)
        moveTarget = null
    }
    val moveMp3Launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/mpeg")) { uri ->
        val rec = moveTarget
        if (uri != null && rec != null) viewModel.moveRecordingToUri(rec, uri, AudioExportFormat.MP3, removeInternalAfter = false)
        moveTarget = null
    }

    val launchCustomExport: (RecordingEntity, AudioExportFormat) -> Unit = { rec, fmt ->
        pendingExportRec = rec
        val clean = AudioStorageManager.sanitizeFileName(rec.title)
        when (fmt) {
            AudioExportFormat.WAV -> wavExportLauncher.launch("$clean.wav")
            AudioExportFormat.MP3 -> mp3ExportLauncher.launch("$clean.mp3")
            AudioExportFormat.MIDI -> midiExportLauncher.launch("$clean.mid")
        }
    }

    val shareRecording: (RecordingEntity) -> Unit = { rec ->
        val intent = AudioStorageManager.buildShareAudioIntent(context, File(rec.wavPath), rec.title, AudioExportFormat.WAV)
        if (intent != null) {
            context.startActivity(Intent.createChooser(intent, "Share ${rec.title}"))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (state.isExportingAudio) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        state.recoveredRecordingBanner?.let { banner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(LedGreenOn.copy(alpha = 0.14f))
                    .border(1.dp, LedGreenOn, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Restore, contentDescription = null, tint = LedGreenOn)
                Text(banner, style = MaterialTheme.typography.bodySmall, color = SilkScreenWhite, modifier = Modifier.weight(1f))
                IconButton(onClick = viewModel::dismissRecoveredBanner) {
                    Icon(Icons.Default.Close, contentDescription = "Dismiss recovery banner", tint = SilkScreenWhite)
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 640.dp

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left Pane: Transport Deck + 4-Track Mixer
                    Column(
                        modifier = Modifier
                            .weight(0.45f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TransportDeckCard(state = state, peakLevel = peakLevel, viewModel = viewModel)
                        StudioMixerCard(state = state, viewModel = viewModel)
                    }

                    // Right Pane: Saved Takes Library
                    Column(
                        modifier = Modifier
                            .weight(0.55f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "SAVED TAKES (${recordings.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = chassis.screenSubTextColor
                            )
                            Text(
                                "Music/MyMusicStudio/",
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 9.sp,
                                color = LedCyanOn
                            )
                        }
                        SavedTakesList(
                            state = state,
                            recordings = recordings,
                            viewModel = viewModel,
                            onRename = { renameTarget = it },
                            onCopy = { copyTarget = it },
                            onMove = {
                                moveFormat = AudioExportFormat.WAV
                                moveTarget = it
                            },
                            onShare = shareRecording,
                            onDeleteRequest = { deleteTarget = it },
                            onSaveCustomLocation = launchCustomExport,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TransportDeckCard(state = state, peakLevel = peakLevel, viewModel = viewModel)
                    StudioMixerCard(state = state, viewModel = viewModel)
                    Text(
                        "SAVED TAKES (${recordings.size}) · Music/MyMusicStudio/",
                        style = MaterialTheme.typography.labelLarge,
                        color = chassis.screenSubTextColor
                    )
                    SavedTakesList(
                        state = state,
                        recordings = recordings,
                        viewModel = viewModel,
                        onRename = { renameTarget = it },
                        onCopy = { copyTarget = it },
                        onMove = {
                            moveFormat = AudioExportFormat.WAV
                            moveTarget = it
                        },
                        onShare = shareRecording,
                        onDeleteRequest = { deleteTarget = it },
                        onSaveCustomLocation = launchCustomExport,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    // Rename Dialog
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

    // Copy Dialog
    copyTarget?.let { target ->
        var copyName by remember(target.id) { mutableStateOf("${target.title} Copy") }
        AlertDialog(
            onDismissRequest = { copyTarget = null },
            title = { Text("Duplicate Recording") },
            text = {
                OutlinedTextField(
                    value = copyName,
                    onValueChange = { copyName = it },
                    label = { Text("New recording name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.copyRecording(target, copyName)
                    copyTarget = null
                }) { Text("COPY") }
            },
            dismissButton = {
                TextButton(onClick = { copyTarget = null }) { Text("CANCEL") }
            }
        )
    }

    // Move Format Picker Dialog
    moveTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { moveTarget = null },
            title = { Text("Move / Save to Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose the audio format to move \"${target.title}\" to another folder:")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        HardwareLedButton(
                            label = "WAV",
                            active = moveFormat == AudioExportFormat.WAV,
                            onClick = { moveFormat = AudioExportFormat.WAV },
                            ledColor = LedGreenOn,
                            modifier = Modifier.weight(1f)
                        )
                        HardwareLedButton(
                            label = "MP3",
                            active = moveFormat == AudioExportFormat.MP3,
                            onClick = { moveFormat = AudioExportFormat.MP3 },
                            ledColor = LedAmberOn,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val clean = AudioStorageManager.sanitizeFileName(target.title)
                    if (moveFormat == AudioExportFormat.MP3) moveMp3Launcher.launch("$clean.mp3")
                    else moveWavLauncher.launch("$clean.wav")
                }) { Text("CHOOSE FOLDER") }
            },
            dismissButton = {
                TextButton(onClick = { moveTarget = null }) { Text("CANCEL") }
            }
        )
    }

    // Delete Confirmation Dialog (NEVER delete without confirmation)
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete Recording?") },
            text = { Text("Are you sure you want to permanently delete \"${target.title}\"? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteRecording(target)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LedRedOn),
                    modifier = Modifier.testTag("confirm_delete_recording_btn")
                ) { Text("DELETE") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("CANCEL") }
            }
        )
    }
}

@Composable
private fun TransportDeckCard(
    state: SynthUiState,
    peakLevel: Float,
    viewModel: SynthViewModel
) {
    val chassis = LocalSynthChassis.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PanelMatte)
            .border(
                1.dp,
                when {
                    state.isRecording && state.isRecordingPaused -> LedAmberOn
                    state.isRecording -> LedRedOn
                    else -> MetalBezel
                },
                RoundedCornerShape(12.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = when {
                        state.isRecording && state.isRecordingPaused -> "❚❚ PAUSED (CRASH-SAFE)"
                        state.isRecording -> "● RECORDING WAV + MIDI"
                        else -> "OFFLINE STUDIO READY"
                    },
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 10.sp,
                    color = when {
                        state.isRecording && state.isRecordingPaused -> LedAmberOn
                        state.isRecording -> LedRedOn
                        else -> chassis.lcdText
                    }
                )
                Text(
                    text = AudioStorageManager.formatDuration(state.recordingElapsedMs),
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 26.sp,
                    color = SilkScreenWhite
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (state.isRecording) {
                    Button(
                        onClick = viewModel::togglePauseResumeRecording,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isRecordingPaused) LedAmberOn else Color(0xFF2B2325)
                        ),
                        shape = CircleShape,
                        modifier = Modifier.size(52.dp).testTag("studio_pause_resume_btn")
                    ) {
                        Icon(
                            imageVector = if (state.isRecordingPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (state.isRecordingPaused) "Resume recording" else "Pause recording",
                            tint = if (state.isRecordingPaused) Color.Black else SilkScreenWhite
                        )
                    }
                }
                Button(
                    onClick = viewModel::toggleRecording,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isRecording) Color(0xFF3D191E) else LedRedOn
                    ),
                    shape = CircleShape,
                    modifier = Modifier.size(58.dp).testTag("studio_record_btn")
                ) {
                    Icon(
                        imageVector = if (state.isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                        contentDescription = if (state.isRecording) "Stop recording" else "Start recording",
                        tint = if (state.isRecording) LedRedOn else Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        // Live Stereo VU Level Meter
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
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

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HardwareLedButton(
                label = "METRO",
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
                label = "LOOP",
                active = state.loopPlayback,
                onClick = viewModel::toggleLoopPlayback,
                ledColor = LedCyanOn,
                modifier = Modifier.weight(1f)
            )
            HardwareLedButton(
                label = "STOP",
                active = false,
                onClick = viewModel::stopRecordingPlayback,
                ledColor = LedRedOn,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StudioMixerCard(
    state: SynthUiState,
    viewModel: SynthViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PanelMatte)
            .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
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
                    modifier = Modifier.width(82.dp),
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
}

@Composable
private fun SavedTakesList(
    state: SynthUiState,
    recordings: List<RecordingEntity>,
    viewModel: SynthViewModel,
    onRename: (RecordingEntity) -> Unit,
    onCopy: (RecordingEntity) -> Unit,
    onMove: (RecordingEntity) -> Unit,
    onShare: (RecordingEntity) -> Unit,
    onDeleteRequest: (RecordingEntity) -> Unit,
    onSaveCustomLocation: (RecordingEntity, AudioExportFormat) -> Unit,
    modifier: Modifier = Modifier
) {
    if (recordings.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(PanelMatte)
                .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.FiberManualRecord, contentDescription = null, tint = SilkScreenDim, modifier = Modifier.size(32.dp))
                Text("No recordings yet", style = MaterialTheme.typography.titleMedium, color = SilkScreenWhite)
                Text(
                    "Record from any instrument or this deck. Takes auto-save safely and can be exported as WAV or MP3 to Internal Storage/Music/MyMusicStudio/.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SilkScreenDim
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(recordings, key = { it.id }) { rec ->
                val isPlaying = state.playingRecordingId == rec.id && !state.isPlaybackPaused
                RecordingItemCard(
                    rec = rec,
                    isPlaying = isPlaying,
                    isExporting = state.isExportingAudio,
                    onPlayPause = { viewModel.playOrPauseRecording(rec) },
                    onReplay = { viewModel.replayRecording(rec) },
                    onRename = { onRename(rec) },
                    onCopy = { onCopy(rec) },
                    onMove = { onMove(rec) },
                    onShare = { onShare(rec) },
                    onDeleteRequest = { onDeleteRequest(rec) },
                    onSaveMusicStudio = { fmt -> viewModel.exportRecordingToMusicStudio(rec, fmt) },
                    onSaveCustomLocation = { fmt -> onSaveCustomLocation(rec, fmt) }
                )
            }
        }
    }
}
