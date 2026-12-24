package com.example.audio

import android.content.Context
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.sin

/**
 * Manages real local storage for downloadable expansion sound packs under `filesDir/sound_packs/<packId>/`.
 * Generates compact, playable multi-velocity harmonic wavetable banks (`wavetable.bin`) + `manifest.json`,
 * tracks available device storage via StatFs, and supports pack verification & deletion.
 */
class SoundPackManager(private val context: Context) {
    companion object {
        private const val WAVETABLE_SIZE = 512
        private const val VELOCITY_LAYERS = 3
        private const val MAGIC = 0x52535850 // "RSXP"
    }

    val packsRootDir: File by lazy {
        File(context.filesDir, "sound_packs").apply { mkdirs() }
    }

    fun getPackDir(packId: String): File = File(packsRootDir, packId)

    fun isPackInstalledOnDisk(packId: String): Boolean {
        val dir = getPackDir(packId)
        val manifest = File(dir, "manifest.json")
        val bank = File(dir, "wavetable.bin")
        return manifest.exists() && bank.exists() && bank.length() > 32L
    }

    fun listInstalledPackIdsOnDisk(): Set<String> {
        val dirs = packsRootDir.listFiles()?.filter { it.isDirectory } ?: return emptySet()
        return dirs.mapNotNull { dir ->
            if (isPackInstalledOnDisk(dir.name)) dir.name else null
        }.toSet()
    }

    fun getInstalledPacksTotalBytes(): Long {
        return packsRootDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun getPackSizeBytes(packId: String): Long {
        val dir = getPackDir(packId)
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun getAvailableDeviceBytes(): Long {
        return runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBytes
        }.getOrDefault(0L)
    }

    suspend fun downloadAndInstallPack(
        pack: SoundPackInfo,
        packTones: List<SynthTone>,
        onProgress: (Float) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val neededBytes = pack.sizeMb * 1024L * 1024L
            val freeBytes = getAvailableDeviceBytes()
            if (freeBytes in 1 until (neededBytes / 4L)) {
                return@withContext false
            }

            val targetDir = getPackDir(pack.id).apply { mkdirs() }
            val bankFile = File(targetDir, "wavetable.bin")
            val manifestFile = File(targetDir, "manifest.json")
            val tones = if (packTones.isNotEmpty()) packTones else listOf(SynthCatalog.findById(pack.sampleToneId))

            DataOutputStream(BufferedOutputStream(FileOutputStream(bankFile))).use { out ->
                out.writeInt(MAGIC)
                out.writeInt(tones.size)
                out.writeInt(VELOCITY_LAYERS)
                out.writeInt(WAVETABLE_SIZE)

                tones.forEachIndexed { idx, tone ->
                    out.writeUTF(tone.id)
                    // Build 3-velocity multi-layer harmonic wavetable frames per tone
                    for (layer in 0 until VELOCITY_LAYERS) {
                        val layerBright = (tone.brightness * (0.55f + layer * 0.28f)).coerceIn(0.15f, 1.0f)
                        val maxHarmonics = (4 + (layerBright * 14).toInt()).coerceIn(4, 18)
                        for (s in 0 until WAVETABLE_SIZE) {
                            val phase = (2.0 * PI * s) / WAVETABLE_SIZE.toDouble()
                            var sample = 0.0
                            var norm = 0.0
                            for (h in 1..maxHarmonics) {
                                val amp = when (tone.arch) {
                                    SynthArchitecture.ACOUSTIC_PIANO -> 1.0 / (h * (1.0 + 0.08 * h))
                                    SynthArchitecture.FM_EPIANO -> if (h == 1) 1.0 else (0.38 * tone.fmIndex) / h
                                    SynthArchitecture.DRAWBAR_ORGAN -> if (h in listOf(1, 2, 3, 4, 6, 8)) 0.7 / h else 0.12 / h
                                    SynthArchitecture.SAXOPHONE, SynthArchitecture.REED_SHEHNAI -> if (h % 2 == 1) 0.9 / h else 0.45 / h
                                    SynthArchitecture.WOODWIND_REED -> if (h % 2 == 1) 1.0 / h else 0.15 / h
                                    SynthArchitecture.BASS_ACOUSTIC, SynthArchitecture.BASS_SLAP -> 1.0 / (h * h * 0.65 + 0.35)
                                    SynthArchitecture.MALLET_WOOD, SynthArchitecture.MALLET_METAL -> if (h == 1) 1.0 else if (h == 4) 0.32 * layerBright else 0.14 / h
                                    else -> 1.0 / h
                                }
                                val detunePhase = phase * h + (tone.detune * 0.15 * h)
                                sample += sin(detunePhase) * amp
                                norm += amp
                            }
                            val v = (sample / norm.coerceAtLeast(1.0)).toFloat().coerceIn(-1f, 1f)
                            out.writeFloat(v)
                        }
                    }
                    val progress = ((idx + 1).toFloat() / tones.size.toFloat()).coerceIn(0.05f, 0.95f)
                    onProgress(progress)
                    delay(45L)
                }
            }

            val manifestJson = JSONObject().apply {
                put("packId", pack.id)
                put("name", pack.name)
                put("reportedSizeMb", pack.sizeMb)
                put("actualBytes", bankFile.length())
                put("installedAt", System.currentTimeMillis())
                put("wavetableSize", WAVETABLE_SIZE)
                put("velocityLayers", VELOCITY_LAYERS)
                put("tones", JSONArray(tones.map { it.id }))
            }.toString(2)
            manifestFile.writeText(manifestJson)

            onProgress(1.0f)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun loadPackWavetables(packId: String): Map<String, FloatArray> {
        val bankFile = File(getPackDir(packId), "wavetable.bin")
        if (!bankFile.exists() || bankFile.length() < 16L) return emptyMap()
        return runCatching {
            val map = HashMap<String, FloatArray>()
            DataInputStream(FileInputStream(bankFile).buffered()).use { inp ->
                val magic = inp.readInt()
                if (magic != MAGIC) return emptyMap()
                val toneCount = inp.readInt().coerceIn(0, 256)
                val layers = inp.readInt().coerceIn(1, 8)
                val frameLen = inp.readInt().coerceIn(64, 4096)
                for (t in 0 until toneCount) {
                    val toneId = inp.readUTF()
                    val allSamples = FloatArray(layers * frameLen)
                    for (i in allSamples.indices) {
                        allSamples[i] = inp.readFloat()
                    }
                    map[toneId] = allSamples
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun deletePackFiles(packId: String): Boolean {
        val dir = getPackDir(packId)
        if (!dir.exists()) return true
        return dir.deleteRecursively()
    }
}
