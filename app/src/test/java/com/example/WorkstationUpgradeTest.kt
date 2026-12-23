package com.example

import android.app.Application
import android.media.AudioManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.audio.HandMode
import com.example.audio.KeyboardShortcutAction
import com.example.audio.PlayMode
import com.example.audio.SongCatalog
import com.example.audio.SynthCatalog
import com.example.ui.SynthUiState
import com.example.ui.SynthViewModel
import com.example.ui.screens.AcademyScreen
import com.example.ui.screens.RecordingStudioScreen
import com.example.ui.theme.RedStageXTheme
import com.example.ui.theme.SynthThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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
}
