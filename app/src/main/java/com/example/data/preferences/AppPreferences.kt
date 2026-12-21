package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gpsFreezeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gps_freeze_settings"
)

data class UserSettings(
    val darkTheme: Boolean = true,
    val glassEffect: Boolean = true,
    val coordinateFormat: String = "DD", // "DD" or "DMS"
    val useOnlineTiles: Boolean = true,
    val useSystemMockProvider: Boolean = false,
    val hasLastTestCoords: Boolean = false,
    val lastTestLat: Double = -6.2088,
    val lastTestLon: Double = 106.8456,
    val lastTestAccuracy: Float = 8.0f,
    val lastTestAltitude: Double = 12.0,
    val lastTestLabel: String = ""
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val GLASS_EFFECT = booleanPreferencesKey("glass_effect")
        val COORD_FORMAT = stringPreferencesKey("coord_format")
        val USE_ONLINE_TILES = booleanPreferencesKey("use_online_tiles")
        val USE_SYSTEM_MOCK_PROVIDER = booleanPreferencesKey("use_system_mock_provider")
        val HAS_LAST_TEST_COORDS = booleanPreferencesKey("has_last_test_coords")
        val LAST_TEST_LAT = doublePreferencesKey("last_test_lat")
        val LAST_TEST_LON = doublePreferencesKey("last_test_lon")
        val LAST_TEST_ACC = floatPreferencesKey("last_test_acc")
        val LAST_TEST_ALT = doublePreferencesKey("last_test_alt")
        val LAST_TEST_LABEL = stringPreferencesKey("last_test_label")
    }

    val settingsFlow: Flow<UserSettings> = context.gpsFreezeDataStore.data.map { prefs ->
        UserSettings(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            glassEffect = prefs[Keys.GLASS_EFFECT] ?: true,
            coordinateFormat = prefs[Keys.COORD_FORMAT] ?: "DD",
            useOnlineTiles = prefs[Keys.USE_ONLINE_TILES] ?: true,
            useSystemMockProvider = prefs[Keys.USE_SYSTEM_MOCK_PROVIDER] ?: false,
            hasLastTestCoords = prefs[Keys.HAS_LAST_TEST_COORDS] ?: false,
            lastTestLat = prefs[Keys.LAST_TEST_LAT] ?: -6.2088,
            lastTestLon = prefs[Keys.LAST_TEST_LON] ?: 106.8456,
            lastTestAccuracy = prefs[Keys.LAST_TEST_ACC] ?: 8.0f,
            lastTestAltitude = prefs[Keys.LAST_TEST_ALT] ?: 12.0,
            lastTestLabel = prefs[Keys.LAST_TEST_LABEL] ?: ""
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.gpsFreezeDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setGlassEffect(enabled: Boolean) {
        context.gpsFreezeDataStore.edit { it[Keys.GLASS_EFFECT] = enabled }
    }

    suspend fun setCoordinateFormat(format: String) {
        context.gpsFreezeDataStore.edit { it[Keys.COORD_FORMAT] = format }
    }

    suspend fun setUseOnlineTiles(enabled: Boolean) {
        context.gpsFreezeDataStore.edit { it[Keys.USE_ONLINE_TILES] = enabled }
    }

    suspend fun setUseSystemMockProvider(enabled: Boolean) {
        context.gpsFreezeDataStore.edit { it[Keys.USE_SYSTEM_MOCK_PROVIDER] = enabled }
    }

    suspend fun saveLastTestCoords(
        latitude: Double,
        longitude: Double,
        accuracy: Float,
        altitude: Double,
        label: String
    ) {
        context.gpsFreezeDataStore.edit {
            it[Keys.HAS_LAST_TEST_COORDS] = true
            it[Keys.LAST_TEST_LAT] = latitude
            it[Keys.LAST_TEST_LON] = longitude
            it[Keys.LAST_TEST_ACC] = accuracy
            it[Keys.LAST_TEST_ALT] = altitude
            it[Keys.LAST_TEST_LABEL] = label
        }
    }

    suspend fun clearAllSettings() {
        context.gpsFreezeDataStore.edit { it.clear() }
    }
}
