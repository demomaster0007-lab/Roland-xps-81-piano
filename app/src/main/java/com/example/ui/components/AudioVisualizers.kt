package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioTelemetry
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenDim
import com.example.ui.theme.SilkScreenWhite

@Composable
fun OscilloscopeCard(
    telemetry: AudioTelemetry,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0A0A0D))
            .border(1.dp, chassis.chassisBevel.copy(alpha = 0.5f), shape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "OSCILLOSCOPE",
                style = MaterialTheme.typography.labelMedium,
                color = SilkScreenDim
            )
            Text(
                text = if (telemetry.lastFreqHz > 1f) "${"%.1f".format(telemetry.lastFreqHz)} Hz · ${telemetry.activeVoices}v" else "${telemetry.activeVoices} voices",
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 10.sp,
                color = chassis.lcdText
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF050708))
        ) {
            val midY = size.height / 2f
            // Grid hairlines
            for (i in 1..3) {
                val y = size.height * (i / 4f)
                drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, y), Offset(size.width, y), 1f)
            }
            for (i in 1..7) {
                val x = size.width * (i / 8f)
                drawLine(Color.White.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, size.height), 1f)
            }
            drawLine(chassis.lcdTextDim.copy(alpha = 0.35f), Offset(0f, midY), Offset(size.width, midY), 1.2f)

            val samples = telemetry.scopeSamples
            if (samples.isNotEmpty()) {
                val path = Path()
                val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
                for (i in samples.indices) {
                    val x = i * stepX
                    val y = midY - (samples[i].coerceIn(-1f, 1f) * midY * 0.88f)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = chassis.lcdText,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
fun SpectrumAnalyzerCard(
    telemetry: AudioTelemetry,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0A0A0D))
            .border(1.dp, chassis.chassisBevel.copy(alpha = 0.5f), shape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("SPECTRUM ANALYZER", style = MaterialTheme.typography.labelMedium, color = SilkScreenDim)
            Text(
                "RMS ${(telemetry.rms * 100).toInt()}% · CORR ${"%.2f".format(telemetry.correlation)}",
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 10.sp,
                color = chassis.secondaryLed
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF050708))
        ) {
            val bands = telemetry.spectrumBands
            if (bands.isNotEmpty()) {
                val gap = 3.dp.toPx()
                val bw = ((size.width - gap * (bands.size - 1)) / bands.size).coerceAtLeast(2f)
                for (i in bands.indices) {
                    val v = bands[i].coerceIn(0.03f, 1f)
                    val h = size.height * v
                    val x = i * (bw + gap)
                    val color = when {
                        v > 0.82f -> Color(0xFFFF4B5C)
                        v > 0.55f -> chassis.secondaryLed
                        else -> chassis.lcdText
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, size.height - h),
                        size = Size(bw, h),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
fun StereoVuStrip(
    peakL: Float,
    peakR: Float,
    rms: Float,
    correlation: Float,
    cpuLoadPct: Float,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0A0A0D))
            .border(1.dp, chassis.chassisBevel.copy(alpha = 0.45f), shape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        MeterRow("L", peakL, chassis.lcdText)
        MeterRow("R", peakR, chassis.lcdText)
        MeterRow("RMS", rms, chassis.secondaryLed)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "PHASE ${"%.2f".format(correlation)}",
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 10.sp,
                color = SilkScreenDim
            )
            Text(
                "CPU ${"%.0f".format(cpuLoadPct)}%",
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 10.sp,
                color = if (cpuLoadPct > 75f) Color(0xFFFF4B5C) else SilkScreenWhite
            )
        }
    }
}

@Composable
private fun MeterRow(label: String, level: Float, fill: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            label,
            fontFamily = ShareTechMonoFontFamily,
            fontSize = 10.sp,
            color = SilkScreenDim,
            modifier = Modifier.padding(end = 2.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF1E1A1C))
        ) {
            val w = level.coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(w)
                    .background(if (w > 0.88f) Color(0xFFFF4B5C) else fill, RoundedCornerShape(3.dp))
            )
        }
        Text(
            "${(level * 100).toInt()}%",
            fontFamily = ShareTechMonoFontFamily,
            fontSize = 9.sp,
            color = SilkScreenWhite
        )
    }
}
