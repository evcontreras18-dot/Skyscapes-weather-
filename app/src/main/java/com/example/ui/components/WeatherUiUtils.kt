package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.domain.model.PressureUnit
import com.example.domain.model.RainIntensity
import com.example.domain.model.TempUnit
import com.example.domain.model.WindUnit
import kotlin.math.roundToInt

object WeatherUiUtils {

    fun formatTemp(celsius: Double, unit: TempUnit): String {
        val value = when (unit) {
            TempUnit.CELSIUS -> celsius
            TempUnit.FAHRENHEIT -> celsius * 9.0 / 5.0 + 32.0
        }
        return "${value.roundToInt()}°"
    }

    fun convertTempValue(celsius: Double, unit: TempUnit): Float {
        return when (unit) {
            TempUnit.CELSIUS -> celsius.toFloat()
            TempUnit.FAHRENHEIT -> (celsius * 9.0 / 5.0 + 32.0).toFloat()
        }
    }

    fun formatWind(kmh: Double, unit: WindUnit): String {
        return when (unit) {
            WindUnit.KMH -> "${kmh.roundToInt()} km/h"
            WindUnit.MPH -> "${(kmh * 0.621371).roundToInt()} mph"
        }
    }

    fun formatPressure(hpa: Double, unit: PressureUnit): String {
        return when (unit) {
            PressureUnit.HPA -> "${hpa.roundToInt()} hPa"
            PressureUnit.INHG -> "%.2f in".format(hpa * 0.02952998)
        }
    }

    fun uvShortLabel(uv: Double): String {
        return when {
            uv >= 11.0 -> "Extreme"
            uv >= 8.0 -> "Very High"
            uv >= 6.0 -> "High"
            uv >= 3.0 -> "Moderate"
            else -> "Low"
        }
    }

    fun degToCompass(deg: Double): String {
        val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((deg % 360.0) + 360.0) % 360.0 / 45.0).roundToInt() % 8
        return dirs[idx]
    }

    fun beaufortDescription(kmh: Double): String {
        return when {
            kmh < 6 -> "Calm Air"
            kmh < 12 -> "Light Breeze"
            kmh < 20 -> "Gentle Breeze"
            kmh < 29 -> "Moderate Breeze"
            kmh < 39 -> "Fresh Breeze"
            kmh < 50 -> "Strong Breeze"
            kmh < 62 -> "Near Gale"
            kmh < 75 -> "Gale Force"
            else -> "Storm Force"
        }
    }

    fun rainIntensityLabel(intensity: RainIntensity): String {
        return when (intensity) {
            RainIntensity.NONE -> "Dry"
            RainIntensity.LIGHT -> "Light Rain"
            RainIntensity.MODERATE -> "Moderate Rain"
            RainIntensity.HEAVY -> "Heavy Rain"
        }
    }

    fun weatherIconFor(code: Int, isDay: Boolean = true): ImageVector {
        return when (code) {
            0 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
            1, 2 -> if (isDay) Icons.Rounded.WbCloudy else Icons.Rounded.Cloud
            3 -> Icons.Rounded.Cloud
            45, 48 -> Icons.Rounded.Air
            51, 53, 55, 56, 57, 61, 80 -> Icons.Rounded.Grain
            63, 65, 66, 67, 81, 82 -> Icons.Rounded.WaterDrop
            71, 73, 75, 77, 85, 86 -> Icons.Rounded.AcUnit
            95, 96, 99 -> Icons.Rounded.Thunderstorm
            else -> Icons.Rounded.WbCloudy
        }
    }

    fun weatherAccentColor(code: Int, isDay: Boolean = true): Color {
        return when (code) {
            0 -> if (isDay) Color(0xFFFFBE4D) else Color(0xFF9CC5FF)
            1, 2 -> Color(0xFF7CB8FF)
            3, 45, 48 -> Color(0xFFA2ACC4)
            51, 53, 55, 56, 57, 61, 80 -> Color(0xFF5AB2FF)
            63, 65, 66, 67, 81, 82 -> Color(0xFF38D39F)
            71, 73, 75, 77, 85, 86 -> Color(0xFFE0F4FF)
            95, 96, 99 -> Color(0xFFA78BFA)
            else -> Color(0xFF5AB2FF)
        }
    }
}
