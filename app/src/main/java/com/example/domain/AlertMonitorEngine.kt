package com.example.domain

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.AlertLogEntity
import com.example.data.local.AlertRuleEntity
import com.example.data.local.ForecastSnapshotEntity
import com.example.data.model.SpotForecast
import com.example.data.model.WindQualityType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

private const val TAG = "AlertMonitorEngine"
private const val CHANNEL_ID = "gal_israel_surf_alerts"

class AlertMonitorEngine(private val context: Context) {

    private val webhookClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    init {
        ensureNotificationChannel()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "התראות חלון גלישה — גל-ישראל",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "התראות כשנפתח חלון גלישה, שינוי רוח פתאומי או אזהרת סערה"
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun evaluateSpotAgainstRule(
        forecast: SpotForecast,
        rule: AlertRuleEntity,
        previousSnapshot: ForecastSnapshotEntity?
    ): Pair<List<AlertLogEntity>, ForecastSnapshotEntity> {
        val nowCal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jerusalem"))
        val currentHourOfDay = nowCal.get(Calendar.HOUR_OF_DAY)

        val today = forecast.days.firstOrNull()
        val tomorrow = forecast.days.getOrNull(1)
        val currentHour = today?.hours?.firstOrNull { it.hourOfDay == currentHourOfDay }
            ?: today?.hours?.firstOrNull()

        val triggered = mutableListOf<AlertLogEntity>()

        // 1. Safety Downgrade (Thunderstorm / Storm warning)
        val hasStormNowOrSoon = listOfNotNull(today, tomorrow).any { d ->
            d.hours.any { it.isStormWarning && it.hourOfDay in rule.startHour..rule.endHour }
        }
        if (rule.suddenChangeAlert && hasStormNowOrSoon && previousSnapshot?.hasStormWarning != true) {
            triggered += AlertLogEntity(
                spotId = forecast.spot.id,
                spotName = forecast.spot.nameHe,
                alertType = "STORM_DOWNGRADE",
                title = "אזהרת סערה/ברקים ב${forecast.spot.nameHe} ⚡",
                message = "זוהו ברקים או משבים מסוכנים בחלון המנוטר — עדיף להישאר מחוץ למים."
            )
        }

        // 2. Right-Now Sudden Upgrade (+1★ jump or wind drops into glassy)
        if (rule.suddenChangeAlert && currentHour != null && previousSnapshot != null && !currentHour.isStormWarning) {
            val starsJump = currentHour.stars - previousSnapshot.currentHourStars
            val becameGlassy = currentHour.windType == WindQualityType.GLASSY &&
                previousSnapshot.currentHourWindType != WindQualityType.GLASSY.name &&
                currentHour.effectiveWaveHeightM >= rule.minWaveM
            if (starsJump >= 1.0 || becameGlassy) {
                triggered += AlertLogEntity(
                    spotId = forecast.spot.id,
                    spotName = forecast.spot.nameHe,
                    alertType = "SUDDEN_UPGRADE",
                    title = "המצב התחלף עכשיו ב${forecast.spot.nameHe}! 🤙",
                    message = "הרוח ירדה ל-${currentHour.windType.labelHe} — ${currentHour.stars}★ כרגע (${currentHour.bodyScale.labelHe})."
                )
            }
        }

        // 3. New Surf Window Opened (Today or Tomorrow matching custom thresholds)
        val candidateDays = listOfNotNull(today, tomorrow)
        var bestMatchingWindowStars = 0.0
        var bestMatchingLabel = ""
        for (d in candidateDays) {
            val matchingHours = d.hours.filter { h ->
                !h.isStormWarning &&
                    h.hourOfDay in rule.startHour..rule.endHour &&
                    h.stars >= rule.minStars &&
                    h.effectiveWaveHeightM in rule.minWaveM..rule.maxWaveM &&
                    h.windSpeedKn <= rule.maxWindKn &&
                    (!rule.glassyOrOffshoreOnly ||
                        h.windType == WindQualityType.GLASSY ||
                        h.windType == WindQualityType.OFFSHORE ||
                        h.windType == WindQualityType.CROSS_OFFSHORE)
            }
            if (matchingHours.isNotEmpty()) {
                val peak = matchingHours.maxBy { it.stars }
                val startH = matchingHours.minOf { it.hourOfDay }
                val endH = (matchingHours.maxOf { it.hourOfDay } + 1).coerceAtMost(23)
                val label = "${d.dayNameHe} %02d:00–%02d:00".format(startH, endH)
                if (peak.stars > bestMatchingWindowStars) {
                    bestMatchingWindowStars = peak.stars
                    bestMatchingLabel = label
                }
                val isNewOrBetter = previousSnapshot == null ||
                    previousSnapshot.bestWindowLabel != label ||
                    peak.stars >= previousSnapshot.bestWindowStars + 0.5
                if (isNewOrBetter && triggered.none { it.alertType == "NEW_WINDOW" }) {
                    triggered += AlertLogEntity(
                        spotId = forecast.spot.id,
                        spotName = forecast.spot.nameHe,
                        alertType = "NEW_WINDOW",
                        title = "נפתח חלון חדש ב${forecast.spot.nameHe}! 🔥",
                        message = "$label | ${peak.stars}★ | ${peak.bodyScale.labelHe} | ${peak.windType.labelHe}"
                    )
                }
            }
        }

        val newSnapshot = ForecastSnapshotEntity(
            spotId = forecast.spot.id,
            snapshotTimeMs = System.currentTimeMillis(),
            currentHourStars = currentHour?.stars ?: 1.0,
            currentHourWindKn = currentHour?.windSpeedKn ?: 0.0,
            currentHourWindType = currentHour?.windType?.name ?: WindQualityType.CROSS.name,
            bestWindowStars = bestMatchingWindowStars,
            bestWindowLabel = bestMatchingLabel,
            hasStormWarning = hasStormNowOrSoon
        )

        return triggered to newSnapshot
    }

    fun sendAndroidNotification(title: String, message: String, id: Int = (System.currentTimeMillis() % 100000).toInt()) {
        if (!hasNotificationPermission()) return
        try {
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Missing notification permission", e)
        }
    }

    suspend fun postWebhookIfConfigured(webhookUrl: String?, title: String, message: String): Boolean =
        withContext(Dispatchers.IO) {
            val trimmed = webhookUrl?.trim().orEmpty()
            if (!trimmed.startsWith("https://")) return@withContext false
            return@withContext try {
                val payload = JSONObject().apply {
                    put("content", "**$title**\n$message") // Discord-compatible
                    put("text", "$title — $message")       // Slack/Telegram/Zapier/Make-compatible
                    put("title", title)
                    put("message", message)
                    put("source", "Gal-Israel")
                }.toString()
                val req = Request.Builder()
                    .url(trimmed)
                    .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()
                webhookClient.newCall(req).execute().use { it.isSuccessful }
            } catch (e: Exception) {
                Log.w(TAG, "Webhook post failed", e)
                false
            }
        }
}
