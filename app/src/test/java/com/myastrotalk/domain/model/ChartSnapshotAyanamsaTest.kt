package com.myastrotalk.domain.model

import com.myastrotalk.app.AstroTradition
import com.myastrotalk.app.AyanamsaSystem
import com.myastrotalk.app.BirthProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartSnapshotAyanamsaTest {
    private fun profile() = BirthProfile(
        fullName = "Test Native", year = 1990, month = 5, day = 15,
        hour = 8, minute = 30, utcOffsetHours = 5.5,
        placeName = "Mumbai, India", latitude = 19.0760, longitude = 72.8777
    )

    @Test fun signIndicesAreZeroBasedAndWrapSafely() {
        assertEquals(ZodiacSign.ARIES, ZodiacSign.fromRashiIndex(0))
        assertEquals(ZodiacSign.PISCES, ZodiacSign.fromRashiIndex(11))
        assertEquals(ZodiacSign.ARIES, ZodiacSign.fromRashiIndex(12))
        assertEquals(ZodiacSign.PISCES, ZodiacSign.fromRashiIndex(-1))
    }

    @Test fun allThreeAyanamsasKeepTropicalLongitudesAndUseSiderealActiveLongitude() {
        val systems = listOf(AyanamsaSystem.LAHIRI, AyanamsaSystem.KP, AyanamsaSystem.RAMAN)
        val snapshots = systems.map { ChartSnapshot.fromEngine(profile(), AstroTradition.VEDIC, it, 2026) }
        val tropical = snapshots.first().placements.associate { it.planet to it.tropicalLongitude }
        snapshots.drop(1).forEach { assertEquals(tropical, it.placements.associate { p -> p.planet to p.tropicalLongitude }) }
        snapshots.forEach { s ->
            assertTrue(s.ascendantRashiIndex in 0..11)
            assertEquals(s.ascendantSign.rashiIndex, s.ascendantRashiIndex)
            s.placements.forEach { p ->
                assertEquals(p.siderealLongitude, p.activeLongitude, 1e-9)
                assertTrue(p.rashiIndex in 0..11); assertTrue(p.house in 1..12)
            }
        }
        assertEquals(systems, snapshots.map { it.ayanamsa })
    }

    @Test fun westernSnapshotUsesTropicalSignsAndIsNotVedic() {
        val s = ChartSnapshot.fromEngine(profile(), AstroTradition.WESTERN, AyanamsaSystem.LAHIRI, 2026)
        assertTrue(!s.isVedic)
        s.placements.forEach { p ->
            assertEquals(p.tropicalLongitude, p.activeLongitude, 1e-9)
            assertEquals(ZodiacSign.fromLongitude(p.tropicalLongitude), p.sign)
        }
    }
}
