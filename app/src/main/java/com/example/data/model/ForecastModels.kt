package com.example.data.model

enum class MarineModelId(val apiKey: String, val displayName: String, val shortName: String) {
    BEST_MATCH("best_match", "Best Match (קונצנזוס)", "Best"),
    ECMWF_WAM("ecmwf_wam025", "ECMWF WAM 0.25°", "ECMWF"),
    METEOFRANCE("meteofrance_wave", "Météo-France Wave", "M-France"),
    GWAM("gwam", "DWD GWAM", "GWAM"),
    GFS_WAVE_025("ncep_gfswave025", "GFS-Wave 0.25°", "GFS 0.25"),
    GFS_WAVE_016("ncep_gfswave016", "GFS-Wave 0.16°", "GFS 0.16")
}

enum class WeatherModelId(val apiKey: String, val displayName: String, val shortName: String) {
    BEST_MATCH("best_match", "Best Match (קונצנזוס)", "Best"),
    ICON("icon_seamless", "DWD ICON", "ICON"),
    ECMWF_IFS("ecmwf_ifs025", "ECMWF IFS 0.25°", "ECMWF"),
    GFS("gfs_global", "NOAA GFS", "GFS"),
    ARPEGE("meteofrance_arpege_europe", "Météo-France ARPEGE", "ARPEGE"),
    UKMO("ukmo_seamless", "UKMO Seamless", "UKMO")
}

data class MarineModelHour(
    val waveHeight: Double? = null,
    val waveDirection: Double? = null,
    val wavePeriod: Double? = null,
    val wavePeakPeriod: Double? = null,
    val swellWaveHeight: Double? = null,
    val swellWaveDirection: Double? = null,
    val swellWavePeriod: Double? = null,
    val secondarySwellHeight: Double? = null,
    val secondarySwellDirection: Double? = null,
    val secondarySwellPeriod: Double? = null,
    val windWaveHeight: Double? = null,
    val windWaveDirection: Double? = null,
    val windWavePeriod: Double? = null,
    val seaLevelMsl: Double? = null,
    val seaSurfaceTemp: Double? = null
)

data class WeatherModelHour(
    val windSpeedKn: Double? = null,
    val windDirectionDeg: Double? = null,
    val windGustsKn: Double? = null,
    val precipitationMm: Double? = null,
    val temperatureC: Double? = null,
    val weatherCode: Int? = null
)

enum class WindQualityType(val labelHe: String) {
    GLASSY("גלאסי / שמן"),
    OFFSHORE("אופשור נקי"),
    CROSS_OFFSHORE("צדית-אופשור"),
    CROSS("צדית"),
    LIGHT_ONSHORE("אונשור קל"),
    ONSHORE_CHOP("מכבסה / אונשור"),
    STORM("סערה / ברקים")
}

enum class BodyScaleLevel(
    val labelHe: String,
    val shortHe: String,
    val fillFraction: Float, // 0..1 on body silhouette
    val rangeLabel: String
) {
    FLAT("פלטה", "פלטה", 0.06f, "< 0.25 מ׳"),
    ANKLE("קרסול", "קרסול", 0.16f, "0.25–0.45 מ׳"),
    KNEE("ברך", "ברך", 0.30f, "0.45–0.65 מ׳"),
    WAIST("מותן", "מותן", 0.48f, "0.65–0.95 מ׳"),
    CHEST("חזה", "חזה", 0.64f, "0.95–1.25 מ׳"),
    SHOULDER("כתף", "כתף", 0.78f, "1.25–1.55 מ׳"),
    HEAD("ראש", "ראש", 0.90f, "1.55–1.95 מ׳"),
    OVERHEAD("מעל הראש", "מעל הראש+", 1.0f, "1.95+ מ׳")
}

enum class TidePhase(val labelHe: String, val impactHe: String) {
    LOW("שפל", "מים רדודים — יותר פוש אבל סיכון סגירות בחוף חולי"),
    MID("ביניים", "גובה מים מאוזן — לרוב החלון הכי נקי"),
    HIGH("גאות", "מים עמוקים — גל רך ושמן יותר")
}

