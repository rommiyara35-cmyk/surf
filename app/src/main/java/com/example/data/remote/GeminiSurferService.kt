package com.example.data.remote

import android.util.Log
import com.example.data.model.DailySummary
import com.example.data.model.HourlySurfPoint
import com.example.data.model.SurfSpot
import com.example.data.model.SurferSummary
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.roundToInt

private const val TAG = "GeminiSurferService"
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

class GeminiSurferService {

    private val summarySchema = Schema.obj(
        properties = mapOf(
            "bottomLine" to Schema.string(description = "בשורה התחתונה — משפט קצר, חד ובסלנג גולשים ישראלי"),
            "whenToGo" to Schema.string(description = "מתי להיכנס — טווח שעות מדויק והסבר קצר"),
            "windReport" to Schema.string(description = "מה עם הרוח — אופשור/צדית/אונשור, קשרים והשפעה על פני הגל"),
            "whereToPosition" to Schema.string(description = "איפה להתמקם — טיפ לוקאלי לפי זווית הסוואל, הצללה, פיקים וסגירות"),
            "gearToBring" to Schema.string(description = "מה לוקחים — המלצת חליפה וגלשן לפי טמפ׳ מים וגובה הגל"),
            "modelDebate" to Schema.string(description = "איפה המודלים מתווכחים — הסבר קצר על פער או הסכמה בין המודלים"),
            "bestWindowLabel" to Schema.string(description = "טווח חלון השיא בפורמט HH:00–HH:00")
        )
    )

    private val systemPrompt = content {
        text(
            """
            אתה גולש גלים ישראלי ותיק וחזאי ימי חד.
            כתוב דוח גלישה תמציתי, אותנטי ובסלנג גולשים ישראלי טבעי (כמו "סוואל שמן", "גלאסי", "מכבסה", "פוש", "קיר", "סגירות", "פיקים פתוחים", "אופשור", "צ׳ופים", "שווה לכוון שעון", "חליפת 3/2").
            הישאר מדויק לנתונים שתקבל בלבד, בלי להמציא מספרים, ובמשפטים קצרים וישירים (עד 2 משפטים לכל שדה).
            """.trimIndent()
        )
    }

    private fun createConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = summarySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = createConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = createConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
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
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateSurferSummary(
        spot: SurfSpot,
        day: DailySummary,
        selectedHour: HourlySurfPoint
    ): SurferSummary {
        val daylightSamples = day.hours
            .filter { it.hourOfDay in listOf(6, 9, 12, 15, 18) }
            .joinToString("\n") { h ->
                "- %02d:00 | %.1f★ | גל אפקטיבי %.2fמ׳ (%s) | פריוד %.1fש׳ | רוח %d קשר (%s) | אזהרת סערה: %s".format(
                    h.hourOfDay,
                    h.stars,
                    h.effectiveWaveHeightM,
                    h.bodyScale.labelHe,
                    h.wavePeakPeriodSec,
                    h.windSpeedKn.roundToInt(),
                    h.windType.labelHe,
                    if (h.isStormWarning) "כן" else "לא"
                )
            }

        val windowLabel = "%02d:00–%02d:00".format(day.bestWindowStartHour, day.bestWindowEndHour)
        val selectedHourLabel = "%02d:00".format(selectedHour.hourOfDay)

        val prompt = """
            חוף: ${spot.nameHe} (${spot.subNameHe})
            אזור: ${spot.region.labelHe} | סוג שבירה: ${spot.breakType.labelHe}
            כיוון חוף: ${spot.beachFacingDeg}° | אופשור: ${spot.offshoreDeg}° | הצללה: ${spot.shelteredFromDegRange ?: "אין"}
            טיפ מקומי: ${spot.localTipHe}
            יום: ${day.dayNameHe} (${day.dateShort}) | אמינות: ${day.confidence.labelHe}
            חלון שיא מחושב: $windowLabel (${day.bestWindowStars}★)
            שעה נבחרת ($selectedHourLabel):
            - דירוג: ${selectedHour.stars}★ | גל אפקטיבי: ${"%.2f".format(selectedHour.effectiveWaveHeightM)} מ׳ (סוואל פתוח ${"%.2f".format(selectedHour.offshoreSwellHeightM)} מ׳ מכיוון ${selectedHour.swellDirectionDeg.roundToInt()}°)
            - הצללה פעילה כרגע: ${if (selectedHour.isShelteredAngle) "כן (מקדם ${"%.2f".format(selectedHour.exposureFactor)})" else "לא"}
            - פריוד: ${"%.1f".format(selectedHour.wavePeriodSec)}s / שיא ${"%.1f".format(selectedHour.wavePeakPeriodSec)}s
            - רוח: ${selectedHour.windExplanationHe}
            - גאות/שפל: ${selectedHour.tidePhase.labelHe} | טמפ׳ ים: ${"%.1f".format(selectedHour.seaTempC)}°C | חליפה: ${selectedHour.wetsuitTagHe}
            - פער בין מודלים: גל ${selectedHour.spread.waveAgreementPct}% (${selectedHour.spread.waveMin?.let { "%.1f".format(it) } ?: "—"}–${selectedHour.spread.waveMax?.let { "%.1f".format(it) } ?: "—"} מ׳), רוח ${selectedHour.spread.windAgreementPct}% (${selectedHour.spread.windMin?.roundToInt() ?: "—"}–${selectedHour.spread.windMax?.roundToInt() ?: "—"} קשר). הערת מחלוקת: ${selectedHour.spread.disagreementNoteHe ?: "אין פער משמעותי"}
            
            סקירת היום:
            $daylightSamples
        """.trimIndent()

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }

        val json = JSONObject(jsonText)
        return SurferSummary(
            bottomLine = json.getString("bottomLine"),
            whenToGo = json.getString("whenToGo"),
            windReport = json.getString("windReport"),
            whereToPosition = json.getString("whereToPosition"),
            gearToBring = json.getString("gearToBring"),
            modelDebate = json.getString("modelDebate"),
            bestWindowLabel = json.optString(
                "bestWindowLabel",
                "%02d:00–%02d:00".format(day.bestWindowStartHour, day.bestWindowEndHour)
            ),
            isAiGenerated = true
        )
    }
}
