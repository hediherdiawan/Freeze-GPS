package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ConfigAuditLogEntity
import com.example.data.local.FavoriteLocationEntity
import com.example.data.local.GpsFreezeDatabase
import com.example.data.local.LocationAccessLogEntity
import com.example.data.local.TestSessionEntity
import com.example.data.model.DeviceLocationStatus
import com.example.data.model.InstalledAppPrivacyInfo
import com.example.data.model.LocationTelemetry
import com.example.data.model.PermissionState
import com.example.data.model.SimulationState
import com.example.data.model.TestSourceMode
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.UserSettings
import com.example.data.repository.GpsFreezeRepository
import com.example.domain.DeviceLocationEngine
import com.example.domain.GeocodeResult
import com.example.domain.LocationFormatter
import com.example.domain.MockProviderResult
import com.example.domain.OsmTileCache
import com.example.domain.PrivacyInspector
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed class UiEvent {
    data class Toast(val message: String, val isError: Boolean = false) : UiEvent()
    data class ShareText(val title: String, val content: String, val mimeType: String) : UiEvent()
}

data class LocationSelectorState(
    val selectedLat: Double = -6.2088,
    val selectedLon: Double = 106.8456,
    val selectedAddress: String = "",
    val zoomLevel: Int = 14,
    val searchQuery: String = "",
    val searchResults: List<GeocodeResult> = emptyList(),
    val isSearching: Boolean = false,
    val isResolvingAddress: Boolean = false
)

class GpsFreezeViewModel(application: Application) : AndroidViewModel(application) {

