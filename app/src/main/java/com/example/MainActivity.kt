package com.example

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppSection
import com.example.ui.SynthViewModel
import com.example.ui.screens.AcademyScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.ArrangerScreen
import com.example.ui.screens.AudioPadsScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InstrumentsScreen
import com.example.ui.screens.KeyboardScreen
import com.example.ui.screens.MidiScreen
import com.example.ui.screens.RecordingStudioScreen
import com.example.ui.screens.RhythmScreen
import com.example.ui.screens.SampleWorkshopScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SoundEditorScreen
import com.example.ui.screens.SoundLibraryScreen
import com.example.ui.screens.SynthLabScreen
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.LedRedOn
import com.example.ui.theme.LocalSynthChassis
import com.example.ui.theme.MetalBezel
import com.example.ui.theme.RedStageXTheme
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SilkScreenDim
import com.example.ui.theme.SilkScreenWhite

class MainActivity : ComponentActivity() {
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var focusCallback: ((Int) -> Unit)? = null

    private val afChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        focusCallback?.invoke(focusChange)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI / ViewModels / AI calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        requestSynthAudioFocus()

        setContent {
            val vm: SynthViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(vm) {
                focusCallback = vm::onAudioFocusChanged
                onDispose { focusCallback = null }
            }

            DisposableEffect(lifecycleOwner, vm) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> vm.onAppLifecycleChanged(true)
                        Lifecycle.Event.ON_STOP -> vm.onAppLifecycleChanged(false)
                        else -> {}
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            RedStageXTheme(
                themeMode = state.settings.themeMode,
                highContrast = state.settings.highContrast
            ) {
                RedStageApp(viewModel = vm)
            }
        }
    }

    private fun requestSynthAudioFocus() {
        val mgr = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager = mgr
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(afChangeListener)
                .build()
            focusRequest = req
            mgr.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            mgr.requestAudioFocus(afChangeListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        }
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager?.abandonAudioFocus(afChangeListener)
        }
        super.onDestroy()
    }
}

private fun sectionIcon(section: AppSection): ImageVector = when (section) {
    AppSection.HOME -> Icons.Default.Home
    AppSection.KEYBOARD -> Icons.Default.Piano
    AppSection.INSTRUMENTS -> Icons.Default.QueueMusic
    AppSection.SYNTH_LAB -> Icons.Default.Waves
    AppSection.SOUND_EDITOR -> Icons.Default.Tune
    AppSection.AUDIO_PADS -> Icons.Default.GridView
    AppSection.RHYTHM -> Icons.Default.GraphicEq
    AppSection.ARRANGER -> Icons.Default.Build
    AppSection.SAMPLER -> Icons.Default.Mic
    AppSection.ACADEMY -> Icons.Default.School
    AppSection.RECORDING_STUDIO -> Icons.Default.Mic
    AppSection.MIDI -> Icons.Default.Usb
    AppSection.SOUND_LIBRARY -> Icons.Default.FolderSpecial
    AppSection.AI_COMPOSER -> Icons.Default.AutoAwesome
    AppSection.DIAGNOSTICS -> Icons.Default.Speed
    AppSection.SETTINGS -> Icons.Default.Settings
}

