package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GpsFreezeDao {

    // Favorite Locations
    @Query("SELECT * FROM favorite_locations ORDER BY updatedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteLocationEntity>>

    @Query("SELECT * FROM favorite_locations ORDER BY updatedAt DESC")
    suspend fun getAllFavorites(): List<FavoriteLocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(item: FavoriteLocationEntity): Long

    @Update
    suspend fun updateFavorite(item: FavoriteLocationEntity)

    @Delete
    suspend fun deleteFavorite(item: FavoriteLocationEntity)

    @Query("DELETE FROM favorite_locations")
    suspend fun clearFavorites()

    // Test Sessions
    @Query("SELECT * FROM test_sessions ORDER BY startedAt DESC")
    fun observeTestSessions(): Flow<List<TestSessionEntity>>

    @Query("SELECT * FROM test_sessions ORDER BY startedAt DESC")
    suspend fun getAllTestSessions(): List<TestSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTestSession(session: TestSessionEntity): Long

    @Query("UPDATE test_sessions SET isActive = 0, endedAt = :endedAt WHERE id = :id")
    suspend fun finishTestSession(id: Long, endedAt: Long)

    @Query("UPDATE test_sessions SET isActive = 0, endedAt = :endedAt WHERE isActive = 1")
    suspend fun finishAllActiveSessions(endedAt: Long)

    @Query("DELETE FROM test_sessions WHERE id = :id")
    suspend fun deleteTestSessionById(id: Long)

    @Query("DELETE FROM test_sessions")
    suspend fun clearTestSessions()

    // Config Audit Logs
    @Query("SELECT * FROM config_audit_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeConfigLogs(): Flow<List<ConfigAuditLogEntity>>

    @Query("SELECT * FROM config_audit_logs ORDER BY timestamp DESC")
    suspend fun getAllConfigLogs(): List<ConfigAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfigLog(log: ConfigAuditLogEntity)

    @Query("DELETE FROM config_audit_logs")
    suspend fun clearConfigLogs()

    // Location Access Logs (App's own real reads + transparent device observation events)
    @Query("SELECT * FROM location_access_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeAccessLogs(): Flow<List<LocationAccessLogEntity>>

    @Query("SELECT * FROM location_access_logs ORDER BY timestamp DESC")
    suspend fun getAllAccessLogs(): List<LocationAccessLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccessLog(log: LocationAccessLogEntity)

    @Query("DELETE FROM location_access_logs")
    suspend fun clearAccessLogs()
}
