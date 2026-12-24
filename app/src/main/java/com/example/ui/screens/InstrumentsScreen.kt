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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import com.example.audio.LibrarySection
import com.example.audio.SynthCatalog
import com.example.audio.matchesLibrarySection
import com.example.data.CustomCollectionEntity
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.LedAmberOn
import com.example.ui.theme.LedCyanOn
import com.example.ui.theme.LedRedOn
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.MetalBezel
import com.example.ui.theme.PanelMatte
import com.example.ui.theme.PanelRaised
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenDim
import com.example.ui.theme.SilkScreenWhite

@Composable
fun InstrumentsScreen(
    state: SynthUiState,
    favoriteIds: List<String>,
    recentIds: List<String>,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier,
    installedPackIds: List<String> = emptyList(),
    customCollections: List<CustomCollectionEntity> = emptyList()
) {
    val chassis = LocalSynthChassis.current
    var query by remember { mutableStateOf("") }
    var selectedSection by remember { mutableStateOf(LibrarySection.ALL) }

    val favoriteSet = remember(favoriteIds) { favoriteIds.toSet() }
    val recentSet = remember(recentIds) { recentIds.toSet() }
    val installedPackSet = remember(installedPackIds) { installedPackIds.toSet() }
    val customToneSet = remember(customCollections) {
        customCollections.flatMap { it.toneIdsCsv.split(",") }.filter { it.isNotBlank() }.toSet()
    }

    val filtered = remember(query, selectedSection, favoriteSet, recentSet, installedPackSet, customToneSet, recentIds) {
        val base = SynthCatalog.tones.filter { tone ->
            tone.matchesLibrarySection(
                section = selectedSection,
                favoriteIds = favoriteSet,
                recentIds = recentSet,
                installedPacks = installedPackSet,
                customToneIds = customToneSet
            )
        }
        val ordered = if (selectedSection == LibrarySection.RECENT) {
            val rank = recentIds.withIndex().associate { it.value to it.index }
            base.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
        } else base
        if (query.isBlank()) ordered
        else ordered.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.category.label.contains(query, ignoreCase = true) ||
                it.subCategory.contains(query, ignoreCase = true) ||
                it.inspirationTag.contains(query, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Search
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("INSTRUMENT BANK", style = MaterialTheme.typography.headlineMedium, color = chassis.screenTitleColor)
                Text(
                    "UPPER: ${state.primaryTone.name}  ·  LOWER: ${state.secondaryTone.name}",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 10.sp,
                    color = chassis.screenSubTextColor
                )
                Text(
                    "XPS-INSPIRED + INDIAN LIVE COLLECTION (ORIGINAL DSP)",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 8.sp,
                    color = chassis.screenSubTextColor
                )
            }
            Text(
                "${filtered.size} TONES",
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 11.sp,
                color = LedAmberOn
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search piano, sitar, hammond, supersaw...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CrimsonBright,
                unfocusedBorderColor = MetalBezel,
                focusedContainerColor = PanelMatte,
                unfocusedContainerColor = PanelMatte
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("instrument_search_input")
        )

        // Library Section Filter Chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LibrarySection.entries.forEach { sec ->
                val label = when (sec) {
                    LibrarySection.FAVORITES -> "★ FAV (${favoriteIds.size})"
                    else -> sec.label.uppercase()
                }
                FilterChipTab(sec.name, label, selectedSection == sec) { selectedSection = sec }
            }
        }

        // Instrument List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { tone ->
                val isPrimary = state.primaryTone.id == tone.id
                val isSecondary = state.secondaryTone.id == tone.id
                val isFav = tone.id in favoriteSet
                val pack = tone.packId?.let { SynthCatalog.findPackById(it) }
                val isInstalled = pack == null || pack.isCoreBundled || (tone.packId in installedPackSet)
                val isDownloading = state.downloadingPackId != null && state.downloadingPackId == tone.packId

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isPrimary) PanelRaised else PanelMatte)
                        .border(
                            width = if (isPrimary || isSecondary) 1.5.dp else 1.dp,
                            color = when {
                                isPrimary -> GoldBright
                                isSecondary -> LedCyanOn
                                else -> MetalBezel
                            },
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            if (isInstalled) viewModel.selectPrimaryTone(tone, preview = true)
                            else if (pack != null && !isDownloading) viewModel.downloadSoundPack(pack.id)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tone.number.toString().padStart(3, '0'),
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 13.sp,
                        color = if (isPrimary) GoldBright else SilkScreenDim,
                        modifier = Modifier.width(34.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                tone.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isPrimary) GoldBright else SilkScreenWhite
                            )
                            if (tone.inspirationTag.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(GoldDeep)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        tone.inspirationTag,
                                        fontFamily = ShareTechMonoFontFamily,
                                        fontSize = 9.sp,
                                        color = GoldBright
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val sub = if (tone.subCategory.isNotEmpty()) "${tone.category.label.uppercase()} · ${tone.subCategory}" else tone.category.label.uppercase()
                            Text(sub, style = MaterialTheme.typography.labelMedium, color = chassis.lcdTextDim)
                            if (isPrimary) Text("ACTIVE", style = MaterialTheme.typography.labelMedium, color = GoldBright)
                            if (isSecondary) Text("LOWER", style = MaterialTheme.typography.labelMedium, color = LedCyanOn)
                            if (!isInstalled && pack != null) {
                                Text("${pack.name} (${pack.sizeMb} MB)", style = MaterialTheme.typography.labelMedium, color = LedAmberOn)
                            }
                        }
                    }
                    if (!isInstalled && pack != null) {
                        if (isDownloading) {
                            Column(modifier = Modifier.width(84.dp).padding(end = 4.dp), horizontalAlignment = Alignment.End) {
                                LinearProgressIndicator(
                                    progress = { state.downloadProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(4.dp),
                                    color = GoldBright
                                )
                                Text("${(state.downloadProgress * 100).toInt()}%", fontFamily = ShareTechMonoFontFamily, fontSize = 9.sp, color = GoldBright)
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GoldDeep)
                                    .border(1.dp, GoldAccent, RoundedCornerShape(8.dp))
                                    .clickable { viewModel.downloadSoundPack(pack.id) }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Download, contentDescription = "Download ${pack.name}", tint = GoldBright, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${pack.sizeMb} MB", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = GoldBright)
                            }
                        }
                    } else {
                        if (isPrimary) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = GoldBright, modifier = Modifier.padding(end = 4.dp))
                        }
                        IconButton(onClick = { viewModel.selectPrimaryTone(tone, preview = true) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Audition ${tone.name}", tint = LedCyanOn)
                        }
                        IconButton(onClick = { viewModel.selectSecondaryTone(tone) }) {
                            Icon(Icons.Default.Layers, contentDescription = "Assign ${tone.name} to Dual/Split layer", tint = if (isSecondary) LedCyanOn else SilkScreenDim)
                        }
                    }
                    IconButton(onClick = { viewModel.toggleFavorite(tone.id) }) {
                        Icon(
                            imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite ${tone.name}",
                            tint = if (isFav) LedRedOn else SilkScreenDim
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun FilterChipTab(
    tag: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val chassis = LocalSynthChassis.current
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag("filter_tab_$tag")
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) CrimsonBright else PanelMatte)
                .border(1.dp, if (selected) chassis.chassisBevel else MetalBezel, RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = SilkScreenWhite)
        }
    }
}
