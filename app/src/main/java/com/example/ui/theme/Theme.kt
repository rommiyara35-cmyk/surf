package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val GalIsraelDarkColorScheme = darkColorScheme(
    primary = NeonSeafoam,
    onPrimary = OceanNightDeep,
    primaryContainer = OceanNightElevated,
    onPrimaryContainer = NeonSeafoam,
    secondary = ElectricCyan,
    onSecondary = OceanNightDeep,
    secondaryContainer = OceanNightSurface,
    onSecondaryContainer = ElectricCyan,
    tertiary = SunsetAmber,
    onTertiary = OceanNightDeep,
    tertiaryContainer = SunsetAmberDim,
    onTertiaryContainer = SunsetAmber,
    background = OceanNightDeep,
    onBackground = FoamWhite,
    surface = OceanNightMid,
    onSurface = FoamWhite,
    surfaceVariant = OceanNightSurface,
    onSurfaceVariant = MistGray,
    outline = OceanGlassBorder,
    outlineVariant = DividerOcean,
    error = CoralAlert,
    onError = FoamWhite,
    errorContainer = CoralAlertDim,
    onErrorContainer = CoralAlert
)

val GalIsraelShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun GalIsraelTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = GalIsraelDarkColorScheme,
            typography = AppTypography,
            shapes = GalIsraelShapes,
            content = content
        )
    }
}
