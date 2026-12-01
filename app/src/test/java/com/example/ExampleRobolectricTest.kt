package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.remote.AstronomyCalculator
import com.example.data.remote.UsnoClosestPhaseDto
import com.example.data.remote.UsnoDataDto
import com.example.data.remote.UsnoOneDayResponse
import com.example.data.remote.UsnoPhenomenonDto
import com.example.data.remote.UsnoPropertiesDto
import com.example.data.remote.WeatherMappers
import com.example.domain.model.RainIntensity
import com.example.domain.model.WeatherCategory
import com.example.ui.map3d.Camera3D
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("SkyScape", appName)
    }

    @Test
    fun `rain intensity distinguishes light vs heavy rain`() {
        assertEquals(RainIntensity.NONE, WeatherMappers.resolveRainIntensity(0, 0.0, 0.0))
        assertEquals(RainIntensity.LIGHT, WeatherMappers.resolveRainIntensity(61, 1.0, 1.0))
        assertEquals(RainIntensity.MODERATE, WeatherMappers.resolveRainIntensity(63, 4.0, 4.0))
        assertEquals(RainIntensity.HEAVY, WeatherMappers.resolveRainIntensity(65, 12.5, 12.5))
        assertEquals(
            WeatherCategory.THUNDERSTORM,
            WeatherMappers.resolveCategory(95, 100, RainIntensity.HEAVY)
        )
    }

    @Test
    fun `astronomy mapper parses usno moon phase and fallback ephemeris`() {
        val usno = UsnoOneDayResponse(
            properties = UsnoPropertiesDto(
                data = UsnoDataDto(
                    curphase = "Waning Gibbous",
                    fracillum = "64%",
                    closestphase = UsnoClosestPhaseDto("Last Quarter", "Dec 4, 2026", "14:10"),
                    sundata = listOf(UsnoPhenomenonDto("Rise", "07:05"), UsnoPhenomenonDto("Set", "16:50")),
                    moondata = listOf(UsnoPhenomenonDto("Rise", "22:18"), UsnoPhenomenonDto("Set", "11:42"))
                )
            )
        )
        val mapped = WeatherMappers.mapAstronomy(usno, "", "")
        assertEquals("Waning Gibbous", mapped.moonPhaseName)
        assertEquals(64, mapped.moonIlluminationPercent)
        assertEquals("22:18", mapped.moonrise)
        assertEquals("USNO Observatory", mapped.sourceLabel)

        val fallback = AstronomyCalculator.computeFallbackAstronomy(LocalDate.of(2026, 12, 1))
        assertTrue(fallback.moonIlluminationPercent in 0..100)
        assertTrue(fallback.moonPhaseName.isNotBlank())
    }

    @Test
    fun `3d camera projects height upward and maintains positive depth`() {
        val cam = Camera3D(
            yawRad = -0.4f,
            pitchRad = 0.7f,
            zoom = 1.0f,
            centerX = 500f,
            centerY = 600f,
            baseScale = 1000f
        )
        val ground = cam.project(0f, 0f, 0f)
        val roof = cam.project(0f, 0f, 50f)
        assertTrue(roof.sy < ground.sy)
        assertTrue(ground.depth > 100f)
    }

    @Test
    fun `pressure formatting and hourly insight match expected formats`() {
        val inHg = com.example.ui.components.WeatherUiUtils.formatPressure(
            1006.1,
            com.example.domain.model.PressureUnit.INHG
        )
        assertEquals("29.71 in", inHg)

        val hPa = com.example.ui.components.WeatherUiUtils.formatPressure(
            1006.1,
            com.example.domain.model.PressureUnit.HPA
        )
        assertEquals("1006 hPa", hPa)

        val base = com.example.domain.model.CurrentWeather(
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
        val cloudy = WeatherMappers.applyScenePreset(base, com.example.domain.model.ScenePreset.CLOUDY)
        assertEquals("Cloudy", cloudy.conditionLabel)
        assertEquals(RainIntensity.NONE, cloudy.rainIntensity)

        val insight = WeatherMappers.buildHourlyInsight(
            base,
            listOf(
                com.example.domain.model.HourlyForecast("2026-12-01T10:00", "Now", 14.0, 90, 4.0, 65, 30.0, 220.0, false),
                com.example.domain.model.HourlyForecast("2026-12-01T11:00", "11AM", 14.0, 80, 3.0, 63, 28.0, 220.0, false),
                com.example.domain.model.HourlyForecast("2026-12-01T12:00", "12PM", 15.0, 10, 0.0, 3, 18.0, 220.0, true)
            )
        )
        assertEquals("Rain will continue for the next 2 hours", insight)
    }
}

