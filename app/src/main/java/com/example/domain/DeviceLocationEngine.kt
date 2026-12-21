package com.example.domain

import android.Manifest
import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.example.data.model.DeviceLocationStatus
import com.example.data.model.LocationTelemetry
import com.example.data.model.PermissionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.resume

data class GeocodeResult(
    val title: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double
)

sealed class MockProviderResult {
    data class Success(val message: String) : MockProviderResult()
    data class Unavailable(val reason: String) : MockProviderResult()
}

class DeviceLocationEngine(private val context: Context) {

    private val locationManager: LocationManager? =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private var activeListener: LocationListener? = null
    private var mockProviderRegistered = false

    fun getDeviceStatus(): DeviceLocationStatus {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val permState = when {
            hasFine -> PermissionState.GRANTED_PRECISE
            hasCoarse -> PermissionState.GRANTED_APPROXIMATE
            else -> PermissionState.DENIED
        }

        val lm = locationManager
        val serviceEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lm?.isLocationEnabled == true
        } else {
            (safeIsProviderEnabled(LocationManager.GPS_PROVIDER) ||
                safeIsProviderEnabled(LocationManager.NETWORK_PROVIDER))
        }

        val gpsEnabled = safeIsProviderEnabled(LocationManager.GPS_PROVIDER)
        val netEnabled = safeIsProviderEnabled(LocationManager.NETWORK_PROVIDER)
        val mockSelected = isAppSelectedAsMockLocationProvider()

        val mockNote = if (mockSelected) {
            "Dipilih sebagai aplikasi lokasi tiruan resmi di Opsi Pengembang. Indikator sistem tetap aktif."
        } else {
            "Belum dipilih di Opsi Pengembang. Pengujian tetap dapat berjalan secara internal di dalam Test Lab."
        }

