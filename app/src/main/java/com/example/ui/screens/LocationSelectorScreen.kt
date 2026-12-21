package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FavoriteLocationEntity
import com.example.data.model.LocationTelemetry
import com.example.domain.GeocodeResult
import com.example.domain.LocationFormatter
import com.example.domain.OsmTileCache
import com.example.ui.LocationSelectorState
import com.example.ui.components.GlassCard
import com.example.ui.components.InteractiveMapCanvas
import com.example.ui.components.SectionHeader
import com.example.ui.theme.GpsTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

@Composable
fun LocationSelectorScreen(
    selector: LocationSelectorState,
    actualLocation: LocationTelemetry?,
    favorites: List<FavoriteLocationEntity>,
    tileCache: OsmTileCache,
    allowOnlineTiles: Boolean,
    coordFormat: String,
    glassEnabled: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onExecuteSearch: () -> Unit,
    onSelectSearchResult: (GeocodeResult) -> Unit,
    onCoordinatesChanged: (Double, Double, Boolean) -> Unit,
    onZoomChange: (Int) -> Unit,
    onUseCurrentLocation: () -> Unit,
    onSaveFavorite: (String, String) -> Unit,
    onUpdateFavorite: (FavoriteLocationEntity) -> Unit,
    onDeleteFavorite: (FavoriteLocationEntity) -> Unit,
    onLoadFavorite: (FavoriteLocationEntity) -> Unit,
    onCopyCoords: (String) -> Unit,
    onSendToTestLab: () -> Unit,
    onInvalidManualInput: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = GpsTheme.extended

    var latInput by remember { mutableStateOf(String.format(Locale.US, "%.6f", selector.selectedLat)) }
    var lonInput by remember { mutableStateOf(String.format(Locale.US, "%.6f", selector.selectedLon)) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var editingFav by remember { mutableStateOf<FavoriteLocationEntity?>(null) }
    var deletingFav by remember { mutableStateOf<FavoriteLocationEntity?>(null) }

    LaunchedEffect(selector.selectedLat, selector.selectedLon) {
        latInput = String.format(Locale.US, "%.6f", selector.selectedLat)
        lonInput = String.format(Locale.US, "%.6f", selector.selectedLon)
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
                    text = "Pemilih Lokasi",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Sentuh atau geser peta, cari alamat, atau masukkan koordinat manual",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Address / Coordinate Search Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = selector.searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("location_search_input"),
                    placeholder = { Text("Cari alamat atau tempel lat, lon") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ext.cyan) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (selector.isSearching) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ext.cyan)
                                Spacer(Modifier.width(8.dp))
                            } else if (selector.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("location_search_clear_button")
                                ) {
                                    Icon(Icons.Rounded.Clear, contentDescription = stringResource(R.string.cd_clear_search))
                                }
                            }
                            IconButton(
                                onClick = onExecuteSearch,
                                modifier = Modifier.testTag("location_search_submit_button")
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.cd_search_address), tint = ext.cyan)
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onExecuteSearch() }),
                    shape = RoundedCornerShape(16.dp)
                )

                if (selector.searchResults.isNotEmpty()) {
                    GlassCard(glassEnabled = glassEnabled, contentPadding = 6.dp) {
                        selector.searchResults.forEachIndexed { idx, res ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectSearchResult(res) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = ext.cyan, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(res.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (idx < selector.searchResults.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }

        // Interactive Map
        item {
            InteractiveMapCanvas(
                centerLat = selector.selectedLat,
                centerLon = selector.selectedLon,
                zoomLevel = selector.zoomLevel,
                tileCache = tileCache,
                allowOnlineTiles = allowOnlineTiles,
                actualLocation = actualLocation,
                favorites = favorites,
                onCenterChanged = onCoordinatesChanged,
                onZoomChange = onZoomChange,
                onCenterOnActual = onUseCurrentLocation,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
            )
        }

        // Selected Coordinates Summary + Actions
        item {
            GlassCard(glassEnabled = glassEnabled, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "KOORDINAT TERPILIH ($coordFormat)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.cyan
                        )
                        Text(
                            text = LocationFormatter.formatPair(selector.selectedLat, selector.selectedLon, coordFormat),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (selector.isResolvingAddress) {
                            Text(
                                text = "Memuat nama alamat...",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.textTertiary
                            )
                        } else if (selector.selectedAddress.isNotBlank()) {
                            Text(
                                text = selector.selectedAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            onCopyCoords(LocationFormatter.formatPair(selector.selectedLat, selector.selectedLon, coordFormat))
                        },
                        modifier = Modifier.testTag("location_copy_coords_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.cd_copy_coords), tint = ext.cyan)
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showSaveDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("location_save_fav_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.cyan,
                            contentColor = Color(0xFF031320)
                        )
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Favorit", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onSendToTestLab,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("location_send_to_lab_button")
                    ) {
                        Icon(Icons.Rounded.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Uji di Lab", maxLines = 1)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onUseCurrentLocation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("location_use_actual_button"),
                    border = BorderStroke(1.dp, ext.glassBorder)
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = ext.active, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Gunakan Lokasi Aktual Perangkat", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // Manual Lat/Lon Input
        item {
            GlassCard(glassEnabled = glassEnabled, modifier = Modifier.fillMaxWidth()) {
                SectionHeader(
                    title = "Input Koordinat Manual",
                    subtitle = "Rentang Latitude -90..90 • Longitude -180..180",
                    icon = Icons.Rounded.LocationOn
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latInput,
                        onValueChange = { latInput = it },
                        label = { Text("Latitude") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("location_manual_lat_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = lonInput,
                        onValueChange = { lonInput = it },
                        label = { Text("Longitude") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("location_manual_lon_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = {
                        val lat = latInput.trim().replace(",", ".").toDoubleOrNull()
                        val lon = lonInput.trim().replace(",", ".").toDoubleOrNull()
                        when {
                            !LocationFormatter.isValidLatitude(lat) ->
                                onInvalidManualInput("Latitude tidak valid. Gunakan angka antara -90 dan 90.")
                            !LocationFormatter.isValidLongitude(lon) ->
                                onInvalidManualInput("Longitude tidak valid. Gunakan angka antara -180 dan 180.")
                            else -> onCoordinatesChanged(lat!!, lon!!, true)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("location_apply_manual_button")
                ) {
                    Text("Terapkan Koordinat Manual")
                }
            }
        }

        // Favorites Header
        item {
            SectionHeader(
                title = "Lokasi Favorit (${favorites.size})",
                subtitle = "Tersimpan lokal di Room Database perangkat",
                icon = Icons.Rounded.BookmarkBorder
            )
        }

        if (favorites.isEmpty()) {
            item {
                GlassCard(glassEnabled = glassEnabled, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            tint = ext.textTertiary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Belum ada lokasi favorit tersimpan",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pilih titik pada peta lalu tekan tombol Favorit untuk menyimpannya secara lokal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(favorites, key = { it.id }) { fav ->
                GlassCard(
                    glassEnabled = glassEnabled,
                    onClick = { onLoadFavorite(fav) },
                    contentPadding = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("favorite_item_${fav.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.warningContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = ext.warning,
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fav.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = LocationFormatter.formatPair(fav.latitude, fav.longitude, coordFormat),
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.cyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (fav.note.isNotBlank() || fav.address.isNotBlank()) {
                                Text(
                                    text = fav.note.ifBlank { fav.address },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row {
                            IconButton(
                                onClick = { editingFav = fav },
                                modifier = Modifier.testTag("favorite_edit_${fav.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.cd_edit_item),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { deletingFav = fav },
                                modifier = Modifier.testTag("favorite_delete_${fav.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.cd_delete_item),
                                    tint = ext.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showSaveDialog) {
        FavoriteFormDialog(
            title = "Simpan Lokasi Favorit",
            initialName = "",
            initialNote = selector.selectedAddress,
            onDismiss = { showSaveDialog = false },
            onConfirm = { name, note ->
                onSaveFavorite(name, note)
                showSaveDialog = false
            }
        )
    }

    editingFav?.let { fav ->
        FavoriteFormDialog(
            title = "Edit Lokasi Favorit",
            initialName = fav.name,
            initialNote = fav.note,
            onDismiss = { editingFav = null },
            onConfirm = { name, note ->
                onUpdateFavorite(fav.copy(name = name, note = note))
                editingFav = null
            }
        )
    }

    deletingFav?.let { fav ->
        AlertDialog(
            onDismissRequest = { deletingFav = null },
            title = { Text("Hapus Favorit?") },
            text = { Text("Lokasi \"${fav.name}\" akan dihapus permanen dari database lokal.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFavorite(fav)
                        deletingFav = null
                    }
                ) {
                    Text("Hapus", color = ext.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingFav = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun FavoriteFormDialog(
    title: String,
    initialName: String,
    initialNote: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var note by remember { mutableStateOf(initialNote) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Lokasi") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fav_dialog_name_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan (Opsional)") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fav_dialog_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, note) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("fav_dialog_save_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
