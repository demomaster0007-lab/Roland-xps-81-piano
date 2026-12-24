package com.example.data

import android.content.Context
import com.example.audio.AudioPadItem
import com.example.audio.DelayMode
import com.example.audio.EffectsConfig
import com.example.audio.FilterMode
import com.example.audio.HandMode
import com.example.audio.KeyboardLayout
import com.example.audio.KeyboardShortcutAction
import com.example.audio.LfoDestination
import com.example.audio.OscWaveform
import com.example.audio.PadSoundType
import com.example.audio.ReverbType
import com.example.audio.SongNote
import com.example.audio.SynthCatalog
import com.example.audio.SynthDesignConfig
import com.example.audio.SynthEngineMode
import com.example.audio.VelocityCurve
import com.example.audio.VoiceStealPolicy
import com.example.ui.theme.SynthThemeMode
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class SynthSettings(
    val sampleRate: Int = 48000,
    val bufferFrames: Int = 256,
    val polyphony: Int = 24,
    val keyboardLayout: KeyboardLayout = KeyboardLayout.KEYS_61,
    val velocityCurve: VelocityCurve = VelocityCurve.MEDIUM,
    val themeMode: SynthThemeMode = SynthThemeMode.CRIMSON_STAGE,
    val backgroundAudio: Boolean = true,
    val showKeyLabels: Boolean = true,
    val hapticFeedback: Boolean = true,
    val language: String = "English",
    // Accessibility & system controls
    val highContrast: Boolean = false,
    val largeButtons: Boolean = false,
    val leftHanded: Boolean = false,
    val animationIntensity: Float = 1.0f,
    val uiScale: Float = 1.0f,
    val midiClockSync: Boolean = true,
    val safeMode: Boolean = false,
    // Upgraded Workstation controls
    val keySensitivity: Float = 1.0f,
    val handMode: HandMode = HandMode.BOTH,
    val autoBackupEnabled: Boolean = true,
    val midiRxChannel: Int = -1,
    val midiTxChannel: Int = 0,
    val shortcutSlots: List<KeyboardShortcutAction> = listOf(
        KeyboardShortcutAction.TOGGLE_RHYTHM,
        KeyboardShortcutAction.TOGGLE_SUSTAIN,
        KeyboardShortcutAction.TOGGLE_SPLIT,
        KeyboardShortcutAction.PANIC
    )
)

class SynthRepository(private val context: Context) {
    private val dao = SynthDatabase.get(context).synthDao()
    private val prefs = context.getSharedPreferences("redstage_settings", Context.MODE_PRIVATE)

    val presets: Flow<List<UserPresetEntity>> = dao.observePresets()
    val recordings: Flow<List<RecordingEntity>> = dao.observeRecordings()
    val favorites: Flow<List<String>> = dao.observeFavorites()
    val recentTones: Flow<List<String>> = dao.observeRecent()
    val midiMappings: Flow<List<MidiMappingEntity>> = dao.observeMidiMappings()
    val padPresets: Flow<List<PadPresetEntity>> = dao.observePadPresets()
    val setlistEntries: Flow<List<SetlistEntryEntity>> = dao.observeSetlist()
    val synthPatches: Flow<List<SynthPatchEntity>> = dao.observeSynthPatches()
    val practiceRecords: Flow<List<PracticeRecordEntity>> = dao.observePracticeRecords()
    val sequencerProjects: Flow<List<SequencerProjectEntity>> = dao.observeSequencerProjects()
    val installedPacks: Flow<List<String>> = dao.observeInstalledPacks()
    val favoriteSongs: Flow<List<String>> = dao.observeFavoriteSongs()
    val recentSongs: Flow<List<String>> = dao.observeRecentSongs()
    val customSongs: Flow<List<CustomSongEntity>> = dao.observeCustomSongs()
    val studioConfigs: Flow<List<StudioConfigEntity>> = dao.observeStudioConfigs()
    val customCollections: Flow<List<CustomCollectionEntity>> = dao.observeCustomCollections()

