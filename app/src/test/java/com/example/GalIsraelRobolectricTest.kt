package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.SurfRepository
import com.example.data.local.AlertLogEntity
import com.example.data.local.AlertRuleEntity
import com.example.data.local.CustomCamEntity
import com.example.data.local.ForecastSnapshotEntity
import com.example.data.model.GeminiSummaryState
import com.example.data.model.IsraelSurfSpots
import com.example.data.model.MarineModelHour
import com.example.data.model.MarineModelId
import com.example.data.model.SpotForecast
import com.example.data.model.SurfRegion
import com.example.data.model.SurfSpot
import com.example.data.model.WeatherModelHour
import com.example.data.model.WeatherModelId
import com.example.data.model.WindQualityType
import com.example.data.remote.OpenMeteoClient
import com.example.data.remote.RawOpenMeteoBundle
import com.example.domain.AlertMonitorEngine
import com.example.domain.SurfScoringEngine
import com.example.ui.SpotForecastUiState
import com.example.ui.screens.AlertsCenterScreen
import com.example.ui.screens.BeachCamsScreen
import com.example.ui.screens.CoastMapScreen
import com.example.ui.screens.Outlook16Screen
import com.example.ui.screens.SpotDashboardScreen
import com.example.ui.theme.GalIsraelTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class GalIsraelRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun buildSampleForecast(
        spot: SurfSpot = IsraelSurfSpots.byId("kiryat_haim"),
        daysCount: Int = 3,
        waveHeight: Double = 1.2,
        swellDir: Double = 295.0,
        period: Double = 9.0,
        windSpeedKn: Double = 6.0,
        windDir: Double = spot.offshoreDeg.toDouble(),
        weatherCode: Int = 0
    ): SpotForecast {
        val times = mutableListOf<String>()
        val marineHours = mutableListOf<MarineModelHour>()
        val weatherHours = mutableListOf<WeatherModelHour>()

        for (d in 0 until daysCount) {
            val dayStr = String.format(java.util.Locale.US, "2026-12-%02d", 26 + d)
            for (h in 0..23) {
                times += String.format(java.util.Locale.US, "%sT%02d:00", dayStr, h)
                marineHours += MarineModelHour(
                    waveHeight = waveHeight,
                    waveDirection = swellDir,
                    wavePeriod = period - 0.8,
                    wavePeakPeriod = period,
                    swellWaveHeight = waveHeight * 0.9,
                    swellWaveDirection = swellDir,
                    swellWavePeriod = period,
                    secondarySwellHeight = 0.3,
                    secondarySwellDirection = (swellDir + 35.0) % 360.0,
                    secondarySwellPeriod = 6.5,
                    windWaveHeight = 0.2,
                    windWaveDirection = windDir,
                    windWavePeriod = 4.0,
                    seaLevelMsl = 0.1 * kotlin.math.sin(h / 24.0 * Math.PI * 2.0),
                    seaSurfaceTemp = 19.2
                )
                weatherHours += WeatherModelHour(
                    windSpeedKn = windSpeedKn,
                    windDirectionDeg = windDir,
                    windGustsKn = windSpeedKn + 3.0,
                    precipitationMm = if (weatherCode >= 60) 4.0 else 0.0,
                    temperatureC = 17.5,
                    weatherCode = weatherCode
                )
            }
        }

        val marineMap = MarineModelId.entries.associateWith { marineHours }
        val weatherMap = WeatherModelId.entries.associateWith { weatherHours }

        return SurfScoringEngine.buildSpotForecast(
            spot = spot,
            times = times,
            beachMarineByModel = marineMap,
            offshoreMarineByModel = marineMap,
            weatherByModel = weatherMap
        )
    }

    @Test
    fun `kiryat haim SW swell is sheltered compared to WNW direct swell`() {
        val kiryatHaim = IsraelSurfSpots.byId("kiryat_haim")
        val swForecast = buildSampleForecast(
            spot = kiryatHaim,
            daysCount = 1,
            waveHeight = 1.5,
            swellDir = 250.0, // Sheltered by Rosh HaCarmel & Haifa Port
            period = 8.5,
            windSpeedKn = 5.0
        )
        val wnwForecast = buildSampleForecast(
            spot = kiryatHaim,
            daysCount = 1,
            waveHeight = 1.5,
            swellDir = 295.0, // Direct WNW swell into the bay
            period = 8.5,
            windSpeedKn = 5.0
        )

        val swHour = swForecast.hourly[8]
        val wnwHour = wnwForecast.hourly[8]

        assertTrue("SW swell at Kiryat Haim must be flagged as sheltered", swHour.isShelteredAngle)
        assertFalse("WNW swell at Kiryat Haim should not be sheltered", wnwHour.isShelteredAngle)
        assertTrue(
            "Sheltered SW wave (${swHour.effectiveWaveHeightM}) should be significantly smaller than direct WNW (${wnwHour.effectiveWaveHeightM})",
            swHour.effectiveWaveHeightM < wnwHour.effectiveWaveHeightM * 0.8
        )
    }

    @Test
    fun `thunderstorm WMO code caps stars at 1 and generates safety explanation`() {
        val spot = IsraelSurfSpots.byId("hilton_tlv")
        val stormForecast = buildSampleForecast(
            spot = spot,
            daysCount = 1,
            waveHeight = 1.3,
            period = 9.0,
            windSpeedKn = 5.0,
            weatherCode = 95
        )
        val stormHour = stormForecast.hourly[10]
        assertTrue(stormHour.isStormWarning)
        assertEquals(1.0, stormHour.stars, 0.001)
        assertNotNull(stormHour.safetyBadgeHe)

        val explanation = SurfScoringEngine.buildStarExplanation(spot, stormHour)
        assertTrue(explanation.headlineHe.contains("ברקים") || explanation.headlineHe.contains("סערה"))
        assertTrue(explanation.factors.any { it.deltaText.contains("1★") })
    }

    @Test
    fun `open meteo parser handles partial nulls and far-horizon missing marine days`() {
        val client = OpenMeteoClient()
        val spot = IsraelSurfSpots.byId("kiryat_haim")

        val marineJson = """
            {
              "hourly": {
                "time": ["2026-12-26T08:00", "2026-12-26T09:00"],
                "wave_height_ecmwf_wam025": [1.1, null],
                "wave_height_ncep_gfswave025": [1.3, 1.2],
                "wave_direction_ecmwf_wam025": [295.0, 295.0],
                "wave_period_ecmwf_wam025": [8.5, 8.5],
                "sea_surface_temperature_ecmwf_wam025": [19.0, 19.0]
              }
            }
        """.trimIndent()

        val weatherJson = """
            {
              "hourly": {
                "time": ["2026-12-26T08:00", "2026-12-26T09:00", "2026-12-27T08:00"],
                "wind_speed_10m_ecmwf_ifs025": [6.0, 7.0, 8.0],
                "wind_speed_10m_gfs_seamless": [8.0, 9.0, 10.0],
                "wind_direction_10m_ecmwf_ifs025": [110.0, 110.0, 270.0],
                "wind_direction_10m_gfs_seamless": [115.0, 115.0, 275.0],
                "weather_code_ecmwf_ifs025": [0, 1, 2]
              }
            }
        """.trimIndent()

        val forecast = client.parseBundleToForecast(
            spot = spot,
            bundle = RawOpenMeteoBundle(marineJson, marineJson, weatherJson),
            fetchedAtMs = 1_000L
        )

        assertEquals(3, forecast.hourly.size)
        val day1Hour = forecast.hourly[0]
        val day2MissingMarine = forecast.hourly[2]

        assertTrue("Day 1 should have real wave agreement > 0", day1Hour.spread.waveAgreementPct > 0)
        assertEquals("Missing marine hour must not fake 100% agreement", 0, day2MissingMarine.spread.waveAgreementPct)
        assertTrue(
            "Missing marine hour should warn user about far horizon",
            day2MissingMarine.spread.disagreementNoteHe?.contains("טווח רחוק") == true
        )
    }

    @Test
    fun `alert monitor engine detects new window, sudden upgrade, and storm downgrade`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = AlertMonitorEngine(context)
        val spot = IsraelSurfSpots.byId("kiryat_haim")

        val epicForecast = buildSampleForecast(
            spot = spot,
            daysCount = 2,
            waveHeight = 1.2,
            swellDir = 295.0,
            period = 9.0,
            windSpeedKn = 3.0
        )
        val rule = AlertRuleEntity(
            spotId = spot.id,
            enabled = true,
            minStars = 3.5,
            minWaveM = 0.6,
            maxWaveM = 2.5,
            maxWindKn = 12,
            glassyOrOffshoreOnly = true,
            startHour = 6,
            endHour = 19,
            suddenChangeAlert = true
        )

        val prevChoppy = ForecastSnapshotEntity(
            spotId = spot.id,
            snapshotTimeMs = 100L,
            currentHourStars = 2.0,
            currentHourWindKn = 16.0,
            currentHourWindType = WindQualityType.ONSHORE_CHOP.name,
            bestWindowStars = 2.5,
            bestWindowLabel = "",
            hasStormWarning = false
        )

        val (alerts, _) = engine.evaluateSpotAgainstRule(epicForecast, rule, prevChoppy)
        assertTrue("Should fire NEW_WINDOW alert", alerts.any { it.alertType == "NEW_WINDOW" })
        assertTrue("Should fire SUDDEN_UPGRADE alert", alerts.any { it.alertType == "SUDDEN_UPGRADE" })

        val stormForecast = buildSampleForecast(
            spot = spot,
            daysCount = 1,
            waveHeight = 1.5,
            weatherCode = 95
        )
        val (stormAlerts, _) = engine.evaluateSpotAgainstRule(stormForecast, rule, prevChoppy)
        assertTrue("Should fire STORM_DOWNGRADE alert", stormAlerts.any { it.alertType == "STORM_DOWNGRADE" })
    }

    @Test
    fun `youtube video id extractor parses valid urls and rejects invalid ones`() {
        assertEquals("dQw4w9WgXcQ", SurfRepository.extractYouTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", SurfRepository.extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ?si=123"))
        assertEquals("dQw4w9WgXcQ", SurfRepository.extractYouTubeVideoId("https://www.youtube.com/live/dQw4w9WgXcQ"))
        assertNull(SurfRepository.extractYouTubeVideoId("https://example.com/not-youtube"))
    }

    @Test
    fun `tapping hero star rating opens detailed surfer slang explanation sheet and closes cleanly`() {
        val spot = IsraelSurfSpots.byId("kiryat_haim")
        val forecast = buildSampleForecast(
            spot = spot,
            daysCount = 2,
            waveHeight = 1.25,
            swellDir = 295.0,
            period = 9.0,
            windSpeedKn = 4.0
        )

        composeTestRule.setContent {
            GalIsraelTheme {
                SpotDashboardScreen(
                    selectedSpot = spot,
                    favoriteSpotIds = listOf(spot.id),
                    selectedDayIndex = 0,
                    selectedHourOfDay = 8,
                    forecastState = SpotForecastUiState.Success(forecast),
                    geminiState = GeminiSummaryState.Idle,
                    onSelectSpot = {},
                    onToggleFavorite = {},
                    onSelectDay = {},
                    onSelectHour = {},
                    onRefresh = {},
                    onRetryGemini = {},
                    onOpenCamsForSpot = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hero_star_rating_badge").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("star_explanation_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("איך הים והגל ייראו במים?").assertIsDisplayed()
        composeTestRule.onNodeWithText("מה הרוח עושה לפנים של הגל?").assertIsDisplayed()

        composeTestRule.onNodeWithTag("close_star_explanation_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("star_explanation_sheet").assertDoesNotExist()
    }

    @Test
    fun `coast map preview star tap opens star explanation sheet`() {
        val spot = IsraelSurfSpots.byId("hilton_tlv")
        val forecast = buildSampleForecast(spot = spot, daysCount = 1)

        composeTestRule.setContent {
            GalIsraelTheme {
                CoastMapScreen(
                    selectedRegion = SurfRegion.ALL,
                    selectedSpot = spot,
                    forecasts = mapOf(spot.id to forecast),
                    currentHour = 9,
                    isLoadingLeaderboard = false,
                    onSelectRegion = {},
                    onSelectSpotOnMap = {},
                    onOpenSpotForecast = {},
                    onRefreshLeaderboard = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("map_preview_star_badge").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("star_explanation_sheet").assertIsDisplayed()
    }

    @Test
    fun `alerts screen saves valid wave range rule cleanly`() {
        val spot = IsraelSurfSpots.byId("kiryat_haim")
        var savedRule: AlertRuleEntity? = null

        composeTestRule.setContent {
            GalIsraelTheme {
                AlertsCenterScreen(
                    selectedSpot = spot,
                    alertRules = emptyList(),
                    alertLogs = listOf(
                        AlertLogEntity(
                            id = 1L,
                            spotId = spot.id,
                            spotName = spot.nameHe,
                            alertType = "NEW_WINDOW",
                            title = "חלון גלישה חדש",
                            message = "07:00–10:00 | 4.5★"
                        )
                    ),
                    webhookUrl = "",
                    hasNotificationPermission = true,
                    isCheckingAlerts = false,
                    onPermissionResult = {},
                    onUpsertRule = { savedRule = it },
                    onDeleteRule = {},
                    onCheckAlertsNow = {},
                    onSendTestAlert = {},
                    onClearLogs = {},
                    onSaveWebhookUrl = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wave_range_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_alert_rule_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        val rule = requireNotNull(savedRule) { "Expected AlertRuleEntity to be saved" }
        assertTrue(rule.maxWaveM > rule.minWaveM)
    }

    @Test
    fun `outlook 16 screen renders cleanly without runtime crashes`() {
        val spot = IsraelSurfSpots.byId("kiryat_haim")
        val forecast16 = buildSampleForecast(spot = spot, daysCount = 16)

        composeTestRule.setContent {
            GalIsraelTheme {
                Outlook16Screen(
                    selectedSpot = spot,
                    selectedDayIndex = 0,
                    forecastState = SpotForecastUiState.Success(forecast16),
                    onSelectDay = { _, _ -> },
                    onRefresh = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("שבועיים+ קדימה").assertIsDisplayed()
    }

    @Test
    fun `beach cams screen renders open cams and portal hub cleanly`() {
        val spot = IsraelSurfSpots.byId("kiryat_haim")
        composeTestRule.setContent {
            GalIsraelTheme {
                BeachCamsScreen(
                    selectedRegion = SurfRegion.ALL,
                    selectedSpot = spot,
                    customCams = listOf(
                        CustomCamEntity(
                            id = 1L,
                            spotId = spot.id,
                            title = "לייב קריות",
                            youtubeVideoId = "dQw4w9WgXcQ",
                            originalUrl = "https://youtu.be/dQw4w9WgXcQ"
                        )
                    ),
                    onSelectRegion = {},
                    onJumpToSpotForecast = {},
                    onAddCustomCam = { _, _, _, _ -> },
                    onDeleteCustomCam = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cam_card_${spot.id}").assertIsDisplayed()
        composeTestRule.onNodeWithText("לייב קריות").assertIsDisplayed()
    }
}