        return DeviceLocationStatus(
            isLocationServiceEnabled = serviceEnabled,
            isGpsProviderEnabled = gpsEnabled,
            isNetworkProviderEnabled = netEnabled,
            permissionState = permState,
            hasFinePermission = hasFine,
            hasCoarsePermission = hasCoarse,
            isMockLocationAppSelected = mockSelected,
            mockStatusNote = mockNote,
            androidVersionLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        )
    }

    private fun safeIsProviderEnabled(provider: String): Boolean {
        return try {
            locationManager?.isProviderEnabled(provider) == true
        } catch (_: Exception) {
            false
        }
    }

    private fun isAppSelectedAsMockLocationProvider(): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_MOCK_LOCATION,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_MOCK_LOCATION,
                    Process.myUid(),
                    context.packageName
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun getBestLastKnownLocation(): LocationTelemetry? {
        val status = getDeviceStatus()
        if (!status.hasFinePermission && !status.hasCoarsePermission) return null
        val lm = locationManager ?: return null

        val providers = buildList {
            if (status.hasFinePermission && safeIsProviderEnabled(LocationManager.GPS_PROVIDER)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (safeIsProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
            add(LocationManager.PASSIVE_PROVIDER)
        }

        var best: Location? = null
        for (p in providers) {
            val loc = try {
                lm.getLastKnownLocation(p)
            } catch (_: SecurityException) {
                null
            } catch (_: Exception) {
                null
            } ?: continue
            if (best == null || loc.time > best.time) {
                best = loc
            }
        }
        return best?.toTelemetry()
    }

    @SuppressLint("MissingPermission")
    fun startListening(
        onLocation: (LocationTelemetry) -> Unit,
        onError: (String) -> Unit
    ) {
        stopListening()
        val status = getDeviceStatus()
        if (!status.hasFinePermission && !status.hasCoarsePermission) {
            onError("Izin lokasi belum diberikan.")
            return
        }
        if (!status.isLocationServiceEnabled) {
            onError("Layanan lokasi perangkat (GPS) sedang nonaktif.")
            return
        }
        val lm = locationManager ?: run {
            onError("LocationManager tidak tersedia pada perangkat ini.")
            return
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                onLocation(location.toTelemetry())
            }

            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }

        activeListener = listener
        var registeredAny = false

        try {
            if (status.hasFinePermission && safeIsProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    2500L,
                    1.0f,
                    listener,
                    Looper.getMainLooper()
                )
                registeredAny = true
            }
            if (safeIsProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    3000L,
                    5.0f,
                    listener,
                    Looper.getMainLooper()
                )
                registeredAny = true
            }
        } catch (e: SecurityException) {
            onError("Akses lokasi ditolak oleh sistem: ${e.message ?: "SecurityException"}")
            return
        } catch (e: Exception) {
            onError("Gagal memulai pemantauan lokasi: ${e.message ?: "Error tidak diketahui"}")
            return
        }

        if (!registeredAny) {
            onError("Tidak ada penyedia lokasi (GPS/Jaringan) yang aktif saat ini.")
        }
    }

    fun stopListening() {
        val listener = activeListener ?: return
        try {
            locationManager?.removeUpdates(listener)
        } catch (_: Exception) {
        }
        activeListener = null
    }

    /**
     * Transparent official Android Developer Options mock location push.
     * Never attempts to bypass or conceal mock location status flags.
     */
    fun pushTestProviderLocation(
        latitude: Double,
        longitude: Double,
        accuracy: Float,
        altitude: Double,
        speed: Float,
        bearing: Float,
        timestampMs: Long
    ): MockProviderResult {
        val lm = locationManager ?: return MockProviderResult.Unavailable("LocationManager tidak tersedia.")
        val provider = LocationManager.GPS_PROVIDER

        return try {
            if (!mockProviderRegistered) {
                try {
                    lm.removeTestProvider(provider)
                } catch (_: Exception) {
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    lm.addTestProvider(
                        provider,
                        false,
                        false,
                        false,
                        false,
                        true,
                        true,
                        true,
                        ProviderProperties.POWER_USAGE_LOW,
                        ProviderProperties.ACCURACY_FINE
                    )
                } else {
                    @Suppress("DEPRECATION")
                    lm.addTestProvider(
                        provider,
                        false,
                        false,
                        false,
                        false,
                        true,
                        true,
                        true,
                        1,
                        1
                    )
                }
                lm.setTestProviderEnabled(provider, true)
                mockProviderRegistered = true
            }

            val mockLoc = Location(provider).apply {
                this.latitude = latitude
                this.longitude = longitude
                this.accuracy = accuracy.coerceAtLeast(1f)
                this.altitude = altitude
                this.speed = speed.coerceAtLeast(0f)
                this.bearing = ((bearing % 360f) + 360f) % 360f
                this.time = timestampMs
                this.elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    this.verticalAccuracyMeters = accuracy.coerceAtLeast(1f)
                    this.speedAccuracyMetersPerSecond = 0.5f
                    this.bearingAccuracyDegrees = 5f
                }
            }
            lm.setTestProviderLocation(provider, mockLoc)
            MockProviderResult.Success("Lokasi pengujian dikirim secara transparan melalui Android Test Provider (flag mock tetap aktif).")
        } catch (_: SecurityException) {
            mockProviderRegistered = false
            MockProviderResult.Unavailable(
                "Android menolak akses Test Provider. Buka Opsi Pengembang → Pilih aplikasi lokasi tiruan → pilih GPS Freeze Pro. Mode simulasi internal tetap aktif."
            )
        } catch (e: Exception) {
            mockProviderRegistered = false
            MockProviderResult.Unavailable(
                "Test Provider tidak tersedia (${e.message ?: "kesalahan sistem"}). Mode simulasi internal tetap aktif."
            )
        }
    }

    fun clearTestProvider() {
        if (!mockProviderRegistered) return
        try {
            locationManager?.setTestProviderEnabled(LocationManager.GPS_PROVIDER, false)
            locationManager?.removeTestProvider(LocationManager.GPS_PROVIDER)
        } catch (_: Exception) {
        } finally {
            mockProviderRegistered = false
        }
    }

    suspend fun searchAddress(query: String): Result<List<GeocodeResult>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext Result.success(emptyList())
        if (!Geocoder.isPresent()) {
            return@withContext Result.failure(IOException("Layanan Geocoder tidak tersedia di perangkat ini."))
        }
        try {
            val geocoder = Geocoder(context, Locale.forLanguageTag("id-ID"))
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine<List<Address>> { cont ->
                    geocoder.getFromLocationName(trimmed, 6, object : Geocoder.GeocodeListener {
                        override fun onGeocode(result: MutableList<Address>) {
                            if (cont.isActive) cont.resume(result)
                        }

                        override fun onError(errorMessage: String?) {
                            if (cont.isActive) cont.resume(emptyList())
                        }
                    })
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(trimmed, 6).orEmpty()
            }
            Result.success(
                addresses.mapNotNull { addr ->
                    val title = addr.featureName?.takeIf { it.isNotBlank() }
                        ?: addr.locality?.takeIf { it.isNotBlank() }
                        ?: addr.getAddressLine(0)
                        ?: return@mapNotNull null
                    val subtitle = addr.getAddressLine(0) ?: listOfNotNull(
                        addr.subAdminArea, addr.adminArea, addr.countryName
                    ).joinToString(", ")
                    GeocodeResult(title, subtitle, addr.latitude, addr.longitude)
                }
            )
        } catch (e: IOException) {
            Result.failure(IOException("Pencarian alamat membutuhkan koneksi internet. Gunakan input koordinat manual saat offline."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reverseGeocode(lat: Double, lon: Double): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        try {
            val geocoder = Geocoder(context, Locale.forLanguageTag("id-ID"))
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine<List<Address>> { cont ->
                    geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(result: MutableList<Address>) {
                            if (cont.isActive) cont.resume(result)
                        }

                        override fun onError(errorMessage: String?) {
                            if (cont.isActive) cont.resume(emptyList())
                        }
                    })
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1).orEmpty()
            }
            addresses.firstOrNull()?.getAddressLine(0)
        } catch (_: Exception) {
            null
        }
    }

    private fun Location.toTelemetry(): LocationTelemetry {
        val isMock = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            this.isMock
        } else {
            @Suppress("DEPRECATION")
            this.isFromMockProvider
        }
        return LocationTelemetry(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = if (hasAccuracy()) accuracy else null,
            altitudeMeters = if (hasAltitude()) altitude else null,
            speedMps = if (hasSpeed()) speed else null,
            bearingDeg = if (hasBearing()) bearing else null,
            timestampMs = time.takeIf { it > 0L } ?: System.currentTimeMillis(),
            provider = provider ?: "unknown",
            isFromMockProvider = isMock,
            isSimulatedInApp = false
        )
    }
}