    val recordingsDir: File by lazy {
        File(context.filesDir, "recordings").apply { mkdirs() }
    }

    val tempRecordingPcmFile: File
        get() = File(recordingsDir, "active_recording_temp.pcm")

    val tempRecordingMetaFile: File
        get() = File(recordingsDir, "active_recording_meta.json")

    val samplesDir: File by lazy {
        File(context.filesDir, "custom_samples").apply { mkdirs() }
    }

    val backupsDir: File by lazy {
        File(context.filesDir, "backups").apply { mkdirs() }
    }

    suspend fun savePreset(preset: UserPresetEntity): Long = dao.insertPreset(preset)
    suspend fun renamePreset(id: Long, newName: String) = dao.renamePreset(id, newName)
    suspend fun deletePreset(id: Long) = dao.deletePreset(id)

    suspend fun saveRecording(rec: RecordingEntity): Long = dao.insertRecording(rec)
    suspend fun renameRecording(id: Long, newTitle: String) = dao.renameRecording(id, newTitle)
    suspend fun updateRecordingExportInfo(id: Long, exportedUri: String, format: String) =
        dao.updateRecordingExportInfo(id, exportedUri, format)
    suspend fun updateRecordingSize(id: Long, sizeBytes: Long) =
        dao.updateRecordingSize(id, sizeBytes)

    suspend fun copyRecording(rec: RecordingEntity, newTitle: String): RecordingEntity? {
        val srcWav = File(rec.wavPath)
        if (!srcWav.exists()) return null
        val stamp = System.currentTimeMillis()
        val dstWav = File(recordingsDir, "rec_copy_$stamp.wav")
        srcWav.copyTo(dstWav, overwrite = true)
        val srcMid = File(rec.midiPath)
        val dstMid = File(recordingsDir, "rec_copy_$stamp.mid")
        if (srcMid.exists()) {
            srcMid.copyTo(dstMid, overwrite = true)
        }
        val entity = rec.copy(
            id = 0,
            title = newTitle.trim().ifBlank { "${rec.title} Copy" },
            wavPath = dstWav.absolutePath,
            midiPath = dstMid.absolutePath,
            createdAt = stamp,
            fileSizeBytes = dstWav.length(),
            exportedUri = ""
        )
        val newId = dao.insertRecording(entity)
        return entity.copy(id = newId)
    }

    suspend fun deleteRecording(rec: RecordingEntity) {
        runCatching { File(rec.wavPath).delete() }
        runCatching { File(rec.midiPath).delete() }
        dao.deleteRecording(rec.id)
    }

