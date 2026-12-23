package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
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
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SynthCatalog
import com.example.ui.AppSection
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.LedAmberOn
import com.example.ui.theme.LedCyanOn
import com.example.ui.theme.LedGreenOn
import com.example.ui.theme.LedRedOn
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.MetalBezel
import com.example.ui.theme.PanelMatte
import com.example.ui.theme.PanelRaised
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenDim
import com.example.ui.theme.SilkScreenWhite

private data class HomeModuleCard(
    val section: AppSection,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun HomeScreen(
    state: SynthUiState,
    favoriteToneIds: List<String>,
    polyVoices: Int,
    midiStatus: String,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val modules = listOf(
        HomeModuleCard(AppSection.KEYBOARD, "Stage Keyboard", "${state.settings.keyboardLayout.label} Multi-Touch", Icons.Default.Piano, CrimsonBright),
        HomeModuleCard(AppSection.INSTRUMENTS, "Instruments", "${SynthCatalog.tones.size} Pro Tones", Icons.Default.QueueMusic, LedCyanOn),
        HomeModuleCard(AppSection.SYNTH_LAB, "Synth Lab", "VA · FM · WT · Scope", Icons.Default.Waves, LedCyanOn),
        HomeModuleCard(AppSection.SOUND_EDITOR, "Effects Rack", "EQ · Tape · Wah · Gate", Icons.Default.Tune, LedAmberOn),
        HomeModuleCard(AppSection.ARRANGER, "Arranger", "Scenes · Roll · Setlist", Icons.Default.Build, CrimsonBright),
        HomeModuleCard(AppSection.SAMPLER, "Sample Workshop", "Mic Capture & Trim", Icons.Default.Mic, LedGreenOn),
        HomeModuleCard(AppSection.ACADEMY, "Piano Academy", "Staff Lessons & Score", Icons.Default.School, LedAmberOn),
        HomeModuleCard(AppSection.AUDIO_PADS, "Audio Pads", "16 Velocity Pads", Icons.Default.GridView, LedGreenOn),
        HomeModuleCard(AppSection.RHYTHM, "Rhythm Machine", "Indian & Western Grooves", Icons.Default.GraphicEq, LedRedOn),
        HomeModuleCard(AppSection.RECORDING_STUDIO, "Recording Studio", "WAV & MIDI Capture", Icons.Default.Mic, LedAmberOn),
        HomeModuleCard(AppSection.MIDI, "MIDI Console", midiStatus, Icons.Default.Usb, LedCyanOn),
        HomeModuleCard(AppSection.SOUND_LIBRARY, "Sound Library", "Presets & WAV Import", Icons.Default.FolderSpecial, LedGreenOn),
        HomeModuleCard(AppSection.AI_COMPOSER, "AI Studio", "10 Creative Modes", Icons.Default.AutoAwesome, LedCyanOn),
        HomeModuleCard(AppSection.DIAGNOSTICS, "Diagnostics & Packs", "14 Expansion Packs", Icons.Default.Speed, LedGreenOn),
        HomeModuleCard(AppSection.SETTINGS, "System Setup", "${state.settings.sampleRate / 1000}kHz · ${state.settings.polyphony}V", Icons.Default.Settings, SilkScreenDim)
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Stage Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_synth_hero_1797751030451),
                    contentDescription = "RedStage X Hardware Synthesizer Studio",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.2f),
                                    Color.Black.copy(alpha = 0.65f),
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = "STAGE DIGITAL SYNTHESIZER",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 11.sp,
                        color = chassis.lcdText,
                        letterSpacing = 1.4.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "RedStage X",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { viewModel.navigateTo(AppSection.KEYBOARD) },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonBright),
                            modifier = Modifier.testTag("home_play_now_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PLAY KEYBOARD")
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(PanelMatte.copy(alpha = 0.85f))
                                .border(1.dp, MetalBezel, RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "${state.primaryTone.name} · ${state.bpm} BPM",
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 10.sp,
                                color = chassis.lcdText
                            )
                        }
                    }
                }
            }
        }

        // Quick-Load Performance Presets Carousel
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "PERFORMANCE PRESETS",
                    style = MaterialTheme.typography.labelLarge,
                    color = chassis.screenSubTextColor
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SynthCatalog.factoryPresets.take(8).forEach { fp ->
                        val active = state.presetName == fp.name
                        Column(
                            modifier = Modifier
                                .width(152.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) CrimsonDeep else PanelMatte)
                                .border(1.dp, if (active) CrimsonBright else MetalBezel, RoundedCornerShape(10.dp))
                                .clickable {
                                    viewModel.loadFactoryPreset(fp.id)
                                    viewModel.navigateTo(AppSection.KEYBOARD)
                                }
                                .padding(12.dp)
                        ) {
                            Text(
                                text = fp.category.label.uppercase(),
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 9.sp,
                                color = if (active) LedAmberOn else chassis.lcdTextDim
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = fp.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = SilkScreenWhite,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${fp.playMode.label} · ${SynthCatalog.findById(fp.primaryToneId).category.shortLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SilkScreenDim
                            )
                        }
                    }
                }
            }
        }

        // Favorite Tones Quick Strip
        item {
            val favTones = SynthCatalog.tones.filter { it.id in favoriteToneIds }.ifEmpty {
                SynthCatalog.tones.filter { it.isFavoriteDefault }
            }
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "FAVORITE INSTRUMENTS",
                    style = MaterialTheme.typography.labelLarge,
                    color = chassis.screenSubTextColor
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    favTones.forEach { tone ->
                        val selected = state.primaryTone.id == tone.id
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) PanelRaised else PanelMatte)
                                .border(1.dp, if (selected) chassis.secondaryLed else MetalBezel, RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.selectPrimaryTone(tone, preview = true)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = chassis.secondaryLed, modifier = Modifier.size(16.dp))
                            Text(tone.name, style = MaterialTheme.typography.titleSmall, color = SilkScreenWhite)
                        }
                    }
                }
            }
        }

        // Console Modules Grid (2 columns)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "SYNTHESIZER WORKSPACES",
                    style = MaterialTheme.typography.labelLarge,
                    color = chassis.screenSubTextColor
                )
                modules.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { card ->
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PanelMatte)
                                    .border(1.dp, MetalBezel, RoundedCornerShape(10.dp))
                                    .clickable { viewModel.navigateTo(card.section) }
                                    .testTag("home_card_${card.section.name.lowercase()}")
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(card.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(card.icon, contentDescription = null, tint = card.accent, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(card.title, style = MaterialTheme.typography.titleSmall, color = SilkScreenWhite, maxLines = 1)
                                    Text(card.subtitle, style = MaterialTheme.typography.bodySmall, color = SilkScreenDim, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Audio Engine Telemetry Footer
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 18.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(chassis.lcdBg)
                    .border(1.dp, MetalBezel, RoundedCornerShape(8.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("ENGINE: ${state.settings.sampleRate / 1000}kHz / ${state.settings.bufferFrames}f", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = chassis.lcdText)
                Text("POLY: $polyVoices/${state.settings.polyphony}", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = chassis.lcdText)
                Text("OFFLINE READY", fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = LedGreenOn)
            }
        }
    }
}
