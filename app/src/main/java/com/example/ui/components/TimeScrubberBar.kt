package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.DailySummary
import com.example.ui.theme.DeepSlateText
import com.example.ui.theme.FoamWhite
import com.example.ui.theme.MistGray
import com.example.ui.theme.NeonSeafoam
import com.example.ui.theme.OceanNightElevated
import kotlin.math.roundToInt

@Composable
fun TimeScrubberBar(
    day: DailySummary,
    selectedHour: Int,
    onSelectHour: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePoint = day.hours.firstOrNull { it.hourOfDay == selectedHour }
    val activeColor = if (activePoint != null) starColor(activePoint.stars, activePoint.isStormWarning) else NeonSeafoam

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "גרור כדי לראות איך הים משתנה לאורך היום",
                    style = MaterialTheme.typography.titleSmall,
                    color = FoamWhite
                )
                Text(
                    text = "חלון השיא היום: %02d:00–%02d:00 (%.1f★)".format(
                        day.bestWindowStartHour,
                        day.bestWindowEndHour,
                        day.bestWindowStars
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonSeafoam
                )
            }
            Text(
                text = "%02d:00".format(selectedHour),
                style = MaterialTheme.typography.headlineSmall,
                color = activeColor
            )
        }

        Spacer(Modifier.height(6.dp))

        // Mini star-color bar across all 24 hours
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (h in 0..23) {
                val pt = day.hours.firstOrNull { it.hourOfDay == h }
                val c = if (pt != null) starColor(pt.stars, pt.isStormWarning) else DeepSlateText
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (h == selectedHour) 8.dp else 4.dp)
                        .clip(CircleShape)
                        .background(if (h == selectedHour) c else c.copy(alpha = 0.5f))
                )
            }
        }

        Slider(
            value = selectedHour.toFloat(),
            onValueChange = { onSelectHour(it.roundToInt().coerceIn(0, 23)) },
            valueRange = 0f..23f,
            steps = 22,
            colors = SliderDefaults.colors(
                thumbColor = activeColor,
                activeTrackColor = activeColor,
                inactiveTrackColor = OceanNightElevated
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("time_scrubber_slider")
        )

        // Quick-jump key surf hours (06, 09, 12, 15, 18, 21)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(6, 9, 12, 15, 18, 21).forEach { h ->
                val pt = day.hours.firstOrNull { it.hourOfDay == h }
                val c = if (pt != null) starColor(pt.stars, pt.isStormWarning) else MistGray
                val isSelected = selectedHour == h
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { onSelectHour(h) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(c)
                    )
                    Text(
                        text = "%02d".format(h),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) FoamWhite else MistGray
                    )
                }
            }
        }
    }
}
