package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SurfDao {
    // Favorites
    @Query("SELECT spotId FROM favorite_spots ORDER BY addedAtMs ASC")
    fun observeFavoriteSpotIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteSpotEntity)

    @Query("DELETE FROM favorite_spots WHERE spotId = :spotId")
    suspend fun removeFavorite(spotId: String)

    // Forecast 20-min Cache
    @Query("SELECT * FROM forecast_cache WHERE spotId = :spotId")
    suspend fun getForecastCache(spotId: String): ForecastCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveForecastCache(cache: ForecastCacheEntity)

    // Alert Rules
    @Query("SELECT * FROM alert_rules ORDER BY spotId ASC")
    fun observeAlertRules(): Flow<List<AlertRuleEntity>>

    @Query("SELECT * FROM alert_rules WHERE enabled = 1")
    suspend fun getEnabledAlertRules(): List<AlertRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlertRule(rule: AlertRuleEntity)

    @Query("DELETE FROM alert_rules WHERE spotId = :spotId")
    suspend fun deleteAlertRule(spotId: String)

    // Forecast Snapshots for diffing
    @Query("SELECT * FROM forecast_snapshots WHERE spotId = :spotId")
    suspend fun getSnapshot(spotId: String): ForecastSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSnapshot(snapshot: ForecastSnapshotEntity)

    // Alert Logs
    @Query("SELECT * FROM alert_logs ORDER BY timestampMs DESC LIMIT 60")
    fun observeAlertLogs(): Flow<List<AlertLogEntity>>

    @Query("SELECT COUNT(*) FROM alert_logs WHERE isRead = 0")
    fun observeUnreadAlertCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlertLog(log: AlertLogEntity)

    @Query("UPDATE alert_logs SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllAlertsRead()

    @Query("DELETE FROM alert_logs")
    suspend fun clearAlertLogs()

    // Custom Open YouTube Cams
    @Query("SELECT * FROM custom_cams ORDER BY addedAtMs DESC")
    fun observeCustomCams(): Flow<List<CustomCamEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomCam(cam: CustomCamEntity)

    @Query("DELETE FROM custom_cams WHERE id = :id")
    suspend fun deleteCustomCam(id: Long)

    // Settings (Webhook URL, etc.)
    @Query("SELECT value FROM app_settings WHERE `key` = :key")
    fun observeSetting(key: String): Flow<String?>

    @Query("SELECT value FROM app_settings WHERE `key` = :key")
    suspend fun getSetting(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSetting(setting: AppSettingsEntity)
}
