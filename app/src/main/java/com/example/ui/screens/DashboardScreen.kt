package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.CompassCalibration
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppPermissionLevel
import com.example.data.model.DeviceLocationStatus
import com.example.data.model.InstalledAppPrivacyInfo
import com.example.data.model.LocationTelemetry
import com.example.data.model.PermissionState
import com.example.data.model.SimulationState
import com.example.domain.LocationFormatter
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.components.TransparencyBanner
import com.example.ui.theme.GpsTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun DashboardScreen(
    deviceStatus: DeviceLocationStatus,
    actualLocation: LocationTelemetry?,
    isFetching: Boolean,
    locationError: String?,
    simulation: SimulationState,
    installedApps: List<InstalledAppPrivacyInfo>,
    coordFormat: String,
    glassEnabled: Boolean,
    onRequestPermission: () -> Unit,
    onRefreshLocation: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenPrivacySettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onStopSimulation: () -> Unit,
    onCopyCoords: (String) -> Unit,
    onNavigateToLab: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = GpsTheme.extended
    val appsWithLocation = installedApps.count { it.permissionLevel != AppPermissionLevel.NO_LOCATION_DECLARED }
    val appsGrantedLocation = installedApps.count {
        it.permissionLevel == AppPermissionLevel.ALLOW_BACKGROUND ||
            it.permissionLevel == AppPermissionLevel.ALLOW_FOREGROUND_PRECISE ||
            it.permissionLevel == AppPermissionLevel.ALLOW_FOREGROUND_COARSE
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GPS FREEZE PRO",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Privasi Lokasi & Laboratorium GPS Lokal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onRefreshLocation,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ext.cyanContainer)
                        .border(1.dp, ext.cyan.copy(alpha = 0.35f), CircleShape)
                        .testTag("dashboard_refresh_button")
                ) {
                    if (isFetching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ext.cyan
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh_location),
                            tint = ext.cyan
                        )
                    }
                }
            }
        }

        // Active Test Lab Simulation Banner (Transparent)
        item {
            AnimatedVisibility(visible = simulation.isActive) {
                TransparencyBanner(
                    title = if (simulation.systemMockActive) {
                        "ANDROID TEST PROVIDER AKTIF (TRANSPARAN)"
                    } else {
                        "SIMULASI TEST LAB INTERNAL AKTIF"
                    },
                    body = "${LocationFormatter.formatPair(simulation.latitude, simulation.longitude, coordFormat)} • " +
                        if (simulation.systemMockActive) {
                            "Flag lokasi tiruan Android tetap aktif dan tidak disembunyikan."
                        } else {
                            "Berjalan terisolasi di dalam Test Lab aplikasi tanpa memodifikasi GPS sistem."
                        },
                    icon = Icons.Rounded.Science,
                    tint = ext.warning,
                    containerColor = ext.warningContainer,
                    actionLabel = "Hentikan Simulasi",
                    actionTestTag = "dashboard_stop_sim_button",
                    onActionClick = onStopSimulation
                )
            }
        }

        // A. GPS STATUS HERO CARD with Live Radar Sweep
        item {
            val statusColor = when {
                !deviceStatus.isLocationServiceEnabled -> ext.danger
                deviceStatus.permissionState == PermissionState.DENIED -> ext.warning
                actualLocation?.isFromMockProvider == true -> ext.warning
                else -> ext.active
            }
            val statusHeadline = when {
                !deviceStatus.isLocationServiceEnabled -> "Layanan GPS Nonaktif"
                deviceStatus.permissionState == PermissionState.DENIED -> "Izin Lokasi Belum Aktif"
                actualLocation?.isFromMockProvider == true -> "Lokasi Tiruan Terdeteksi"
                deviceStatus.permissionState == PermissionState.GRANTED_PRECISE -> "GPS Presisi Siap"
                else -> "Lokasi Perkiraan Aktif"
            }

            GlassCard(
                glassEnabled = glassEnabled,
                borderColor = statusColor.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    RadarStatusOrb(
                        accentColor = statusColor,
                        isScanning = isFetching || (deviceStatus.isLocationServiceEnabled && deviceStatus.permissionState != PermissionState.DENIED),
                        modifier = Modifier.size(84.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            text = if (deviceStatus.isLocationServiceEnabled) "PERANGKAT: AKTIF" else "PERANGKAT: MATI",
                            dotColor = if (deviceStatus.isLocationServiceEnabled) ext.active else ext.danger,
                            containerColor = if (deviceStatus.isLocationServiceEnabled) ext.activeContainer else ext.dangerContainer
                        )
                        Text(
                            text = statusHeadline,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = deviceStatus.androidVersionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // 2x2 Status Matrix
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMetricTile(
                        label = "Izin Aplikasi",
                        value = when (deviceStatus.permissionState) {
                            PermissionState.GRANTED_PRECISE -> "Diizinkan (Presisi)"
                            PermissionState.GRANTED_APPROXIMATE -> "Perkiraan"
                            PermissionState.DENIED -> "Belum Diberikan"
                        },
                        icon = Icons.Rounded.VerifiedUser,
                        accentColor = when (deviceStatus.permissionState) {
                            PermissionState.GRANTED_PRECISE -> ext.active
                            PermissionState.GRANTED_APPROXIMATE -> ext.warning
                            PermissionState.DENIED -> ext.danger
                        },
                        monoValue = false,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMetricTile(
                        label = "Akses Presisi",
                        value = if (deviceStatus.hasFinePermission) "Aktif" else "Tidak Aktif",
                        icon = Icons.Rounded.GpsFixed,
                        accentColor = if (deviceStatus.hasFinePermission) ext.cyan else ext.textTertiary,
                        monoValue = false,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMetricTile(
                        label = "Sensor GPS",
                        value = if (deviceStatus.isGpsProviderEnabled) "Tersedia" else "Nonaktif",
                        icon = Icons.Rounded.LocationOn,
                        accentColor = if (deviceStatus.isGpsProviderEnabled) ext.active else ext.danger,
                        monoValue = false,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMetricTile(
                        label = "Lokasi Jaringan",
                        value = if (deviceStatus.isNetworkProviderEnabled) "Tersedia" else "Nonaktif",
                        icon = Icons.Rounded.CellTower,
                        accentColor = if (deviceStatus.isNetworkProviderEnabled) ext.electricBlue else ext.textTertiary,
                        monoValue = false,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (deviceStatus.permissionState == PermissionState.DENIED || !deviceStatus.isLocationServiceEnabled) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (deviceStatus.permissionState == PermissionState.DENIED) {
                            Button(
                                onClick = onRequestPermission,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_request_perm_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.cyan,
                                    contentColor = Color(0xFF031320)
                                )
                            ) {
                                Text("Minta Izin Lokasi", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (!deviceStatus.isLocationServiceEnabled) {
                            OutlinedButton(
                                onClick = onOpenLocationSettings,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_enable_gps_button"),
                                border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.5f))
                            ) {
                                Text("Aktifkan GPS", color = ext.cyan, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // B. LOCATION INFORMATION CARD (Real Telemetry Only)
        item {
            GlassCard(glassEnabled = glassEnabled, modifier = Modifier.fillMaxWidth()) {
                SectionHeader(
                    title = "Informasi Lokasi Aktual",
                    subtitle = "Sumber langsung dari Android LocationManager",
                    icon = Icons.Rounded.MyLocation,
                    trailing = if (actualLocation != null) {
                        {
                            IconButton(
                                onClick = {
                                    onCopyCoords(
                                        LocationFormatter.formatPair(
                                            actualLocation.latitude,
                                            actualLocation.longitude,
                                            coordFormat
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("dashboard_copy_coords_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_coords),
                                    tint = ext.cyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null
                )

                Spacer(Modifier.height(12.dp))

                if (actualLocation == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .border(1.dp, ext.subtleBorder, RoundedCornerShape(16.dp))
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isFetching) {
                                CircularProgressIndicator(color = ext.cyan, modifier = Modifier.size(28.dp))
                                Text(
                                    text = "Mencari sinyal lokasi perangkat...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.GpsOff,
                                    contentDescription = null,
                                    tint = ext.textTertiary,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = locationError ?: "Belum ada pembacaan lokasi aktual.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "GPS Freeze Pro tidak menampilkan koordinat palsu sebagai data aktual.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.textTertiary
                                )
                            }
                        }
                    }
                } else {
                    if (actualLocation.isFromMockProvider) {
                        StatusPill(
                            text = "SUMBER: MOCK / TEST PROVIDER (FLAG SISTEM AKTIF)",
                            dotColor = ext.warning,
                            containerColor = ext.warningContainer,
                            icon = Icons.Rounded.Warning,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }

                    // Lat / Lon Hero Pair
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ext.cyanContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LATITUDE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.cyan
                                )
                                Text(
                                    text = LocationFormatter.formatCoord(actualLocation.latitude, true, coordFormat),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LONGITUDE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.cyan
                                )
                                Text(
                                    text = LocationFormatter.formatCoord(actualLocation.longitude, false, coordFormat),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryMetricTile(
                            label = "Accuracy",
                            value = LocationFormatter.formatAccuracy(actualLocation.accuracyMeters),
                            icon = Icons.Rounded.TrackChanges,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricTile(
                            label = "Altitude",
                            value = LocationFormatter.formatAltitude(actualLocation.altitudeMeters),
                            icon = Icons.Rounded.Terrain,
                            accentColor = ext.electricBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryMetricTile(
                            label = "Speed",
                            value = LocationFormatter.formatSpeed(actualLocation.speedMps),
                            icon = Icons.Rounded.Speed,
                            accentColor = ext.active,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricTile(
                            label = "Bearing",
                            value = LocationFormatter.formatBearing(actualLocation.bearingDeg),
                            icon = Icons.Rounded.CompassCalibration,
                            accentColor = ext.warning,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryMetricTile(
                            label = "Timestamp",
                            value = LocationFormatter.formatTimestamp(actualLocation.timestampMs),
                            icon = Icons.Rounded.AccessTime,
                            accentColor = ext.cyan,
                            modifier = Modifier.weight(1.4f)
                        )
                        TelemetryMetricTile(
                            label = "Provider",
                            value = actualLocation.provider.uppercase(),
                            icon = Icons.Rounded.CellTower,
                            accentColor = ext.electricBlue,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                }
            }
        }

        // C. PRIVACY STATUS CARD
        item {
            GlassCard(glassEnabled = glassEnabled, modifier = Modifier.fillMaxWidth()) {
                SectionHeader(
                    title = "Status Privasi & Kontrol",
                    subtitle = "100% pemrosesan lokal • tanpa server eksternal",
                    icon = Icons.Rounded.Shield
                )

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TelemetryMetricTile(
                        label = "Aplikasi Berizin Lokasi",
                        value = "$appsGrantedLocation dari $appsWithLocation terdeteksi",
                        icon = Icons.Rounded.Security,
                        accentColor = ext.cyan,
                        monoValue = false,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMetricTile(
                        label = "Status Mock OS",
                        value = if (deviceStatus.isMockLocationAppSelected) "Dipilih" else "Nonaktif",
                        icon = Icons.Rounded.Science,
                        accentColor = if (deviceStatus.isMockLocationAppSelected) ext.warning else ext.active,
                        monoValue = false,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = if (deviceStatus.hasFinePermission) {
                        "Aplikasi ini saat ini memiliki akses lokasi PRESISI (titik akurat). Anda dapat mengubahnya ke Perkiraan atau mencabutnya kapan saja di Pengaturan Android."
                    } else if (deviceStatus.hasCoarsePermission) {
                        "Aplikasi ini hanya memiliki akses lokasi PERKIRAAN (radius area kasar) untuk privasi lebih tinggi."
                    } else {
                        "Aplikasi ini tidak memiliki izin lokasi. Semua data pengujian lokal tetap dapat dijalankan tanpa izin."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenPrivacySettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_privacy_shortcut_button")
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Privasi OS", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenAppSettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_app_perm_shortcut_button"),
                        border = BorderStroke(1.dp, ext.glassBorder)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Izin App", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Quick Module Links
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassCard(
                    glassEnabled = glassEnabled,
                    onClick = onNavigateToLab,
                    contentPadding = 14.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_goto_lab_card")
                ) {
                    Icon(Icons.Rounded.Science, contentDescription = null, tint = ext.cyan, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Buka Test Lab", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        if (simulation.isActive) "Sesi aktif" else "Simulasi aman",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (simulation.isActive) ext.warning else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                GlassCard(
                    glassEnabled = glassEnabled,
                    onClick = onNavigateToPrivacy,
                    contentPadding = 14.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_goto_privacy_card")
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = ext.electricBlue, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Audit Privasi", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "${installedApps.size} aplikasi terlihat",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun RadarStatusOrb(
    accentColor: Color,
    isScanning: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radarSweep")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )
    val desc = stringResource(R.string.cd_radar_status)

    Box(
        modifier = modifier.semantics { contentDescription = desc },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(color = accentColor.copy(alpha = 0.08f), radius = r, center = center)
            drawCircle(color = accentColor.copy(alpha = 0.28f), radius = r, center = center, style = Stroke(1.5f))
            drawCircle(color = accentColor.copy(alpha = 0.22f), radius = r * 0.66f, center = center, style = Stroke(1.2f))
            drawCircle(color = accentColor.copy(alpha = 0.18f), radius = r * 0.34f, center = center, style = Stroke(1.2f))

            drawLine(accentColor.copy(alpha = 0.2f), Offset(center.x - r, center.y), Offset(center.x + r, center.y), strokeWidth = 1f)
            drawLine(accentColor.copy(alpha = 0.2f), Offset(center.x, center.y - r), Offset(center.x, center.y + r), strokeWidth = 1f)

            if (isScanning) {
                rotate(degrees = angle, pivot = center) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color.Transparent, accentColor.copy(alpha = 0.45f), Color.Transparent)
                        ),
                        startAngle = -55f,
                        sweepAngle = 55f,
                        useCenter = true
                    )
                    drawLine(
                        color = accentColor,
                        start = center,
                        end = Offset(center.x + r, center.y),
                        strokeWidth = 2.5f,
                        cap = StrokeCap.Round
                    )
                }
            }
            drawCircle(color = accentColor, radius = 5.5f, center = center)
            drawCircle(color = Color.White, radius = 2.2f, center = center)
        }
    }
}
