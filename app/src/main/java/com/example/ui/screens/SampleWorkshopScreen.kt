package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.audio.MusicTheory
import com.example.ui.SynthUiState
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenDim
import com.example.ui.theme.SilkScreenWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@SuppressLint("MissingPermission")
@Composable
fun SampleWorkshopScreen(
    uiState: SynthUiState,
    waveform: FloatArray,
    onImportWav: (Uri) -> Unit,
    onMicStateChange: (Boolean) -> Unit,
    onMicSampleReady: (FloatArray, Int) -> Unit,
    onSetTrimRange: (Float, Float) -> Unit,
    onApplyTrim: () -> Unit,
    onNormalize: () -> Unit,
    onFade: () -> Unit,
    onReverse: () -> Unit,
    onToggleLoop: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetRootMidi: (Int) -> Unit,
    onAuditionNote: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chassis = LocalSynthChassis.current
    var micJob by remember { mutableStateOf<Job?>(null) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            micJob?.cancel()
        }
    }

    fun startMicCapture() {
        val sr = 44100
        val minBuf = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            .coerceAtLeast(4096)
        onMicStateChange(true)
        permissionMessage = null
        micJob = scope.launch(Dispatchers.IO) {
            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sr,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2
                )
            }.getOrNull()
            if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                withContext(Dispatchers.Main) {
                    onMicStateChange(false)
                    permissionMessage = "Microphone unavailable on this device."
                }
                return@launch
            }
            val maxSamples = sr * 4
            val captured = FloatArray(maxSamples)
            var count = 0
            val buf = ShortArray(1024)
            try {
                recorder.startRecording()
                while (isActive && count < maxSamples) {
                    val read = recorder.read(buf, 0, buf.size)
                    if (read > 0) {
                        for (i in 0 until read) {
                            if (count < maxSamples) captured[count++] = buf[i] / 32768f
                        }
                    }
                }
            } finally {
                runCatching { recorder.stop(); recorder.release() }
            }
            if (count > 512) {
                val trimmed = captured.copyOfRange(0, count)
                withContext(Dispatchers.Main) { onMicSampleReady(trimmed, sr) }
            } else {
                withContext(Dispatchers.Main) { onMicStateChange(false) }
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startMicCapture()
        else permissionMessage = "Microphone permission is required to record live samples."
    }

    val wavPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportWav(uri) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("SAMPLE WORKSHOP", style = MaterialTheme.typography.titleLarge, color = chassis.screenTitleColor)
        Text(
            uiState.customSampleName ?: "Record microphone audio or import a 16/24-bit WAV via SAF",
            fontFamily = ShareTechMonoFontFamily,
            fontSize = 11.sp,
            color = chassis.screenSubTextColor
        )

        permissionMessage?.let {
            Text(it, color = Color(0xFFFF8A80), style = MaterialTheme.typography.bodySmall)
        }

        // Capture / Import buttons
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    if (uiState.isMicSampling) {
                        micJob?.cancel()
                        onMicStateChange(false)
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) startMicCapture()
                        else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier.weight(1f).height(52.dp).testTag("sampler_mic_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uiState.isMicSampling) Color(0xFFD32F2F) else chassis.accentLed
                )
            ) {
                Icon(if (uiState.isMicSampling) Icons.Default.Stop else Icons.Default.Mic, contentDescription = "Record mic sample")
                Spacer(Modifier.width(6.dp))
                Text(if (uiState.isMicSampling) "STOP (4s)" else "MIC SAMPLE")
            }
            OutlinedButton(
                onClick = { wavPickerLauncher.launch(arrayOf("audio/wav", "audio/x-wav", "audio/*")) },
                modifier = Modifier.weight(1f).height(52.dp).testTag("sampler_import_wav")
            ) {
                Icon(Icons.Default.AudioFile, contentDescription = "Import WAV")
                Spacer(Modifier.width(6.dp))
                Text("IMPORT WAV")
            }
        }

        // Waveform Display with Trim Markers
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, chassis.chassisBevel.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0A0D))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("WAVEFORM & TRIM WINDOW", style = MaterialTheme.typography.labelMedium, color = SilkScreenDim)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF050708))
                ) {
                    val midY = size.height / 2f
                    drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, midY), Offset(size.width, midY), 1f)
                    if (waveform.isNotEmpty()) {
                        val step = size.width / waveform.size.coerceAtLeast(1)
                        for (i in waveform.indices) {
                            val x = i * step + step * 0.5f
                            val amp = waveform[i].coerceIn(0f, 1f) * midY * 0.92f
                            val norm = i.toFloat() / waveform.size
                            val inRange = norm in uiState.sampleStartTrim..uiState.sampleEndTrim
                            drawLine(
                                color = if (inRange) chassis.lcdText else Color.Gray.copy(alpha = 0.35f),
                                start = Offset(x, midY - amp),
                                end = Offset(x, midY + amp),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
                    val sx = size.width * uiState.sampleStartTrim
                    val ex = size.width * uiState.sampleEndTrim
                    drawLine(chassis.secondaryLed, Offset(sx, 0f), Offset(sx, size.height), 2.5.dp.toPx())
                    drawLine(Color(0xFFFF6B7A), Offset(ex, 0f), Offset(ex, size.height), 2.5.dp.toPx())
                }
                Text("Start: ${(uiState.sampleStartTrim * 100).toInt()}%  |  End: ${(uiState.sampleEndTrim * 100).toInt()}%", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = SilkScreenWhite)
                Slider(value = uiState.sampleStartTrim, onValueChange = { onSetTrimRange(it, uiState.sampleEndTrim) })
                Slider(value = uiState.sampleEndTrim, onValueChange = { onSetTrimRange(uiState.sampleStartTrim, it) })
            }
        }

        // Edit DSP Actions
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141112))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("DESTRUCTIVE SAMPLE TOOLS", style = MaterialTheme.typography.titleSmall, color = chassis.secondaryLed)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onApplyTrim, modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Default.ContentCut, contentDescription = "Trim sample")
                        Spacer(Modifier.width(4.dp))
                        Text("Trim")
                    }
                    OutlinedButton(onClick = onNormalize, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Normalize")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onFade, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Fade In/Out")
                    }
                    OutlinedButton(onClick = onReverse, modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = "Reverse sample")
                        Spacer(Modifier.width(4.dp))
                        Text("Reverse")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Seamless Loop Playback", color = SilkScreenWhite)
                    Switch(checked = uiState.sampleLoopEnabled, onCheckedChange = { onToggleLoop() })
                }
                Text("Speed / Pitch Ratio: ${"%.2f".format(uiState.sampleSpeedRatio)}x", fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, color = SilkScreenDim)
                Slider(
                    value = (uiState.sampleSpeedRatio - 0.5f) / 1.5f,
                    onValueChange = { onSetSpeed(0.5f + it * 1.5f) }
                )
                Text("Root Key Mapping: ${MusicTheory.noteName(uiState.sampleRootMidi)}", fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, color = SilkScreenDim)
                Slider(
                    value = (uiState.sampleRootMidi - 36) / 48f,
                    onValueChange = { onSetRootMidi(36 + (it * 48f).toInt()) }
                )
                Button(
                    onClick = { onAuditionNote(uiState.sampleRootMidi) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = chassis.secondaryLed, contentColor = Color.Black)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Audition sample")
                    Spacer(Modifier.width(6.dp))
                    Text("AUDITION ON ${MusicTheory.noteName(uiState.sampleRootMidi)}")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
