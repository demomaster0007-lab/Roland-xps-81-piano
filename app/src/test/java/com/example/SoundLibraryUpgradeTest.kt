package com.example

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.core.app.ApplicationProvider
import com.example.audio.LibrarySection
import com.example.audio.SoundPackManager
import com.example.audio.SynthAudioEngine
import com.example.audio.SynthCatalog
import com.example.audio.ToneCategory
import com.example.audio.matchesLibrarySection
import com.example.ui.SynthViewModel
import com.example.ui.components.FloatingInstrumentDropdown
import com.example.ui.components.WorkspaceHeader
import com.example.ui.screens.PianoWorkspaceScreen
import com.example.ui.theme.RedStageXTheme
import com.example.ui.theme.SynthThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SoundLibraryUpgradeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun expanded_sound_catalog_covers_all_families_with_unique_ids() {
        val tones = SynthCatalog.tones
        assertTrue("Expected at least 170 instruments, got ${tones.size}", tones.size >= 170)
        assertEquals("Tone IDs must be unique", tones.size, tones.map { it.id }.toSet().size)

        val categories = tones.map { it.category }.toSet()
        ToneCategory.entries.filter { it != ToneCategory.OTHER }.forEach { cat ->
            assertTrue("Expected instruments for category $cat", cat in categories)
        }

        val categorySections = listOf(
            LibrarySection.PIANO, LibrarySection.KEYBOARD, LibrarySection.ORGAN,
            LibrarySection.STRINGS, LibrarySection.SYNTHESIZER, LibrarySection.GUITAR,
            LibrarySection.INDIAN, LibrarySection.ORCHESTRA, LibrarySection.DRUMS
        )
        categorySections.forEach { sec ->
            assertTrue(
                "Expected instruments for LibrarySection $sec",
                tones.any { it.matchesLibrarySection(sec, emptySet(), emptySet(), emptySet(), emptySet()) }
            )
        }

        val optionalPacks = SynthCatalog.soundPacks.filter { !it.isCoreBundled }
        assertTrue("Expected optional downloadable expansion packs", optionalPacks.size >= 4)
        optionalPacks.forEach { pack ->
            val packTones = tones.filter { it.packId == pack.id }
            assertTrue("Pack ${pack.id} should contain tones", packTones.isNotEmpty())
        }
    }

    @Test
    fun sound_pack_manager_writes_reads_and_deletes_local_wavetable_banks() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val manager = SoundPackManager(app)
        val pack = SynthCatalog.soundPacks.first { !it.isCoreBundled }
        val packTones = SynthCatalog.tones.filter { it.packId == pack.id }

        var lastProgress = 0f
        val ok = manager.downloadAndInstallPack(pack, packTones) { p -> lastProgress = p }
        assertTrue("Pack installation should succeed", ok)
        assertEquals(1.0f, lastProgress, 0.01f)
        assertTrue(manager.isPackInstalledOnDisk(pack.id))
        assertTrue(manager.getPackSizeBytes(pack.id) > 1000L)

        val wavetables = manager.loadPackWavetables(pack.id)
        assertEquals(packTones.size, wavetables.size)
        val firstWav = wavetables[packTones.first().id]
        assertNotNull(firstWav)
        assertEquals(512 * 3, firstWav!!.size)

        assertTrue(manager.deletePackFiles(pack.id))
        assertFalse(manager.isPackInstalledOnDisk(pack.id))
        assertEquals(0L, manager.getPackSizeBytes(pack.id))
    }

    @Test
    fun viewModel_persists_last_tone_blocks_uninstalled_packs_and_supports_fine_tune_mono() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val manager = SoundPackManager(app)
        manager.deletePackFiles("pk_concert_pro")

        val vm1 = SynthViewModel(app)
        val warm = SynthCatalog.findById("pno_warm")
        vm1.selectPrimaryTone(warm, preview = false)
        assertEquals("pno_warm", vm1.uiState.value.primaryTone.id)

        // Fresh ViewModel restores last selected instrument
        val vm2 = SynthViewModel(app)
        assertEquals("pno_warm", vm2.uiState.value.primaryTone.id)

        // Selecting an uninstalled expansion tone keeps active tone & shows download hint
        val uninstalledTone = SynthCatalog.tones.first { it.packId == "pk_concert_pro" }
        vm2.selectPrimaryTone(uninstalledTone, preview = false)
        assertEquals("pno_warm", vm2.uiState.value.primaryTone.id)
        assertTrue(vm2.uiState.value.toastMessage?.contains("Download") == true)

        // Download expansion pack -> now selectable
        vm2.downloadSoundPack("pk_concert_pro")
        var waitMs = 0L
        while ((vm2.uiState.value.downloadingPackId != null || !manager.isPackInstalledOnDisk("pk_concert_pro")) && waitMs < 4000L) {
            Thread.sleep(40)
            ShadowLooper.idleMainLooper()
            waitMs += 40
        }
        assertTrue(manager.isPackInstalledOnDisk("pk_concert_pro"))
        vm2.selectPrimaryTone(uninstalledTone, preview = false)
        assertEquals(uninstalledTone.id, vm2.uiState.value.primaryTone.id)

        // Fine tuning & Mono Output toggle
        vm2.setFineTuneCents(-25)
        assertEquals(-25, vm2.uiState.value.effects.fineTuneCents)
        vm2.toggleMonoOutput()
        assertTrue(vm2.uiState.value.effects.monoOutput)

        // Delete expansion pack -> resets active tone back to core Concert Grand
        vm2.deleteSoundPack("pk_concert_pro")
        var deleteWaitMs = 0L
        while ((manager.isPackInstalledOnDisk("pk_concert_pro") || vm2.uiState.value.primaryTone.id != "pno_grand") && deleteWaitMs < 3000L) {
            Thread.sleep(40)
            ShadowLooper.idleMainLooper()
            deleteWaitMs += 40
        }
        assertFalse(manager.isPackInstalledOnDisk("pk_concert_pro"))
        assertEquals("pno_grand", vm2.uiState.value.primaryTone.id)
    }

    @Test
    fun audio_engine_renders_distinct_architectures_drums_and_mono_collapse() {
        val engine = SynthAudioEngine(initialSampleRate = 48000, initialBufferFrames = 256)
        val testToneIds = listOf("pno_grand", "org_hammond", "ind_sitar", "wnd_trumpet", "mal_marimba", "drm_acoustic_kit")
        for (id in testToneIds) {
            val tone = SynthCatalog.findById(id)
            engine.panic()
            engine.noteOn(60, 0.85f, tone)
            val pcm = engine.renderTestBuffer(256)
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("Expected audible signal for tone $id, got peak=$peak", peak > 50)
        }

        // Verify Mono Output collapses Left and Right channels identically
        engine.panic()
        engine.updateEffects(com.example.audio.EffectsConfig(monoOutput = true, chorusLevel = 0f, reverbLevel = 0f, delayLevel = 0f))
        engine.noteOn(48, 0.9f, SynthCatalog.findById("pno_grand"))
        val monoPcm = engine.renderTestBuffer(128)
        for (i in 0 until 128) {
            assertEquals("Mono L and R channels should match at sample $i", monoPcm[i * 2], monoPcm[i * 2 + 1])
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h400dp-land")
    fun floating_dropdown_keeps_keyboard_visible_and_switches_sound_instantly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SynthViewModel(app)
        vm.selectPrimaryTone(SynthCatalog.findById("pno_grand"), preview = false)

        composeRule.setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            val favs by vm.favoriteToneIds.collectAsStateWithLifecycle()
            val recents by vm.recentToneIds.collectAsStateWithLifecycle()
            val packs by vm.installedPackIds.collectAsStateWithLifecycle()
            val cols by vm.customCollections.collectAsStateWithLifecycle()

            RedStageXTheme(themeMode = SynthThemeMode.CRIMSON_STAGE) {
                Column(modifier = Modifier.fillMaxSize()) {
                    WorkspaceHeader(
                        title = "Piano",
                        subtitle = state.primaryTone.name,
                        onBack = {},
                        currentToneName = state.primaryTone.name,
                        currentCategoryLabel = state.primaryTone.category.shortLabel,
                        isToneDropdownOpen = state.instrumentDropdownOpen,
                        onToneSelectorClick = vm::toggleInstrumentDropdown
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        PianoWorkspaceScreen(
                            state = state,
                            viewModel = vm,
                            onOpenProConsole = {}
                        )
                        if (state.instrumentDropdownOpen) {
                            FloatingInstrumentDropdown(
                                currentTone = state.primaryTone,
                                selectedSection = state.librarySection,
                                favoriteIds = favs,
                                recentIds = recents,
                                installedPackIds = packs,
                                customCollections = cols,
                                downloadingPackId = state.downloadingPackId,
                                downloadProgress = state.downloadProgress,
                                onSelectSection = vm::selectLibrarySection,
                                onSelectTone = { vm.selectPrimaryTone(it, preview = false, autoCloseDropdown = true) },
                                onToggleFavorite = vm::toggleFavorite,
                                onDownloadPack = vm::downloadSoundPack,
                                onCreateCollection = vm::createCustomCollection,
                                onToggleToneInCollection = vm::toggleToneInCollection,
                                onDeleteCollection = vm::deleteCustomCollection,
                                onDismiss = { vm.setInstrumentDropdownOpen(false) }
                            )
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        // Keyboard quick tones & toolbar pill visible
        composeRule.onNodeWithTag("toolbar_instrument_selector").assertIsDisplayed()
        composeRule.onNodeWithTag("piano_sustain_btn").assertIsDisplayed()

        // Tap toolbar instrument selector -> opens floating dropdown without hiding piano workspace
        composeRule.onNodeWithTag("toolbar_instrument_selector").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("floating_instrument_dropdown").assertIsDisplayed()
        composeRule.onNodeWithTag("dropdown_tone_pno_grand").assertIsDisplayed()
        composeRule.onNodeWithTag("dropdown_check_pno_grand", useUnmergedTree = true).assertIsDisplayed()

        // Search and switch to Sitar -> updates tone instantly and auto-closes dropdown
        composeRule.onNodeWithTag("dropdown_section_${LibrarySection.INDIAN.name}").performScrollTo().performClick()
        composeRule.onNodeWithTag("dropdown_search_input").performClick()
        composeRule.onNodeWithTag("dropdown_search_input").performTextInput("Concert Sitar")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dropdown_tone_ind_sitar").assertIsDisplayed()
        composeRule.onNodeWithTag("dropdown_tone_ind_sitar").performClick()
        composeRule.waitForIdle()

        assertEquals("ind_sitar", vm.uiState.value.primaryTone.id)
        assertFalse(vm.uiState.value.instrumentDropdownOpen)
    }
}
