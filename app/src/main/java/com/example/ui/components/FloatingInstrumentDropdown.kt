package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.LibrarySection
import com.example.audio.SynthCatalog
import com.example.audio.SynthTone
import com.example.audio.matchesLibrarySection
import com.example.data.CustomCollectionEntity
import com.example.ui.theme.DropdownCardDark
import com.example.ui.theme.DropdownRowSelected
import com.example.ui.theme.DropdownSurfaceDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenWhite

@Composable
fun FloatingInstrumentDropdown(
    currentTone: SynthTone,
    selectedSection: LibrarySection,
    favoriteIds: List<String>,
    recentIds: List<String>,
    installedPackIds: List<String>,
    customCollections: List<CustomCollectionEntity>,
    downloadingPackId: String?,
    downloadProgress: Float,
    onSelectSection: (LibrarySection) -> Unit,
    onSelectTone: (SynthTone) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDownloadPack: (String) -> Unit,
    onCreateCollection: (String, List<String>) -> Unit,
    onToggleToneInCollection: (Long, String) -> Unit,
    onDeleteCollection: (Long) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeCollectionId by remember { mutableStateOf<Long?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newCollectionName by remember { mutableStateOf("") }

    val favoriteSet = remember(favoriteIds) { favoriteIds.toSet() }
    val recentSet = remember(recentIds) { recentIds.toSet() }
    val installedPackSet = remember(installedPackIds) { installedPackIds.toSet() }
    val customToneIdSet = remember(customCollections, activeCollectionId) {
        if (activeCollectionId != null) {
            customCollections.firstOrNull { it.id == activeCollectionId }
                ?.toneIdsCsv?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
        } else {
            customCollections.flatMap { it.toneIdsCsv.split(",") }.filter { it.isNotBlank() }.toSet()
        }
    }

    val filteredTones = remember(
        searchQuery,
        selectedSection,
        favoriteSet,
        recentSet,
        installedPackSet,
        customToneIdSet,
        recentIds
    ) {
        val base = SynthCatalog.tones.filter { tone ->
            tone.matchesLibrarySection(
                section = selectedSection,
                favoriteIds = favoriteSet,
                recentIds = recentSet,
                installedPacks = installedPackSet,
                customToneIds = customToneIdSet
            )
        }
        val ordered = if (selectedSection == LibrarySection.RECENT) {
            val rank = recentIds.withIndex().associate { it.value to it.index }
            base.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
        } else {
            base
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) ordered
        else ordered.filter { tone ->
            tone.name.contains(q, ignoreCase = true) ||
                tone.category.label.contains(q, ignoreCase = true) ||
                tone.subCategory.contains(q, ignoreCase = true) ||
                tone.inspirationTag.contains(q, ignoreCase = true)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        val cardMaxHeight = (maxHeight * 0.84f).coerceIn(200.dp, 400.dp)

        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .heightIn(max = cardMaxHeight)
                .border(1.2.dp, GoldAccent.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {} // Consume inside clicks so keyboard scrim doesn't dismiss
                )
                .testTag("floating_instrument_dropdown"),
            shape = RoundedCornerShape(16.dp),
            color = DropdownSurfaceDark,
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Top Search + Custom Collection + Close Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DropdownCardDark)
                            .border(1.dp, GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search instruments",
                            tint = GoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search ${SynthCatalog.tones.size} instruments, CFX, DX7, Sitar...",
                                    color = SilkScreenWhite.copy(alpha = 0.45f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = SilkScreenWhite, fontSize = 12.sp),
                                cursorBrush = SolidColor(GoldBright),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .testTag("dropdown_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("dropdown_clear_search")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = SilkScreenWhite.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(GoldDeep)
                            .border(1.dp, GoldAccent, RoundedCornerShape(10.dp))
                            .clickable { showCreateDialog = true }
                            .padding(horizontal = 10.dp)
                            .testTag("dropdown_add_collection_btn"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New collection",
                            tint = GoldBright,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Collection",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GoldBright
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dropdown_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close instrument selector",
                            tint = SilkScreenWhite
                        )
                    }
                }

                // Category & Library Section Filter Tabs
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(LibrarySection.entries, key = { it.name }) { sec ->
                        val active = sec == selectedSection
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (active) GoldAccent else DropdownCardDark)
                                .border(
                                    width = 1.dp,
                                    color = if (active) GoldBright else GoldAccent.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .clickable {
                                    if (sec != LibrarySection.CUSTOM) activeCollectionId = null
                                    onSelectSection(sec)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("dropdown_section_${sec.name}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sec.label,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color(0xFF140D02) else SilkScreenWhite.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Custom Collection Pills when Custom tab is active
                if (selectedSection == LibrarySection.CUSTOM && customCollections.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(customCollections, key = { it.id }) { col ->
                            val isSel = activeCollectionId == col.id
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) GoldDeep else DropdownCardDark)
                                    .border(
                                        1.dp,
                                        if (isSel) GoldBright else GoldAccent.copy(alpha = 0.35f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        activeCollectionId = if (isSel) null else col.id
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LibraryMusic,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${col.name} (${col.toneIdsCsv.split(',').count { it.isNotBlank() }})",
                                    fontSize = 11.sp,
                                    color = if (isSel) GoldBright else SilkScreenWhite
                                )
                                Spacer(Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onDeleteCollection(col.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete collection ${col.name}",
                                        tint = SilkScreenWhite.copy(alpha = 0.55f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Instrument Rows
                if (filteredTones.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "No matching instruments in ${selectedSection.label}",
                                fontSize = 12.sp,
                                color = SilkScreenWhite.copy(alpha = 0.7f)
                            )
                            Spacer(Modifier.height(6.dp))
                            TextButton(onClick = {
                                searchQuery = ""
                                onSelectSection(LibrarySection.ALL)
                            }) {
                                Text("Show All Instruments", color = GoldBright, fontSize = 12.sp)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = PaddingValues(bottom = 4.dp)
                    ) {
                        items(filteredTones, key = { it.id }) { tone ->
                            val isSelected = tone.id == currentTone.id
                            val isFav = tone.id in favoriteSet
                            val pack = tone.packId?.let { SynthCatalog.findPackById(it) }
                            val isInstalled = pack == null || pack.isCoreBundled || (tone.packId in installedPackSet)
                            val isDownloading = downloadingPackId != null && downloadingPackId == tone.packId

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) DropdownRowSelected else DropdownCardDark)
                                    .border(
                                        width = if (isSelected) 1.2.dp else 0.5.dp,
                                        color = if (isSelected) GoldBright else GoldAccent.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        if (isInstalled) {
                                            onSelectTone(tone)
                                        } else if (pack != null && !isDownloading) {
                                            onDownloadPack(pack.id)
                                        }
                                    }
                                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                    .testTag("dropdown_tone_${tone.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) GoldAccent else GoldDeep),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tone.category.shortLabel.take(3),
                                        fontFamily = ShareTechMonoFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color(0xFF140D02) else GoldBright
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = tone.name,
                                            modifier = Modifier.weight(1f, fill = false),
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) GoldBright else SilkScreenWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (tone.inspirationTag.isNotEmpty()) {
                                            Spacer(Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(GoldDeep)
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = tone.inspirationTag,
                                                    fontFamily = ShareTechMonoFontFamily,
                                                    fontSize = 9.sp,
                                                    color = GoldBright
                                                )
                                            }
                                        }
                                    }
                                    val subMeta = buildString {
                                        append(tone.category.label)
                                        if (tone.subCategory.isNotEmpty()) append(" · ${tone.subCategory}")
                                        if (pack != null && !isInstalled) append(" · ${pack.name} (${pack.sizeMb} MB)")
                                    }
                                    Text(
                                        text = subMeta,
                                        fontFamily = ShareTechMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = SilkScreenWhite.copy(alpha = 0.68f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (!isInstalled && pack != null) {
                                    if (isDownloading) {
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            modifier = Modifier.padding(horizontal = 8.dp).width(78.dp)
                                        ) {
                                            LinearProgressIndicator(
                                                progress = { downloadProgress.coerceIn(0f, 1f) },
                                                modifier = Modifier.fillMaxWidth().height(4.dp),
                                                color = GoldBright
                                            )
                                            Text(
                                                text = "${(downloadProgress * 100).toInt()}%",
                                                fontFamily = ShareTechMonoFontFamily,
                                                fontSize = 9.sp,
                                                color = GoldBright
                                            )
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(GoldDeep)
                                                .border(1.dp, GoldAccent, RoundedCornerShape(8.dp))
                                                .clickable { onDownloadPack(pack.id) }
                                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                                .testTag("dropdown_download_${pack.id}"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Download,
                                                contentDescription = "Download ${pack.name}",
                                                tint = GoldBright,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "${pack.sizeMb} MB",
                                                fontFamily = ShareTechMonoFontFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = GoldBright
                                            )
                                        }
                                    }
                                } else {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected instrument",
                                            tint = GoldBright,
                                            modifier = Modifier
                                                .padding(horizontal = 4.dp)
                                                .size(20.dp)
                                                .testTag("dropdown_check_${tone.id}")
                                        )
                                    }
                                    if (activeCollectionId != null) {
                                        IconButton(
                                            onClick = { onToggleToneInCollection(activeCollectionId!!, tone.id) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LibraryMusic,
                                                contentDescription = "Toggle in collection",
                                                tint = GoldBright,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onToggleFavorite(tone.id) },
                                        modifier = Modifier.testTag("dropdown_fav_${tone.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = if (isFav) "Remove from favourites" else "Add to favourites",
                                            tint = if (isFav) GoldBright else SilkScreenWhite.copy(alpha = 0.5f),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Sound Collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Starts with '${currentTone.name}'. You can switch to Custom tab anytime to add or filter.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = newCollectionName,
                        onValueChange = { newCollectionName = it },
                        singleLine = true,
                        label = { Text("Collection Name") },
                        placeholder = { Text("e.g. Live Worship Set") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newCollectionName.trim().ifEmpty { "My Custom Bank" }
                        onCreateCollection(clean, listOf(currentTone.id))
                        newCollectionName = ""
                        showCreateDialog = false
                        onSelectSection(LibrarySection.CUSTOM)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF140D02))
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}
