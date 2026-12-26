package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_spots")
data class FavoriteSpotEntity(
    @PrimaryKey val spotId: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "forecast_cache")
data class ForecastCacheEntity(
    @PrimaryKey val spotId: String,
    val beachMarineJson: String,
    val offshoreMarineJson: String,
    val weatherJson: String,
    val fetchedAtMs: Long
)

@Entity(tableName = "alert_rules")
data class AlertRuleEntity(
    @PrimaryKey val spotId: String,
    val enabled: Boolean = true,
    val minStars: Double = 3.5,
    val minWaveM: Double = 0.5,
    val maxWaveM: Double = 2.0,
    val maxWindKn: Int = 12,
    val glassyOrOffshoreOnly: Boolean = false,
    val startHour: Int = 6,
    val endHour: Int = 11,
    val suddenChangeAlert: Boolean = true
)

@Entity(tableName = "forecast_snapshots")
data class ForecastSnapshotEntity(
    @PrimaryKey val spotId: String,
    val snapshotTimeMs: Long,
    val currentHourStars: Double,
    val currentHourWindKn: Double,
    val currentHourWindType: String,
    val bestWindowStars: Double,
    val bestWindowLabel: String,
    val hasStormWarning: Boolean
)

@Entity(tableName = "alert_logs")
data class AlertLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val spotId: String,
    val spotName: String,
    val alertType: String, // "NEW_WINDOW", "SUDDEN_UPGRADE", "STORM_DOWNGRADE", "TEST"
    val title: String,
    val message: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

@Entity(tableName = "custom_cams")
data class CustomCamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val spotId: String,
    val title: String,
    val youtubeVideoId: String,
    val originalUrl: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val key: String,
    val value: String
)
