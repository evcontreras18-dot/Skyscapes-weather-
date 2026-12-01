package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.remote.WeatherMappers
import com.example.domain.model.CurrentWeather
import com.example.domain.model.RainIntensity
import com.example.domain.model.ScenePreset
import com.example.domain.model.WeatherCategory
import com.example.ui.components.MoonPhaseIcon
import com.example.ui.components.WeatherIllustration3D
import com.example.ui.components.WeatherUiUtils
import com.example.ui.map3d.MapLibre3DWeatherView
import com.example.ui.map3d.MapLibreCameraController
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.RainTealAccent
import com.example.ui.theme.SkyCyanPrimary
import com.example.ui.theme.SkyIndigoActive
import com.example.ui.theme.StormVioletAccent
import com.example.ui.theme.SunGoldAccent
import com.example.ui.viewmodel.WeatherUiState

private val GlassCardBg = Color(0xD8111521)
private val GlassTileBg = Color(0x7021273A)
private val GlassHighlightBorder = Brush.verticalGradient(
    colors = listOf(Color(0x45FFFFFF), Color(0x10FFFFFF))
)

@Composable
fun MapWeatherScreen(
    uiState: WeatherUiState,
    bottomContentPadding: Dp,
    onRequestLocationPermission: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSceneGallery: () -> Unit,
    onOpenMoonOrAlerts: () -> Unit,
    onZipInputChange: (String) -> Unit,
    onSubmitZip: () -> Unit,
    onRecenterGps: () -> Unit,
    onToggleSceneControls: () -> Unit,
    onSelectScenePreset: (ScenePreset) -> Unit,
    onNavigateToForecast: () -> Unit
) {
    val activeWeather = uiState.displayedCurrentWeather ?: fallbackIdleAtmosphere()
    val astronomy = uiState.displayedAstronomy
    val activeLocation = uiState.weatherBundle?.location
    val cameraController = remember { MapLibreCameraController() }

    val mapLat = activeLocation?.latitude ?: 33.2000
    val mapLon = activeLocation?.longitude ?: -117.2425

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed MapLibre OpenFreeMap 3D Vector Map + Synchronized 3D Weather Models
        MapLibre3DWeatherView(
            latitude = mapLat,
            longitude = mapLon,
            weather = activeWeather,
            moonPhaseCycle = astronomy.moonPhaseCycle,
            cameraController = cameraController,
            anchorVerticalBias = 0.36f,
            modifier = Modifier
                .fillMaxSize()
                .testTag("weather_3d_canvas")
        )

        // Minimalist iOS-style Floating Header: Menu | Location Pin + Name ⌄ | Notifications
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenSceneGallery,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("open_scene_gallery_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Open 3D weather scenes",
                        tint = Color.White
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenSearch)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("location_picker_pill"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = activeLocation?.displayTitle
                            ?: if (uiState.waitingForGpsFix) "Locating…" else "Choose Location",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Change location",
                        tint = Color(0xCCFFFFFF),
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onOpenMoonOrAlerts,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("open_moon_alerts_button")
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = SkyCyanPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Weather alerts & astronomy",
                            tint = Color.White
                        )
                    }
                }
            }

            // Active 3D Preview Banner
            AnimatedVisibility(visible = uiState.activeScenePreset != ScenePreset.LIVE) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SunGoldAccent.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, SunGoldAccent.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectScenePreset(ScenePreset.LIVE) }
                        .testTag("exit_preview_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "SCENE PREVIEW: ${uiState.activeScenePreset.label.uppercase()} • Tap for Live Weather",
                            style = MaterialTheme.typography.labelMedium,
                            color = SunGoldAccent
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Return to live weather",
                            tint = SunGoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Optional Quick Scene Switcher Strip
            AnimatedVisibility(
                visible = uiState.showSceneControls,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                LazyRow(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(ScenePreset.entries) { preset ->
                        val selected = uiState.activeScenePreset == preset
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectScenePreset(preset) },
                            label = { Text(preset.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = GlassCardBg,
                                selectedContainerColor = SkyIndigoActive,
                                labelColor = Color.White,
                                selectedLabelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Color(0x33FFFFFF)
                            ),
                            modifier = Modifier.testTag("preset_${preset.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Center ZIP Code Fallback / GPS Onboarding Card when no location is active yet
        if (uiState.weatherBundle == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = GlassCardBg,
                    border = BorderStroke(1.dp, GlassHighlightBorder),
                    shadowElevation = 16.dp,
                    modifier = Modifier.widthIn(max = 440.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PinDrop,
                                contentDescription = null,
                                tint = SkyCyanPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = when {
                                    uiState.waitingForGpsFix -> "Acquiring Live GPS…"
                                    uiState.gpsTimedOut -> "Enter Your ZIP Code"
                                    else -> "Set Your Weather Location"
                                },
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = uiState.errorMessage ?: when {
                                uiState.waitingForGpsFix -> "Checking GPS signal. Or enter your ZIP code below for instant 3D weather & moon phase."
                                uiState.gpsTimedOut -> "GPS didn't respond. Enter your 5-digit ZIP code below to launch your live 3D weather map."
                                else -> "Enter your ZIP code or enable live GPS to load your 3D weather experience."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = uiState.zipInput,
                                onValueChange = onZipInputChange,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("inline_zip_input"),
                                placeholder = { Text("ZIP code (e.g. 92083)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Go
                                ),
                                keyboardActions = KeyboardActions(onGo = { onSubmitZip() }),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SkyCyanPrimary,
                                    unfocusedBorderColor = Color(0x33FFFFFF)
                                )
                            )
                            Button(
                                onClick = onSubmitZip,
                                enabled = !uiState.isZipSubmitting && uiState.zipInput.trim().length >= 3,
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("inline_zip_submit"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                if (uiState.isZipSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Text("Go")
                                }
                            }
                        }

                        if (!uiState.zipError.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = uiState.zipError,
                                style = MaterialTheme.typography.labelMedium,
                                color = AlertCoral,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (uiState.hasLocationPermission) onRecenterGps() else onRequestLocationPermission()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("grant_location_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(if (uiState.hasLocationPermission) "Retry GPS" else "Live GPS")
                            }
                            OutlinedButton(
                                onClick = onOpenSearch,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("empty_search_city_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Search City")
                            }
                        }
                    }
                }
            }
        }

        // Bottom Frosted Dark Glass Hero Weather Card (Matching iOS Mockup)
        val bundle = uiState.weatherBundle
        if (bundle != null) {
            val today = bundle.daily.firstOrNull()
            val insightText = WeatherMappers.buildHourlyInsight(activeWeather, bundle.hourly)

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp)
                    .padding(bottom = bottomContentPadding + 8.dp)
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.End
            ) {
                // Subtle Floating Map Quick Controls above the Hero Card
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (uiState.showSceneControls || uiState.activeScenePreset != ScenePreset.LIVE) {
                            SkyIndigoActive.copy(alpha = 0.85f)
                        } else {
                            GlassCardBg
                        },
                        border = BorderStroke(1.dp, GlassHighlightBorder),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onToggleSceneControls,
                            modifier = Modifier.testTag("toggle_scene_controls_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Toggle 3D scene presets",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = GlassCardBg,
                        border = BorderStroke(1.dp, GlassHighlightBorder),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = {
                                cameraController.recenter(mapLat, mapLon)
                                if (uiState.hasLocationPermission) onRecenterGps() else onRequestLocationPermission()
                            },
                            modifier = Modifier.testTag("recenter_gps_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = stringResource(R.string.recenter_gps),
                                tint = SkyCyanPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Main Frosted Dark Glass Weather Card
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = GlassCardBg,
                    border = BorderStroke(1.dp, GlassHighlightBorder),
                    shadowElevation = 20.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top Weather Row: 3D Icon + Condition/Feels Like | Giant Temp + H/L
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                WeatherIllustration3D(
                                    weatherCode = activeWeather.weatherCode,
                                    isDay = activeWeather.isDay,
                                    isWindy = activeWeather.isWindy,
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = activeWeather.conditionLabel,
                                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Feels like ${
                                            WeatherUiUtils.formatTemp(
                                                activeWeather.apparentTemperatureC,
                                                uiState.preferences.tempUnit
                                            )
                                        }",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
                                    // Compact Astronomical Moon Phase Pill alongside primary info
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(onClick = onOpenMoonOrAlerts)
                                            .padding(vertical = 2.dp)
                                            .testTag("primary_moon_phase_badge")
                                    ) {
                                        MoonPhaseIcon(
                                            moonPhaseCycle = astronomy.moonPhaseCycle,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "${astronomy.moonPhaseName} · ${astronomy.moonIlluminationPercent}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SkyCyanPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = WeatherUiUtils.formatTemp(
                                        activeWeather.temperatureC,
                                        uiState.preferences.tempUnit
                                    ),
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 52.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = Color.White
                                )
                                if (today != null) {
                                    Text(
                                        text = "H: ${WeatherUiUtils.formatTemp(today.tempMaxC, uiState.preferences.tempUnit)}  L: ${WeatherUiUtils.formatTemp(today.tempMinC, uiState.preferences.tempUnit)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // 4-Column Glass Metric Tiles: Wind | Humidity | Pressure | UV
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IosMetricTile(
                                icon = Icons.Rounded.Air,
                                iconTint = SkyCyanPrimary,
                                label = "Wind",
                                value = WeatherUiUtils.formatWind(
                                    activeWeather.windSpeedKmh,
                                    uiState.preferences.windUnit
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IosMetricTile(
                                icon = Icons.Rounded.WaterDrop,
                                iconTint = RainTealAccent,
                                label = "Humidity",
                                value = "${activeWeather.humidityPercent}%",
                                modifier = Modifier.weight(1f)
                            )
                            IosMetricTile(
                                icon = Icons.Rounded.Compress,
                                iconTint = StormVioletAccent,
                                label = "Pressure",
                                value = WeatherUiUtils.formatPressure(
                                    activeWeather.pressureHpa,
                                    uiState.preferences.pressureUnit
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IosMetricTile(
                                icon = Icons.Rounded.WbSunny,
                                iconTint = SunGoldAccent,
                                label = "UV",
                                value = WeatherUiUtils.uvShortLabel(activeWeather.uvIndex),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Forecast Insight Action Bar
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = GlassTileBg,
                            border = BorderStroke(0.8.dp, Color(0x24FFFFFF)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onNavigateToForecast)
                                .testTag("quick_weekly_forecast_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = WeatherUiUtils.weatherIconFor(
                                        activeWeather.weatherCode,
                                        activeWeather.isDay
                                    ),
                                    contentDescription = null,
                                    tint = if (activeWeather.rainIntensity != RainIntensity.NONE) {
                                        SkyCyanPrimary
                                    } else {
                                        SunGoldAccent
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = insightText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFEAF0FF),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "View 7-day forecast",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (uiState.errorMessage != null) {
                            Text(
                                text = uiState.errorMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = AlertCoral
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IosMetricTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GlassTileBg,
        border = BorderStroke(0.8.dp, Color(0x22FFFFFF)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun fallbackIdleAtmosphere(): CurrentWeather {
    return CurrentWeather(
        temperatureC = 14.4,
        apparentTemperatureC = 13.9,
        humidityPercent = 92,
        precipitationMm = 12.0,
        rainMm = 12.0,
        showersMm = 0.0,
        snowfallCm = 0.0,
        cloudCoverPercent = 94,
        pressureHpa = 1006.1,
        windSpeedKmh = 38.6,
        windDirectionDeg = 230.0,
        windGustsKmh = 52.0,
        visibilityMeters = 7000.0,
        uvIndex = 1.0,
        weatherCode = 65,
        isDay = false,
        category = WeatherCategory.HEAVY_RAIN,
        rainIntensity = RainIntensity.HEAVY,
        isWindy = true,
        conditionLabel = "Heavy Rain",
        updatedAtEpochMs = 0L
    )
}
