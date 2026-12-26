package com.example.data.remote

import android.util.Log
import com.example.data.model.MarineModelHour
import com.example.data.model.MarineModelId
import com.example.data.model.SpotForecast
import com.example.data.model.SurfSpot
import com.example.data.model.WeatherModelHour
import com.example.data.model.WeatherModelId
import com.example.domain.SurfScoringEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "OpenMeteoClient"

data class RawOpenMeteoBundle(
    val beachMarineJson: String,
    val offshoreMarineJson: String,
    val weatherJson: String
)

class OpenMeteoClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(22, TimeUnit.SECONDS)
        .build()

    private val marineVars = listOf(
        "wave_height",
        "wave_direction",
        "wave_period",
        "wave_peak_period",
        "swell_wave_height",
        "swell_wave_direction",
        "swell_wave_period",
        "secondary_swell_wave_height",
        "secondary_swell_wave_direction",
        "secondary_swell_wave_period",
        "wind_wave_height",
        "wind_wave_direction",
        "wind_wave_period",
        "sea_level_height_msl",
        "sea_surface_temperature"
    ).joinToString(",")

    private val weatherVars = listOf(
        "wind_speed_10m",
        "wind_direction_10m",
        "wind_gusts_10m",
        "precipitation",
        "temperature_2m",
        "weather_code"
    ).joinToString(",")

    private val marineModelList = MarineModelId.entries.joinToString(",") { it.apiKey }
    private val weatherModelList = WeatherModelId.entries.joinToString(",") { it.apiKey }

    suspend fun fetchRawBundle(spot: SurfSpot): RawOpenMeteoBundle = coroutineScope {
        val beachMarineDeferred = async(Dispatchers.IO) {
            fetchMarineJson(spot.lat, spot.lon)
        }
        val offshoreMarineDeferred = async(Dispatchers.IO) {
            fetchMarineJson(spot.offshoreLat, spot.offshoreLon)
        }
        val weatherDeferred = async(Dispatchers.IO) {
            fetchWeatherJson(spot.lat, spot.lon)
        }
        RawOpenMeteoBundle(
            beachMarineJson = beachMarineDeferred.await(),
            offshoreMarineJson = offshoreMarineDeferred.await(),
            weatherJson = weatherDeferred.await()
        )
    }

    fun parseBundleToForecast(
        spot: SurfSpot,
        bundle: RawOpenMeteoBundle,
        fetchedAtMs: Long
    ): SpotForecast {
        val beachJson = safeJsonObject(bundle.beachMarineJson)
        val offshoreJson = safeJsonObject(bundle.offshoreMarineJson)
        val weatherJson = safeJsonObject(bundle.weatherJson)

        val weatherHourly = weatherJson.optJSONObject("hourly")
        val beachHourly = beachJson.optJSONObject("hourly")
        val offshoreHourly = offshoreJson.optJSONObject("hourly")

        val weatherTimes = extractStringArray(weatherHourly?.optJSONArray("time"))
        val beachTimes = extractStringArray(beachHourly?.optJSONArray("time"))
        val offshoreTimes = extractStringArray(offshoreHourly?.optJSONArray("time"))

        // Use the longest time array (typically weather 16 days = 384 hours) as master timeline
        val masterTimes = when {
            weatherTimes.size >= beachTimes.size && weatherTimes.isNotEmpty() -> weatherTimes
            beachTimes.isNotEmpty() -> beachTimes
            else -> offshoreTimes
        }

        val beachTimeIndex = beachTimes.withIndex().associate { it.value to it.index }
        val offshoreTimeIndex = offshoreTimes.withIndex().associate { it.value to it.index }
        val weatherTimeIndex = weatherTimes.withIndex().associate { it.value to it.index }

        val beachMap = parseMarineModels(beachHourly, masterTimes, beachTimeIndex)
        val offshoreMap = parseMarineModels(offshoreHourly, masterTimes, offshoreTimeIndex)
        val weatherMap = parseWeatherModels(weatherHourly, masterTimes, weatherTimeIndex)

        return SurfScoringEngine.buildSpotForecast(
            spot = spot,
            times = masterTimes,
            beachMarineByModel = beachMap,
            offshoreMarineByModel = offshoreMap,
            weatherByModel = weatherMap,
            fetchedAtMs = fetchedAtMs
        )
    }

    private suspend fun fetchMarineJson(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
        val latStr = String.format(Locale.US, "%.4f", lat)
        val lonStr = String.format(Locale.US, "%.4f", lon)
        // Try 16 days first; Open-Meteo marine supports up to 8-16 days depending on model
        val primaryUrl = "https://marine-api.open-meteo.com/v1/marine" +
            "?latitude=$latStr&longitude=$lonStr" +
            "&hourly=$marineVars" +
            "&models=$marineModelList" +
            "&timezone=Asia%2FJerusalem" +
            "&forecast_days=16"

        val primary = executeGet(primaryUrl)
        if (primary != null && !primary.contains("\"error\":true")) {
            return@withContext primary
        }

        // Graceful fallback to 8 days if 16 days rejected by a marine model
        val fallback8Url = "https://marine-api.open-meteo.com/v1/marine" +
            "?latitude=$latStr&longitude=$lonStr" +
            "&hourly=$marineVars" +
            "&models=$marineModelList" +
            "&timezone=Asia%2FJerusalem" +
            "&forecast_days=8"
        val fallback8 = executeGet(fallback8Url)
        if (fallback8 != null && !fallback8.contains("\"error\":true")) {
            return@withContext fallback8
        }

        // Last-resort fallback: best_match only so UI still works
        val minimalUrl = "https://marine-api.open-meteo.com/v1/marine" +
            "?latitude=$latStr&longitude=$lonStr" +
            "&hourly=wave_height,wave_direction,wave_period,swell_wave_height,swell_wave_direction,swell_wave_period,wind_wave_height,sea_level_height_msl,sea_surface_temperature" +
            "&timezone=Asia%2FJerusalem" +
            "&forecast_days=8"
        executeGet(minimalUrl) ?: "{}"
    }

    private suspend fun fetchWeatherJson(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
        val latStr = String.format(Locale.US, "%.4f", lat)
        val lonStr = String.format(Locale.US, "%.4f", lon)
        val primaryUrl = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$latStr&longitude=$lonStr" +
            "&hourly=$weatherVars" +
            "&models=$weatherModelList" +
            "&wind_speed_unit=kn" +
            "&timezone=Asia%2FJerusalem" +
            "&forecast_days=16"

        val primary = executeGet(primaryUrl)
        if (primary != null && !primary.contains("\"error\":true")) {
            return@withContext primary
        }

        val fallbackUrl = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$latStr&longitude=$lonStr" +
            "&hourly=$weatherVars" +
            "&wind_speed_unit=kn" +
            "&timezone=Asia%2FJerusalem" +
            "&forecast_days=16"
        executeGet(fallbackUrl) ?: "{}"
    }

    private fun executeGet(url: String): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string()
                if (!resp.isSuccessful) {
                    Log.w(TAG, "HTTP ${resp.code} for $url: ${body?.take(200)}")
                    return null
                }
                body
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network error fetching $url", e)
            null
        }
    }

    private fun parseMarineModels(
        hourlyObj: JSONObject?,
        masterTimes: List<String>,
        sourceIndexByTime: Map<String, Int>
    ): Map<MarineModelId, List<MarineModelHour>> {
        if (hourlyObj == null || masterTimes.isEmpty()) {
            return MarineModelId.entries.associateWith { emptyList() }
        }
        return MarineModelId.entries.associateWith { model ->
            val suffix = "_${model.apiKey}"
            val waveH = getArray(hourlyObj, "wave_height", suffix, model == MarineModelId.BEST_MATCH)
            val waveD = getArray(hourlyObj, "wave_direction", suffix, model == MarineModelId.BEST_MATCH)
            val waveP = getArray(hourlyObj, "wave_period", suffix, model == MarineModelId.BEST_MATCH)
            val wavePeak = getArray(hourlyObj, "wave_peak_period", suffix, model == MarineModelId.BEST_MATCH)
            val swellH = getArray(hourlyObj, "swell_wave_height", suffix, model == MarineModelId.BEST_MATCH)
            val swellD = getArray(hourlyObj, "swell_wave_direction", suffix, model == MarineModelId.BEST_MATCH)
            val swellP = getArray(hourlyObj, "swell_wave_period", suffix, model == MarineModelId.BEST_MATCH)
            val secH = getArray(hourlyObj, "secondary_swell_wave_height", suffix, model == MarineModelId.BEST_MATCH)
            val secD = getArray(hourlyObj, "secondary_swell_wave_direction", suffix, model == MarineModelId.BEST_MATCH)
            val secP = getArray(hourlyObj, "secondary_swell_wave_period", suffix, model == MarineModelId.BEST_MATCH)
            val windWH = getArray(hourlyObj, "wind_wave_height", suffix, model == MarineModelId.BEST_MATCH)
            val windWD = getArray(hourlyObj, "wind_wave_direction", suffix, model == MarineModelId.BEST_MATCH)
            val windWP = getArray(hourlyObj, "wind_wave_period", suffix, model == MarineModelId.BEST_MATCH)
            val seaLvl = getArray(hourlyObj, "sea_level_height_msl", suffix, model == MarineModelId.BEST_MATCH)
            val seaTmp = getArray(hourlyObj, "sea_surface_temperature", suffix, model == MarineModelId.BEST_MATCH)

            masterTimes.map { time ->
                val srcIdx = sourceIndexByTime[time]
                if (srcIdx == null) {
                    MarineModelHour()
                } else {
                    MarineModelHour(
                        waveHeight = optDoubleOrNull(waveH, srcIdx),
                        waveDirection = optDoubleOrNull(waveD, srcIdx),
                        wavePeriod = optDoubleOrNull(waveP, srcIdx),
                        wavePeakPeriod = optDoubleOrNull(wavePeak, srcIdx),
                        swellWaveHeight = optDoubleOrNull(swellH, srcIdx),
                        swellWaveDirection = optDoubleOrNull(swellD, srcIdx),
                        swellWavePeriod = optDoubleOrNull(swellP, srcIdx),
                        secondarySwellHeight = optDoubleOrNull(secH, srcIdx),
                        secondarySwellDirection = optDoubleOrNull(secD, srcIdx),
                        secondarySwellPeriod = optDoubleOrNull(secP, srcIdx),
                        windWaveHeight = optDoubleOrNull(windWH, srcIdx),
                        windWaveDirection = optDoubleOrNull(windWD, srcIdx),
                        windWavePeriod = optDoubleOrNull(windWP, srcIdx),
                        seaLevelMsl = optDoubleOrNull(seaLvl, srcIdx),
                        seaSurfaceTemp = optDoubleOrNull(seaTmp, srcIdx)
                    )
                }
            }
        }
    }

    private fun parseWeatherModels(
        hourlyObj: JSONObject?,
        masterTimes: List<String>,
        sourceIndexByTime: Map<String, Int>
    ): Map<WeatherModelId, List<WeatherModelHour>> {
        if (hourlyObj == null || masterTimes.isEmpty()) {
            return WeatherModelId.entries.associateWith { emptyList() }
        }
        return WeatherModelId.entries.associateWith { model ->
            val suffix = "_${model.apiKey}"
            val wSpeed = getArray(hourlyObj, "wind_speed_10m", suffix, model == WeatherModelId.BEST_MATCH)
            val wDir = getArray(hourlyObj, "wind_direction_10m", suffix, model == WeatherModelId.BEST_MATCH)
            val wGust = getArray(hourlyObj, "wind_gusts_10m", suffix, model == WeatherModelId.BEST_MATCH)
            val precip = getArray(hourlyObj, "precipitation", suffix, model == WeatherModelId.BEST_MATCH)
            val temp = getArray(hourlyObj, "temperature_2m", suffix, model == WeatherModelId.BEST_MATCH)
            val wCode = getArray(hourlyObj, "weather_code", suffix, model == WeatherModelId.BEST_MATCH)

            masterTimes.map { time ->
                val srcIdx = sourceIndexByTime[time]
                if (srcIdx == null) {
                    WeatherModelHour()
                } else {
                    WeatherModelHour(
                        windSpeedKn = optDoubleOrNull(wSpeed, srcIdx),
                        windDirectionDeg = optDoubleOrNull(wDir, srcIdx),
                        windGustsKn = optDoubleOrNull(wGust, srcIdx),
                        precipitationMm = optDoubleOrNull(precip, srcIdx),
                        temperatureC = optDoubleOrNull(temp, srcIdx),
                        weatherCode = optIntOrNull(wCode, srcIdx)
                    )
                }
            }
        }
    }

    private fun getArray(obj: JSONObject, baseKey: String, suffix: String, allowUnsuffixedFallback: Boolean): JSONArray? {
        obj.optJSONArray("$baseKey$suffix")?.let { return it }
        return if (allowUnsuffixedFallback) obj.optJSONArray(baseKey) else null
    }

    private fun optDoubleOrNull(arr: JSONArray?, idx: Int): Double? {
        if (arr == null || idx < 0 || idx >= arr.length() || arr.isNull(idx)) return null
        val v = arr.optDouble(idx, Double.NaN)
        return if (v.isNaN() || v.isInfinite()) null else v
    }

    private fun optIntOrNull(arr: JSONArray?, idx: Int): Int? {
        if (arr == null || idx < 0 || idx >= arr.length() || arr.isNull(idx)) return null
        return arr.optInt(idx)
    }

    private fun extractStringArray(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return List(arr.length()) { arr.optString(it) }
    }

    private fun safeJsonObject(raw: String): JSONObject = try {
        JSONObject(raw)
    } catch (_: Exception) {
        JSONObject()
    }
}
