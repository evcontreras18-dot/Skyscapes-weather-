package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.PressureUnit
import com.example.domain.model.TempUnit
import com.example.domain.model.WindUnit
import com.example.ui.theme.RainTealAccent
import com.example.ui.theme.SkyCyanPrimary
import com.example.ui.theme.SkyDeepNavy
import com.example.ui.theme.SkyIndigoActive
import com.example.ui.theme.SkyObsidian
import com.example.ui.theme.StormVioletAccent
import com.example.ui.theme.SunGoldAccent
import com.example.ui.viewmodel.WeatherUiState

private val SettingsCardBg = Color(0xCC131724)
private val SettingsBorder = Color(0x24FFFFFF)

@Composable
fun SettingsScreen(
    uiState: WeatherUiState,
    bottomContentPadding: Dp,
    onOpenSearch: () -> Unit,
    onUseLiveGps: () -> Unit,
    onOpenSceneGallery: () -> Unit,
    onSetTempUnit: (TempUnit) -> Unit,
    onSetWindUnit: (WindUnit) -> Unit,
    onSetPressureUnit: (PressureUnit) -> Unit,
    onSetWeatherAlertsEnabled: (Boolean) -> Unit
) {
    val loc = uiState.weatherBundle?.location
    val weather = uiState.displayedCurrentWeather

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SkyObsidian, SkyDeepNavy, Color(0xFF111626))
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomContentPadding + 24.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = "Units, location tracking & 3D weather preferences",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Location Tracking & ZIP Fallback Group
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SettingsCardBg,
                    border = BorderStroke(1.dp, SettingsBorder),
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Rounded.LocationOn,
                            iconTint = SkyCyanPrimary,
                            title = "Weather Location",
                            subtitle = loc?.displayTitle ?: "Tap to choose ZIP code or city",
                            onClick = onOpenSearch,
                            testTag = "settings_change_location"
                        )
                        HorizontalDivider(color = Color(0x18FFFFFF))
                        SettingsActionRow(
                            icon = Icons.Rounded.MyLocation,
                            iconTint = RainTealAccent,
                            title = if (uiState.isFollowingLiveGps) "Live GPS Active" else "Switch to Live GPS",
                            subtitle = if (uiState.hasLocationPermission) {
                                "Automatically updates weather as you travel"
                            } else {
                                "Grant location permission to track live GPS"
                            },
                            onClick = onUseLiveGps,
                            testTag = "settings_live_gps"
                        )
                        HorizontalDivider(color = Color(0x18FFFFFF))
                        SettingsActionRow(
                            icon = Icons.Rounded.Tune,
                            iconTint = StormVioletAccent,
                            title = "3D Scene Gallery",
                            subtitle = "Active: ${uiState.activeScenePreset.label}",
                            onClick = onOpenSceneGallery,
                            testTag = "settings_scene_gallery"
                        )
                    }
                }
            }

            // Measurement Units Group
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SettingsCardBg,
                    border = BorderStroke(1.dp, SettingsBorder),
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Measurement Units",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )

                        UnitRow(
                            icon = Icons.Rounded.Thermostat,
                            iconTint = SunGoldAccent,
                            label = "Temperature"
                        ) {
                            SingleChoiceSegmentedButtonRow {
                                TempUnit.entries.forEachIndexed { index, unit ->
                                    SegmentedButton(
                                        selected = uiState.preferences.tempUnit == unit,
                                        onClick = { onSetTempUnit(unit) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = TempUnit.entries.size
                                        ),
                                        modifier = Modifier.testTag("unit_temp_${unit.name.lowercase()}")
                                    ) {
                                        Text(unit.symbol)
                                    }
                                }
                            }
                        }

                        UnitRow(
                            icon = Icons.Rounded.Air,
                            iconTint = SkyCyanPrimary,
                            label = "Wind Speed"
                        ) {
                            SingleChoiceSegmentedButtonRow {
                                WindUnit.entries.forEachIndexed { index, unit ->
                                    SegmentedButton(
                                        selected = uiState.preferences.windUnit == unit,
                                        onClick = { onSetWindUnit(unit) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = WindUnit.entries.size
                                        ),
                                        modifier = Modifier.testTag("unit_wind_${unit.name.lowercase()}")
                                    ) {
                                        Text(unit.symbol)
                                    }
                                }
                            }
                        }

                        UnitRow(
                            icon = Icons.Rounded.Compress,
                            iconTint = StormVioletAccent,
                            label = "Pressure"
                        ) {
                            SingleChoiceSegmentedButtonRow {
                                PressureUnit.entries.forEachIndexed { index, unit ->
                                    SegmentedButton(
                                        selected = uiState.preferences.pressureUnit == unit,
                                        onClick = { onSetPressureUnit(unit) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = PressureUnit.entries.size
                                        ),
                                        modifier = Modifier.testTag("unit_pressure_${unit.name.lowercase()}")
                                    ) {
                                        Text(unit.symbol)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Real-Time Weather Alerts Toggle
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SettingsCardBg,
                    border = BorderStroke(1.dp, SettingsBorder),
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = SunGoldAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Weather Advisories",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = when {
                                    weather?.isWindy == true -> "High wind gusts active in your area"
                                    weather != null && weather.precipitationMm >= 5.0 -> "Heavy rain conditions detected"
                                    else -> "Highlight storm, wind & rain alerts on Home"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.preferences.weatherAlertsEnabled,
                            onCheckedChange = onSetWeatherAlertsEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = SkyIndigoActive
                            ),
                            modifier = Modifier.testTag("settings_alerts_switch")
                        )
                    }
                }
            }

            // Open Free Data Sources Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SettingsCardBg,
                    border = BorderStroke(1.dp, SettingsBorder),
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = SkyCyanPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Open Data Providers (No API Keys)",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "MapLibre + OpenFreeMap Liberty • Open-Meteo Forecast • RainViewer Radar • USNO Lunar Observatory",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun UnitRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    control: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White
            )
        }
        control()
    }
}
