package com.example

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.TempUnit
import com.example.ui.components.LocationSearchSheet
import com.example.ui.components.MoonPhaseIcon
import com.example.ui.components.SceneGallerySheet
import com.example.ui.components.WeatherUiUtils
import com.example.ui.screens.AtmosphereScreen
import com.example.ui.screens.ForecastScreen
import com.example.ui.screens.MapWeatherScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.RainTealAccent
import com.example.ui.theme.SkyCyanPrimary
import com.example.ui.theme.SkyDeepNavy
import com.example.ui.theme.SkyIndigoActive
import com.example.ui.theme.SkyObsidian
import com.example.ui.theme.SkyScapeTheme
import com.example.ui.theme.SunGoldAccent
import com.example.ui.viewmodel.WeatherUiState
import com.example.ui.viewmodel.WeatherViewModel

enum class SkyScapeTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    FORECAST(R.string.nav_forecast, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_forecast"),
    RADAR(R.string.nav_radar, Icons.Rounded.Radar, Icons.Outlined.Radar, "nav_radar"),
    MAP(R.string.nav_map, Icons.Rounded.Map, Icons.Outlined.Map, "nav_map"),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkyScapeTheme(darkTheme = true, dynamicColor = false) {
                SkyScapeApp()
            }
        }
    }
}

@Composable
fun SkyScapeApp(viewModel: WeatherViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(SkyScapeTab.HOME) }
    var showSearchSheet by rememberSaveable { mutableStateOf(false) }
    var showSceneGallery by rememberSaveable { mutableStateOf(false) }
    var showMoonAlertsSheet by rememberSaveable { mutableStateOf(false) }
    var hasPromptedPermission by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
    }

    LaunchedEffect(Unit) {
        if (!uiState.hasLocationPermission && !hasPromptedPermission) {
            hasPromptedPermission = true
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    BackHandler(enabled = currentTab != SkyScapeTab.HOME) {
        currentTab = SkyScapeTab.HOME
    }

    val requestLocationPermission = {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = SkyObsidian,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    SkyScapeTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = SkyIndigoActive,
                                indicatorColor = SkyIndigoActive.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    TabContent(
                        currentTab = currentTab,
                        uiState = uiState,
                        bottomPadding = 12.dp,
                        viewModel = viewModel,
                        onRequestLocationPermission = requestLocationPermission,
                        onOpenSearch = { showSearchSheet = true },
                        onOpenSceneGallery = { showSceneGallery = true },
                        onOpenMoonOrAlerts = { showMoonAlertsSheet = true },
                        onSelectTab = { currentTab = it }
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = SkyObsidian,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    NavigationBar(
                        containerColor = Color(0xF20A0D16),
                        contentColor = Color.White,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        SkyScapeTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color(0xFF93A5FF),
                                    selectedTextColor = Color(0xFF93A5FF),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = SkyIndigoActive.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (currentTab == SkyScapeTab.HOME || currentTab == SkyScapeTab.RADAR) {
                                Color.Transparent
                            } else {
                                SkyDeepNavy
                            }
                        )
                ) {
                    TabContent(
                        currentTab = currentTab,
                        uiState = uiState,
                        bottomPadding = innerPadding.calculateBottomPadding(),
                        viewModel = viewModel,
                        onRequestLocationPermission = requestLocationPermission,
                        onOpenSearch = { showSearchSheet = true },
                        onOpenSceneGallery = { showSceneGallery = true },
                        onOpenMoonOrAlerts = { showMoonAlertsSheet = true },
                        onSelectTab = { currentTab = it }
                    )
                }
            }
        }

        if (showSearchSheet) {
            LocationSearchSheet(
                query = uiState.searchQuery,
                zipInput = uiState.zipInput,
                zipError = uiState.zipError,
                isZipSubmitting = uiState.isZipSubmitting,
                results = uiState.searchResults,
                isSearching = uiState.isSearching,
                hasLocationPermission = uiState.hasLocationPermission,
                onQueryChange = viewModel::updateSearchQuery,
                onZipInputChange = viewModel::updateZipInput,
                onSubmitZip = {
                    viewModel.submitZipCode {
                        showSearchSheet = false
                    }
                },
                onSelectLocation = viewModel::selectManualLocation,
                onUseLiveGps = {
                    if (uiState.hasLocationPermission) {
                        viewModel.switchToLiveGps()
                    } else {
                        requestLocationPermission()
                    }
                },
                onDismiss = { showSearchSheet = false }
            )
        }

        if (showSceneGallery) {
            SceneGallerySheet(
                activePreset = uiState.activeScenePreset,
                onSelectPreset = viewModel::selectScenePreset,
                onDismiss = { showSceneGallery = false }
            )
        }

        if (showMoonAlertsSheet) {
            MoonAndAlertsSheet(
                uiState = uiState,
                onDismiss = { showMoonAlertsSheet = false }
            )
        }
    }
}