@Composable
private fun RedStageApp(viewModel: SynthViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val polyVoices by viewModel.audioEngine.activeVoicesCount.collectAsStateWithLifecycle()
    val peakLevel by viewModel.audioEngine.peakLevel.collectAsStateWithLifecycle()
    val telemetry by viewModel.audioEngine.telemetry.collectAsStateWithLifecycle()
    val sampleWaveform by viewModel.audioEngine.sampleWaveform.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteToneIds.collectAsStateWithLifecycle()
    val recentIds by viewModel.recentToneIds.collectAsStateWithLifecycle()
    val userPresets by viewModel.userPresets.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val padPresets by viewModel.padPresets.collectAsStateWithLifecycle()
    val setlistEntries by viewModel.setlistEntries.collectAsStateWithLifecycle()
    val synthPatches by viewModel.synthPatches.collectAsStateWithLifecycle()
    val practiceRecords by viewModel.practiceRecords.collectAsStateWithLifecycle()
    val sequencerProjects by viewModel.sequencerProjects.collectAsStateWithLifecycle()
    val installedPackIds by viewModel.installedPackIds.collectAsStateWithLifecycle()
    val favoriteSongIds by viewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val recentSongIds by viewModel.recentSongIds.collectAsStateWithLifecycle()
    val customSongs by viewModel.customSongs.collectAsStateWithLifecycle()
    val studioConfigs by viewModel.studioConfigs.collectAsStateWithLifecycle()
    val midiDevices by viewModel.midiEngine.devices.collectAsStateWithLifecycle()
    val midiStatus by viewModel.midiEngine.status.collectAsStateWithLifecycle()
    val midiLog by viewModel.midiEngine.monitorLog.collectAsStateWithLifecycle()
    val midiMappings by viewModel.midiMappings.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    // Back navigation returns from sub-screens to Keyboard first, then Home
    BackHandler(enabled = state.currentSection != AppSection.KEYBOARD && state.currentSection != AppSection.HOME) {
        viewModel.navigateTo(AppSection.KEYBOARD)
    }
    BackHandler(enabled = state.immersiveKeyboard) {
        viewModel.toggleImmersiveKeyboard()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val isWide = maxWidth >= 600.dp

            val contentSlot: @Composable (Modifier) -> Unit = { mod ->
                Crossfade(targetState = state.currentSection, label = "section", modifier = mod) { section ->
                    when (section) {
                        AppSection.HOME -> HomeScreen(state, favoriteIds, polyVoices, midiStatus, viewModel)
                        AppSection.KEYBOARD -> KeyboardScreen(state, polyVoices, peakLevel, midiStatus, viewModel)
                        AppSection.INSTRUMENTS -> InstrumentsScreen(state, favoriteIds, recentIds, viewModel)
                        AppSection.SYNTH_LAB -> SynthLabScreen(
                            uiState = state,
                            telemetry = telemetry,
                            savedPatches = synthPatches,
                            onUpdateDesign = viewModel::updateSynthDesign,
                            onSavePatch = viewModel::saveSynthPatch,
                            onLoadPatch = viewModel::loadSynthPatch,
                            onDeletePatch = viewModel::deleteSynthPatch,
                            onPreviewChord = { viewModel.auditionChordSymbol("Cmaj7") }
                        )
                        AppSection.SOUND_EDITOR -> SoundEditorScreen(state, viewModel)
                        AppSection.AUDIO_PADS -> AudioPadsScreen(state, padPresets, viewModel)
                        AppSection.RHYTHM -> RhythmScreen(state, viewModel)
                        AppSection.ARRANGER -> ArrangerScreen(
                            uiState = state,
                            setlist = setlistEntries,
                            projects = sequencerProjects,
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
                        AppSection.SAMPLER -> SampleWorkshopScreen(
                            uiState = state,
                            waveform = sampleWaveform,
                            onImportWav = viewModel::importCustomSample,
                            onMicStateChange = viewModel::setMicSampling,
                            onMicSampleReady = viewModel::setRawMicSample,
                            onSetTrimRange = viewModel::setSampleTrimRange,
                            onApplyTrim = viewModel::applySampleTrim,
                            onNormalize = viewModel::normalizeSample,
                            onFade = viewModel::fadeSample,
                            onReverse = viewModel::reverseSample,
                            onToggleLoop = viewModel::toggleSampleLoop,
                            onSetSpeed = viewModel::setSampleSpeed,
                            onSetRootMidi = viewModel::setSampleRootMidi,
                            onAuditionNote = viewModel::previewNote
                        )
                        AppSection.ACADEMY -> AcademyScreen(
                            uiState = state,
                            practiceRecords = practiceRecords,
                            onStartLesson = viewModel::startLesson,
                            onStopLesson = viewModel::stopLesson,
                            onPlayDemo = viewModel::playLessonDemo,
                            onSetPracticeSpeed = viewModel::setPracticeSpeed,
                            onStartTrainer = viewModel::startTrainer,
                            onReplayTrainer = viewModel::replayTrainerPrompt,
                            onSubmitTrainerAnswer = viewModel::submitTrainerAnswer,
                            onKeyTap = { midi -> viewModel.onKeyPressed(midi) }
                        )
                        AppSection.RECORDING_STUDIO -> RecordingStudioScreen(state, recordings, peakLevel, viewModel)
                        AppSection.MIDI -> MidiScreen(state, midiDevices, midiStatus, midiLog, midiMappings, viewModel)
                        AppSection.SOUND_LIBRARY -> SoundLibraryScreen(
                            state = state,
                            userPresets = userPresets,
                            favoriteSongIds = favoriteSongIds,
                            recentSongIds = recentSongIds,
                            customSongs = customSongs,
                            studioConfigs = studioConfigs,
                            viewModel = viewModel
                        )
                        AppSection.AI_COMPOSER -> AiStudioScreen(state, aiState, viewModel)
                        AppSection.DIAGNOSTICS -> DiagnosticsScreen(
                            uiState = state,
                            telemetry = telemetry,
                            installedPackIds = installedPackIds,
                            onRunLatencyTest = viewModel::runLatencyTest,
                            onRunIntegrityCheck = viewModel::runSampleIntegrityCheck,
                            onSaveBackupSnapshot = viewModel::triggerCrashRecoverySnapshot,
                            onTogglePack = viewModel::togglePackInstalled,
                            onPreviewPackTone = { toneId ->
                                viewModel.selectPrimaryTone(com.example.audio.SynthCatalog.findById(toneId), preview = true)
                            }
                        )
                        AppSection.SETTINGS -> SettingsScreen(state, viewModel)
                    }
                }
            }

            if (state.immersiveKeyboard && state.currentSection == AppSection.KEYBOARD) {
                contentSlot(Modifier.fillMaxSize())
            } else if (isWide) {
                // Landscape / Tablet: Compact Hardware Navigation Rail (flips for left-handed mode)
                Row(modifier = Modifier.fillMaxSize()) {
                    if (!state.settings.leftHanded) {
                        HardwareSideRail(
                            current = state.currentSection,
                            isRecording = state.isRecording,
                            onSelect = viewModel::navigateTo
                        )
                    }
                    contentSlot(Modifier.weight(1f).fillMaxHeight())
                    if (state.settings.leftHanded) {
                        HardwareSideRail(
                            current = state.currentSection,
                            isRecording = state.isRecording,
                            onSelect = viewModel::navigateTo
                        )
                    }
                }
            } else {
                // Portrait: Content + Scrollable Hardware Bottom Console Strip
                Column(modifier = Modifier.fillMaxSize()) {
                    contentSlot(Modifier.weight(1f).fillMaxWidth())
                    HardwareBottomBar(
                        current = state.currentSection,
                        isRecording = state.isRecording,
                        onSelect = viewModel::navigateTo
                    )
                }
            }
        }
    }
}

