package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioExportFormat
import com.example.audio.AudioStorageManager
import com.example.data.RecordingEntity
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
fun RecordingItemCard(
    rec: RecordingEntity,
    isPlaying: Boolean,
    isExporting: Boolean,
    onPlayPause: () -> Unit,
    onReplay: () -> Unit,
    onRename: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onShare: () -> Unit,
    onDeleteRequest: () -> Unit,
    onSaveMusicStudio: (AudioExportFormat) -> Unit,
    onSaveCustomLocation: (AudioExportFormat) -> Unit,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val resolvedSizeBytes = if (rec.fileSizeBytes > 0L) rec.fileSizeBytes else runCatching { File(rec.wavPath).length() }.getOrDefault(0L)
    val sizeText = AudioStorageManager.formatFileSize(resolvedSizeBytes)
    val durText = AudioStorageManager.formatDuration(rec.durationMs)
    val dateText = AudioStorageManager.formatCreationDate(rec.createdAt)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PanelMatte)
            .border(1.dp, if (isPlaying) LedGreenOn else MetalBezel, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Header: Play/Pause, Replay, Rich Metadata, Rename, Share, Delete
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPlayPause,
                modifier = Modifier.testTag("rec_play_${rec.id}")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause recording" else "Play recording",
                    tint = if (isPlaying) LedGreenOn else LedCyanOn
                )
            }
            IconButton(
                onClick = onReplay,
                modifier = Modifier.testTag("rec_replay_${rec.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Replay,
                    contentDescription = "Replay recording from start",
                    tint = SilkScreenWhite
                )
            }

            Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = rec.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SilkScreenWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(LedCyanOn.copy(alpha = 0.16f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = rec.format.ifBlank { "WAV" },
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = LedCyanOn
                        )
                    }
                }
                Text(
                    text = "$durText · $sizeText · ${rec.bpm} BPM · $dateText",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 9.sp,
                    color = chassis.lcdTextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${rec.tracksSummary}${if (rec.exportedUri.isNotBlank()) " · Saved to device" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = SilkScreenDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onRename,
                modifier = Modifier.testTag("rec_rename_${rec.id}")
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Rename recording", tint = SilkScreenDim)
            }
            IconButton(
                onClick = onShare,
                modifier = Modifier.testTag("rec_share_${rec.id}")
            ) {
                Icon(Icons.Default.Share, contentDescription = "Share recording audio file", tint = LedCyanOn)
            }
            IconButton(
                onClick = onDeleteRequest,
                modifier = Modifier.testTag("rec_delete_${rec.id}")
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete recording", tint = LedRedOn)
            }
        }

        // Scrollable landscape action chips: Copy, Move, Save WAV/MP3 to Music/MyMusicStudio, Save Custom SAF Location, MIDI
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RecordingActionChip(
                label = "SAVE WAV",
                icon = Icons.Default.Folder,
                accent = LedGreenOn,
                enabled = !isExporting,
                testTag = "rec_save_wav_${rec.id}",
                onClick = { onSaveMusicStudio(AudioExportFormat.WAV) }
            )
            RecordingActionChip(
                label = "SAVE MP3",
                icon = Icons.Default.AudioFile,
                accent = LedAmberOn,
                enabled = !isExporting,
                testTag = "rec_save_mp3_${rec.id}",
                onClick = { onSaveMusicStudio(AudioExportFormat.MP3) }
            )
            RecordingActionChip(
                label = "MP3 TO...",
                icon = Icons.Default.AudioFile,
                accent = Color(0xFFFF8A50),
                enabled = !isExporting,
                testTag = "rec_export_mp3_saf_${rec.id}",
                onClick = { onSaveCustomLocation(AudioExportFormat.MP3) }
            )
            RecordingActionChip(
                label = "WAV TO...",
                icon = Icons.Default.Folder,
                accent = LedCyanOn,
                enabled = !isExporting,
                testTag = "rec_export_wav_saf_${rec.id}",
                onClick = { onSaveCustomLocation(AudioExportFormat.WAV) }
            )
            if (rec.midiPath.isNotBlank() && File(rec.midiPath).exists()) {
                RecordingActionChip(
                    label = "MIDI",
                    icon = Icons.Default.AudioFile,
                    accent = Color(0xFFCE93D8),
                    enabled = !isExporting,
                    testTag = "rec_export_midi_${rec.id}",
                    onClick = { onSaveCustomLocation(AudioExportFormat.MIDI) }
                )
            }
            RecordingActionChip(
                label = "COPY",
                icon = Icons.Default.ContentCopy,
                accent = SilkScreenWhite,
                enabled = !isExporting,
                testTag = "rec_copy_${rec.id}",
                onClick = onCopy
            )
            RecordingActionChip(
                label = "MOVE",
                icon = Icons.Default.DriveFileMove,
                accent = LedCyanOn,
                enabled = !isExporting,
                testTag = "rec_move_${rec.id}",
                onClick = onMove
            )
        }
    }
}

@Composable
private fun RecordingActionChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1A1415))
            .border(1.dp, accent.copy(alpha = if (enabled) 0.55f else 0.2f), RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent.copy(alpha = if (enabled) 1f else 0.45f),
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            fontFamily = ShareTechMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = accent.copy(alpha = if (enabled) 1f else 0.45f)
        )
    }
}
