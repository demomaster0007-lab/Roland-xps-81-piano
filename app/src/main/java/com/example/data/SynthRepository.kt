package com.example.data

import android.content.Context
import com.example.audio.AudioPadItem
import com.example.audio.EffectsConfig
import com.example.audio.FilterMode
import com.example.audio.KeyboardLayout
import com.example.audio.PadSoundType
import com.example.audio.ReverbType
import com.example.audio.SynthCatalog
import com.example.audio.VelocityCurve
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
    val language: String = "English"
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

    val recordingsDir: File by lazy {
        File(context.filesDir, "recordings").apply { mkdirs() }
    }

    val samplesDir: File by lazy {
        File(context.filesDir, "custom_samples").apply { mkdirs() }
    }

    suspend fun savePreset(preset: UserPresetEntity): Long = dao.insertPreset(preset)
    suspend fun renamePreset(id: Long, newName: String) = dao.renamePreset(id, newName)
    suspend fun deletePreset(id: Long) = dao.deletePreset(id)

    suspend fun saveRecording(rec: RecordingEntity): Long = dao.insertRecording(rec)
    suspend fun renameRecording(id: Long, newTitle: String) = dao.renameRecording(id, newTitle)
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
            language = prefs.getString("language", "English") ?: "English"
        )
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
            expression = o.optDouble("expression", 0.92).toFloat()
        )
    } catch (_: Exception) {
        EffectsConfig()
    }
}
