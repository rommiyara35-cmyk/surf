package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GeminiSummaryState
import com.example.data.model.SurferSummary
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FoamWhite
import com.example.ui.theme.MistGray
import com.example.ui.theme.NeonSeafoam
import com.example.ui.theme.OceanNightDeep
import com.example.ui.theme.OceanNightElevated
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.VioletGemini

@Composable
fun GeminiSurferSummaryCard(
    state: GeminiSummaryState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("gemini_summary_card"),
        accentBorder = VioletGemini.copy(alpha = 0.55f),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "דוח גולשים חכם",
                    tint = VioletGemini,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "דוח גולשים — תכל׳ס למים",
                        style = MaterialTheme.typography.titleMedium,
                        color = FoamWhite
                    )
                    Text(
                        text = when (state) {
                            is GeminiSummaryState.Success -> "מבוסס Gemini AI + הצלבת מודלים"
                            is GeminiSummaryState.Loading -> "מנסח דוח גולשים חי עם Gemini..."
                            is GeminiSummaryState.Error -> "ניתוח מודלים מקומי (שגיאת Gemini)"
                            GeminiSummaryState.Idle -> "ממתין לנתוני החוף"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MistGray
                    )
                }
            }
            IconButton(
                onClick = onRetry,
                modifier = Modifier.testTag("gemini_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "רענן סיכום גולשים",
                    tint = VioletGemini,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        when (state) {
            GeminiSummaryState.Idle, GeminiSummaryState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(OceanNightDeep.copy(alpha = 0.65f))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = VioletGemini,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "בודק את הסוואל, הרוח והפער בין המודלים ומכין לך תדריך...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MistGray
                    )
                }
            }

            is GeminiSummaryState.Success -> {
                SummaryBody(summary = state.summary)
            }

            is GeminiSummaryState.Error -> {
                // Transparently surface authentic Gemini error + retry button, AND show clearly-labeled local breakdown
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CoralAlert.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Gemini לא זמין כרגע: ${state.message}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralAlert,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = onRetry,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = OceanNightElevated,
                                contentColor = FoamWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("נסה שוב", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "חישוב אוטומטי ישיר מנתוני Open-Meteo:",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
                Spacer(Modifier.height(6.dp))
                SummaryBody(summary = state.localFallback)
            }
        }
    }
}

@Composable
private fun SummaryBody(summary: SurferSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Highlighted Best Session Window Pill
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NeonSeafoam.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, NeonSeafoam.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "חלון השיא המומלץ",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonSeafoam
                )
                Text(
                    text = summary.bestWindowLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = FoamWhite,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        SummaryRow(title = "בשורה התחתונה", body = summary.bottomLine, accent = NeonSeafoam)
        SummaryRow(title = "מתי להיכנס?", body = summary.whenToGo, accent = ElectricCyan)
        SummaryRow(title = "מה עם הרוח?", body = summary.windReport, accent = SunsetAmber)
        SummaryRow(title = "איפה להתמקם?", body = summary.whereToPosition, accent = FoamWhite)
        SummaryRow(title = "מה לוקחים?", body = summary.gearToBring, accent = ElectricCyan)
        SummaryRow(title = "איפה המודלים מתווכחים?", body = summary.modelDebate, accent = VioletGemini)
    }
}

@Composable
private fun SummaryRow(
    title: String,
    body: String,
    accent: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(OceanNightDeep.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = FoamWhite.copy(alpha = 0.94f)
        )
    }
}
