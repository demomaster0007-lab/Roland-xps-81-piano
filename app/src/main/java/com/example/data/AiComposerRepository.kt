package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiComposerRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class AiChordStep(
    val symbol: String,
    val roman: String,
    val beats: Int,
    val tip: String
)

data class AiMelodyNote(
    val noteName: String,
    val midi: Int,
    val durationBeats: Double
)

data class AiCompositionResult(
    val title: String,
    val keySignature: String,
    val style: String,
    val bpm: Int,
    val explanation: String,
    val chords: List<AiChordStep>,
    val melody: List<AiMelodyNote>
)

class AiComposerRepository {

    private val compositionSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short evocative title for the progression"),
            "keySignature" to Schema.string(description = "Musical key and scale, e.g., C Major or A Minor"),
            "style" to Schema.string(description = "Musical style or mood"),
            "bpm" to Schema.integer(description = "Recommended tempo in BPM (60-180)"),
            "explanation" to Schema.string(description = "One concise sentence on harmonic motion and voicing"),
            "chords" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "symbol" to Schema.string(description = "Standard chord symbol e.g. Cmaj7, Am7, Dm9, G7"),
                        "roman" to Schema.string(description = "Roman numeral degree e.g. Imaj7, vi7, ii7, V7"),
                        "beats" to Schema.integer(description = "Duration in beats (2 or 4)"),
                        "tip" to Schema.string(description = "Short playing tip")
                    )
                ),
                description = "4 to 8 sequential chords"
            ),
            "melody" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "noteName" to Schema.string(description = "Note with octave e.g. E5"),
                        "midi" to Schema.integer(description = "MIDI note number between 55 and 84"),
                        "durationBeats" to Schema.double(description = "Note length in beats e.g. 0.5 or 1.0")
                    )
                ),
                description = "6 to 12 singable melodic notes matching the progression"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = compositionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateIdea(
        mode: String,
        keyRoot: String,
        scaleName: String,
        styleMood: String,
        currentChord: String
    ): AiCompositionResult {
        val prompt = """
            You are a concert keyboardist and music theory arranger.
            Generate a $mode idea for a synthesizer player.
            Key: $keyRoot $scaleName
            Style / Mood: $styleMood
            Currently played chord context: ${if (currentChord == "--") "None" else currentChord}
            Return expressive, musically accurate chords and a playable right-hand melody phrase with MIDI numbers 58-84.
        """.trimIndent()

        val jsonText = runWithFallback { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI composer returned an empty response.")
        }

        val root = JSONObject(jsonText)
        val chordsArr = root.optJSONArray("chords")
        val chords = buildList {
            if (chordsArr != null) {
                for (i in 0 until chordsArr.length()) {
                    val c = chordsArr.getJSONObject(i)
                    add(
                        AiChordStep(
                            symbol = c.optString("symbol", "C"),
                            roman = c.optString("roman", "I"),
                            beats = c.optInt("beats", 4).coerceIn(1, 8),
                            tip = c.optString("tip", "")
                        )
                    )
                }
            }
        }
        val melodyArr = root.optJSONArray("melody")
        val melody = buildList {
            if (melodyArr != null) {
                for (i in 0 until melodyArr.length()) {
                    val m = melodyArr.getJSONObject(i)
                    add(
                        AiMelodyNote(
                            noteName = m.optString("noteName", "C5"),
                            midi = m.optInt("midi", 72).coerceIn(48, 96),
                            durationBeats = m.optDouble("durationBeats", 1.0).coerceIn(0.25, 4.0)
                        )
                    )
                }
            }
        }

        return AiCompositionResult(
            title = root.optString("title", "Studio Idea"),
            keySignature = root.optString("keySignature", "$keyRoot $scaleName"),
            style = root.optString("style", styleMood),
            bpm = root.optInt("bpm", 110).coerceIn(60, 180),
            explanation = root.optString("explanation", ""),
            chords = chords,
            melody = melody
        )
    }
}
