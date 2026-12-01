package com.example.data.remote

import com.example.domain.model.AstronomyInfo
import com.example.domain.model.CurrentWeather
import com.example.domain.model.DailyForecast
import com.example.domain.model.GeoLocation
import com.example.domain.model.HourlyForecast
import com.example.domain.model.RainIntensity
import com.example.domain.model.ScenePreset
import com.example.domain.model.WeatherBundle
import com.example.domain.model.WeatherCategory
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object WeatherMappers {

    private val isoDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val isoDateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME
    private val dayNameFormatter = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
    private val monthDayFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    private val hourFormatter = DateTimeFormatter.ofPattern("ha", Locale.getDefault())

    fun mapForecastResponse(
        response: OpenMeteoForecastResponse,
        location: GeoLocation,
        usnoResponse: UsnoOneDayResponse? = null
    ): WeatherBundle {
        val c = response.current
        val code = c?.weatherCode ?: 0
        val precip = c?.precipitation ?: 0.0
        val rain = c?.rain ?: precip
        val showers = c?.showers ?: 0.0
        val windSpeed = c?.windSpeed10m ?: 0.0
        val windGusts = c?.windGusts10m ?: windSpeed
        val isDay = (c?.isDay ?: 1) == 1
        val cloudCover = c?.cloudCover ?: 0

        val rainIntensity = resolveRainIntensity(code, precip, rain + showers)
        val category = resolveCategory(code, cloudCover, rainIntensity)

        val currentHourTime = c?.time?.take(13)
        val hourlyTimes = response.hourly?.time.orEmpty()
        val matchedIdx = hourlyTimes.indexOfFirst { it.startsWith(currentHourTime ?: "") }
            .takeIf { it >= 0 } ?: 0

        val currentVisibility = response.hourly?.visibility?.getOrNull(matchedIdx) ?: 10000.0
        val currentUv = response.hourly?.uvIndex?.getOrNull(matchedIdx) ?: 0.0

        val currentWeather = CurrentWeather(
            temperatureC = c?.temperature2m ?: 20.0,
            apparentTemperatureC = c?.apparentTemperature ?: (c?.temperature2m ?: 20.0),
            humidityPercent = c?.relativeHumidity2m ?: 50,
            precipitationMm = precip,
            rainMm = rain,
            showersMm = showers,
            snowfallCm = c?.snowfall ?: 0.0,
            cloudCoverPercent = cloudCover,
            pressureHpa = c?.surfacePressure ?: 1013.0,
            windSpeedKmh = windSpeed,
            windDirectionDeg = c?.windDirection10m ?: 0.0,
            windGustsKmh = windGusts,
            visibilityMeters = currentVisibility,
            uvIndex = currentUv,
            weatherCode = code,
            isDay = isDay,
            category = category,
            rainIntensity = rainIntensity,
            isWindy = windSpeed >= 24.0 || windGusts >= 35.0,
            conditionLabel = wmoConditionLabel(code, rainIntensity, windSpeed),
            updatedAtEpochMs = System.currentTimeMillis(),
            dataSourceLabel = "Open-Meteo"
        )

        val hourlyList = buildList {
            val h = response.hourly ?: return@buildList
            val times = h.time.orEmpty()
            val startIdx = matchedIdx.coerceAtLeast(0)
            val endIdx = (startIdx + 24).coerceAtMost(times.size)
            for (i in startIdx until endIdx) {
                val timeIso = times[i]
                add(
                    HourlyForecast(
                        timeIso = timeIso,
                        hourLabel = if (i == startIdx) "Now" else formatHour(timeIso),
                        temperatureC = h.temperature2m?.getOrNull(i) ?: currentWeather.temperatureC,
                        precipitationProb = h.precipitationProbability?.getOrNull(i) ?: 0,
                        precipitationMm = h.precipitation?.getOrNull(i) ?: 0.0,
                        weatherCode = h.weatherCode?.getOrNull(i) ?: code,
                        windSpeedKmh = h.windSpeed10m?.getOrNull(i) ?: 0.0,
                        windDirectionDeg = h.windDirection10m?.getOrNull(i) ?: 0.0,
                        isDay = (h.isDay?.getOrNull(i) ?: 1) == 1
                    )
                )
            }
        }

        val dailyList = buildList {
            val d = response.daily ?: return@buildList
            val dates = d.time.orEmpty()
            for (i in dates.indices) {
                val dateIso = dates[i]
                val dCode = d.weatherCode?.getOrNull(i) ?: 0
                val dPrecipSum = d.precipitationSum?.getOrNull(i) ?: 0.0
                val dWindMax = d.windSpeed10mMax?.getOrNull(i) ?: 0.0
                val dRainInt = resolveRainIntensity(dCode, dPrecipSum / 6.0, dPrecipSum / 6.0)
                add(
                    DailyForecast(
                        dateIso = dateIso,
                        dayName = if (i == 0) "Today" else formatDayName(dateIso),
                        dateLabel = formatMonthDay(dateIso),
                        weatherCode = dCode,
                        conditionLabel = wmoConditionLabel(dCode, dRainInt, dWindMax),
                        tempMaxC = d.temperature2mMax?.getOrNull(i) ?: 22.0,
                        tempMinC = d.temperature2mMin?.getOrNull(i) ?: 14.0,
                        precipitationProbMax = d.precipitationProbabilityMax?.getOrNull(i) ?: 0,
                        precipitationSumMm = dPrecipSum,
                        windSpeedMaxKmh = dWindMax,
                        windGustsMaxKmh = d.windGusts10mMax?.getOrNull(i) ?: dWindMax,
                        windDirectionDominantDeg = d.windDirection10mDominant?.getOrNull(i) ?: 0.0,
                        sunriseIso = d.sunrise?.getOrNull(i).orEmpty(),
                        sunsetIso = d.sunset?.getOrNull(i).orEmpty(),
                        uvIndexMax = d.uvIndexMax?.getOrNull(i) ?: 0.0
                    )
                )
            }
        }

        val todayDaily = dailyList.firstOrNull()
        val astronomy = mapAstronomy(
            usnoResponse = usnoResponse,
            sunriseIso = todayDaily?.sunriseIso.orEmpty(),
            sunsetIso = todayDaily?.sunsetIso.orEmpty()
        )

        return WeatherBundle(
            location = location,
            current = currentWeather,
            astronomy = astronomy,
            hourly = hourlyList,
            daily = dailyList
        )
    }

    fun mapAstronomy(
        usnoResponse: UsnoOneDayResponse?,
        sunriseIso: String,
        sunsetIso: String
    ): AstronomyInfo {
        val fallback = AstronomyCalculator.computeFallbackAstronomy(
            sunrise = sunriseIso,
            sunset = sunsetIso
        )
        val data = usnoResponse?.properties?.data ?: return fallback
        val phaseName = data.curphase?.takeIf { it.isNotBlank() } ?: fallback.moonPhaseName
        val illumPercent = data.fracillum
            ?.replace("%", "")
            ?.trim()
            ?.toIntOrNull()
            ?: fallback.moonIlluminationPercent
        val cycle = AstronomyCalculator.cycleFromPhaseNameAndIllum(phaseName, illumPercent)

        val moonrise = data.moondata?.firstOrNull { it.phen.equals("Rise", true) }?.time ?: "—"
        val moonset = data.moondata?.firstOrNull { it.phen.equals("Set", true) }?.time ?: "—"
        val sunrise = data.sundata?.firstOrNull { it.phen.equals("Rise", true) }?.time
            ?: fallback.sunrise
        val sunset = data.sundata?.firstOrNull { it.phen.equals("Set", true) }?.time
            ?: fallback.sunset

        val closest = data.closestphase?.let { cp ->
            val p = cp.phase.orEmpty()
            val d = cp.date.orEmpty()
            if (p.isNotBlank() && d.isNotBlank()) "$p • $d" else fallback.nextMajorPhase
        } ?: fallback.nextMajorPhase

        return AstronomyInfo(
            moonPhaseName = phaseName,
            moonIlluminationPercent = illumPercent,
            moonPhaseCycle = cycle,
            moonrise = moonrise,
            moonset = moonset,
            sunrise = sunrise,
            sunset = sunset,
            nextMajorPhase = closest,
            sourceLabel = "USNO Observatory"
        )
    }

    fun resolveRainIntensity(code: Int, precipMm: Double, rainMm: Double): RainIntensity {
        val activeMm = maxOf(precipMm, rainMm)
        return when {
            code in listOf(65, 67, 82, 95, 96, 99) || activeMm >= 7.5 -> RainIntensity.HEAVY
            code in listOf(63, 81) || activeMm in 2.5..7.49 -> RainIntensity.MODERATE
            code in listOf(51, 53, 55, 56, 57, 61, 66, 80) || activeMm in 0.05..2.49 -> RainIntensity.LIGHT
            else -> RainIntensity.NONE
        }
    }

    fun resolveCategory(code: Int, cloudCover: Int, rainIntensity: RainIntensity): WeatherCategory {
        return when {
            code in listOf(95, 96, 99) -> WeatherCategory.THUNDERSTORM
            code in listOf(71, 73, 75, 77, 85, 86) -> WeatherCategory.SNOW
            rainIntensity == RainIntensity.HEAVY -> WeatherCategory.HEAVY_RAIN
            rainIntensity == RainIntensity.MODERATE -> WeatherCategory.MODERATE_RAIN
            rainIntensity == RainIntensity.LIGHT -> WeatherCategory.LIGHT_RAIN
            code in listOf(45, 48) -> WeatherCategory.FOG
            code == 3 || cloudCover >= 80 -> WeatherCategory.OVERCAST
            code in listOf(1, 2) || cloudCover in 25..79 -> WeatherCategory.PARTLY_CLOUDY
            else -> WeatherCategory.CLEAR
        }
    }

    fun wmoConditionLabel(code: Int, rainIntensity: RainIntensity, windSpeedKmh: Double): String {
        val base = when (code) {
            0 -> "Clear Sky"
            1 -> "Mainly Clear"
            2 -> "Partly Cloudy"
            3 -> "Overcast"
            45, 48 -> "Foggy"
            51, 53, 55 -> "Light Drizzle"
            56, 57 -> "Freezing Drizzle"
            61 -> "Light Rain"
            63 -> "Moderate Rain"
            65 -> "Heavy Rain"
            66, 67 -> "Freezing Rain"
            71 -> "Light Snow"
            73 -> "Snowfall"
            75, 77 -> "Heavy Snow"
            80 -> "Light Showers"
            81 -> "Rain Showers"
            82 -> "Heavy Downpour"
            85, 86 -> "Snow Showers"
            95 -> "Thunderstorm"
            96, 99 -> "Severe Storm"
            else -> when (rainIntensity) {
                RainIntensity.HEAVY -> "Heavy Rain"
                RainIntensity.MODERATE -> "Moderate Rain"
                RainIntensity.LIGHT -> "Light Rain"
                RainIntensity.NONE -> "Fair"
            }
        }
        return if (windSpeedKmh >= 32.0 && rainIntensity == RainIntensity.NONE && code !in 95..99) {
            "$base & Windy"
        } else {
            base
        }
    }

    fun applyScenePreset(base: CurrentWeather, preset: ScenePreset): CurrentWeather {
        return when (preset) {
            ScenePreset.LIVE -> base
            ScenePreset.CLEAR_DAY -> base.copy(
                weatherCode = 0,
                isDay = true,
                cloudCoverPercent = 10,
                precipitationMm = 0.0,
                rainMm = 0.0,
                windSpeedKmh = 9.0,
                windGustsKmh = 14.0,
                category = WeatherCategory.CLEAR,
                rainIntensity = RainIntensity.NONE,
                isWindy = false,
                conditionLabel = "Sunny"
            )
            ScenePreset.CLOUDY -> base.copy(
                weatherCode = 3,
                isDay = true,
                cloudCoverPercent = 90,
                precipitationMm = 0.0,
                rainMm = 0.0,
                windSpeedKmh = 15.0,
                windGustsKmh = 22.0,
                category = WeatherCategory.OVERCAST,
                rainIntensity = RainIntensity.NONE,
                isWindy = false,
                conditionLabel = "Cloudy"
            )
            ScenePreset.WINDY -> base.copy(
                weatherCode = 2,
                isDay = true,
                cloudCoverPercent = 45,
                precipitationMm = 0.0,
                rainMm = 0.0,
                windSpeedKmh = 48.0,
                windGustsKmh = 68.0,
                category = WeatherCategory.PARTLY_CLOUDY,
                rainIntensity = RainIntensity.NONE,
                isWindy = true,
                conditionLabel = "Windy"
            )
            ScenePreset.LIGHT_RAIN -> base.copy(
                weatherCode = 61,
                isDay = true,
                cloudCoverPercent = 78,
                precipitationMm = 1.2,
                rainMm = 1.2,
                windSpeedKmh = 14.0,
                windGustsKmh = 20.0,
                category = WeatherCategory.LIGHT_RAIN,
                rainIntensity = RainIntensity.LIGHT,
                isWindy = false,
                conditionLabel = "Light Rain"
            )
            ScenePreset.HEAVY_RAIN -> base.copy(
                weatherCode = 65,
                isDay = false,
                cloudCoverPercent = 96,
                precipitationMm = 14.5,
                rainMm = 14.5,
                windSpeedKmh = 38.6,
                windGustsKmh = 54.0,
                category = WeatherCategory.HEAVY_RAIN,
                rainIntensity = RainIntensity.HEAVY,
                isWindy = true,
                conditionLabel = "Heavy Rain"
            )
            ScenePreset.THUNDERSTORM -> base.copy(
                weatherCode = 95,
                isDay = false,
                cloudCoverPercent = 100,
                precipitationMm = 22.0,
                rainMm = 22.0,
                windSpeedKmh = 54.0,
                windGustsKmh = 78.0,
                category = WeatherCategory.THUNDERSTORM,
                rainIntensity = RainIntensity.HEAVY,
                isWindy = true,
                conditionLabel = "Storm"
            )
            ScenePreset.SNOW -> base.copy(
                weatherCode = 73,
                isDay = true,
                cloudCoverPercent = 88,
                precipitationMm = 2.4,
                rainMm = 0.0,
                snowfallCm = 3.2,
                windSpeedKmh = 18.0,
                windGustsKmh = 26.0,
                category = WeatherCategory.SNOW,
                rainIntensity = RainIntensity.NONE,
                isWindy = false,
                conditionLabel = "Snowfall"
            )
            ScenePreset.CLEAR_NIGHT -> base.copy(
                weatherCode = 0,
                isDay = false,
                cloudCoverPercent = 8,
                precipitationMm = 0.0,
                rainMm = 0.0,
                windSpeedKmh = 7.0,
                windGustsKmh = 11.0,
                category = WeatherCategory.CLEAR,
                rainIntensity = RainIntensity.NONE,
                isWindy = false,
                conditionLabel = "Clear Night"
            )
        }
    }

    fun buildHourlyInsight(current: CurrentWeather, hourly: List<HourlyForecast>): String {
        val nextSix = hourly.take(6)
        if (current.rainIntensity != RainIntensity.NONE) {
            val wetHours = nextSix.drop(1).takeWhile { it.precipitationProb >= 40 || it.precipitationMm >= 0.1 }.size
            return when {
                wetHours >= 4 -> "Rain will continue for the next several hours"
                wetHours >= 1 -> "Rain will continue for the next ${wetHours + 1} hours"
                else -> "Rain easing up within the next hour"
            }
        }
        val upcomingWet = nextSix.drop(1).firstOrNull { it.precipitationProb >= 50 || it.precipitationMm >= 0.3 }
        if (upcomingWet != null) {
            return "Rain expected around ${upcomingWet.hourLabel} (${upcomingWet.precipitationProb}% chance)"
        }
        if (current.isWindy) {
            return "Breezy conditions continuing across your area"
        }
        return if (current.isDay) {
            "Dry conditions expected over the next 6 hours"
        } else {
            "Calm & dry skies continuing tonight"
        }
    }

    private fun formatHour(iso: String): String {
        return try {
            LocalDateTime.parse(iso, isoDateTimeFormatter).format(hourFormatter)
        } catch (_: Exception) {
            iso.substringAfter("T").take(5)
        }
    }

    private fun formatDayName(iso: String): String {
        return try {
            LocalDate.parse(iso, isoDateFormatter).format(dayNameFormatter)
        } catch (_: Exception) {
            iso
        }
    }

    private fun formatMonthDay(iso: String): String {
        return try {
            LocalDate.parse(iso, isoDateFormatter).format(monthDayFormatter)
        } catch (_: Exception) {
            ""
        }
    }
}
