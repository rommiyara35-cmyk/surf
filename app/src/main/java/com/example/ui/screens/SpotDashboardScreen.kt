package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ForecastConfidence
import com.example.data.model.GeminiSummaryState
import com.example.data.model.HourlySurfPoint
import com.example.data.model.IsraelSurfSpots
import com.example.data.model.SurfRegion
import com.example.data.model.SurfSpot
import com.example.ui.SpotForecastUiState
import com.example.ui.components.AnimatedWaveBanner
import com.example.ui.components.BodyScaleVisualizerCard
import com.example.ui.components.CrossReferenceMatrixSection
import com.example.ui.components.DualCompassDialCard
import com.example.ui.components.GeminiSurferSummaryCard
import com.example.ui.components.GlassCard
import com.example.ui.components.RegionFilterRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StarExplanationBottomSheet
import com.example.ui.components.StarRatingBadge
import com.example.ui.components.TideCurveCard
import com.example.ui.components.TimeScrubberBar
import com.example.ui.components.VerdictStampCard
import com.example.ui.components.WaveAndWind24hChartCard
import com.example.ui.components.WaveShimmerLoader
import com.example.ui.components.starColor
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepSlateText
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FoamWhite
import com.example.ui.theme.MistGray
import com.example.ui.theme.NeonSeafoam
import com.example.ui.theme.OceanGlassBorder
import com.example.ui.theme.OceanNightDeep
import com.example.ui.theme.OceanNightElevated
import com.example.ui.theme.OceanNightMid
import com.example.ui.theme.OceanNightSurface
import com.example.ui.theme.SunsetAmber
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotDashboardScreen(
    selectedSpot: SurfSpot,
    favoriteSpotIds: List<String>,
    selectedDayIndex: Int,
    selectedHourOfDay: Int,
    forecastState: SpotForecastUiState,
    geminiState: GeminiSummaryState,
    onSelectSpot: (SurfSpot) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSelectDay: (Int) -> Unit,
    onSelectHour: (Int) -> Unit,
    onRefresh: () -> Unit,
    onRetryGemini: () -> Unit,
    onOpenCamsForSpot: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSpotPicker by remember { mutableStateOf(false) }
    var explainedHour by remember { mutableStateOf<HourlySurfPoint?>(null) }
    val isFav = selectedSpot.id in favoriteSpotIds

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Spot Selector Header Bar + Favorite + Cam Jump + Refresh
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = OceanNightSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, NeonSeafoam.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showSpotPicker = true }
                        .testTag("spot_selector_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedSpot.nameHe,
                                style = MaterialTheme.typography.titleMedium,
                                color = FoamWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedSpot.subNameHe,
                                style = MaterialTheme.typography.labelSmall,
                                color = MistGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "בחר חוף",
                            tint = NeonSeafoam,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                IconButton(
                    onClick = { onToggleFavorite(selectedSpot.id) },
                    modifier = Modifier.testTag("favorite_spot_button")
                ) {
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFav) "הסר מהמועדפים" else "שמור במועדפים",
                        tint = if (isFav) CoralAlert else MistGray,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = onOpenCamsForSpot,
                    modifier = Modifier.testTag("spot_inline_cam_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = "מצלמות חוף",
                        tint = ElectricCyan,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_forecast_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "רענן תחזית",
                        tint = MistGray,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Quick Favorites Strip (if any saved)
        if (favoriteSpotIds.isNotEmpty()) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    items(favoriteSpotIds) { favId ->
                        val favSpot = IsraelSurfSpots.byId(favId)
                        val active = favSpot.id == selectedSpot.id
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) NeonSeafoam.copy(alpha = 0.2f) else OceanNightSurface.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, if (active) NeonSeafoam else OceanGlassBorder),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectSpot(favSpot) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.Favorite, null, tint = CoralAlert, modifier = Modifier.size(13.dp))
                                Text(
                                    text = favSpot.nameHe.substringBefore(" ("),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) NeonSeafoam else FoamWhite
                                )
                            }
                        }
                    }
                }
            }
        }

        when (forecastState) {
            SpotForecastUiState.Loading -> {
                item { WaveShimmerLoader() }
            }

            is SpotForecastUiState.Error -> {
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        accentBorder = CoralAlert.copy(alpha = 0.55f)
                    ) {
                        Text("שגיאה בטעינת התחזית", style = MaterialTheme.typography.titleMedium, color = CoralAlert)
                        Spacer(Modifier.height(6.dp))
                        Text(forecastState.message, style = MaterialTheme.typography.bodySmall, color = MistGray)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onRefresh,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonSeafoam, contentColor = OceanNightDeep)
                        ) {
                            Text("נסה שוב")
                        }
                    }
                }
            }

            is SpotForecastUiState.Success -> {
                val forecast = forecastState.forecast
                val day = forecast.days.getOrNull(selectedDayIndex) ?: forecast.days.firstOrNull()
                val hour = day?.hours?.firstOrNull { it.hourOfDay == selectedHourOfDay }
                    ?: day?.hours?.firstOrNull()

                if (day != null && hour != null) {
                    // Quick Day Selector Strip (first 7+ days right on spot page)
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            items(forecast.days) { d ->
                                val selected = d.dayIndex == day.dayIndex
                                val c = starColor(d.peakStars, d.hasStormWarning)
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) c.copy(alpha = 0.2f) else OceanNightSurface.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, if (selected) c else OceanGlassBorder),
                                    modifier = Modifier
                                        .width(86.dp)
                                        .heightIn(min = 66.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectDay(d.dayIndex) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = d.dayNameHe,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) FoamWhite else MistGray,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = d.dateShort,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepSlateText
                                        )
                                        Text(
                                            text = "%.1f★ · %.1fמ׳".format(d.peakStars, d.maxWaveM),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Confidence Banner (Days 1-7 High vs Days 8-16 Trend)
                    item {
                        val isHigh = day.confidence == ForecastConfidence.HIGH
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = (if (isHigh) NeonSeafoam else SunsetAmber).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, (if (isHigh) NeonSeafoam else SunsetAmber).copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${day.dayNameHe} (${day.dateShort}) · ${day.confidence.labelHe}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isHigh) NeonSeafoam else SunsetAmber
                                )
                                Text(
                                    text = "${forecast.availableMarineModels.size} ים · ${forecast.availableWeatherModels.size} רוח",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MistGray
                                )
                            }
                        }
                    }

                    // 2. Live Animated Wave Preview Banner
                    item {
                        AnimatedWaveBanner(
                            spot = selectedSpot,
                            hour = hour,
                            onStarClick = { explainedHour = hour },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    // 3. Session Verdict Stamp ("להיכנס או לוותר?")
                    item {
                        VerdictStampCard(
                            verdict = hour.verdict,
                            agreementPct = ((hour.spread.waveAgreementPct + hour.spread.windAgreementPct) / 2),
                            wetsuitTagHe = hour.wetsuitTagHe,
                            seaTempC = hour.seaTempC,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    // 4. Interactive 24-Hour Time Scrubber Slider
                    item {
                        TimeScrubberBar(
                            day = day,
                            selectedHour = hour.hourOfDay,
                            onSelectHour = onSelectHour,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    // 5. Body-Scale Visualizer + Dual Rotating Compass Dial (Side-by-Side)
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BodyScaleVisualizerCard(
                                hour = hour,
                                modifier = Modifier.weight(1f)
                            )
                            DualCompassDialCard(
                                spot = selectedSpot,
                                hour = hour,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Local Spot Tip + Shelter Info
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Text(
                                text = "טיפ מקומי · ${selectedSpot.breakType.labelHe}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricCyan
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = selectedSpot.localTipHe,
                                style = MaterialTheme.typography.bodySmall,
                                color = FoamWhite.copy(alpha = 0.92f)
                            )
                            hour.closeoutRiskHe?.let { note ->
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "• $note",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SunsetAmber
                                )
                            }
                        }
                    }

                    // 6. Gemini Surfer Summary Card
                    item {
                        GeminiSurferSummaryCard(
                            state = geminiState,
                            onRetry = onRetryGemini,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    // 7. ALWAYS-VISIBLE Cross-Reference Matrix ("לוח הצלבת מודלים")
                    item {
                        CrossReferenceMatrixSection(
                            hour = hour,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    // 8. Animated Tide Curve + 24h Wave/Wind Charts
                    item {
                        TideCurveCard(
                            day = day,
                            selectedHour = hour.hourOfDay,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    item {
                        WaveAndWind24hChartCard(
                            day = day,
                            selectedHour = hour.hourOfDay,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    // 9. Hourly Breakdown Table (05:00–22:00)
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            SectionHeader(
                                title = "פירוט שעתי (${day.dayNameHe})",
                                subtitle = "לחץ על שעה לעדכון המצפן, הגלים והצלבת המודלים"
                            )
                            Spacer(Modifier.height(10.dp))
                            val daylight = day.hours.filter { it.hourOfDay in 5..22 }.ifEmpty { day.hours }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                daylight.forEach { h ->
                                    HourlyBreakdownRow(
                                        point = h,
                                        selected = h.hourOfDay == hour.hourOfDay,
                                        onClick = { onSelectHour(h.hourOfDay) },
                                        onStarClick = { explainedHour = h }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSpotPicker) {
        SpotPickerBottomSheet(
            selectedSpot = selectedSpot,
            favoriteSpotIds = favoriteSpotIds,
            onToggleFavorite = onToggleFavorite,
            onSelectSpot = { spot ->
                onSelectSpot(spot)
                showSpotPicker = false
            },
            onDismiss = { showSpotPicker = false }
        )
    }

    explainedHour?.let { targetHour ->
        StarExplanationBottomSheet(
            spot = selectedSpot,
            hour = targetHour,
            onDismiss = { explainedHour = null }
        )
    }
}

@Composable
private fun HourlyBreakdownRow(
    point: HourlySurfPoint,
    selected: Boolean,
    onClick: () -> Unit,
    onStarClick: () -> Unit
) {
    val c = starColor(point.stars, point.isStormWarning)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) c.copy(alpha = 0.16f) else OceanNightDeep.copy(alpha = 0.58f),
        border = BorderStroke(1.dp, if (selected) c.copy(alpha = 0.65f) else OceanGlassBorder.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "%02d:00".format(point.hourOfDay),
                        style = MaterialTheme.typography.titleSmall,
                        color = FoamWhite
                    )
                    Text(
                        text = "${"%.1f".format(point.effectiveWaveHeightM)} מ׳ (${point.bodyScale.shortHe})",
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${"%.1f".format(point.wavePeakPeriodSec)}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = MistGray
                    )
                }
                StarRatingBadge(
                    stars = point.stars,
                    isStorm = point.isStormWarning,
                    compact = true,
                    onClick = onStarClick,
                    modifier = Modifier.testTag("hourly_star_${point.hourOfDay}")
                )
            }
            Text(
                text = point.windExplanationHe,
                style = MaterialTheme.typography.labelSmall,
                color = if (point.isStormWarning) CoralAlert else MistGray
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpotPickerBottomSheet(
    selectedSpot: SurfSpot,
    favoriteSpotIds: List<String>,
    onToggleFavorite: (String) -> Unit,
    onSelectSpot: (SurfSpot) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var regionFilter by remember { mutableStateOf(SurfRegion.ALL) }
    var search by remember { mutableStateOf("") }

    val filtered = remember(regionFilter, search) {
        IsraelSurfSpots.all.filter { spot ->
            val matchRegion = regionFilter == SurfRegion.ALL || spot.region == regionFilter
            val matchQuery = search.isBlank() ||
                spot.nameHe.contains(search, ignoreCase = true) ||
                spot.subNameHe.contains(search, ignoreCase = true) ||
                spot.region.labelHe.contains(search, ignoreCase = true)
            matchRegion && matchQuery
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OceanNightMid,
        contentColor = FoamWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "בחר חוף גלישה בישראל (${IsraelSurfSpots.all.size} חופים)",
                style = MaterialTheme.typography.titleLarge,
                color = FoamWhite,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("חפש חוף (למשל קריית חיים, הילטון, אשדוד...)", color = DeepSlateText) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = NeonSeafoam) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonSeafoam,
                    unfocusedBorderColor = OceanGlassBorder,
                    focusedTextColor = FoamWhite,
                    unfocusedTextColor = FoamWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("spot_search_input")
            )

            RegionFilterRow(
                selectedRegion = regionFilter,
                onSelectRegion = { regionFilter = it }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { spot ->
                    val isSel = spot.id == selectedSpot.id
                    val isFav = spot.id in favoriteSpotIds
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSel) NeonSeafoam.copy(alpha = 0.16f) else OceanNightSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, if (isSel) NeonSeafoam else OceanGlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectSpot(spot) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(spot.nameHe, style = MaterialTheme.typography.titleSmall, color = FoamWhite)
                                Text(
                                    "${spot.region.labelHe} · ${spot.subNameHe}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MistGray
                                )
                            }
                            IconButton(onClick = { onToggleFavorite(spot.id) }) {
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "מועדף",
                                    tint = if (isFav) CoralAlert else MistGray,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
