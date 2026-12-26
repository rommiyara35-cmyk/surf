package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.remote.configureAppCheck
import com.example.ui.MainTab
import com.example.ui.SurfViewModel
import com.example.ui.ToastAlertBanner
import com.example.ui.screens.AlertsCenterScreen
import com.example.ui.screens.BeachCamsScreen
import com.example.ui.screens.CoastMapScreen
import com.example.ui.screens.Outlook16Screen
import com.example.ui.screens.SpotDashboardScreen
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FoamWhite
import com.example.ui.theme.GalIsraelTheme
import com.example.ui.theme.MistGray
import com.example.ui.theme.NeonSeafoam
import com.example.ui.theme.OceanGlassBorder
import com.example.ui.theme.OceanNightDeep
import com.example.ui.theme.OceanNightMid
import com.example.ui.theme.OceanNightSurface

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            GalIsraelTheme {
                GalIsraelApp()
            }
        }
    }
}

@Composable
private fun GalIsraelApp(
    viewModel: SurfViewModel = viewModel()
) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val selectedSpot by viewModel.selectedSpot.collectAsStateWithLifecycle()
    val selectedRegion by viewModel.selectedRegion.collectAsStateWithLifecycle()
    val selectedDayIndex by viewModel.selectedDayIndex.collectAsStateWithLifecycle()
    val selectedHourOfDay by viewModel.selectedHourOfDay.collectAsStateWithLifecycle()
    val spotForecastState by viewModel.spotForecastState.collectAsStateWithLifecycle()
    val allForecasts by viewModel.allForecasts.collectAsStateWithLifecycle()
    val isLoadingLeaderboard by viewModel.isLoadingLeaderboard.collectAsStateWithLifecycle()
    val geminiState by viewModel.geminiSummaryState.collectAsStateWithLifecycle()
    val favoriteSpotIds by viewModel.favoriteSpotIds.collectAsStateWithLifecycle()
    val alertRules by viewModel.alertRules.collectAsStateWithLifecycle()
    val alertLogs by viewModel.alertLogs.collectAsStateWithLifecycle()
    val unreadAlertCount by viewModel.unreadAlertCount.collectAsStateWithLifecycle()
    val customCams by viewModel.customCams.collectAsStateWithLifecycle()
    val webhookUrl by viewModel.webhookUrl.collectAsStateWithLifecycle()
    val toastBanner by viewModel.toastBanner.collectAsStateWithLifecycle()
    val isCheckingAlerts by viewModel.isCheckingAlerts.collectAsStateWithLifecycle()
    val hasNotificationPermission by viewModel.hasNotificationPermission.collectAsStateWithLifecycle()

    // Return to primary Spot Dashboard on back press from any secondary tab
    BackHandler(enabled = activeTab != MainTab.SPOT) {
        viewModel.selectTab(MainTab.SPOT)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(OceanNightDeep, OceanNightMid, OceanNightDeep)
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                GalIsraelTopBar(
                    unreadAlertCount = unreadAlertCount,
                    onOpenAlerts = { viewModel.selectTab(MainTab.ALERTS) }
                )
            },
            bottomBar = {
                GalIsraelBottomBar(
                    activeTab = activeTab,
                    unreadAlertCount = unreadAlertCount,
                    onSelectTab = viewModel::selectTab
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter)
            ) {
                when (activeTab) {
                    MainTab.SPOT -> SpotDashboardScreen(
                        selectedSpot = selectedSpot,
                        favoriteSpotIds = favoriteSpotIds,
                        selectedDayIndex = selectedDayIndex,
                        selectedHourOfDay = selectedHourOfDay,
                        forecastState = spotForecastState,
                        geminiState = geminiState,
                        onSelectSpot = { viewModel.selectSpot(it, jumpToSpotTab = false) },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onSelectDay = { viewModel.selectDay(it, jumpToSpotTab = false) },
                        onSelectHour = viewModel::selectHour,
                        onRefresh = viewModel::refreshCurrentSpot,
                        onRetryGemini = viewModel::regenerateGeminiSummary,
                        onOpenCamsForSpot = { viewModel.selectTab(MainTab.CAMS) }
                    )

                    MainTab.MAP -> CoastMapScreen(
                        selectedRegion = selectedRegion,
                        selectedSpot = selectedSpot,
                        forecasts = allForecasts,
                        currentHour = selectedHourOfDay,
                        isLoadingLeaderboard = isLoadingLeaderboard,
                        onSelectRegion = viewModel::selectRegion,
                        onSelectSpotOnMap = { viewModel.selectSpot(it, jumpToSpotTab = false) },
                        onOpenSpotForecast = { viewModel.selectSpot(it, jumpToSpotTab = true) },
                        onRefreshLeaderboard = viewModel::refreshLeaderboardForecasts
                    )

                    MainTab.OUTLOOK_16 -> Outlook16Screen(
                        selectedSpot = selectedSpot,
                        selectedDayIndex = selectedDayIndex,
                        forecastState = spotForecastState,
                        onSelectDay = { dayIdx, jump -> viewModel.selectDay(dayIdx, jumpToSpotTab = jump) },
                        onRefresh = viewModel::refreshCurrentSpot
                    )

                    MainTab.CAMS -> BeachCamsScreen(
                        selectedRegion = selectedRegion,
                        selectedSpot = selectedSpot,
                        customCams = customCams,
                        onSelectRegion = viewModel::selectRegion,
                        onJumpToSpotForecast = { viewModel.selectSpot(it, jumpToSpotTab = true) },
                        onAddCustomCam = viewModel::addCustomCam,
                        onDeleteCustomCam = viewModel::deleteCustomCam
                    )

                    MainTab.ALERTS -> AlertsCenterScreen(
                        selectedSpot = selectedSpot,
                        alertRules = alertRules,
                        alertLogs = alertLogs,
                        webhookUrl = webhookUrl,
                        hasNotificationPermission = hasNotificationPermission,
                        isCheckingAlerts = isCheckingAlerts,
                        onPermissionResult = viewModel::refreshNotificationPermissionState,
                        onUpsertRule = viewModel::upsertAlertRule,
                        onDeleteRule = viewModel::deleteAlertRule,
                        onCheckAlertsNow = { viewModel.checkAlertsNow(showEmptyFeedback = true) },
                        onSendTestAlert = viewModel::sendTestAlert,
                        onClearLogs = viewModel::clearAlertLogs,
                        onSaveWebhookUrl = viewModel::saveWebhookUrl
                    )
                }
            }
        }

        // Animated In-App Toast Alert Banner
        AnimatedVisibility(
            visible = toastBanner != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            toastBanner?.let { banner ->
                InAppToastCard(
                    banner = banner,
                    onClick = {
                        viewModel.dismissToast()
                        viewModel.selectTab(MainTab.ALERTS)
                    },
                    onDismiss = viewModel::dismissToast
                )
            }
        }
    }
}

