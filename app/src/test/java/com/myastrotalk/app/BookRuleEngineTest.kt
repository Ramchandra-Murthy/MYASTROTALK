package com.myastrotalk.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BookRuleEngineTest {

    private val baseProfile = BirthProfile()

    private fun syntheticChart(
        ascendantRashiIndex: Int,
        planets: List<PlanetPosition>,
        tradition: AstroTradition = AstroTradition.VEDIC
    ): AstroChartResult {
        val numerology = NumerologyReport(6, 7, 5, 41, 1)
        val panchang = PanchangSummary("Purnima", "Friday", "Vishakha", "Siddha", "06:00", "19:05", "10:36 – 12:14")
        return AstroChartResult(
            profile = baseProfile,
            tradition = tradition,
            ayanamsa = AyanamsaSystem.LAHIRI,
            ayanamsaDegrees = 23.42,
            ascendantDegree = ascendantRashiIndex * 30.0 + 10.0,
            ascendantRashiIndex = ascendantRashiIndex,
            ascendantRashiName = "Sign$ascendantRashiIndex",
            houseCusps = (0 until 12).map { ((ascendantRashiIndex + it) % 12) * 30.0 },
            oppositeCuspErrorMax = 0.0,
            planets = planets,
            dashaPeriods = emptyList(),
            panchang = panchang,
            numerology = numerology
        )
    }

    private fun planet(
        name: String,
        shortCode: String,
        rashiIndex: Int,
        house: Int,
        tropicalLon: Double = rashiIndex * 30.0 + 12.0,
        siderealLon: Double = rashiIndex * 30.0 + 12.0
    ): PlanetPosition = PlanetPosition(
        name = name,
        shortCode = shortCode,
        tropicalLongitude = tropicalLon,
        siderealLongitude = siderealLon,
        rashiIndex = rashiIndex,
        rashiName = "Rashi$rashiIndex",
        degreeInRashi = 12.0,
        nakshatra = "Vishakha",
        pada = 3,
        house = house
    )

    @Test
    fun rashiLordsCoverAllTwelveSigns() {
        val expected = listOf(
            "Mars", "Venus", "Mercury", "Moon",
            "Sun", "Mercury", "Venus", "Mars",
            "Jupiter", "Saturn", "Saturn", "Jupiter"
        )
        for (i in 0..11) {
            assertEquals(expected[i], BookRuleEngine.rashiLordName(i))
        }
    }

    @Test
    fun houseLookupCoversHousesOneThroughTwelveWholeSign() {
        val chart = syntheticChart(ascendantRashiIndex = 6, planets = emptyList())
        for (h in 1..12) {
            assertEquals((6 + h - 1) % 12, BookRuleEngine.houseRashiIndex(chart, h))
        }
        assertEquals("Venus", BookRuleEngine.bhaveshaLordName(chart, 1))
        assertEquals("Moon", BookRuleEngine.bhaveshaLordName(chart, 10))
        assertEquals("Mercury", BookRuleEngine.bhaveshaLordName(chart, 9))
    }

    @Test
    fun invalidHouseNumbersZeroAndThirteenAreRejected() {
        val chart = syntheticChart(ascendantRashiIndex = 0, planets = emptyList())
        assertThrows(IllegalArgumentException::class.java) {
            BookRuleEngine.houseRashiIndex(chart, 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            BookRuleEngine.houseRashiIndex(chart, 13)
        }
    }

    @Test
    fun lagneshaKarmeshaAndBhagyadhipatiRulesEvaluateAccurately() {
        val vedicMatch = syntheticChart(
            ascendantRashiIndex = 0,
            planets = listOf(
                planet("Mars", "Ma", rashiIndex = 3, house = 4),
                planet("Saturn", "Sa", rashiIndex = 9, house = 10),
                planet("Jupiter", "Ju", rashiIndex = 8, house = 9),
                planet("Moon", "Mo", rashiIndex = 6, house = 7)
            )
        )
        val insights = BookRuleEngine.evaluate(vedicMatch)
        assertTrue(insights.any { it.title.startsWith("Lagnesha (1st Lord)") })
        assertTrue(insights.any { it.title.startsWith("Karmesha (10th Lord)") })
        assertTrue(insights.any { it.title.startsWith("Bhagyadhipati (9th Lord)") })
    }

    @Test
    fun westernTraditionExcludesVedicAndBhaveshaRules() {
        val western = syntheticChart(
            ascendantRashiIndex = 0,
            tradition = AstroTradition.WESTERN,
            planets = listOf(
                planet("Sun", "Su", rashiIndex = 2, house = 3, tropicalLon = 60.0),
                planet("Moon", "Mo", rashiIndex = 6, house = 7, tropicalLon = 180.0)
            )
        )
        val insights = BookRuleEngine.evaluate(western)
        assertFalse(insights.any { it.traditionTag.startsWith("Vedic") })
        assertTrue(insights.any { it.title == "Sun–Moon Angular / Trine Harmony" })
        assertTrue(insights.any { it.title == "Chaldean Compound Vibration & Life Path Resonance" })
    }
}
