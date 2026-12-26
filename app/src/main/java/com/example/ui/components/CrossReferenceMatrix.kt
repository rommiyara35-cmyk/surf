package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.HourlySurfPoint
import com.example.data.model.MarineModelHour
import com.example.data.model.MarineModelId
import com.example.data.model.WeatherModelId
import com.example.domain.SurfScoringEngine
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepSlateText
import com.example.ui.theme.DividerOcean
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FoamWhite
import com.example.ui.theme.MistGray
import com.example.ui.theme.NeonSeafoam
import com.example.ui.theme.OceanGlassBorder
import com.example.ui.theme.OceanNightDeep
import com.example.ui.theme.OceanNightElevated
import com.example.ui.theme.OceanNightSurface
import com.example.ui.theme.SunsetAmber
import kotlin.math.roundToInt

@Composable
fun CrossReferenceMatrixSection(
    hour: HourlySurfPoint,
    modifier: Modifier = Modifier
) {
    var showOffshoreMarine by remember { mutableStateOf(false) }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cross_reference_matrix"),
        accentBorder = ElectricCyan.copy(alpha = 0.42f),
        contentPadding = PaddingValues(14.dp)
    ) {
        SectionHeader(
            title = "לוח הצלבת מודלים",
            subtitle = "שעה %02d:00 · כל המודלים והמדדים צד-לצד".format(hour.hourOfDay)
        )

        Spacer(Modifier.height(12.dp))

        // Prominent Model Spread ("פער בין המודלים") Indicator
        ModelSpreadBanner(hour = hour)

        Spacer(Modifier.height(14.dp))

        // Beach vs Offshore toggle for Marine Matrix
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "מודלי ים (6 מודלים)",
                style = MaterialTheme.typography.titleSmall,
                color = ElectricCyan
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(OceanNightDeep.copy(alpha = 0.85f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ToggleChipSmall(
                    label = "נקודת חוף",
                    selected = !showOffshoreMarine,
                    onClick = { showOffshoreMarine = false }
                )
                ToggleChipSmall(
                    label = "ים פתוח (0.15°W)",
                    selected = showOffshoreMarine,
                    onClick = { showOffshoreMarine = true }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        val marineMap: Map<MarineModelId, MarineModelHour> =
            if (showOffshoreMarine) hour.offshoreModels else hour.marineModels

        MarineMatrixTable(marineMap = marineMap)

        Spacer(Modifier.height(16.dp))

        Text(
            text = "מודלי רוח ומזג אוויר (6 מודלים)",
            style = MaterialTheme.typography.titleSmall,
            color = NeonSeafoam
        )
        Spacer(Modifier.height(8.dp))

        WeatherMatrixTable(hour = hour)

        Spacer(Modifier.height(6.dp))
        Text(
            text = "סימן \"—\" מציין שהמודל אינו מפרסם את המשתנה לשעה זו. גלול אופקית לצפייה בכל המודלים.",
            style = MaterialTheme.typography.labelSmall,
            color = DeepSlateText
        )
    }
}

@Composable
private fun ToggleChipSmall(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) ElectricCyan else Color.Transparent,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) OceanNightDeep else MistGray,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ModelSpreadBanner(hour: HourlySurfPoint) {
    val spread = hour.spread
    val waveColor = when {
        spread.waveAgreementPct >= 80 -> NeonSeafoam
        spread.waveAgreementPct >= 60 -> SunsetAmber
        else -> CoralAlert
    }
    val windColor = when {
        spread.windAgreementPct >= 80 -> NeonSeafoam
        spread.windAgreementPct >= 60 -> SunsetAmber
        else -> CoralAlert
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(OceanNightDeep.copy(alpha = 0.72f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "פער בין המודלים",
            style = MaterialTheme.typography.labelLarge,
            color = FoamWhite
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SpreadPill(
                label = "גובה גל",
                rangeText = if (spread.waveMin != null && spread.waveMax != null) {
                    "${"%.2f".format(spread.waveMin)}–${"%.2f".format(spread.waveMax)} מ׳"
                } else "—",
                agreementPct = spread.waveAgreementPct,
                accent = waveColor,
                modifier = Modifier.weight(1f)
            )
            SpreadPill(
                label = "מהירות רוח",
                rangeText = if (spread.windMin != null && spread.windMax != null) {
                    "${spread.windMin.roundToInt()}–${spread.windMax.roundToInt()} קשר"
                } else "—",
                agreementPct = spread.windAgreementPct,
                accent = windColor,
                modifier = Modifier.weight(1f)
            )
        }
        spread.disagreementNoteHe?.let { note ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SunsetAmber.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SunsetAmber.copy(alpha = 0.4f))
            ) {
                Text(
                    text = "⚠️ $note",
                    style = MaterialTheme.typography.bodySmall,
                    color = SunsetAmber,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun SpreadPill(
    label: String,
    rangeText: String,
    agreementPct: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(OceanNightSurface.copy(alpha = 0.7f))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MistGray)
            Text(
                text = "$agreementPct%",
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = rangeText,
            style = MaterialTheme.typography.titleSmall,
            color = FoamWhite
        )
    }
}

@Composable
private fun MarineMatrixTable(marineMap: Map<MarineModelId, MarineModelHour>) {
    val models = MarineModelId.entries
    val scroll = rememberScrollState()

    val rows: List<Pair<String, (MarineModelHour) -> String>> = listOf(
        "גובה גל (מ׳)" to { fmtM(it.waveHeight) },
        "כיוון גל (°)" to { fmtDeg(it.waveDirection) },
        "פריוד גל (ש׳)" to { fmtSec(it.wavePeriod) },
        "פריוד שיא (ש׳)" to { fmtSec(it.wavePeakPeriod) },
        "סוואל ראשי (מ׳)" to { fmtM(it.swellWaveHeight) },
        "כיוון סוואל (°)" to { fmtDeg(it.swellWaveDirection) },
        "פריוד סוואל (ש׳)" to { fmtSec(it.swellWavePeriod) },
        "סוואל משני (מ׳)" to { fmtM(it.secondarySwellHeight) },
        "כיוון משני (°)" to { fmtDeg(it.secondarySwellDirection) },
        "פריוד משני (ש׳)" to { fmtSec(it.secondarySwellPeriod) },
        "גל רוח (מ׳)" to { fmtM(it.windWaveHeight) },
        "כיוון גל רוח" to { fmtDeg(it.windWaveDirection) },
        "פריוד גל רוח" to { fmtSec(it.windWavePeriod) },
        "מפלס ים (MSL)" to { it.seaLevelMsl?.let { v -> "${"%.2f".format(v)} מ׳" } ?: "—" },
        "טמפ׳ מים (°C)" to { it.seaSurfaceTemp?.let { v -> "${"%.1f".format(v)}°" } ?: "—" }
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(OceanNightDeep.copy(alpha = 0.65f))
            .horizontalScroll(scroll)
    ) {
        // Header Row
        Row(
            modifier = Modifier
                .background(OceanNightElevated.copy(alpha = 0.9f))
                .padding(vertical = 9.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "מדד ימי",
                style = MaterialTheme.typography.labelMedium,
                color = MistGray,
                modifier = Modifier.width(114.dp)
            )
            models.forEach { m ->
                Text(
                    text = m.shortName,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (m == MarineModelId.BEST_MATCH) NeonSeafoam else ElectricCyan,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(74.dp)
                )
            }
        }

        rows.forEachIndexed { idx, (label, extractor) ->
            if (idx > 0) HorizontalDivider(color = DividerOcean, thickness = 0.5.dp)
            Row(
                modifier = Modifier
                    .background(
                        if (idx % 2 == 0) Color.Transparent else OceanNightSurface.copy(alpha = 0.25f)
                    )
                    .padding(vertical = 7.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MistGray,
                    modifier = Modifier.width(114.dp)
                )
                models.forEach { m ->
                    val value = extractor(marineMap[m] ?: MarineModelHour())
                    Text(
                        text = value,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (value == "—") DeepSlateText else FoamWhite,
                        fontWeight = if (m == MarineModelId.BEST_MATCH && value != "—") FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(74.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherMatrixTable(hour: HourlySurfPoint) {
    val models = WeatherModelId.entries
    val scroll = rememberScrollState()

    val rows: List<Pair<String, (WeatherModelId) -> String>> = listOf(
        "רוח (קשר)" to { m -> hour.weatherModels[m]?.windSpeedKn?.let { "${it.roundToInt()} kn" } ?: "—" },
        "משבים (קשר)" to { m -> hour.weatherModels[m]?.windGustsKn?.let { "${it.roundToInt()} kn" } ?: "—" },
        "כיוון רוח (°)" to { m -> fmtDeg(hour.weatherModels[m]?.windDirectionDeg) },
        "משקעים (מ\"מ)" to { m -> hour.weatherModels[m]?.precipitationMm?.let { "${"%.1f".format(it)}" } ?: "—" },
        "טמפ׳ אוויר" to { m -> hour.weatherModels[m]?.temperatureC?.let { "${"%.1f".format(it)}°" } ?: "—" },
        "מזג אוויר" to { m -> SurfScoringEngine.weatherCodeToHebrew(hour.weatherModels[m]?.weatherCode) }
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(OceanNightDeep.copy(alpha = 0.65f))
            .horizontalScroll(scroll)
    ) {
        Row(
            modifier = Modifier
                .background(OceanNightElevated.copy(alpha = 0.9f))
                .padding(vertical = 9.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "מדד רוח",
                style = MaterialTheme.typography.labelMedium,
                color = MistGray,
                modifier = Modifier.width(104.dp)
            )
            models.forEach { m ->
                Text(
                    text = m.shortName,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (m == WeatherModelId.BEST_MATCH) NeonSeafoam else SunsetAmber,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(74.dp)
                )
            }
        }

        rows.forEachIndexed { idx, (label, extractor) ->
            if (idx > 0) HorizontalDivider(color = DividerOcean, thickness = 0.5.dp)
            Row(
                modifier = Modifier
                    .background(
                        if (idx % 2 == 0) Color.Transparent else OceanNightSurface.copy(alpha = 0.25f)
                    )
                    .padding(vertical = 7.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MistGray,
                    modifier = Modifier.width(104.dp)
                )
                models.forEach { m ->
                    val value = extractor(m)
                    Text(
                        text = value,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (value == "—") DeepSlateText else FoamWhite,
                        fontWeight = if (m == WeatherModelId.BEST_MATCH && value != "—") FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(74.dp)
                    )
                }
            }
        }
    }
}

private fun fmtM(v: Double?): String = v?.let { "${"%.2f".format(it)}" } ?: "—"
private fun fmtSec(v: Double?): String = v?.let { "${"%.1f".format(it)}s" } ?: "—"
private fun fmtDeg(v: Double?): String = v?.let {
    "${it.roundToInt()}° ${SurfScoringEngine.degreesToShortCompass(it)}"
} ?: "—"
