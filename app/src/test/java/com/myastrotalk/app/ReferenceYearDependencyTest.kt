package com.myastrotalk.app

import kotlin.math.ceil
import kotlin.math.floor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ReferenceYearDependencyTest {

    private val profile = BirthProfile(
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

    private fun calculate(referenceYear: Int) = WesternVedicAstroEngine.calculateChart(
        profile = profile,
        tradition = AstroTradition.VEDIC,
        ayanamsa = AyanamsaSystem.LAHIRI,
        referenceYear = referenceYear
    )

    @Test
    fun referenceYearChangesYearDependentOutputAndRemainsDeterministic() {
        val chart2026 = calculate(2026)
        val repeatedChart2026 = calculate(2026)
        val chart2027 = calculate(2027)

        assertEquals(chart2026, repeatedChart2026)
        assertEquals(9, chart2026.numerology.personalYear)
        assertEquals(1, chart2027.numerology.personalYear)
        assertNotEquals(
            chart2026.numerology.personalYear,
            chart2027.numerology.personalYear
        )
    }

    @Test
    fun referenceYearChangesCurrentMahadashaAcrossAnActualPeriodBoundary() {
        val baseline = calculate(2026)
        val boundary = baseline.dashaPeriods.dropLast(1)
            .first { period -> floor(period.endYear) < ceil(period.endYear) ||
                period.endYear == floor(period.endYear) }
            .endYear

        var beforeYear = floor(boundary).toInt()
        var afterYear = ceil(boundary).toInt()
        if (beforeYear == afterYear) {
            beforeYear -= 1
            afterYear += 1
        }

        val before = calculate(beforeYear).dashaPeriods.filter { it.isCurrent }
        val after = calculate(afterYear).dashaPeriods.filter { it.isCurrent }

        assertEquals("Expected one current Mahadasha before boundary", 1, before.size)
        assertEquals("Expected one current Mahadasha after boundary", 1, after.size)
        assertNotEquals(before.single().lord, after.single().lord)
    }

    @Test
    fun referenceYearDoesNotChangePlanetaryLongitudesOrHouseCusps() {
        val chart2026 = calculate(2026)
        val chart2027 = calculate(2027)

        assertEquals(
            chart2026.planets.map { it.tropicalLongitude },
            chart2027.planets.map { it.tropicalLongitude }
        )
        assertEquals(
            chart2026.planets.map { it.siderealLongitude },
            chart2027.planets.map { it.siderealLongitude }
        )
        assertEquals(chart2026.houseCusps, chart2027.houseCusps)
    }
}
