package com.example.domain

import com.example.data.model.BodyScaleLevel
import com.example.data.model.BreakType
import com.example.data.model.DailySummary
import com.example.data.model.ForecastConfidence
import com.example.data.model.HourlySurfPoint
import com.example.data.model.MarineModelHour
import com.example.data.model.MarineModelId
import com.example.data.model.ModelSpread
import com.example.data.model.SessionVerdict
import com.example.data.model.SpotForecast
import com.example.data.model.SurfSpot
import com.example.data.model.SurferSummary
import com.example.data.model.TidePhase
import com.example.data.model.VerdictSeverity
import com.example.data.model.WeatherModelHour
import com.example.data.model.WeatherModelId
import com.example.data.model.WindQualityType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object SurfScoringEngine {

    private val stormWeatherCodes = setOf(95, 96, 99)

    fun angularDiffDeg(a: Double, b: Double): Double {
        val diff = abs(((a - b) % 360.0 + 540.0) % 360.0 - 180.0)
        return diff
    }

    fun isAngleInRange(angle: Double, range: IntRange): Boolean {
        val norm = ((angle % 360.0) + 360.0) % 360.0
        val start = ((range.first % 360) + 360) % 360
        val end = ((range.last % 360) + 360) % 360
        return if (start <= end) {
            norm >= start && norm <= end
        } else {
            norm >= start || norm <= end
        }
    }

    fun degreesToHebrewDirection(deg: Double): String {
        val norm = ((deg % 360.0) + 360.0) % 360.0
        return when {
            norm >= 337.5 || norm < 22.5 -> "צפונית"
            norm < 67.5 -> "צפונית-מזרחית"
            norm < 112.5 -> "מזרחית"
            norm < 157.5 -> "דרומית-מזרחית"
            norm < 202.5 -> "דרומית"
            norm < 247.5 -> "דרומית-מערבית"
            norm < 292.5 -> "מערבית"
            else -> "צפונית-מערבית"
        }
    }

    fun degreesToShortCompass(deg: Double): String {
        val norm = ((deg % 360.0) + 360.0) % 360.0
        return when {
            norm >= 337.5 || norm < 22.5 -> "N"
            norm < 67.5 -> "NE"
            norm < 112.5 -> "E"
            norm < 157.5 -> "SE"
            norm < 202.5 -> "S"
            norm < 247.5 -> "SW"
            norm < 292.5 -> "W"
            else -> "NW"
        }
    }

    fun weatherCodeToHebrew(code: Int?): String = when (code) {
        null -> "—"
        0 -> "בהיר"
        1, 2 -> "מעונן חלקית"
        3 -> "מעונן"
        45, 48 -> "ערפל"
        51, 53, 55 -> "טפטוף"
        61, 63, 65 -> "גשם"
        71, 73, 75 -> "שלג"
        80, 81, 82 -> "ממטרים"
        95 -> "סופת רעמים"
        96, 99 -> "ברקים וברד"
        else -> "משתנה ($code)"
    }

    fun median(values: List<Double>): Double? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2.0
    }

    fun bodyScaleForHeight(effectiveWaveM: Double): BodyScaleLevel = when {
        effectiveWaveM < 0.25 -> BodyScaleLevel.FLAT
        effectiveWaveM < 0.45 -> BodyScaleLevel.ANKLE
        effectiveWaveM < 0.65 -> BodyScaleLevel.KNEE
        effectiveWaveM < 0.95 -> BodyScaleLevel.WAIST
        effectiveWaveM < 1.25 -> BodyScaleLevel.CHEST
        effectiveWaveM < 1.55 -> BodyScaleLevel.SHOULDER
        effectiveWaveM < 1.95 -> BodyScaleLevel.HEAD
        else -> BodyScaleLevel.OVERHEAD
    }

    fun wetsuitForSeaTemp(tempC: Double): String = when {
        tempC >= 24.0 -> "לייקרה / בורד שורט"
        tempC >= 20.0 -> "טופ / ספרינג או 3/2 דקה"
        tempC >= 17.0 -> "חליפת 3/2 מלאה"
        else -> "חליפת 4/3 + כובע/בוטיז"
    }

    fun buildSpotForecast(
        spot: SurfSpot,
        times: List<String>,
        beachMarineByModel: Map<MarineModelId, List<MarineModelHour>>,
        offshoreMarineByModel: Map<MarineModelId, List<MarineModelHour>>,
        weatherByModel: Map<WeatherModelId, List<WeatherModelHour>>,
        fetchedAtMs: Long = System.currentTimeMillis()
    ): SpotForecast {
        val availableMarine = beachMarineByModel.filterValues { list ->
            list.any { it.waveHeight != null }
        }.keys
        val availableWeather = weatherByModel.filterValues { list ->
            list.any { it.windSpeedKn != null }
        }.keys

        // Precompute sea level min/max per day for accurate tide phase tagging
        val daySeaLevels = mutableMapOf<String, MutableList<Double>>()
        times.forEachIndexed { idx, iso ->
            val dateKey = iso.take(10)
            val seaVals = beachMarineByModel.values.mapNotNull { it.getOrNull(idx)?.seaLevelMsl }
            median(seaVals)?.let { daySeaLevels.getOrPut(dateKey) { mutableListOf() }.add(it) }
        }

        val firstDate = times.firstOrNull()?.take(10) ?: ""
        val dateToIndex = linkedMapOf<String, Int>()
        times.forEach { iso ->
            val d = iso.take(10)
            if (d !in dateToIndex) dateToIndex[d] = dateToIndex.size
        }

        val hourlyPoints = times.mapIndexed { idx, iso ->
            val dateKey = iso.take(10)
            val dayIdx = dateToIndex[dateKey] ?: 0
            val hourOfDay = iso.substringAfter("T", "00:00").take(2).toIntOrNull() ?: (idx % 24)

            val marineAtHour = MarineModelId.entries.associateWith { model ->
                beachMarineByModel[model]?.getOrNull(idx) ?: MarineModelHour()
            }
            val offshoreAtHour = MarineModelId.entries.associateWith { model ->
                offshoreMarineByModel[model]?.getOrNull(idx) ?: MarineModelHour()
            }
            val weatherAtHour = WeatherModelId.entries.associateWith { model ->
                weatherByModel[model]?.getOrNull(idx) ?: WeatherModelHour()
            }

            // Consensus across non-best_match models first, falling back to best_match
            val nonBestMarine = marineAtHour.filterKeys { it != MarineModelId.BEST_MATCH }.values
            val nonBestOffshore = offshoreAtHour.filterKeys { it != MarineModelId.BEST_MATCH }.values
            val nonBestWeather = weatherAtHour.filterKeys { it != WeatherModelId.BEST_MATCH }.values

            val waveHeights = nonBestMarine.mapNotNull { it.waveHeight }.ifEmpty {
                listOfNotNull(marineAtHour[MarineModelId.BEST_MATCH]?.waveHeight)
            }
            val offshoreWaveHeights = nonBestOffshore.mapNotNull { it.waveHeight }.ifEmpty {
                listOfNotNull(offshoreAtHour[MarineModelId.BEST_MATCH]?.waveHeight)
            }
            val swellHeights = nonBestOffshore.mapNotNull { it.swellWaveHeight }.ifEmpty {
                nonBestMarine.mapNotNull { it.swellWaveHeight }
            }.ifEmpty {
                listOfNotNull(offshoreAtHour[MarineModelId.BEST_MATCH]?.swellWaveHeight ?: marineAtHour[MarineModelId.BEST_MATCH]?.swellWaveHeight)
            }
            val swellDirs = nonBestOffshore.mapNotNull { it.swellWaveDirection ?: it.waveDirection }.ifEmpty {
                nonBestMarine.mapNotNull { it.swellWaveDirection ?: it.waveDirection }
            }.ifEmpty {
                listOfNotNull(offshoreAtHour[MarineModelId.BEST_MATCH]?.swellWaveDirection ?: marineAtHour[MarineModelId.BEST_MATCH]?.waveDirection)
            }
            val wavePeriods = nonBestOffshore.mapNotNull { it.swellWavePeriod ?: it.wavePeriod }.ifEmpty {
                nonBestMarine.mapNotNull { it.swellWavePeriod ?: it.wavePeriod }
            }.ifEmpty {
                listOfNotNull(marineAtHour[MarineModelId.BEST_MATCH]?.wavePeriod)
            }
            val peakPeriods = nonBestOffshore.mapNotNull { it.wavePeakPeriod }.ifEmpty {
                nonBestMarine.mapNotNull { it.wavePeakPeriod }
            }.ifEmpty {
                listOfNotNull(marineAtHour[MarineModelId.BEST_MATCH]?.wavePeakPeriod)
            }
            val secSwellHeights = nonBestOffshore.mapNotNull { it.secondarySwellHeight }.ifEmpty {
                nonBestMarine.mapNotNull { it.secondarySwellHeight }
            }
            val secSwellDirs = nonBestOffshore.mapNotNull { it.secondarySwellDirection }.ifEmpty {
                nonBestMarine.mapNotNull { it.secondarySwellDirection }
            }
            val windWaveHeights = nonBestMarine.mapNotNull { it.windWaveHeight }.ifEmpty {
                listOfNotNull(marineAtHour[MarineModelId.BEST_MATCH]?.windWaveHeight)
            }
            val seaLevels = nonBestMarine.mapNotNull { it.seaLevelMsl }.ifEmpty {
                listOfNotNull(marineAtHour[MarineModelId.BEST_MATCH]?.seaLevelMsl)
            }
            val seaTemps = nonBestMarine.mapNotNull { it.seaSurfaceTemp }.ifEmpty {
                listOfNotNull(marineAtHour[MarineModelId.BEST_MATCH]?.seaSurfaceTemp)
            }

            val windSpeeds = nonBestWeather.mapNotNull { it.windSpeedKn }.ifEmpty {
                listOfNotNull(weatherAtHour[WeatherModelId.BEST_MATCH]?.windSpeedKn)
            }
            val windGustsList = nonBestWeather.mapNotNull { it.windGustsKn }.ifEmpty {
                listOfNotNull(weatherAtHour[WeatherModelId.BEST_MATCH]?.windGustsKn)
            }
            val windDirs = nonBestWeather.mapNotNull { it.windDirectionDeg }.ifEmpty {
                listOfNotNull(weatherAtHour[WeatherModelId.BEST_MATCH]?.windDirectionDeg)
            }
            val precips = nonBestWeather.mapNotNull { it.precipitationMm }.ifEmpty {
                listOfNotNull(weatherAtHour[WeatherModelId.BEST_MATCH]?.precipitationMm)
            }
            val airTemps = nonBestWeather.mapNotNull { it.temperatureC }.ifEmpty {
                listOfNotNull(weatherAtHour[WeatherModelId.BEST_MATCH]?.temperatureC)
            }
            val wCodes = nonBestWeather.mapNotNull { it.weatherCode }.ifEmpty {
                listOfNotNull(weatherAtHour[WeatherModelId.BEST_MATCH]?.weatherCode)
            }

            val beachWaveRaw = median(waveHeights) ?: 0.0
            val offshoreWaveRaw = median(offshoreWaveHeights) ?: beachWaveRaw
            val swellHeight = median(swellHeights) ?: offshoreWaveRaw
            val swellDir = circularMeanDeg(swellDirs) ?: spot.beachFacingDeg.toDouble()
            val period = median(wavePeriods) ?: 5.0
            val peakPeriod = median(peakPeriods) ?: period
            val secSwellH = median(secSwellHeights)
            val secSwellDir = circularMeanDeg(secSwellDirs)
            val windWaveH = median(windWaveHeights) ?: (beachWaveRaw * 0.45)
            val seaLevel = median(seaLevels) ?: 0.0
            val seaTemp = median(seaTemps) ?: 19.5

            val windKn = median(windSpeeds) ?: 5.0
            val gustKn = median(windGustsList) ?: (windKn * 1.3)
            val windDir = circularMeanDeg(windDirs) ?: spot.offshoreDeg.toDouble()
            val precip = median(precips) ?: 0.0
            val airTemp = median(airTemps) ?: 18.0
            val weatherCode = wCodes.firstOrNull { it in stormWeatherCodes }
                ?: wCodes.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
                ?: 0

            // 1. Exposure / Shielding factor (bay/headland attenuation e.g., Rosh HaCarmel at Kiryat Haim)
            val isSheltered = spot.shelteredFromDegRange?.let { isAngleInRange(swellDir, it) } == true
            val faceDiff = angularDiffDeg(swellDir, spot.beachFacingDeg.toDouble())
            val cosFactor = cos(Math.toRadians(min(faceDiff, 85.0))).coerceIn(0.28, 1.0)
            val inBestWindow = isAngleInRange(swellDir, spot.bestSwellDegRange)

            var exposure = (0.55 + 0.45 * cosFactor)
            if (inBestWindow) exposure = min(1.06, exposure + 0.08)
            if (isSheltered) {
                exposure *= spot.shelterAttenuation
            }
            exposure = exposure.coerceIn(0.24, 1.08)

            // Blend offshore swell with beach point & apply exposure
            val blendedBaseWave = (offshoreWaveRaw * 0.62 + beachWaveRaw * 0.38)
            val periodShoalingBoost = when {
                peakPeriod >= 9.0 -> 1.12
                peakPeriod >= 7.5 -> 1.05
                peakPeriod < 5.0 -> 0.88
                else -> 1.0
            }
            val effectiveWaveM = (blendedBaseWave * exposure * periodShoalingBoost).coerceIn(0.05, 5.5)

            // Tide phase calculation for the day
            val dayTides = daySeaLevels[dateKey].orEmpty()
            val tidePhase = if (dayTides.size >= 3) {
                val minT = dayTides.min()
                val maxT = dayTides.max()
                val range = (maxT - minT).coerceAtLeast(0.05)
                val rel = (seaLevel - minT) / range
                when {
                    rel < 0.33 -> TidePhase.LOW
                    rel > 0.67 -> TidePhase.HIGH
                    else -> TidePhase.MID
                }
            } else {
                TidePhase.MID
            }

            // 2. Wind classification & 1-line Hebrew explanation
            val windVsOffshoreDiff = angularDiffDeg(windDir, spot.offshoreDeg.toDouble())
            val windVsOnshoreDiff = angularDiffDeg(windDir, spot.beachFacingDeg.toDouble())
            val isStorm = weatherCode in stormWeatherCodes || (gustKn > 28.0 && effectiveWaveM >= 1.5)

            val windType = when {
                isStorm -> WindQualityType.STORM
                windKn <= 4.2 -> WindQualityType.GLASSY
                windVsOffshoreDiff <= 42.0 && windKn <= 15.0 -> WindQualityType.OFFSHORE
                windVsOffshoreDiff <= 68.0 && windKn <= 13.0 -> WindQualityType.CROSS_OFFSHORE
                windVsOnshoreDiff <= 55.0 && (windKn >= 12.0 || gustKn >= 20.0) -> WindQualityType.ONSHORE_CHOP
                windVsOnshoreDiff <= 65.0 -> WindQualityType.LIGHT_ONSHORE
                windKn >= 14.0 || gustKn >= 22.0 -> WindQualityType.ONSHORE_CHOP
                else -> WindQualityType.CROSS
            }

            val dirHe = degreesToHebrewDirection(windDir)
            val windExpHe = buildWindExplanation(
                windType = windType,
                dirHe = dirHe,
                windKn = windKn,
                gustKn = gustKn,
                isStorm = isStorm,
                weatherCode = weatherCode
            )

            // 3. Star Rating Engine (1.0 - 5.0 in 0.5 increments)
            var score = when {
                effectiveWaveM < 0.25 -> 1.0
                effectiveWaveM < 0.42 -> 1.9
                effectiveWaveM < 0.65 -> 2.8
                effectiveWaveM < 1.05 -> 3.6
                effectiveWaveM < 1.65 -> 4.2
                effectiveWaveM < 2.25 -> 3.8
                else -> 3.1
            }

            // Swell quality: clean swell vs wind-chop + period
            val cleanRatio = if (effectiveWaveM > 0.2) {
                (swellHeight / (swellHeight + windWaveH + 0.05)).coerceIn(0.0, 1.0)
            } else 0.5

            score += when {
                peakPeriod >= 8.5 -> 0.55
                peakPeriod >= 7.0 -> 0.30
                peakPeriod >= 5.8 -> 0.05
                else -> -0.55 // choppy wind-swell < 5.5s
            }
            if (cleanRatio >= 0.65 && effectiveWaveM >= 0.45) score += 0.25
            else if (cleanRatio < 0.38 && effectiveWaveM >= 0.45) score -= 0.35

            // Secondary cross-swell can break up closeouts into open peaks
            val hasCrossSwellBonus = secSwellH != null && secSwellH >= 0.25 && secSwellDir != null &&
                angularDiffDeg(swellDir, secSwellDir) in 20.0..85.0
            if (hasCrossSwellBonus && effectiveWaveM >= 0.5) {
                score += 0.20
            }

            // Closeout risk on pure beach breaks during low tide + long period
            var closeoutNote: String? = null
            if (spot.breakType == BreakType.BEACH_BREAK && tidePhase == TidePhase.LOW && peakPeriod >= 8.0 && effectiveWaveM >= 0.9 && !hasCrossSwellBonus) {
                score -= 0.35
                closeoutNote = "שפל + פריוד ארוך בחוף חולי — סיכון לסגירות, חפש פיקים פתוחים ליד שרטון."
            } else if (hasCrossSwellBonus && effectiveWaveM >= 0.5) {
                closeoutNote = "סוואל משני בזווית שוברת סגירות — פיקים פתוחים יותר!"
            }

            // Wind quality bonus/penalty (only meaningful when there's surfable wave)
            if (effectiveWaveM >= 0.35) {
                score += when (windType) {
                    WindQualityType.GLASSY -> 0.85
                    WindQualityType.OFFSHORE -> if (windKn <= 12.0) 0.95 else 0.45
                    WindQualityType.CROSS_OFFSHORE -> 0.45
                    WindQualityType.CROSS -> -0.25
                    WindQualityType.LIGHT_ONSHORE -> -0.50
                    WindQualityType.ONSHORE_CHOP -> -1.35
                    WindQualityType.STORM -> -3.5
                }
            }

            // Safety override
            val safetyBadge = when {
                weatherCode in stormWeatherCodes -> "ברקים / סערה – לא להיכנס ⚡"
                gustKn > 28.0 && effectiveWaveM >= 1.5 -> "משבים מעל 28 קשר וים סוער – לא להיכנס ⚡"
                else -> null
            }

            val finalStars = if (isStorm) {
                1.0
            } else {
                val clamped = score.coerceIn(1.0, 5.0)
                (clamped * 2.0).roundToInt() / 2.0
            }

            // Model spread & agreement %
            val spread = computeModelSpread(
                waveValues = waveHeights,
                windValues = windSpeeds,
                weatherAtHour = weatherAtHour,
                spot = spot
            )

            val bodyScale = bodyScaleForHeight(effectiveWaveM)
            val verdict = buildVerdict(
                stars = finalStars,
                effectiveWaveM = effectiveWaveM,
                windType = windType,
                isStorm = isStorm,
                bodyScale = bodyScale
            )

            HourlySurfPoint(
                isoTime = iso,
                dateKey = dateKey,
                hourOfDay = hourOfDay,
                dayIndex = dayIdx,
                stars = finalStars,
                effectiveWaveHeightM = effectiveWaveM,
                offshoreSwellHeightM = offshoreWaveRaw,
                swellDirectionDeg = swellDir,
                wavePeriodSec = period,
                wavePeakPeriodSec = peakPeriod,
                secondarySwellHeightM = secSwellH,
                secondarySwellDirectionDeg = secSwellDir,
                windWaveHeightM = windWaveH,
                exposureFactor = exposure,
                isShelteredAngle = isSheltered,
                windSpeedKn = windKn,
                windGustsKn = gustKn,
                windDirectionDeg = windDir,
                windType = windType,
                windExplanationHe = windExpHe,
                seaLevelMsl = seaLevel,
                tidePhase = tidePhase,
                seaTempC = seaTemp,
                airTempC = airTemp,
                precipitationMm = precip,
                weatherCode = weatherCode,
                isStormWarning = isStorm,
                safetyBadgeHe = safetyBadge,
                bodyScale = bodyScale,
                wetsuitTagHe = wetsuitForSeaTemp(seaTemp),
                closeoutRiskHe = closeoutNote,
                verdict = verdict,
                spread = spread,
                marineModels = marineAtHour,
                offshoreModels = offshoreAtHour,
                weatherModels = weatherAtHour
            )
        }

        val days = hourlyPoints.groupBy { it.dayIndex }.toSortedMap().map { (dayIdx, hours) ->
            val dateKey = hours.first().dateKey
            val (dayNameHe, dateShort) = formatHebrewDate(dateKey, dayIdx)
            val daylightHours = hours.filter { it.hourOfDay in 5..19 }.ifEmpty { hours }
            val bestWindow = findBestWindow(daylightHours)
            DailySummary(
                dayIndex = dayIdx,
                dateKey = dateKey,
                dayNameHe = dayNameHe,
                dateShort = dateShort,
                peakStars = daylightHours.maxOf { it.stars },
                minWaveM = daylightHours.minOf { it.effectiveWaveHeightM },
                maxWaveM = daylightHours.maxOf { it.effectiveWaveHeightM },
                avgWindKn = daylightHours.map { it.windSpeedKn }.average(),
                bestWindowStartHour = bestWindow.first,
                bestWindowEndHour = bestWindow.second,
                bestWindowStars = bestWindow.third,
                confidence = if (dayIdx < 7) ForecastConfidence.HIGH else ForecastConfidence.TREND,
                hasStormWarning = hours.any { it.isStormWarning },
                hours = hours
            )
        }

        return SpotForecast(
            spot = spot,
            fetchedAtMs = fetchedAtMs,
            hourly = hourlyPoints,
            days = days,
            availableMarineModels = availableMarine,
            availableWeatherModels = availableWeather
        )
    }

    private fun buildWindExplanation(
        windType: WindQualityType,
        dirHe: String,
        windKn: Double,
        gustKn: Double,
        isStorm: Boolean,
        weatherCode: Int
    ): String {
        val kn = windKn.roundToInt()
        val gst = gustKn.roundToInt()
        val gustSuffix = if (gst - kn >= 5) " (משבים $gst)" else ""
        return when {
            isStorm && weatherCode in stormWeatherCodes ->
                "סופת ברקים עם $dirHe $kn קשר$gustSuffix — סכנה, לא נכנסים!"
            isStorm ->
                "סערה $dirHe $kn קשר$gustSuffix — ים מסוכן ולא גליש."
            windType == WindQualityType.GLASSY ->
                "שמן/גלאסי — $dirHe קלה ${kn} קשר, פנים נקיים לגמרי."
            windType == WindQualityType.OFFSHORE ->
                "אופשור נקי — $dirHe $kn קשר$gustSuffix, מחזיקה קירות פתוחים."
            windType == WindQualityType.CROSS_OFFSHORE ->
                "צדית-אופשור — $dirHe $kn קשר$gustSuffix, ים מסודר וכיפי."
            windType == WindQualityType.CROSS ->
                "רוח צדית — $dirHe $kn קשר$gustSuffix, קצת זרם אבל גליש."
            windType == WindQualityType.LIGHT_ONSHORE ->
                "אונשור קל — $dirHe $kn קשר$gustSuffix, קצת קמטים על הפנים."
            else ->
                "מכבסה / צ׳ופים — $dirHe $kn קשר$gustSuffix, הרוח הורסת."
        }
    }

    private fun buildVerdict(
        stars: Double,
        effectiveWaveM: Double,
        windType: WindQualityType,
        isStorm: Boolean,
        bodyScale: BodyScaleLevel
    ): SessionVerdict = when {
        isStorm -> SessionVerdict(
            stampHe = "סכנת ברקים – בחוץ ⚡",
            subtitleHe = "עדיף לשמור על עצמך היום, הים מסוכן",
            severity = VerdictSeverity.DANGER
        )
        effectiveWaveM < 0.30 -> SessionVerdict(
            stampHe = "ים פלטה – קח SUP 🪵",
            subtitleHe = "אין כרגע פוש לגלשן קצר, תתאמן על חתירה",
            severity = VerdictSeverity.FLAT
        )
        stars >= 4.0 -> SessionVerdict(
            stampHe = "שווה לכוון שעון 🔥",
            subtitleHe = "גל ${bodyScale.labelHe} עם ${windType.labelHe} — חלון זהב!",
            severity = VerdictSeverity.EPIC
        )
        stars >= 3.0 -> SessionVerdict(
            stampHe = "סשן קליל וכיף 🤙",
            subtitleHe = "גל ${bodyScale.labelHe}, אחלה מים לקפוץ לסשן טוב",
            severity = VerdictSeverity.SOLID
        )
        else -> SessionVerdict(
            stampHe = "מכבסה – תביא קפה ☕",
            subtitleHe = "צ׳ופי ולא מסודר כרגע, חכה שהרוח תירגע",
            severity = VerdictSeverity.MEH
        )
    }

    private fun computeModelSpread(
        waveValues: List<Double>,
        windValues: List<Double>,
        weatherAtHour: Map<WeatherModelId, WeatherModelHour>,
        spot: SurfSpot
    ): ModelSpread {
        val wMin = waveValues.minOrNull()
        val wMax = waveValues.maxOrNull()
        val wMed = median(waveValues)
        val waveSpread = if (wMin != null && wMax != null) wMax - wMin else 0.0
        val waveAgreement = when {
            waveValues.isEmpty() -> 0
            waveValues.size == 1 -> 65
            else -> (100.0 - (waveSpread / max(0.35, wMed ?: 0.5)) * 65.0).roundToInt().coerceIn(30, 100)
        }

        val wiMin = windValues.minOrNull()
        val wiMax = windValues.maxOrNull()
        val wiMed = median(windValues)
        val windSpread = if (wiMin != null && wiMax != null) wiMax - wiMin else 0.0
        val windAgreement = when {
            windValues.isEmpty() -> 0
            windValues.size == 1 -> 65
            else -> (100.0 - (windSpread / max(5.0, wiMed ?: 6.0)) * 55.0).roundToInt().coerceIn(25, 100)
        }

        // Detect coastal high-res (ICON/ARPEGE) offshore vs global (GFS/ECMWF) onshore split
        val highResDirs = listOfNotNull(
            weatherAtHour[WeatherModelId.ICON]?.windDirectionDeg,
            weatherAtHour[WeatherModelId.ARPEGE]?.windDirectionDeg
        )
        val globalDirs = listOfNotNull(
            weatherAtHour[WeatherModelId.GFS]?.windDirectionDeg,
            weatherAtHour[WeatherModelId.ECMWF_IFS]?.windDirectionDeg
        )

        val note = when {
            waveValues.isEmpty() ->
                "טווח רחוק: מודלי הים עדיין לא מכסים את השעה הזו (מגמת רוח ומזג אוויר בלבד)."
            highResDirs.isNotEmpty() && globalDirs.isNotEmpty() &&
                highResDirs.all { angularDiffDeg(it, spot.offshoreDeg.toDouble()) < 55 } &&
                globalDirs.any { angularDiffDeg(it, spot.beachFacingDeg.toDouble()) < 65 } ->
                "מחלוקת רוח: מודלים חופיים (ICON/ARPEGE) רואים אופשור בוקר קל, בעוד GFS/ECMWF משאירים אונשור."
            waveSpread >= 0.45 ->
                "פער גובה גל בין המודלים (${String.format(Locale.US, "%.1f", wMin)}–${String.format(Locale.US, "%.1f", wMax)} מ׳) — כדאי להציץ במצלמה לפני יציאה."
            windSpread >= 6.0 ->
                "פער מהירות רוח בין המודלים (${wiMin?.roundToInt()}–${wiMax?.roundToInt()} קשר) — שווה לעקוב."
            else -> null
        }

        return ModelSpread(
            waveMin = wMin,
            waveMax = wMax,
            waveMedian = wMed,
            waveAgreementPct = waveAgreement,
            windMin = wiMin,
            windMax = wiMax,
            windMedian = wiMed,
            windAgreementPct = windAgreement,
            disagreementNoteHe = note
        )
    }

    private fun findBestWindow(hours: List<HourlySurfPoint>): Triple<Int, Int, Double> {
        if (hours.isEmpty()) return Triple(6, 9, 1.0)
        var bestAvg = -1.0
        var bestStart = hours.first().hourOfDay
        var bestEnd = hours.first().hourOfDay + 2
        var bestPeak = hours.first().stars

        for (i in hours.indices) {
            val window = hours.subList(i, min(i + 3, hours.size))
            val avg = window.map { it.stars }.average()
            if (avg > bestAvg) {
                bestAvg = avg
                bestStart = window.first().hourOfDay
                bestEnd = min(23, window.last().hourOfDay + 1)
                bestPeak = window.maxOf { it.stars }
            }
        }
        return Triple(bestStart, bestEnd, bestPeak)
    }

    private fun circularMeanDeg(angles: List<Double>): Double? {
        if (angles.isEmpty()) return null
        var sinSum = 0.0
        var cosSum = 0.0
        for (a in angles) {
            val rad = Math.toRadians(a)
            sinSum += kotlin.math.sin(rad)
            cosSum += kotlin.math.cos(rad)
        }
        val mean = Math.toDegrees(kotlin.math.atan2(sinSum, cosSum))
        return (mean + 360.0) % 360.0
    }

    private fun formatHebrewDate(dateKey: String, dayIdx: Int): Pair<String, String> {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Asia/Jerusalem")
            }
            val date = sdf.parse(dateKey)
            val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jerusalem"))
            if (date != null) cal.time = date
            val dayOfWeek = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> "ראשון"
                Calendar.MONDAY -> "שני"
                Calendar.TUESDAY -> "שלישי"
                Calendar.WEDNESDAY -> "רביעי"
                Calendar.THURSDAY -> "חמישי"
                Calendar.FRIDAY -> "שישי"
                Calendar.SATURDAY -> "שבת"
                else -> ""
            }
            val shortDate = "${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH) + 1}"
            val label = when (dayIdx) {
                0 -> "היום"
                1 -> "מחר"
                else -> "יום $dayOfWeek"
            }
            label to shortDate
        } catch (_: Exception) {
            "יום ${dayIdx + 1}" to dateKey.takeLast(5)
        }
    }

    /**
     * Deterministic Hebrew surfer breakdown used as a transparent local analysis
     * alongside/fallback to Gemini AI.
     */
    fun buildDeterministicSummary(
        spot: SurfSpot,
        day: DailySummary,
        selectedHour: HourlySurfPoint
    ): SurferSummary {
        val windowStr = "%02d:00–%02d:00".format(day.bestWindowStartHour, day.bestWindowEndHour)
        val bestHour = day.hours.firstOrNull { it.hourOfDay == day.bestWindowStartHour } ?: selectedHour
        val bottomLine = when {
            selectedHour.isStormWarning ->
                "אזהרת ברקים/סערה ב${spot.nameHe} — נשארים יבשים היום, לא לוקחים סיכונים."
            day.bestWindowStars >= 4.0 ->
                "סוואל שמן ונקי ב${spot.nameHe}! חלון של ${day.bestWindowStars}★ ב-$windowStr בגובה ${bestHour.bodyScale.labelHe}."
            day.bestWindowStars >= 3.0 ->
                "אחלה סשן ב${spot.nameHe} — גלים בגובה ${bestHour.bodyScale.labelHe} (${"%.1f".format(bestHour.effectiveWaveHeightM)} מ׳), שווה לקפוץ למים."
            day.maxWaveM < 0.35 ->
                "ים פלטה ב${spot.nameHe} (${"%.1f".format(day.maxWaveM)} מ׳) — טוב ללונגבורד כבד, SUP או אימון חתירה."
            else ->
                "קצת מכבסה וצ׳ופים היום ב${spot.nameHe} — גל ${bestHour.bodyScale.labelHe} אבל הרוח משבשת."
        }

        val whenToGo = if (day.bestWindowStars >= 3.0) {
            "החלון הכי שווה: $windowStr (${day.bestWindowStars}★, ${bestHour.windType.labelHe})."
        } else {
            "אם בכל זאת נכנסים, עדיף סביב $windowStr כשהרוח הכי חלשה."
        }

        val windReport = selectedHour.windExplanationHe
        val whereToPosition = buildString {
            append(spot.localTipHe)
            selectedHour.closeoutRiskHe?.let { append(" $it") }
            if (selectedHour.isShelteredAngle) {
                append(" שים לב: הסוואל הנוכחי בזווית מוצללת (${selectedHour.swellDirectionDeg.roundToInt()}°), הגל נכנס קטן ונקי יותר מהים הפתוח.")
            }
        }
        val boardRec = when {
            bestHour.effectiveWaveHeightM < 0.45 -> "לונגבורד / סופט 8'+ או SUP"
            bestHour.effectiveWaveHeightM < 0.85 -> "פיש / מיד-לנגת׳ או גרובלר רחב"
            bestHour.effectiveWaveHeightM < 1.5 -> "שורטבורד יומיומי או טווין-פין"
            else -> "שורטבורד עם יותר נפח / סטפ-אפ"
        }
        val gearToBring = "${selectedHour.wetsuitTagHe} (מים ${"%.1f".format(selectedHour.seaTempC)}°C) + $boardRec."

        val modelDebate = selectedHour.spread.disagreementNoteHe
            ?: "המודלים די מסכימים היום — התאמת גל ${selectedHour.spread.waveAgreementPct}% והתאמת רוח ${selectedHour.spread.windAgreementPct}%."

        return SurferSummary(
            bottomLine = bottomLine,
            whenToGo = whenToGo,
            windReport = windReport,
            whereToPosition = whereToPosition,
            gearToBring = gearToBring,
            modelDebate = modelDebate,
            bestWindowLabel = windowStr,
            isAiGenerated = false
        )
    }

    data class StarFactorChip(
        val label: String,
        val deltaText: String,
        val isPositive: Boolean
    )

    data class StarExplanationReport(
        val headlineHe: String,
        val vibeSummaryHe: String,
        val waveTextureHe: String,
        val windStoryHe: String,
        val positionAndTideHe: String,
        val boardAndWetsuitHe: String,
        val confidenceNoteHe: String,
        val factors: List<StarFactorChip>
    )

    fun buildStarExplanation(
        spot: SurfSpot,
        hour: HourlySurfPoint
    ): StarExplanationReport {
        val effStr = String.format(Locale.US, "%.1f", hour.effectiveWaveHeightM)
        val offStr = String.format(Locale.US, "%.1f", hour.offshoreSwellHeightM)
        val perStr = String.format(Locale.US, "%.1f", hour.wavePeakPeriodSec)
        val windKn = hour.windSpeedKn.roundToInt()
        val gustKn = hour.windGustsKn.roundToInt()
        val swellDirHe = degreesToHebrewDirection(hour.swellDirectionDeg)
        val windDirHe = degreesToHebrewDirection(hour.windDirectionDeg)

        val factors = mutableListOf<StarFactorChip>()

        // Wave size factor
        when {
            hour.effectiveWaveHeightM < 0.30 ->
                factors += StarFactorChip("ים פלטה ($effStr מ׳)", "נמוך", false)
            hour.effectiveWaveHeightM in 0.65..1.75 ->
                factors += StarFactorChip("גובה ${hour.bodyScale.shortHe} ($effStr מ׳)", "אידיאלי", true)
            hour.effectiveWaveHeightM > 1.75 ->
                factors += StarFactorChip("ים גדול ($effStr מ׳)", "חזק", true)
            else ->
                factors += StarFactorChip("גל קטן (${hour.bodyScale.shortHe})", "גליש", true)
        }

        // Period / Swell push factor
        when {
            hour.wavePeakPeriodSec >= 8.0 ->
                factors += StarFactorChip("פריוד ${perStr}s (פוש חזק)", "+0.5★", true)
            hour.wavePeakPeriodSec >= 6.5 ->
                factors += StarFactorChip("פריוד ${perStr}s", "+0.3★", true)
            else ->
                factors += StarFactorChip("פריוד קצר ${perStr}s (גל רוח)", "-0.5★", false)
        }

        // Wind factor
        when (hour.windType) {
            WindQualityType.GLASSY -> factors += StarFactorChip("גלאסי / שמן", "+0.8★", true)
            WindQualityType.OFFSHORE -> factors += StarFactorChip("אופשור נקי", "+0.9★", true)
            WindQualityType.CROSS_OFFSHORE -> factors += StarFactorChip("צדית-אופשור", "+0.5★", true)
            WindQualityType.CROSS -> factors += StarFactorChip("רוח צדית", "-0.2★", false)
            WindQualityType.LIGHT_ONSHORE -> factors += StarFactorChip("אונשור קל", "-0.5★", false)
            WindQualityType.ONSHORE_CHOP -> factors += StarFactorChip("אונשור / מכבסה", "-1.3★", false)
            WindQualityType.STORM -> factors += StarFactorChip("סערה / ברקים", "מגבלת בטיחות 1★", false)
        }

        if (hour.isShelteredAngle) {
            val pct = ((1.0 - hour.exposureFactor) * 100.0).roundToInt().coerceIn(10, 75)
            factors += StarFactorChip("הצללת חוף/מפרץ (-$pct%)", "מסנן גל", true)
        }
        if (hour.secondarySwellHeightM != null && hour.secondarySwellHeightM >= 0.25) {
            factors += StarFactorChip("סוואל משני פתוח", "+0.2★", true)
        }
        if (hour.closeoutRiskHe?.contains("סגירות") == true && hour.closeoutRiskHe.contains("סיכון")) {
            factors += StarFactorChip("סיכון סגירות בשפל", "-0.3★", false)
        }

        val headlineHe = when {
            hour.isStormWarning -> "אדום חזק — ברקים וסערה, נשארים יבשים! ⚡"
            hour.stars >= 4.5 -> "הצגה של ים — שווה לכוון שעון! 🔥"
            hour.stars >= 4.0 -> "חלון זהב — קירות נקיים וים מסודר 🤙"
            hour.stars >= 3.0 -> "סשן כיפי וזורם — לגמרי שווה כניסה 🌊"
            hour.effectiveWaveHeightM < 0.30 -> "פלטה גמורה — יום ללונגבורד כבד או SUP 🪵"
            else -> "מכבסה וצ׳ופים — עדיף קפה מול הים ☕"
        }

        val vibeSummaryHe = when {
            hour.isStormWarning ->
                "הדירוג הוגבל אוטומטית ל-1★ בגלל התראת בטיחות (${weatherCodeToHebrew(hour.weatherCode)}, משבים עד $gustKn קשר). לא נכנסים למים במצב כזה."
            hour.stars >= 4.0 ->
                "ב-${"%02d:00".format(hour.hourOfDay)} ב${spot.nameHe} מסתדר שילוב מנצח: גל ${hour.bodyScale.labelHe} ($effStr מ׳) עם ${hour.windType.labelHe}. זה בדיוק החלון שמחכים לו כל השבוע."
            hour.stars >= 3.0 ->
                "לא שלמות של מגזין, אבל אחלה ים לסשן אמיתי: גובה ${hour.bodyScale.labelHe} ($effStr מ׳) עם פיקים שאפשר לעבוד עליהם יפה."
            hour.effectiveWaveHeightM < 0.30 ->
                "הים נמוך מדי כרגע ($effStr מ׳) ואין מספיק פוש כדי להרים גלשן קצר. חכה שהסוואל הבא ייכנס."
            else ->
                "יש אנרגיה במים ($effStr מ׳), אבל ${hour.windType.labelHe} ($windKn קשר) והפריוד (${perStr}s) הופכים את הקיר לצ׳ופי ומבולגן."
        }

        val waveTextureHe = buildString {
            append("בים הפתוח מסתובב סוואל $swellDirHe של $offStr מ׳, וליד החוף הוא מתרגם לגל אפקטיבי בגובה ${hour.bodyScale.labelHe} ($effStr מ׳). ")
            when {
                hour.wavePeakPeriodSec >= 8.5 ->
                    append("עם פריוד ארוך של ${perStr}s מדובר בסוואל שמן עם פוש אמיתי וקירות ארוכים שמחזיקים יפה.")
                hour.wavePeakPeriodSec >= 6.5 ->
                    append("פריוד בינוני של ${perStr}s נותן דחיפה טובה וסדר סביר בין הסטים.")
                else ->
                    append("פריוד קצר של ${perStr}s אומר שזה בעיקר גל רוח מהיר וצפוף — הרבה חתירה ופחות קיר ארוך.")
            }
            if (hour.isShelteredAngle) {
                append(" בגלל זווית הסוואל (${hour.swellDirectionDeg.roundToInt()}°) יש כאן הצללה של המפרץ/שובר — הגל נכנס קטן יותר אבל גם הרבה יותר נקי ומסודר מהחופים הפתוחים.")
            }
        }

        val windStoryHe = buildString {
            append("רוח $windDirHe של $windKn קשר")
            if (gustKn - windKn >= 4) append(" עם משבים עד $gustKn קשר")
            append(". ")
            when (hour.windType) {
                WindQualityType.GLASSY ->
                    append("כמעט אפס רוח — מים חלקים כמו שמן (גלאסי), כל גל עולה נקי בלי קמט אחד.")
                WindQualityType.OFFSHORE ->
                    append("אופשור קלאסי מהחוף לים — מחזיק את השפה פתוחה, מאט את הסגירה ויוצר קיר חלק שכיף לחתוך.")
                WindQualityType.CROSS_OFFSHORE ->
                    append("צדית-אופשור נוחה — משאירה את הפנים די נקיים עם מרקם קליל בלבד.")
                WindQualityType.CROSS ->
                    append("רוח צדית שמייצרת קצת זרם לאורך החוף וטקסטורה קלה, אבל עדיין אפשר לתפוס פינות יפות.")
                WindQualityType.LIGHT_ONSHORE ->
                    append("אונשור קל שמוסיף קמטים על הפנים וגורם לגל להישבר קצת מוקדם — כדאי לתפוס את הסטים המסודרים יותר.")
                WindQualityType.ONSHORE_CHOP ->
                    append("אונשור חזק שהופך את הים למכבסה וצ׳ופים — קשה לראות פיק נקי והקיר מתפרק מהר.")
                WindQualityType.STORM ->
                    append("רוח סערה מסוכנת — לא להיכנס למים.")
            }
        }

        val positionAndTideHe = buildString {
            append("מצב מפלס: ${hour.tidePhase.labelHe} (${hour.tidePhase.impactHe}). ")
            append(spot.localTipHe)
            hour.closeoutRiskHe?.let { append(" $it") }
        }

        val boardRec = when {
            hour.effectiveWaveHeightM < 0.45 -> "לונגבורד 9'+, סופט עבה או SUP — כל ליטר נפח יעזור לתפוס גלים."
            hour.effectiveWaveHeightM < 0.85 -> "פיש רחב, טווין-פין או מיד-לנגת׳ שטס על פני מים רכים."
            hour.effectiveWaveHeightM < 1.50 -> "שורטבורד יומיומי (Daily Driver) או טווין ביצועים — יש אחלה קיר לעבודה."
            else -> "שורטבורד עם יותר אורך ונפח / סטפ-אפ לחתירה מהירה מול הסטים."
        }
        val boardAndWetsuitHe = "חליפה מומלצת: ${hour.wetsuitTagHe} (טמפ׳ ים ${String.format(Locale.US, "%.1f", hour.seaTempC)}°C, אוויר ${String.format(Locale.US, "%.0f", hour.airTempC)}°C). גלשן: $boardRec"

        val confidenceNoteHe = buildString {
            append("התאמה בין המודלים לשעה זו: ${hour.spread.waveAgreementPct}% בגובה הגל ו-${hour.spread.windAgreementPct}% ברוח. ")
            if (hour.spread.disagreementNoteHe != null) {
                append(hour.spread.disagreementNoteHe)
            } else {
                append("כל המודלים המרכזיים די מיושרים — סיכוי גבוה שזה בדיוק מה שתמצא כשתגיע לחוף.")
            }
        }

        return StarExplanationReport(
            headlineHe = headlineHe,
            vibeSummaryHe = vibeSummaryHe,
            waveTextureHe = waveTextureHe,
            windStoryHe = windStoryHe,
            positionAndTideHe = positionAndTideHe,
            boardAndWetsuitHe = boardAndWetsuitHe,
            confidenceNoteHe = confidenceNoteHe,
            factors = factors
        )
    }
}
