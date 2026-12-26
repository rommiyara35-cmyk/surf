package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AlertLogEntity
import com.example.data.local.AlertRuleEntity
import com.example.data.model.IsraelSurfSpots
import com.example.data.model.SurfSpot
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepSlateText
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FoamWhite
import com.example.ui.theme.MistGray
import com.example.ui.theme.NeonSeafoam
import com.example.ui.theme.OceanGlassBorder
import com.example.ui.theme.OceanNightDeep
import com.example.ui.theme.OceanNightElevated
import com.example.ui.theme.OceanNightSurface
import com.example.ui.theme.SunsetAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AlertsCenterScreen(
    selectedSpot: SurfSpot,
    alertRules: List<AlertRuleEntity>,
    alertLogs: List<AlertLogEntity>,
    webhookUrl: String?,
    hasNotificationPermission: Boolean,
    isCheckingAlerts: Boolean,
    onPermissionResult: () -> Unit,
    onUpsertRule: (AlertRuleEntity) -> Unit,
    onDeleteRule: (String) -> Unit,
    onCheckAlertsNow: () -> Unit,
    onSendTestAlert: () -> Unit,
    onClearLogs: () -> Unit,
    onSaveWebhookUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onPermissionResult()
    }

    // Rule editor state for currently selected beach
    val existingForSpot = alertRules.firstOrNull { it.spotId == selectedSpot.id }
    var minStars by remember(selectedSpot.id, existingForSpot) {
        mutableDoubleStateOf(existingForSpot?.minStars ?: 3.5)
    }
    var minWave by remember(selectedSpot.id, existingForSpot) {
        mutableDoubleStateOf(existingForSpot?.minWaveM ?: 0.5)
    }
    var maxWave by remember(selectedSpot.id, existingForSpot) {
        mutableDoubleStateOf(existingForSpot?.maxWaveM ?: 2.0)
    }
    var maxWind by remember(selectedSpot.id, existingForSpot) {
        mutableIntStateOf(existingForSpot?.maxWindKn ?: 12)
    }
    var glassyOnly by remember(selectedSpot.id, existingForSpot) {
        mutableStateOf(existingForSpot?.glassyOrOffshoreOnly ?: false)
    }
    var startHour by remember(selectedSpot.id, existingForSpot) {
        mutableIntStateOf(existingForSpot?.startHour ?: 6)
    }
    var endHour by remember(selectedSpot.id, existingForSpot) {
        mutableIntStateOf(existingForSpot?.endHour ?: 11)
    }
    var suddenChange by remember(selectedSpot.id, existingForSpot) {
        mutableStateOf(existingForSpot?.suddenChangeAlert ?: true)
    }
    var webhookDraft by remember(webhookUrl) {
        mutableStateOf(webhookUrl.orEmpty())
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text(
                    text = "תעיף לי הודעה כשנפתח חלון!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = FoamWhite
                )
                Text(
                    text = "מנטר חופים מועדפים כל 25 דקות כשהאפליקציה פתוחה + התראת שינוי פתאומי.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MistGray
                )
            }
        }

        // 1. Native Android Notification Permission + Manual Check + Test Alert
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                accentBorder = if (hasNotificationPermission) NeonSeafoam.copy(alpha = 0.55f) else SunsetAmber.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (hasNotificationPermission) NeonSeafoam else SunsetAmber
                        )
                        Column {
                            Text(
                                text = if (hasNotificationPermission) "התראות מכשיר פעילות ✓" else "התראות מכשיר כבויות",
                                style = MaterialTheme.typography.titleSmall,
                                color = FoamWhite
                            )
                            Text(
                                text = "התראות קופצות במערכת + באנר באפליקציה",
                                style = MaterialTheme.typography.labelSmall,
                                color = MistGray
                            )
                        }
                    }
                    if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonSeafoam, contentColor = OceanNightDeep),
                            modifier = Modifier.testTag("enable_notifications_button")
                        ) {
                            Text("הפעל התראות")
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onCheckAlertsNow,
                        enabled = !isCheckingAlerts,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonSeafoam, contentColor = OceanNightDeep),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("check_alerts_now_button")
                    ) {
                        if (isCheckingAlerts) {
                            CircularProgressIndicator(
                                color = OceanNightDeep,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("בדוק התראות עכשיו", style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onSendTestAlert,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("send_test_alert_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("שלח התראת דוגמה", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    }
                }
            }
        }

        // 2. Custom Alert Rule Builder for Selected Spot
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                accentBorder = ElectricCyan.copy(alpha = 0.45f)
            ) {
                SectionHeader(
                    title = "חוק התראה ל${selectedSpot.nameHe}",
                    subtitle = "הגדר ספים מותאמים לחוף הנוכחי ושמור במעקב"
                )
                Spacer(Modifier.height(12.dp))

                // Minimum Star Rating Pills
                Text("מינימום כוכבים: %.1f★".format(minStars), style = MaterialTheme.typography.labelLarge, color = FoamWhite)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(3.0, 3.5, 4.0, 4.5).forEach { s ->
                        val active = minStars == s
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) NeonSeafoam else OceanNightSurface,
                            border = BorderStroke(1.dp, if (active) NeonSeafoam else OceanGlassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable { minStars = s }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "${s}★",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) OceanNightDeep else MistGray
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "טווח גובה גל: ${String.format(Locale.US, "%.1f", minWave)}–${String.format(Locale.US, "%.1f", maxWave)} מ׳",
                    style = MaterialTheme.typography.labelLarge,
                    color = FoamWhite
                )
                val safeMinWave = minWave.toFloat().coerceIn(0.3f, 3.3f)
                val safeMaxWave = maxWave.toFloat().coerceIn(safeMinWave + 0.2f, 3.5f)
                androidx.compose.material3.RangeSlider(
                    value = safeMinWave..safeMaxWave,
                    onValueChange = { range ->
                        minWave = (range.start * 10f).roundToInt() / 10.0
                        maxWave = ((range.endInclusive * 10f).roundToInt() / 10.0).coerceAtLeast(minWave + 0.2)
                    },
                    valueRange = 0.3f..3.5f,
                    colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan),
                    modifier = Modifier.testTag("wave_range_slider")
                )

                Text(
                    text = "רוח מקסימלית: $maxWind קשר · שעות מועדפות: %02d:00–%02d:00".format(startHour, endHour),
                    style = MaterialTheme.typography.labelLarge,
                    color = FoamWhite
                )
                Slider(
                    value = maxWind.toFloat(),
                    onValueChange = { maxWind = it.roundToInt() },
                    valueRange = 4f..22f,
                    colors = SliderDefaults.colors(thumbColor = SunsetAmber, activeTrackColor = SunsetAmber)
                )

                // Preferred hours presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple("שחר (06–11)", 6, 11),
                        Triple("צהריים (11–16)", 11, 16),
                        Triple("כל היום (06–19)", 6, 19)
                    ).forEach { (label, s, e) ->
                        val active = startHour == s && endHour == e
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) ElectricCyan.copy(alpha = 0.2f) else OceanNightSurface,
                            border = BorderStroke(1.dp, if (active) ElectricCyan else OceanGlassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    startHour = s
                                    endHour = e
                                }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) ElectricCyan else MistGray,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("גלאסי / אופשור בלבד", style = MaterialTheme.typography.bodyMedium, color = FoamWhite)
                    Switch(
                        checked = glassyOnly,
                        onCheckedChange = { glassyOnly = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = OceanNightDeep, checkedTrackColor = NeonSeafoam)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("התראה מיידית על שינוי פתאומי", style = MaterialTheme.typography.bodyMedium, color = FoamWhite)
                        Text(
                            "קפיצה של +1★+, ירידת רוח לגלאסי או אזהרת ברקים",
                            style = MaterialTheme.typography.labelSmall,
                            color = MistGray
                        )
                    }
                    Switch(
                        checked = suddenChange,
                        onCheckedChange = { suddenChange = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = OceanNightDeep, checkedTrackColor = NeonSeafoam)
                    )
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onUpsertRule(
                            AlertRuleEntity(
                                spotId = selectedSpot.id,
                                enabled = true,
                                minStars = minStars,
                                minWaveM = minWave,
                                maxWaveM = maxWave.coerceAtLeast(minWave + 0.3),
                                maxWindKn = maxWind,
                                glassyOrOffshoreOnly = glassyOnly,
                                startHour = startHour,
                                endHour = endHour,
                                suddenChangeAlert = suddenChange
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonSeafoam, contentColor = OceanNightDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_alert_rule_button")
                ) {
                    Icon(Icons.Rounded.AddAlert, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("שמור והפעל מעקב לחוף זה", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // 3. Monitored Beaches Active Rules
        if (alertRules.isNotEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    SectionHeader(
                        title = "חופים במעקב (${alertRules.size})",
                        subtitle = "ניתן לכבות או למחוק כל חוף בכל רגע"
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        alertRules.forEach { rule ->
                            val spot = IsraelSurfSpots.byId(rule.spotId)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = OceanNightDeep.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, OceanGlassBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(spot.nameHe, style = MaterialTheme.typography.titleSmall, color = FoamWhite)
                                        Text(
                                            text = "${rule.minStars}★+ · ${"%.1f".format(rule.minWaveM)}–${"%.1f".format(rule.maxWaveM)}מ׳ · עד ${rule.maxWindKn} קשר · %02d–%02d".format(rule.startHour, rule.endHour),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MistGray
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(
                                            checked = rule.enabled,
                                            onCheckedChange = { onUpsertRule(rule.copy(enabled = it)) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = OceanNightDeep, checkedTrackColor = NeonSeafoam)
                                        )
                                        IconButton(onClick = { onDeleteRule(rule.spotId) }) {
                                            Icon(Icons.Rounded.Delete, "מחק כלל", tint = CoralAlert, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Optional Webhook URL (Discord / Telegram Relay / Make / Zapier)
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                SectionHeader(
                    title = "Webhook אופציונלי (Discord / Telegram / Make)",
                    subtitle = "להתראות 24/7 גם כשהאפליקציה סגורה לחלוטין יש לחבר שירות cron/webhook חיצוני."
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = webhookDraft,
                    onValueChange = { webhookDraft = it },
                    placeholder = { Text("https://discord.com/api/webhooks/...", color = DeepSlateText) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonSeafoam,
                        unfocusedBorderColor = OceanGlassBorder,
                        focusedTextColor = FoamWhite,
                        unfocusedTextColor = FoamWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("webhook_url_input")
                )
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = { onSaveWebhookUrl(webhookDraft) },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = OceanNightElevated,
                        contentColor = NeonSeafoam
                    ),
                    modifier = Modifier.testTag("save_webhook_button")
                ) {
                    Text("שמור כתובת Webhook")
                }
            }
        }

        // 5. Alerts History Log ("יומן התראות")
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("יומן התראות (${alertLogs.size})", style = MaterialTheme.typography.titleLarge, color = FoamWhite)
                if (alertLogs.isNotEmpty()) {
                    TextButton(onClick = onClearLogs) {
                        Text("נקה יומן", color = CoralAlert)
                    }
                }
            }
        }

        if (alertLogs.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "עדיין אין התראות ביומן. לחץ על \"שלח התראת דוגמה\" או \"בדוק התראות עכשיו\" כדי לבדוק את המערכת.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MistGray
                    )
                }
            }
        } else {
            items(alertLogs, key = { it.id }) { log ->
                val isDanger = log.alertType == "STORM_DOWNGRADE"
                val timeStr = remember(log.timestampMs) {
                    SimpleDateFormat("dd/MM HH:mm", Locale.US).format(Date(log.timestampMs))
                }
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    accentBorder = if (isDanger) CoralAlert.copy(alpha = 0.65f) else NeonSeafoam.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = log.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isDanger) CoralAlert else NeonSeafoam,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(timeStr, style = MaterialTheme.typography.labelSmall, color = DeepSlateText)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(log.message, style = MaterialTheme.typography.bodySmall, color = FoamWhite)
                }
            }
        }
    }
}
