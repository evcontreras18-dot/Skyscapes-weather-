package com.example.domain.model

enum class RainIntensity {
    NONE,
    LIGHT,
    MODERATE,
    HEAVY
}

enum class WeatherCategory {
    CLEAR,
    PARTLY_CLOUDY,
    OVERCAST,
    FOG,
    LIGHT_RAIN,
    MODERATE_RAIN,
    HEAVY_RAIN,
    THUNDERSTORM,
    SNOW
}

enum class ScenePreset(val label: String) {
    LIVE("Live"),
    CLEAR_DAY("Sunny"),
    CLOUDY("Cloudy"),
    WINDY("Windy"),
    LIGHT_RAIN("Light Rain"),
    HEAVY_RAIN("Heavy Rain"),
    THUNDERSTORM("Storm"),
    SNOW("Snow"),
    CLEAR_NIGHT("Clear Night")
}

enum class TempUnit(val symbol: String) {
    FAHRENHEIT("°F"),
    CELSIUS("°C")
}

enum class WindUnit(val symbol: String) {
    MPH("mph"),
    KMH("km/h")
}

enum class PressureUnit(val symbol: String) {
    INHG("in"),
    HPA("hPa")
}

data class AstronomyInfo(
    val moonPhaseName: String,
    val moonIlluminationPercent: Int,
    val moonPhaseCycle: Double,
    val moonrise: String,
    val moonset: String,
    val sunrise: String,
    val sunset: String,
    val nextMajorPhase: String,
    val sourceLabel: String
)

data class CurrentWeather(
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val humidityPercent: Int,
    val precipitationMm: Double,
    val rainMm: Double,
    val showersMm: Double,
    val snowfallCm: Double,
    val cloudCoverPercent: Int,
    val pressureHpa: Double,
    val windSpeedKmh: Double,
    val windDirectionDeg: Double,
    val windGustsKmh: Double,
    val visibilityMeters: Double,
    val uvIndex: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val category: WeatherCategory,
    val rainIntensity: RainIntensity,
    val isWindy: Boolean,
    val conditionLabel: String,
    val updatedAtEpochMs: Long,
    val dataSourceLabel: String = "Open-Meteo"
)

data class HourlyForecast(
    val timeIso: String,
    val hourLabel: String,
    val temperatureC: Double,
    val precipitationProb: Int,
    val precipitationMm: Double,
    val weatherCode: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Double,
    val isDay: Boolean
)

data class DailyForecast(
    val dateIso: String,
    val dayName: String,
    val dateLabel: String,
    val weatherCode: Int,
    val conditionLabel: String,
    val tempMaxC: Double,
    val tempMinC: Double,
    val precipitationProbMax: Int,
    val precipitationSumMm: Double,
    val windSpeedMaxKmh: Double,
    val windGustsMaxKmh: Double,
    val windDirectionDominantDeg: Double,
    val sunriseIso: String,
    val sunsetIso: String,
    val uvIndexMax: Double
)

data class RadarFrame(
    val timestampSec: Long,
    val tileUrlTemplate: String,
    val timeLabel: String,
    val isForecast: Boolean
)

data class WeatherBundle(
    val location: GeoLocation,
    val current: CurrentWeather,
    val astronomy: AstronomyInfo,
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>
)

data class GeoLocation(
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val isLiveGps: Boolean,
    val zipCode: String? = null
) {
    val displayTitle: String
        get() {
            val base = listOf(name, region.takeIf { it.isNotBlank() && it != name })
                .filterNotNull()
                .joinToString(", ")
                .ifBlank { "%.3f, %.3f".format(latitude, longitude) }
            return if (!zipCode.isNullOrBlank() && !base.contains(zipCode)) {
                "$base ($zipCode)"
            } else {
                base
            }
        }
}
