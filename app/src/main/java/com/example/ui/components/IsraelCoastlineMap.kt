package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.model.HourlySurfPoint
import com.example.data.model.SpotForecast
import com.example.data.model.SurfRegion
import com.example.data.model.SurfSpot
import com.example.domain.SurfScoringEngine
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FoamWhite
import com.example.ui.theme.MistGray
import com.example.ui.theme.NeonSeafoam
import com.example.ui.theme.OceanGlassBorder
import com.example.ui.theme.OceanNightDeep
import com.example.ui.theme.OceanNightMid
import com.example.ui.theme.OceanNightSurface
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun IsraelCoastlineMapCard(
    spots: List<SurfSpot>,
    selectedRegion: SurfRegion,
    selectedSpot: SurfSpot,
    forecasts: Map<String, SpotForecast>,
    currentHour: Int,
    onSelectSpot: (SurfSpot) -> Unit,
    onOpenSpotDetails: (SurfSpot) -> Unit,
    onStarClick: (SurfSpot, HourlySurfPoint) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val visibleSpots = remember(spots, selectedRegion) {
        if (selectedRegion == SurfRegion.ALL) spots else spots.filter { it.region == selectedRegion }
    }

    // Smooth region zoom framing
    val (yMin, yMax) = when (selectedRegion) {
        SurfRegion.ALL -> 0.02f to 0.98f
        SurfRegion.NORTH -> 0.02f to 0.28f
        SurfRegion.HAIFA_BAY -> 0.18f to 0.36f
        SurfRegion.CARMEL -> 0.24f to 0.50f
        SurfRegion.SHARON -> 0.44f to 0.70f
        SurfRegion.CENTER -> 0.62f to 0.88f
        SurfRegion.SOUTH -> 0.80f to 1.00f
    }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val infinite = rememberInfiniteTransition(label = "mapPulse")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "dotPulse"
    )

    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF031424), OceanNightMid, Color(0xFF061E31))
                )
            )
            .border(BorderStroke(1.dp, OceanGlassBorder), shape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .testTag("israel_coastline_map")
                .onSizeChanged { canvasSize = it }
                .pointerInput(visibleSpots, yMin, yMax, canvasSize) {
                    detectTapGestures { tapOffset ->
                        if (canvasSize.width == 0 || canvasSize.height == 0) return@detectTapGestures
                        val w = canvasSize.width.toFloat()
                        val h = canvasSize.height.toFloat()
                        var nearest: SurfSpot? = null
                        var bestDist = Float.MAX_VALUE
                        visibleSpots.forEach { spot ->
                            val sx = spot.mapX * w
                            val sy = ((spot.mapY - yMin) / (yMax - yMin)) * h
                            val dist = hypot(tapOffset.x - sx, tapOffset.y - sy)
                            if (dist < bestDist) {
                                bestDist = dist
                                nearest = spot
                            }
                        }
                        if (nearest != null && bestDist < 84f) {
                            onSelectSpot(nearest!!)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Subtle latitude/longitude radar grid
                for (i in 1..5) {
                    val y = h * i / 6f
                    drawLine(FoamWhite.copy(alpha = 0.05f), Offset(0f, y), Offset(w, y), 1f)
                }
                for (i in 1..4) {
                    val x = w * i / 5f
                    drawLine(FoamWhite.copy(alpha = 0.05f), Offset(x, 0f), Offset(x, h), 1f)
                }

                // Stylized Israel Mediterranean Coastline Path (Achziv -> Haifa Bay -> Rosh HaCarmel -> TLV -> Ashdod -> Zikim)
                val coastAnchors = listOf(
                    0.73f to 0.04f,  // Rosh HaNikra
                    0.71f to 0.12f,  // Nahariya
                    0.69f to 0.20f,  // Akko
                    0.68f to 0.27f,  // Krayot / Haifa Bay inward curve
                    0.64f to 0.305f, // Haifa Port
                    0.56f to 0.285f, // Bat Galim / Rosh HaCarmel jutting west!
                    0.54f to 0.34f,  // Dado / Carmel
                    0.52f to 0.43f,  // Atlit / Dor
                    0.49f to 0.50f,  // Caesarea
                    0.46f to 0.58f,  // Netanya
                    0.415f to 0.65f, // Herzliya
                    0.39f to 0.72f,  // Tel Aviv
                    0.36f to 0.79f,  // Bat Yam / Rishon
                    0.33f to 0.85f,  // Palmachim
                    0.28f to 0.89f,  // Ashdod
                    0.22f to 0.93f,  // Ashkelon
                    0.18f to 0.97f   // Zikim
                )

                val coastPath = Path()
                val landFill = Path()
                coastAnchors.forEachIndexed { i, (nx, ny) ->
                    val px = nx * w
                    val py = ((ny - yMin) / (yMax - yMin)) * h
                    if (i == 0) {
                        coastPath.moveTo(px, py)
                        landFill.moveTo(w, py - 80f)
                        landFill.lineTo(px, py)
                    } else {
                        coastPath.lineTo(px, py)
                        landFill.lineTo(px, py)
                    }
                }
                landFill.lineTo(w, h + 100f)
                landFill.close()

                // Stylized Landmass to the East
                drawPath(
                    path = landFill,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF0E293D).copy(alpha = 0.85f),
                            Color(0xFF071A2B).copy(alpha = 0.95f)
                        )
                    )
                )

                // Outer Neon Glow along Coastline
                drawPath(
                    path = coastPath,
                    color = ElectricCyan.copy(alpha = 0.24f),
                    style = Stroke(width = 14f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = coastPath,
                    color = NeonSeafoam.copy(alpha = 0.85f),
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )

                // Interactive Pulsing Spot Dots
                visibleSpots.forEach { spot ->
                    val sx = spot.mapX * w
                    val sy = ((spot.mapY - yMin) / (yMax - yMin)) * h
                    if (sy < -20f || sy > h + 20f) return@forEach

                    val f = forecasts[spot.id]
                    val hourPt = f?.days?.firstOrNull()?.hours?.firstOrNull { it.hourOfDay == currentHour }
                        ?: f?.hourly?.firstOrNull()
                    val dotColor = if (hourPt != null) {
                        starColor(hourPt.stars, hourPt.isStormWarning)
                    } else {
                        ElectricCyan.copy(alpha = 0.75f)
                    }
                    val isSelected = spot.id == selectedSpot.id
                    val baseR = if (isSelected) 11f else 7.5f

                    // Outer pulsing halo
                    drawCircle(
                        color = dotColor.copy(alpha = if (isSelected) 0.34f else 0.2f),
                        radius = baseR * if (isSelected) pulse * 1.15f else pulse * 0.95f,
                        center = Offset(sx, sy)
                    )
                    // Core dot
                    drawCircle(
                        color = dotColor,
                        radius = baseR,
                        center = Offset(sx, sy)
                    )
                    if (isSelected) {
                        drawCircle(
                            color = FoamWhite,
                            radius = baseR + 3f,
                            center = Offset(sx, sy),
                            style = Stroke(width = 2.5f)
                        )
                    }
                }
            }

            // Legend Pill Top-Start
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = OceanNightDeep.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, OceanGlassBorder),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("הים התיכון · לחץ על חוף", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            StatusDot(NeonSeafoam, 6.dp)
                            Text("4–5★", style = MaterialTheme.typography.labelSmall, color = MistGray)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            StatusDot(com.example.ui.theme.SunsetAmber, 6.dp)
                            Text("3★", style = MaterialTheme.typography.labelSmall, color = MistGray)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            StatusDot(com.example.ui.theme.CoralAlert, 6.dp)
                            Text("1–2★", style = MaterialTheme.typography.labelSmall, color = MistGray)
                        }
                    }
                }
            }
        }

        // Interactive Selected Spot Preview Strip
        val selectedForecast = forecasts[selectedSpot.id]
        val previewHour = selectedForecast?.days?.firstOrNull()?.hours?.firstOrNull { it.hourOfDay == currentHour }
            ?: selectedForecast?.hourly?.firstOrNull()

        Surface(
            color = OceanNightSurface.copy(alpha = 0.92f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = selectedSpot.nameHe,
                            style = MaterialTheme.typography.titleMedium,
                            color = FoamWhite
                        )
                        if (previewHour != null) {
                            StarRatingBadge(
                                stars = previewHour.stars,
                                isStorm = previewHour.isStormWarning,
                                compact = true,
                                onClick = { onStarClick(selectedSpot, previewHour) },
                                modifier = Modifier.testTag("map_preview_star_badge")
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    if (previewHour != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Waves, null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                                Text(
                                    "${"%.1f".format(previewHour.effectiveWaveHeightM)} מ׳ (${previewHour.bodyScale.shortHe})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FoamWhite
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Air, null, tint = NeonSeafoam, modifier = Modifier.size(15.dp))
                                Text(
                                    "${previewHour.windSpeedKn.roundToInt()} קשר ${SurfScoringEngine.degreesToHebrewDirection(previewHour.windDirectionDeg)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MistGray
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "${selectedSpot.subNameHe} · טוען נתונים חיים...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MistGray
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onOpenSpotDetails(selectedSpot) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonSeafoam,
                        contentColor = OceanNightDeep
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("map_open_spot_button")
                ) {
                    Text("לתחזית", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
