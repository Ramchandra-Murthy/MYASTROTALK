package com.myastrotalk.domain

import com.myastrotalk.app.AstroTradition
import com.myastrotalk.app.AyanamsaSystem
import com.myastrotalk.app.BirthProfile
import com.myastrotalk.domain.model.ChartSnapshot
import com.myastrotalk.domain.model.MappedPlanetPlacement
import com.myastrotalk.domain.model.PanchaMahapurushaYogaEngine
import com.myastrotalk.domain.model.Planet
import com.myastrotalk.domain.model.YogaDignity
import com.myastrotalk.domain.model.ZodiacSign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AstroNumerologyCoordinatorTest {
    private val profile = BirthProfile(
        fullName = "Sample Profile",
        year = 1992,
        month = 10,
        day = 13,
        hour = 9,
        minute = 15,
        utcOffsetHours = 5.5,
        placeName = "Mumbai, India",
        latitude = 19.0760,
        longitude = 72.8777
    )

    private fun vedicSnapshotWithMarsInCapricornHouse7(): ChartSnapshot {
        val mars = MappedPlanetPlacement(
            planet = Planet.MARS,
            rawName = "Mars",
            shortCode = "MA",
            activeLongitude = 282.0,
            tropicalLongitude = 305.72,
            siderealLongitude = 282.0,
            sign = ZodiacSign.CAPRICORN,
            rashiIndex = ZodiacSign.CAPRICORN.rashiIndex,
            degreeInRashi = 12.0,
            nakshatra = "Shravana",
            pada = 1,
            house = 7,
            isRetrograde = false
        )
        return ChartSnapshot(
            tradition = AstroTradition.VEDIC,
            ayanamsa = AyanamsaSystem.LAHIRI,
            ayanamsaDegrees = 23.72,
            ascendantDegree = 10.0,
            ascendantRashiIndex = ZodiacSign.CANCER.rashiIndex,
            ascendantSign = ZodiacSign.CANCER,
            placements = listOf(mars),
            unmappedPlanets = emptyList(),
            houseToPlanets = mapOf(7 to listOf(Planet.MARS)),
            signToPlanets = mapOf(ZodiacSign.CAPRICORN to listOf(Planet.MARS))
        )
    }

    @Test
    fun `buildReport detects yoga from supplied snapshot without invoking chart engine`() {
        val coordinator = AstroNumerologyCoordinator()
        val report = coordinator.buildReport(vedicSnapshotWithMarsInCapricornHouse7(), profile)

        assertEquals(1, report.panchaMahapurushaYogas.size)
        assertEquals("Ruchaka Yoga", report.panchaMahapurushaYogas.single().name)
        assertEquals(7, report.panchaMahapurushaYogas.single().house)
        assertEquals(YogaDignity.EXALTED, report.panchaMahapurushaYogas.single().dignity)
        assertEquals(profile, report.profile)
    }

    @Test
    fun `buildReport returns no pancha mahapurusha yogas for western snapshot`() {
        val westernSnapshot = vedicSnapshotWithMarsInCapricornHouse7().copy(
            tradition = AstroTradition.WESTERN
        )
        val report = AstroNumerologyCoordinator().buildReport(westernSnapshot, profile)

        assertTrue(report.panchaMahapurushaYogas.isEmpty())
    }

    @Test
    fun `buildReport uses injected numerology summary provider`() {
        val coordinator = AstroNumerologyCoordinator(
            numerologySummaryProvider = NumerologySummaryProvider { mapOf("lifePath" to "7") }
        )
        val report = coordinator.buildReport(vedicSnapshotWithMarsInCapricornHouse7(), profile)

        assertEquals(mapOf("lifePath" to "7"), report.numerologySummary)
    }

    @Test
    fun `buildReport preserves caller supplied book insights`() {
        val insight = com.myastrotalk.app.BookInsight(
            title = "Sample insight",
            sourceBook = "Sample source",
            traditionTag = "Vedic",
            explanation = "Precomputed insight"
        )
        val report = AstroNumerologyCoordinator().buildReport(
            vedicSnapshotWithMarsInCapricornHouse7(), profile, listOf(insight)
        )

        assertEquals(listOf(insight), report.bookInsights)
    }
}
