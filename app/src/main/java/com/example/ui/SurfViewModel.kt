package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SurfRepository
import com.example.data.local.AlertLogEntity
import com.example.data.local.AlertRuleEntity
import com.example.data.local.CustomCamEntity
import com.example.data.local.SurfDatabase
import com.example.data.model.GeminiSummaryState
import com.example.data.model.IsraelSurfSpots
import com.example.data.model.SpotForecast
import com.example.data.model.SurfRegion
import com.example.data.model.SurfSpot
import com.example.data.remote.GeminiSurferService
import com.example.data.remote.OpenMeteoClient
import com.example.domain.AlertMonitorEngine
import com.example.domain.SurfScoringEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.Calendar
import java.util.TimeZone

private const val TAG = "SurfViewModel"
private const val AUTO_ALERT_INTERVAL_MS = 25L * 60L * 1000L // 25 minutes while app active

enum class MainTab(val titleHe: String) {
    SPOT("דף החוף"),
    MAP("מפה"),
    OUTLOOK_16("16 יום"),
    CAMS("מצלמות"),
    ALERTS("התראות")
}

sealed interface SpotForecastUiState {
    data object Loading : SpotForecastUiState
    data class Success(val forecast: SpotForecast) : SpotForecastUiState
    data class Error(val message: String) : SpotForecastUiState
}

data class ToastAlertBanner(
    val title: String,
    val message: String,
    val isDanger: Boolean = false
)

class SurfViewModel(application: Application) : AndroidViewModel(application) {

    private val db = SurfDatabase.getInstance(application)
    private val openMeteo = OpenMeteoClient()
    private val repository = SurfRepository(db.surfDao(), openMeteo)
    private val geminiService = GeminiSurferService()
    private val alertEngine = AlertMonitorEngine(application)

    private val _activeTab = MutableStateFlow(MainTab.SPOT)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    // Default to Kiryat Haim North so users immediately see bay/headland shielding in action
    private val _selectedSpot = MutableStateFlow(IsraelSurfSpots.byId("kiryat_haim_north"))
    val selectedSpot: StateFlow<SurfSpot> = _selectedSpot.asStateFlow()

    private val _selectedRegion = MutableStateFlow(SurfRegion.ALL)
    val selectedRegion: StateFlow<SurfRegion> = _selectedRegion.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedDayIndex = MutableStateFlow(0)
    val selectedDayIndex: StateFlow<Int> = _selectedDayIndex.asStateFlow()

    private val _selectedHourOfDay = MutableStateFlow(currentIsraelHour())
    val selectedHourOfDay: StateFlow<Int> = _selectedHourOfDay.asStateFlow()

    private val _spotForecastState = MutableStateFlow<SpotForecastUiState>(SpotForecastUiState.Loading)
    val spotForecastState: StateFlow<SpotForecastUiState> = _spotForecastState.asStateFlow()

    // Multi-spot map & leaderboard cache
    private val _allForecasts = MutableStateFlow<Map<String, SpotForecast>>(emptyMap())
    val allForecasts: StateFlow<Map<String, SpotForecast>> = _allForecasts.asStateFlow()

    private val _isLoadingLeaderboard = MutableStateFlow(false)
    val isLoadingLeaderboard: StateFlow<Boolean> = _isLoadingLeaderboard.asStateFlow()

    private val _geminiSummaryState = MutableStateFlow<GeminiSummaryState>(GeminiSummaryState.Idle)
    val geminiSummaryState: StateFlow<GeminiSummaryState> = _geminiSummaryState.asStateFlow()

    private val _toastBanner = MutableStateFlow<ToastAlertBanner?>(null)
    val toastBanner: StateFlow<ToastAlertBanner?> = _toastBanner.asStateFlow()

    private val _isCheckingAlerts = MutableStateFlow(false)
    val isCheckingAlerts: StateFlow<Boolean> = _isCheckingAlerts.asStateFlow()

    private val _hasNotificationPermission = MutableStateFlow(alertEngine.hasNotificationPermission())
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

