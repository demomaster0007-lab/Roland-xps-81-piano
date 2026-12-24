package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SequencerProjectEntity
import com.example.data.StudioConfigEntity
import com.example.ui.AppSection
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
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
fun MyProjectsScreen(
    state: SynthUiState,
    projects: List<SequencerProjectEntity>,
    studioConfigs: List<StudioConfigEntity>,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    var showNewDialog by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportProjectToUri(uri)
    }
    val importJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importProjectFromUri(uri)
    }
    val wavImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importCustomSample(uri)
    }
    val midiImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importCustomMidiSong(uri, playImmediately = false)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Action Strip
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
                        Text("CURRENT SESSION", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = chassis.lcdText)
                        Text("${state.bpm} BPM · ${state.timeSignature} · ${state.primaryTone.name}", style = MaterialTheme.typography.titleSmall, color = SilkScreenWhite)
                    }
                    Button(
                        onClick = { showNewDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonBright),
                        modifier = Modifier.height(48.dp).testTag("my_projects_new_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("SAVE AS")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { exportJsonLauncher.launch("music_studio_project.json") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("EXPORT", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("IMPORT", maxLines = 1)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { wavImportLauncher.launch(arrayOf("audio/wav", "audio/x-wav", "audio/*")) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.AudioFile, contentDescription = null, tint = LedGreenOn, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("WAV IN", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { midiImportLauncher.launch(arrayOf("audio/midi", "audio/x-midi", "*/*")) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = LedAmberOn, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("MIDI IN", maxLines = 1)
                    }
                }
            }
        }

        // Saved Projects List
        item {
            Text(
                text = "SAVED PROJECTS (${projects.size})",
                style = MaterialTheme.typography.labelLarge,
                color = chassis.screenSubTextColor
            )
        }

        if (projects.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(PanelMatte)
                        .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = SilkScreenDim, modifier = Modifier.size(36.dp))
                        Text("No saved projects yet", style = MaterialTheme.typography.titleMedium, color = SilkScreenWhite)
                        Text(
                            "Tap SAVE AS to store your current tempo, rhythm, mixer, piano roll and instruments locally.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SilkScreenDim
                        )
                    }
                }
            }
        } else {
            items(projects, key = { "proj_${it.id}" }) { proj ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(PanelMatte)
                        .border(1.dp, MetalBezel, RoundedCornerShape(10.dp))
                        .clickable {
                            viewModel.loadSequencerProject(proj)
                            viewModel.navigateTo(AppSection.MUSIC_STUDIO)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(proj.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SilkScreenWhite, maxLines = 1)
                        Text(
                            "${proj.bpm} BPM · ${proj.timeSignature} · ${proj.folder}",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 10.sp,
                            color = chassis.lcdTextDim
                        )
                    }
                    IconButton(onClick = {
                        viewModel.loadSequencerProject(proj)
                        viewModel.navigateTo(AppSection.MUSIC_STUDIO)
                    }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Open project in Studio", tint = LedGreenOn)
                    }
                    IconButton(onClick = { viewModel.deleteSequencerProject(proj.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete project", tint = LedRedOn)
                    }
                }
            }
        }

        // Studio Snapshots
        if (studioConfigs.isNotEmpty()) {
            item {
                Text(
                    text = "STUDIO CONFIGURATIONS (${studioConfigs.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = chassis.screenSubTextColor
                )
            }
            items(studioConfigs, key = { "cfg_${it.id}" }) { cfg ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(PanelMatte)
                        .border(1.dp, MetalBezel, RoundedCornerShape(10.dp))
                        .clickable { viewModel.loadStudioConfig(cfg) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, tint = LedCyanOn, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(cfg.name, style = MaterialTheme.typography.titleSmall, color = SilkScreenWhite, modifier = Modifier.weight(1f), maxLines = 1)
                    IconButton(onClick = { viewModel.deleteStudioConfig(cfg.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete configuration", tint = LedRedOn)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showNewDialog) {
        var name by remember { mutableStateOf("") }
        var folder by remember { mutableStateOf("Studio") }
        AlertDialog(
            onDismissRequest = { showNewDialog = false },
            title = { Text("Save Project") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Project name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = folder,
                        onValueChange = { folder = it },
                        label = { Text("Folder") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val clean = name.trim().ifEmpty { "Studio Project ${projects.size + 1}" }
                    viewModel.saveSequencerProject(clean, folder.trim().ifEmpty { "Studio" })
                    viewModel.saveStudioConfig(clean)
                    showNewDialog = false
                }) { Text("SAVE") }
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = false }) { Text("CANCEL") }
            }
        )
    }
}
