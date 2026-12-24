package com.example.audio

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import de.sciss.jump3r.mp3.BitStream
import de.sciss.jump3r.mp3.GainAnalysis
import de.sciss.jump3r.mp3.ID3Tag
import de.sciss.jump3r.mp3.Lame
import de.sciss.jump3r.mp3.MPEGMode
import de.sciss.jump3r.mp3.Presets
import de.sciss.jump3r.mp3.Quantize
import de.sciss.jump3r.mp3.QuantizePVT
import de.sciss.jump3r.mp3.Reservoir
import de.sciss.jump3r.mp3.Takehiro
import de.sciss.jump3r.mp3.VBRTag
import de.sciss.jump3r.mp3.Version
import de.sciss.jump3r.mpg.Common
import de.sciss.jump3r.mpg.Interface
import de.sciss.jump3r.mpg.MPGLib
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

enum class AudioExportFormat(val ext: String, val mimeType: String, val label: String) {
    WAV("wav", "audio/wav", "WAV"),
    MP3("mp3", "audio/mpeg", "MP3"),
    MIDI("mid", "audio/midi", "MIDI")
}

data class ExportResult(
    val success: Boolean,
    val displayPath: String,
    val uriString: String? = null,
    val fileSizeBytes: Long = 0L,
    val error: String? = null
)

/**
 * Offline local storage, real WAV -> MP3 (LAME/Jump3r) encoding,
 * MediaStore saving into Internal Storage/Music/MyMusicStudio/,
 * SAF copy/move export, and FileProvider audio sharing.
 */
object AudioStorageManager {
    const val MUSIC_STUDIO_FOLDER = "MyMusicStudio"
    const val PUBLIC_RELATIVE_PATH = "Music/$MUSIC_STUDIO_FOLDER/"

    fun sanitizeFileName(raw: String, fallback: String = "recording"): String {
        val cleaned = raw.trim()
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .replace(Regex("[^A-Za-z0-9_\\-]"), "")
            .trim('_')
        return if (cleaned.isEmpty()) fallback else cleaned.take(64)
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.2f MB", mb)
        return String.format(Locale.US, "%.2f GB", mb / 1024.0)
    }

