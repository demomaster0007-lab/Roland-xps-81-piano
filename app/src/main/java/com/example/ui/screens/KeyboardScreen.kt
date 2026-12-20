package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.audio.ArpPattern
import com.example.audio.InterfaceMode
import com.example.audio.KeyboardLayout
import com.example.audio.MusicTheory
import com.example.audio.PlayMode
import com.example.audio.ToneCategory
import com.example.ui.AppSection
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.components.HardwareLedButton
import com.example.ui.components.KeyboardOctaveMiniMap
import com.example.ui.components.SynthChassisBox
import com.example.ui.components.SynthControlWheel
import com.example.ui.components.SynthLcdDisplay
import com.example.ui.components.SynthRotaryKnob
import com.example.ui.components.SynthVerticalFader
import com.example.ui.components.SynthKeyboard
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
fun KeyboardScreen(
    state: SynthUiState,
    polyVoices: Int,
    peakLevel: Float,
    midiStatus: String,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    var scrollRequestMidi by remember { mutableIntStateOf(60) }

    val activeFxTags = remember(state.effects) {
        buildList {
            if (state.effects.reverbLevel > 0.05f) add("REV:${state.effects.reverbType.label}")
            if (state.effects.chorusLevel > 0.05f) add("CHO")
            if (state.effects.delayLevel > 0.05f) add("DLY")
            if (state.effects.distortion > 0.05f) add("DRV")
            if (state.effects.flangerLevel > 0.05f) add("FLG")
            if (state.effects.phaserLevel > 0.05f) add("PHS")
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        SynthChassisBox(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (!state.immersiveKeyboard && state.showControlPanels) {
                    // --- HARDWARE CONTROL DECK ---
                    if (isWide) {
                        // LANDSCAPE PRO CONSOLE (Authentic red stage synth deck)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.46f)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // LEFT: Pitch / Mod Wheels + Master Vol + Octave/Transpose
                            Row(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PanelMatte.copy(alpha = 0.85f))
                                    .border(1.dp, MetalBezel, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SynthControlWheel(
                                    label = "PITCH",
                                    value = state.pitchBend,
                                    isPitchBend = true,
                                    onValueChange = viewModel::setPitchBend,
                                    height = 76.dp
                                )
                                SynthControlWheel(
                                    label = "MOD",
                                    value = state.modWheel,
                                    isPitchBend = false,
                                    onValueChange = viewModel::setModWheel,
                                    height = 76.dp
                                )
                                SynthRotaryKnob(
                                    label = "MASTER",
                                    value = state.effects.masterVolume,
                                    onValueChange = { v -> viewModel.updateEffects { it.copy(masterVolume = v) } },
                                    knobSize = 48.dp,
                                    accentColor = LedRedOn
                                )
                            }

                            // CENTER: Realistic Backlit LCD + Category & Performance Buttons
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SynthLcdDisplay(
                                        toneName = state.primaryTone.name,
                                        toneNumber = state.primaryTone.number,
                                        categoryShort = state.primaryTone.category.shortLabel,
                                        presetName = state.presetName,
                                        octaveShift = state.octaveShift,
                                        transpose = state.transpose,
                                        bpm = state.bpm,
                                        volumePct = (state.effects.masterVolume * 100).toInt(),
                                        polyVoices = polyVoices,
                                        maxPoly = state.settings.polyphony,
                                        activeFxTags = activeFxTags,
                                        midiStatus = midiStatus,
                                        detectedChord = state.detectedChord,
                                        isRecording = state.isRecording,
                                        peakLevel = peakLevel,
                                        compact = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { viewModel.navigateTo(AppSection.INSTRUMENTS) }
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(
                                            onClick = viewModel::toggleImmersiveKeyboard,
                                            modifier = Modifier.testTag("toggle_immersive_btn")
                                        ) {
                                            Icon(Icons.Default.Fullscreen, contentDescription = "Full screen keyboard", tint = SilkScreenWhite)
                                        }
                                        IconButton(
                                            onClick = { viewModel.navigateTo(AppSection.AI_COMPOSER) },
                                            modifier = Modifier.testTag("open_ai_btn")
                                        ) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = "AI Chord Studio", tint = LedCyanOn)
                                        }
                                    }
                                }

                                // Category LED strip
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    ToneCategory.entries.forEach { cat ->
                                        HardwareLedButton(
                                            label = cat.shortLabel,
                                            active = state.activeCategory == cat,
                                            onClick = { viewModel.selectCategory(cat) },
                                            modifier = Modifier.width(58.dp)
                                        )
                                    }
                                }

                                // Performance mode buttons
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    HardwareLedButton("SUS", state.sustainOn, viewModel::toggleSustain, Modifier.width(54.dp), LedGreenOn, "btn_sustain")
                                    HardwareLedButton("SPLIT", state.playMode == PlayMode.SPLIT, {
                                        viewModel.setPlayMode(if (state.playMode == PlayMode.SPLIT) PlayMode.SINGLE else PlayMode.SPLIT)
                                    }, Modifier.width(58.dp), LedAmberOn, "btn_split")
                                    HardwareLedButton("DUAL", state.playMode == PlayMode.DUAL, {
                                        viewModel.setPlayMode(if (state.playMode == PlayMode.DUAL) PlayMode.SINGLE else PlayMode.DUAL)
                                    }, Modifier.width(56.dp), LedCyanOn, "btn_dual")
                                    HardwareLedButton("CHORD", state.chordModeOn, viewModel::toggleChordMode, Modifier.width(62.dp), LedGreenOn, "btn_chord")
                                    HardwareLedButton("ARP", state.arpPattern != ArpPattern.OFF, {
                                        val next = if (state.arpPattern == ArpPattern.OFF) ArpPattern.UP else ArpPattern.OFF
                                        viewModel.setArpPattern(next)
                                    }, Modifier.width(52.dp), LedCyanOn, "btn_arp")
                                    HardwareLedButton("LOCK", state.keyLockEnabled, viewModel::toggleKeyLock, Modifier.width(56.dp), LedAmberOn)
                                    HardwareLedButton(if (state.isRhythmPlaying) "STOP" else "BEAT", state.isRhythmPlaying, viewModel::toggleRhythmPlayback, Modifier.width(56.dp), LedRedOn)
                                }
                            }

                            // RIGHT: Live Sound Modifier Faders + Quick 4 Pads
                            Row(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PanelMatte.copy(alpha = 0.85f))
                                    .border(1.dp, MetalBezel, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SynthVerticalFader("CUT", state.effects.cutoff, { v -> viewModel.updateEffects { it.copy(cutoff = v) } }, height = 84.dp, accentColor = LedCyanOn)
                                SynthVerticalFader("RES", state.effects.resonance, { v -> viewModel.updateEffects { it.copy(resonance = v * 0.9f) } }, height = 84.dp, accentColor = LedCyanOn)
                                SynthVerticalFader("ATK", (state.effects.attackOffset + 0.2f).coerceIn(0f, 1f), { v -> viewModel.updateEffects { it.copy(attackOffset = v - 0.2f) } }, height = 84.dp, accentColor = LedAmberOn)
                                SynthVerticalFader("REL", (state.effects.releaseOffset + 0.2f).coerceIn(0f, 1f), { v -> viewModel.updateEffects { it.copy(releaseOffset = v - 0.2f) } }, height = 84.dp, accentColor = LedAmberOn)
                                SynthVerticalFader("REV", state.effects.reverbLevel, { v -> viewModel.updateEffects { it.copy(reverbLevel = v) } }, height = 84.dp, accentColor = LedGreenOn)
                                SynthVerticalFader("CHO", state.effects.chorusLevel, { v -> viewModel.updateEffects { it.copy(chorusLevel = v) } }, height = 84.dp, accentColor = LedGreenOn)
                            }
                        }
                    } else {
                        // PORTRAIT HARDWARE CONSOLE (Crisp stacked layout for handheld phones)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Brand header + utility icons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "REDSTAGE X",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SilkScreenWhite,
                                        letterSpacing = 1.6.sp
                                    )
                                    Text(
                                        text = "MULTI-ENGINE STAGE SYNTHESIZER",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SilkScreenDim.copy(alpha = 0.85f),
                                        fontSize = 8.sp
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { viewModel.navigateTo(AppSection.AI_COMPOSER) }) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = "AI Chord Studio", tint = LedCyanOn)
                                    }
                                    IconButton(onClick = viewModel::panicAllNotes) {
                                        Icon(Icons.Default.VolumeOff, contentDescription = "Silence all notes", tint = SilkScreenWhite)
                                    }
                                    IconButton(onClick = viewModel::toggleImmersiveKeyboard) {
                                        Icon(Icons.Default.Fullscreen, contentDescription = "Full screen keyboard", tint = SilkScreenWhite)
                                    }
                                }
                            }

                            // LCD Display
                            SynthLcdDisplay(
                                toneName = state.primaryTone.name,
                                toneNumber = state.primaryTone.number,
                                categoryShort = state.primaryTone.category.shortLabel,
                                presetName = state.presetName,
                                octaveShift = state.octaveShift,
                                transpose = state.transpose,
                                bpm = state.bpm,
                                volumePct = (state.effects.masterVolume * 100).toInt(),
                                polyVoices = polyVoices,
                                maxPoly = state.settings.polyphony,
                                activeFxTags = activeFxTags,
                                midiStatus = midiStatus,
                                detectedChord = state.detectedChord,
                                isRecording = state.isRecording,
                                peakLevel = peakLevel,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.navigateTo(AppSection.INSTRUMENTS) }
                            )

                            // Category Selection Strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                ToneCategory.entries.forEach { cat ->
                                    HardwareLedButton(
                                        label = cat.shortLabel,
                                        active = state.activeCategory == cat,
                                        onClick = { viewModel.selectCategory(cat) },
                                        modifier = Modifier.width(58.dp),
                                        testTag = "cat_${cat.shortLabel}"
                                    )
                                }
                            }

                            // Wheels + Sound Modifiers compact rack
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PanelMatte.copy(alpha = 0.88f))
                                    .border(1.dp, MetalBezel, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                SynthControlWheel("PITCH", state.pitchBend, true, viewModel::setPitchBend, height = 74.dp)
                                SynthControlWheel("MOD", state.modWheel, false, viewModel::setModWheel, height = 74.dp)
                                SynthVerticalFader("VOL", state.effects.masterVolume, { v -> viewModel.updateEffects { it.copy(masterVolume = v) } }, height = 74.dp, accentColor = LedRedOn)
                                SynthVerticalFader("CUT", state.effects.cutoff, { v -> viewModel.updateEffects { it.copy(cutoff = v) } }, height = 74.dp, accentColor = LedCyanOn)
                                SynthVerticalFader("RES", state.effects.resonance, { v -> viewModel.updateEffects { it.copy(resonance = v * 0.9f) } }, height = 74.dp, accentColor = LedCyanOn)
                                SynthVerticalFader("ATK", (state.effects.attackOffset + 0.2f).coerceIn(0f, 1f), { v -> viewModel.updateEffects { it.copy(attackOffset = v - 0.2f) } }, height = 74.dp, accentColor = LedAmberOn)
                                SynthVerticalFader("REL", (state.effects.releaseOffset + 0.2f).coerceIn(0f, 1f), { v -> viewModel.updateEffects { it.copy(releaseOffset = v - 0.2f) } }, height = 74.dp, accentColor = LedAmberOn)
                                SynthVerticalFader("REV", state.effects.reverbLevel, { v -> viewModel.updateEffects { it.copy(reverbLevel = v) } }, height = 74.dp, accentColor = LedGreenOn)
                                SynthVerticalFader("CHO", state.effects.chorusLevel, { v -> viewModel.updateEffects { it.copy(chorusLevel = v) } }, height = 74.dp, accentColor = LedGreenOn)
                            }

                            // Performance LED Controls Strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                HardwareLedButton("SUS", state.sustainOn, viewModel::toggleSustain, Modifier.width(52.dp), LedGreenOn)
                                HardwareLedButton("SPLIT", state.playMode == PlayMode.SPLIT, {
                                    viewModel.setPlayMode(if (state.playMode == PlayMode.SPLIT) PlayMode.SINGLE else PlayMode.SPLIT)
                                }, Modifier.width(58.dp), LedAmberOn)
                                HardwareLedButton("DUAL", state.playMode == PlayMode.DUAL, {
                                    viewModel.setPlayMode(if (state.playMode == PlayMode.DUAL) PlayMode.SINGLE else PlayMode.DUAL)
                                }, Modifier.width(56.dp), LedCyanOn)
                                HardwareLedButton("LAYER", state.playMode == PlayMode.LAYER, {
                                    viewModel.setPlayMode(if (state.playMode == PlayMode.LAYER) PlayMode.SINGLE else PlayMode.LAYER)
                                }, Modifier.width(60.dp), LedCyanOn)
                                HardwareLedButton("CHORD", state.chordModeOn, viewModel::toggleChordMode, Modifier.width(62.dp), LedGreenOn)
                                HardwareLedButton("ARP", state.arpPattern != ArpPattern.OFF, {
                                    viewModel.setArpPattern(if (state.arpPattern == ArpPattern.OFF) ArpPattern.UP else ArpPattern.OFF)
                                }, Modifier.width(52.dp), LedCyanOn)
                                HardwareLedButton(if (state.isRhythmPlaying) "STOP" else "BEAT", state.isRhythmPlaying, viewModel::toggleRhythmPlayback, Modifier.width(56.dp), LedRedOn)
                                HardwareLedButton("PADS", false, { viewModel.navigateTo(AppSection.AUDIO_PADS) }, Modifier.width(56.dp), LedAmberOn)
                            }
                        }
                    }
                }

                // --- INTERFACE MODE & VISIBLE KEYS STRIP ---
                if (!state.immersiveKeyboard) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1A0F11))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        InterfaceMode.entries.forEach { mode ->
                            HardwareLedButton(
                                label = mode.label.uppercase(),
                                active = state.interfaceMode == mode,
                                onClick = { viewModel.setInterfaceMode(mode) },
                                ledColor = LedAmberOn,
                                modifier = Modifier.width(86.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        listOf(0, 12, 24, 36, 49, 61, 76, 88).forEach { vk ->
                            val label = if (vk == 0) "AUTO" else "${vk}V"
                            HardwareLedButton(
                                label = label,
                                active = state.visibleKeysTarget == vk,
                                onClick = {
                                    if (vk >= 49) {
                                        val layout = when (vk) {
                                            49 -> KeyboardLayout.KEYS_49
                                            61 -> KeyboardLayout.KEYS_61
                                            76 -> KeyboardLayout.KEYS_76
                                            88 -> KeyboardLayout.KEYS_88
                                            else -> state.settings.keyboardLayout
                                        }
                                        viewModel.updateSettings { it.copy(keyboardLayout = layout) }
                                    }
                                    viewModel.setVisibleKeysTarget(vk)
                                },
                                ledColor = LedCyanOn,
                                modifier = Modifier.width(50.dp)
                            )
                        }
                    }
                }

                // --- KEYBOARD TOOLBAR STRIP (Octave, Scroll L/R, Mini-Map, Hide/Show Panels) ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF140D0E))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (state.immersiveKeyboard) {
                        IconButton(onClick = viewModel::toggleImmersiveKeyboard) {
                            Icon(Icons.Default.FullscreenExit, contentDescription = "Exit full screen", tint = SilkScreenWhite)
                        }
                    } else {
                        IconButton(
                            onClick = viewModel::toggleControlPanels,
                            modifier = Modifier.testTag("toggle_panels_btn")
                        ) {
                            Icon(
                                imageVector = if (state.showControlPanels) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (state.showControlPanels) "Hide control panels" else "Show control panels",
                                tint = SilkScreenWhite
                            )
                        }
                    }
                    // Octave Down / Up
                    IconButton(onClick = {
                        viewModel.shiftOctave(-1)
                        scrollRequestMidi = (scrollRequestMidi - 12).coerceIn(21, 96)
                    }) {
                        Icon(Icons.Default.Remove, contentDescription = "Octave down", tint = SilkScreenWhite)
                    }
                    Text(
                        text = "O${if (state.octaveShift >= 0) "+" else ""}${state.octaveShift}",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 11.sp,
                        color = chassis.lcdText
                    )
                    IconButton(onClick = {
                        viewModel.shiftOctave(1)
                        scrollRequestMidi = (scrollRequestMidi + 12).coerceIn(21, 96)
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Octave up", tint = SilkScreenWhite)
                    }

                    // Horizontal Scroll Left button
                    IconButton(onClick = {
                        scrollRequestMidi = (scrollRequestMidi - 7).coerceIn(state.settings.keyboardLayout.startMidi, state.settings.keyboardLayout.startMidi + state.settings.keyboardLayout.keyCount - 1)
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Scroll keyboard left", tint = LedAmberOn)
                    }

                    // Mini-Map Keybed Scroller
                    KeyboardOctaveMiniMap(
                        layout = state.settings.keyboardLayout,
                        activeNotes = state.activeNotes,
                        onSelectCenterMidi = { scrollRequestMidi = it },
                        modifier = Modifier.weight(1f)
                    )

                    // Horizontal Scroll Right button
                    IconButton(onClick = {
                        scrollRequestMidi = (scrollRequestMidi + 7).coerceIn(state.settings.keyboardLayout.startMidi, state.settings.keyboardLayout.startMidi + state.settings.keyboardLayout.keyCount - 1)
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Scroll keyboard right", tint = LedAmberOn)
                    }

                    // Quick key size cycle & layout badge
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clickable {
                                val all = KeyboardLayout.entries
                                val next = all[(all.indexOf(state.settings.keyboardLayout) + 1) % all.size]
                                viewModel.updateSettings { it.copy(keyboardLayout = next) }
                            }
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${state.settings.keyboardLayout.keyCount}K",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 11.sp,
                            color = LedAmberOn
                        )
                    }

                    IconButton(onClick = {
                        val nextScale = if (state.keyWidthScale < 1.15f) 1.25f else if (state.keyWidthScale < 1.4f) 1.45f else 0.85f
                        viewModel.setVisibleKeysTarget(0)
                        viewModel.setKeyWidthScale(nextScale)
                    }) {
                        Icon(Icons.Default.GridView, contentDescription = "Adjust key size", tint = SilkScreenDim)
                    }

                    IconButton(onClick = viewModel::toggleRecording) {
                        Icon(
                            imageVector = if (state.isRecording) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = "Quick record toggle",
                            tint = if (state.isRecording) LedRedOn else SilkScreenWhite
                        )
                    }
                }

                // Quick pads strip in landscape or Arranger mode
                if (isWide && !state.immersiveKeyboard && state.showControlPanels) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1A1213))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        state.pads.take(8).forEach { pad ->
                            val isHit = pad.index in state.activePadIndices
                            val padAccent = when (pad.colorGroup) {
                                0 -> LedRedOn
                                1 -> LedCyanOn
                                2 -> LedAmberOn
                                else -> LedGreenOn
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isHit) padAccent else Color(0xFF2B2123))
                                    .border(1.dp, padAccent.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                    .clickable { viewModel.triggerPad(pad.index) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = pad.label,
                                    fontFamily = ShareTechMonoFontFamily,
                                    fontSize = 8.sp,
                                    color = if (isHit) Color.Black else SilkScreenWhite,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // --- REALISTIC MULTI-TOUCH PIANO KEYBED ---
                SynthKeyboard(
                    layout = state.settings.keyboardLayout,
                    activeNotes = state.activeNotes,
                    playMode = state.playMode,
                    splitNote = state.splitNote,
                    scaleLock = state.scaleLock,
                    scaleRootPc = state.scaleRootPc,
                    guideNotes = state.highlightedGuideNotes,
                    keyWidthScale = state.keyWidthScale,
                    visibleKeysTarget = state.visibleKeysTarget,
                    showLabels = state.settings.showKeyLabels,
                    hapticEnabled = state.settings.hapticFeedback,
                    scrollRequestKey = scrollRequestMidi,
                    onNoteDown = { midi, vel -> viewModel.onKeyPressed(midi, vel) },
                    onNoteUp = { midi -> viewModel.onKeyReleased(midi) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(if (state.immersiveKeyboard || !state.showControlPanels) 1f else if (isWide) 0.54f else 0.44f)
                )
            }
        }
    }
}
