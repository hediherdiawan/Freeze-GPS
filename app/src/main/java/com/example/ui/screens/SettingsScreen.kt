package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.ConfigAuditLogEntity
import com.example.data.preferences.UserSettings
import com.example.domain.LocationFormatter
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.GpsTheme

@Composable
fun SettingsScreen(
    settings: UserSettings,
    configLogs: List<ConfigAuditLogEntity>,
    favoritesCount: Int,
    sessionsCount: Int,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetGlassEffect: (Boolean) -> Unit,
    onSetCoordinateFormat: (String) -> Unit,
    onSetUseOnlineTiles: (Boolean) -> Unit,
    onClearTileCache: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onClearHistoryOnly: () -> Unit,
    onClearAllData: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = GpsTheme.extended
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showResetAllDialog by remember { mutableStateOf(false) }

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
                    text = "Pengaturan",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Tampilan, format koordinat, ekspor data lokal, dan audit konfigurasi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Display & Map Preferences
        item {
            GlassCard(glassEnabled = settings.glassEffect, modifier = Modifier.fillMaxWidth()) {
                SectionHeader(
                    title = "Tampilan & Peta",
                    subtitle = "Disimpan di Jetpack DataStore",
                    icon = Icons.Rounded.AutoAwesome
                )
                Spacer(Modifier.height(10.dp))

                SettingSwitchRow(
                    title = "Tema Gelap (Navy/Black)",
                    subtitle = "Mode utama hemat daya dan kontras tinggi",
                    icon = Icons.Rounded.DarkMode,
                    checked = settings.darkTheme,
                    onCheckedChange = onSetDarkTheme,
                    testTag = "settings_dark_theme_switch"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 8.dp))
                SettingSwitchRow(
                    title = "Efek Glassmorphism",
                    subtitle = "Lapisan kartu semi-transparan dengan aksen cyan",
                    icon = Icons.Rounded.AutoAwesome,
                    checked = settings.glassEffect,
                    onCheckedChange = onSetGlassEffect,
                    testTag = "settings_glass_switch"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 8.dp))
                SettingSwitchRow(
                    title = "Tile Peta Online + Cache",
                    subtitle = "Saat nonaktif atau offline, peta memakai grid koordinat lokal",
                    icon = Icons.Rounded.Map,
                    checked = settings.useOnlineTiles,
                    onCheckedChange = onSetUseOnlineTiles,
                    testTag = "settings_online_tiles_switch"
                )

                Spacer(Modifier.height(12.dp))
                Text("Format Koordinat", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.coordinateFormat == "DD",
                        onClick = { onSetCoordinateFormat("DD") },
                        label = { Text("Desimal (DD)") },
                        modifier = Modifier.testTag("settings_format_dd_chip")
                    )
                    FilterChip(
                        selected = settings.coordinateFormat == "DMS",
                        onClick = { onSetCoordinateFormat("DMS") },
                        label = { Text("Derajat/Menit/Detik") },
                        modifier = Modifier.testTag("settings_format_dms_chip")
                    )
                }

                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onClearTileCache,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_clear_tile_cache_button"),
                    border = BorderStroke(1.dp, ext.glassBorder)
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Bersihkan Cache Tile Peta")
                }
            }
        }

        // Data Export & Management
        item {
            GlassCard(glassEnabled = settings.glassEffect, modifier = Modifier.fillMaxWidth()) {
                SectionHeader(
                    title = "Ekspor & Manajemen Data Lokal",
                    subtitle = "$favoritesCount favorit • $sessionsCount sesi pengujian tersimpan",
                    icon = Icons.Rounded.Download
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onExportJson,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_export_json_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.cyan,
                            contentColor = Color(0xFF031320)
                        )
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ekspor JSON")
                    }
                    FilledTonalButton(
                        onClick = onExportCsv,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_export_csv_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ekspor CSV")
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showClearHistoryDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_clear_history_button"),
                    border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = ext.warning, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Hapus Seluruh Riwayat Sesi & Log", color = ext.warning)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showResetAllDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_reset_all_button"),
                    border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = ext.danger, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reset Semua Data Lokal", color = ext.danger)
                }
            }
        }

        // System Shortcuts & Permission Explanations
        item {
            GlassCard(glassEnabled = settings.glassEffect, modifier = Modifier.fillMaxWidth()) {
                SectionHeader(
                    title = "Keamanan, Izin & Transparansi",
                    subtitle = "Penjelasan setiap izin yang digunakan aplikasi",
                    icon = Icons.Rounded.Security
                )
                Spacer(Modifier.height(10.dp))
                PermissionExplanationRow("ACCESS_FINE_LOCATION / COARSE", "Hanya diminta saat pengguna ingin membaca lokasi aktual perangkat di Dashboard atau Pemilih Lokasi.")
                Spacer(Modifier.height(6.dp))
                PermissionExplanationRow("INTERNET / ACCESS_NETWORK_STATE", "Opsional untuk memuat tile peta OpenStreetMap & pencarian alamat Geocoder. Fitur inti tetap bekerja offline.")
                Spacer(Modifier.height(6.dp))
                PermissionExplanationRow("ACCESS_MOCK_LOCATION (Opsional)", "Hanya aktif jika pengguna memilih aplikasi ini di Opsi Pengembang untuk Test Lab. Status mock tidak pernah disembunyikan.")
                Spacer(Modifier.height(6.dp))
                PermissionExplanationRow("<queries> Launcher Apps", "Digunakan untuk audit izin aplikasi terlihat tanpa memakai izin sensitif QUERY_ALL_PACKAGES.")
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onOpenAppSettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_open_app_perm_button")
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Izin App")
                    }
                    OutlinedButton(
                        onClick = onOpenDeveloperOptions,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_open_dev_options_button"),
                        border = BorderStroke(1.dp, ext.glassBorder)
                    ) {
                        Icon(Icons.Rounded.DeveloperMode, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Opsi Dev")
                    }
                }
            }
        }

        // Configuration Change Audit Log
        item {
            SectionHeader(
                title = "Riwayat Perubahan Konfigurasi (${configLogs.size})",
                subtitle = "Log lokal otomatis di Room Database",
                icon = Icons.Rounded.History
            )
        }

        if (configLogs.isEmpty()) {
            item {
                GlassCard(glassEnabled = settings.glassEffect, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Belum ada perubahan konfigurasi yang tercatat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(configLogs.take(20), key = { it.id }) { log ->
                GlassCard(glassEnabled = settings.glassEffect, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(log.action, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(log.category, ext.electricBlue, ext.electricBlueContainer)
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(log.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        LocationFormatter.formatTimestamp(log.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textTertiary
                    )
                }
            }
        }

        // App Info Footer
        item {
            GlassCard(glassEnabled = settings.glassEffect, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = ext.cyan)
                    Column {
                        Text("GPS Freeze Pro v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Arsitektur: Kotlin • Jetpack Compose • Material 3 • Room • DataStore • Tanpa Root • Tanpa Pelacakan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Hapus Seluruh Riwayat?") },
            text = { Text("Riwayat sesi pengujian, log akses lokasi, dan log perubahan konfigurasi akan dihapus. Lokasi favorit Anda tetap aman.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistoryOnly()
                        showClearHistoryDialog = false
                    }
                ) { Text("Hapus Riwayat", color = ext.warning) }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showResetAllDialog) {
        AlertDialog(
            onDismissRequest = { showResetAllDialog = false },
            title = { Text("Reset Semua Data Lokal?") },
            text = { Text("Seluruh favorit, riwayat sesi pengujian, log, dan pengaturan akan dihapus permanen dari perangkat ini.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllData()
                        showResetAllDialog = false
                    }
                ) { Text("Reset Permanen", color = ext.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = GpsTheme.extended.cyan, modifier = Modifier.size(20.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun PermissionExplanationRow(name: String, explanation: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = GpsTheme.extended.cyan
            )
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
