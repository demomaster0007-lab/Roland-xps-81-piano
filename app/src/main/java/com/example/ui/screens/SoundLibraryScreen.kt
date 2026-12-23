package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PresetCategory
import com.example.audio.SongCatalog
import com.example.audio.SynthCatalog
import com.example.data.CustomSongEntity
import com.example.data.StudioConfigEntity
import com.example.data.UserPresetEntity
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
fun SoundLibraryScreen(
    state: SynthUiState,
    userPresets: List<UserPresetEntity>,
    favoriteSongIds: List<String>,
    recentSongIds: List<String>,
    customSongs: List<CustomSongEntity>,
    studioConfigs: List<StudioConfigEntity>,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    var selectedCategory by remember { mutableStateOf<PresetCategory?>(null) }
    var songTab by remember { mutableStateOf("ALL") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showStudioConfigDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<UserPresetEntity?>(null) }

    val wavPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importCustomSample(uri)
    }
    val midiSongPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importCustomMidiSong(uri, playImmediately = false)
    }
    val projectExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportProjectToUri(uri)
    }
    val projectImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importProjectFromUri(uri)
    }

    val allSongs = remember(customSongs) {
        customSongs.map { viewModel.toSongItem(it) } + SongCatalog.builtInSongs
    }
    val visibleSongs = remember(allSongs, songTab, favoriteSongIds, recentSongIds) {
        when (songTab) {
            "FAV" -> allSongs.filter { it.id in favoriteSongIds }
            "RECENT" -> recentSongIds.mapNotNull { id -> allSongs.firstOrNull { it.id == id } }
            "CUSTOM" -> allSongs.filter { it.isCustomImported }
            else -> allSongs
        }
    }

    val filteredFactory = remember(selectedCategory) {
        if (selectedCategory == null) SynthCatalog.factoryPresets
        else SynthCatalog.factoryPresets.filter { it.category == selectedCategory }
    }
    val filteredUser = remember(selectedCategory, userPresets) {
        if (selectedCategory == null) userPresets
        else userPresets.filter { it.categoryName == selectedCategory!!.name }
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
                    Text("SOUND & SONG LIBRARY", style = MaterialTheme.typography.headlineMedium, color = chassis.screenTitleColor)
                    Text(
                        "REC ${formatMb(state.recordingsBytes)} · SAMPLES ${formatMb(state.samplesBytes)} · OFFLINE",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 10.sp,
                        color = chassis.screenSubTextColor
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonBright)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("NEW")
                }
            }
        }

        // Music Library & Falling Notes Launcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("MUSIC LIBRARY (${visibleSongs.size} SONGS)", style = MaterialTheme.typography.labelLarge, color = chassis.screenSubTextColor)
                OutlinedButton(onClick = { midiSongPicker.launch(arrayOf("audio/midi", "audio/x-midi", "*/*")) }) {
                    Icon(Icons.Default.FileOpen, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("IMPORT .MID")
                }
            }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("ALL" to "ALL SONGS", "FAV" to "FAVORITES", "RECENT" to "RECENT", "CUSTOM" to "MY MIDI").forEach { (key, label) ->
                    CatPill(label, songTab == key) { songTab = key }
                }
            }
        }
        items(visibleSongs, key = { "song_${it.id}" }) { song ->
            val isFav = song.id in favoriteSongIds
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(PanelMatte)
                    .border(1.dp, if (state.activeSong?.id == song.id) LedCyanOn else MetalBezel, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(song.title, style = MaterialTheme.typography.titleSmall, color = SilkScreenWhite, maxLines = 1)
                    Text(
                        "${song.genre} · ${song.difficulty} · ${song.bpm} BPM · ${song.notes.size} notes",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 9.sp,
                        color = chassis.lcdTextDim
                    )
                }
                IconButton(onClick = { viewModel.toggleFavoriteSong(song.id) }) {
                    Icon(
                        imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarOutline,
                        contentDescription = "Favorite song",
                        tint = if (isFav) LedAmberOn else SilkScreenDim
                    )
                }
                if (song.isCustomImported) {
                    IconButton(onClick = { viewModel.deleteCustomSong(song.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete custom song", tint = LedRedOn)
                    }
                }
                Button(
                    onClick = {
                        viewModel.selectAndPlaySong(song, waitMode = false)
                        viewModel.navigateTo(AppSection.KEYBOARD)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonBright),
                    modifier = Modifier.testTag("play_song_${song.id}")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Text("FALL")
                }
            }
        }

        // Studio Configurations & Project Export/Import
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(PanelMatte)
                    .border(1.dp, LedAmberOn.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("WORKSTATION BACKUP & STUDIO CONFIGS", style = MaterialTheme.typography.titleSmall, color = SilkScreenWhite)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { showStudioConfigDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonBright),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("SAVE CONFIG")
                    }
                    OutlinedButton(
                        onClick = { projectExportLauncher.launch("redstage_project.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("EXPORT JSON")
                    }
                    OutlinedButton(
                        onClick = { projectImportLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FileOpen, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("IMPORT")
                    }
                }
                studioConfigs.take(4).forEach { cfg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(chassis.lcdBg)
                            .clickable { viewModel.loadStudioConfig(cfg) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(cfg.name, style = MaterialTheme.typography.bodyMedium, color = SilkScreenWhite, modifier = Modifier.weight(1f))
                        Text("LOAD", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = LedGreenOn)
                        IconButton(onClick = { viewModel.deleteStudioConfig(cfg.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete studio configuration", tint = LedRedOn)
                        }
                    }
                }
            }
        }

        // Custom Sample Import Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(PanelMatte)
                    .border(1.dp, LedCyanOn.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("CUSTOM WAV SAMPLE IMPORT", style = MaterialTheme.typography.titleSmall, color = SilkScreenWhite)
                    Text(
                        state.customSampleName ?: "Import any 16/24-bit PCM WAV sample and play it chromatically across the keybed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.customSampleName != null) LedGreenOn else SilkScreenDim
                    )
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = { wavPicker.launch(arrayOf("audio/wav", "audio/x-wav", "audio/*", "*/*")) }) {
                    Icon(Icons.Default.FileOpen, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("LOAD")
                }
            }
        }

        // Preset Categories Strip
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CatPill("ALL", selectedCategory == null) { selectedCategory = null }
                PresetCategory.entries.forEach { c ->
                    CatPill(c.label.uppercase(), selectedCategory == c) { selectedCategory = c }
                }
            }
        }

        // User Created Presets
        if (filteredUser.isNotEmpty()) {
            item { Text("USER PRESETS (${filteredUser.size})", style = MaterialTheme.typography.labelLarge, color = LedAmberOn) }
            items(filteredUser, key = { "u_${it.id}" }) { preset ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(PanelMatte)
                        .border(1.dp, LedAmberOn.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .clickable {
                            viewModel.loadUserPreset(preset)
                            viewModel.navigateTo(AppSection.KEYBOARD)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preset.name, style = MaterialTheme.typography.titleSmall, color = SilkScreenWhite)
                        Text(
                            "${preset.categoryName.replace('_', ' ')} · ${SynthCatalog.findById(preset.primaryToneId).name}",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 9.sp,
                            color = LedAmberOn
                        )
                    }
                    IconButton(onClick = { renameTarget = preset }) {
                        Icon(Icons.Default.Edit, contentDescription = "Rename preset", tint = SilkScreenDim)
                    }
                    IconButton(onClick = { viewModel.deleteUserPreset(preset.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete preset", tint = LedRedOn)
                    }
                }
            }
        }

        // Built-in Performance Presets
        item { Text("FACTORY STAGE PRESETS (${filteredFactory.size})", style = MaterialTheme.typography.labelLarge, color = chassis.screenSubTextColor) }
        items(filteredFactory, key = { it.id }) { fp ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(PanelMatte)
                    .border(1.dp, if (state.presetName == fp.name) CrimsonBright else MetalBezel, RoundedCornerShape(10.dp))
                    .clickable {
                        viewModel.loadFactoryPreset(fp.id)
                        viewModel.navigateTo(AppSection.KEYBOARD)
                    }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(fp.name, style = MaterialTheme.typography.titleSmall, color = SilkScreenWhite)
                    Text(
                        "${fp.category.label.uppercase()} · ${fp.playMode.label} · ${SynthCatalog.findById(fp.primaryToneId).name}",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 9.sp,
                        color = chassis.lcdTextDim
                    )
                }
                Text("LOAD →", fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, color = LedCyanOn)
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("${state.primaryTone.name} Live") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Preset from Current State") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Preset Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCurrentAsPreset(name, selectedCategory ?: PresetCategory.CUSTOM)
                    showCreateDialog = false
                }) { Text("SAVE") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("CANCEL") }
            }
        )
    }

    if (showStudioConfigDialog) {
        var cfgName by remember { mutableStateOf("${state.primaryTone.name} Stage Config") }
        AlertDialog(
            onDismissRequest = { showStudioConfigDialog = false },
            title = { Text("Save Studio Configuration") },
            text = {
                OutlinedTextField(
                    value = cfgName,
                    onValueChange = { cfgName = it },
                    label = { Text("Configuration Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveStudioConfig(cfgName)
                    showStudioConfigDialog = false
                }) { Text("SAVE") }
            },
            dismissButton = {
                TextButton(onClick = { showStudioConfigDialog = false }) { Text("CANCEL") }
            }
        )
    }

    renameTarget?.let { target ->
        var name by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Preset") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameUserPreset(target.id, name)
                    renameTarget = null
                }) { Text("SAVE") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("CANCEL") }
            }
        )
    }
}

@Composable
private fun CatPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (selected) CrimsonBright else PanelMatte)
                .border(1.dp, if (selected) CrimsonBright else MetalBezel, RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = SilkScreenWhite)
        }
    }
}

private fun formatMb(bytes: Long): String {
    return if (bytes < 1024 * 1024) "${bytes / 1024} KB"
    else "%.1f MB".format(bytes / (1024f * 1024f))
}
