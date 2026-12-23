package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.MusicTheory
import com.example.audio.MusicalScale
import com.example.ui.AiComposerUiState
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.components.HardwareLedButton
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

@Composable
fun AiStudioScreen(
    state: SynthUiState,
    aiState: AiComposerUiState,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    var selectedMode by remember { mutableStateOf("Chord Progression") }
    var selectedKey by remember { mutableStateOf("C") }
    var selectedScale by remember { mutableStateOf(MusicalScale.MAJOR) }
    var selectedMood by remember { mutableStateOf("Bollywood Ballad") }
    var customPrompt by remember { mutableStateOf("") }

    val moods = listOf("Bollywood Ballad", "Cinematic Epic", "Worship Ambient", "Jazz Lounge", "Pop Anthem", "Classical Raga", "EDM Drop", "Lo-Fi Chill")
    val modes = listOf(
        "Chord Progression",
        "Melody Phrase",
        "Bassline",
        "Drum Pattern",
        "Arrangement",
        "Sound Design",
        "Instrument Rec",
        "Theory Q&A",
        "Preset Search",
        "Practice Feedback"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("AI CHORD & MELODY STUDIO", style = MaterialTheme.typography.headlineMedium, color = chassis.screenTitleColor)
                Text(
                    "DETECTED CHORD: ${state.detectedChord} · SCALE: ${state.detectedScales.firstOrNull() ?: "--"}",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 10.sp,
                    color = chassis.screenSubTextColor
                )
            }
        }

        // AI Composer Prompt Controls
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(PanelMatte)
                    .border(1.dp, LedCyanOn.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("AI STUDIO MODE", style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    modes.forEach { m ->
                        HardwareLedButton(
                            label = m,
                            active = selectedMode == m,
                            onClick = { selectedMode = m },
                            ledColor = LedCyanOn,
                            modifier = Modifier.width(126.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = customPrompt,
                    onValueChange = { customPrompt = it },
                    label = { Text("Ask anything or describe a vibe (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ai_custom_prompt_input")
                )

                Text("KEY SIGNATURE", style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MusicTheory.noteNames.forEach { k ->
                        val active = selectedKey == k
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) CrimsonBright else Color(0xFF1A1415))
                                .border(1.dp, if (active) Color.White.copy(alpha = 0.5f) else MetalBezel, RoundedCornerShape(6.dp))
                                .clickable { selectedKey = k },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(k, style = MaterialTheme.typography.labelLarge, color = SilkScreenWhite)
                        }
                    }
                }

                Text("STYLE / MOOD", style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    moods.forEach { mood ->
                        val active = selectedMood == mood
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) LedCyanOn.copy(alpha = 0.25f) else Color(0xFF1A1415))
                                .border(1.dp, if (active) LedCyanOn else MetalBezel, RoundedCornerShape(6.dp))
                                .clickable { selectedMood = mood }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(mood, style = MaterialTheme.typography.labelMedium, color = SilkScreenWhite)
                        }
                    }
                }

                Button(
                    onClick = {
                        viewModel.generateAiComposition(
                            selectedMode,
                            selectedKey,
                            selectedScale.label,
                            selectedMood,
                            customPrompt.trim()
                        )
                    },
                    enabled = aiState !is AiComposerUiState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonBright),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generate_ai_btn")
                ) {
                    if (aiState is AiComposerUiState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("COMPOSING...")
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("GENERATE WITH AI")
                    }
                }
            }
        }

        // AI Result Display
        when (aiState) {
            is AiComposerUiState.Error -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF3A1216))
                            .border(1.dp, LedRedOn, RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    ) {
                        Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = Color.White)
                    }
                }
            }

            is AiComposerUiState.Success -> {
                val res = aiState.result
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(chassis.lcdBg)
                            .border(1.5.dp, LedCyanOn.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(res.title, style = MaterialTheme.typography.titleLarge, color = chassis.lcdText)
                                Text("${res.keySignature} · ${res.style} · ${res.bpm} BPM", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = chassis.lcdTextDim)
                            }
                        }
                        if (res.explanation.isNotBlank()) {
                            Text(res.explanation, style = MaterialTheme.typography.bodySmall, color = SilkScreenWhite.copy(alpha = 0.9f))
                        }
                        if (res.recipeSummary.isNotBlank()) {
                            Text("RECIPE: ${res.recipeSummary}", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = LedAmberOn)
                        }
                        if (res.recommendedTone.isNotBlank()) {
                            Text("SUGGESTED TONE: ${res.recommendedTone}", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = LedCyanOn)
                        }
                        if (res.practiceTip.isNotBlank()) {
                            Text("COACH TIP: ${res.practiceTip}", style = MaterialTheme.typography.bodySmall, color = LedGreenOn)
                        }

                        // Playable Chord Progression Chips
                        Text("CHORDS (TAP TO AUDITION)", style = MaterialTheme.typography.labelMedium, color = LedAmberOn)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            res.chords.forEach { ch ->
                                Column(
                                    modifier = Modifier
                                        .width(92.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(PanelMatte)
                                        .border(1.dp, LedGreenOn.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                        .clickable { viewModel.auditionChordSymbol(ch.symbol) }
                                        .padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(ch.symbol, style = MaterialTheme.typography.titleMedium, color = LedGreenOn)
                                    Text(ch.roman, fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = SilkScreenDim)
                                    Text("${ch.beats} beats", fontFamily = ShareTechMonoFontFamily, fontSize = 9.sp, color = chassis.lcdTextDim)
                                }
                            }
                        }

                        // Mini Piano Roll Melody Visualizer
                        if (res.melody.isNotEmpty()) {
                            Text("MELODY PIANO ROLL", style = MaterialTheme.typography.labelMedium, color = LedCyanOn)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF070C0E))
                                    .border(1.dp, MetalBezel, RoundedCornerShape(6.dp))
                            ) {
                                val minM = (res.melody.minOf { it.midi } - 2).coerceAtLeast(40)
                                val maxM = (res.melody.maxOf { it.midi } + 2).coerceAtLeast(minM + 8)
                                val range = (maxM - minM).toFloat()
                                val totalBeats = res.melody.sumOf { it.durationBeats }.toFloat().coerceAtLeast(1f)
                                var cursor = 0f
                                res.melody.forEach { note ->
                                    val x = (cursor / totalBeats) * size.width
                                    val w = ((note.durationBeats.toFloat() / totalBeats) * size.width - 3f).coerceAtLeast(6f)
                                    val normY = 1f - ((note.midi - minM) / range)
                                    val y = normY * (size.height - 14f) + 4f
                                    drawRoundRect(
                                        color = LedCyanOn,
                                        topLeft = Offset(x, y),
                                        size = Size(w, 10f),
                                        cornerRadius = CornerRadius(3f)
                                    )
                                    cursor += note.durationBeats.toFloat()
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.auditionAiProgression(res) },
                                colors = ButtonDefaults.buttonColors(containerColor = LedGreenOn),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black)
                                Text("CHORDS", color = Color.Black)
                            }
                            OutlinedButton(
                                onClick = { viewModel.auditionAiMelody(res) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Text("MELODY")
                            }
                        }
                    }
                }
            }

            else -> Unit
        }

        // Offline Scale Selector & Chord Library
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(PanelMatte)
                    .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("SCALE & RAGA GUIDE (SYNCED TO KEYBOARD)", style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MusicalScale.entries.forEach { sc ->
                        val active = state.scaleLock == sc
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) LedAmberOn.copy(alpha = 0.25f) else Color(0xFF1A1415))
                                .border(1.dp, if (active) LedAmberOn else MetalBezel, RoundedCornerShape(6.dp))
                                .clickable {
                                    viewModel.setScaleLock(sc)
                                    viewModel.setScaleRoot(MusicTheory.noteNames.indexOf(selectedKey).coerceAtLeast(0))
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Text(sc.label, style = MaterialTheme.typography.labelMedium, color = SilkScreenWhite)
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text("CHORD LIBRARY (IN KEY OF $selectedKey)", style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MusicTheory.libraryChords.forEach { chord ->
                        val symbol = "$selectedKey${if (chord.symbol == "maj") "" else chord.symbol}"
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF1B1516))
                                .border(1.dp, MetalBezel, RoundedCornerShape(6.dp))
                                .clickable { viewModel.auditionChordSymbol(symbol) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(symbol, fontFamily = ShareTechMonoFontFamily, fontSize = 12.sp, color = LedGreenOn)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
