package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.model.HourlySurfPoint
import com.example.data.model.IsraelSurfSpots
import com.example.data.model.SpotForecast
import com.example.data.model.SurfRegion
import com.example.data.model.SurfSpot
import com.example.ui.components.GlassCard
import com.example.ui.components.IsraelCoastlineMapCard
import com.example.ui.components.RegionFilterRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StarExplanationBottomSheet
import com.example.ui.components.StarRatingBadge
import com.example.ui.components.starColor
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
fun CoastMapScreen(
    selectedRegion: SurfRegion,
    selectedSpot: SurfSpot,
    forecasts: Map<String, SpotForecast>,
    currentHour: Int,
    isLoadingLeaderboard: Boolean,
    onSelectRegion: (SurfRegion) -> Unit,
    onSelectSpotOnMap: (SurfSpot) -> Unit,
    onOpenSpotForecast: (SurfSpot) -> Unit,
    onRefreshLeaderboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    var explainedSpotHour by remember { mutableStateOf<Pair<SurfSpot, HourlySurfPoint>?>(null) }

    val filteredSpots = remember(selectedRegion) {
        if (selectedRegion == SurfRegion.ALL) IsraelSurfSpots.all
        else IsraelSurfSpots.all.filter { it.region == selectedRegion }
    }

    val rankedSpots = remember(filteredSpots, forecasts, currentHour) {
        filteredSpots.sortedByDescending { spot ->
            val f = forecasts[spot.id]
            val h = f?.days?.firstOrNull()?.hours?.firstOrNull { it.hourOfDay == currentHour }
                ?: f?.hourly?.firstOrNull()
            (h?.stars ?: -1.0) * 10.0 + (h?.effectiveWaveHeightM ?: 0.0)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "איפה הכי טוב היום?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = FoamWhite
                    )
                    Text(
                        text = "מפת חופי ישראל חיה · דירוג לפי שעה %02d:00".format(currentHour),
                        style = MaterialTheme.typography.bodySmall,
                        color = MistGray
                    )
                }
                if (isLoadingLeaderboard) {
                    CircularProgressIndicator(
                        color = NeonSeafoam,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    IconButton(
                        onClick = onRefreshLeaderboard,
                        modifier = Modifier.testTag("map_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, "רענן דירוג חופים", tint = NeonSeafoam)
                    }
                }
            }
        }

        item {
            RegionFilterRow(
                selectedRegion = selectedRegion,
                onSelectRegion = onSelectRegion
            )
        }

        item {
            IsraelCoastlineMapCard(
                spots = IsraelSurfSpots.all,
                selectedRegion = selectedRegion,
                selectedSpot = selectedSpot,
                forecasts = forecasts,
                currentHour = currentHour,
                onSelectSpot = onSelectSpotOnMap,
                onOpenSpotDetails = onOpenSpotForecast,
                onStarClick = { spot, hour -> explainedSpotHour = spot to hour },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.LocalFireDepartment, null, tint = SunsetAmber, modifier = Modifier.size(22.dp))
                SectionHeader(
                    title = "החופים הכי חמים עכשיו",
                    subtitle = "מדורגים לפי כוכבים וגובה אפקטיבי · נטענו ${forecasts.size}/${IsraelSurfSpots.all.size} חופים"
                )
            }
        }

        itemsIndexed(rankedSpots, key = { _, s -> s.id }) { index, spot ->
            val forecast = forecasts[spot.id]
            val hourPt = forecast?.days?.firstOrNull()?.hours?.firstOrNull { it.hourOfDay == currentHour }
                ?: forecast?.hourly?.firstOrNull()
            val accent = if (hourPt != null) starColor(hourPt.stars, hourPt.isStormWarning) else ElectricCyan

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpenSpotForecast(spot) }
                    .testTag("leaderboard_spot_${spot.id}"),
                accentBorder = if (index < 3 && hourPt != null) accent.copy(alpha = 0.55f) else OceanGlassBorder,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (index < 3) accent.copy(alpha = 0.18f) else OceanNightSurface,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (index < 3) accent else MistGray,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = spot.nameHe,
                                style = MaterialTheme.typography.titleSmall,
                                color = FoamWhite
                            )
                            Text(
                                text = if (hourPt != null) {
                                    "${"%.1f".format(hourPt.effectiveWaveHeightM)} מ׳ (${hourPt.bodyScale.shortHe}) · ${hourPt.windType.labelHe} (${hourPt.windSpeedKn.roundToInt()} קשר)"
                                } else {
                                    "${spot.region.labelHe} · לחץ לטעינת הצלבה מלאה"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MistGray
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))
                    if (hourPt != null) {
                        StarRatingBadge(
                            stars = hourPt.stars,
                            isStorm = hourPt.isStormWarning,
                            compact = true,
                            onClick = { explainedSpotHour = spot to hourPt }
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = OceanNightDeep,
                            border = BorderStroke(1.dp, OceanGlassBorder)
                        ) {
                            Text(
                                text = "טען",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    explainedSpotHour?.let { (spot, hour) ->
        StarExplanationBottomSheet(
            spot = spot,
            hour = hour,
            onDismiss = { explainedSpotHour = null }
        )
    }
}
