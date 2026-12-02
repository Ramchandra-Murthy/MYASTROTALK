package com.myastrotalk.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import kotlin.math.abs
import kotlin.math.sin

class WesternVedicAstroEngineTest {

    private val mumbaiNoonProfile = BirthProfile(
        fullName = "Ramchandra Sham Murthy",
        year = 1969,
        month = 5,
        day = 30,
        hour = 12,
        minute = 0,
        utcOffsetHours = 5.5,
        placeName = "Mumbai, India",
        latitude = 19.0760,
        longitude = 72.8777
    )

    @Test
    fun keplerEquationConvergesAcrossEccentricitiesAndAnomalies() {
        val eccentricities = listOf(0.0, 0.0167, 0.0934, 0.2056, 0.75, 0.92)
        val anomalies = listOf(-3.1, -1.57, -0.45, 0.0, 0.78, 2.35, 3.1)

        for (e in eccentricities) {
            for (m in anomalies) {
                val eSolved = WesternVedicAstroEngine.solveKeplerEquation(m, e)
                val reconstructedM = eSolved - e * sin(eSolved)
                val residual = abs(wrappedAngleDiff(reconstructedM, m))
                assertFalse(eSolved.isNaN() || eSolved.isInfinite())
                assertTrue("Residual $residual too large for e=$e, M=$m", residual < 1e-10)
            }
        }
    }

    @Test
    fun signedAngularDeltaHandlesZeroCrossingAndRetrograde() {
        assertEquals(1.0, WesternVedicAstroEngine.signedAngularDelta(0.5, 359.5), 1e-9)
        assertEquals(-1.0, WesternVedicAstroEngine.signedAngularDelta(359.5, 0.5), 1e-9)
    }

    @Test
    fun mumbaiEquatorialAndLeapYearSolarDaylightIsNormal() {
        val mumbai = WesternVedicAstroEngine.computeSolarDaylight(1969, 5, 30, 19.0760, 72.8777, 5.5)
        assertTrue(mumbai is SolarDaylightResult.Normal)

        val equator = WesternVedicAstroEngine.computeSolarDaylight(2026, 3, 20, 0.0, 0.0, 0.0)
        assertTrue(equator is SolarDaylightResult.Normal)

        val leapDay = WesternVedicAstroEngine.computeSolarDaylight(2024, 2, 29, 19.0760, 72.8777, 5.5)
        assertTrue(leapDay is SolarDaylightResult.Normal)
    }

    @Test
    fun arcticAndAntarcticPolarDayAndNightAreDetected() {
        val arcticSummer = WesternVedicAstroEngine.computeSolarDaylight(2026, 6, 21, 69.6492, 18.9553, 2.0)
        assertEquals(SolarDaylightResult.PolarDay, arcticSummer)

        val arcticWinter = WesternVedicAstroEngine.computeSolarDaylight(2026, 12, 21, 69.6492, 18.9553, 1.0)
        assertEquals(SolarDaylightResult.PolarNight, arcticWinter)

        val antarcticSummer = WesternVedicAstroEngine.computeSolarDaylight(2026, 12, 21, -77.8419, 166.6863, 13.0)
        assertEquals(SolarDaylightResult.PolarDay, antarcticSummer)

        val antarcticWinter = WesternVedicAstroEngine.computeSolarDaylight(2026, 6, 21, -77.8419, 166.6863, 12.0)
        assertEquals(SolarDaylightResult.PolarNight, antarcticWinter)
    }

    @Test
    fun exactGeographicPolesAreHandledWithoutDivisionByZero() {
        val northPoleSummer = WesternVedicAstroEngine.computeSolarDaylight(2026, 6, 21, 90.0, 0.0, 0.0)
        assertEquals(SolarDaylightResult.PolarDay, northPoleSummer)

        val southPoleWinter = WesternVedicAstroEngine.computeSolarDaylight(2026, 6, 21, -90.0, 0.0, 0.0)
        assertEquals(SolarDaylightResult.PolarNight, southPoleWinter)
    }

    @Test
    fun invalidCoordinatesAndUtcOffsetsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            WesternVedicAstroEngine.computeSolarDaylight(2026, 5, 30, 91.0, 72.0, 5.5)
        }
        assertThrows(IllegalArgumentException::class.java) {
            WesternVedicAstroEngine.computeSolarDaylight(2026, 5, 30, 19.0, 185.0, 5.5)
        }
        assertThrows(IllegalArgumentException::class.java) {
            WesternVedicAstroEngine.computeSolarDaylight(2026, 5, 30, 19.0, 72.0, 18.0)
        }
    }

    @Test
    fun rahuKaalAcrossAllSevenWeekdaysAndEdgeIntervals() {
        val weekdays = listOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
        )
        weekdays.forEach { dow ->
            val window = WesternVedicAstroEngine.computeRahuKaalWindow(dow, 6.0, 18.0)
            assertTrue("Expected time window for $dow, got $window", window.contains("–"))
            assertFalse(window.startsWith("N/A"))
        }

        val midnightCrossing = WesternVedicAstroEngine.computeRahuKaalWindow(DayOfWeek.SUNDAY, 20.0, 4.0)
        assertTrue(midnightCrossing.contains("–"))

        val zeroSpan = WesternVedicAstroEngine.computeRahuKaalWindow(DayOfWeek.MONDAY, 12.0, 12.0)
        assertTrue(zeroSpan.startsWith("N/A"))
    }

    @Test
    fun ayanamsaAndNumerologyChecks() {
        val lahiri = WesternVedicAstroEngine.calculateChart(mumbaiNoonProfile, AstroTradition.VEDIC, AyanamsaSystem.LAHIRI, 2026)
        val kp = WesternVedicAstroEngine.calculateChart(mumbaiNoonProfile, AstroTradition.VEDIC, AyanamsaSystem.KP, 2026)
        val raman = WesternVedicAstroEngine.calculateChart(mumbaiNoonProfile, AstroTradition.VEDIC, AyanamsaSystem.RAMAN, 2026)

        assertEquals(lahiri.ayanamsaDegrees - 0.1008, kp.ayanamsaDegrees, 1e-9)
        assertEquals(lahiri.ayanamsaDegrees - 1.4464, raman.ayanamsaDegrees, 1e-9)
        assertEquals(6, lahiri.numerology.pythagoreanLifePath)
    }

    private fun wrappedAngleDiff(a: Double, b: Double): Double {
        val twoPi = 2.0 * Math.PI
        var d = (a - b + Math.PI) % twoPi
        if (d < 0.0) d += twoPi
        return d - Math.PI
    }
}
