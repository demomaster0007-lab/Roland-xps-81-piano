package com.example

import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.Alignment
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.SynthCatalog
import com.example.ui.AppSection
import com.example.ui.SynthViewModel
import com.example.ui.components.FloatingInstrumentDropdown
import com.example.ui.components.WorkspaceHeader
import com.example.ui.screens.AcademyScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.ArrangerScreen
import com.example.ui.screens.AudioPadsScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.ExpressiveInstrumentScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InstrumentsScreen
import com.example.ui.screens.KeyboardScreen
import com.example.ui.screens.MidiScreen
import com.example.ui.screens.MusicStudioHubScreen
import com.example.ui.screens.MyProjectsScreen
import com.example.ui.screens.MyRecordingsScreen
import com.example.ui.screens.OrganWorkspaceScreen
import com.example.ui.screens.PianoWorkspaceScreen
import com.example.ui.screens.RecordingStudioScreen
import com.example.ui.screens.RhythmScreen
import com.example.ui.screens.SampleWorkshopScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SoundEditorScreen
import com.example.ui.screens.SoundLibraryScreen
import com.example.ui.screens.StringFretboardScreen
import com.example.ui.screens.SynthLabScreen
import com.example.ui.theme.RedStageXTheme

class MainActivity : ComponentActivity() {
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var focusCallback: ((Int) -> Unit)? = null

    private val afChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        focusCallback?.invoke(focusChange)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Enforce strict landscape orientation immediately at launch
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI / ViewModels / AI calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        hideSystemBarsImmersive()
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
                MusicStudioApp(viewModel = vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        hideSystemBarsImmersive()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBarsImmersive()
        }
    }

    private fun hideSystemBarsImmersive() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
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

