package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.East
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.DailyForecast
import com.example.domain.model.HourlyForecast
import com.example.domain.model.TempUnit
import com.example.domain.model.WindUnit
import com.example.ui.components.WeatherIllustration3D
import com.example.ui.components.WeatherUiUtils
import com.example.ui.theme.RainTealAccent
import com.example.ui.theme.SkyCyanPrimary
import com.example.ui.theme.SkyDeepNavy
import com.example.ui.theme.SkyIndigoActive
import com.example.ui.theme.SkyIndigoBlue
import com.example.ui.theme.SkyObsidian
import com.example.ui.theme.SunGoldAccent
import com.example.ui.viewmodel.WeatherUiState

private enum class ForecastRangeTab(val label: String) {
    HOURLY("Hourly"),
    DAILY("Daily"),
    SEVEN_DAYS("7 Days")
}

private val ForecastGlassContainer = Color(0xCC131724)
private val ForecastBorder = Color(0x24FFFFFF)

@Composable
fun ForecastScreen(
    uiState: WeatherUiState,
    bottomContentPadding: Dp,
    onOpenSearch: () -> Unit,
    onToggleTempUnit: () -> Unit
) {
    val bundle = uiState.weatherBundle
    var selectedRange by rememberSaveable { mutableStateOf(ForecastRangeTab.DAILY) }
    var expandedDayIso by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SkyObsidian, SkyDeepNavy, Color(0xFF111626))
                )
            )
    ) {
        if (bundle == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = SkyCyanPrimary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Weekly Forecast",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Enable live GPS or enter a ZIP code to load hourly and 7-day forecasts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onOpenSearch,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("forecast_select_location_button")
                ) {
                    Text("Choose Location")
                }
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 10.dp,
                bottom = bottomContentPadding + 20.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // iOS-style Top Header: Calendar Icon + "Weekly Forecast" + Unit Toggle
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.weekly_forecast),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = bundle.location.displayTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ForecastGlassContainer,
                        border = BorderStroke(1.dp, ForecastBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onToggleTempUnit)
                            .testTag("forecast_unit_toggle")
                    ) {
                        Text(
                            text = uiState.preferences.tempUnit.symbol,
                            style = MaterialTheme.typography.labelLarge,
                            color = SkyCyanPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Segmented Pill Switcher: Hourly | Daily | 7 Days (with Electric Indigo gradient pill)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF141826),
                    border = BorderStroke(1.dp, ForecastBorder),
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ForecastRangeTab.entries.forEach { tab ->
                            val selected = selectedRange == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        brush = if (selected) {
                                            Brush.horizontalGradient(listOf(SkyIndigoActive, SkyIndigoBlue))
                                        } else {
                                            Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                        }
                                    )
                                    .clickable { selectedRange = tab }
                                    .testTag("forecast_segment_${tab.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            if (selectedRange == ForecastRangeTab.HOURLY) {
                item {
                    LazyRow(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(bundle.hourly) { hour ->
                            HourlyCard(
                                hour = hour,
                                tempUnit = uiState.preferences.tempUnit,
                                windUnit = uiState.preferences.windUnit
                            )
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = ForecastGlassContainer,
                        border = BorderStroke(1.dp, ForecastBorder),
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Hour-by-Hour Breakdown",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            bundle.hourly.take(12).forEachIndexed { idx, hour ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = hour.hourLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (hour.hourLabel == "Now") SkyCyanPrimary else Color.White,
                                        modifier = Modifier.width(64.dp)
                                    )
                                    WeatherIllustration3D(
                                        weatherCode = hour.weatherCode,
                                        isDay = hour.isDay,
                                        isWindy = hour.windSpeedKmh >= 24.0,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "${hour.precipitationProb}% rain",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (hour.precipitationProb >= 30) RainTealAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = WeatherUiUtils.formatWind(hour.windSpeedKmh, uiState.preferences.windUnit),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(68.dp)
                                    )
                                    Text(
                                        text = WeatherUiUtils.formatTemp(hour.temperatureC, uiState.preferences.tempUnit),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                if (idx < 11) {
                                    HorizontalDivider(color = Color(0x18FFFFFF))
                                }
                            }
                        }
                    }
                }
            } else {
                // Grouped Weekly Forecast Card matching iOS mockup rows
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = ForecastGlassContainer,
                        border = BorderStroke(1.dp, ForecastBorder),
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            bundle.daily.forEachIndexed { idx, day ->
                                val isExpanded = expandedDayIso == day.dateIso
                                DailyForecastRow(
                                    day = day,
                                    tempUnit = uiState.preferences.tempUnit,
                                    windUnit = uiState.preferences.windUnit,
                                    isExpanded = isExpanded,
                                    onClick = {
                                        expandedDayIso = if (isExpanded) null else day.dateIso
                                    }
                                )
                                if (idx < bundle.daily.lastIndex) {
                                    HorizontalDivider(color = Color(0x1FFFFFFF))
                                }
                            }
                        }
                    }
                }

                // Smooth 7-Day Temperature & Precipitation Trend Chart
                if (bundle.daily.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = ForecastGlassContainer,
                            border = BorderStroke(1.dp, ForecastBorder),
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.temperature_trend),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        LegendChip("High", SunGoldAccent)
                                        LegendChip("Low", SkyCyanPrimary)
                                        LegendChip("Rain%", RainTealAccent)
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                WeeklyTrendChart(
                                    days = bundle.daily,
                                    tempUnit = uiState.preferences.tempUnit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    bundle.daily.forEach { d ->
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = if (d.dayName == "Today") "Now" else d.dayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = WeatherUiUtils.formatTemp(d.tempMaxC, uiState.preferences.tempUnit),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = SunGoldAccent
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyForecastRow(
    day: DailyForecast,
    tempUnit: TempUnit,
    windUnit: WindUnit,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
            .testTag("daily_card_${day.dateIso}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = day.dayName,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                fontWeight = FontWeight.Medium,
                color = Color.White,
                modifier = Modifier.width(74.dp)
            )

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.East,
                    contentDescription = null,
                    tint = Color(0x709CC5FF),
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                WeatherIllustration3D(
                    weatherCode = day.weatherCode,
                    isDay = true,
                    isWindy = day.windSpeedMaxKmh >= 30.0,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.East,
                    contentDescription = null,
                    tint = Color(0x60A2ACC4),
                    modifier = Modifier.size(13.dp)
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = WeatherUiUtils.formatTemp(day.tempMaxC, tempUnit),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = " / ${WeatherUiUtils.formatTemp(day.tempMinC, tempUnit)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = day.conditionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpandedStat(
                        icon = Icons.Rounded.Air,
                        label = "Wind Max",
                        value = "${WeatherUiUtils.formatWind(day.windSpeedMaxKmh, windUnit)} ${WeatherUiUtils.degToCompass(day.windDirectionDominantDeg)}",
                        modifier = Modifier.weight(1f)
                    )
                    ExpandedStat(
                        icon = Icons.Rounded.WaterDrop,
                        label = "Rain (${day.precipitationProbMax}%)",
                        value = "%.1f mm".format(day.precipitationSumMm),
                        modifier = Modifier.weight(1f)
                    )
                    ExpandedStat(
                        icon = Icons.Rounded.WbSunny,
                        label = "UV Peak",
                        value = "%.1f".format(day.uvIndexMax),
                        modifier = Modifier.weight(0.8f)
                    )
                }
                if (day.sunriseIso.isNotBlank() && day.sunsetIso.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WbTwilight,
                            contentDescription = null,
                            tint = SunGoldAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Sunrise ${day.sunriseIso.substringAfter("T")}  •  Sunset ${day.sunsetIso.substringAfter("T")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HourlyCard(
    hour: HourlyForecast,
    tempUnit: TempUnit,
    windUnit: WindUnit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ForecastGlassContainer,
        border = BorderStroke(1.dp, ForecastBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = hour.hourLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (hour.hourLabel == "Now") SkyCyanPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            WeatherIllustration3D(
                weatherCode = hour.weatherCode,
                isDay = hour.isDay,
                isWindy = hour.windSpeedKmh >= 24.0,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = WeatherUiUtils.formatTemp(hour.temperatureC, tempUnit),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (hour.precipitationProb > 0) {
                Text(
                    text = "${hour.precipitationProb}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = RainTealAccent
                )
            } else {
                Text(
                    text = WeatherUiUtils.formatWind(hour.windSpeedKmh, windUnit),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ExpandedStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0x6621273A),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SkyCyanPrimary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun LegendChip(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WeeklyTrendChart(
    days: List<DailyForecast>,
    tempUnit: TempUnit,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (days.size < 2) return@Canvas
        val highs = days.map { WeatherUiUtils.convertTempValue(it.tempMaxC, tempUnit) }
        val lows = days.map { WeatherUiUtils.convertTempValue(it.tempMinC, tempUnit) }
        val minT = (lows.minOrNull() ?: 0f) - 2f
        val maxT = (highs.maxOrNull() ?: 30f) + 2f
        val range = (maxT - minT).coerceAtLeast(4f)

        val padX = 12.dp.toPx()
        val usableW = size.width - padX * 2f
        val stepX = usableW / (days.size - 1)

        drawLine(
            color = Color(0x22FFFFFF),
            start = Offset(0f, size.height * 0.5f),
            end = Offset(size.width, size.height * 0.5f),
            strokeWidth = 1f
        )

        days.forEachIndexed { idx, d ->
            val x = padX + idx * stepX
            val barH = (d.precipitationProbMax / 100f) * (size.height * 0.55f)
            if (barH > 2f) {
                drawRoundRect(
                    color = RainTealAccent.copy(alpha = 0.28f),
                    topLeft = Offset(x - 7.dp.toPx(), size.height - barH),
                    size = Size(14.dp.toPx(), barH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }

        fun yFor(t: Float): Float {
            val norm = (t - minT) / range
            return size.height * (0.9f - norm * 0.78f)
        }

        val highPath = Path()
        val lowPath = Path()
        days.indices.forEach { idx ->
            val x = padX + idx * stepX
            val yh = yFor(highs[idx])
            val yl = yFor(lows[idx])
            if (idx == 0) {
                highPath.moveTo(x, yh)
                lowPath.moveTo(x, yl)
            } else {
                val prevX = padX + (idx - 1) * stepX
                val midX = (prevX + x) * 0.5f
                highPath.cubicTo(midX, yFor(highs[idx - 1]), midX, yh, x, yh)
                lowPath.cubicTo(midX, yFor(lows[idx - 1]), midX, yl, x, yl)
            }
        }

        drawPath(
            path = highPath,
            color = SunGoldAccent,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = lowPath,
            color = SkyCyanPrimary,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        days.indices.forEach { idx ->
            val x = padX + idx * stepX
            drawCircle(SunGoldAccent, radius = 4.dp.toPx(), center = Offset(x, yFor(highs[idx])))
            drawCircle(SkyCyanPrimary, radius = 3.5.dp.toPx(), center = Offset(x, yFor(lows[idx])))
        }
    }
}