    fun formatCreationDate(timestampMs: Long): String {
        return SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date(timestampMs))
    }

    fun formatDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val min = totalSec / 60L
        val sec = totalSec % 60L
        val tenths = (ms % 1000L) / 100L
        return String.format(Locale.US, "%02d:%02d.%d", min, sec, tenths)
    }

    /**
     * Parses a standard 16-bit PCM WAV header and returns (dataOffset, dataSize, sampleRate, channels).
     */
    private data class WavHeaderInfo(
        val dataOffset: Int,
        val dataSize: Int,
        val sampleRate: Int,
        val channels: Int,
        val bitsPerSample: Int
    )

    private fun parseWavHeader(wavFile: File): WavHeaderInfo? {
        if (!wavFile.exists() || wavFile.length() < 44L) return null
        val headLen = min(wavFile.length(), 4096L).toInt()
        val head = ByteArray(headLen)
        FileInputStream(wavFile).use { it.read(head) }
        val bb = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN)
        val riff = String(head, 0, 4)
        val wave = String(head, 8, 4)
        if (riff != "RIFF" || wave != "WAVE") return null

        var pos = 12
        var sampleRate = 48000
        var channels = 2
        var bits = 16
        var dataOffset = -1
        var dataSize = -1
        while (pos + 8 <= head.size) {
            val id = String(head, pos, 4)
            val sz = bb.getInt(pos + 4)
            if (id == "fmt " && pos + 8 + 16 <= head.size) {
                channels = bb.getShort(pos + 10).toInt().coerceIn(1, 2)
                sampleRate = bb.getInt(pos + 12).coerceIn(8000, 96000)
                bits = bb.getShort(pos + 22).toInt()
            } else if (id == "data") {
                dataOffset = pos + 8
                dataSize = if (sz > 0) min(sz.toLong(), wavFile.length() - dataOffset).toInt()
                else (wavFile.length() - dataOffset).toInt()
                break
            }
            pos += 8 + sz.coerceAtLeast(0)
        }
        if (dataOffset < 0 || dataSize < 0) return null
        return WavHeaderInfo(dataOffset, dataSize, sampleRate, channels, bits)
    }

    /**
     * Real offline PCM/WAV -> MPEG-1 Layer III (MP3) encoding using Jump3r (pure-Java LAME port).
     * Never renames WAV bytes; emits authentic MP3 bitstream frames.
     */
    fun encodeWavToMp3(wavFile: File, mp3OutFile: File, kbps: Int = 128): Boolean {
        return try {
            val info = parseWavHeader(wavFile) ?: return false
            if (info.bitsPerSample != 16) return false
            mp3OutFile.parentFile?.mkdirs()

            FileOutputStream(mp3OutFile).use { out ->
                FileInputStream(wavFile).use { inp ->
                    if (info.dataOffset > 0) {
                        var skipped = 0L
                        while (skipped < info.dataOffset) {
                            val s = inp.skip(info.dataOffset - skipped)
                            if (s <= 0) break
                            skipped += s
                        }
                    }
                    encodePcmStreamToMp3(
                        pcmIn = inp,
                        mp3Out = out,
                        sampleRate = info.sampleRate,
                        channels = info.channels,
                        kbps = kbps
                    )
                }
            }
            mp3OutFile.exists() && mp3OutFile.length() > 0L
        } catch (t: Throwable) {
            Log.e("AudioStorageManager", "encodeWavToMp3 failed", t)
            runCatching { mp3OutFile.delete() }
            false
        }
    }

    fun encodeWavToMp3Stream(wavFile: File, mp3Out: OutputStream, kbps: Int = 128): Boolean {
        return try {
            val info = parseWavHeader(wavFile) ?: return false
            if (info.bitsPerSample != 16) return false
            FileInputStream(wavFile).use { inp ->
                if (info.dataOffset > 0) {
                    var skipped = 0L
                    while (skipped < info.dataOffset) {
                        val s = inp.skip(info.dataOffset - skipped)
                        if (s <= 0) break
                        skipped += s
                    }
                }
                encodePcmStreamToMp3(inp, mp3Out, info.sampleRate, info.channels, kbps)
            }
            true
        } catch (t: Throwable) {
            Log.e("AudioStorageManager", "encodeWavToMp3Stream failed", t)
            false
        }
    }

    /**
     * Direct pure-Java LAME call (no javax.sound.sampled references).
     */
    fun encodePcmBytesToMp3Bytes(
        pcmBytes: ByteArray,
        sampleRate: Int = 44100,
        channels: Int = 2,
        kbps: Int = 128
    ): ByteArray {
        val out = ByteArrayOutputStream()
        encodePcmStreamToMp3(pcmBytes.inputStream(), out, sampleRate, channels, kbps)
        return out.toByteArray()
    }

    private data class WiredLame(val lame: Lame, val id3: ID3Tag)

    private fun createWiredLame(): WiredLame {
        val lame = Lame()
        val ga = GainAnalysis()
        val bs = BitStream()
        val p = Presets()
        val qupvt = QuantizePVT()
        val qu = Quantize()
        val vbr = VBRTag()
        val ver = Version()
        val id3 = ID3Tag()
        val rv = Reservoir()
        val tak = Takehiro()
        val mpg = MPGLib()
        val intf = Interface()
        val common = Common()

        lame.setModules(ga, bs, p, qupvt, qu, vbr, ver, id3, mpg)
        bs.setModules(ga, mpg, ver, vbr)
        id3.setModules(bs, ver)
        p.setModules(lame)
        qu.setModules(bs, rv, qupvt, tak)
        qupvt.setModules(tak, rv, lame.enc.psy)
        rv.setModules(bs)
        tak.setModules(qupvt)
        vbr.setModules(lame, bs, ver)
        mpg.setModules(intf, common)
        intf.setModules(vbr, common)
        return WiredLame(lame = lame, id3 = id3)
    }

    private fun encodePcmStreamToMp3(
        pcmIn: java.io.InputStream,
        mp3Out: OutputStream,
        sampleRate: Int,
        channels: Int,
        kbps: Int
    ) {
        val wired = createWiredLame()
        val lame = wired.lame
        val gfp = lame.lame_init() ?: error("LAME allocation failed")
        try {
            val outSr = when (sampleRate) {
                48000, 44100, 32000, 24000, 22050, 16000 -> sampleRate
                else -> if (sampleRate >= 44100) 44100 else 32000
            }
            gfp.num_channels = channels.coerceIn(1, 2)
            gfp.in_samplerate = sampleRate
            gfp.out_samplerate = outSr
            gfp.brate = kbps
            gfp.quality = 5 // Balanced quality & fast offline mobile encoding
            gfp.mode = if (channels == 1) MPEGMode.MONO else MPEGMode.JOINT_STEREO
            wired.id3.id3tag_init(gfp)
            gfp.write_id3tag_automatic = false
            val initRc = lame.lame_init_params(gfp)
            if (initRc < 0) error("LAME init failed ($initRc)")

            val frameCount = 4096
            val bytesPerFrame = channels * 2
            val readBuf = ByteArray(frameCount * bytesPerFrame)
            // lame_encode_buffer_int multiplies by 1/65536f, so shift 16-bit PCM left by 16
            val left = IntArray(frameCount)
            val right = IntArray(frameCount)
            val mp3Buf = ByteArray((frameCount * 1.25f).toInt() + 7200)

            while (true) {
                val read = pcmIn.read(readBuf)
                if (read <= 0) break
                val framesRead = read / bytesPerFrame
                if (framesRead <= 0) continue

                if (channels == 2) {
                    var j = 0
                    for (i in 0 until framesRead) {
                        val loL = readBuf[j].toInt() and 0xFF
                        val hiL = readBuf[j + 1].toInt()
                        left[i] = ((hiL shl 8) or loL).toShort().toInt() shl 16
                        val loR = readBuf[j + 2].toInt() and 0xFF
                        val hiR = readBuf[j + 3].toInt()
                        right[i] = ((hiR shl 8) or loR).toShort().toInt() shl 16
                        j += 4
                    }
                    val written = lame.lame_encode_buffer_int(gfp, left, right, framesRead, mp3Buf, 0, mp3Buf.size)
                    if (written > 0) mp3Out.write(mp3Buf, 0, written)
                } else {
                    var j = 0
                    for (i in 0 until framesRead) {
                        val lo = readBuf[j].toInt() and 0xFF
                        val hi = readBuf[j + 1].toInt()
                        left[i] = ((hi shl 8) or lo).toShort().toInt() shl 16
                        j += 2
                    }
                    val written = lame.lame_encode_buffer_int(gfp, left, left, framesRead, mp3Buf, 0, mp3Buf.size)
                    if (written > 0) mp3Out.write(mp3Buf, 0, written)
                }
            }
            val flushed = lame.lame_encode_flush(gfp, mp3Buf, 0, mp3Buf.size)
            if (flushed > 0) mp3Out.write(mp3Buf, 0, flushed)
            mp3Out.flush()
        } finally {
            lame.lame_close(gfp)
        }
    }

    /**
     * Generates a valid WAV file from raw stereo 16-bit PCM bytes (used by tests & recovery).
     */
    fun writeWavFile(file: File, pcmData: ByteArray, sampleRate: Int, channels: Int = 2, bitsPerSample: Int = 16) {
        val bytesPerFrame = channels * bitsPerSample / 8
        val byteRate = sampleRate * bytesPerFrame
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(pcmData.size + 36); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1.toShort()); putShort(channels.toShort())
            putInt(sampleRate); putInt(byteRate); putShort(bytesPerFrame.toShort())
            putShort(bitsPerSample.toShort()); put("data".toByteArray()); putInt(pcmData.size)
        }.array()
        file.parentFile?.mkdirs()
        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmData)
        }
    }

    /**
     * Auto-creates and saves exported audio inside Internal Storage/Music/MyMusicStudio/.
     * Uses MediaStore on Android 10+ (zero broad storage permissions) and legacy Music dir on API 24-28.
     * Never overwrites existing files — appends _2, _3, etc. automatically.
     */
    fun saveToPublicMusicStudio(
        context: Context,
        sourceFile: File,
        baseTitle: String,
        format: AudioExportFormat,
        subFolder: String = MUSIC_STUDIO_FOLDER
    ): ExportResult {
        if (!sourceFile.exists() || sourceFile.length() == 0L) {
            return ExportResult(false, "", error = "Source audio file is missing or empty")
        }
        val cleanBase = sanitizeFileName(baseTitle)
        val fileName = "${cleanBase}.${format.ext}"
        val relPath = "${Environment.DIRECTORY_MUSIC}/$subFolder/"

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveViaMediaStore(context, sourceFile, fileName, format, relPath)
        } else {
            saveViaLegacyMusicDir(context, sourceFile, cleanBase, format, subFolder)
        }
    }

    private fun saveViaMediaStore(
        context: Context,
        sourceFile: File,
        fileName: String,
        format: AudioExportFormat,
        relativePath: String
    ): ExportResult {
        return try {
            val resolver = context.contentResolver
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.MIME_TYPE, format.mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Audio.Media.RELATIVE_PATH, relativePath)
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(collection, values)
                ?: return ExportResult(false, "", error = "Unable to create file in Music/$MUSIC_STUDIO_FOLDER/")

            var writtenBytes = 0L
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    if (format == AudioExportFormat.MP3 && sourceFile.extension.equals("wav", ignoreCase = true)) {
                        val ok = encodeWavToMp3Stream(sourceFile, out)
                        if (!ok) error("MP3 encoding failed")
                    } else {
                        sourceFile.inputStream().use { inp -> inp.copyTo(out) }
                    }
                } ?: error("Output stream unavailable")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val done = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
                    resolver.update(uri, done, null, null)
                }
                resolver.query(uri, arrayOf(MediaStore.Audio.Media.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst()) writtenBytes = c.getLong(0)
                }
                ExportResult(
                    success = true,
                    displayPath = "Internal Storage/$relativePath$fileName",
                    uriString = uri.toString(),
                    fileSizeBytes = writtenBytes
                )
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                ExportResult(false, "", error = e.localizedMessage ?: "Export failed")
            }
        } catch (e: Exception) {
            ExportResult(false, "", error = e.localizedMessage ?: "Storage error")
        }
    }

    @Suppress("DEPRECATION")
    private fun saveViaLegacyMusicDir(
        context: Context,
        sourceFile: File,
        cleanBase: String,
        format: AudioExportFormat,
        subFolder: String
    ): ExportResult {
        return try {
            val musicRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
            val targetDir = File(musicRoot, subFolder).apply { mkdirs() }
            val dest = uniqueFile(targetDir, cleanBase, format.ext)
            val ok = if (format == AudioExportFormat.MP3 && sourceFile.extension.equals("wav", ignoreCase = true)) {
                encodeWavToMp3(sourceFile, dest)
            } else {
                sourceFile.copyTo(dest, overwrite = false)
                dest.exists()
            }
            if (!ok) return ExportResult(false, "", error = "Failed to save ${format.label} file")
            MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf(format.mimeType), null)
            ExportResult(
                success = true,
                displayPath = "Internal Storage/Music/$subFolder/${dest.name}",
                uriString = Uri.fromFile(dest).toString(),
                fileSizeBytes = dest.length()
            )
        } catch (e: Exception) {
            ExportResult(false, "", error = e.localizedMessage ?: "Storage permission required")
        }
    }

    fun uniqueFile(dir: File, baseName: String, extension: String): File {
        var candidate = File(dir, "$baseName.$extension")
        var idx = 2
        while (candidate.exists()) {
            candidate = File(dir, "${baseName}_$idx.$extension")
            idx++
        }
        return candidate
    }

    /**
     * Copies or transcodes a recording file to a user-selected SAF destination URI.
     */
    fun exportToSafUri(
        context: Context,
        sourceFile: File,
        targetUri: Uri,
        format: AudioExportFormat
    ): ExportResult {
        if (!sourceFile.exists()) return ExportResult(false, "", error = "Source file not found")
        return try {
            val ok = context.contentResolver.openOutputStream(targetUri)?.use { out ->
                if (format == AudioExportFormat.MP3 && sourceFile.extension.equals("wav", ignoreCase = true)) {
                    encodeWavToMp3Stream(sourceFile, out)
                } else {
                    sourceFile.inputStream().use { inp -> inp.copyTo(out) }
                    true
                }
            } ?: false
            if (ok) {
                ExportResult(true, targetUri.lastPathSegment ?: "selected location", targetUri.toString())
            } else {
                ExportResult(false, "", error = "Unable to write ${format.label} file")
            }
        } catch (e: Exception) {
            ExportResult(false, "", error = e.localizedMessage ?: "Export error")
        }
    }

    /**
     * Builds an ACTION_SEND intent sharing the real audio file via FileProvider content URI.
     */
    fun buildShareAudioIntent(context: Context, audioFile: File, title: String, format: AudioExportFormat): Intent? {
        if (!audioFile.exists()) return null
        return try {
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, audioFile)
            Intent(Intent.ACTION_SEND).apply {
                type = format.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (_: Exception) {
            null
        }
    }
}
