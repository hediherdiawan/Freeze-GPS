package com.example

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.GpsFreezeViewModel
import com.example.ui.UiEvent
import com.example.ui.components.TacticalScreenBackdrop
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LocationSelectorScreen
import com.example.ui.screens.PrivacyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TestLabScreen
import com.example.ui.theme.GpsFreezeTheme
import com.example.ui.theme.GpsTheme

enum class AppTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD("dashboard", R.string.nav_dashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    LOCATION("location", R.string.nav_location, Icons.Rounded.Map, Icons.Outlined.Map, "nav_location"),
    TEST_LAB("test_lab", R.string.nav_test_lab, Icons.Rounded.Science, Icons.Outlined.Science, "nav_test_lab"),
    PRIVACY("privacy", R.string.nav_privacy, Icons.Rounded.Shield, Icons.Outlined.Shield, "nav_privacy"),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

class MainActivity : ComponentActivity() {
    private val viewModel: GpsFreezeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            GpsFreezeTheme(darkTheme = settings.darkTheme) {
                GpsFreezeApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun GpsFreezeApp(viewModel: GpsFreezeViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val deviceStatus by viewModel.deviceStatus.collectAsStateWithLifecycle()
    val actualLocation by viewModel.actualLocation.collectAsStateWithLifecycle()
    val isFetching by viewModel.isFetchingLocation.collectAsStateWithLifecycle()
    val locationError by viewModel.locationError.collectAsStateWithLifecycle()
    val selector by viewModel.selector.collectAsStateWithLifecycle()
    val simulation by viewModel.simulation.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val testSessions by viewModel.testSessions.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val accessLogs by viewModel.accessLogs.collectAsStateWithLifecycle()
    val configLogs by viewModel.configLogs.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }

    // Return to Dashboard on back press from secondary tabs
    BackHandler(enabled = currentTab != AppTab.DASHBOARD) {
        currentTab = AppTab.DASHBOARD
    }

    // Refresh device GPS/permission status whenever app resumes (e.g., returning from Android Settings)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDeviceStatus()
                val s = viewModel.deviceStatus.value
                if (s.hasFinePermission || s.hasCoarsePermission) {
                    viewModel.fetchCurrentLocation(silent = true)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onPermissionResult()
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Toast -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = if (event.isError) SnackbarDuration.Long else SnackbarDuration.Short
                    )
                }
                is UiEvent.ShareText -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = event.mimeType
                        putExtra(Intent.EXTRA_SUBJECT, event.title)
                        putExtra(Intent.EXTRA_TEXT, event.content)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, event.title))
                }
            }
        }
    }

    val ext = GpsTheme.extended

    val screenContent: @Composable (Modifier) -> Unit = { contentMod ->
        Box(
            modifier = contentMod.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Crossfade(
                targetState = currentTab,
                animationSpec = tween(200),
                label = "tabTransition"
            ) { tab ->
                when (tab) {
                    AppTab.DASHBOARD -> DashboardScreen(
                        deviceStatus = deviceStatus,
                        actualLocation = actualLocation,
                        isFetching = isFetching,
                        locationError = locationError,
                        simulation = simulation,
                        installedApps = installedApps,
                        coordFormat = settings.coordinateFormat,
                        glassEnabled = settings.glassEffect,
                        onRequestPermission = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        onRefreshLocation = { viewModel.fetchCurrentLocation(silent = false) },
                        onOpenLocationSettings = { viewModel.openLocationSettings() },
                        onOpenPrivacySettings = { viewModel.openPrivacySettings() },
                        onOpenAppSettings = { viewModel.openAppSettings(context.packageName) },
                        onStopSimulation = { viewModel.stopSimulation() },
                        onCopyCoords = { viewModel.copyToClipboard("Koordinat Aktual", it) },
                        onNavigateToLab = { currentTab = AppTab.TEST_LAB },
                        onNavigateToPrivacy = { currentTab = AppTab.PRIVACY }
                    )

                    AppTab.LOCATION -> LocationSelectorScreen(
                        selector = selector,
                        actualLocation = actualLocation,
                        favorites = favorites,
                        tileCache = viewModel.tileCache,
                        allowOnlineTiles = settings.useOnlineTiles,
                        coordFormat = settings.coordinateFormat,
                        glassEnabled = settings.glassEffect,
                        onSearchQueryChange = viewModel::onSearchQueryChange,
                        onExecuteSearch = viewModel::executeAddressSearch,
                        onSelectSearchResult = viewModel::selectSearchResult,
                        onCoordinatesChanged = viewModel::updateSelectedCoordinates,
                        onZoomChange = viewModel::setMapZoom,
                        onUseCurrentLocation = {
                            val st = deviceStatus
                            if (!st.hasFinePermission && !st.hasCoarsePermission) {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            } else {
                                viewModel.useActualLocationInSelector()
                            }
                        },
                        onSaveFavorite = viewModel::saveFavorite,
                        onUpdateFavorite = viewModel::updateFavorite,
                        onDeleteFavorite = viewModel::deleteFavorite,
                        onLoadFavorite = viewModel::loadFavoriteIntoSelector,
                        onCopyCoords = { viewModel.copyToClipboard("Koordinat Terpilih", it) },
                        onSendToTestLab = {
                            viewModel.updateSimulationParams(
                                label = selector.selectedAddress.take(36),
                                lat = selector.selectedLat,
                                lon = selector.selectedLon,
                                accuracy = null,
                                altitude = null,
                                speed = null,
                                bearing = null,
                                useCustomTimestamp = null,
                                customTimestampMs = null,
                                sourceMode = null
                            )
                            currentTab = AppTab.TEST_LAB
                            viewModel.emitToast("Koordinat dikirim ke GPS Test Lab.")
                        },
                        onInvalidManualInput = { viewModel.emitToast(it, isError = true) }
                    )

                    AppTab.TEST_LAB -> TestLabScreen(
                        simulation = simulation,
                        actualLocation = actualLocation,
                        deviceStatus = deviceStatus,
                        testSessions = testSessions,
                        coordFormat = settings.coordinateFormat,
                        glassEnabled = settings.glassEffect,
                        onUpdateParams = viewModel::updateSimulationParams,
                        onStartSimulation = viewModel::startSimulation,
                        onStopSimulation = viewModel::stopSimulation,
                        onOpenDeveloperOptions = viewModel::openDeveloperOptions,
                        onLoadSession = { session ->
                            viewModel.updateSimulationParams(
                                label = session.label,
                                lat = session.latitude,
                                lon = session.longitude,
                                accuracy = session.accuracyMeters,
                                altitude = session.altitudeMeters,
                                speed = session.speedMps,
                                bearing = session.bearingDeg,
                                useCustomTimestamp = null,
                                customTimestampMs = null,
                                sourceMode = null
                            )
                            viewModel.emitToast("Memuat sesi \"${session.label}\"")
                        },
                        onDeleteSession = viewModel::deleteTestSession,
                        onValidationError = { viewModel.emitToast(it, isError = true) }
                    )

                    AppTab.PRIVACY -> PrivacyScreen(
                        installedApps = installedApps,
                        isLoadingApps = isLoadingApps,
                        accessLogs = accessLogs,
                        glassEnabled = settings.glassEffect,
                        onRefreshApps = viewModel::loadInstalledApps,
                        onOpenAppSettings = viewModel::openAppSettings,
                        onOpenLocationSettings = viewModel::openLocationSettings,
                        onOpenPrivacySettings = viewModel::openPrivacySettings
                    )

                    AppTab.SETTINGS -> SettingsScreen(
                        settings = settings,
                        configLogs = configLogs,
                        favoritesCount = favorites.size,
                        sessionsCount = testSessions.size,
                        onSetDarkTheme = viewModel::setDarkTheme,
                        onSetGlassEffect = viewModel::setGlassEffect,
                        onSetCoordinateFormat = viewModel::setCoordinateFormat,
                        onSetUseOnlineTiles = viewModel::setUseOnlineTiles,
                        onClearTileCache = viewModel::clearMapTileCache,
                        onExportJson = viewModel::exportJson,
                        onExportCsv = viewModel::exportCsv,
                        onClearHistoryOnly = viewModel::clearAllHistory,
                        onClearAllData = viewModel::clearAllData,
                        onOpenDeveloperOptions = viewModel::openDeveloperOptions,
                        onOpenAppSettings = { viewModel.openAppSettings(context.packageName) }
                    )
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        TacticalScreenBackdrop {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = ext.glassFillStrong,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            actionColor = ext.cyan
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = ext.glassFillStrong,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            tonalElevation = 0.dp,
                            modifier = Modifier.border(1.dp, ext.subtleBorder)
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ext.cyan,
                                        selectedTextColor = ext.cyan,
                                        indicatorColor = ext.cyanContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                if (useRail) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavigationRail(
                            containerColor = ext.glassFillStrong,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .background(ext.glassFillStrong)
                                .windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ext.cyan,
                                        selectedTextColor = ext.cyan,
                                        indicatorColor = ext.cyanContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                        screenContent(Modifier.weight(1f))
                    }
                } else {
                    screenContent(Modifier.padding(innerPadding))
                }
            }
        }
    }
}
