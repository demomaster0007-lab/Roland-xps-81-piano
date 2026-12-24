package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioExportFormat
import com.example.audio.AudioStorageManager
import com.example.data.RecordingEntity
import com.example.ui.AppSection
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.components.HardwareLedButton
import com.example.ui.components.RecordingItemCard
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
import java.io.File

@Composable
fun MyRecordingsScreen(
    state: SynthUiState,
    recordings: List<RecordingEntity>,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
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

    val filtered = remember(recordings, query) {
        if (query.isBlank()) recordings
        else recordings.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.toneName.contains(query, ignoreCase = true) ||
                it.tracksSummary.contains(query, ignoreCase = true) ||
                it.format.contains(query, ignoreCase = true)
        }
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
                    // Left Sidebar: Storage summary, folder info, search, new recording CTA
                    Column(
                        modifier = Modifier
                            .weight(0.32f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(PanelMatte)
                            .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Folder, contentDescription = null, tint = LedCyanOn, modifier = Modifier.size(20.dp))
                            Column {
                                Text("LOCAL LIBRARY", style = MaterialTheme.typography.labelLarge, color = SilkScreenWhite)
                                Text(
                                    "Music/MyMusicStudio/",
                                    fontFamily = ShareTechMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = LedCyanOn
                                )
                            }
                        }

                        Text(
                            text = "${recordings.size} TAKES · ${AudioStorageManager.formatFileSize(state.recordingsBytes)}",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 10.sp,
                            color = chassis.screenSubTextColor
                        )

                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search name, format...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("my_recordings_search")
                        )

                        state.lastExportedPath?.let { path ->
                            Text(
                                text = "Last saved:\n$path",
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 9.sp,
                                color = LedGreenOn
                            )
                        }

                        Spacer(Modifier.weight(1f))

                        Text(
                            text = "Exports use real WAV & MP3 (LAME) encoding offline. Existing files are never overwritten without confirmation.",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = SilkScreenDim
                        )

                        Button(
                            onClick = { viewModel.navigateTo(AppSection.RECORDING_STUDIO) },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonBright),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("my_recordings_new_btn")
                        ) {
                            Icon(Icons.Default.FiberManualRecord, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("NEW TAKE")
                        }
                    }

                    // Right Pane: Scrollable Recordings List
                    RecordingsListPane(
                        filtered = filtered,
                        totalCount = recordings.size,
                        state = state,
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
                        modifier = Modifier.weight(0.68f).fillMaxHeight()
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${recordings.size} TAKES · ${AudioStorageManager.formatFileSize(state.recordingsBytes)}",
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 10.sp,
                                color = chassis.screenSubTextColor
                            )
                            Text(
                                text = "Internal Storage/Music/MyMusicStudio/",
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 9.sp,
                                color = LedCyanOn
                            )
                        }
                        Button(
                            onClick = { viewModel.navigateTo(AppSection.RECORDING_STUDIO) },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonBright),
                            modifier = Modifier.height(48.dp).testTag("my_recordings_new_btn")
                        ) {
                            Icon(Icons.Default.FiberManualRecord, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("NEW TAKE")
                        }
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search recordings...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("my_recordings_search")
                    )
                    RecordingsListPane(
                        filtered = filtered,
                        totalCount = recordings.size,
                        state = state,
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
                        modifier = Modifier.weight(1f).fillMaxWidth()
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

    // Move Dialog
    moveTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { moveTarget = null },
            title = { Text("Move / Save to Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose the audio format to move \"${target.title}\" to a selected folder:")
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

    // Delete Confirmation Dialog (mandatory before deletion)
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
private fun RecordingsListPane(
    filtered: List<RecordingEntity>,
    totalCount: Int,
    state: SynthUiState,
    viewModel: SynthViewModel,
    onRename: (RecordingEntity) -> Unit,
    onCopy: (RecordingEntity) -> Unit,
    onMove: (RecordingEntity) -> Unit,
    onShare: (RecordingEntity) -> Unit,
    onDeleteRequest: (RecordingEntity) -> Unit,
    onSaveCustomLocation: (RecordingEntity, AudioExportFormat) -> Unit,
    modifier: Modifier = Modifier
) {
    if (filtered.isEmpty()) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(PanelMatte)
                .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.FiberManualRecord, contentDescription = null, tint = SilkScreenDim, modifier = Modifier.size(34.dp))
                Text(
                    text = if (totalCount == 0) "No recordings saved yet" else "No matching recordings",
                    style = MaterialTheme.typography.titleMedium,
                    color = SilkScreenWhite
                )
                Text(
                    text = "Use the REC button inside any instrument or open Recording Studio to capture offline WAV, MP3 & MIDI takes.",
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
            items(filtered, key = { it.id }) { rec ->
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
