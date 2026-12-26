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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.model.ForecastConfidence
import com.example.data.model.HourlySurfPoint
import com.example.data.model.SurfSpot
import com.example.ui.SpotForecastUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.MultiWeekTrendChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StarExplanationBottomSheet
import com.example.ui.components.StarRatingBadge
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
import com.example.ui.theme.OceanNightSurface
import com.example.ui.theme.SunsetAmber
import kotlin.math.roundToInt

@Composable
fun Outlook16Screen(
    selectedSpot: SurfSpot,
    selectedDayIndex: Int,
    forecastState: SpotForecastUiState,
    onSelectDay: (Int, Boolean) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    var explainedHour by remember { mutableStateOf<HourlySurfPoint?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text(
                    text = "שבועיים+ קדימה",
                    style = MaterialTheme.typography.headlineMedium,
                    color = FoamWhite
                )
                Text(
                    text = "${selectedSpot.nameHe} · לוח 16 ימים עם הפרדת אמינות",
                    style = MaterialTheme.typography.bodySmall,
                    color = MistGray
                )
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
                        accentBorder = CoralAlert.copy(alpha = 0.5f)
                    ) {
                        Text(forecastState.message, style = MaterialTheme.typography.bodySmall, color = CoralAlert)
                        Spacer(Modifier.height(10.dp))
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
                val days = forecastState.forecast.days

                // 1. Horizontal 16-Day Calendar Strip with mini wave bar preview & confidence badge
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier.testTag("calendar_16_strip")
                    ) {
                        items(days, key = { it.dayIndex }) { d ->
                            val isSel = d.dayIndex == selectedDayIndex
                            val c = starColor(d.peakStars, d.hasStormWarning)
                            val isHigh = d.confidence == ForecastConfidence.HIGH
                            val barFill = (d.maxWaveM / 2.2).toFloat().coerceIn(0.12f, 1f)

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSel) c.copy(alpha = 0.2f) else OceanNightSurface.copy(alpha = 0.8f),
                                border = BorderStroke(1.2.dp, if (isSel) c else OceanGlassBorder),
                                modifier = Modifier
                                    .width(104.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onSelectDay(d.dayIndex, false) }
                                    .testTag("calendar_day_${d.dayIndex}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(d.dayNameHe, style = MaterialTheme.typography.labelLarge, color = FoamWhite)
                                    Text(d.dateShort, style = MaterialTheme.typography.labelSmall, color = DeepSlateText)

                                    // Mini vertical wave bar preview
                                    Box(
                                        modifier = Modifier
                                            .height(34.dp)
                                            .width(14.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(OceanNightDeep),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height((34f * barFill).dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(c)
                                        )
                                    }

                                    Text(
                                        text = "${"%.1f".format(d.minWaveM)}–${"%.1f".format(d.maxWaveM)} מ׳",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                    StarRatingBadge(
                                        stars = d.peakStars,
                                        isStorm = d.hasStormWarning,
                                        compact = true,
                                        onClick = {
                                            explainedHour = d.hours.firstOrNull { it.hourOfDay == d.bestWindowStartHour }
                                                ?: d.hours.maxByOrNull { it.stars }
                                        }
                                    )
                                    Text(
                                        text = d.confidence.shortHe,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isHigh) NeonSeafoam else SunsetAmber
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Multi-Week Canvas Trend Chart
                item {
                    MultiWeekTrendChart(
                        days = days,
                        selectedDayIndex = selectedDayIndex,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // 3. Detailed Daily List with Jump to Spot View
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SectionHeader(
                            title = "פירוט יומי מלא",
                            subtitle = "לחץ על כל יום כדי לקפוץ לשעות המדויקות שלו"
                        )
                    }
                }

                items(days, key = { "row_${it.dayIndex}" }) { d ->
                    val c = starColor(d.peakStars, d.hasStormWarning)
                    val isHigh = d.confidence == ForecastConfidence.HIGH
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelectDay(d.dayIndex, true) },
                        accentBorder = if (d.dayIndex == selectedDayIndex) c.copy(alpha = 0.65f) else OceanGlassBorder,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${d.dayNameHe} · ${d.dateShort}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = FoamWhite
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = (if (isHigh) NeonSeafoam else SunsetAmber).copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = d.confidence.shortHe,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isHigh) NeonSeafoam else SunsetAmber,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "טווח גל: ${"%.1f".format(d.minWaveM)}–${"%.1f".format(d.maxWaveM)} מ׳ · רוח ממוצעת ${d.avgWindKn.roundToInt()} קשר",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MistGray
                                )
                                Text(
                                    text = "חלון שיא: %02d:00–%02d:00 (%.1f★)".format(
                                        d.bestWindowStartHour,
                                        d.bestWindowEndHour,
                                        d.bestWindowStars
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c
                                )
                            }
                            StarRatingBadge(
                                stars = d.peakStars,
                                isStorm = d.hasStormWarning,
                                compact = true,
                                onClick = {
                                    explainedHour = d.hours.firstOrNull { it.hourOfDay == d.bestWindowStartHour }
                                        ?: d.hours.maxByOrNull { it.stars }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    explainedHour?.let { hour ->
        StarExplanationBottomSheet(
            spot = selectedSpot,
            hour = hour,
            onDismiss = { explainedHour = null }
        )
    }
}
