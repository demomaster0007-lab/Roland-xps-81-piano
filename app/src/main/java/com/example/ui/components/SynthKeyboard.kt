package com.example.ui.components

import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.KeyboardLayout
import com.example.audio.MusicTheory
import com.example.audio.MusicalScale
import com.example.audio.PlayMode
import com.example.ui.theme.BlackKeyBody
import com.example.ui.theme.BlackKeyHighlight
import com.example.ui.theme.BlackKeyPressed
import com.example.ui.theme.BlackKeyTop
import com.example.ui.theme.ChordGuideAccent
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.SplitLowerAccent
import com.example.ui.theme.SplitUpperAccent
import com.example.ui.theme.WhiteKeyFace
import com.example.ui.theme.WhiteKeyPressed
import com.example.ui.theme.WhiteKeyShadow
import com.example.ui.theme.WhiteKeyTop

/**
 * True multi-touch polyphonic piano keybed with realistic 3D shading, velocity sensitivity
 * mapped to vertical touch depth, glissando drag support, Split zone indicators, Scale Lock
 * highlights, and AI Chord Guide illumination.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SynthKeyboard(
    layout: KeyboardLayout,
    activeNotes: Set<Int>,
    playMode: PlayMode,
    splitNote: Int,
    scaleLock: MusicalScale,
    scaleRootPc: Int,
    guideNotes: Set<Int>,
    keyWidthScale: Float,
    visibleKeysTarget: Int = 0,
    showLabels: Boolean,
    hapticEnabled: Boolean,
    scrollRequestKey: Int = -1,
    onNoteDown: (midiNote: Int, velocity: Float) -> Unit,
    onNoteUp: (midiNote: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val chassis = LocalSynthChassis.current
    val scrollState = rememberScrollState()

    val startMidi = layout.startMidi
    val endMidi = startMidi + layout.keyCount - 1
    val whiteMidiList = remember(startMidi, endMidi) {
        (startMidi..endMidi).filter { !MusicTheory.isBlackKey(it) }
    }
    val pointerToNote = remember { mutableStateMapOf<Int, Int>() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0607))
    ) {
        val targetWhiteCount = if (visibleKeysTarget > 0) {
            (visibleKeysTarget * 7f / 12f).coerceIn(7f, whiteMidiList.size.toFloat())
        } else 0f
        val whiteKeyWidthDp = if (targetWhiteCount > 0f) {
            (maxWidth / targetWhiteCount).coerceIn(10.dp, 88.dp)
        } else {
            (38f * keyWidthScale).dp
        }
        val totalWidthDp = whiteKeyWidthDp * whiteMidiList.size
        val whiteKeyWidthPx = with(density) { whiteKeyWidthDp.toPx() }

        // Scroll to C3/C4 center region on initial mount, layout switch, or zoom change
        LaunchedEffect(layout, scrollRequestKey, visibleKeysTarget, whiteKeyWidthPx) {
            val targetMidi = if (scrollRequestKey > 0) scrollRequestKey else 60
            val idx = whiteMidiList.indexOfFirst { it >= targetMidi }.coerceAtLeast(0)
            val px = (idx * whiteKeyWidthPx - (with(density) { maxWidth.toPx() } * 0.38f)).toInt().coerceAtLeast(0)
            scrollState.scrollTo(px)
        }

        val keybedHeight = maxHeight
        val keybedHeightPx = with(density) { keybedHeight.toPx() }
        val blackKeyHeightPx = keybedHeightPx * 0.60f
        val blackKeyWidthPx = whiteKeyWidthPx * 0.62f

        fun hitTestNote(x: Float, y: Float): Int? {
            if (x < 0f || y < 0f || y > keybedHeightPx) return null
            // Check black keys first because they overlap white keys
            if (y <= blackKeyHeightPx) {
                for (i in 0 until whiteMidiList.size - 1) {
                    val midi = whiteMidiList[i]
                    val nextMidi = midi + 1
                    if (nextMidi <= endMidi && MusicTheory.isBlackKey(nextMidi)) {
                        val bx = (i + 1) * whiteKeyWidthPx - blackKeyWidthPx / 2f
                        if (x >= bx && x <= bx + blackKeyWidthPx) {
                            return nextMidi
                        }
                    }
                }
            }
            val whiteIdx = (x / whiteKeyWidthPx).toInt()
            return whiteMidiList.getOrNull(whiteIdx)
        }

        val textPaint = remember(density) {
            android.graphics.Paint().apply {
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = with(density) { 10.sp.toPx() }
                color = android.graphics.Color.argb(180, 75, 65, 62)
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(scrollState, enabled = false) // Scrolling controlled via dedicated scrollbar rail so multi-touch glissando works flawlessly!
        ) {
            Canvas(
                modifier = Modifier
                    .width(totalWidthDp)
                    .fillMaxHeight()
                    .pointerInteropFilter { event ->
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                                val pi = event.actionIndex
                                val pid = event.getPointerId(pi)
                                val x = event.getX(pi)
                                val y = event.getY(pi)
                                val note = hitTestNote(x, y)
                                if (note != null) {
                                    pointerToNote[pid] = note
                                    val vel = ((y / keybedHeightPx).coerceIn(0.2f, 1.0f))
                                    onNoteDown(note, vel)
                                    if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                }
                                true
                            }
                            MotionEvent.ACTION_MOVE -> {
                                // Smooth multi-touch glissando across keys
                                for (pi in 0 until event.pointerCount) {
                                    val pid = event.getPointerId(pi)
                                    val x = event.getX(pi)
                                    val y = event.getY(pi)
                                    val newNote = hitTestNote(x, y)
                                    val oldNote = pointerToNote[pid]
                                    if (newNote != oldNote) {
                                        if (oldNote != null) onNoteUp(oldNote)
                                        if (newNote != null) {
                                            pointerToNote[pid] = newNote
                                            val vel = ((y / keybedHeightPx).coerceIn(0.25f, 1.0f))
                                            onNoteDown(newNote, vel)
                                        } else {
                                            pointerToNote.remove(pid)
                                        }
                                    }
                                }
                                true
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                                val pi = event.actionIndex
                                val pid = event.getPointerId(pi)
                                val old = pointerToNote.remove(pid)
                                if (old != null) onNoteUp(old)
                                true
                            }
                            MotionEvent.ACTION_CANCEL -> {
                                pointerToNote.values.toList().forEach { onNoteUp(it) }
                                pointerToNote.clear()
                                true
                            }
                            else -> false
                        }
                    }
            ) {
                val h = size.height
                val bh = h * 0.60f

                // 1. Draw White Keys
                whiteMidiList.forEachIndexed { i, midi ->
                    val x = i * whiteKeyWidthPx
                    val pressed = midi in activeNotes
                    val inScale = scaleLock != MusicalScale.CHROMATIC && MusicTheory.isInScale(midi, scaleRootPc, scaleLock)
                    val isGuide = midi in guideNotes
                    val isLowerSplit = playMode == PlayMode.SPLIT && midi < splitNote

                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = if (pressed) {
                                listOf(WhiteKeyPressed, WhiteKeyShadow)
                            } else {
                                listOf(WhiteKeyTop, WhiteKeyFace, Color(0xFFDFD8CE))
                            },
                            startY = 0f,
                            endY = h
                        ),
                        topLeft = Offset(x + 0.8f, 0f),
                        size = Size(whiteKeyWidthPx - 1.6f, h - if (pressed) 1f else 4f)
                    )
                    // Pressed front shadow lip
                    drawRect(
                        color = if (pressed) chassis.accentLed.copy(alpha = 0.45f) else Color(0xFFADA499),
                        topLeft = Offset(x + 0.8f, h - if (pressed) 4f else 6f),
                        size = Size(whiteKeyWidthPx - 1.6f, if (pressed) 4f else 6f)
                    )

                    // Top felt crimson strip (signature hardware synth detail!)
                    drawRect(
                        color = Color(0xFF8C101C),
                        topLeft = Offset(x, 0f),
                        size = Size(whiteKeyWidthPx, 4.dp.toPx())
                    )

                    // Split zone bar indicator
                    if (playMode == PlayMode.SPLIT) {
                        drawRect(
                            color = if (isLowerSplit) SplitLowerAccent else SplitUpperAccent,
                            topLeft = Offset(x + 1f, 4.dp.toPx()),
                            size = Size(whiteKeyWidthPx - 2f, 3.dp.toPx())
                        )
                    }

                    // Scale lock / AI chord guide dot
                    if (isGuide) {
                        drawCircle(
                            color = ChordGuideAccent,
                            radius = 6.dp.toPx(),
                            center = Offset(x + whiteKeyWidthPx / 2f, h - 28.dp.toPx())
                        )
                    } else if (inScale) {
                        drawCircle(
                            color = chassis.secondaryLed.copy(alpha = 0.65f),
                            radius = 3.dp.toPx(),
                            center = Offset(x + whiteKeyWidthPx / 2f, h - 26.dp.toPx())
                        )
                    }

                    if (pressed) {
                        drawRect(
                            color = chassis.accentLed.copy(alpha = 0.22f),
                            topLeft = Offset(x + 0.8f, 4.dp.toPx()),
                            size = Size(whiteKeyWidthPx - 1.6f, h - 8.dp.toPx())
                        )
                    }

                    // Key label (highlight C notes prominently)
                    if (showLabels && (midi % 12 == 0 || midi == splitNote || isGuide)) {
                        textPaint.color = if (midi % 12 == 0) {
                            android.graphics.Color.argb(220, 140, 18, 30)
                        } else {
                            android.graphics.Color.argb(160, 60, 52, 50)
                        }
                        drawContext.canvas.nativeCanvas.drawText(
                            MusicTheory.noteName(midi),
                            x + whiteKeyWidthPx / 2f,
                            h - 10.dp.toPx(),
                            textPaint
                        )
                    }
                }

                // 2. Draw Black Keys with 3D beveled sheen
                for (i in 0 until whiteMidiList.size - 1) {
                    val nextMidi = whiteMidiList[i] + 1
                    if (nextMidi <= endMidi && MusicTheory.isBlackKey(nextMidi)) {
                        val bx = (i + 1) * whiteKeyWidthPx - blackKeyWidthPx / 2f
                        val pressed = nextMidi in activeNotes
                        val isGuide = nextMidi in guideNotes
                        val inScale = scaleLock != MusicalScale.CHROMATIC && MusicTheory.isInScale(nextMidi, scaleRootPc, scaleLock)

                        drawBlackKey(
                            x = bx,
                            width = blackKeyWidthPx,
                            height = bh,
                            pressed = pressed,
                            isGuide = isGuide,
                            inScale = inScale,
                            accent = chassis.accentLed,
                            scaleAccent = chassis.secondaryLed
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawBlackKey(
    x: Float,
    width: Float,
    height: Float,
    pressed: Boolean,
    isGuide: Boolean,
    inScale: Boolean,
    accent: Color,
    scaleAccent: Color
) {
    // Drop shadow onto white keys
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(x + 2.dp.toPx(), 2.dp.toPx()),
        size = Size(width, height + 2.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    // Main ebony body
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = if (pressed) listOf(BlackKeyPressed, Color(0xFF14090B)) else listOf(BlackKeyTop, BlackKeyBody),
            startY = 0f,
            endY = height
        ),
        topLeft = Offset(x, 0f),
        size = Size(width, height - if (pressed) 1.dp.toPx() else 0f),
        cornerRadius = CornerRadius(3.5.dp.toPx())
    )
    // Specular beveled ridge
    drawRoundRect(
        color = if (pressed) accent.copy(alpha = 0.6f) else BlackKeyHighlight.copy(alpha = 0.55f),
        topLeft = Offset(x + 2.5.dp.toPx(), 4.dp.toPx()),
        size = Size(width - 5.dp.toPx(), height - 16.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx()),
        style = Stroke(width = 1.dp.toPx())
    )
    if (isGuide) {
        drawCircle(
            color = ChordGuideAccent,
            radius = 5.dp.toPx(),
            center = Offset(x + width / 2f, height - 13.dp.toPx())
        )
    } else if (inScale) {
        drawCircle(
            color = scaleAccent.copy(alpha = 0.8f),
            radius = 2.5.dp.toPx(),
            center = Offset(x + width / 2f, height - 11.dp.toPx())
        )
    }
}

/** Interactive mini range scrollbar so players can smoothly pan 49/61/76/88 keys with one thumb. */
@Composable
fun KeyboardOctaveMiniMap(
    layout: KeyboardLayout,
    activeNotes: Set<Int>,
    onSelectCenterMidi: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val startMidi = layout.startMidi
    val totalKeys = layout.keyCount
    val shape = RoundedCornerShape(4.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
            .background(Color(0xFF140D0E), shape)
            .border(1.dp, Color(0xFF3E3537), shape)
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInteropFilter { event ->
                    if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
                        val ratio = (event.x / widthPx).coerceIn(0f, 1f)
                        val target = startMidi + (ratio * (totalKeys - 1)).toInt()
                        onSelectCenterMidi(target)
                        true
                    } else false
                }
        ) {
            val kw = size.width / totalKeys.toFloat()
            for (i in 0 until totalKeys) {
                val midi = startMidi + i
                val isBlack = MusicTheory.isBlackKey(midi)
                val isActive = midi in activeNotes
                drawRect(
                    color = when {
                        isActive -> chassis.accentLed
                        isBlack -> Color(0xFF282224)
                        else -> Color(0xFF8C7D80)
                    },
                    topLeft = Offset(i * kw + 0.5f, 3f),
                    size = Size((kw - 1f).coerceAtLeast(1f), size.height - 6f)
                )
            }
        }
    }
}
