package com.example

import android.app.Application
import android.content.ComponentName
import android.content.pm.ActivityInfo
import android.media.AudioManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioStorageManager
import com.example.audio.DrumKitCatalog
import com.example.audio.HandMode
import com.example.audio.KeyboardShortcutAction
import com.example.audio.PlayMode
import com.example.audio.SongCatalog
import com.example.audio.SynthAudioEngine
import com.example.audio.SynthCatalog
import com.example.data.RecordingEntity
import com.example.ui.AppSection
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.screens.AcademyScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyRecordingsScreen
import com.example.ui.screens.RecordingStudioScreen
import com.example.ui.theme.RedStageXTheme
import com.example.ui.theme.SynthThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import java.io.File
import kotlin.math.PI
import kotlin.math.sin
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkstationUpgradeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun app_launches_to_home_dashboard_and_drum_kits_are_configured() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SynthViewModel(app)
        assertEquals(AppSection.HOME, vm.uiState.value.currentSection)

        assertTrue("Expected at least 5 drum kits", DrumKitCatalog.allKits.size >= 5)
        vm.loadDrumKit("kit_trap808")
        assertEquals("kit_trap808", vm.uiState.value.activeDrumKitId)
        assertEquals(16, vm.uiState.value.pads.size)

        vm.openWorkspace(AppSection.GUITAR)
        assertEquals(AppSection.GUITAR, vm.uiState.value.currentSection)
        assertEquals("oth_aguitar", vm.uiState.value.primaryTone.id)

        vm.openWorkspace(AppSection.BASS)
        assertEquals(AppSection.BASS, vm.uiState.value.currentSection)
        assertEquals("oth_bass", vm.uiState.value.primaryTone.id)

        vm.openWorkspace(AppSection.ORGAN_STUDIO)
        assertEquals(AppSection.ORGAN_STUDIO, vm.uiState.value.currentSection)
        assertEquals("org_hammond", vm.uiState.value.primaryTone.id)
    }

    @Test
    fun home_screen_displays_clean_instrument_and_studio_categories() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SynthViewModel(app)
        composeRule.setContent {
            RedStageXTheme(themeMode = SynthThemeMode.CRIMSON_STAGE) {
                HomeScreen(
                    state = SynthUiState(),
                    projectsCount = 2,
                    recordingsCount = 3,
                    polyVoices = 0,
                    midiStatus = "Ready",
                    viewModel = vm
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("MUSIC STUDIO").assertIsDisplayed()
        composeRule.onNodeWithTag("home_card_piano").assertIsDisplayed()
        composeRule.onNodeWithTag("home_card_drums").assertIsDisplayed()
        composeRule.onNodeWithTag("home_card_guitar").assertIsDisplayed()
        composeRule.onNodeWithTag("home_card_bass").assertIsDisplayed()
    }

    @Test
    fun catalog_includes_new_piano_voices_songs_and_progressions() {
        val toneIds = SynthCatalog.tones.map { it.id }.toSet()
        assertTrue("Expected Digital Piano", "pno_digital" in toneIds)
        assertTrue("Expected Warm Piano", "pno_warm" in toneIds)
        assertTrue("Expected Harpsichord", "pno_harpsichord" in toneIds)

        assertTrue("Expected at least 8 built-in songs", SongCatalog.builtInSongs.size >= 8)
        SongCatalog.builtInSongs.forEach { song ->
            assertTrue("Song ${song.title} should have notes", song.notes.isNotEmpty())
        }
        assertTrue("Expected at least 5 progression presets", SongCatalog.progressionPresets.size >= 5)
    }

    @Test
    fun viewModel_workstation_controls_mixer_trainers_and_project_roundtrip() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SynthViewModel(app)

        // Sensitivity & Hand Mode
        vm.updateSettings {
            it.copy(
                keySensitivity = 1.25f,
                handMode = HandMode.RIGHT_HAND,
                themeMode = SynthThemeMode.LIGHT_STUDIO
            )
        }
        assertEquals(1.25f, vm.uiState.value.settings.keySensitivity, 0.001f)
        assertEquals(HandMode.RIGHT_HAND, vm.uiState.value.settings.handMode)
        assertEquals(SynthThemeMode.LIGHT_STUDIO, vm.uiState.value.settings.themeMode)

        // Assignable shortcuts F1..F4
        vm.assignShortcut(0, KeyboardShortcutAction.TOGGLE_SPLIT)
        assertEquals(KeyboardShortcutAction.TOGGLE_SPLIT, vm.uiState.value.settings.shortcutSlots[0])
        vm.executeShortcut(0)
        assertEquals(PlayMode.SPLIT, vm.uiState.value.playMode)
        vm.executeShortcut(0)
        assertEquals(PlayMode.SINGLE, vm.uiState.value.playMode)

        // MIDI RX/TX Channels
        vm.setMidiRxChannel(4)
        vm.setMidiTxChannel(7)
        assertEquals(4, vm.uiState.value.settings.midiRxChannel)
        assertEquals(7, vm.uiState.value.settings.midiTxChannel)

        // 4-Track Studio Mixer mute/solo syncs audio engine gains
        vm.toggleStudioTrackSolo(0) // Keys soloed
        assertEquals(1.0f, vm.audioEngine.studioKeysGain, 0.01f)
        assertEquals(0.0f, vm.audioEngine.studioDrumsGain, 0.01f)
        vm.toggleStudioTrackSolo(0) // Unsolo
        assertTrue(vm.audioEngine.studioDrumsGain > 0f)
        vm.toggleStudioTrackMute(2) // Mute drums
        assertEquals(0.0f, vm.audioEngine.studioDrumsGain, 0.01f)
        vm.toggleStudioTrackMute(2)

        // Offline chord progression generator populates arranger piano roll
        val preset = SongCatalog.progressionPresets.first()
        vm.generateOfflineProgression(preset, rootPc = 2, applyToArranger = true)
        assertTrue(vm.uiState.value.pianoRollNotes.isNotEmpty())

        // Music Library song playback & speed / wait mode
        val firstSong = SongCatalog.builtInSongs.first()
        vm.selectAndPlaySong(firstSong, waitMode = false)
        assertEquals(firstSong.id, vm.uiState.value.activeSong?.id)
        assertTrue(vm.uiState.value.isSongPlaying)
        vm.setSongSpeedRatio(0.75f)
        assertEquals(0.75f, vm.uiState.value.songSpeedRatio, 0.01f)
        vm.toggleSongWaitMode()
        assertTrue(vm.uiState.value.songWaitMode)
        vm.stopSongPlayback()
        assertFalse(vm.uiState.value.isSongPlaying)

        // Interactive Academy Trainers (NOTES, CHORDS, SCALES)
        listOf("NOTES", "CHORDS", "SCALES").forEach { mode ->
            vm.startTrainer(mode)
            val st = vm.uiState.value
            assertEquals(mode, st.trainerMode)
            assertTrue("Expected prompt for $mode", st.trainerQuestionPrompt.isNotBlank())
            assertTrue("Expected choices for $mode", st.trainerChoices.size >= 2)
            assertTrue("Expected target notes for $mode", st.trainerTargetNotes.isNotEmpty())
            vm.submitTrainerAnswer(st.trainerChoices.first())
            assertNotNull(vm.uiState.value.trainerFeedback)
        }

        // Project JSON export/import roundtrip
        vm.setBpm(132)
        val json = vm.buildFullProjectJson()
        vm.setBpm(90)
        assertTrue(vm.importProjectJson(json))
        assertEquals(132, vm.uiState.value.bpm)

        // Audio Focus ducking & lifecycle
        vm.onAudioFocusChanged(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK)
        assertEquals(0.25f, vm.audioEngine.focusDuckGain, 0.01f)
        vm.onAudioFocusChanged(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(1.0f, vm.audioEngine.focusDuckGain, 0.01f)

        vm.onAppLifecycleChanged(false)
        vm.onAppLifecycleChanged(true)
        assertTrue(vm.uiState.value.audioOutputRoute.isNotBlank())
    }

    @Test
    fun compose_screens_render_studio_mixer_and_academy_trainers_in_light_theme() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SynthViewModel(app)
        composeRule.setContent {
            RedStageXTheme(themeMode = SynthThemeMode.LIGHT_STUDIO) {
                RecordingStudioScreen(
                    state = SynthUiState(),
                    recordings = emptyList(),
                    peakLevel = 0.25f,
                    viewModel = vm
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("4-TRACK STUDIO MIXER").assertIsDisplayed()
    }

    @Test
    fun academy_screen_renders_trainers_and_demo_controls() {
        composeRule.setContent {
            RedStageXTheme(themeMode = SynthThemeMode.LIGHT_STUDIO) {
                AcademyScreen(
                    uiState = SynthUiState(),
                    practiceRecords = emptyList(),
                    onStartLesson = {},
                    onStopLesson = {},
                    onPlayDemo = {},
                    onSetPracticeSpeed = {},
                    onStartTrainer = {},
                    onReplayTrainer = {},
                    onSubmitTrainerAnswer = {},
                    onKeyTap = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("INTERACTIVE EAR & THEORY TRAINERS").assertIsDisplayed()
    }

    @Test
    fun main_activity_is_strictly_locked_to_landscape_in_manifest() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val info = app.packageManager.getActivityInfo(
            ComponentName(app, MainActivity::class.java),
            0
        )
        assertTrue(
            "Expected MainActivity to be locked to landscape orientation",
            info.screenOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE ||
                info.screenOrientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        )
    }

    @Test
    fun recording_pause_resume_stop_state_machine_and_pcm_wav_recovery() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SynthViewModel(app)

        vm.toggleRecording()
        assertTrue(vm.uiState.value.isRecording)
        assertFalse(vm.uiState.value.isRecordingPaused)

        vm.pauseRecording()
        assertTrue(vm.uiState.value.isRecording)
        assertTrue(vm.uiState.value.isRecordingPaused)

        vm.resumeRecording()
        assertTrue(vm.uiState.value.isRecording)
        assertFalse(vm.uiState.value.isRecordingPaused)

        vm.toggleRecording()
        assertFalse(vm.uiState.value.isRecording)
        assertFalse(vm.uiState.value.isRecordingPaused)

        // Verify crash-recovery PCM -> WAV helper writes valid RIFF/WAVE header & payload
        val engine = SynthAudioEngine()
        val pcmFile = File.createTempFile("test_rec_", ".pcm", app.cacheDir)
        val wavFile = File.createTempFile("test_rec_", ".wav", app.cacheDir)
        try {
            val sr = 44100
            val frames = sr / 2 // 0.5 sec stereo 16-bit PCM
            val pcm = ByteArray(frames * 4)
            for (i in 0 until frames) {
                val sample = (sin(2.0 * PI * 440.0 * i / sr) * 16000.0).toInt().toShort()
                val lo = (sample.toInt() and 0xFF).toByte()
                val hi = ((sample.toInt() ushr 8) and 0xFF).toByte()
                val idx = i * 4
                pcm[idx] = lo; pcm[idx + 1] = hi
                pcm[idx + 2] = lo; pcm[idx + 3] = hi
            }
            pcmFile.writeBytes(pcm)
            val durMs = engine.convertPcmFileToWav(pcmFile, wavFile, sr, 2, 16)
            assertEquals(500L, durMs)
            assertEquals(pcm.size + 44L, wavFile.length())
            val header = wavFile.readBytes().copyOfRange(0, 12)
            assertEquals("RIFF", String(header, 0, 4))
            assertEquals("WAVE", String(header, 8, 4))

            // Verify real MP3 encoding via Jump3r (LAME) produces authentic MPEG/ID3 frame bytes
            val mp3File = File.createTempFile("test_rec_", ".mp3", app.cacheDir)
            try {
                val ok = AudioStorageManager.encodeWavToMp3(wavFile, mp3File, kbps = 128)
                assertTrue("Expected real MP3 encoding to succeed", ok)
                assertTrue("Expected non-empty MP3 file", mp3File.length() > 1024L)
                val mp3Head = mp3File.readBytes()
                val isId3 = mp3Head.size >= 3 && String(mp3Head, 0, 3) == "ID3"
                val isMpegSync = mp3Head.size >= 2 && (mp3Head[0].toInt() and 0xFF) == 0xFF && ((mp3Head[1].toInt() and 0xE0) == 0xE0)
                assertTrue("Expected valid MPEG sync or ID3 header in encoded MP3", isId3 || isMpegSync)
            } finally {
                mp3File.delete()
            }
        } finally {
            pcmFile.delete()
            wavFile.delete()
        }
    }

    @Test
    fun my_recordings_screen_displays_metadata_and_confirms_before_delete() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SynthViewModel(app)
        val fakeRec = RecordingEntity(
            id = 42L,
            title = "Studio Grand Take",
            durationMs = 12_400L,
            bpm = 120,
            toneName = "Concert Grand",
            wavPath = File(app.cacheDir, "missing.wav").absolutePath,
            midiPath = "",
            eventCount = 12,
            tracksSummary = "Concert Grand + Rhythm",
            fileSizeBytes = 2_048_000L,
            format = "MP3"
        )
        composeRule.setContent {
            RedStageXTheme(themeMode = SynthThemeMode.CRIMSON_STAGE) {
                MyRecordingsScreen(
                    state = SynthUiState(recordingsBytes = 2_048_000L),
                    recordings = listOf(fakeRec),
                    viewModel = vm
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Studio Grand Take").assertIsDisplayed()
        composeRule.onNodeWithText("MP3").assertIsDisplayed()

        // Clicking delete opens confirmation dialog rather than deleting directly
        composeRule.onNodeWithTag("rec_delete_42").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Delete Recording?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_delete_recording_btn").assertIsDisplayed()
    }
}
