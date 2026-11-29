package com.myastrotalk.domain.model

import com.myastrotalk.app.AstroTradition
import com.myastrotalk.app.AyanamsaSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PanchaMahapurushaYogaEngineTest {
    private fun snapshot(tradition: AstroTradition = AstroTradition.VEDIC,
                         placements: List<Triple<Planet, Int, Int>> = emptyList()): ChartSnapshot {
        val mapped = placements.map { (planet, signIndex, house) ->
            val sign = ZodiacSign.fromRashiIndex(signIndex)
            MappedPlanetPlacement(planet, planet.westernName, planet.codes.first(),
                signIndex * 30.0 + 10.0, signIndex * 30.0 + 10.0, signIndex * 30.0 + 10.0,
                sign, signIndex, 10.0, "Test Nakshatra", 1, house, false)
        }
        return ChartSnapshot(tradition, AyanamsaSystem.LAHIRI, 23.0, 10.0, 0, ZodiacSign.ARIES,
            mapped, emptyList(),
            mapped.groupBy { it.house }.mapValues { it.value.map { p -> p.planet } },
            mapped.groupBy { it.sign }.mapValues { it.value.map { p -> p.planet } })
    }

    @Test fun detectsRuchaka() {
        val r = PanchaMahapurushaYogaEngine.detect(snapshot(placements = listOf(Triple(Planet.MARS, 0, 1)))).single()
        assertEquals("Ruchaka Yoga", r.name); assertEquals(YogaDignity.OWN_SIGN, r.dignity)
    }
    @Test fun detectsBhadra() {
        val r = PanchaMahapurushaYogaEngine.detect(snapshot(placements = listOf(Triple(Planet.MERCURY, 5, 10)))).single()
        assertEquals("Bhadra Yoga", r.name); assertEquals(YogaDignity.OWN_AND_EXALTED, r.dignity)
    }
    @Test fun detectsHamsa() {
        val r = PanchaMahapurushaYogaEngine.detect(snapshot(placements = listOf(Triple(Planet.JUPITER, 3, 4)))).single()
        assertEquals("Hamsa Yoga", r.name); assertEquals(YogaDignity.EXALTED, r.dignity)
    }
    @Test fun detectsMalavya() {
        val r = PanchaMahapurushaYogaEngine.detect(snapshot(placements = listOf(Triple(Planet.VENUS, 1, 7)))).single()
        assertEquals("Malavya Yoga", r.name); assertEquals(YogaDignity.OWN_SIGN, r.dignity)
    }
    @Test fun detectsShasha() {
        val r = PanchaMahapurushaYogaEngine.detect(snapshot(placements = listOf(Triple(Planet.SATURN, 6, 1)))).single()
        assertEquals("Shasha Yoga", r.name); assertEquals(YogaDignity.EXALTED, r.dignity)
    }
    @Test fun rejectsNonKendraPlacement() {
        assertTrue(PanchaMahapurushaYogaEngine.detect(snapshot(placements = listOf(Triple(Planet.MARS, 0, 5)))).isEmpty())
    }
    @Test fun rejectsNonOwnAndNonExaltedSign() {
        assertTrue(PanchaMahapurushaYogaEngine.detect(snapshot(placements = listOf(Triple(Planet.MARS, 1, 1)))).isEmpty())
    }
    @Test fun rejectsWesternChart() {
        assertTrue(PanchaMahapurushaYogaEngine.detect(snapshot(AstroTradition.WESTERN,
            listOf(Triple(Planet.MARS, 0, 1)))).isEmpty())
    }
    @Test fun returnsFiveYogasInCanonicalOrder() {
        val r = PanchaMahapurushaYogaEngine.detect(snapshot(placements = listOf(
            Triple(Planet.MARS, 0, 1), Triple(Planet.MERCURY, 5, 4), Triple(Planet.JUPITER, 3, 7),
            Triple(Planet.VENUS, 1, 10), Triple(Planet.SATURN, 6, 1)
        )))
        assertEquals(listOf("Ruchaka Yoga", "Bhadra Yoga", "Hamsa Yoga", "Malavya Yoga", "Shasha Yoga"),
            r.map { it.name })
    }
}