    val favoriteSpotIds: StateFlow<List<String>> = repository.favoriteSpotIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alertRules: StateFlow<List<AlertRuleEntity>> = repository.alertRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alertLogs: StateFlow<List<AlertLogEntity>> = repository.alertLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadAlertCount: StateFlow<Int> = repository.unreadAlertCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val customCams: StateFlow<List<CustomCamEntity>> = repository.customCams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val webhookUrl: StateFlow<String?> = repository.webhookUrl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private var activeSpotJob: Job? = null
    private var geminiJob: Job? = null
    private val leaderboardSemaphore = Semaphore(3)

    init {
        loadSpotForecast(_selectedSpot.value, forceRefresh = false)
        seedDefaultAlertRuleIfNeeded()
        startBackgroundAlertLoop()
    }

    private fun currentIsraelHour(): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jerusalem"))
        return cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
    }

    private fun seedDefaultAlertRuleIfNeeded() {
        viewModelScope.launch {
            val existing = repository.getEnabledAlertRules()
            if (existing.isEmpty()) {
                repository.upsertAlertRule(
                    AlertRuleEntity(
                        spotId = "kiryat_haim_north",
                        enabled = true,
                        minStars = 3.5,
                        minWaveM = 0.5,
                        maxWaveM = 2.0,
                        maxWindKn = 12,
                        glassyOrOffshoreOnly = false,
                        startHour = 6,
                        endHour = 11,
                        suddenChangeAlert = true
                    )
                )
            }
        }
    }

    private fun startBackgroundAlertLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(AUTO_ALERT_INTERVAL_MS)
                checkAlertsNow(showEmptyFeedback = false)
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _activeTab.value = tab
        if (tab == MainTab.MAP && _allForecasts.value.size < 6) {
            refreshLeaderboardForecasts()
        }
        if (tab == MainTab.ALERTS) {
            markAllAlertsRead()
        }
    }

    fun selectSpot(spot: SurfSpot, jumpToSpotTab: Boolean = false) {
        if (jumpToSpotTab) {
            _activeTab.value = MainTab.SPOT
        }
        if (_selectedSpot.value.id == spot.id && _spotForecastState.value is SpotForecastUiState.Success) {
            return
        }
        _selectedSpot.value = spot
        _selectedDayIndex.value = 0
        _selectedHourOfDay.value = currentIsraelHour()
        loadSpotForecast(spot, forceRefresh = false)
    }

    fun selectRegion(region: SurfRegion) {
        _selectedRegion.value = region
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectDay(dayIndex: Int, jumpToSpotTab: Boolean = false) {
        val forecast = (_spotForecastState.value as? SpotForecastUiState.Success)?.forecast
        val clamped = if (forecast != null && forecast.days.isNotEmpty()) {
            dayIndex.coerceIn(0, forecast.days.lastIndex)
        } else {
            dayIndex.coerceAtLeast(0)
        }
        _selectedDayIndex.value = clamped
        if (clamped > 0 && forecast != null) {
            val day = forecast.days.getOrNull(clamped)
            if (day != null) {
                _selectedHourOfDay.value = day.bestWindowStartHour
            }
        }
        if (jumpToSpotTab) {
            _activeTab.value = MainTab.SPOT
        }
        if (forecast != null) {
            triggerGeminiSummary(forecast)
        }
    }

    fun selectHour(hourOfDay: Int) {
        _selectedHourOfDay.value = hourOfDay.coerceIn(0, 23)
    }

    fun refreshCurrentSpot() {
        loadSpotForecast(_selectedSpot.value, forceRefresh = true)
    }

    private fun loadSpotForecast(spot: SurfSpot, forceRefresh: Boolean) {
        activeSpotJob?.cancel()
        activeSpotJob = viewModelScope.launch {
            _spotForecastState.value = SpotForecastUiState.Loading
            _geminiSummaryState.value = GeminiSummaryState.Idle
            try {
                val forecast = repository.getForecast(spot, forceRefresh = forceRefresh)
                _spotForecastState.value = SpotForecastUiState.Success(forecast)
                _allForecasts.value = _allForecasts.value + (spot.id to forecast)
                triggerGeminiSummary(forecast)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed loading forecast for ${spot.id}", e)
                _spotForecastState.value = SpotForecastUiState.Error(
                    e.localizedMessage ?: "שגיאה בטעינת התחזית מ-Open-Meteo"
                )
            }
        }
    }

    fun regenerateGeminiSummary() {
        val forecast = (_spotForecastState.value as? SpotForecastUiState.Success)?.forecast ?: return
        triggerGeminiSummary(forecast)
    }

    private fun triggerGeminiSummary(forecast: SpotForecast) {
        val day = forecast.days.getOrNull(_selectedDayIndex.value) ?: forecast.days.firstOrNull() ?: return
        val hour = day.hours.firstOrNull { it.hourOfDay == _selectedHourOfDay.value }
            ?: day.hours.firstOrNull()
            ?: return
        val localFallback = SurfScoringEngine.buildDeterministicSummary(forecast.spot, day, hour)

        geminiJob?.cancel()
        geminiJob = viewModelScope.launch {
            _geminiSummaryState.value = GeminiSummaryState.Loading
            try {
                val summary = geminiService.generateSurferSummary(forecast.spot, day, hour)
                _geminiSummaryState.value = GeminiSummaryState.Success(summary)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini surfer summary timed out", e)
                _geminiSummaryState.value = GeminiSummaryState.Error(
                    message = "בקשת Gemini לקחה יותר מדי זמן — נסה שוב בעוד רגע.",
                    localFallback = localFallback
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini surfer summary failed", e)
                _geminiSummaryState.value = GeminiSummaryState.Error(
                    message = e.localizedMessage ?: "שגיאה בקבלת דוח מ-Gemini AI",
                    localFallback = localFallback
                )
            }
        }
    }

    fun refreshLeaderboardForecasts() {
        if (_isLoadingLeaderboard.value) return
        viewModelScope.launch {
            _isLoadingLeaderboard.value = true
            try {
                // Prioritize representative spots across all 6 regions first, then remaining spots
                val priorityIds = listOf(
                    "nahariya", "kiryat_haim_north", "kiryat_yam", "bat_galim",
                    "dado_carmel", "sdot_yam", "poleg_netanya", "herzliya_zvulun",
                    "tlv_hilton", "tlv_dolphinarium", "bat_yam", "palmachim",
                    "ashdod", "ashkelon"
                )
                val orderedSpots = priorityIds.mapNotNull { id ->
                    IsraelSurfSpots.all.firstOrNull { it.id == id }
                } + IsraelSurfSpots.all.filterNot { it.id in priorityIds }

                orderedSpots.forEach { spot ->
                    launch {
                        leaderboardSemaphore.withPermit {
                            try {
                                val f = repository.getForecast(spot, forceRefresh = false)
                                _allForecasts.value = _allForecasts.value + (spot.id to f)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.w(TAG, "Skipping spot ${spot.id} in leaderboard: ${e.message}")
                            }
                        }
                    }
                }
            } finally {
                // Allow a short settle before clearing indicator
                delay(1200)
                _isLoadingLeaderboard.value = false
            }
        }
    }

    fun toggleFavorite(spotId: String) {
        viewModelScope.launch {
            val isFav = spotId in favoriteSpotIds.value
            repository.toggleFavorite(spotId, isFav)
        }
    }

    fun upsertAlertRule(rule: AlertRuleEntity) {
        viewModelScope.launch {
            repository.upsertAlertRule(rule)
            showToast(
                title = "חוק התראה נשמר ✓",
                message = "מנטר את ${IsraelSurfSpots.byId(rule.spotId).nameHe} (${rule.minStars}★+)"
            )
        }
    }

    fun deleteAlertRule(spotId: String) {
        viewModelScope.launch {
            repository.deleteAlertRule(spotId)
        }
    }

    fun refreshNotificationPermissionState() {
        _hasNotificationPermission.value = alertEngine.hasNotificationPermission()
    }

    fun checkAlertsNow(showEmptyFeedback: Boolean = true) {
        if (_isCheckingAlerts.value) return
        viewModelScope.launch {
            _isCheckingAlerts.value = true
            try {
                val rules = repository.getEnabledAlertRules()
                if (rules.isEmpty()) {
                    if (showEmptyFeedback) {
                        showToast("אין חופים במעקב", "הוסף לפחות חוף אחד לכללי ההתראות למטה")
                    }
                    return@launch
                }
                val webhook = repository.getWebhookUrl()
                var totalFired = 0
                for (rule in rules) {
                    val spot = IsraelSurfSpots.byId(rule.spotId)
                    try {
                        val forecast = repository.getForecast(spot, forceRefresh = true)
                        _allForecasts.value = _allForecasts.value + (spot.id to forecast)
                        val prev = repository.getSnapshot(spot.id)
                        val (events, newSnap) = alertEngine.evaluateSpotAgainstRule(forecast, rule, prev)
                        repository.saveSnapshot(newSnap)
                        for (ev in events) {
                            totalFired++
                            repository.insertAlertLog(ev)
                            alertEngine.sendAndroidNotification(ev.title, ev.message)
                            alertEngine.postWebhookIfConfigured(webhook, ev.title, ev.message)
                            showToast(ev.title, ev.message, isDanger = ev.alertType == "STORM_DOWNGRADE")
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Alert check failed for ${spot.id}", e)
                    }
                }
                if (totalFired == 0 && showEmptyFeedback) {
                    showToast(
                        title = "הבדיקה הושלמה ✓",
                        message = "נבדקו ${rules.size} חופים — אין שינוי חדש או חלון שעבר את הסף כרגע."
                    )
                }
            } finally {
                _isCheckingAlerts.value = false
            }
        }
    }

    fun sendTestAlert() {
        viewModelScope.launch {
            val spot = _selectedSpot.value
            val log = AlertLogEntity(
                spotId = spot.id,
                spotName = spot.nameHe,
                alertType = "TEST",
                title = "נפתח חלון חדש ב${spot.nameHe}! 🔥",
                message = "מחר 06:30–10:00 | 4.5★ | כתף–ראש | אופשור קל / גלאסי (התראת בדיקה)"
            )
            repository.insertAlertLog(log)
            alertEngine.sendAndroidNotification(log.title, log.message)
            val webhook = repository.getWebhookUrl()
            alertEngine.postWebhookIfConfigured(webhook, log.title, log.message)
            showToast(log.title, log.message)
        }
    }

    fun markAllAlertsRead() {
        viewModelScope.launch {
            repository.markAllAlertsRead()
        }
    }

    fun clearAlertLogs() {
        viewModelScope.launch {
            repository.clearAlertLogs()
        }
    }

    fun saveWebhookUrl(url: String) {
        viewModelScope.launch {
            repository.saveWebhookUrl(url)
            showToast("Webhook נשמר ✓", if (url.isBlank()) "הקישור הוסר" else "התראות יישלחו גם ל-Webhook")
        }
    }

    fun addCustomCam(spotId: String, title: String, rawUrl: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val res = repository.addCustomCam(spotId, title, rawUrl)
            res.onSuccess {
                showToast("מצלמה נוספה ✓", "השידור הפתוח זמין עכשיו בנגן המובנה")
                onResult(null)
            }.onFailure { err ->
                onResult(err.message ?: "קישור לא תקין")
            }
        }
    }

    fun deleteCustomCam(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomCam(id)
        }
    }

    fun dismissToast() {
        _toastBanner.value = null
    }

    private fun showToast(title: String, message: String, isDanger: Boolean = false) {
        _toastBanner.value = ToastAlertBanner(title, message, isDanger)
        viewModelScope.launch {
            delay(5200)
            if (_toastBanner.value?.title == title) {
                _toastBanner.value = null
            }
        }
    }
}