@Composable
private fun HardwareSideRail(
    current: AppSection,
    isRecording: Boolean,
    onSelect: (AppSection) -> Unit
) {
    val chassis = LocalSynthChassis.current
    Column(
        modifier = Modifier
            .width(64.dp)
            .fillMaxHeight()
            .background(Color(0xFF120C0D))
            .border(1.dp, MetalBezel)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        AppSection.entries.forEach { sec ->
            val selected = sec == current
            Column(
                modifier = Modifier
                    .width(56.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) CrimsonBright.copy(alpha = 0.28f) else Color.Transparent)
                    .clickable { onSelect(sec) }
                    .testTag("nav_${sec.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = sectionIcon(sec),
                    contentDescription = sec.label,
                    tint = when {
                        sec == AppSection.RECORDING_STUDIO && isRecording -> LedRedOn
                        selected -> chassis.lcdText
                        else -> SilkScreenDim
                    },
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = sec.shortLabel,
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 8.sp,
                    color = if (selected) SilkScreenWhite else SilkScreenDim,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HardwareBottomBar(
    current: AppSection,
    isRecording: Boolean,
    onSelect: (AppSection) -> Unit
) {
    val chassis = LocalSynthChassis.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF120C0D))
            .border(1.dp, MetalBezel)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        AppSection.entries.forEach { sec ->
            val selected = sec == current
            Column(
                modifier = Modifier
                    .width(60.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) CrimsonBright.copy(alpha = 0.28f) else Color.Transparent)
                    .clickable { onSelect(sec) }
                    .testTag("nav_${sec.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = sectionIcon(sec),
                    contentDescription = sec.label,
                    tint = when {
                        sec == AppSection.RECORDING_STUDIO && isRecording -> LedRedOn
                        selected -> chassis.lcdText
                        else -> SilkScreenDim
                    },
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = sec.shortLabel,
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 8.sp,
                    color = if (selected) SilkScreenWhite else SilkScreenDim,
                    maxLines = 1
                )
            }
        }
    }
}
