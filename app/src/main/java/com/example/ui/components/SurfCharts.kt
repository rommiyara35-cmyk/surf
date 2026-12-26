package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.model.DailySummary
import com.example.data.model.HourlySurfPoint
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepSlateText
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FoamWhite
import com.example.ui.theme.MistGray
import com.example.ui.theme.NeonSeafoam
import com.example.ui.theme.SunsetAmber
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun TideCurveCard(
    day: DailySummary,
    selectedHour: Int,
    modifier: Modifier = Modifier
) {
    val activePoint = day.hours.firstOrNull { it.hourOfDay == selectedHour }
    val nowHour = if (day.dayIndex == 0) {
        Calendar.getInstance(TimeZone.getTimeZone("Asia/Jerusalem")).get(Calendar.HOUR_OF_DAY)
    } else null

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "עקומת גאות ושפל",
                    style = MaterialTheme.typography.titleSmall,
                    color = FoamWhite
                )
                Text(
                    text = activePoint?.let { "${it.tidePhase.labelHe} · ${it.tidePhase.impactHe}" }
                        ?: "מפלס ים ממוצע (MSL)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MistGray
                )
            }
            activePoint?.let {
                Text(
                    text = "${"%.2f".format(it.seaLevelMsl)} מ׳",
                    style = MaterialTheme.typography.titleSmall,
                    color = ElectricCyan
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        val points = day.hours.sortedBy { it.hourOfDay }
        if (points.size >= 2) {
            val minT = points.minOf { it.seaLevelMsl }
            val maxT = points.maxOf { it.seaLevelMsl }
            val span = (maxT - minT).coerceAtLeast(0.08)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                val w = size.width
                val h = size.height
                val padTop = 14f
                val padBot = 16f
                val usableH = h - padTop - padBot

                val linePath = Path()
                val fillPath = Path()
                points.forEachIndexed { idx, pt ->
                    val x = (pt.hourOfDay / 23f) * w
                    val normY = ((pt.seaLevelMsl - minT) / span).toFloat().coerceIn(0f, 1f)
                    val y = padTop + (1f - normY) * usableH
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo(w, h)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(ElectricCyan.copy(alpha = 0.34f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = ElectricCyan,
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )

                // "עכשיו" marker on today
                nowHour?.let { nh ->
                    val nx = (nh / 23f) * w
                    drawLine(
                        color = SunsetAmber.copy(alpha = 0.85f),
                        start = Offset(nx, 4f),
                        end = Offset(nx, h),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                }

                // Selected scrubbed hour dot
                activePoint?.let { pt ->
                    val sx = (pt.hourOfDay / 23f) * w
                    val normY = ((pt.seaLevelMsl - minT) / span).toFloat().coerceIn(0f, 1f)
                    val sy = padTop + (1f - normY) * usableH
                    drawCircle(color = NeonSeafoam.copy(alpha = 0.3f), radius = 12f, center = Offset(sx, sy))
                    drawCircle(color = NeonSeafoam, radius = 5.5f, center = Offset(sx, sy))
                }
            }

            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("00:00", style = MaterialTheme.typography.labelSmall, color = DeepSlateText)
                    if (nowHour != null) {
                        Text("קו כתום: עכשיו (%02d:00)".format(nowHour), style = MaterialTheme.typography.labelSmall, color = SunsetAmber)
                    }
                    Text("23:00", style = MaterialTheme.typography.labelSmall, color = DeepSlateText)
                }
            }
        }
    }
}

