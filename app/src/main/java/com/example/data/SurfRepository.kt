package com.example.data

import com.example.data.local.AlertLogEntity
import com.example.data.local.AlertRuleEntity
import com.example.data.local.AppSettingsEntity
import com.example.data.local.CustomCamEntity
import com.example.data.local.FavoriteSpotEntity
import com.example.data.local.ForecastCacheEntity
import com.example.data.local.ForecastSnapshotEntity
import com.example.data.local.SurfDao
import com.example.data.model.SpotForecast
import com.example.data.model.SurfSpot
import com.example.data.remote.OpenMeteoClient
import com.example.data.remote.RawOpenMeteoBundle
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.ConcurrentHashMap

private const val CACHE_TTL_MS = 20L * 60L * 1000L // 20 minutes per spot
private const val SETTING_WEBHOOK_URL = "webhook_url"

class SurfRepository(
    private val dao: SurfDao,
    private val openMeteo: OpenMeteoClient
) {
    private val memoryCache = ConcurrentHashMap<String, SpotForecast>()

    val favoriteSpotIds: Flow<List<String>> = dao.observeFavoriteSpotIds()
    val alertRules: Flow<List<AlertRuleEntity>> = dao.observeAlertRules()
    val alertLogs: Flow<List<AlertLogEntity>> = dao.observeAlertLogs()
    val unreadAlertCount: Flow<Int> = dao.observeUnreadAlertCount()
    val customCams: Flow<List<CustomCamEntity>> = dao.observeCustomCams()
    val webhookUrl: Flow<String?> = dao.observeSetting(SETTING_WEBHOOK_URL)

    suspend fun getForecast(spot: SurfSpot, forceRefresh: Boolean = false): SpotForecast {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            memoryCache[spot.id]?.let { cached ->
                if (now - cached.fetchedAtMs < CACHE_TTL_MS && cached.hourly.isNotEmpty()) {
                    return cached
                }
            }
            dao.getForecastCache(spot.id)?.let { dbCache ->
                if (now - dbCache.fetchedAtMs < CACHE_TTL_MS) {
                    val parsed = openMeteo.parseBundleToForecast(
                        spot = spot,
                        bundle = RawOpenMeteoBundle(
                            beachMarineJson = dbCache.beachMarineJson,
                            offshoreMarineJson = dbCache.offshoreMarineJson,
                            weatherJson = dbCache.weatherJson
                        ),
                        fetchedAtMs = dbCache.fetchedAtMs
                    )
                    if (parsed.hourly.isNotEmpty()) {
                        memoryCache[spot.id] = parsed
                        return parsed
                    }
                }
            }
        }

        val bundle = openMeteo.fetchRawBundle(spot)
        val forecast = openMeteo.parseBundleToForecast(spot, bundle, now)
        if (forecast.hourly.isNotEmpty()) {
            memoryCache[spot.id] = forecast
            dao.saveForecastCache(
                ForecastCacheEntity(
                    spotId = spot.id,
                    beachMarineJson = bundle.beachMarineJson,
                    offshoreMarineJson = bundle.offshoreMarineJson,
                    weatherJson = bundle.weatherJson,
                    fetchedAtMs = now
                )
            )
            return forecast
        }

        // If network failed completely, try serving stale Room cache if available
        dao.getForecastCache(spot.id)?.let { stale ->
            val parsed = openMeteo.parseBundleToForecast(
                spot = spot,
                bundle = RawOpenMeteoBundle(
                    beachMarineJson = stale.beachMarineJson,
                    offshoreMarineJson = stale.offshoreMarineJson,
                    weatherJson = stale.weatherJson
                ),
                fetchedAtMs = stale.fetchedAtMs
            )
            if (parsed.hourly.isNotEmpty()) {
                memoryCache[spot.id] = parsed
                return parsed
            }
        }

        throw IllegalStateException("לא הצלחנו לטעון נתונים מ-Open-Meteo כרגע. בדוק חיבור אינטרנט ונסה שוב.")
    }

    suspend fun toggleFavorite(spotId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.removeFavorite(spotId)
        } else {
            dao.addFavorite(FavoriteSpotEntity(spotId))
        }
    }

    suspend fun upsertAlertRule(rule: AlertRuleEntity) = dao.upsertAlertRule(rule)

    suspend fun deleteAlertRule(spotId: String) = dao.deleteAlertRule(spotId)

    suspend fun getEnabledAlertRules(): List<AlertRuleEntity> = dao.getEnabledAlertRules()

    suspend fun getSnapshot(spotId: String): ForecastSnapshotEntity? = dao.getSnapshot(spotId)

    suspend fun saveSnapshot(snapshot: ForecastSnapshotEntity) = dao.saveSnapshot(snapshot)

    suspend fun insertAlertLog(log: AlertLogEntity) = dao.insertAlertLog(log)

    suspend fun markAllAlertsRead() = dao.markAllAlertsRead()

    suspend fun clearAlertLogs() = dao.clearAlertLogs()

    suspend fun saveWebhookUrl(url: String) {
        dao.putSetting(AppSettingsEntity(SETTING_WEBHOOK_URL, url.trim()))
    }

    suspend fun getWebhookUrl(): String? = dao.getSetting(SETTING_WEBHOOK_URL)

    suspend fun addCustomCam(spotId: String, title: String, rawUrl: String): Result<CustomCamEntity> {
        val videoId = extractYouTubeVideoId(rawUrl)
            ?: return Result.failure(IllegalArgumentException("כתובת YouTube לא תקינה. הדבק קישור כמו youtube.com/watch?v=... או youtu.be/..."))
        val entity = CustomCamEntity(
            spotId = spotId,
            title = title.trim().ifEmpty { "מצלמה פתוחה (YouTube Live)" },
            youtubeVideoId = videoId,
            originalUrl = rawUrl.trim()
        )
        dao.insertCustomCam(entity)
        return Result.success(entity)
    }

    suspend fun deleteCustomCam(id: Long) = dao.deleteCustomCam(id)

    companion object {
        private val ytPatterns = listOf(
            Regex("(?:youtube\\.com/watch\\?.*v=)([A-Za-z0-9_-]{11})"),
            Regex("(?:youtu\\.be/)([A-Za-z0-9_-]{11})"),
            Regex("(?:youtube\\.com/live/)([A-Za-z0-9_-]{11})"),
            Regex("(?:youtube\\.com/embed/)([A-Za-z0-9_-]{11})"),
            Regex("^([A-Za-z0-9_-]{11})$")
        )

        fun extractYouTubeVideoId(input: String): String? {
            val trimmed = input.trim()
            for (pattern in ytPatterns) {
                val match = pattern.find(trimmed)
                if (match != null) return match.groupValues[1]
            }
            return null
        }
    }
}
