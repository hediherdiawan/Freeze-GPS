package com.example.data.repository

import com.example.data.local.ConfigAuditLogEntity
import com.example.data.local.FavoriteLocationEntity
import com.example.data.local.GpsFreezeDao
import com.example.data.local.LocationAccessLogEntity
import com.example.data.local.TestSessionEntity
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GpsFreezeRepository(
    private val dao: GpsFreezeDao,
    val preferences: AppPreferences
) {
    val favoritesFlow: Flow<List<FavoriteLocationEntity>> = dao.observeFavorites()
    val testSessionsFlow: Flow<List<TestSessionEntity>> = dao.observeTestSessions()
    val configLogsFlow: Flow<List<ConfigAuditLogEntity>> = dao.observeConfigLogs()
    val accessLogsFlow: Flow<List<LocationAccessLogEntity>> = dao.observeAccessLogs()
    val settingsFlow: Flow<UserSettings> = preferences.settingsFlow

    suspend fun addFavorite(name: String, address: String, lat: Double, lon: Double, note: String): Long {
        val now = System.currentTimeMillis()
        val id = dao.insertFavorite(
            FavoriteLocationEntity(
                name = name.trim(),
                address = address.trim(),
                latitude = lat,
                longitude = lon,
                note = note.trim(),
                createdAt = now,
                updatedAt = now
            )
        )
        logConfig("Favorit", "Tambah Lokasi Favorit", "${name.trim()} (${"%.5f".format(Locale.US, lat)}, ${"%.5f".format(Locale.US, lon)})")
        return id
    }

    suspend fun updateFavorite(item: FavoriteLocationEntity) {
        dao.updateFavorite(item.copy(updatedAt = System.currentTimeMillis()))
        logConfig("Favorit", "Edit Lokasi Favorit", item.name)
    }

    suspend fun deleteFavorite(item: FavoriteLocationEntity) {
        dao.deleteFavorite(item)
        logConfig("Favorit", "Hapus Lokasi Favorit", item.name)
    }

    suspend fun startTestSession(
        label: String,
        lat: Double,
        lon: Double,
        accuracy: Float,
        altitude: Double,
        speed: Float,
        bearing: Float,
        sourceMode: String,
        customTimestampMs: Long
    ): Long {
        val now = System.currentTimeMillis()
        dao.finishAllActiveSessions(now)
        val id = dao.insertTestSession(
            TestSessionEntity(
                label = label.ifBlank { "Sesi Pengujian" },
                latitude = lat,
                longitude = lon,
                accuracyMeters = accuracy,
                altitudeMeters = altitude,
                speedMps = speed,
                bearingDeg = bearing,
                sourceMode = sourceMode,
                customTimestampMs = customTimestampMs,
                startedAt = now,
                endedAt = null,
                isActive = true
            )
        )
        preferences.saveLastTestCoords(lat, lon, accuracy, altitude, label)
        logConfig("Test Lab", "Mulai Simulasi", "$label • Mode: $sourceMode")
        return id
    }

    suspend fun stopTestSession(sessionId: Long?) {
        val now = System.currentTimeMillis()
        if (sessionId != null) {
            dao.finishTestSession(sessionId, now)
        } else {
            dao.finishAllActiveSessions(now)
        }
        logConfig("Test Lab", "Hentikan Simulasi", "Sesi pengujian dihentikan oleh pengguna")
    }

    suspend fun deleteTestSession(id: Long) {
        dao.deleteTestSessionById(id)
        logConfig("Test Lab", "Hapus Riwayat Sesi", "ID #$id")
    }

    suspend fun logConfig(category: String, action: String, detail: String) {
        dao.insertConfigLog(
            ConfigAuditLogEntity(
                category = category,
                action = action,
                detail = detail,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun logAccess(
        appName: String,
        packageName: String,
        accessType: String,
        permissionStatus: String,
        sourceNote: String
    ) {
        dao.insertAccessLog(
            LocationAccessLogEntity(
                appName = appName,
                packageName = packageName,
                accessType = accessType,
                permissionStatus = permissionStatus,
                sourceNote = sourceNote,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearAllHistoryOnly() {
        dao.clearTestSessions()
        dao.clearAccessLogs()
        dao.clearConfigLogs()
    }

    suspend fun clearAllDataIncludingFavorites() {
        dao.clearFavorites()
        dao.clearTestSessions()
        dao.clearAccessLogs()
        dao.clearConfigLogs()
        preferences.clearAllSettings()
    }

    suspend fun exportAllAsJson(): String {
        val favorites = dao.getAllFavorites()
        val sessions = dao.getAllTestSessions()
        val configLogs = dao.getAllConfigLogs()
        val accessLogs = dao.getAllAccessLogs()
        val settings = preferences.settingsFlow.first()

        val root = JSONObject().apply {
            put("app", "GPS Freeze Pro")
            put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(Date()))
            put("privacyNotice", "Diekspor secara lokal dari perangkat. Tidak dikirim ke server eksternal.")
            put("settings", JSONObject().apply {
                put("darkTheme", settings.darkTheme)
                put("glassEffect", settings.glassEffect)
                put("coordinateFormat", settings.coordinateFormat)
                put("useOnlineTiles", settings.useOnlineTiles)
            })
            put("favorites", JSONArray().apply {
                favorites.forEach {
                    put(JSONObject().apply {
                        put("id", it.id)
                        put("name", it.name)
                        put("address", it.address)
                        put("latitude", it.latitude)
                        put("longitude", it.longitude)
                        put("note", it.note)
                        put("createdAt", it.createdAt)
                    })
                }
            })
            put("testSessions", JSONArray().apply {
                sessions.forEach {
                    put(JSONObject().apply {
                        put("id", it.id)
                        put("label", it.label)
                        put("latitude", it.latitude)
                        put("longitude", it.longitude)
                        put("accuracyMeters", it.accuracyMeters.toDouble())
                        put("altitudeMeters", it.altitudeMeters)
                        put("sourceMode", it.sourceMode)
                        put("startedAt", it.startedAt)
                        put("endedAt", it.endedAt ?: JSONObject.NULL)
                    })
                }
            })
            put("configAuditLogs", JSONArray().apply {
                configLogs.forEach {
                    put(JSONObject().apply {
                        put("category", it.category)
                        put("action", it.action)
                        put("detail", it.detail)
                        put("timestamp", it.timestamp)
                    })
                }
            })
            put("locationAccessLogs", JSONArray().apply {
                accessLogs.forEach {
                    put(JSONObject().apply {
                        put("appName", it.appName)
                        put("packageName", it.packageName)
                        put("accessType", it.accessType)
                        put("permissionStatus", it.permissionStatus)
                        put("sourceNote", it.sourceNote)
                        put("timestamp", it.timestamp)
                    })
                }
            })
        }
        return root.toString(2)
    }

    suspend fun exportSummaryCsv(): String {
        val favorites = dao.getAllFavorites()
        val sessions = dao.getAllTestSessions()
        val sb = StringBuilder()
        sb.appendLine("TIPE,NAMA_ATAU_LABEL,LATITUDE,LONGITUDE,AKURASI_M,SUMBER_ATAU_CATATAN,WAKTU_MS")
        favorites.forEach {
            val cleanName = it.name.replace(",", " ")
            val cleanNote = it.note.replace(",", " ").ifBlank { it.address.replace(",", " ") }
            sb.appendLine("FAVORIT,$cleanName,${it.latitude},${it.longitude},,$cleanNote,${it.updatedAt}")
        }
        sessions.forEach {
            val cleanLabel = it.label.replace(",", " ")
            sb.appendLine("SESI_TES,$cleanLabel,${it.latitude},${it.longitude},${it.accuracyMeters},${it.sourceMode},${it.startedAt}")
        }
        return sb.toString()
    }
}