@Composable
private fun MusicStudioApp(viewModel: SynthViewModel) {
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
    val customCollections by viewModel.customCollections.collectAsStateWithLifecycle()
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

    // Back navigation cleanly closes dropdown or returns to Home dashboard
    BackHandler(enabled = state.instrumentDropdownOpen) {
        viewModel.setInstrumentDropdownOpen(false)
    }
    BackHandler(enabled = state.immersiveKeyboard && !state.instrumentDropdownOpen) {
        viewModel.toggleImmersiveKeyboard()
    }
    BackHandler(enabled = state.currentSection == AppSection.KEYBOARD && !state.pianoSimpleMode && !state.immersiveKeyboard && !state.instrumentDropdownOpen) {
        viewModel.togglePianoSimpleMode()
    }
    BackHandler(enabled = state.currentSection != AppSection.HOME && !state.immersiveKeyboard && !state.instrumentDropdownOpen && !(state.currentSection == AppSection.KEYBOARD && !state.pianoSimpleMode)) {
        viewModel.navigateTo(AppSection.HOME)
    }

    val recordableSections = setOf(
        AppSection.KEYBOARD,
        AppSection.GUITAR,
        AppSection.BASS,
        AppSection.STRINGS_STUDIO,
        AppSection.WIND_STUDIO,
        AppSection.ORGAN_STUDIO,
        AppSection.SYNTH_LAB,
        AppSection.AUDIO_PADS,
        AppSection.RHYTHM,
        AppSection.ARRANGER,
        AppSection.MUSIC_STUDIO
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.displayCutout)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Focused Workspace Header shown on all sub-screens (Home stays completely clean)
                if (state.currentSection != AppSection.HOME && !(state.immersiveKeyboard && state.currentSection == AppSection.KEYBOARD)) {
                    val subtitle = when (state.currentSection) {
                        AppSection.KEYBOARD -> "${state.primaryTone.name} · ${state.settings.keyboardLayout.label}"
                        AppSection.GUITAR -> "${state.primaryTone.name} · 6-String"
                        AppSection.BASS -> "${state.primaryTone.name} · 4-String"
                        AppSection.STRINGS_STUDIO -> state.primaryTone.name
                        AppSection.WIND_STUDIO -> state.primaryTone.name
                        AppSection.ORGAN_STUDIO -> "${state.primaryTone.name} · Drawbars"
                        AppSection.AUDIO_PADS -> "16 Velocity Pads · ${if (state.isRecording) if (state.isRecordingPaused) "PAUSED" else "REC" else "Ready"}"
                        AppSection.MUSIC_STUDIO -> "${state.bpm} BPM · ${state.timeSignature}"
                        AppSection.MIDI -> midiStatus
                        AppSection.MY_PROJECTS -> "${sequencerProjects.size + studioConfigs.size} local items"
                        AppSection.MY_RECORDINGS -> "${recordings.size} saved takes · Music/MyMusicStudio/"
                        else -> "${state.bpm} BPM · ${state.primaryTone.name}"
                    }
                    val showToolbarSelector = state.currentSection !in setOf(
                        AppSection.HOME,
                        AppSection.MY_PROJECTS,
                        AppSection.MY_RECORDINGS
                    )
                    WorkspaceHeader(
                        title = state.currentSection.label,
                        subtitle = subtitle,
                        onBack = {
                            if (state.currentSection == AppSection.KEYBOARD && !state.pianoSimpleMode) {
                                viewModel.togglePianoSimpleMode()
                            } else {
                                viewModel.navigateTo(AppSection.HOME)
                            }
                        },
                        currentToneName = if (showToolbarSelector) state.primaryTone.name else null,
                        currentCategoryLabel = if (showToolbarSelector) state.primaryTone.category.shortLabel else null,
                        isToneDropdownOpen = state.instrumentDropdownOpen,
                        onToneSelectorClick = if (showToolbarSelector) viewModel::toggleInstrumentDropdown else null,
                        isRecording = state.isRecording,
                        isRecordingPaused = state.isRecordingPaused,
                        recordingElapsedMs = state.recordingElapsedMs,
                        onToggleRecord = if (state.currentSection in recordableSections || state.isRecording) viewModel::toggleRecording else null,
                        onPauseResumeRecord = if (state.isRecording) viewModel::togglePauseResumeRecording else null
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Crossfade(
                        targetState = state.currentSection,
                        label = "workspace",
                        modifier = Modifier.fillMaxSize()
                    ) { section ->
                    when (section) {
                        AppSection.HOME -> HomeScreen(
                            state = state,
                            projectsCount = sequencerProjects.size + studioConfigs.size,
                            recordingsCount = recordings.size,
                            polyVoices = polyVoices,
                            midiStatus = midiStatus,
                            viewModel = viewModel
                        )
                        AppSection.KEYBOARD -> {
                            if (state.pianoSimpleMode) {
                                PianoWorkspaceScreen(
                                    state = state,
                                    viewModel = viewModel,
                                    onOpenProConsole = viewModel::togglePianoSimpleMode
                                )
                            } else {
                                KeyboardScreen(state, polyVoices, peakLevel, midiStatus, viewModel)
                            }
                        }
                        AppSection.GUITAR -> StringFretboardScreen(
                            isBass = false,
                            state = state,
                            viewModel = viewModel
                        )
                        AppSection.BASS -> StringFretboardScreen(
                            isBass = true,
                            state = state,
                            viewModel = viewModel
                        )
                        AppSection.STRINGS_STUDIO -> ExpressiveInstrumentScreen(
                            isStrings = true,
                            state = state,
                            viewModel = viewModel
                        )
                        AppSection.WIND_STUDIO -> ExpressiveInstrumentScreen(
                            isStrings = false,
                            state = state,
                            viewModel = viewModel
                        )
                        AppSection.ORGAN_STUDIO -> OrganWorkspaceScreen(
                            state = state,
                            viewModel = viewModel
                        )
                        AppSection.MUSIC_STUDIO -> MusicStudioHubScreen(
                            state = state,
                            recordings = recordings,
                            peakLevel = peakLevel,
                            setlist = setlistEntries,
                            projects = sequencerProjects,
                            studioConfigs = studioConfigs,
                            midiDevices = midiDevices,
                            midiStatus = midiStatus,
                            midiLog = midiLog,
                            midiMappings = midiMappings,
                            viewModel = viewModel
                        )
                        AppSection.MY_PROJECTS -> MyProjectsScreen(
                            state = state,
                            projects = sequencerProjects,
                            studioConfigs = studioConfigs,
                            viewModel = viewModel
                        )
                        AppSection.MY_RECORDINGS -> MyRecordingsScreen(
                            state = state,
                            recordings = recordings,
                            viewModel = viewModel
                        )
                        AppSection.INSTRUMENTS -> InstrumentsScreen(
                            state = state,
                            favoriteIds = favoriteIds,
                            recentIds = recentIds,
                            installedPackIds = installedPackIds,
                            customCollections = customCollections,
                            viewModel = viewModel
                        )
                        AppSection.SYNTH_LAB -> SynthLabScreen(
                            uiState = state,
                            telemetry = telemetry,
                            savedPatches = synthPatches,
                            onUpdateDesign = viewModel::updateSynthDesign,
                            onSavePatch = viewModel::saveSynthPatch,
                            onLoadPatch = viewModel::loadSynthPatch,
                            onDeletePatch = viewModel::deleteSynthPatch,
                            onPreviewChord = { viewModel.auditionChordSymbol("Cmaj7") },
                            onNoteDown = viewModel::onKeyPressed,
                            onNoteUp = viewModel::onKeyReleased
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
                            onDeletePack = viewModel::deleteSoundPack,
                            onPreviewPackTone = { toneId ->
                                viewModel.selectPrimaryTone(SynthCatalog.findById(toneId), preview = true)
                            }
                        )
                        AppSection.SETTINGS -> SettingsScreen(state, viewModel)
                    }
                }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.instrumentDropdownOpen,
                        enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
                        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top)
                    ) {
                        FloatingInstrumentDropdown(
                            currentTone = state.primaryTone,
                            selectedSection = state.librarySection,
                            favoriteIds = favoriteIds,
                            recentIds = recentIds,
                            installedPackIds = installedPackIds,
                            customCollections = customCollections,
                            downloadingPackId = state.downloadingPackId,
                            downloadProgress = state.downloadProgress,
                            onSelectSection = viewModel::selectLibrarySection,
                            onSelectTone = { tone ->
                                viewModel.selectPrimaryTone(tone, preview = true, autoCloseDropdown = true)
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onDownloadPack = viewModel::downloadSoundPack,
                            onCreateCollection = viewModel::createCustomCollection,
                            onToggleToneInCollection = viewModel::toggleToneInCollection,
                            onDeleteCollection = viewModel::deleteCustomCollection,
                            onDismiss = { viewModel.setInstrumentDropdownOpen(false) }
                        )
                    }
                }
            }
        }
    }
}
