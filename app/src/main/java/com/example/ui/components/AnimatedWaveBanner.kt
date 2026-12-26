package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.HourlySurfPoint
import com.example.data.model.SurfSpot
import com.example.data.model.WindQualityType
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FoamWhite
import com.example.ui.theme.MistGray
import com.example.ui.theme.NeonSeafoam
import com.example.ui.theme.OceanGlassBorder
import com.example.ui.theme.OceanNightDeep
import com.example.ui.theme.OceanNightMid
import com.example.ui.theme.SunsetAmber
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun AnimatedWaveBanner(
    spot: SurfSpot,
    hour: HourlySurfPoint,
    onStarClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val targetWaveNorm = (hour.effectiveWaveHeightM / 2.2).toFloat().coerceIn(0.08f, 1f)
    val animatedWaveNorm by animateFloatAsState(
        targetValue = targetWaveNorm,
        animationSpec = tween(420),
        label = "waveNorm"
    )
    val isChoppy = hour.windType == WindQualityType.ONSHORE_CHOP ||
        hour.windType == WindQualityType.LIGHT_ONSHORE ||
        hour.windType == WindQualityType.STORM
    val isGlassy = hour.windType == WindQualityType.GLASSY ||
        hour.windType == WindQualityType.OFFSHORE

    val speedMs = when {
        hour.isStormWarning -> 1700
        isChoppy -> 2400
        isGlassy -> 5200
        else -> 3600
    }

    val infinite = rememberInfiniteTransition(label = "oceanWaves")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(speedMs, easing = LinearEasing)),
        label = "wavePhase"
    )
    val lightningPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Restart),
        label = "lightning"
    )

    val accentColor = starColor(hour.stars, hour.isStormWarning)
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        if (hour.isStormWarning) Color(0xFF1F1224) else OceanNightDeep,
                        OceanNightMid,
                        Color(0xFF06253A)
                    )
                )
            )
            .border(BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)), shape)
    ) {
        // Dynamic Animated Wave Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle moon / coastal horizon glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.2f, h * 0.26f),
                    radius = w * 0.42f
                ),
                center = Offset(w * 0.2f, h * 0.26f),
                radius = w * 0.42f
            )

            val baseAmp = (10f + animatedWaveNorm * 34f)
            val chopFactor = if (isChoppy) (0.28f + (hour.windSpeedKn.toFloat() / 35f).coerceIn(0f, 0.5f)) else 0f

            // Back swell layer
            val backPath = Path()
            val backBaseY = h * (0.76f - animatedWaveNorm * 0.14f)
            backPath.moveTo(0f, h)
            val step = 10f
            var x = 0f
            while (x <= w + step) {
                val t = x / w
                val primary = sin(t * 2.2 * PI - phase * 0.85).toFloat() * baseAmp * 0.72f
                val ripple = if (chopFactor > 0f) {
                    sin(t * 14.0 * PI + phase * 2.2).toFloat() * baseAmp * chopFactor * 0.4f
                } else 0f
                val y = backBaseY - primary - ripple
                backPath.lineTo(x, y)
                x += step
            }
            backPath.lineTo(w, h)
            backPath.close()

            drawPath(
                path = backPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ElectricCyan.copy(alpha = 0.26f),
                        OceanNightDeep.copy(alpha = 0.85f)
                    ),
                    startY = backBaseY - baseAmp,
                    endY = h
                )
            )

            // Front active wave crest layer
            val frontPath = Path()
            val crestStrokePath = Path()
            val frontBaseY = h * (0.83f - animatedWaveNorm * 0.16f)
            frontPath.moveTo(0f, h)
            x = 0f
            var first = true
            while (x <= w + step) {
                val t = x / w
                val swell = sin(t * 1.9 * PI + phase).toFloat()
                // Steeper crest as wave height increases
                val steep = if (swell > 0f) swell * (1f + animatedWaveNorm * 0.42f) else swell * 0.78f
                val chop = if (chopFactor > 0f) {
                    sin(t * 18.0 * PI - phase * 2.7).toFloat() * baseAmp * chopFactor * 0.55f
                } else 0f
                val y = frontBaseY - steep * baseAmp - chop
                frontPath.lineTo(x, y)
                if (first) {
                    crestStrokePath.moveTo(x, y)
                    first = false
                } else {
                    crestStrokePath.lineTo(x, y)
                }
                x += step
            }
            frontPath.lineTo(w, h)
            frontPath.close()

            drawPath(
                path = frontPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.42f),
                        OceanNightMid.copy(alpha = 0.92f)
                    ),
                    startY = frontBaseY - baseAmp * 1.3f,
                    endY = h
                )
            )

            drawPath(
                path = crestStrokePath,
                color = accentColor.copy(alpha = 0.9f),
                style = Stroke(width = if (isGlassy) 3.5f else 2.5f, cap = StrokeCap.Round)
            )

            // Rain & subtle lightning effect during storm codes / rain
            if (hour.isStormWarning || hour.precipitationMm >= 0.4) {
                val rainCount = if (hour.isStormWarning) 28 else 14
                for (i in 0 until rainCount) {
                    val rx = ((i * 53 + (phase * 40).toInt()) % w.toInt()).toFloat()
                    val ry = ((i * 37 + (phase * 95).toInt()) % (h * 0.78f).toInt()).toFloat()
                    drawLine(
                        color = FoamWhite.copy(alpha = 0.22f),
                        start = Offset(rx, ry),
                        end = Offset(rx - 7f, ry + 18f),
                        strokeWidth = 1.5f
                    )
                }
            }

            if (hour.isStormWarning && lightningPulse in 0.84f..0.91f) {
                // Flash + stylized lightning bolt
                drawRect(color = CoralAlert.copy(alpha = 0.14f))
                val bx = w * 0.18f
                val bolt = Path().apply {
                    moveTo(bx, 10f)
                    lineTo(bx - 12f, 44f)
                    lineTo(bx + 2f, 44f)
                    lineTo(bx - 16f, 84f)
                }
                drawPath(
                    path = bolt,
                    color = SunsetAmber,
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                )
            }
        }

        // Foreground Live Telemetry Overlay
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = OceanNightDeep.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, OceanGlassBorder)
                        ) {
                            Text(
                                text = "%02d:00 · %s".format(hour.hourOfDay, spot.region.labelHe),
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (hour.isShelteredAngle) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SunsetAmber.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, SunsetAmber.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "הצללת מפרץ פעילה",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SunsetAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${"%.1f".format(hour.effectiveWaveHeightM)} מ׳",
                            style = MaterialTheme.typography.displayLarge,
                            color = FoamWhite
                        )
                        Text(
                            text = hour.bodyScale.labelHe,
                            style = MaterialTheme.typography.titleMedium,
                            color = accentColor,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }

                    Text(
                        text = "סוואל פתוח ${"%.1f".format(hour.offshoreSwellHeightM)} מ׳ · פריוד ${"%.1f".format(hour.wavePeakPeriodSec)}s · ${hour.tidePhase.labelHe}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MistGray
                    )
                }

                StarRatingBadge(
                    stars = hour.stars,
                    isStorm = hour.isStormWarning,
                    showTapHint = true,
                    onClick = onStarClick,
                    modifier = Modifier.testTag("hero_star_rating_badge")
                )
            }

            // Bottom wind explanation pill inside wave banner
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (hour.safetyBadgeHe != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CoralAlert.copy(alpha = 0.92f)
                    ) {
                        Text(
                            text = hour.safetyBadgeHe,
                            style = MaterialTheme.typography.labelLarge,
                            color = FoamWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OceanNightDeep.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, OceanGlassBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = hour.windExplanationHe,
                            style = MaterialTheme.typography.bodySmall,
                            color = FoamWhite,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${hour.windSpeedKn.roundToInt()} קשר",
                            style = MaterialTheme.typography.labelLarge,
                            color = accentColor
                        )
                    }
                }
            }
        }
    }
}