@Composable
private fun GalIsraelTopBar(
    unreadAlertCount: Int,
    onOpenAlerts: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(NeonSeafoam, ElectricCyan))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Waves,
                    contentDescription = "גל-ישראל",
                    tint = OceanNightDeep,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "גל-ישראל",
                    style = MaterialTheme.typography.headlineSmall,
                    color = FoamWhite,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "הצלבת מודלי גלישה · חופי ישראל",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonSeafoam
                )
            }
        }

        IconButton(
            onClick = onOpenAlerts,
            modifier = Modifier.testTag("top_alerts_bell_button")
        ) {
            BadgedBox(
                badge = {
                    if (unreadAlertCount > 0) {
                        Badge(containerColor = CoralAlert, contentColor = FoamWhite) {
                            Text(if (unreadAlertCount > 9) "9+" else "$unreadAlertCount")
                        }
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = "מרכז התראות",
                    tint = FoamWhite,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun GalIsraelBottomBar(
    activeTab: MainTab,
    unreadAlertCount: Int,
    onSelectTab: (MainTab) -> Unit
) {
    val items: List<Pair<MainTab, ImageVector>> = listOf(
        MainTab.SPOT to Icons.Rounded.Waves,
        MainTab.MAP to Icons.Rounded.Map,
        MainTab.OUTLOOK_16 to Icons.Rounded.CalendarMonth,
        MainTab.CAMS to Icons.Rounded.Videocam,
        MainTab.ALERTS to Icons.Rounded.Notifications
    )

    Surface(
        color = OceanNightDeep.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, OceanGlassBorder),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            modifier = Modifier.navigationBarsPadding()
        ) {
            items.forEach { (tab, icon) ->
                val selected = tab == activeTab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                    icon = {
                        if (tab == MainTab.ALERTS && unreadAlertCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(containerColor = CoralAlert, contentColor = FoamWhite) {
                                        Text("$unreadAlertCount")
                                    }
                                }
                            ) {
                                Icon(icon, contentDescription = tab.titleHe)
                            }
                        } else {
                            Icon(icon, contentDescription = tab.titleHe)
                        }
                    },
                    label = {
                        Text(
                            text = tab.titleHe,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = OceanNightDeep,
                        selectedTextColor = NeonSeafoam,
                        indicatorColor = NeonSeafoam,
                        unselectedIconColor = MistGray,
                        unselectedTextColor = MistGray
                    )
                )
            }
        }
    }
}

@Composable
private fun InAppToastCard(
    banner: ToastAlertBanner,
    onClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = if (banner.isDanger) CoralAlert else NeonSeafoam
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = OceanNightSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.2.dp, accent),
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(banner.title, style = MaterialTheme.typography.titleSmall, color = accent, fontWeight = FontWeight.Bold)
                Text(banner.message, style = MaterialTheme.typography.bodySmall, color = FoamWhite)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, "סגור הודעה", tint = MistGray, modifier = Modifier.size(18.dp))
            }
        }
    }
}
