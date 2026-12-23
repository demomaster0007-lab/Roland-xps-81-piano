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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.KeyboardZone
import com.example.audio.MusicTheory
import com.example.audio.PerformanceSceneMode
import com.example.audio.ProgressionPreset
import com.example.audio.SongCatalog
import com.example.audio.SongSection
import com.example.data.SequencerProjectEntity
import com.example.data.SetlistEntryEntity
import com.example.ui.SynthUiState
import com.example.ui.components.HardwareLedButton
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenDim
import com.example.ui.theme.SilkScreenWhite

@Composable
fun ArrangerScreen(
    uiState: SynthUiState,
    setlist: List<SetlistEntryEntity>,
    projects: List<SequencerProjectEntity>,
    onApplyScene: (PerformanceSceneMode) -> Unit,
    onToggleMultiZone: () -> Unit,
    onUpdateZone: (Int, (KeyboardZone) -> KeyboardZone) -> Unit,
    onSetSongSection: (SongSection) -> Unit,
    onTogglePlayback: () -> Unit,
    onSetSwing: (Int) -> Unit,
    onToggleMute: (Int) -> Unit,
    onToggleSolo: (Int) -> Unit,
    onTogglePianoRoll: (Int, Int) -> Unit,
    onGenerateBassline: () -> Unit,
    onGenerateProgression: (ProgressionPreset, Int, Boolean) -> Unit,
    onClearPianoRoll: () -> Unit,
    onSetChordInversion: (Int) -> Unit,
    onToggleChordHold: () -> Unit,
    onAuditionChord: (String) -> Unit,
    onSaveSetlist: (String, String, String) -> Unit,
    onLoadSetlist: (SetlistEntryEntity) -> Unit,
    onDeleteSetlist: (Long) -> Unit,
    onSaveProject: (String) -> Unit,
    onDeleteProject: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    var songTitle by remember { mutableStateOf("") }
    var songKey by remember { mutableStateOf("C Major") }
    var projectName by remember { mutableStateOf("") }
    var selectedProgRoot by remember { mutableStateOf(0) }
    val rollPitches = remember { listOf(72, 69, 67, 64, 60, 55, 48, 43) }
    val chordChips = remember { listOf("Cmaj9", "Am9", "Dm9", "G13", "Fmaj7", "Em7", "Csus4", "G7") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Transport
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("ARRANGER & LIVE SCENES", style = MaterialTheme.typography.titleLarge, color = chassis.screenTitleColor)
                Text(
                    "${uiState.bpm} BPM · ${uiState.timeSignature} · Swing ${uiState.swingPct}% · ${uiState.songSection.label}",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 11.sp,
                    color = chassis.screenSubTextColor
                )
            }
            Button(
                onClick = onTogglePlayback,
                modifier = Modifier.height(48.dp).testTag("arranger_play_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uiState.isRhythmPlaying) Color(0xFFB71C1C) else chassis.accentLed
                )
            ) {
                Icon(
                    if (uiState.isRhythmPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = if (uiState.isRhythmPlaying) "Stop" else "Play"
                )
                Spacer(Modifier.width(4.dp))
                Text(if (uiState.isRhythmPlaying) "STOP" else "PLAY")
            }
        }

        // Performance Scenes
        ArrangerCard("Performance Scenes") {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PerformanceSceneMode.entries.forEach { scene ->
                    HardwareLedButton(
                        label = scene.label,
                        active = uiState.sceneMode == scene,
                        onClick = { onApplyScene(scene) },
                        modifier = Modifier.width(102.dp)
                    )
                }
            }
            Text(uiState.sceneMode.description, style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
        }

        // Song Sections + Swing + Mute/Solo
        ArrangerCard("Song Arrangement & Drum Mix") {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SongSection.entries.forEach { sec ->
                    HardwareLedButton(
                        label = sec.label,
                        active = uiState.songSection == sec,
                        onClick = { onSetSongSection(sec) },
                        modifier = Modifier.width(76.dp)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Swing Feel", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                Text("${uiState.swingPct}%", fontFamily = ShareTechMonoFontFamily, color = SilkScreenWhite, fontSize = 11.sp)
            }
            Slider(
                value = uiState.swingPct / 65f,
                onValueChange = { onSetSwing((it * 65f).toInt()) }
            )
            uiState.selectedRhythm.tracks.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(row.name, color = SilkScreenWhite, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    HardwareLedButton(
                        label = "MUTE",
                        active = row.muted,
                        onClick = { onToggleMute(idx) },
                        ledColor = Color(0xFFFF6B7A),
                        modifier = Modifier.width(68.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    HardwareLedButton(
                        label = "SOLO",
                        active = row.solo,
                        onClick = { onToggleSolo(idx) },
                        ledColor = chassis.secondaryLed,
                        modifier = Modifier.width(68.dp)
                    )
                }
            }
        }

        // Piano Roll Editor + Bassline Generator
        ArrangerCard("Piano Roll Sequencer (16-Step)") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onGenerateBassline,
                    modifier = Modifier.height(48.dp).testTag("arranger_gen_bass"),
                    colors = ButtonDefaults.buttonColors(containerColor = chassis.secondaryLed, contentColor = Color.Black)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "Generate bassline")
                    Spacer(Modifier.width(4.dp))
                    Text("Gen Bass")
                }
                OutlinedButton(onClick = onClearPianoRoll, modifier = Modifier.height(48.dp)) {
                    Text("Clear")
                }
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    rollPitches.forEach { midi ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                MusicTheory.noteName(midi),
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 10.sp,
                                color = SilkScreenDim,
                                modifier = Modifier.width(34.dp)
                            )
                            for (step in 0 until 16) {
                                val hasNote = uiState.pianoRollNotes.any { it.midi == midi && it.startStep == step }
                                val isCurrent = uiState.currentStep == step
                                Box(
                                    modifier = Modifier
                                        .size(width = 30.dp, height = 28.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            when {
                                                hasNote && isCurrent -> Color(0xFFFFFFFF)
                                                hasNote -> chassis.lcdText
                                                isCurrent -> chassis.accentLed.copy(alpha = 0.45f)
                                                step % 4 == 0 -> Color(0xFF282224)
                                                else -> Color(0xFF1A1618)
                                            }
                                        )
                                        .clickable { onTogglePianoRoll(midi, step) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Offline Chord Progression Generator
        ArrangerCard("Offline Chord Progression Generator") {
            Text("Key Root: ${MusicTheory.pitchClassName(selectedProgRoot)}", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (pc in 0..11) {
                    HardwareLedButton(
                        label = MusicTheory.pitchClassName(pc),
                        active = selectedProgRoot == pc,
                        onClick = { selectedProgRoot = pc },
                        modifier = Modifier.width(48.dp)
                    )
                }
            }
            SongCatalog.progressionPresets.forEach { preset ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1D181A))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${preset.name} · ${preset.numerals}", color = SilkScreenWhite, fontWeight = FontWeight.SemiBold)
                        Text(preset.style, fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = chassis.lcdTextDim)
                    }
                    Button(
                        onClick = { onGenerateProgression(preset, selectedProgRoot, true) },
                        modifier = Modifier.height(48.dp).testTag("gen_prog_${preset.id}"),
                        colors = ButtonDefaults.buttonColors(containerColor = chassis.accentLed)
                    ) {
                        Text("GEN & ROLL")
                    }
                }
            }
        }

        // Chord Extensions, Inversions & Hold
        ArrangerCard("Chord Voicing & Extensions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Chord Hold (Latch)", color = SilkScreenWhite, style = MaterialTheme.typography.bodyMedium)
                Switch(checked = uiState.chordHoldOn, onCheckedChange = { onToggleChordHold() })
            }
            Text("Inversion: ${if (uiState.chordInversion == 0) "Root" else "${uiState.chordInversion}st/nd"}", style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0..3).forEach { inv ->
                    HardwareLedButton(
                        label = if (inv == 0) "ROOT" else "INV $inv",
                        active = uiState.chordInversion == inv,
                        onClick = { onSetChordInversion(inv) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chordChips.forEach { sym ->
                    OutlinedButton(
                        onClick = { onAuditionChord(sym) },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(sym)
                    }
                }
            }
        }

        // Multi-Zone Splits
        ArrangerCard("Multi-Zone Keyboard Splits") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Enable 3-Zone Live Split", color = SilkScreenWhite, style = MaterialTheme.typography.bodyMedium)
                Switch(checked = uiState.multiZoneEnabled, onCheckedChange = { onToggleMultiZone() })
            }
            uiState.zones.forEach { z ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1D181A))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${z.name} (${MusicTheory.noteName(z.startMidi)}–${MusicTheory.noteName(z.endMidi)})",
                            color = SilkScreenWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(checked = z.enabled, onCheckedChange = { on -> onUpdateZone(z.id) { it.copy(enabled = on) } })
                    }
                    Text(
                        "Vol ${(z.volume * 100).toInt()}% · Transpose ${if (z.transpose >= 0) "+" else ""}${z.transpose} · CH ${z.midiChannel + 1}",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 10.sp,
                        color = chassis.lcdTextDim
                    )
                    Slider(
                        value = z.volume,
                        onValueChange = { v -> onUpdateZone(z.id) { it.copy(volume = v) } }
                    )
                }
            }
        }

        // Setlist Manager
        ArrangerCard("Setlist & Song Registrations") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = songTitle,
                    onValueChange = { songTitle = it },
                    label = { Text("Song title") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = songKey,
                    onValueChange = { songKey = it },
                    label = { Text("Key") },
                    singleLine = true,
                    modifier = Modifier.width(96.dp)
                )
            }
            Button(
                onClick = {
                    onSaveSetlist(songTitle, songKey, uiState.primaryTone.name)
                    songTitle = ""
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add to setlist")
                Spacer(Modifier.width(6.dp))
                Text("Add Current Setup to Setlist")
            }
            setlist.forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1D181A))
                        .clickable { onLoadSetlist(entry) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.title, color = SilkScreenWhite, fontWeight = FontWeight.SemiBold)
                        Text("${entry.keySignature} · ${entry.bpm} BPM · ${entry.sceneMode}", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = chassis.lcdTextDim)
                    }
                    IconButton(onClick = { onDeleteSetlist(entry.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove setlist item", tint = Color(0xFFFF6B7A))
                    }
                }
            }
        }

        // Sequencer Projects
        ArrangerCard("Saved Projects & Templates") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    label = { Text("Project name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onSaveProject(projectName)
                        projectName = ""
                    },
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Save project")
                }
            }
            projects.forEach { proj ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1D181A))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(proj.name, color = SilkScreenWhite, fontWeight = FontWeight.SemiBold)
                        Text("${proj.folder} · ${proj.bpm} BPM · ${proj.timeSignature}", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = chassis.lcdTextDim)
                    }
                    IconButton(onClick = { onDeleteProject(proj.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete project", tint = Color(0xFFFF6B7A))
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ArrangerCard(title: String, content: @Composable () -> Unit) {
    val chassis = LocalSynthChassis.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, chassis.chassisBevel.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141112)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title.uppercase(), style = MaterialTheme.typography.titleSmall, color = chassis.secondaryLed)
            content()
        }
    }
}