@Composable
fun WaveAndWind24hChartCard(
    day: DailySummary,
    selectedHour: Int,
    modifier: Modifier = Modifier
) {
    val points = day.hours.sortedBy { it.hourOfDay }
    if (points.size < 2) return

    val maxWave = max(1.8, points.maxOf { it.effectiveWaveHeightM } * 1.18)
    val maxWind = max(18.0, points.maxOf { it.windGustsKn } * 1.15)

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "גרף גלים ורוח (24 שעות)",
                style = MaterialTheme.typography.titleSmall,
                color = FoamWhite
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusDot(NeonSeafoam, 7.dp)
                    Text("גל (מ׳)", style = MaterialTheme.typography.labelSmall, color = MistGray)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusDot(SunsetAmber, 7.dp)
                    Text("רוח (קשר)", style = MaterialTheme.typography.labelSmall, color = MistGray)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
        ) {
            val w = size.width
            val h = size.height
            val padTop = 12f
            val padBot = 12f
            val usableH = h - padTop - padBot

            // Subtle horizontal grid lines
            for (i in 0..2) {
                val gy = padTop + (usableH * i / 2f)
                drawLine(
                    color = FoamWhite.copy(alpha = 0.08f),
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 1f
                )
            }

            // Wave height area + line
            val waveLine = Path()
            val waveFill = Path()
            val windLine = Path()

            points.forEachIndexed { idx, pt ->
                val x = (pt.hourOfDay / 23f) * w
                val wy = padTop + (1f - (pt.effectiveWaveHeightM / maxWave).toFloat().coerceIn(0f, 1f)) * usableH
                val winy = padTop + (1f - (pt.windSpeedKn / maxWind).toFloat().coerceIn(0f, 1f)) * usableH
                if (idx == 0) {
                    waveLine.moveTo(x, wy)
                    waveFill.moveTo(x, h)
                    waveFill.lineTo(x, wy)
                    windLine.moveTo(x, winy)
                } else {
                    waveLine.lineTo(x, wy)
                    waveFill.lineTo(x, wy)
                    windLine.lineTo(x, winy)
                }
            }
            waveFill.lineTo(w, h)
            waveFill.close()

            drawPath(
                path = waveFill,
                brush = Brush.verticalGradient(
                    colors = listOf(NeonSeafoam.copy(alpha = 0.28f), Color.Transparent)
                )
            )
            drawPath(
                path = waveLine,
                color = NeonSeafoam,
                style = Stroke(width = 3.2f, cap = StrokeCap.Round)
            )
            drawPath(
                path = windLine,
                color = SunsetAmber,
                style = Stroke(width = 2.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
            )

            // Selected scrubbed hour vertical cursor
            val sx = (selectedHour / 23f) * w
            drawLine(
                color = FoamWhite.copy(alpha = 0.5f),
                start = Offset(sx, 0f),
                end = Offset(sx, h),
                strokeWidth = 1.8f
            )
            points.firstOrNull { it.hourOfDay == selectedHour }?.let { pt ->
                val wy = padTop + (1f - (pt.effectiveWaveHeightM / maxWave).toFloat().coerceIn(0f, 1f)) * usableH
                drawCircle(color = NeonSeafoam, radius = 6f, center = Offset(sx, wy))
            }
        }

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("מקס׳ גל: ${"%.1f".format(day.maxWaveM)} מ׳", style = MaterialTheme.typography.labelSmall, color = NeonSeafoam)
            Text("ממוצע רוח: ${day.avgWindKn.roundToInt()} קשר", style = MaterialTheme.typography.labelSmall, color = SunsetAmber)
        }
    }
}

@Composable
fun MultiWeekTrendChart(
    days: List<DailySummary>,
    selectedDayIndex: Int,
    modifier: Modifier = Modifier
) {
    if (days.size < 2) return
    val maxWave = max(1.8, days.maxOf { it.maxWaveM } * 1.15)

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("מגמת 16 ימים (גובה שיא ודירוג)", style = MaterialTheme.typography.titleSmall, color = FoamWhite)
            Text("קו מקווקו = מעבר למגמה", style = MaterialTheme.typography.labelSmall, color = SunsetAmber)
        }
        Spacer(Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
        ) {
            val w = size.width
            val h = size.height
            val padTop = 14f
            val padBot = 16f
            val usableH = h - padTop - padBot
            val count = days.size
            val slotW = w / count.toFloat()

            // Divider after Day 7 (index 6 -> 7)
            if (count > 7) {
                val divX = slotW * 7f
                drawLine(
                    color = SunsetAmber.copy(alpha = 0.7f),
                    start = Offset(divX, 4f),
                    end = Offset(divX, h),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                )
            }

            // Trend path & colored bars
            val linePath = Path()
            days.forEachIndexed { idx, d ->
                val cx = slotW * (idx + 0.5f)
                val norm = (d.maxWaveM / maxWave).toFloat().coerceIn(0.06f, 1f)
                val barTop = padTop + (1f - norm) * usableH
                val c = starColor(d.peakStars, d.hasStormWarning)

                // Bar
                val barWidth = (slotW * 0.46f).coerceIn(8f, 24f)
                drawLine(
                    color = if (idx == selectedDayIndex) c else c.copy(alpha = 0.52f),
                    start = Offset(cx, h - padBot),
                    end = Offset(cx, barTop),
                    strokeWidth = barWidth,
                    cap = StrokeCap.Round
                )

                if (idx == 0) linePath.moveTo(cx, barTop) else linePath.lineTo(cx, barTop)
            }

            drawPath(
                path = linePath,
                color = ElectricCyan.copy(alpha = 0.85f),
                style = Stroke(width = 2.5f, cap = StrokeCap.Round)
            )
        }

        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("ימים 1–7: הצלבה מלאה (אמינות גבוהה)", style = MaterialTheme.typography.labelSmall, color = NeonSeafoam)
                Text("ימים 8–16: מגמה בלבד", style = MaterialTheme.typography.labelSmall, color = SunsetAmber)
            }
        }
    }
}
