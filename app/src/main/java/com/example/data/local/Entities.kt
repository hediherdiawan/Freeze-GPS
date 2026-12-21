package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_locations")
data class FavoriteLocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String = "",
    val latitude: Double,
    val longitude: Double,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "test_sessions")
data class TestSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val altitudeMeters: Double,
    val speedMps: Float = 0f,
    val bearingDeg: Float = 0f,
    val sourceMode: String, // "SIMULATED_IN_APP" or "ANDROID_TEST_PROVIDER"
    val customTimestampMs: Long,
    val startedAt: Long,
    val endedAt: Long? = null,
    val isActive: Boolean = false
)

@Entity(tableName = "config_audit_logs")
data class ConfigAuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val action: String,
    val detail: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "location_access_logs")
data class LocationAccessLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val appName: String,
    val packageName: String,
    val accessType: String,
    val permissionStatus: String,
    val sourceNote: String,
    val timestamp: Long = System.currentTimeMillis()
)
