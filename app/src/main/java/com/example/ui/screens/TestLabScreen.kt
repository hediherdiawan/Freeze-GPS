package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TestSessionEntity
import com.example.data.model.DeviceLocationStatus
import com.example.data.model.LocationTelemetry
import com.example.data.model.SimulationState
import com.example.data.model.TestSourceMode
import com.example.domain.LocationFormatter
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TransparencyBanner
import com.example.ui.theme.GpsTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

@Composable
fun TestLabScreen(
    simulation: SimulationState,
    actualLocation: LocationTelemetry?,
    deviceStatus: DeviceLocationStatus,
    testSessions: List<TestSessionEntity>,
    coordFormat: String,
    glassEnabled: Boolean,
    onUpdateParams: (
        label: String?,
        lat: Double?,
        lon: Double?,
        accuracy: Float?,
        altitude: Double?,
        speed: Float?,
        bearing: Float?,
        useCustomTimestamp: Boolean?,
        customTimestampMs: Long?,
        sourceMode: TestSourceMode?
    ) -> Unit,
    onStartSimulation: () -> Unit,
    onStopSimulation: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onLoadSession: (TestSessionEntity) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onValidationError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = GpsTheme.extended
    var latText by remember { mutableStateOf(String.format(Locale.US, "%.6f", simulation.latitude)) }
    var lonText by remember { mutableStateOf(String.format(Locale.US, "%.6f", simulation.longitude)) }
    var altText by remember { mutableStateOf(String.format(Locale.US, "%.1f", simulation.altitudeMeters)) }

    LaunchedEffect(simulation.latitude, simulation.longitude, simulation.altitudeMeters) {
        latText = String.format(Locale.US, "%.6f", simulation.latitude)
        lonText = String.format(Locale.US, "%.6f", simulation.longitude)
        altText = String.format(Locale.US, "%.1f", simulation.altitudeMeters)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "GPS Test Lab",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Laboratorium pengujian lokasi transparan & aman",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Transparency Commitment Notice
        item {
            TransparencyBanner(
                title = "Transparansi Pengujian Android",
                body = "GPS Freeze Pro tidak pernah menyembunyikan indikator mock location, tidak mengakali deteksi aplikasi lain, dan tidak melakukan hooking sistem. Jika memakai Android Test Provider, status mock resmi Android tetap aktif.",
                icon = Icons.Rounded.Info,
                tint = ext.cyan,
                containerColor = ext.cyanContainer
            )
        }

        // Active Control Hero Card
        item {
            val activeAccent = if (simulation.isActive) ext.warning else ext.cyan
            GlassCard(
                glassEnabled = glassEnabled,
                borderColor = activeAccent.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = if (simulation.isActive) {
                            if (simulation.systemMockActive) "TEST PROVIDER AKTIF" else "SIMULASI INTERNAL AKTIF"
                        } else {
                            "LAB SIAGA"
                        },
                        dotColor = if (simulation.isActive) ext.warning else ext.active,
                        containerColor = if (simulation.isActive) ext.warningContainer else ext.activeContainer
                    )
                    Text(
                        text = if (simulation.systemMockActive) "MOCK OS: ON" else "ISOLASI: APP",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = LocationFormatter.formatPair(simulation.latitude, simulation.longitude, coordFormat),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (simulation.statusMessage.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = simulation.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(12.dp))

                if (simulation.isActive) {
                    Button(
                        onClick = onStopSimulation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("testlab_stop_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.danger,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Hentikan Simulasi")
                    }
                } else {
                    Button(
                        onClick = {
                            val lat = latText.trim().replace(",", ".").toDoubleOrNull()
                            val lon = lonText.trim().replace(",", ".").toDoubleOrNull()
                            val alt = altText.trim().replace(",", ".").toDoubleOrNull() ?: simulation.altitudeMeters
                            if (!LocationFormatter.isValidLatitude(lat) || !LocationFormatter.isValidLongitude(lon)) {
                                onValidationError("Periksa kembali koordinat Latitude/Longitude sebelum memulai.")
                            } else {
                                onUpdateParams(null, lat, lon, null, alt, null, null, null, null, null)
                                onStartSimulation()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("testlab_start_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.cyan,
                            contentColor = Color(0xFF031320)
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Mulai Sesi Pengujian")
                    }
                }
            }
        }

        // Source Mode Selector
        item {
            GlassCard(glassEnabled = glassEnabled, modifier = Modifier.fillMaxWidth()) {
                SectionHeader(
                    title = "Mode Sumber Data Pengujian",
                    subtitle = "Pilih isolasi internal atau mekanisme resmi Android",
                    icon = Icons.Rounded.DeveloperMode
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TestSourceMode.entries.forEach { mode ->
                        val selected = simulation.sourceMode == mode
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) ext.cyanContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) ext.cyan.copy(alpha = 0.6f) else ext.subtleBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .testTag("testlab_mode_${mode.name}")
                                .clickable {
                                    onUpdateParams(null, null, null, null, null, null, null, null, null, mode)
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) ext.cyan else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when (mode) {
                                        TestSourceMode.SIMULATED_IN_APP ->
                                            "Aman & langsung berjalan tanpa Opsi Pengembang. Data hanya dipakai di dalam aplikasi ini."
                                        TestSourceMode.ANDROID_TEST_PROVIDER ->
                                            "Memakai LocationManager.addTestProvider resmi Android. Wajib memilih aplikasi di Opsi Pengembang. Flag mock sistem tetap terlihat."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (simulation.sourceMode == TestSourceMode.ANDROID_TEST_PROVIDER && !deviceStatus.isMockLocationAppSelected) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenDeveloperOptions,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("testlab_open_dev_options_button"),
                        border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.55f))
                    ) {
                        Icon(Icons.Rounded.DeveloperMode, contentDescription = null, tint = ext.warning, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Buka Opsi Pengembang", color = ext.warning)
                    }
                }
            }
        }

        // Actual vs Simulated Comparison Card
        item {
            val simTelemetry = simulation.toTelemetry()
            val distance = if (actualLocation != null) {
                LocationFormatter.distanceMeters(
                    actualLocation.latitude, actualLocation.longitude,
                    simTelemetry.latitude, simTelemetry.longitude
                )
            } else null

            GlassCard(glassEnabled = glassEnabled, modifier = Modifier.fillMaxWidth()) {
                SectionHeader(
                    title = "Perbandingan Aktual vs Simulasi",
                    subtitle = distance?.let { "Selisih jarak: ${LocationFormatter.formatDistance(it)}" } ?: "Menunggu lokasi aktual untuk hitung jarak",
                    icon = Icons.Rounded.CompareArrows
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Actual Column
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ext.activeContainer.copy(alpha = 0.55f))
                            .border(1.dp, ext.active.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("AKTUAL PERANGKAT", style = MaterialTheme.typography.labelSmall, color = ext.active)
                        if (actualLocation != null) {
                            Text(
                                LocationFormatter.formatCoord(actualLocation.latitude, true, "DD"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                LocationFormatter.formatCoord(actualLocation.longitude, false, "DD"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Akurasi: ${LocationFormatter.formatAccuracy(actualLocation.accuracyMeters)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Sumber: ${actualLocation.provider}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.textTertiary
                            )
                        } else {
                            Text(
                                "Belum tersedia (izin/GPS mati)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Simulated Column
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ext.cyanContainer.copy(alpha = 0.55f))
                            .border(1.dp, ext.cyan.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("DATA PENGUJIAN", style = MaterialTheme.typography.labelSmall, color = ext.cyan)
                        Text(
                            LocationFormatter.formatCoord(simTelemetry.latitude, true, "DD"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            LocationFormatter.formatCoord(simTelemetry.longitude, false, "DD"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Akurasi: ${LocationFormatter.formatAccuracy(simTelemetry.accuracyMeters)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Sumber: ${simTelemetry.provider}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.textTertiary
                        )
                    }
                }
            }
        }

        // Simulation Parameters Card (Accuracy, Altitude, Timestamp, Label)
        item {
            GlassCard(glassEnabled = glassEnabled, modifier = Modifier.fillMaxWidth()) {
                SectionHeader(
                    title = "Parameter Data Pengujian",
                    subtitle = "Atur koordinat, akurasi, elevasi, dan timestamp",
                    icon = Icons.Rounded.TrackChanges
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = simulation.label,
                    onValueChange = { onUpdateParams(it, null, null, null, null, null, null, null, null, null) },
                    label = { Text("Label Sesi") },
                    placeholder = { Text("Mis. Uji Geofence Kampus") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("testlab_label_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = {
                            latText = it
                            it.trim().replace(",", ".").toDoubleOrNull()?.let { d ->
                                if (LocationFormatter.isValidLatitude(d)) {
                                    onUpdateParams(null, d, null, null, null, null, null, null, null, null)
                                }
                            }
                        },
                        label = { Text("Latitude") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("testlab_lat_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = lonText,
                        onValueChange = {
                            lonText = it
                            it.trim().replace(",", ".").toDoubleOrNull()?.let { d ->
                                if (LocationFormatter.isValidLongitude(d)) {
                                    onUpdateParams(null, null, d, null, null, null, null, null, null, null)
                                }
                            }
                        },
                        label = { Text("Longitude") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("testlab_lon_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Akurasi Pengujian", style = MaterialTheme.typography.titleSmall)
                    Text(
                        LocationFormatter.formatAccuracy(simulation.accuracyMeters),
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.cyan
                    )
                }
                Slider(
                    value = simulation.accuracyMeters,
                    onValueChange = { onUpdateParams(null, null, null, it, null, null, null, null, null, null) },
                    valueRange = 1f..250f,
                    colors = SliderDefaults.colors(
                        thumbColor = ext.cyan,
                        activeTrackColor = ext.cyan
                    ),
                    modifier = Modifier.testTag("testlab_accuracy_slider")
                )

                OutlinedTextField(
                    value = altText,
                    onValueChange = {
                        altText = it
                        it.trim().replace(",", ".").toDoubleOrNull()?.let { alt ->
                            onUpdateParams(null, null, null, null, alt, null, null, null, null, null)
                        }
                    },
                    label = { Text("Altitude (meter mdpl)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("testlab_altitude_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AccessTime, contentDescription = null, tint = ext.electricBlue, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Timestamp Kustom", style = MaterialTheme.typography.titleSmall)
                            Text(
                                LocationFormatter.formatTimestamp(
                                    if (simulation.useCustomTimestamp) simulation.customTimestampMs else System.currentTimeMillis()
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.cyan
                            )
                        }
                    }
                    Switch(
                        checked = simulation.useCustomTimestamp,
                        onCheckedChange = { onUpdateParams(null, null, null, null, null, null, null, it, null, null) },
                        modifier = Modifier.testTag("testlab_custom_ts_switch")
                    )
                }

                if (simulation.useCustomTimestamp) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = false,
                            onClick = { onUpdateParams(null, null, null, null, null, null, null, true, System.currentTimeMillis(), null) },
                            label = { Text("Sekarang") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onUpdateParams(null, null, null, null, null, null, null, true, System.currentTimeMillis() - 3_600_000L, null) },
                            label = { Text("-1 Jam") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onUpdateParams(null, null, null, null, null, null, null, true, System.currentTimeMillis() - 86_400_000L, null) },
                            label = { Text("-1 Hari") }
                        )
                    }
                }
            }
        }

        // Test Session History
        item {
            SectionHeader(
                title = "Riwayat Sesi Pengujian (${testSessions.size})",
                subtitle = "Ketuk sesi untuk memuat ulang koordinat",
                icon = Icons.Rounded.History
            )
        }

        if (testSessions.isEmpty()) {
            item {
                GlassCard(glassEnabled = glassEnabled, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Science, contentDescription = null, tint = ext.textTertiary, modifier = Modifier.size(30.dp))
                        Text("Belum ada riwayat sesi pengujian", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Mulai sesi pengujian di atas untuk mencatat hasil secara lokal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(testSessions, key = { it.id }) { session ->
                GlassCard(
                    glassEnabled = glassEnabled,
                    onClick = { onLoadSession(session) },
                    contentPadding = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    session.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (session.isActive) {
                                    StatusPill("AKTIF", ext.warning, ext.warningContainer)
                                }
                            }
                            Text(
                                LocationFormatter.formatPair(session.latitude, session.longitude, coordFormat),
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.cyan
                            )
                            Text(
                                "${LocationFormatter.formatTimestamp(session.startedAt)} • ${session.sourceMode} • ±${session.accuracyMeters.toInt()}m",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onDeleteSession(session.id) },
                            modifier = Modifier.testTag("testlab_delete_session_${session.id}")
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.cd_delete_item),
                                tint = ext.danger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
