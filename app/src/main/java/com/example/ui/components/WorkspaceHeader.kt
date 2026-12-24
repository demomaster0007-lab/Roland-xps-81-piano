package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioStorageManager
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.LedAmberOn
import com.example.ui.theme.LedRedOn
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.MetalBezel
import com.example.ui.theme.PanelMatte
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenWhite

@Composable
fun WorkspaceHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    currentToneName: String? = null,
    currentCategoryLabel: String? = null,
    isToneDropdownOpen: Boolean = false,
    onToneSelectorClick: (() -> Unit)? = null,
    isRecording: Boolean = false,
    isRecordingPaused: Boolean = false,
    recordingElapsedMs: Long = 0L,
    onToggleRecord: (() -> Unit)? = null,
    onPauseResumeRecord: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val chassis = LocalSynthChassis.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 0.5.dp, color = chassis.panelBorder.copy(alpha = 0.55f))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("workspace_back_home")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to Music Studio Home",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onToneSelectorClick != null && currentToneName != null) {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isToneDropdownOpen) GoldAccent.copy(alpha = 0.24f) else GoldDeep)
                        .border(1.dp, if (isToneDropdownOpen) GoldBright else GoldAccent, RoundedCornerShape(14.dp))
                        .clickable(onClick = onToneSelectorClick)
                        .padding(horizontal = 10.dp)
                        .testTag("toolbar_instrument_selector"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = "Select instrument sound",
                        tint = GoldBright,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text(
                            text = currentToneName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!currentCategoryLabel.isNullOrEmpty()) {
                            Text(
                                text = currentCategoryLabel.uppercase(),
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 9.sp,
                                color = SilkScreenWhite.copy(alpha = 0.78f),
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (isToneDropdownOpen) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isToneDropdownOpen) "Close sound list" else "Open sound list",
                        tint = GoldBright,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            actions()
            if (isRecording && onPauseResumeRecord != null) {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (isRecordingPaused) LedAmberOn.copy(alpha = 0.22f) else PanelMatte)
                        .border(1.dp, if (isRecordingPaused) LedAmberOn else MetalBezel, RoundedCornerShape(24.dp))
                        .clickable(onClick = onPauseResumeRecord)
                        .testTag("workspace_pause_record_btn")
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isRecordingPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = if (isRecordingPaused) "Resume recording" else "Pause recording",
                        tint = if (isRecordingPaused) LedAmberOn else SilkScreenWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isRecordingPaused) "RESUME" else "PAUSE",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isRecordingPaused) LedAmberOn else SilkScreenWhite
                    )
                }
            }
            if (onToggleRecord != null) {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (isRecording) LedRedOn.copy(alpha = 0.22f) else PanelMatte)
                        .border(1.dp, if (isRecording) LedRedOn else MetalBezel, RoundedCornerShape(24.dp))
                        .clickable(onClick = onToggleRecord)
                        .testTag("workspace_record_btn")
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (isRecording) LedRedOn else Color(0xFFB71C1C)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                            contentDescription = if (isRecording) "Stop recording" else "Start recording",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isRecording) AudioStorageManager.formatDuration(recordingElapsedMs) else "REC",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isRecording) LedRedOn else SilkScreenWhite
                    )
                }
            }
        }
    }
}
