package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BodyScaleLevel
import com.example.data.model.HourlySurfPoint
import com.example.data.model.SurfSpot
import com.example.data.model.WindQualityType
import com.example.domain.SurfScoringEngine
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepSlateText
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FoamWhite
import com.example.ui.theme.MistGray
import com.example.ui.theme.NeonSeafoam
import com.example.ui.theme.OceanNightSurface
import com.example.ui.theme.SunsetAmber
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BodyScaleVisualizerCard(
    hour: HourlySurfPoint,
    modifier: Modifier = Modifier
) {
    val animatedFill by animateFloatAsState(
        targetValue = hour.bodyScale.fillFraction,
        animationSpec = tween(420),
        label = "bodyScaleFill"
    )
    val accent = starColor(hour.stars, hour.isStormWarning)

    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = "גובה יחסית לגולש",
            style = MaterialTheme.typography.titleSmall,
            color = FoamWhite
        )
        Text(
            text = "${hour.bodyScale.labelHe} (${hour.bodyScale.rangeLabel})",
            style = MaterialTheme.typography.labelMedium,
            color = accent
        )
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Surfer Silhouette + Animated Wave Level
            Canvas(
                modifier = Modifier
                    .width(78.dp)
                    .height(132.dp)
            ) {
                val w = size.width
                val h = size.height
                val waterTopY = h * (1f - animatedFill.coerceIn(0.06f, 0.96f))

                // Translucent rising wave column behind silhouette
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.42f),
                            ElectricCyan.copy(alpha = 0.14f)
                        ),
                        startY = waterTopY,
                        endY = h
                    ),
                    topLeft = Offset(0f, waterTopY),
                    size = Size(w, h - waterTopY)
                )

                // Horizontal water crest line
                drawLine(
                    color = accent,
                    start = Offset(0f, waterTopY),
                    end = Offset(w, waterTopY),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )

                // Clean Surfer Silhouette (head, torso, arms, legs, surfboard)
                val cx = w * 0.52f
                val silColor = FoamWhite.copy(alpha = 0.92f)
                // Head
                drawCircle(color = silColor, radius = 9.5f, center = Offset(cx, h * 0.15f))
                // Neck + Torso
                drawLine(
                    color = silColor,
                    start = Offset(cx, h * 0.23f),
                    end = Offset(cx, h * 0.56f),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
                // Arms (balanced surf stance)
                drawLine(
                    color = silColor,
                    start = Offset(cx - 18f, h * 0.36f),
                    end = Offset(cx + 18f, h * 0.30f),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
                // Left & Right Legs
                drawLine(
                    color = silColor,
                    start = Offset(cx - 2f, h * 0.56f),
                    end = Offset(cx - 12f, h * 0.90f),
                    strokeWidth = 6.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = silColor,
                    start = Offset(cx + 2f, h * 0.56f),
                    end = Offset(cx + 13f, h * 0.90f),
                    strokeWidth = 6.5f,
                    cap = StrokeCap.Round
                )
                // Surfboard underfoot
                drawLine(
                    color = NeonSeafoam,
                    start = Offset(cx - 24f, h * 0.94f),
                    end = Offset(cx + 24f, h * 0.92f),
                    strokeWidth = 4.5f,
                    cap = StrokeCap.Round
                )
            }

            Spacer(Modifier.width(8.dp))

            // Scale markers from overhead down to ankle
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val levels = listOf(
                    BodyScaleLevel.OVERHEAD,
                    BodyScaleLevel.HEAD,
                    BodyScaleLevel.SHOULDER,
                    BodyScaleLevel.CHEST,
                    BodyScaleLevel.WAIST,
                    BodyScaleLevel.KNEE,
                    BodyScaleLevel.ANKLE
                )
                levels.forEach { lvl ->
                    val active = lvl == hour.bodyScale
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        StatusDot(
                            color = if (active) accent else DeepSlateText.copy(alpha = 0.45f),
                            size = if (active) 7.dp else 5.dp
                        )
                        Text(
                            text = lvl.shortHe,
                            style = if (active) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelSmall,
                            color = if (active) FoamWhite else DeepSlateText,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DualCompassDialCard(
    spot: SurfSpot,
    hour: HourlySurfPoint,
    modifier: Modifier = Modifier
) {
    val animatedSwellDeg by animateFloatAsState(
        targetValue = hour.swellDirectionDeg.toFloat(),
        animationSpec = tween(480),
        label = "swellDeg"
    )
    val animatedWindDeg by animateFloatAsState(
        targetValue = hour.windDirectionDeg.toFloat(),
        animationSpec = tween(480),
        label = "windDeg"
    )
    val windColor = when (hour.windType) {
        WindQualityType.GLASSY, WindQualityType.OFFSHORE -> NeonSeafoam
        WindQualityType.CROSS_OFFSHORE, WindQualityType.CROSS, WindQualityType.LIGHT_ONSHORE -> SunsetAmber
        WindQualityType.ONSHORE_CHOP, WindQualityType.STORM -> CoralAlert
    }

    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = "מצפן סוואל ורוח",
            style = MaterialTheme.typography.titleSmall,
            color = FoamWhite
        )
        Text(
            text = "${hour.windType.labelHe} · חוף ${spot.beachFacingDeg}°",
            style = MaterialTheme.typography.labelMedium,
            color = windColor
        )
        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(116.dp)) {
                val r = size.minDimension * 0.44f
                val c = center

                // Base compass ring
                drawCircle(
                    color = OceanNightSurface.copy(alpha = 0.85f),
                    radius = r,
                    center = c
                )
                drawCircle(
                    color = FoamWhite.copy(alpha = 0.16f),
                    radius = r,
                    center = c,
                    style = Stroke(width = 2f)
                )

                // Shaded bay / headland shelter arc (e.g. Rosh HaCarmel & Haifa Port for Kiryat Haim)
                spot.shelteredFromDegRange?.let { range ->
                    val startCanvasDeg = range.first - 90f
                    val sweep = ((range.last - range.first + 360) % 360).toFloat()
                    drawArc(
                        color = SunsetAmber.copy(alpha = 0.28f),
                        startAngle = startCanvasDeg,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = Offset(c.x - r, c.y - r),
                        size = Size(r * 2, r * 2)
                    )
                }

                // Beach coastline orientation line (perpendicular to beachFacingDeg)
                val coastRad = Math.toRadians((spot.beachFacingDeg + 90.0) - 90.0)
                val dx = cos(coastRad).toFloat() * r * 0.92f
                val dy = sin(coastRad).toFloat() * r * 0.92f
                drawLine(
                    color = MistGray.copy(alpha = 0.55f),
                    start = Offset(c.x - dx, c.y - dy),
                    end = Offset(c.x + dx, c.y + dy),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )

                // Incoming Swell Arrow (from swellDirectionDeg towards center)
                drawIncomingArrow(
                    center = c,
                    radius = r,
                    fromDeg = animatedSwellDeg,
                    color = ElectricCyan,
                    strokeWidth = 5f
                )

                // Live Wind Arrow (from windDirectionDeg towards center)
                drawIncomingArrow(
                    center = c,
                    radius = r * 0.86f,
                    fromDeg = animatedWindDeg,
                    color = windColor,
                    strokeWidth = 4f
                )

                // Center hub
                drawCircle(color = FoamWhite, radius = 4.5f, center = c)
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusDot(ElectricCyan, 6.dp)
                Text(
                    text = "סוואל ${hour.swellDirectionDeg.roundToInt()}° ${SurfScoringEngine.degreesToShortCompass(hour.swellDirectionDeg)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MistGray
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusDot(windColor, 6.dp)
                Text(
                    text = "רוח ${hour.windDirectionDeg.roundToInt()}°",
                    style = MaterialTheme.typography.labelSmall,
                    color = MistGray
                )
            }
        }
    }
}

private fun DrawScope.drawIncomingArrow(
    center: Offset,
    radius: Float,
    fromDeg: Float,
    color: Color,
    strokeWidth: Float
) {
    // 0° = North = -90° in Canvas coordinates
    val rad = Math.toRadians((fromDeg - 90.0))
    val outer = Offset(
        x = center.x + cos(rad).toFloat() * radius,
        y = center.y + sin(rad).toFloat() * radius
    )
    val tip = Offset(
        x = center.x + cos(rad).toFloat() * (radius * 0.22f),
        y = center.y + sin(rad).toFloat() * (radius * 0.22f)
    )
    drawLine(
        color = color,
        start = outer,
        end = tip,
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
    // Arrowhead pointing toward center
    val headLen = 11f
    val leftRad = rad - 0.55
    val rightRad = rad + 0.55
    val headPath = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(tip.x + cos(leftRad).toFloat() * headLen, tip.y + sin(leftRad).toFloat() * headLen)
        moveTo(tip.x, tip.y)
        lineTo(tip.x + cos(rightRad).toFloat() * headLen, tip.y + sin(rightRad).toFloat() * headLen)
    }
    drawPath(headPath, color = color, style = Stroke(width = strokeWidth * 0.85f, cap = StrokeCap.Round))
}
