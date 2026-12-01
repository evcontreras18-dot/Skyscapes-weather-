package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.MoonPhaseIcon
import com.example.ui.components.WeatherUiUtils
import com.example.ui.theme.RainTealAccent
import com.example.ui.theme.SkyCyanPrimary
import com.example.ui.theme.SkyDeepNavy
import com.example.ui.theme.SkyIndigoActive
import com.example.ui.theme.SkyObsidian
import com.example.ui.theme.StormVioletAccent
import com.example.ui.theme.SunGoldAccent
import com.example.ui.viewmodel.WeatherUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val MapGlassCardBg = Color(0xCC131724)
private val MapGlassBorder = Color(0x24FFFFFF)

@Composable
fun AtmosphereScreen(
    uiState: WeatherUiState,
    bottomContentPadding: Dp,
    onOpenLive3DMap: () -> Unit = {}
) {
    val weather = uiState.displayedCurrentWeather
    val location = uiState.weatherBundle?.location
    val astronomy = uiState.displayedAstronomy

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
                        text = "Sky & Wind Observatory",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = location?.displayTitle ?: "Lunar Telemetry & Live Atmospheric Vectors",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Quick Launch Card to Live 3D MapLibre Scene (zero duplicate GL surface overhead!)
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MapGlassCardBg,
                    border = BorderStroke(1.dp, SkyIndigoActive.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenLive3DMap)
                        .testTag("open_live_3d_map_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = SkyCyanPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Interactive 3D Live Map",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = if (location != null) {
                                    "OpenFreeMap 3D • %.3f, %.3f".format(location.latitude, location.longitude)
                                } else {
                                    "View weather-reactive 3D buildings & streets on Home"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open 3D map",
                            tint = SkyCyanPrimary
                        )
                    }
                }
            }

            // Astronomical Moon Phase Observatory Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MapGlassCardBg,
                    border = BorderStroke(1.dp, MapGlassBorder),
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .testTag("astronomy_moon_card")
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MoonPhaseIcon(
                            moonPhaseCycle = astronomy.moonPhaseCycle,
                            modifier = Modifier.size(92.dp)
                        )
                        Spacer(modifier = Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LUNAR TELEMETRY · ${astronomy.sourceLabel.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SkyCyanPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = astronomy.moonPhaseName,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${astronomy.moonIlluminationPercent}% Illuminated • Next: ${astronomy.nextMajorPhase}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0x6621273A),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "Moonrise ${astronomy.moonrise}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0x6621273A),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "Moonset ${astronomy.moonset}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (weather != null) {
                // Live Wind Compass Rose Card
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MapGlassCardBg,
                        border = BorderStroke(1.dp, MapGlassBorder),
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WindCompassRose(
                                windDirectionDeg = weather.windDirectionDeg,
                                isWindy = weather.isWindy,
                                modifier = Modifier.size(112.dp)
                            )
                            Spacer(modifier = Modifier.width(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LIVE WIND VECTOR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SkyCyanPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = WeatherUiUtils.formatWind(
                                        weather.windSpeedKmh,
                                        uiState.preferences.windUnit
                                    ),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "${WeatherUiUtils.beaufortDescription(weather.windSpeedKmh)} • From ${WeatherUiUtils.degToCompass(weather.windDirectionDeg)} (${weather.windDirectionDeg.roundToInt()}°)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0x6621273A)
                                ) {
                                    Text(
                                        text = "Peak Gusts: ${
                                            WeatherUiUtils.formatWind(
                                                weather.windGustsKmh,
                                                uiState.preferences.windUnit
                                            )
                                        }",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (weather.isWindy) SunGoldAccent else Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2x3 Atmospheric Metrics Grid
                item {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MetricTile(
                                icon = Icons.Rounded.WaterDrop,
                                title = "Precipitation",
                                value = "%.1f mm/h".format(weather.precipitationMm),
                                subtitle = WeatherUiUtils.rainIntensityLabel(weather.rainIntensity),
                                accent = RainTealAccent,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                icon = Icons.Rounded.Opacity,
                                title = "Humidity",
                                value = "${weather.humidityPercent}%",
                                subtitle = if (weather.humidityPercent > 75) "Humid Air" else "Comfortable",
                                accent = SkyCyanPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MetricTile(
                                icon = Icons.Rounded.Compress,
                                title = "Pressure",
                                value = WeatherUiUtils.formatPressure(
                                    weather.pressureHpa,
                                    uiState.preferences.pressureUnit
                                ),
                                subtitle = if (weather.pressureHpa < 1008) "Low Pressure" else "Steady High",
                                accent = StormVioletAccent,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                icon = Icons.Rounded.Cloud,
                                title = "Cloud Cover",
                                value = "${weather.cloudCoverPercent}%",
                                subtitle = if (weather.cloudCoverPercent > 75) "Overcast Deck" else "Scattered Mist",
                                accent = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MetricTile(
                                icon = Icons.Rounded.Visibility,
                                title = "Visibility",
                                value = "%.1f km".format(weather.visibilityMeters / 1000.0),
                                subtitle = if (weather.visibilityMeters >= 9000) "Clear Horizon" else "Reduced Haze",
                                accent = SkyCyanPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                icon = Icons.Rounded.WbSunny,
                                title = "UV Index",
                                value = "%.1f".format(weather.uvIndex),
                                subtitle = WeatherUiUtils.uvShortLabel(weather.uvIndex),
                                accent = SunGoldAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MapGlassCardBg,
        border = BorderStroke(1.dp, MapGlassBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
    }
}

@Composable
private fun WindCompassRose(
    windDirectionDeg: Double,
    isWindy: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val radius = size.minDimension * 0.44f

        drawCircle(
            color = Color(0x337EC8FF),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = Color(0x227EC8FF),
            radius = radius * 0.66f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )

        for (i in 0 until 12) {
            val a = i * (PI / 6.0)
            val inner = if (i % 3 == 0) radius * 0.80f else radius * 0.89f
            drawLine(
                color = if (i == 0) Color(0xFFFF6B6B) else Color(0x66A8BED8),
                start = Offset(cx + (sin(a) * inner).toFloat(), cy - (cos(a) * inner).toFloat()),
                end = Offset(cx + (sin(a) * radius).toFloat(), cy - (cos(a) * radius).toFloat()),
                strokeWidth = if (i % 3 == 0) 2.5f else 1.2f
            )
        }

        val towardRad = Math.toRadians((windDirectionDeg + 180.0) % 360.0)
        val dx = sin(towardRad).toFloat()
        val dy = -cos(towardRad).toFloat()
        val px = -dy
        val py = dx

        val tip = Offset(cx + dx * radius * 0.72f, cy + dy * radius * 0.72f)
        val tail = Offset(cx - dx * radius * 0.52f, cy - dy * radius * 0.52f)
        val arrowColor = if (isWindy) SunGoldAccent else SkyCyanPrimary

        drawLine(
            color = arrowColor,
            start = tail,
            end = tip,
            strokeWidth = 3.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        val headPath = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(
                cx + dx * radius * 0.40f + px * 9.dp.toPx(),
                cy + dy * radius * 0.40f + py * 9.dp.toPx()
            )
            lineTo(
                cx + dx * radius * 0.40f - px * 9.dp.toPx(),
                cy + dy * radius * 0.40f - py * 9.dp.toPx()
            )
            close()
        }
        drawPath(headPath, color = arrowColor)
        drawCircle(color = Color.White, radius = 4.dp.toPx(), center = Offset(cx, cy))
    }
}