enum class ForecastConfidence(val labelHe: String, val shortHe: String) {
    HIGH("הצלבה מלאה (אמינות גבוהה)", "אמינות גבוהה"),
    TREND("תחזית מורחבת (מגמה בלבד)", "מגמה בלבד")
}

data class ModelSpread(
    val waveMin: Double?,
    val waveMax: Double?,
    val waveMedian: Double?,
    val waveAgreementPct: Int,
    val windMin: Double?,
    val windMax: Double?,
    val windMedian: Double?,
    val windAgreementPct: Int,
    val disagreementNoteHe: String?
)

data class SessionVerdict(
    val stampHe: String,
    val subtitleHe: String,
    val severity: VerdictSeverity
)

enum class VerdictSeverity {
    EPIC, SOLID, MEH, FLAT, DANGER
}

data class HourlySurfPoint(
    val isoTime: String,       // "2026-12-26T07:00"
    val dateKey: String,       // "2026-12-26"
    val hourOfDay: Int,        // 0..23
    val dayIndex: Int,         // 0..15
    val stars: Double,         // 1.0..5.0 (step 0.5)
    val effectiveWaveHeightM: Double,
    val offshoreSwellHeightM: Double,
    val swellDirectionDeg: Double,
    val wavePeriodSec: Double,
    val wavePeakPeriodSec: Double,
    val secondarySwellHeightM: Double?,
    val secondarySwellDirectionDeg: Double?,
    val windWaveHeightM: Double,
    val exposureFactor: Double,
    val isShelteredAngle: Boolean,
    val windSpeedKn: Double,
    val windGustsKn: Double,
    val windDirectionDeg: Double,
    val windType: WindQualityType,
    val windExplanationHe: String,
    val seaLevelMsl: Double,
    val tidePhase: TidePhase,
    val seaTempC: Double,
    val airTempC: Double,
    val precipitationMm: Double,
    val weatherCode: Int,
    val isStormWarning: Boolean,
    val safetyBadgeHe: String?,
    val bodyScale: BodyScaleLevel,
    val wetsuitTagHe: String,
    val closeoutRiskHe: String?,
    val verdict: SessionVerdict,
    val spread: ModelSpread,
    val marineModels: Map<MarineModelId, MarineModelHour>,
    val offshoreModels: Map<MarineModelId, MarineModelHour>,
    val weatherModels: Map<WeatherModelId, WeatherModelHour>
)

data class DailySummary(
    val dayIndex: Int,
    val dateKey: String,
    val dayNameHe: String,
    val dateShort: String,
    val peakStars: Double,
    val minWaveM: Double,
    val maxWaveM: Double,
    val avgWindKn: Double,
    val bestWindowStartHour: Int,
    val bestWindowEndHour: Int,
    val bestWindowStars: Double,
    val confidence: ForecastConfidence,
    val hasStormWarning: Boolean,
    val hours: List<HourlySurfPoint>
)

data class SpotForecast(
    val spot: SurfSpot,
    val fetchedAtMs: Long,
    val hourly: List<HourlySurfPoint>,
    val days: List<DailySummary>,
    val availableMarineModels: Set<MarineModelId>,
    val availableWeatherModels: Set<WeatherModelId>
)

data class SurferSummary(
    val bottomLine: String,
    val whenToGo: String,
    val windReport: String,
    val whereToPosition: String,
    val gearToBring: String,
    val modelDebate: String,
    val bestWindowLabel: String,
    val isAiGenerated: Boolean
)

sealed interface GeminiSummaryState {
    data object Idle : GeminiSummaryState
    data object Loading : GeminiSummaryState
    data class Success(val summary: SurferSummary) : GeminiSummaryState
    data class Error(val message: String, val localFallback: SurferSummary) : GeminiSummaryState
}
