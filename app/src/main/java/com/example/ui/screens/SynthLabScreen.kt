package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.audio.AudioTelemetry
import com.example.audio.LfoDestination
import com.example.audio.OscWaveform
import com.example.audio.SynthDesignConfig
import com.example.audio.SynthEngineMode
import com.example.audio.VoiceStealPolicy
import com.example.data.SynthPatchEntity
import com.example.ui.SynthUiState
import com.example.ui.components.HardwareLedButton
import com.example.ui.components.OscilloscopeCard
import com.example.ui.components.SpectrumAnalyzerCard
import com.example.ui.components.StereoVuStrip
import com.example.ui.components.SynthKeyboard
import com.example.ui.components.SynthRotaryKnob
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenDim
import com.example.ui.theme.SilkScreenWhite

@Composable
fun SynthLabScreen(
    uiState: SynthUiState,
    telemetry: AudioTelemetry,
    savedPatches: List<SynthPatchEntity>,
    onUpdateDesign: ((SynthDesignConfig) -> SynthDesignConfig) -> Unit,
    onSavePatch: (String) -> Unit,
    onLoadPatch: (SynthPatchEntity) -> Unit,
    onDeletePatch: (Long) -> Unit,
    onPreviewChord: () -> Unit,
    onNoteDown: ((Int, Float) -> Unit)? = null,
    onNoteUp: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val chassis = LocalSynthChassis.current
    val sd = uiState.synthDesign
    var patchName by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Audition
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("SYNTH LAB & DSP DESIGN", style = MaterialTheme.typography.titleLarge, color = chassis.screenTitleColor)
                Text(
                    "Engine: ${sd.engineMode.label} · Unison ${sd.unisonVoices}x · Steal: ${sd.voiceStealPolicy.label}",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 11.sp,
                    color = chassis.screenSubTextColor
                )
            }
            Button(
                onClick = onPreviewChord,
                modifier = Modifier.height(48.dp).testTag("synth_lab_audition"),
                colors = ButtonDefaults.buttonColors(containerColor = chassis.accentLed)
            ) {
                Text("AUDITION", fontWeight = FontWeight.Bold)
            }
        }

        // Live Playable Synth Keyboard
        if (onNoteDown != null && onNoteUp != null) {
            LabSectionCard("Play Synthesizer") {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    SynthKeyboard(
                        layout = uiState.settings.keyboardLayout,
                        activeNotes = uiState.activeNotes,
                        playMode = uiState.playMode,
                        splitNote = uiState.splitNote,
                        scaleLock = uiState.scaleLock,
                        scaleRootPc = uiState.scaleRootPc,
                        guideNotes = uiState.highlightedGuideNotes,
                        keyWidthScale = uiState.keyWidthScale,
                        visibleKeysTarget = 24,
                        showLabels = uiState.settings.showKeyLabels,
                        hapticEnabled = uiState.settings.hapticFeedback,
                        scrollRequestKey = 60,
                        onNoteDown = onNoteDown,
                        onNoteUp = onNoteUp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Live Visualizers
        OscilloscopeCard(telemetry = telemetry)
        SpectrumAnalyzerCard(telemetry = telemetry)
        StereoVuStrip(
            peakL = telemetry.peakL,
            peakR = telemetry.peakR,
            rms = telemetry.rms,
            correlation = telemetry.correlation,
            cpuLoadPct = telemetry.cpuLoadPct
        )

        // Engine Selector
        LabSectionCard("Synthesis Engine") {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SynthEngineMode.entries.forEach { mode ->
                    HardwareLedButton(
                        label = mode.shortLabel,
                        active = sd.engineMode == mode,
                        onClick = { onUpdateDesign { it.copy(engineMode = mode) } },
                        modifier = Modifier.width(72.dp),
                        testTag = "engine_${mode.name.lowercase()}"
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(sd.engineMode.label, style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
        }

        // Oscillators & Modulation
        LabSectionCard("Oscillators, FM, Wavetable & Ring Mod") {
            Text("OSC 1 Waveform", style = MaterialTheme.typography.labelMedium, color = SilkScreenDim)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OscWaveform.entries.forEach { wf ->
                    HardwareLedButton(
                        label = wf.label,
                        active = sd.osc1Waveform == wf,
                        onClick = { onUpdateDesign { it.copy(osc1Waveform = wf) } },
                        modifier = Modifier.width(68.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("OSC 2 Waveform", style = MaterialTheme.typography.labelMedium, color = SilkScreenDim)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OscWaveform.entries.forEach { wf ->
                    HardwareLedButton(
                        label = wf.label,
                        active = sd.osc2Waveform == wf,
                        onClick = { onUpdateDesign { it.copy(osc2Waveform = wf) } },
                        modifier = Modifier.width(68.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                SynthRotaryKnob("OSC2 MIX", sd.osc2Mix, { v -> onUpdateDesign { it.copy(osc2Mix = v) } })
                SynthRotaryKnob("RING MOD", sd.ringMod, { v -> onUpdateDesign { it.copy(ringMod = v) } })
                SynthRotaryKnob("FM DEPTH", sd.fmDepth, { v -> onUpdateDesign { it.copy(fmDepth = v) } })
                SynthRotaryKnob("WT POS", sd.wavetablePos, { v -> onUpdateDesign { it.copy(wavetablePos = v) } })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Hard Oscillator Sync", style = MaterialTheme.typography.bodyMedium, color = SilkScreenWhite)
                Switch(checked = sd.oscSync, onCheckedChange = { v -> onUpdateDesign { it.copy(oscSync = v) } })
            }
            LabSliderRow("OSC 2 Semitone", "${sd.osc2Semitone} st", (sd.osc2Semitone + 24) / 48f) {
                onUpdateDesign { cfg -> cfg.copy(osc2Semitone = ((it * 48f) - 24f).toInt().coerceIn(-24, 24)) }
            }
            LabSliderRow("FM Ratio", "${"%.1f".format(sd.fmRatio)}x", (sd.fmRatio - 0.5f) / 7.5f) {
                onUpdateDesign { cfg -> cfg.copy(fmRatio = (0.5f + it * 7.5f).coerceIn(0.5f, 8f)) }
            }
            LabSliderRow("Unison Voices", "${sd.unisonVoices}x", (sd.unisonVoices - 1) / 4f) {
                onUpdateDesign { cfg -> cfg.copy(unisonVoices = (1 + (it * 4f).toInt()).coerceIn(1, 5)) }
            }
            LabSliderRow("Unison Detune", "${(sd.unisonDetune * 100).toInt()}%", sd.unisonDetune) {
                onUpdateDesign { cfg -> cfg.copy(unisonDetune = it) }
            }
            LabSliderRow("Granular Density", "${(sd.grainDensity * 100).toInt()}%", sd.grainDensity) {
                onUpdateDesign { cfg -> cfg.copy(grainDensity = it) }
            }
        }

        // LFO & Filter Envelope Matrix
        LabSectionCard("LFO Modulation Matrix & Filter Env") {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LfoDestination.entries.forEach { dest ->
                    HardwareLedButton(
                        label = dest.label,
                        active = sd.lfoDestination == dest,
                        onClick = { onUpdateDesign { it.copy(lfoDestination = dest) } },
                        modifier = Modifier.width(68.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                SynthRotaryKnob(
                    label = "LFO RATE",
                    value = (sd.lfoRateHz / 16f).coerceIn(0f, 1f),
                    onValueChange = { v -> onUpdateDesign { it.copy(lfoRateHz = (0.2f + v * 15.8f)) } },
                    displayValue = "${"%.1f".format(sd.lfoRateHz)}Hz"
                )
                SynthRotaryKnob("LFO DEPTH", sd.lfoDepth, { v -> onUpdateDesign { it.copy(lfoDepth = v) } })
                SynthRotaryKnob("FILT ENV", sd.filterEnvAmount, { v -> onUpdateDesign { it.copy(filterEnvAmount = v) } })
            }
        }

        // Acoustic Realism & Engine Policy
        LabSectionCard("Acoustic Realism & Voice Policy") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                SynthRotaryKnob("KEY REL", sd.keyReleaseNoise, { v -> onUpdateDesign { it.copy(keyReleaseNoise = v) } })
                SynthRotaryKnob("PEDAL NS", sd.pedalNoise, { v -> onUpdateDesign { it.copy(pedalNoise = v) } })
                SynthRotaryKnob("CLOSE MIC", sd.micCloseMix, { v -> onUpdateDesign { it.copy(micCloseMix = v) } })
                SynthRotaryKnob("ROOM MIC", sd.micRoomMix, { v -> onUpdateDesign { it.copy(micRoomMix = v) } })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Round-Robin Pitch Micro-Shift", style = MaterialTheme.typography.bodyMedium, color = SilkScreenWhite)
                Switch(checked = sd.roundRobinEnabled, onCheckedChange = { v -> onUpdateDesign { it.copy(roundRobinEnabled = v) } })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Velocity Crossfade Layers", style = MaterialTheme.typography.bodyMedium, color = SilkScreenWhite)
                Switch(checked = sd.velocityCrossfade, onCheckedChange = { v -> onUpdateDesign { it.copy(velocityCrossfade = v) } })
            }
            Text("Voice Stealing Policy", style = MaterialTheme.typography.labelMedium, color = SilkScreenDim)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoiceStealPolicy.entries.forEach { pol ->
                    HardwareLedButton(
                        label = pol.label,
                        active = sd.voiceStealPolicy == pol,
                        onClick = { onUpdateDesign { it.copy(voiceStealPolicy = pol) } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Save / Load Custom Synth Patches
        LabSectionCard("Custom Synthesizer Patches") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = patchName,
                    onValueChange = { patchName = it },
                    label = { Text("Patch name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("synth_patch_name_input")
                )
                Button(
                    onClick = {
                        onSavePatch(patchName)
                        patchName = ""
                    },
                    modifier = Modifier.height(52.dp).testTag("synth_patch_save_btn")
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Save patch")
                    Spacer(Modifier.width(4.dp))
                    Text("Save")
                }
            }
            savedPatches.forEach { p ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1D181A))
                        .clickable { onLoadPatch(p) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, color = SilkScreenWhite, fontWeight = FontWeight.SemiBold)
                        Text(p.engineMode, fontFamily = ShareTechMonoFontFamily, fontSize = 10.sp, color = chassis.lcdTextDim)
                    }
                    IconButton(onClick = { onDeletePatch(p.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete patch", tint = Color(0xFFFF6B7A))
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun LabSectionCard(title: String, content: @Composable () -> Unit) {
    val chassis = LocalSynthChassis.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, chassis.chassisBevel.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141112)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title.uppercase(), style = MaterialTheme.typography.titleSmall, color = chassis.secondaryLed)
            content()
        }
    }
}

@Composable
private fun LabSliderRow(label: String, valueText: String, value: Float, onValueChange: (Float) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = SilkScreenDim)
            Text(valueText, fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, color = SilkScreenWhite)
        }
        Slider(value = value.coerceIn(0f, 1f), onValueChange = onValueChange)
    }
}