    suspend fun toggleFavorite(toneId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) dao.removeFavorite(toneId)
        else dao.addFavorite(FavoriteToneEntity(toneId))
    }

    suspend fun seedDefaultFavoritesIfEmpty(current: List<String>) {
        if (current.isEmpty()) {
            SynthCatalog.tones.filter { it.isFavoriteDefault }.forEach {
                dao.addFavorite(FavoriteToneEntity(it.id))
            }
        }
    }

    suspend fun recordRecentTone(toneId: String) {
        dao.upsertRecent(RecentToneEntity(toneId))
    }

    suspend fun saveMidiMapping(targetKey: String, label: String, ccNumber: Int) {
        dao.upsertMidiMapping(MidiMappingEntity(targetKey, label, ccNumber))
    }

    // Setlists
    suspend fun saveSetlistEntry(entry: SetlistEntryEntity): Long = dao.insertSetlistEntry(entry)
    suspend fun deleteSetlistEntry(id: Long) = dao.deleteSetlistEntry(id)

    // Custom Synth Patches
    suspend fun saveSynthPatch(name: String, config: SynthDesignConfig): Long {
        return dao.insertSynthPatch(
            SynthPatchEntity(
                name = name,
                engineMode = config.engineMode.name,
                configJson = encodeSynthDesign(config)
            )
        )
    }

    suspend fun deleteSynthPatch(id: Long) = dao.deleteSynthPatch(id)

    // Practice History
    suspend fun savePracticeRecord(record: PracticeRecordEntity): Long = dao.insertPracticeRecord(record)
    suspend fun clearPracticeRecords() = dao.clearPracticeRecords()

    // Sequencer Projects
    suspend fun saveSequencerProject(project: SequencerProjectEntity): Long =
        dao.insertSequencerProject(project)

    suspend fun deleteSequencerProject(id: Long) = dao.deleteSequencerProject(id)

    fun saveCrashRecoverySnapshot(json: String) {
        runCatching {
            File(backupsDir, "autosave_recovery.json").writeText(json)
        }
    }

    fun getLastBackupTimestamp(): Long {
        val f = File(backupsDir, "autosave_recovery.json")
        return if (f.exists()) f.lastModified() else 0L
    }

    // Expansion Sound Packs
    suspend fun togglePackInstalled(packId: String, currentlyInstalled: Boolean) {
        if (currentlyInstalled) dao.markPackRemoved(packId)
        else dao.markPackInstalled(DownloadedPackEntity(packId))
    }

    suspend fun markPackInstalled(packId: String) = dao.markPackInstalled(DownloadedPackEntity(packId))
    suspend fun markPackRemoved(packId: String) = dao.markPackRemoved(packId)

    // Custom Instrument Collections
    suspend fun createCustomCollection(name: String, toneIds: List<String>): Long {
        val clean = name.trim().ifBlank { "My Collection" }
        val csv = toneIds.distinct().joinToString(",")
        return dao.insertCustomCollection(CustomCollectionEntity(name = clean, toneIdsCsv = csv))
    }

    suspend fun updateCollectionTones(id: Long, toneIds: List<String>) {
        dao.updateCollectionTones(id, toneIds.distinct().joinToString(","))
    }

    suspend fun deleteCustomCollection(id: Long) = dao.deleteCustomCollection(id)

    fun getLastSelectedToneId(): String? = prefs.getString("last_tone_id", null)
    fun setLastSelectedToneId(toneId: String) {
        prefs.edit().putString("last_tone_id", toneId).apply()
    }

    // Songs & Studio Configs
    suspend fun toggleFavoriteSong(songId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) dao.removeFavoriteSong(songId)
        else dao.addFavoriteSong(FavoriteSongEntity(songId))
    }

    suspend fun recordRecentSong(songId: String) {
        dao.upsertRecentSong(RecentSongEntity(songId))
    }

    suspend fun saveCustomSong(song: CustomSongEntity) {
        dao.insertCustomSong(song)
    }

    suspend fun deleteCustomSong(id: String) {
        dao.deleteCustomSong(id)
    }

    suspend fun saveStudioConfig(name: String, configJson: String): Long {
        return dao.insertStudioConfig(StudioConfigEntity(name = name, configJson = configJson))
    }

    suspend fun deleteStudioConfig(id: Long) {
        dao.deleteStudioConfig(id)
    }

    fun encodeSongNotes(notes: List<SongNote>): String {
        val arr = JSONArray()
        notes.forEach { n ->
            arr.put(JSONObject().apply {
                put("midi", n.midi)
                put("startMs", n.startMs)
                put("durationMs", n.durationMs)
                put("velocity", n.velocity.toDouble())
                put("hand", n.hand)
            })
        }
        return arr.toString()
    }

    fun decodeSongNotes(json: String): List<SongNote> {
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                SongNote(
                    midi = o.optInt("midi", 60),
                    startMs = o.optLong("startMs", 0L),
                    durationMs = o.optLong("durationMs", 400L),
                    velocity = o.optDouble("velocity", 0.82).toFloat(),
                    hand = o.optInt("hand", 0)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun savePadPreset(name: String, pads: List<AudioPadItem>): Long {
        val arr = JSONArray()
        pads.forEach { p ->
            arr.put(JSONObject().apply {
                put("index", p.index)
                put("label", p.label)
                put("soundType", p.soundType.name)
                put("volume", p.volume.toDouble())
                put("pitchSemi", p.pitchSemi)
                put("isLoop", p.isLoop)
                put("fxSend", p.fxSend.toDouble())
                put("colorGroup", p.colorGroup)
            })
        }
        return dao.insertPadPreset(PadPresetEntity(name = name, padsJson = arr.toString()))
    }

    suspend fun deletePadPreset(id: Long) = dao.deletePadPreset(id)

    fun parsePadPreset(json: String): List<AudioPadItem> {
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                AudioPadItem(
                    index = obj.optInt("index", i),
                    label = obj.optString("label", "PAD ${i + 1}"),
                    soundType = runCatching { PadSoundType.valueOf(obj.optString("soundType")) }
                        .getOrDefault(PadSoundType.KICK_808),
                    volume = obj.optDouble("volume", 0.85).toFloat(),
                    pitchSemi = obj.optInt("pitchSemi", 0),
                    isLoop = obj.optBoolean("isLoop", false),
                    fxSend = obj.optDouble("fxSend", 0.25).toFloat(),
                    colorGroup = obj.optInt("colorGroup", i / 4)
                )
            }
        } catch (_: Exception) {
            SynthCatalog.defaultPads
        }
    }

    fun loadSettings(): SynthSettings {
        return SynthSettings(
            sampleRate = prefs.getInt("sample_rate", 48000),
            bufferFrames = prefs.getInt("buffer_frames", 256),
            polyphony = prefs.getInt("polyphony", 24),
            keyboardLayout = runCatching {
                KeyboardLayout.valueOf(prefs.getString("kb_layout", KeyboardLayout.KEYS_61.name)!!)
            }.getOrDefault(KeyboardLayout.KEYS_61),
            velocityCurve = runCatching {
                VelocityCurve.valueOf(prefs.getString("vel_curve", VelocityCurve.MEDIUM.name)!!)
            }.getOrDefault(VelocityCurve.MEDIUM),
            themeMode = runCatching {
                SynthThemeMode.valueOf(prefs.getString("theme_mode", SynthThemeMode.CRIMSON_STAGE.name)!!)
            }.getOrDefault(SynthThemeMode.CRIMSON_STAGE),
            backgroundAudio = prefs.getBoolean("bg_audio", true),
            showKeyLabels = prefs.getBoolean("show_labels", true),
            hapticFeedback = prefs.getBoolean("haptics", true),
            language = prefs.getString("language", "English") ?: "English",
            highContrast = prefs.getBoolean("high_contrast", false),
            largeButtons = prefs.getBoolean("large_buttons", false),
            leftHanded = prefs.getBoolean("left_handed", false),
            animationIntensity = prefs.getFloat("anim_intensity", 1.0f),
            uiScale = prefs.getFloat("ui_scale", 1.0f),
            midiClockSync = prefs.getBoolean("midi_clock_sync", true),
            safeMode = prefs.getBoolean("safe_mode", false),
            keySensitivity = prefs.getFloat("key_sensitivity", 1.0f).coerceIn(0.5f, 1.8f),
            handMode = runCatching {
                HandMode.valueOf(prefs.getString("hand_mode", HandMode.BOTH.name)!!)
            }.getOrDefault(HandMode.BOTH),
            autoBackupEnabled = prefs.getBoolean("auto_backup", true),
            midiRxChannel = prefs.getInt("midi_rx_ch", -1).coerceIn(-1, 15),
            midiTxChannel = prefs.getInt("midi_tx_ch", 0).coerceIn(0, 15),
            shortcutSlots = decodeShortcuts(prefs.getString("shortcut_slots", null))
        )
    }

    private fun decodeShortcuts(csv: String?): List<KeyboardShortcutAction> {
        val defaults = listOf(
            KeyboardShortcutAction.TOGGLE_RHYTHM,
            KeyboardShortcutAction.TOGGLE_SUSTAIN,
            KeyboardShortcutAction.TOGGLE_SPLIT,
            KeyboardShortcutAction.PANIC
        )
        if (csv.isNullOrBlank()) return defaults
        val parsed = csv.split(",").mapIndexedNotNull { idx, token ->
            runCatching { KeyboardShortcutAction.valueOf(token.trim()) }.getOrNull()
                ?: defaults.getOrNull(idx)
        }
        return if (parsed.size == 4) parsed else defaults
    }

    fun saveSettings(s: SynthSettings) {
        prefs.edit()
            .putInt("sample_rate", s.sampleRate)
            .putInt("buffer_frames", s.bufferFrames)
            .putInt("polyphony", s.polyphony)
            .putString("kb_layout", s.keyboardLayout.name)
            .putString("vel_curve", s.velocityCurve.name)
            .putString("theme_mode", s.themeMode.name)
            .putBoolean("bg_audio", s.backgroundAudio)
            .putBoolean("show_labels", s.showKeyLabels)
            .putBoolean("haptics", s.hapticFeedback)
            .putString("language", s.language)
            .putBoolean("high_contrast", s.highContrast)
            .putBoolean("large_buttons", s.largeButtons)
            .putBoolean("left_handed", s.leftHanded)
            .putFloat("anim_intensity", s.animationIntensity)
            .putFloat("ui_scale", s.uiScale)
            .putBoolean("midi_clock_sync", s.midiClockSync)
            .putBoolean("safe_mode", s.safeMode)
            .putFloat("key_sensitivity", s.keySensitivity)
            .putString("hand_mode", s.handMode.name)
            .putBoolean("auto_backup", s.autoBackupEnabled)
            .putInt("midi_rx_ch", s.midiRxChannel)
            .putInt("midi_tx_ch", s.midiTxChannel)
            .putString("shortcut_slots", s.shortcutSlots.joinToString(",") { it.name })
            .apply()
    }

    fun resetSettings(): SynthSettings {
        prefs.edit().clear().apply()
        return SynthSettings()
    }

    fun getStorageStats(): Pair<Long, Long> {
        val recBytes = recordingsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val sampleBytes = samplesDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return recBytes to sampleBytes
    }

    fun verifySampleIntegrity(): Pair<Int, Int> {
        val files = samplesDir.listFiles()?.filter { it.isFile } ?: emptyList()
        val valid = files.count { it.length() > 44L }
        return valid to files.size
    }

    fun encodeSynthDesign(cfg: SynthDesignConfig): String = JSONObject().apply {
        put("engineMode", cfg.engineMode.name)
        put("osc1Waveform", cfg.osc1Waveform.name)
        put("osc2Waveform", cfg.osc2Waveform.name)
        put("osc2Mix", cfg.osc2Mix.toDouble())
        put("osc2Semitone", cfg.osc2Semitone)
        put("oscSync", cfg.oscSync)
        put("ringMod", cfg.ringMod.toDouble())
        put("fmDepth", cfg.fmDepth.toDouble())
        put("fmRatio", cfg.fmRatio.toDouble())
        put("wavetablePos", cfg.wavetablePos.toDouble())
        put("grainDensity", cfg.grainDensity.toDouble())
        put("unisonVoices", cfg.unisonVoices)
        put("unisonDetune", cfg.unisonDetune.toDouble())
        put("lfoRateHz", cfg.lfoRateHz.toDouble())
        put("lfoDepth", cfg.lfoDepth.toDouble())
        put("lfoDestination", cfg.lfoDestination.name)
        put("filterEnvAmount", cfg.filterEnvAmount.toDouble())
        put("keyReleaseNoise", cfg.keyReleaseNoise.toDouble())
        put("pedalNoise", cfg.pedalNoise.toDouble())
        put("roundRobinEnabled", cfg.roundRobinEnabled)
        put("velocityCrossfade", cfg.velocityCrossfade)
        put("voiceStealPolicy", cfg.voiceStealPolicy.name)
        put("micCloseMix", cfg.micCloseMix.toDouble())
        put("micRoomMix", cfg.micRoomMix.toDouble())
    }.toString()

    fun decodeSynthDesign(json: String): SynthDesignConfig = try {
        val o = JSONObject(json)
        SynthDesignConfig(
            engineMode = runCatching { SynthEngineMode.valueOf(o.optString("engineMode")) }
                .getOrDefault(SynthEngineMode.MULTI_SAMPLE),
            osc1Waveform = runCatching { OscWaveform.valueOf(o.optString("osc1Waveform")) }
                .getOrDefault(OscWaveform.SAW),
            osc2Waveform = runCatching { OscWaveform.valueOf(o.optString("osc2Waveform")) }
                .getOrDefault(OscWaveform.SQUARE),
            osc2Mix = o.optDouble("osc2Mix", 0.35).toFloat(),
            osc2Semitone = o.optInt("osc2Semitone", 0),
            oscSync = o.optBoolean("oscSync", false),
            ringMod = o.optDouble("ringMod", 0.0).toFloat(),
            fmDepth = o.optDouble("fmDepth", 0.35).toFloat(),
            fmRatio = o.optDouble("fmRatio", 2.0).toFloat(),
            wavetablePos = o.optDouble("wavetablePos", 0.3).toFloat(),
            grainDensity = o.optDouble("grainDensity", 0.5).toFloat(),
            unisonVoices = o.optInt("unisonVoices", 1).coerceIn(1, 5),
            unisonDetune = o.optDouble("unisonDetune", 0.16).toFloat(),
            lfoRateHz = o.optDouble("lfoRateHz", 4.2).toFloat(),
            lfoDepth = o.optDouble("lfoDepth", 0.0).toFloat(),
            lfoDestination = runCatching { LfoDestination.valueOf(o.optString("lfoDestination")) }
                .getOrDefault(LfoDestination.PITCH),
            filterEnvAmount = o.optDouble("filterEnvAmount", 0.25).toFloat(),
            keyReleaseNoise = o.optDouble("keyReleaseNoise", 0.18).toFloat(),
            pedalNoise = o.optDouble("pedalNoise", 0.20).toFloat(),
            roundRobinEnabled = o.optBoolean("roundRobinEnabled", true),
            velocityCrossfade = o.optBoolean("velocityCrossfade", true),
            voiceStealPolicy = runCatching { VoiceStealPolicy.valueOf(o.optString("voiceStealPolicy")) }
                .getOrDefault(VoiceStealPolicy.OLDEST),
            micCloseMix = o.optDouble("micCloseMix", 0.72).toFloat(),
            micRoomMix = o.optDouble("micRoomMix", 0.35).toFloat()
        )
    } catch (_: Exception) {
        SynthDesignConfig()
    }

    fun encodeEffects(fx: EffectsConfig): String = JSONObject().apply {
        put("cutoff", fx.cutoff.toDouble())
        put("resonance", fx.resonance.toDouble())
        put("filterMode", fx.filterMode.name)
        put("attackOffset", fx.attackOffset.toDouble())
        put("decayOffset", fx.decayOffset.toDouble())
        put("sustainLevel", fx.sustainLevel.toDouble())
        put("releaseOffset", fx.releaseOffset.toDouble())
        put("reverbLevel", fx.reverbLevel.toDouble())
        put("reverbType", fx.reverbType.name)
        put("chorusLevel", fx.chorusLevel.toDouble())
        put("delayLevel", fx.delayLevel.toDouble())
        put("delayTimeMs", fx.delayTimeMs.toDouble())
        put("delayFeedback", fx.delayFeedback.toDouble())
        put("delayMode", fx.delayMode.name)
        put("flangerLevel", fx.flangerLevel.toDouble())
        put("phaserLevel", fx.phaserLevel.toDouble())
        put("distortion", fx.distortion.toDouble())
        put("compressor", fx.compressor.toDouble())
        put("eqLow", fx.eqLow.toDouble())
        put("eqMid", fx.eqMid.toDouble())
        put("eqHigh", fx.eqHigh.toDouble())
        put("stereoWidth", fx.stereoWidth.toDouble())
        put("pitchShiftSemis", fx.pitchShiftSemis)
        put("vibratoDepth", fx.vibratoDepth.toDouble())
        put("tremoloDepth", fx.tremoloDepth.toDouble())
        put("masterVolume", fx.masterVolume.toDouble())
        put("expression", fx.expression.toDouble())
        put("cabinetSim", fx.cabinetSim.toDouble())
        put("autoWah", fx.autoWah.toDouble())
        put("bitCrusher", fx.bitCrusher.toDouble())
        put("lofiWear", fx.lofiWear.toDouble())
        put("exciter", fx.exciter.toDouble())
        put("transientPunch", fx.transientPunch.toDouble())
        put("noiseGate", fx.noiseGate.toDouble())
        put("limiterOn", fx.limiterOn)
        put("monoOutput", fx.monoOutput)
        put("fineTuneCents", fx.fineTuneCents)
    }.toString()

    fun decodeEffects(json: String): EffectsConfig = try {
        val o = JSONObject(json)
        EffectsConfig(
            cutoff = o.optDouble("cutoff", 0.88).toFloat(),
            resonance = o.optDouble("resonance", 0.14).toFloat(),
            filterMode = runCatching { FilterMode.valueOf(o.optString("filterMode")) }.getOrDefault(FilterMode.LOW_PASS),
            attackOffset = o.optDouble("attackOffset", 0.0).toFloat(),
            decayOffset = o.optDouble("decayOffset", 0.0).toFloat(),
            sustainLevel = o.optDouble("sustainLevel", 0.65).toFloat(),
            releaseOffset = o.optDouble("releaseOffset", 0.0).toFloat(),
            reverbLevel = o.optDouble("reverbLevel", 0.28).toFloat(),
            reverbType = runCatching { ReverbType.valueOf(o.optString("reverbType")) }.getOrDefault(ReverbType.HALL),
            chorusLevel = o.optDouble("chorusLevel", 0.18).toFloat(),
            delayLevel = o.optDouble("delayLevel", 0.08).toFloat(),
            delayTimeMs = o.optDouble("delayTimeMs", 320.0).toFloat(),
            delayFeedback = o.optDouble("delayFeedback", 0.32).toFloat(),
            delayMode = runCatching { DelayMode.valueOf(o.optString("delayMode")) }.getOrDefault(DelayMode.STEREO),
            flangerLevel = o.optDouble("flangerLevel", 0.0).toFloat(),
            phaserLevel = o.optDouble("phaserLevel", 0.0).toFloat(),
            distortion = o.optDouble("distortion", 0.0).toFloat(),
            compressor = o.optDouble("compressor", 0.25).toFloat(),
            eqLow = o.optDouble("eqLow", 0.5).toFloat(),
            eqMid = o.optDouble("eqMid", 0.5).toFloat(),
            eqHigh = o.optDouble("eqHigh", 0.55).toFloat(),
            stereoWidth = o.optDouble("stereoWidth", 0.72).toFloat(),
            pitchShiftSemis = o.optInt("pitchShiftSemis", 0),
            vibratoDepth = o.optDouble("vibratoDepth", 0.0).toFloat(),
            tremoloDepth = o.optDouble("tremoloDepth", 0.0).toFloat(),
            masterVolume = o.optDouble("masterVolume", 0.82).toFloat(),
            expression = o.optDouble("expression", 0.92).toFloat(),
            cabinetSim = o.optDouble("cabinetSim", 0.0).toFloat(),
            autoWah = o.optDouble("autoWah", 0.0).toFloat(),
            bitCrusher = o.optDouble("bitCrusher", 0.0).toFloat(),
            lofiWear = o.optDouble("lofiWear", 0.0).toFloat(),
            exciter = o.optDouble("exciter", 0.0).toFloat(),
            transientPunch = o.optDouble("transientPunch", 0.0).toFloat(),
            noiseGate = o.optDouble("noiseGate", 0.0).toFloat(),
            limiterOn = o.optBoolean("limiterOn", true),
            monoOutput = o.optBoolean("monoOutput", false),
            fineTuneCents = o.optInt("fineTuneCents", 0).coerceIn(-50, 50)
        )
    } catch (_: Exception) {
        EffectsConfig()
    }
}
