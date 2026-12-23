package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.MusicTheory
import com.example.audio.PianoLesson
import com.example.audio.SynthCatalog
import com.example.data.PracticeRecordEntity
import com.example.ui.SynthUiState
import com.example.ui.components.HardwareLedButton
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenDim
import com.example.ui.theme.SilkScreenWhite

@Composable
fun AcademyScreen(
    uiState: SynthUiState,
    practiceRecords: List<PracticeRecordEntity>,
    onStartLesson: (PianoLesson) -> Unit,
    onStopLesson: () -> Unit,
    onPlayDemo: () -> Unit,
    onSetPracticeSpeed: (Float) -> Unit,
    onStartTrainer: (String) -> Unit,
    onReplayTrainer: () -> Unit,
    onSubmitTrainerAnswer: (String) -> Unit,
    onKeyTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    var levelFilter by remember { mutableStateOf("All") }
    val active = uiState.activeLesson
    val lessons = remember(levelFilter) {
        if (levelFilter == "All") SynthCatalog.lessons
        else SynthCatalog.lessons.filter { it.level == levelFilter }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("PIANO ACADEMY", style = MaterialTheme.typography.titleLarge, color = chassis.screenTitleColor)
                Text("Interactive sight-reading, chords & ear trainers", style = MaterialTheme.typography.bodySmall, color = chassis.screenSubTextColor)
            }
            Icon(Icons.Default.School, contentDescription = "Piano Academy", tint = chassis.secondaryLed)
        }

        uiState.lessonCompletedBanner?.let { banner ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B3A24)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = Color(0xFF69F0AE))
                    Text(banner, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Active Lesson Staff Viewer + Practice Keybed
        if (active != null) {
            val targetMidi = active.targetNotes.getOrNull(uiState.lessonStepIdx) ?: 60
            val attempts = (uiState.lessonHits + uiState.lessonMisses).coerceAtLeast(1)
            val acc = (uiState.lessonHits * 100) / attempts

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, chassis.secondaryLed.copy(alpha = 0.65f), RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF121014))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(active.title, style = MaterialTheme.typography.titleMedium, color = SilkScreenWhite)
                            Text(
                                "Step ${uiState.lessonStepIdx + 1}/${active.targetNotes.size} · Target: ${MusicTheory.noteName(targetMidi)} · Acc: $acc%",
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 11.sp,
                                color = chassis.lcdText
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = onPlayDemo,
                                modifier = Modifier.height(48.dp).testTag("lesson_demo_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = chassis.accentLed)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Play lesson demo")
                                Text("DEMO")
                            }
                            OutlinedButton(onClick = onStopLesson, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Exit lesson")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Practice Speed ${"%.2f".format(uiState.practiceSpeedRatio)}x",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 11.sp,
                            color = SilkScreenDim
                        )
                        Slider(
                            value = uiState.practiceSpeedRatio,
                            onValueChange = onSetPracticeSpeed,
                            valueRange = 0.5f..1.5f,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Treble Staff Notation Canvas
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFAF6EE))
                    ) {
                        val staffTop = size.height * 0.24f
                        val lineGap = 13.dp.toPx()
                        for (i in 0..4) {
                            val y = staffTop + i * lineGap
                            drawLine(Color(0xFF2B2622), Offset(18f, y), Offset(size.width - 18f, y), 1.6f)
                        }
                        val noteCount = active.targetNotes.size.coerceAtLeast(1)
                        val xSpacing = (size.width - 64f) / noteCount.coerceAtLeast(1)
                        val e4Step = MusicTheory.midiToStaffStep(64)
                        active.targetNotes.forEachIndexed { idx, midi ->
                            val stepFromE4 = MusicTheory.midiToStaffStep(midi) - e4Step
                            val bottomLineY = staffTop + 4 * lineGap
                            val y = bottomLineY - stepFromE4 * (lineGap / 2f)
                            val x = 36f + idx * xSpacing
                            val color = when {
                                idx < uiState.lessonStepIdx -> Color(0xFF2E7D32)
                                idx == uiState.lessonStepIdx -> Color(0xFFD50000)
                                else -> Color(0xFF2B2622)
                            }
                            drawCircle(color = color, radius = 6.5.dp.toPx(), center = Offset(x, y.coerceIn(10f, size.height - 10f)))
                            if (midi <= 60) {
                                drawLine(color, Offset(x - 10.dp.toPx(), y), Offset(x + 10.dp.toPx(), y), 1.6f)
                            }
                        }
                    }

                    Text("Tap matching note below or play on external MIDI / Keyboard:", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(60, 62, 64, 65, 67, 69, 71, 72).forEach { midi ->
                            val isTarget = midi == targetMidi || (midi % 12) == (targetMidi % 12)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(60.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isTarget) chassis.accentLed else Color(0xFFF3EFEA))
                                    .border(1.dp, Color.Black, RoundedCornerShape(6.dp))
                                    .clickable { onKeyTap(midi) },
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Text(
                                    MusicTheory.pitchClassName(midi),
                                    color = if (isTarget) Color.White else Color.Black,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Interactive Note, Chord & Scale Recognition Trainers
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, chassis.chassisBevel.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141112))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("INTERACTIVE EAR & THEORY TRAINERS", style = MaterialTheme.typography.titleSmall, color = chassis.secondaryLed)
                    Text(
                        "${uiState.trainerScore}/${uiState.trainerAttempts}",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 11.sp,
                        color = chassis.lcdText
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("NOTES" to "Note Quiz", "CHORDS" to "Chord Drill", "SCALES" to "Scale Drill").forEach { (mode, label) ->
                        HardwareLedButton(
                            label = label,
                            active = uiState.trainerMode == mode && uiState.trainerTargetNotes.isNotEmpty(),
                            onClick = { onStartTrainer(mode) },
                            modifier = Modifier.weight(1f),
                            testTag = "trainer_${mode.lowercase()}"
                        )
                    }
                }
                if (uiState.trainerQuestionPrompt.isNotBlank()) {
                    Text(uiState.trainerQuestionPrompt, style = MaterialTheme.typography.bodyMedium, color = SilkScreenWhite)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onReplayTrainer, modifier = Modifier.height(48.dp)) {
                            Text("REPLAY")
                        }
                        Button(onClick = { onStartTrainer(uiState.trainerMode) }, modifier = Modifier.height(48.dp)) {
                            Text("NEXT")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        uiState.trainerChoices.forEach { choice ->
                            OutlinedButton(
                                onClick = { onSubmitTrainerAnswer(choice) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(choice, maxLines = 1)
                            }
                        }
                    }
                    uiState.trainerFeedback?.let { fb ->
                        Text(
                            fb,
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 11.sp,
                            color = if (fb.startsWith("Correct")) Color(0xFF69F0AE) else Color(0xFFFFB74D)
                        )
                    }
                } else {
                    Text("Select Note Quiz, Chord Drill, or Scale Drill above to start interactive training.", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                }
            }
        }

        // Level filter
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("All", "Beginner", "Intermediate", "Advanced").forEach { lvl ->
                HardwareLedButton(
                    label = lvl.take(5),
                    active = levelFilter == lvl,
                    onClick = { levelFilter = lvl },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Lesson Catalog
        lessons.forEach { lesson ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141112))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lesson.title, color = SilkScreenWhite, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${lesson.level} · ${lesson.hand} Hand · ${lesson.focus} · ${lesson.bpm} BPM",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 10.sp,
                            color = chassis.lcdTextDim
                        )
                    }
                    Button(
                        onClick = { onStartLesson(lesson) },
                        modifier = Modifier.height(48.dp).testTag("start_${lesson.id}"),
                        colors = ButtonDefaults.buttonColors(containerColor = chassis.accentLed)
                    ) {
                        Text("START")
                    }
                }
            }
        }

        // Practice History
        if (practiceRecords.isNotEmpty()) {
            Text("PRACTICE HISTORY", style = MaterialTheme.typography.titleSmall, color = chassis.secondaryLed)
            practiceRecords.take(8).forEach { rec ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF181416))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(rec.title, color = SilkScreenWhite, style = MaterialTheme.typography.bodyMedium)
                    Text("${rec.accuracyPct}% · ${rec.durationSec}s", fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, color = chassis.lcdText)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
