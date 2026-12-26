package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.HourlySurfPoint
import com.example.data.model.SurfSpot
import com.example.domain.SurfScoringEngine
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FoamWhite
import com.example.ui.theme.MistGray
import com.example.ui.theme.NeonSeafoam
import com.example.ui.theme.OceanGlassBorder
import com.example.ui.theme.OceanNightDeep
import com.example.ui.theme.OceanNightMid
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.VioletGemini

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StarExplanationBottomSheet(
    spot: SurfSpot,
    hour: HourlySurfPoint,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val report = remember(spot.id, hour.isoTime, hour.stars) {
        SurfScoringEngine.buildStarExplanation(spot, hour)
    }
    val accent = starColor(hour.stars, hour.isStormWarning)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OceanNightMid,
        contentColor = FoamWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 32.dp)
                .testTag("star_explanation_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header with Spot, Hour & Stars
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${spot.nameHe} · שעה %02d:00".format(hour.hourOfDay),
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                    Spacer(Modifier.height(4.dp))
                    StarRatingBadge(
                        stars = hour.stars,
                        isStorm = hour.isStormWarning
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_star_explanation_button")
                ) {
                    Icon(Icons.Rounded.Close, "סגור הסבר", tint = MistGray)
                }
            }

            // Slang Verdict Headline + Vibe Summary
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = report.headlineHe,
                        style = MaterialTheme.typography.titleLarge,
                        color = accent,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = report.vibeSummaryHe,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FoamWhite
                    )
                }
            }

            // Transparent Score Factor Chips
            Text(
                text = "למה בדיוק ${"%.1f".format(hour.stars)}★?",
                style = MaterialTheme.typography.labelLarge,
                color = MistGray
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                report.factors.forEach { chip ->
                    val chipColor = if (chip.isPositive) NeonSeafoam else CoralAlert
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = chipColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, chipColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = chip.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = FoamWhite
                            )
                            Text(
                                text = chip.deltaText,
                                style = MaterialTheme.typography.labelSmall,
                                color = chipColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Detailed Surfer Slang Sections
            ExplanationDetailBlock(
                icon = Icons.Rounded.Waves,
                accent = ElectricCyan,
                title = "איך הים והגל ייראו במים?",
                body = report.waveTextureHe
            )
            ExplanationDetailBlock(
                icon = Icons.Rounded.Air,
                accent = SunsetAmber,
                title = "מה הרוח עושה לפנים של הגל?",
                body = report.windStoryHe
            )
            ExplanationDetailBlock(
                icon = Icons.Rounded.LocationOn,
                accent = NeonSeafoam,
                title = "איפה להתמקם ומה עם הגאות והשפל?",
                body = report.positionAndTideHe
            )
            ExplanationDetailBlock(
                icon = Icons.Rounded.Checkroom,
                accent = ElectricCyan,
                title = "מה להוציא מהבגאז׳ (גלשן + חליפה)?",
                body = report.boardAndWetsuitHe
            )
            ExplanationDetailBlock(
                icon = Icons.Rounded.Insights,
                accent = VioletGemini,
                title = "כמה אפשר לסמוך על התחזית הזו?",
                body = report.confidenceNoteHe
            )
        }
    }
}

@Composable
private fun ExplanationDetailBlock(
    icon: ImageVector,
    accent: Color,
    title: String,
    body: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(OceanNightDeep.copy(alpha = 0.72f))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = FoamWhite.copy(alpha = 0.94f)
        )
    }
}