@Composable
private fun TabContent(
    currentTab: SkyScapeTab,
    uiState: WeatherUiState,
    bottomPadding: Dp,
    viewModel: WeatherViewModel,
    onRequestLocationPermission: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSceneGallery: () -> Unit,
    onOpenMoonOrAlerts: () -> Unit,
    onSelectTab: (SkyScapeTab) -> Unit
) {
    when (currentTab) {
        SkyScapeTab.HOME -> MapWeatherScreen(
            uiState = uiState,
            bottomContentPadding = bottomPadding,
            onRequestLocationPermission = onRequestLocationPermission,
            onOpenSearch = onOpenSearch,
            onOpenSceneGallery = onOpenSceneGallery,
            onOpenMoonOrAlerts = onOpenMoonOrAlerts,
            onZipInputChange = viewModel::updateZipInput,
            onSubmitZip = { viewModel.submitZipCode() },
            onRecenterGps = viewModel::switchToLiveGps,
            onToggleSceneControls = viewModel::toggleSceneControls,
            onSelectScenePreset = viewModel::selectScenePreset,
            onNavigateToForecast = { onSelectTab(SkyScapeTab.FORECAST) }
        )
        SkyScapeTab.FORECAST -> ForecastScreen(
            uiState = uiState,
            bottomContentPadding = bottomPadding,
            onOpenSearch = onOpenSearch,
            onToggleTempUnit = {
                val next = if (uiState.preferences.tempUnit == TempUnit.CELSIUS) {
                    TempUnit.FAHRENHEIT
                } else {
                    TempUnit.CELSIUS
                }
                viewModel.setTempUnit(next)
            }
        )
        SkyScapeTab.RADAR -> RadarScreen(
            uiState = uiState,
            bottomContentPadding = bottomPadding,
            onBackHome = { onSelectTab(SkyScapeTab.HOME) },
            onRefreshRadar = viewModel::refreshRadar
        )
        SkyScapeTab.MAP -> AtmosphereScreen(
            uiState = uiState,
            bottomContentPadding = bottomPadding,
            onOpenLive3DMap = { onSelectTab(SkyScapeTab.HOME) }
        )
        SkyScapeTab.SETTINGS -> SettingsScreen(
            uiState = uiState,
            bottomContentPadding = bottomPadding,
            onOpenSearch = onOpenSearch,
            onUseLiveGps = {
                if (uiState.hasLocationPermission) {
                    viewModel.switchToLiveGps()
                } else {
                    onRequestLocationPermission()
                }
            },
            onOpenSceneGallery = onOpenSceneGallery,
            onSetTempUnit = viewModel::setTempUnit,
            onSetWindUnit = viewModel::setWindUnit,
            onSetPressureUnit = viewModel::setPressureUnit,
            onSetWeatherAlertsEnabled = viewModel::setWeatherAlertsEnabled
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoonAndAlertsSheet(
    uiState: WeatherUiState,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val astro = uiState.displayedAstronomy
    val weather = uiState.displayedCurrentWeather

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SkyDeepNavy,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sky Alerts & Moon Phase",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            // Moon Phase Observatory Summary
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF171C2B),
                border = BorderStroke(1.dp, Color(0x28FFFFFF))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MoonPhaseIcon(
                        moonPhaseCycle = astro.moonPhaseCycle,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "${astro.moonPhaseName} (${astro.moonIlluminationPercent}% Lit)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Moonrise ${astro.moonrise}  •  Moonset ${astro.moonset}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Next: ${astro.nextMajorPhase} (${astro.sourceLabel})",
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyCyanPrimary
                        )
                    }
                }
            }

            // Real-Time Condition Advisory
            if (weather != null) {
                val advisoryTitle = when {
                    weather.precipitationMm >= 7.5 -> "Heavy Rainfall Advisory"
                    weather.isWindy -> "High Wind & Gusts Advisory"
                    weather.uvIndex >= 6.0 -> "Elevated UV Index"
                    else -> "No Severe Weather Alerts"
                }
                val advisoryColor = when {
                    weather.precipitationMm >= 7.5 -> SkyCyanPrimary
                    weather.isWindy -> SunGoldAccent
                    else -> RainTealAccent
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF171C2B),
                    border = BorderStroke(1.dp, advisoryColor.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = advisoryTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = advisoryColor,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Current: ${weather.conditionLabel}, Wind ${
                                WeatherUiUtils.formatWind(weather.windSpeedKmh, uiState.preferences.windUnit)
                            } (Gusts ${
                                WeatherUiUtils.formatWind(weather.windGustsKmh, uiState.preferences.windUnit)
                            }).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