    private val db = GpsFreezeDatabase.getInstance(application)
    private val preferences = AppPreferences(application)
    private val repository = GpsFreezeRepository(db.dao(), preferences)
    val locationEngine = DeviceLocationEngine(application)
    val privacyInspector = PrivacyInspector(application)
    val tileCache = OsmTileCache(application)

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    val settings: StateFlow<UserSettings> = repository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserSettings()
    )

    val favorites: StateFlow<List<FavoriteLocationEntity>> = repository.favoritesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val testSessions: StateFlow<List<TestSessionEntity>> = repository.testSessionsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val configLogs: StateFlow<List<ConfigAuditLogEntity>> = repository.configLogsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val accessLogs: StateFlow<List<LocationAccessLogEntity>> = repository.accessLogsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _deviceStatus = MutableStateFlow(locationEngine.getDeviceStatus())
    val deviceStatus: StateFlow<DeviceLocationStatus> = _deviceStatus.asStateFlow()

    private val _actualLocation = MutableStateFlow<LocationTelemetry?>(null)
    val actualLocation: StateFlow<LocationTelemetry?> = _actualLocation.asStateFlow()

    private val _isFetchingLocation = MutableStateFlow(false)
    val isFetchingLocation: StateFlow<Boolean> = _isFetchingLocation.asStateFlow()

    private val _locationError = MutableStateFlow<String?>(null)
    val locationError: StateFlow<String?> = _locationError.asStateFlow()

    private val _selector = MutableStateFlow(LocationSelectorState())
    val selector: StateFlow<LocationSelectorState> = _selector.asStateFlow()

    private val _simulation = MutableStateFlow(SimulationState())
    val simulation: StateFlow<SimulationState> = _simulation.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppPrivacyInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppPrivacyInfo>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private var simTickerJob: Job? = null
    private var lastLoggedAccessTime = 0L

    init {
        refreshDeviceStatus()
        viewModelScope.launch {
            val saved = repository.settingsFlow.first()
            if (saved.hasLastTestCoords) {
                _selector.update {
                    it.copy(
                        selectedLat = saved.lastTestLat,
                        selectedLon = saved.lastTestLon
                    )
                }
                _simulation.update {
                    it.copy(
                        latitude = saved.lastTestLat,
                        longitude = saved.lastTestLon,
                        accuracyMeters = saved.lastTestAccuracy,
                        altitudeMeters = saved.lastTestAltitude,
                        label = saved.lastTestLabel,
                        sourceMode = if (saved.useSystemMockProvider) {
                            TestSourceMode.ANDROID_TEST_PROVIDER
                        } else {
                            TestSourceMode.SIMULATED_IN_APP
                        }
                    )
                }
            }
        }
        // Try reading last known location immediately if permission already granted
        val currentStatus = locationEngine.getDeviceStatus()
        if (currentStatus.hasFinePermission || currentStatus.hasCoarsePermission) {
            fetchCurrentLocation(silent = true)
        }
        loadInstalledApps()
    }

    fun refreshDeviceStatus() {
        val status = locationEngine.getDeviceStatus()
        _deviceStatus.value = status
    }

    fun onPermissionResult() {
        refreshDeviceStatus()
        val status = _deviceStatus.value
        viewModelScope.launch {
            val label = when (status.permissionState) {
                PermissionState.GRANTED_PRECISE -> "Diizinkan (Presisi)"
                PermissionState.GRANTED_APPROXIMATE -> "Diizinkan (Perkiraan)"
                PermissionState.DENIED -> "Ditolak"
            }
            repository.logConfig("Izin", "Perubahan Izin Lokasi Aplikasi", "Status: $label")
            if (status.hasFinePermission || status.hasCoarsePermission) {
                emitToast("Izin lokasi aktif: $label")
                fetchCurrentLocation(silent = false)
            } else {
                _locationError.value = "Izin lokasi ditolak. Fitur lokal dan Test Lab internal tetap dapat digunakan."
                emitToast("Izin lokasi ditolak. Fitur lokal tetap berjalan normal.", isError = true)
            }
        }
    }

    fun fetchCurrentLocation(silent: Boolean = false) {
        refreshDeviceStatus()
        val status = _deviceStatus.value
        if (!status.hasFinePermission && !status.hasCoarsePermission) {
            _locationError.value = "Izin lokasi belum diberikan. Berikan izin untuk membaca GPS aktual."
            if (!silent) {
                emitToast("Berikan izin lokasi terlebih dahulu untuk membaca GPS perangkat.", isError = true)
            }
            return
        }
        if (!status.isLocationServiceEnabled) {
            _locationError.value = "Layanan lokasi perangkat sedang nonaktif. Aktifkan di Pengaturan."
            if (!silent) {
                emitToast("Layanan lokasi perangkat sedang nonaktif.", isError = true)
            }
            return
        }

        _isFetchingLocation.value = true
        _locationError.value = null

        val lastKnown = locationEngine.getBestLastKnownLocation()
        if (lastKnown != null) {
            _actualLocation.value = lastKnown
            _isFetchingLocation.value = false
            logOwnAccessIfThrottled(lastKnown)
        }

        locationEngine.startListening(
            onLocation = { telemetry ->
                _actualLocation.value = telemetry
                _isFetchingLocation.value = false
                _locationError.value = null
                logOwnAccessIfThrottled(telemetry)
            },
            onError = { message ->
                _isFetchingLocation.value = false
                _locationError.value = message
                if (!silent) {
                    emitToast(message, isError = true)
                }
            }
        )
    }

    private fun logOwnAccessIfThrottled(telemetry: LocationTelemetry) {
        val now = System.currentTimeMillis()
        if (now - lastLoggedAccessTime < 15_000L) return
        lastLoggedAccessTime = now
        val status = _deviceStatus.value
        val permLabel = when (status.permissionState) {
            PermissionState.GRANTED_PRECISE -> "Presisi"
            PermissionState.GRANTED_APPROXIMATE -> "Perkiraan"
            PermissionState.DENIED -> "Ditolak"
        }
        viewModelScope.launch {
            repository.logAccess(
                appName = "GPS Freeze Pro",
                packageName = getApplication<Application>().packageName,
                accessType = "Pembacaan ${telemetry.provider.uppercase()}" + if (telemetry.isFromMockProvider) " (Mock)" else "",
                permissionStatus = permLabel,
                sourceNote = "Pembacaan langsung saat aplikasi aktif di foreground"
            )
        }
    }

    fun useActualLocationInSelector() {
        val actual = _actualLocation.value
        if (actual == null) {
            fetchCurrentLocation(silent = false)
            return
        }
        updateSelectedCoordinates(actual.latitude, actual.longitude, resolveAddress = true)
        emitToast("Koordinat dipindahkan ke lokasi aktual perangkat.")
    }

    fun updateSelectedCoordinates(lat: Double, lon: Double, resolveAddress: Boolean = false) {
        val clampedLat = lat.coerceIn(-85.0511, 85.0511)
        val wrappedLon = when {
            lon > 180.0 -> ((lon + 180.0) % 360.0) - 180.0
            lon < -180.0 -> ((lon - 180.0) % 360.0) + 180.0
            else -> lon
        }
        _selector.update { it.copy(selectedLat = clampedLat, selectedLon = wrappedLon) }
        _simulation.update { it.copy(latitude = clampedLat, longitude = wrappedLon) }

        if (resolveAddress) {
            _selector.update { it.copy(isResolvingAddress = true) }
            viewModelScope.launch {
                val addr = locationEngine.reverseGeocode(clampedLat, wrappedLon)
                _selector.update {
                    it.copy(
                        selectedAddress = addr ?: "",
                        isResolvingAddress = false
                    )
                }
            }
        }
    }

    fun setMapZoom(zoom: Int) {
        _selector.update { it.copy(zoomLevel = zoom.coerceIn(2, 18)) }
    }

    fun onSearchQueryChange(query: String) {
        _selector.update { it.copy(searchQuery = query) }
        if (query.isBlank()) {
            _selector.update { it.copy(searchResults = emptyList(), isSearching = false) }
        }
    }

    fun executeAddressSearch() {
        val q = _selector.value.searchQuery.trim()
        if (q.isEmpty()) {
            emitToast("Masukkan nama tempat atau alamat terlebih dahulu.", isError = true)
            return
        }
        // Also allow pasting "lat, lon" directly into search
        val parts = q.split(",").map { it.trim().toDoubleOrNull() }
        if (parts.size == 2 && LocationFormatter.isValidLatitude(parts[0]) && LocationFormatter.isValidLongitude(parts[1])) {
            updateSelectedCoordinates(parts[0]!!, parts[1]!!, resolveAddress = true)
            _selector.update { it.copy(searchResults = emptyList(), isSearching = false) }
            emitToast("Koordinat langsung diterapkan dari input.")
            return
        }

        _selector.update { it.copy(isSearching = true) }
        viewModelScope.launch {
            val result = locationEngine.searchAddress(q)
            result.onSuccess { list ->
                _selector.update { it.copy(searchResults = list, isSearching = false) }
                if (list.isEmpty()) {
                    emitToast("Alamat tidak ditemukan. Coba kata kunci lain atau input koordinat manual.", isError = true)
                }
            }.onFailure { err ->
                _selector.update { it.copy(searchResults = emptyList(), isSearching = false) }
                emitToast(err.message ?: "Pencarian gagal.", isError = true)
            }
        }
    }

    fun selectSearchResult(item: GeocodeResult) {
        _selector.update {
            it.copy(
                selectedLat = item.latitude,
                selectedLon = item.longitude,
                selectedAddress = item.subtitle,
                searchResults = emptyList(),
                zoomLevel = maxOf(it.zoomLevel, 15)
            )
        }
        _simulation.update {
            it.copy(
                latitude = item.latitude,
                longitude = item.longitude,
                label = item.title
            )
        }
        emitToast("Lokasi dipilih: ${item.title}")
    }

    fun saveFavorite(name: String, note: String) {
        if (name.isBlank()) {
            emitToast("Nama lokasi favorit tidak boleh kosong.", isError = true)
            return
        }
        val sel = _selector.value
        viewModelScope.launch {
            repository.addFavorite(name, sel.selectedAddress, sel.selectedLat, sel.selectedLon, note)
            emitToast("Lokasi \"$name\" disimpan ke favorit lokal.")
        }
    }

    fun updateFavorite(item: FavoriteLocationEntity) {
        viewModelScope.launch {
            repository.updateFavorite(item)
            emitToast("Favorit \"${item.name}\" diperbarui.")
        }
    }

    fun deleteFavorite(item: FavoriteLocationEntity) {
        viewModelScope.launch {
            repository.deleteFavorite(item)
            emitToast("Favorit \"${item.name}\" dihapus.")
        }
    }

    fun loadFavoriteIntoSelector(item: FavoriteLocationEntity) {
        _selector.update {
            it.copy(
                selectedLat = item.latitude,
                selectedLon = item.longitude,
                selectedAddress = item.address,
                zoomLevel = maxOf(it.zoomLevel, 15)
            )
        }
        _simulation.update {
            it.copy(
                latitude = item.latitude,
                longitude = item.longitude,
                label = item.name
            )
        }
        emitToast("Memuat koordinat favorit: ${item.name}")
    }

    // Test Lab Controls
    fun updateSimulationParams(
        label: String? = null,
        lat: Double? = null,
        lon: Double? = null,
        accuracy: Float? = null,
        altitude: Double? = null,
        speed: Float? = null,
        bearing: Float? = null,
        useCustomTimestamp: Boolean? = null,
        customTimestampMs: Long? = null,
        sourceMode: TestSourceMode? = null
    ) {
        _simulation.update { s ->
            s.copy(
                label = label ?: s.label,
                latitude = lat?.coerceIn(-90.0, 90.0) ?: s.latitude,
                longitude = lon?.coerceIn(-180.0, 180.0) ?: s.longitude,
                accuracyMeters = accuracy?.coerceIn(1.0f, 500.0f) ?: s.accuracyMeters,
                altitudeMeters = altitude ?: s.altitudeMeters,
                speedMps = speed?.coerceIn(0f, 150f) ?: s.speedMps,
                bearingDeg = bearing?.let { ((it % 360f) + 360f) % 360f } ?: s.bearingDeg,
                useCustomTimestamp = useCustomTimestamp ?: s.useCustomTimestamp,
                customTimestampMs = customTimestampMs ?: s.customTimestampMs,
                sourceMode = sourceMode ?: s.sourceMode
            )
        }
        if (lat != null || lon != null) {
            _selector.update {
                it.copy(
                    selectedLat = _simulation.value.latitude,
                    selectedLon = _simulation.value.longitude
                )
            }
        }
    }

    fun startSimulation() {
        refreshDeviceStatus()
        val s = _simulation.value
        val ts = if (s.useCustomTimestamp) s.customTimestampMs else System.currentTimeMillis()
        var actualMode = s.sourceMode
        var systemMockSucceeded = false
        var feedbackMsg = "Sesi simulasi internal aktif di dalam lingkungan Test Lab."

        if (s.sourceMode == TestSourceMode.ANDROID_TEST_PROVIDER) {
            when (
                val pushResult = locationEngine.pushTestProviderLocation(
                    latitude = s.latitude,
                    longitude = s.longitude,
                    accuracy = s.accuracyMeters,
                    altitude = s.altitudeMeters,
                    speed = s.speedMps,
                    bearing = s.bearingDeg,
                    timestampMs = ts
                )
            ) {
                is MockProviderResult.Success -> {
                    systemMockSucceeded = true
                    feedbackMsg = pushResult.message
                }
                is MockProviderResult.Unavailable -> {
                    actualMode = TestSourceMode.SIMULATED_IN_APP
                    feedbackMsg = pushResult.reason
                }
            }
        }

        viewModelScope.launch {
            val sessionId = repository.startTestSession(
                label = s.label.ifBlank { "Titik Uji ${LocationFormatter.formatCoord(s.latitude, true, "DD")}" },
                lat = s.latitude,
                lon = s.longitude,
                accuracy = s.accuracyMeters,
                altitude = s.altitudeMeters,
                speed = s.speedMps,
                bearing = s.bearingDeg,
                sourceMode = if (systemMockSucceeded) "ANDROID_TEST_PROVIDER" else "SIMULATED_IN_APP",
                customTimestampMs = ts
            )
            _simulation.update {
                it.copy(
                    isActive = true,
                    activeSessionId = sessionId,
                    sourceMode = actualMode,
                    systemMockActive = systemMockSucceeded,
                    statusMessage = feedbackMsg
                )
            }
            emitToast(feedbackMsg, isError = s.sourceMode == TestSourceMode.ANDROID_TEST_PROVIDER && !systemMockSucceeded)
            startSimulationTicker()
        }
    }

    private fun startSimulationTicker() {
        simTickerJob?.cancel()
        simTickerJob = viewModelScope.launch {
            while (isActive && _simulation.value.isActive) {
                val cur = _simulation.value
                if (cur.systemMockActive) {
                    val ts = if (cur.useCustomTimestamp) cur.customTimestampMs else System.currentTimeMillis()
                    locationEngine.pushTestProviderLocation(
                        latitude = cur.latitude,
                        longitude = cur.longitude,
                        accuracy = cur.accuracyMeters,
                        altitude = cur.altitudeMeters,
                        speed = cur.speedMps,
                        bearing = cur.bearingDeg,
                        timestampMs = ts
                    )
                }
                delay(2000L)
            }
        }
    }

    fun stopSimulation() {
        simTickerJob?.cancel()
        simTickerJob = null
        val cur = _simulation.value
        if (cur.systemMockActive) {
            locationEngine.clearTestProvider()
        }
        viewModelScope.launch {
            repository.stopTestSession(cur.activeSessionId)
            _simulation.update {
                it.copy(
                    isActive = false,
                    activeSessionId = null,
                    systemMockActive = false,
                    statusMessage = "Simulasi dihentikan. Data lokasi kembali ke pembacaan normal."
                )
            }
            emitToast("Simulasi dihentikan.")
        }
    }

    fun deleteTestSession(id: Long) {
        viewModelScope.launch {
            repository.deleteTestSession(id)
            emitToast("Riwayat sesi dihapus.")
        }
    }

    // Privacy Inspector
    fun loadInstalledApps() {
        _isLoadingApps.value = true
        viewModelScope.launch {
            val list = privacyInspector.loadVisibleAppsPrivacy()
            _installedApps.value = list
            _isLoadingApps.value = false
        }
    }

    fun openAppSettings(packageName: String) {
        if (!privacyInspector.openAppPermissionSettings(packageName)) {
            emitToast("Tidak dapat membuka halaman pengaturan aplikasi ini.", isError = true)
        }
    }

    fun openLocationSettings() {
        if (!privacyInspector.openDeviceLocationSettings()) {
            emitToast("Tidak dapat membuka Pengaturan Lokasi perangkat.", isError = true)
        }
    }

    fun openDeveloperOptions() {
        if (!privacyInspector.openDeveloperOptions()) {
            emitToast("Tidak dapat membuka Opsi Pengembang. Aktifkan di Tentang Ponsel terlebih dahulu.", isError = true)
        }
    }

    fun openPrivacySettings() {
        if (!privacyInspector.openPrivacySettings()) {
            emitToast("Tidak dapat membuka Pengaturan Privasi Android.", isError = true)
        }
    }

    // Settings
    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setDarkTheme(enabled)
            repository.logConfig("Tampilan", "Ubah Tema", if (enabled) "Mode Gelap Aktif" else "Mode Terang Aktif")
        }
    }

    fun setGlassEffect(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setGlassEffect(enabled)
            repository.logConfig("Tampilan", "Efek Glassmorphism", if (enabled) "Aktif" else "Minimal")
        }
    }

    fun setCoordinateFormat(format: String) {
        viewModelScope.launch {
            preferences.setCoordinateFormat(format)
            repository.logConfig("Format", "Format Koordinat", if (format == "DMS") "Derajat/Menit/Detik (DMS)" else "Desimal (DD)")
        }
    }

    fun setUseOnlineTiles(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setUseOnlineTiles(enabled)
            repository.logConfig("Peta", "Mode Tile Peta", if (enabled) "Online + Cache Lokal" else "Grid Koordinat Offline")
        }
    }

    fun clearMapTileCache() {
        tileCache.clearCache()
        emitToast("Cache tile peta lokal berhasil dibersihkan.")
    }

    fun exportJson() {
        viewModelScope.launch {
            try {
                val json = repository.exportAllAsJson()
                repository.logConfig("Data", "Ekspor JSON Lokal", "Seluruh data lokal disiapkan untuk dibagikan")
                _events.emit(UiEvent.ShareText("Ekspor GPS Freeze Pro (JSON)", json, "application/json"))
            } catch (e: Exception) {
                emitToast("Gagal mengekspor data: ${e.message}", isError = true)
            }
        }
    }

    fun exportCsv() {
        viewModelScope.launch {
            try {
                val csv = repository.exportSummaryCsv()
                repository.logConfig("Data", "Ekspor CSV Lokal", "Ringkasan favorit & sesi pengujian disiapkan")
                _events.emit(UiEvent.ShareText("Ekspor GPS Freeze Pro (CSV)", csv, "text/csv"))
            } catch (e: Exception) {
                emitToast("Gagal mengekspor CSV: ${e.message}", isError = true)
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllHistoryOnly()
            emitToast("Seluruh riwayat sesi dan log lokal telah dihapus.")
        }
    }

    fun clearAllData() {
        stopSimulation()
        viewModelScope.launch {
            repository.clearAllDataIncludingFavorites()
            emitToast("Seluruh data lokal GPS Freeze Pro telah direset.")
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        emitToast("$label disalin ke papan klip.")
    }

    fun emitToast(message: String, isError: Boolean = false) {
        viewModelScope.launch {
            _events.emit(UiEvent.Toast(message, isError))
        }
    }

    override fun onCleared() {
        simTickerJob?.cancel()
        locationEngine.stopListening()
        if (_simulation.value.systemMockActive) {
            locationEngine.clearTestProvider()
        }
        super.onCleared()
    }
}
