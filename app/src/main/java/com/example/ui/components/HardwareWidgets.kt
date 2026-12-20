package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LedOff
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.MetalBezel
import com.example.ui.theme.MetalRim
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenDim
import com.example.ui.theme.SilkScreenWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Brushed metallic crimson/obsidian synthesizer chassis backdrop with subtle hairline grain. */
@Composable
fun SynthChassisBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val chassis = LocalSynthChassis.current
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        chassis.chassisTop,
                        chassis.chassisMid,
                        chassis.chassisBottom
                    )
                )
            )
            .drawBehind {
                // Subtle brushed horizontal anodized metal lines
                val step = 4f
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = Color.White.copy(alpha = if (((y / step).toInt() % 3) == 0) 0.032f else 0.012f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += step
                }
                // Top bevel metallic specular highlight
                drawLine(
                    color = chassis.chassisBevel.copy(alpha = 0.65f),
                    start = Offset(0f, 1f),
                    end = Offset(size.width, 1f),
                    strokeWidth = 2f
                )
            }
    ) {
        content()
    }
}

/** Realistic backlit dot-matrix LCD synthesizer readout. */
@Composable
fun SynthLcdDisplay(
    toneName: String,
    toneNumber: Int,
    categoryShort: String,
    presetName: String,
    octaveShift: Int,
    transpose: Int,
    bpm: Int,
    volumePct: Int,
    polyVoices: Int,
    maxPoly: Int,
    activeFxTags: List<String>,
    midiStatus: String,
    detectedChord: String,
    isRecording: Boolean,
    peakLevel: Float,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val chassis = LocalSynthChassis.current
    val shape = RoundedCornerShape(8.dp)

    Box(
        modifier = modifier
            .shadow(4.dp, shape)
            .clip(shape)
            .background(Color(0xFF060607))
            .border(1.5.dp, MetalRim.copy(alpha = 0.65f), shape)
            .padding(3.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        chassis.lcdBg,
                        chassis.lcdBg.copy(red = chassis.lcdBg.red * 0.78f, green = chassis.lcdBg.green * 0.85f)
                    )
                )
            )
            .drawBehind {
                // Scanline matrix subtle grid
                var y = 0f
                while (y < size.height) {
                    drawLine(Color.Black.copy(alpha = 0.14f), Offset(0f, y), Offset(size.width, y), 1f)
                    y += 3f
                }
            }
            .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = if (compact) 5.dp else 8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)) {
            // Top telemetry bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$categoryShort ${toneNumber.toString().padStart(3, '0')}",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = if (compact) 9.sp else 11.sp,
                        color = chassis.lcdTextDim
                    )
                    if (isRecording) {
                        Text(
                            text = "● REC",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = if (compact) 9.sp else 11.sp,
                            color = Color(0xFFFF4B5C)
                        )
                    }
                    Text(
                        text = if (midiStatus.startsWith("Connected")) "MIDI:ON" else "MIDI:--",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = if (compact) 9.sp else 10.sp,
                        color = if (midiStatus.startsWith("Connected")) Color(0xFF2CE58A) else chassis.lcdTextDim
                    )
                }
                Text(
                    text = "CH:$detectedChord",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = if (compact) 9.sp else 11.sp,
                    color = chassis.lcdText.copy(alpha = 0.9f),
                    maxLines = 1
                )
            }

            // Main Patch / Tone readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = toneName.uppercase(),
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = if (compact) 15.sp else 20.sp,
                    fontWeight = FontWeight.Normal,
                    color = chassis.lcdText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                // Mini stereo VU bar
                Box(
                    modifier = Modifier
                        .width(if (compact) 38.dp else 54.dp)
                        .height(8.dp)
                        .background(chassis.lcdTextDim.copy(alpha = 0.25f), RoundedCornerShape(2.dp))
                ) {
                    val fillW = peakLevel.coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fillW)
                            .background(
                                if (fillW > 0.85f) Color(0xFFFF4B5C) else chassis.lcdText,
                                RoundedCornerShape(2.dp)
                            )
                    )
                }
            }

            if (!compact) {
                Text(
                    text = "PRESET: ${presetName.uppercase()}",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 10.sp,
                    color = chassis.lcdTextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bottom numeric parameters strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "OCT:${if (octaveShift >= 0) "+" else ""}$octaveShift  TRN:${if (transpose >= 0) "+" else ""}$transpose  BPM:$bpm",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = if (compact) 9.sp else 10.sp,
                    color = chassis.lcdText.copy(alpha = 0.86f)
                )
                Text(
                    text = "VOL:$volumePct  P:$polyVoices/$maxPoly",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = if (compact) 9.sp else 10.sp,
                    color = chassis.lcdText.copy(alpha = 0.86f)
                )
            }

            if (!compact && activeFxTags.isNotEmpty()) {
                Text(
                    text = "FX: ${activeFxTags.joinToString(" · ")}",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 9.sp,
                    color = chassis.lcdTextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Tactile physical rubberized synthesizer button with integrated LED indicator. */
@Composable
fun HardwareLedButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ledColor: Color? = null,
    testTag: String? = null
) {
    val chassis = LocalSynthChassis.current
    val resolvedLed = ledColor ?: chassis.accentLed
    val currentLed by animateColorAsState(
        targetValue = if (active) resolvedLed else LedOff,
        label = "led"
    )
    val bgColor = if (active) Color(0xFF33292B) else Color(0xFF1D1718)
    val shape = RoundedCornerShape(6.dp)

    Box(
        modifier = modifier
            .height(48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clip(shape)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .shadow(if (active) 1.dp else 3.dp, shape)
                .clip(shape)
                .background(bgColor)
                .border(1.dp, if (active) resolvedLed.copy(alpha = 0.7f) else MetalRim.copy(alpha = 0.45f), shape)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // LED pill bar
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(currentLed)
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = if (active) SilkScreenWhite else SilkScreenDim,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Realistic rotary DSP knob with drag gesture and illuminated position arc. */
@Composable
fun SynthRotaryKnob(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    knobSize: Dp = 52.dp,
    accentColor: Color? = null,
    displayValue: String = "${(value * 100).toInt()}"
) {
    val chassis = LocalSynthChassis.current
    val arcColor = accentColor ?: chassis.secondaryLed

    Column(
        modifier = modifier
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(knobSize.coerceAtLeast(48.dp))
                .pointerInput(label) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = -dragAmount.y / 140f
                        onValueChange((value + delta).coerceIn(0f, 1f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(knobSize)) {
                val stroke = 4.dp.toPx()
                val pad = stroke + 2.dp.toPx()
                val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                val topLeft = Offset(pad, pad)

                // Background track arc (135 deg to 405 deg)
                drawArc(
                    color = Color(0xFF332A2C),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                // Active value arc
                drawArc(
                    color = arcColor,
                    startAngle = 135f,
                    sweepAngle = 270f * value.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )

                // Metallic cap circle
                val capRadius = (size.minDimension - pad * 2) * 0.37f
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF4F4648), Color(0xFF1A1617)),
                        center = Offset(cx - capRadius * 0.25f, cy - capRadius * 0.25f),
                        radius = capRadius * 1.4f
                    ),
                    radius = capRadius,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color(0xFF6E6366),
                    radius = capRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx())
                )

                // Indicator tick
                val angleRad = ((135f + 270f * value.coerceIn(0f, 1f)) * PI / 180.0)
                val ix = cx + cos(angleRad).toFloat() * (capRadius * 0.72f)
                val iy = cy + sin(angleRad).toFloat() * (capRadius * 0.72f)
                drawLine(
                    color = Color.White,
                    start = Offset(cx + cos(angleRad).toFloat() * (capRadius * 0.25f), cy + sin(angleRad).toFloat() * (capRadius * 0.25f)),
                    end = Offset(ix, iy),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = SilkScreenDim,
            maxLines = 1
        )
        Text(
            text = displayValue,
            fontFamily = ShareTechMonoFontFamily,
            fontSize = 10.sp,
            color = SilkScreenWhite
        )
    }
}

/** Vertical hardware linear fader for Sound Modifier panel. */
@Composable
fun SynthVerticalFader(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 84.dp,
    accentColor: Color? = null
) {
    val chassis = LocalSynthChassis.current
    val color = accentColor ?: chassis.secondaryLed

    Column(
        modifier = modifier.width(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(height)
                .pointerInput(label) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = -dragAmount.y / size.height.toFloat()
                        onValueChange((value + delta).coerceIn(0f, 1f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxHeight().width(32.dp)) {
                val cx = size.width / 2f
                val top = 8.dp.toPx()
                val bottom = size.height - 8.dp.toPx()
                val travel = (bottom - top).coerceAtLeast(1f)

                // Slot rail
                drawRoundRect(
                    color = Color(0xFF0A0809),
                    topLeft = Offset(cx - 2.5.dp.toPx(), top),
                    size = Size(5.dp.toPx(), travel),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
                // Illuminated level fill
                val thumbY = bottom - travel * value.coerceIn(0f, 1f)
                drawRoundRect(
                    color = color.copy(alpha = 0.75f),
                    topLeft = Offset(cx - 1.5.dp.toPx(), thumbY),
                    size = Size(3.dp.toPx(), bottom - thumbY),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
                // Scale hash ticks
                for (i in 0..4) {
                    val ty = top + travel * (i / 4f)
                    drawLine(Color.White.copy(alpha = 0.22f), Offset(2.dp.toPx(), ty), Offset(cx - 6.dp.toPx(), ty), 1f)
                    drawLine(Color.White.copy(alpha = 0.22f), Offset(cx + 6.dp.toPx(), ty), Offset(size.width - 2.dp.toPx(), ty), 1f)
                }
                // Fader cap
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF5A5154), Color(0xFF231E20), Color(0xFF423A3C))),
                    topLeft = Offset(cx - 12.dp.toPx(), thumbY - 7.dp.toPx()),
                    size = Size(24.dp.toPx(), 14.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
                drawLine(
                    color = Color.White,
                    start = Offset(cx - 9.dp.toPx(), thumbY),
                    end = Offset(cx + 9.dp.toPx(), thumbY),
                    strokeWidth = 1.8.dp.toPx()
                )
            }
        }
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontSize = 9.sp,
            color = SilkScreenDim,
            maxLines = 1
        )
    }
}

/** Realistic Pitch Bend (spring-back) or Modulation wheel. */
@Composable
fun SynthControlWheel(
    label: String,
    value: Float, // for pitch: -1..1, for mod: 0..1
    isPitchBend: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 84.dp
) {
    val chassis = LocalSynthChassis.current
    val normalized = if (isPitchBend) (value + 1f) / 2f else value

    Column(
        modifier = modifier.width(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(height)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0A0809))
                .border(1.dp, MetalBezel, RoundedCornerShape(8.dp))
                .pointerInput(label) {
                    detectDragGestures(
                        onDragEnd = { if (isPitchBend) onValueChange(0f) },
                        onDragCancel = { if (isPitchBend) onValueChange(0f) }
                    ) { change, dragAmount ->
                        change.consume()
                        val delta = -dragAmount.y / size.height.toFloat() * (if (isPitchBend) 2.2f else 1.2f)
                        val next = if (isPitchBend) (value + delta).coerceIn(-1f, 1f) else (value + delta).coerceIn(0f, 1f)
                        onValueChange(next)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(4.dp)) {
                val h = size.height
                val w = size.width
                // Curved ribbed wheel body
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF0E0C0D), Color(0xFF3E383A), Color(0xFF0E0C0D))
                    ),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
                val ribStep = 7.dp.toPx()
                val offset = ((1f - normalized) * 18.dp.toPx()) % ribStep
                var y = offset
                while (y < h) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.14f),
                        start = Offset(3.dp.toPx(), y),
                        end = Offset(w - 3.dp.toPx(), y),
                        strokeWidth = 1.dp.toPx()
                    )
                    y += ribStep
                }
                // Glowing position stripe
                val indicatorY = h * (1f - normalized.coerceIn(0f, 1f))
                drawRoundRect(
                    color = if (isPitchBend) chassis.accentLed else chassis.secondaryLed,
                    topLeft = Offset(2.dp.toPx(), indicatorY - 2.dp.toPx()),
                    size = Size(w - 4.dp.toPx(), 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontSize = 8.sp,
            color = SilkScreenDim,
            maxLines = 1
        )
    }
}
