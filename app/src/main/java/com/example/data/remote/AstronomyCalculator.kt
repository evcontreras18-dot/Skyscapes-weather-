package com.example.data.remote

import com.example.domain.model.AstronomyInfo
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

object AstronomyCalculator {

    // Known astronomical New Moon epoch: 2000-01-06 18:14 UTC (Julian Day 2451550.26)
    private const val SYNODIC_MONTH_DAYS = 29.530588853
    private val KNOWN_NEW_MOON = LocalDate.of(2000, 1, 6)

    fun computeFallbackAstronomy(
        date: LocalDate = LocalDate.now(ZoneOffset.UTC),
        sunrise: String = "",
        sunset: String = ""
    ): AstronomyInfo {
        val daysSince = ChronoUnit.DAYS.between(KNOWN_NEW_MOON, date).toDouble() + 0.5
        val cycle = ((daysSince % SYNODIC_MONTH_DAYS) + SYNODIC_MONTH_DAYS) % SYNODIC_MONTH_DAYS / SYNODIC_MONTH_DAYS
        val illum = ((1.0 - cos(cycle * 2.0 * PI)) * 0.5 * 100.0).roundToInt().coerceIn(0, 100)
        val phaseName = phaseNameFromCycle(cycle)
        val nextPhase = nextMajorPhaseFromCycle(cycle, date)

        return AstronomyInfo(
            moonPhaseName = phaseName,
            moonIlluminationPercent = illum,
            moonPhaseCycle = cycle,
            moonrise = "—",
            moonset = "—",
            sunrise = sunrise.substringAfter("T").ifBlank { "—" },
            sunset = sunset.substringAfter("T").ifBlank { "—" },
            nextMajorPhase = nextPhase,
            sourceLabel = "Ephemeris"
        )
    }

    fun cycleFromPhaseNameAndIllum(phaseName: String, illumPercent: Int): Double {
        val norm = phaseName.lowercase()
        val frac = (illumPercent.coerceIn(0, 100) / 100.0)
        return when {
            "new" in norm -> 0.0
            "full" in norm -> 0.5
            "first" in norm -> 0.25
            "last" in norm || "third" in norm -> 0.75
            "waxing crescent" in norm -> (0.0 + frac * 0.5).coerceIn(0.02, 0.23)
            "waxing gibbous" in norm -> (0.25 + (frac - 0.5).coerceAtLeast(0.0) * 0.5).coerceIn(0.27, 0.48)
            "waning gibbous" in norm -> (0.5 + (1.0 - frac) * 0.5).coerceIn(0.52, 0.73)
            "waning crescent" in norm -> (0.75 + (0.5 - frac).coerceAtLeast(0.0) * 0.5).coerceIn(0.77, 0.98)
            else -> frac * 0.5
        }
    }

    fun phaseNameFromCycle(cycle: Double): String {
        val c = ((cycle % 1.0) + 1.0) % 1.0
        return when {
            c < 0.03 || c >= 0.97 -> "New Moon"
            c < 0.22 -> "Waxing Crescent"
            c < 0.28 -> "First Quarter"
            c < 0.47 -> "Waxing Gibbous"
            c < 0.53 -> "Full Moon"
            c < 0.72 -> "Waning Gibbous"
            c < 0.78 -> "Last Quarter"
            else -> "Waning Crescent"
        }
    }

    private fun nextMajorPhaseFromCycle(cycle: Double, date: LocalDate): String {
        val milestones = listOf(
            0.25 to "First Quarter",
            0.50 to "Full Moon",
            0.75 to "Last Quarter",
            1.00 to "New Moon"
        )
        val next = milestones.firstOrNull { it.first > cycle + 0.02 } ?: (1.25 to "First Quarter")
        val daysUntil = ((next.first - cycle) * SYNODIC_MONTH_DAYS).roundToInt().coerceAtLeast(1)
        val targetDate = date.plusDays(daysUntil.toLong())
        return "${next.second} • ${targetDate.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }} ${targetDate.dayOfMonth}"
    }
}
