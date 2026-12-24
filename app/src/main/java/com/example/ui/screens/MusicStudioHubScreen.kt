package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.MidiDeviceUi
import com.example.data.MidiMappingEntity
import com.example.data.RecordingEntity
import com.example.data.SequencerProjectEntity
import com.example.data.SetlistEntryEntity
import com.example.data.StudioConfigEntity
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.components.HardwareLedButton
import com.example.ui.theme.LedAmberOn
import com.example.ui.theme.LedCyanOn
import com.example.ui.theme.LedGreenOn
import com.example.ui.theme.LedRedOn
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.MetalBezel
import com.example.ui.theme.PanelMatte
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenDim

private enum class StudioTab(val label: String) {
    TRACKS("TRACKS & MIX"),
    PIANO_ROLL("PIANO ROLL"),
    EFFECTS("FX RACK"),
    MIDI("MIDI"),
    PROJECTS("PROJECTS")
}

@Composable
fun MusicStudioHubScreen(
    state: SynthUiState,
    recordings: List<RecordingEntity>,
    peakLevel: Float,
    setlist: List<SetlistEntryEntity>,
    projects: List<SequencerProjectEntity>,
    studioConfigs: List<StudioConfigEntity>,
    midiDevices: List<MidiDeviceUi>,
    midiStatus: String,
    midiLog: List<String>,
    midiMappings: List<MidiMappingEntity>,
    viewModel: SynthViewModel,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    var activeTab by remember { mutableStateOf(StudioTab.TRACKS) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Persistent Compact Transport Bar (Tempo, Metronome, Play/Stop)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF141012))
                .border(0.5.dp, MetalBezel)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = { viewModel.setBpm(state.bpm - 2) }) {
                Icon(Icons.Default.Remove, contentDescription = "Tempo down", tint = Color.White)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${state.bpm}", fontFamily = ShareTechMonoFontFamily, fontSize = 14.sp, color = chassis.lcdText)
                Text("BPM", fontFamily = ShareTechMonoFontFamily, fontSize = 8.sp, color = SilkScreenDim)
            }
            IconButton(onClick = { viewModel.setBpm(state.bpm + 2) }) {
                Icon(Icons.Default.Add, contentDescription = "Tempo up", tint = Color.White)
            }
            Spacer(Modifier.weight(1f))
            HardwareLedButton(
                label = "CLICK",
                active = state.metronomeOn,
                onClick = viewModel::toggleMetronome,
                ledColor = LedAmberOn,
                modifier = Modifier.width(62.dp),
                testTag = "daw_metro_btn"
            )
            HardwareLedButton(
                label = if (state.isRhythmPlaying) "STOP" else "PLAY",
                active = state.isRhythmPlaying,
                onClick = viewModel::toggleRhythmPlayback,
                ledColor = if (state.isRhythmPlaying) LedRedOn else LedGreenOn,
                modifier = Modifier.width(64.dp),
                testTag = "daw_play_btn"
            )
        }

        // Studio Sub-Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PanelMatte)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioTab.entries.forEach { tab ->
                HardwareLedButton(
                    label = tab.label,
                    active = activeTab == tab,
                    onClick = { activeTab = tab },
                    ledColor = LedCyanOn,
                    modifier = Modifier.width(108.dp),
                    testTag = "daw_tab_${tab.name.lowercase()}"
                )
            }
        }

        // Active Tab Content
        Crossfade(targetState = activeTab, label = "dawTab", modifier = Modifier.weight(1f).fillMaxWidth()) { tab ->
            when (tab) {
                StudioTab.TRACKS -> RecordingStudioScreen(state, recordings, peakLevel, viewModel)
                StudioTab.PIANO_ROLL -> ArrangerScreen(
                    uiState = state,
                    setlist = setlist,
                    projects = projects,
                    onApplyScene = viewModel::applyPerformanceScene,
                    onToggleMultiZone = viewModel::toggleMultiZone,
                    onUpdateZone = viewModel::updateZone,
                    onSetSongSection = viewModel::setSongSection,
                    onTogglePlayback = viewModel::toggleRhythmPlayback,
                    onSetSwing = viewModel::setSwing,
                    onToggleMute = viewModel::toggleDrumMute,
                    onToggleSolo = viewModel::toggleDrumSolo,
                    onTogglePianoRoll = viewModel::togglePianoRollNote,
                    onGenerateBassline = viewModel::generateBasslineForArranger,
                    onGenerateProgression = viewModel::generateOfflineProgression,
                    onClearPianoRoll = viewModel::clearPianoRoll,
                    onSetChordInversion = viewModel::setChordInversion,
                    onToggleChordHold = viewModel::toggleChordHold,
                    onAuditionChord = viewModel::auditionChordSymbol,
                    onSaveSetlist = viewModel::saveSetlistEntry,
                    onLoadSetlist = viewModel::loadSetlistEntry,
                    onDeleteSetlist = viewModel::deleteSetlistEntry,
                    onSaveProject = viewModel::saveSequencerProject,
                    onDeleteProject = viewModel::deleteSequencerProject
                )
                StudioTab.EFFECTS -> SoundEditorScreen(state, viewModel)
                StudioTab.MIDI -> MidiScreen(state, midiDevices, midiStatus, midiLog, midiMappings, viewModel)
                StudioTab.PROJECTS -> MyProjectsScreen(state, projects, studioConfigs, viewModel)
            }
        }
    }
}
