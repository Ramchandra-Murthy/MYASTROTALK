package com.myastrotalk.app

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

    @Test
    fun referenceYearChangesYearDependentOutputAndRemainsDeterministic() {
        val chart2026 = WesternVedicAstroEngine.calculateChart(
            profile = profile,
            tradition = AstroTradition.VEDIC,
            ayanamsa = AyanamsaSystem.LAHIRI,
            referenceYear = 2026
        )
        val repeatedChart2026 = WesternVedicAstroEngine.calculateChart(
            profile = profile,
            tradition = AstroTradition.VEDIC,
            ayanamsa = AyanamsaSystem.LAHIRI,
            referenceYear = 2026
        )
        val chart2027 = WesternVedicAstroEngine.calculateChart(
            profile = profile,
            tradition = AstroTradition.VEDIC,
            ayanamsa = AyanamsaSystem.LAHIRI,
            referenceYear = 2027
        )

        assertEquals(chart2026, repeatedChart2026)
        assertEquals(9, chart2026.numerology.personalYear)
        assertEquals(1, chart2027.numerology.personalYear)
        assertNotEquals(
            chart2026.numerology.personalYear,
            chart2027.numerology.personalYear
        )
    }
}
