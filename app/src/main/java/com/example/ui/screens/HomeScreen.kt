package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SynthCatalog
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

private data class StudioCategoryCard(
    val section: AppSection,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String
)

@Composable
fun HomeScreen(
    state: SynthUiState,
    projectsCount: Int,
    recordingsCount: Int,
    polyVoices: Int,
    midiStatus: String,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current

    val instrumentCards = listOf(
        StudioCategoryCard(AppSection.KEYBOARD, "Piano", "Grand · EP · 88 Keys", Icons.Default.Piano, CrimsonBright, "home_card_piano"),
        StudioCategoryCard(AppSection.AUDIO_PADS, "Drums", "5 Kits · 16 Velocity Pads", Icons.Default.GridView, LedAmberOn, "home_card_drums"),
        StudioCategoryCard(AppSection.GUITAR, "Guitar", "6-String · Chords · Strum", Icons.Default.MusicNote, Color(0xFFFF8A50), "home_card_guitar"),
        StudioCategoryCard(AppSection.BASS, "Bass", "4-String · Finger · Synth", Icons.Default.GraphicEq, LedCyanOn, "home_card_bass"),
        StudioCategoryCard(AppSection.SYNTH_LAB, "Synthesizer", "VA · FM · WT · Scope", Icons.Default.Waves, Color(0xFF8C7DFF), "home_card_synthesizer"),
        StudioCategoryCard(AppSection.STRINGS_STUDIO, "Violin & Strings", "Bow Expr · Cello · Orch", Icons.Default.QueueMusic, Color(0xFFF48FB1), "home_card_strings"),
        StudioCategoryCard(AppSection.WIND_STUDIO, "Flute & Wind", "Breath · Sax · Shehnai", Icons.Default.Air, LedGreenOn, "home_card_wind"),
        StudioCategoryCard(AppSection.ORGAN_STUDIO, "Organ", "9 Drawbars · Rotary", Icons.Default.Tune, Color(0xFFFFCA28), "home_card_organ")
    )

    val studioCards = listOf(
        StudioCategoryCard(AppSection.MUSIC_STUDIO, "Music Production Studio", "Multitrack · Roll · Mix · FX", Icons.Default.DashboardCustomize, CrimsonBright, "home_card_music_studio"),
        StudioCategoryCard(AppSection.RHYTHM, "Beat Maker", "Step Sequencer · Grooves", Icons.Default.GraphicEq, LedAmberOn, "home_card_beat_maker"),
        StudioCategoryCard(AppSection.ARRANGER, "Song Maker", "Sections · Chords · Roll", Icons.Default.QueueMusic, LedCyanOn, "home_card_song_maker"),
        StudioCategoryCard(AppSection.RECORDING_STUDIO, "Recording Studio", "WAV + MIDI · Overdub", Icons.Default.FiberManualRecord, LedRedOn, "home_card_recording_studio"),
        StudioCategoryCard(AppSection.MIDI, "MIDI Studio", midiStatus.take(22), Icons.Default.Usb, LedGreenOn, "home_card_midi_studio")
    )

    val libraryCards = listOf(
        StudioCategoryCard(AppSection.MY_PROJECTS, "My Projects", "$projectsCount saved locally", Icons.Default.FolderOpen, LedCyanOn, "home_card_my_projects"),
        StudioCategoryCard(AppSection.MY_RECORDINGS, "My Recordings", "$recordingsCount takes saved", Icons.Default.LibraryMusic, LedAmberOn, "home_card_my_recordings")
    )

    val moreTools = listOf(
        Triple(AppSection.ACADEMY, "Academy", Icons.Default.School),
        Triple(AppSection.SAMPLER, "Sampler", Icons.Default.Mic),
        Triple(AppSection.SOUND_LIBRARY, "Song Library", Icons.Default.FolderSpecial),
        Triple(AppSection.AI_COMPOSER, "AI Studio", Icons.Default.AutoAwesome),
        Triple(AppSection.DIAGNOSTICS, "Sound Packs", Icons.Default.Speed),
        Triple(AppSection.SETTINGS, "Settings", Icons.Default.Settings)
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val columns = if (maxWidth >= 600.dp) 4 else 2
        val isShortLandscape = maxHeight < 480.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(if (isShortLandscape) 12.dp else 16.dp)
        ) {
            // Hero Studio Banner (compact horizontal layout in landscape)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isShortLandscape) 144.dp else 192.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.hero_music_studio_1798097585094),
                        contentDescription = "All-in-One Music Studio",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.25f),
                                        Color.Black.copy(alpha = 0.62f),
                                        MaterialTheme.colorScheme.background
                                    )
                                )
                            )
                    )
                    // Top minimal brand + settings button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "REDSTAGE X · ${state.settings.sampleRate / 1000}kHz LOW LATENCY · LANDSCAPE STUDIO",
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 10.sp,
                                color = chassis.lcdText
                            )
                        }
                        IconButton(
                            onClick = { viewModel.navigateTo(AppSection.SETTINGS) },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.50f))
                                .testTag("home_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Studio Settings",
                                tint = Color.White
                            )
                        }
                    }

                    // Bottom hero copy + clean primary CTAs arranged horizontally for landscape efficiency
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "MUSIC STUDIO",
                                style = if (isShortLandscape) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Choose an instrument or production workspace to begin",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { viewModel.openWorkspace(AppSection.KEYBOARD) },
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonBright),
                                modifier = Modifier.height(48.dp).testTag("home_play_piano_btn")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Play Piano")
                            }
                            OutlinedButton(
                                onClick = { viewModel.navigateTo(AppSection.MUSIC_STUDIO) },
                                modifier = Modifier.height(48.dp).testTag("home_open_studio_btn")
                            ) {
                                Text("Open Studio", color = Color.White)
                            }
                        }
                    }
                }
            }

            // Section 1: Play Instruments (8 requested categories)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeading(
                        title = "PLAY INSTRUMENTS",
                        badge = "${SynthCatalog.tones.size} SOUNDS",
                        titleColor = chassis.screenTitleColor,
                        badgeColor = chassis.screenSubTextColor
                    )
                    instrumentCards.chunked(columns).forEach { rowCards ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowCards.forEach { card ->
                                CategoryTile(
                                    card = card,
                                    onClick = { viewModel.openWorkspace(card.section) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowCards.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Section 2: Create & Produce (5 requested studio workspaces)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeading(
                        title = "CREATE & PRODUCE",
                        badge = "${state.bpm} BPM",
                        titleColor = chassis.screenTitleColor,
                        badgeColor = chassis.screenSubTextColor
                    )
                    // Lead full-width card for Music Production Studio
                    val mainDaw = studioCards.first()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF3E1017), PanelMatte)
                                )
                            )
                            .border(1.2.dp, CrimsonBright.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .clickable { viewModel.navigateTo(mainDaw.section) }
                            .testTag(mainDaw.tag)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CrimsonBright.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(mainDaw.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mainDaw.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SilkScreenWhite)
                            Text(mainDaw.subtitle, style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
                        }
                        Icon(Icons.Default.PlayArrow, contentDescription = "Open Production Studio", tint = CrimsonBright)
                    }

                    studioCards.drop(1).chunked(if (columns == 4) 4 else 2).forEach { rowCards ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowCards.forEach { card ->
                                CategoryTile(
                                    card = card,
                                    onClick = { viewModel.navigateTo(card.section) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            val targetCols = if (columns == 4) 4 else 2
                            repeat(targetCols - rowCards.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Section 3: My Library (My Projects & My Recordings)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeading(
                        title = "MY LIBRARY",
                        badge = "LOCAL STORAGE",
                        titleColor = chassis.screenTitleColor,
                        badgeColor = chassis.screenSubTextColor
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        libraryCards.forEach { card ->
                            CategoryTile(
                                card = card,
                                onClick = { viewModel.navigateTo(card.section) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Compact Extra Tools Strip (keeps Home airy while preserving all extra modules)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "MORE TOOLS",
                        style = MaterialTheme.typography.labelLarge,
                        color = chassis.screenSubTextColor
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        moreTools.forEach { (sec, label, icon) ->
                            Row(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(PanelMatte)
                                    .border(1.dp, MetalBezel, RoundedCornerShape(24.dp))
                                    .clickable { viewModel.navigateTo(sec) }
                                    .testTag("home_tool_${sec.name.lowercase()}")
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = chassis.lcdText, modifier = Modifier.size(16.dp))
                                Text(label, style = MaterialTheme.typography.labelMedium, color = SilkScreenWhite)
                            }
                        }
                    }
                }
            }

            // Clean Engine Status Footer
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(chassis.lcdBg)
                        .border(1.dp, MetalBezel, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("BUFFER: ${state.settings.bufferFrames}f", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = chassis.lcdText)
                    Text("POLY: $polyVoices/${state.settings.polyphony}", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = chassis.lcdText)
                    Text("OFFLINE READY", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = LedGreenOn)
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(
    title: String,
    badge: String,
    titleColor: Color,
    badgeColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = titleColor,
            letterSpacing = 1.sp
        )
        Text(
            text = badge,
            fontFamily = ShareTechMonoFontFamily,
            fontSize = 10.sp,
            color = badgeColor
        )
    }
}

@Composable
private fun CategoryTile(
    card: StudioCategoryCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(74.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(PanelMatte)
            .border(1.dp, MetalBezel, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(card.tag)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(card.accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = card.icon,
                contentDescription = card.title,
                tint = card.accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = card.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = SilkScreenWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = card.subtitle,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = SilkScreenDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
