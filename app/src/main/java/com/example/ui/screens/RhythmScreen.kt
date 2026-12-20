package com.example.ui.screens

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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SynthCatalog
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
fun RhythmScreen(
    state: SynthUiState,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val totalSteps = when (state.timeSignature) {
        "3/4", "6/8" -> 12
        "7/8" -> 14
        else -> 16
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("RHYTHM & ACCOMPANIMENT", style = MaterialTheme.typography.headlineMedium, color = SilkScreenWhite)
                    Text(
                        "${state.selectedRhythm.name.uppercase()} · ${state.selectedRhythm.genre}",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 10.sp,
                        color = chassis.lcdText
                    )
                }
                Button(
                    onClick = viewModel::toggleRhythmPlayback,
                    colors = ButtonDefaults.buttonColors(containerColor = if (state.isRhythmPlaying) LedRedOn else LedGreenOn),
                    modifier = Modifier.testTag("rhythm_play_stop_btn")
                ) {
                    Icon(
                        imageVector = if (state.isRhythmPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.Black
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (state.isRhythmPlaying) "STOP" else "START", color = Color.Black)
                }
            }
        }

        // Tempo, Tap, Time Signature & Metronome Deck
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("TEMPO", style = MaterialTheme.typography.labelMedium, color = SilkScreenDim)
                        Text("${state.bpm} BPM", fontFamily = ShareTechMonoFontFamily, fontSize = 24.sp, color = chassis.lcdText)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = viewModel::tapTempo, modifier = Modifier.testTag("tap_tempo_btn")) {
                            Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("TAP")
                        }
                        HardwareLedButton(
                            label = "CLICK",
                            active = state.metronomeOn,
                            onClick = viewModel::toggleMetronome,
                            ledColor = LedAmberOn,
                            modifier = Modifier.width(68.dp)
                        )
                    }
                }
                Slider(
                    value = (state.bpm - 40) / 180f,
                    onValueChange = { viewModel.setBpm(40 + (it * 180f).toInt()) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("4/4", "3/4", "6/8", "7/8").forEach { sig ->
                        HardwareLedButton(
                            label = sig,
                            active = state.timeSignature == sig,
                            onClick = { viewModel.setTimeSignature(sig) },
                            ledColor = LedCyanOn,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Pattern Selector Strip (Indian + Western styles)
        item {
            Text("STYLE PATTERNS (INDIAN & WESTERN)", style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SynthCatalog.defaultRhythms.forEach { pat ->
                    val active = state.selectedRhythm.id == pat.id
                    Column(
                        modifier = Modifier
                            .width(134.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) CrimsonBright.copy(alpha = 0.25f) else PanelMatte)
                            .border(1.5.dp, if (active) CrimsonBright else MetalBezel, RoundedCornerShape(8.dp))
                            .clickable { viewModel.selectRhythm(pat) }
                            .padding(10.dp)
                    ) {
                        Text(pat.name, style = MaterialTheme.typography.titleSmall, color = SilkScreenWhite, maxLines = 1)
                        Text("${pat.genre} · ${pat.bpm}", style = MaterialTheme.typography.bodySmall, color = if (active) LedAmberOn else SilkScreenDim, maxLines = 1)
                    }
                }
            }
        }

        // Interactive Step Sequencer Matrix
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
                Text("STEP SEQUENCER ($totalSteps STEPS)", style = MaterialTheme.typography.labelLarge, color = SilkScreenDim)
                state.selectedRhythm.tracks.forEachIndexed { tIdx, row ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(row.name.uppercase(), fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = SilkScreenWhite)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (sIdx in 0 until totalSteps) {
                                val on = row.steps.getOrNull(sIdx) == true
                                val isPlayhead = state.currentStep == sIdx
                                val isBeatStart = sIdx % 4 == 0
                                val stepColor = when {
                                    on && isPlayhead -> Color.White
                                    on -> when (tIdx) {
                                        0 -> LedRedOn
                                        1 -> LedAmberOn
                                        2 -> LedCyanOn
                                        else -> LedGreenOn
                                    }
                                    isPlayhead -> Color(0xFF4F3B3E)
                                    isBeatStart -> Color(0xFF2E2628)
                                    else -> Color(0xFF1D1719)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(width = 34.dp, height = 42.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(stepColor)
                                        .border(
                                            width = if (isPlayhead) 2.dp else 1.dp,
                                            color = if (isPlayhead) LedCyanOn else MetalBezel,
                                            shape = RoundedCornerShape(5.dp)
                                        )
                                        .clickable { viewModel.toggleRhythmStep(tIdx, sIdx) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${sIdx + 1}",
                                        fontFamily = ShareTechMonoFontFamily,
                                        fontSize = 9.sp,
                                        color = if (on) Color.Black else SilkScreenDim
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
