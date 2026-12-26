package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarHalf
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.SessionVerdict
import com.example.data.model.SurfRegion
import com.example.data.model.VerdictSeverity
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralAlertDim
import com.example.ui.theme.DeepSlateText
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FoamWhite
import com.example.ui.theme.MistGray
import com.example.ui.theme.NeonSeafoam
import com.example.ui.theme.NeonSeafoamDim
import com.example.ui.theme.OceanGlassBorder
import com.example.ui.theme.OceanGlassFill
import com.example.ui.theme.OceanNightDeep
import com.example.ui.theme.OceanNightElevated
import com.example.ui.theme.OceanNightMid
import com.example.ui.theme.OceanNightSurface
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.SunsetAmberDim

fun starColor(stars: Double, isStorm: Boolean = false): Color = when {
    isStorm -> CoralAlert
    stars >= 4.0 -> NeonSeafoam
    stars >= 3.0 -> SunsetAmber
    else -> CoralAlert
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentBorder: Color = OceanGlassBorder,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        OceanGlassFill,
                        OceanNightMid.copy(alpha = 0.88f)
                    )
                )
            )
            .border(BorderStroke(1.dp, accentBorder), shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun StarRatingBadge(
    stars: Double,
    isStorm: Boolean = false,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showTapHint: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val color = starColor(stars, isStorm)
    val isEpic = !isStorm && stars >= 4.0
    val infinite = rememberInfiniteTransition(label = "starGlow")
    val glowAlpha by infinite.animateFloat(
        initialValue = if (isEpic) 0.22f else 0.12f,
        targetValue = if (isEpic) 0.55f else 0.16f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "glowAlpha"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier
                .drawBehind {
                    if (isEpic || isStorm) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(color.copy(alpha = glowAlpha), Color.Transparent),
                                center = center,
                                radius = size.maxDimension * 0.72f
                            )
                        )
                    }
                }
                .clip(RoundedCornerShape(50))
                .background(color.copy(alpha = 0.16f))
                .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(50))
                .padding(
                    horizontal = if (compact) 8.dp else 12.dp,
                    vertical = if (compact) 4.dp else 6.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (compact) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "דירוג $stars כוכבים — לחץ להסבר",
                    tint = color,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "%.1f".format(java.util.Locale.US, stars),
                    style = MaterialTheme.typography.labelLarge,
                    color = color
                )
            } else {
                val full = stars.toInt()
                val half = (stars - full) >= 0.5
                for (i in 1..5) {
                    val icon = when {
                        i <= full -> Icons.Rounded.Star
                        i == full + 1 && half -> Icons.Rounded.StarHalf
                        else -> Icons.Rounded.StarOutline
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "%.1f★".format(java.util.Locale.US, stars),
                    style = MaterialTheme.typography.labelLarge,
                    color = FoamWhite
                )
            }
        }
        if (showTapHint && onClick != null) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = "לחץ להסבר גלישה",
                style = MaterialTheme.typography.labelSmall,
                color = color.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
fun VerdictStampCard(
    verdict: SessionVerdict,
    agreementPct: Int,
    wetsuitTagHe: String,
    seaTempC: Double,
    modifier: Modifier = Modifier
) {
    val (accent, bg) = when (verdict.severity) {
        VerdictSeverity.EPIC -> NeonSeafoam to NeonSeafoamDim
        VerdictSeverity.SOLID -> SunsetAmber to SunsetAmberDim
        VerdictSeverity.MEH -> CoralAlert to CoralAlertDim
        VerdictSeverity.FLAT -> ElectricCyan to OceanNightSurface
        VerdictSeverity.DANGER -> CoralAlert to CoralAlertDim
    }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        accentBorder = accent.copy(alpha = 0.55f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "להיכנס או לוותר?",
                    style = MaterialTheme.typography.labelMedium,
                    color = MistGray
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = verdict.stampHe,
                    style = MaterialTheme.typography.headlineSmall,
                    color = accent,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = verdict.subtitleHe,
                    style = MaterialTheme.typography.bodySmall,
                    color = FoamWhite.copy(alpha = 0.9f)
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = bg,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "התאמת מודלים $agreementPct%",
                        style = MaterialTheme.typography.labelSmall,
                        color = FoamWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = OceanNightElevated.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, OceanGlassBorder)
                ) {
                    Text(
                        text = "$wetsuitTagHe · ${"%.1f".format(seaTempC)}°C",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun RegionFilterRow(
    selectedRegion: SurfRegion,
    onSelectRegion: (SurfRegion) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        items(SurfRegion.entries) { region ->
            val selected = region == selectedRegion
            Surface(
                shape = RoundedCornerShape(50),
                color = if (selected) NeonSeafoam else OceanNightSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, if (selected) NeonSeafoam else OceanGlassBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelectRegion(region) }
                    .testTag("region_chip_${region.name.lowercase()}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = region.labelHe,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) OceanNightDeep else MistGray
                    )
                }
            }
        }
    }
}

@Composable
fun WaveShimmerLoader(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "shimmer")
    val shift by infinite.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "shimmerShift"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            OceanNightSurface.copy(alpha = 0.55f),
            ElectricCyan.copy(alpha = 0.18f),
            NeonSeafoam.copy(alpha = 0.22f),
            OceanNightSurface.copy(alpha = 0.55f)
        ),
        start = Offset(shift, 0f),
        end = Offset(shift + 320f, 180f)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(brush)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(brush)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(170.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(brush)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(170.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(brush)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(brush)
        )
        Text(
            text = "מצליב 6 מודלי ים ו-6 מודלי רוח מ-Open-Meteo...",
            style = MaterialTheme.typography.bodySmall,
            color = DeepSlateText,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = FoamWhite
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MistGray
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun StatusDot(color: Color, size: Dp = 8.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}
