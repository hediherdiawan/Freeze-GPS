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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LocationAccessLogEntity
import com.example.data.model.AppPermissionLevel
import com.example.data.model.InstalledAppPrivacyInfo
import com.example.domain.LocationFormatter
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TransparencyBanner
import com.example.ui.theme.GpsTheme

@Composable
fun PrivacyScreen(
    installedApps: List<InstalledAppPrivacyInfo>,
    isLoadingApps: Boolean,
    accessLogs: List<LocationAccessLogEntity>,
    glassEnabled: Boolean,
    onRefreshApps: () -> Unit,
    onOpenAppSettings: (String) -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenPrivacySettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = GpsTheme.extended
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var onlyLocationApps by remember { mutableStateOf(true) }

    val filteredApps = remember(installedApps, searchQuery, onlyLocationApps) {
        installedApps.filter { app ->
            val matchFilter = !onlyLocationApps || app.permissionLevel != AppPermissionLevel.NO_LOCATION_DECLARED
            val matchQuery = searchQuery.isBlank() ||
                app.appName.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            matchFilter && matchQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Privasi & Monitor",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Audit izin aplikasi, pemantauan akses, dan panduan kontrol",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefreshApps,
                    modifier = Modifier.testTag("privacy_refresh_apps_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh_location),
                        tint = ext.cyan
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Izin App", maxLines = 1) },
                    icon = { Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("privacy_tab_apps")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Monitor", maxLines = 1) },
                    icon = { Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("privacy_tab_monitor")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Panduan", maxLines = 1) },
                    icon = { Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("privacy_tab_guide")
                )
            }
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        TransparencyBanner(
                            title = "Keterbatasan Android & Kontrol Pengguna",
                            body = "Aplikasi pihak ketiga tidak dapat mengubah izin aplikasi lain secara otomatis. Pada Android 11+, daftar ini hanya menampilkan aplikasi peluncur yang terlihat melalui deklarasi <queries> resmi (tanpa QUERY_ALL_PACKAGES). Ketuk aplikasi untuk membuka halaman izin resminya.",
                            icon = Icons.Rounded.Info,
                            tint = ext.cyan,
                            containerColor = ext.cyanContainer
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Cari nama aplikasi atau paket...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ext.cyan) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("privacy_search_apps_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = onlyLocationApps,
                                onClick = { onlyLocationApps = true },
                                label = { Text("Deklarasi Lokasi") },
                                modifier = Modifier.testTag("privacy_filter_location")
                            )
                            FilterChip(
                                selected = !onlyLocationApps,
                                onClick = { onlyLocationApps = false },
                                label = { Text("Semua Terlihat (${installedApps.size})") },
                                modifier = Modifier.testTag("privacy_filter_all")
                            )
                        }
                    }

                    if (isLoadingApps) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(color = ext.cyan, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(12.dp))
                                Text("Memindai izin aplikasi terlihat...")
                            }
                        }
                    } else if (filteredApps.isEmpty()) {
                        item {
                            GlassCard(glassEnabled = glassEnabled, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = ext.textTertiary, modifier = Modifier.size(30.dp))
                                    Text("Tidak ada aplikasi yang cocok", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Coba ganti filter menjadi 'Semua Terlihat' atau ubah kata kunci pencarian.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredApps, key = { it.packageName }) { app ->
                            val (pillColor, pillBg) = when (app.permissionLevel) {
                                AppPermissionLevel.ALLOW_BACKGROUND -> ext.danger to ext.dangerContainer
                                AppPermissionLevel.ALLOW_FOREGROUND_PRECISE -> ext.warning to ext.warningContainer
                                AppPermissionLevel.ALLOW_FOREGROUND_COARSE -> ext.electricBlue to ext.electricBlueContainer
                                AppPermissionLevel.DENIED_OR_NOT_GRANTED -> ext.active to ext.activeContainer
                                AppPermissionLevel.NO_LOCATION_DECLARED -> ext.textTertiary to MaterialTheme.colorScheme.surfaceVariant
                            }

                            GlassCard(
                                glassEnabled = glassEnabled,
                                onClick = { onOpenAppSettings(app.packageName) },
                                contentPadding = 12.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("privacy_app_card_${app.packageName}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = app.appName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = app.packageName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        StatusPill(
                                            text = app.permissionLevel.label,
                                            dotColor = pillColor,
                                            containerColor = pillBg
                                        )
                                    }
                                    IconButton(
                                        onClick = { onOpenAppSettings(app.packageName) },
                                        modifier = Modifier.testTag("privacy_open_settings_${app.packageName}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = stringResource(R.string.cd_open_settings),
                                            tint = ext.cyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(14.dp)) }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        TransparencyBanner(
                            title = "Pemberitahuan Jujur tentang Monitor Akses Lokasi",
                            body = "Android membatasi aplikasi non-sistem dari membaca riwayat real-time aplikasi lain yang mengakses GPS (fitur tersebut khusus milik Dasbor Privasi OS Android). Di bawah ini adalah log nyata pembacaan lokasi oleh GPS Freeze Pro serta pintasan menuju Dasbor Privasi resmi Android.",
                            icon = Icons.Rounded.Security,
                            tint = ext.warning,
                            containerColor = ext.warningContainer,
                            actionLabel = "Buka Dasbor Privasi Android",
                            actionTestTag = "monitor_open_privacy_dashboard_button",
                            onActionClick = onOpenPrivacySettings
                        )
                    }

                    item {
                        SectionHeader(
                            title = "Riwayat Akses Lokasi Lokal (${accessLogs.size})",
                            subtitle = "Aktivitas pembacaan GPS nyata yang tercatat di Room Database",
                            icon = Icons.Rounded.History
                        )
                    }

                    if (accessLogs.isEmpty()) {
                        item {
                            GlassCard(glassEnabled = glassEnabled, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.History, contentDescription = null, tint = ext.textTertiary, modifier = Modifier.size(30.dp))
                                    Text("Belum ada aktivitas akses tercatat", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Riwayat akan muncul otomatis setiap kali aplikasi membaca data lokasi perangkat.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(accessLogs, key = { it.id }) { log ->
                            GlassCard(glassEnabled = glassEnabled, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(log.appName, style = MaterialTheme.typography.titleSmall)
                                    StatusPill(log.permissionStatus, ext.cyan, ext.cyanContainer)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(log.accessType, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(log.sourceNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    LocationFormatter.formatTimestamp(log.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.textTertiary
                                )
                            }
                        }
                    }

                    item { Spacer(Modifier.height(14.dp)) }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        GlassCard(glassEnabled = glassEnabled, modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Pilihan Izin Lokasi Android",
                                subtitle = "Ubah manual melalui Pengaturan Aplikasi",
                                icon = Icons.Rounded.Lock
                            )
                            Spacer(Modifier.height(10.dp))
                            GuideRow("Izinkan sepanjang waktu (Allow all the time)", "Aplikasi dapat mengakses lokasi meski sedang di latar belakang. Hanya aktifkan untuk navigasi atau keamanan yang benar-benar penting.")
                            Spacer(Modifier.height(8.dp))
                            GuideRow("Izinkan hanya saat aplikasi digunakan", "Rekomendasi terbaik untuk sebagian besar aplikasi. Akses lokasi otomatis berhenti saat aplikasi ditutup.")
                            Spacer(Modifier.height(8.dp))
                            GuideRow("Tanyakan setiap kali (Ask every time)", "Cocok untuk aplikasi yang jarang membutuhkan lokasi. Sistem meminta persetujuan ulang di tiap sesi.")
                            Spacer(Modifier.height(8.dp))
                            GuideRow("Jangan izinkan (Don't allow)", "Memblokir penuh akses lokasi bagi aplikasi tersebut.")
                        }
                    }

                    item {
                        GlassCard(glassEnabled = glassEnabled, modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Lokasi Presisi vs Perkiraan",
                                subtitle = "Tersedia di Android 12 ke atas",
                                icon = Icons.Rounded.GpsFixed
                            )
                            Spacer(Modifier.height(10.dp))
                            GuideRow("Presisi (Precise / Fine)", "Memberikan koordinat akurat hingga beberapa meter. Cocok untuk peta, navigasi, atau GPS Test Lab.")
                            Spacer(Modifier.height(8.dp))
                            GuideRow("Perkiraan (Approximate / Coarse)", "Membulatkan lokasi ke radius beberapa kilometer persegi. Sangat ideal untuk aplikasi cuaca, berita lokal, atau katalog toko.")
                        }
                    }

                    item {
                        GlassCard(glassEnabled = glassEnabled, modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Menonaktifkan Lokasi Perangkat",
                                subtitle = "Mematikan GPS/Jaringan untuk semua aplikasi",
                                icon = Icons.Rounded.Settings
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "1. Tekan tombol di bawah untuk membuka Pengaturan Lokasi Android.\n" +
                                    "2. Geser tombol utama \"Gunakan lokasi\" ke posisi Nonaktif.\n" +
                                    "3. Anda juga dapat menonaktifkan Pemindaian Wi-Fi dan Bluetooth di menu Layanan Lokasi agar lebih privat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = onOpenLocationSettings,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("guide_open_location_settings_button")
                                ) {
                                    Text("Pengaturan Lokasi", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onOpenPrivacySettings,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("guide_open_privacy_settings_button"),
                                    border = BorderStroke(1.dp, ext.glassBorder)
                                ) {
                                    Text("Dasbor Privasi", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(14.dp)) }
                }
            }
        }
    }
}

@Composable
private fun GuideRow(title: String, description: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = GpsTheme.extended.cyan)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
