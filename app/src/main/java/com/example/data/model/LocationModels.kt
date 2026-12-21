package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class LocationTelemetry(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?,
    val altitudeMeters: Double?,
    val speedMps: Float?,
    val bearingDeg: Float?,
    val timestampMs: Long,
    val provider: String,
    val isFromMockProvider: Boolean,
    val isSimulatedInApp: Boolean = false
)

enum class PermissionState {
    GRANTED_PRECISE,
    GRANTED_APPROXIMATE,
    DENIED
}

@Immutable
data class DeviceLocationStatus(
    val isLocationServiceEnabled: Boolean = false,
    val isGpsProviderEnabled: Boolean = false,
    val isNetworkProviderEnabled: Boolean = false,
    val permissionState: PermissionState = PermissionState.DENIED,
    val hasFinePermission: Boolean = false,
    val hasCoarsePermission: Boolean = false,
    val isMockLocationAppSelected: Boolean = false,
    val mockStatusNote: String = "",
    val androidVersionLabel: String = ""
)

enum class TestSourceMode(val label: String) {
    SIMULATED_IN_APP("Simulasi Internal App"),
    ANDROID_TEST_PROVIDER("Android Test Provider (Developer Options)")
}

@Immutable
data class SimulationState(
    val isActive: Boolean = false,
    val activeSessionId: Long? = null,
    val label: String = "",
    val latitude: Double = -6.2088,
    val longitude: Double = 106.8456,
    val accuracyMeters: Float = 8.0f,
    val altitudeMeters: Double = 12.0,
    val speedMps: Float = 0.0f,
    val bearingDeg: Float = 0.0f,
    val customTimestampMs: Long = System.currentTimeMillis(),
    val useCustomTimestamp: Boolean = false,
    val sourceMode: TestSourceMode = TestSourceMode.SIMULATED_IN_APP,
    val systemMockActive: Boolean = false,
    val statusMessage: String = ""
) {
    fun toTelemetry(): LocationTelemetry {
        val ts = if (useCustomTimestamp) customTimestampMs else System.currentTimeMillis()
        return LocationTelemetry(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = accuracyMeters,
            altitudeMeters = altitudeMeters,
            speedMps = speedMps,
            bearingDeg = bearingDeg,
            timestampMs = ts,
            provider = if (systemMockActive) "gps (test provider)" else "test-lab (in-app)",
            isFromMockProvider = systemMockActive,
            isSimulatedInApp = !systemMockActive
        )
    }
}

enum class AppPermissionLevel(val label: String) {
    ALLOW_FOREGROUND_PRECISE("Presisi (Saat Digunakan)"),
    ALLOW_FOREGROUND_COARSE("Perkiraan (Saat Digunakan)"),
    ALLOW_BACKGROUND("Izinkan Sepanjang Waktu"),
    DENIED_OR_NOT_GRANTED("Ditolak / Tidak Diminta"),
    NO_LOCATION_DECLARED("Tidak Mendeklarasikan Izin")
}

@Immutable
data class InstalledAppPrivacyInfo(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val declaresFine: Boolean,
    val declaresCoarse: Boolean,
    val declaresBackground: Boolean,
    val permissionLevel: AppPermissionLevel,
    val isSystemApp: Boolean
)
