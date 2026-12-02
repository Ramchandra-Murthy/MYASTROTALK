package com.myastrotalk.domain.model

import com.myastrotalk.app.AstroTradition

enum class YogaDignity { OWN_SIGN, EXALTED, OWN_AND_EXALTED }

data class YogaResult(
    val name: String, val planet: Planet, val sign: ZodiacSign, val house: Int,
    val dignity: YogaDignity, val explanation: String
)

/**
 * Detects basic sign-and-Kendra conditions only. It does not assess strength,
 * cancellation, combustion, aspects, or other additional classical qualifications.
 */
object PanchaMahapurushaYogaEngine {
    private val kendras = setOf(1, 4, 7, 10)
    private data class Definition(val name: String, val planet: Planet, val own: Set<Int>, val exalted: Int)

    // Zero-based Rashi indices.
    private val definitions = listOf(
        Definition("Ruchaka Yoga", Planet.MARS, setOf(0, 7), 9),
        Definition("Bhadra Yoga", Planet.MERCURY, setOf(2, 5), 5),
        Definition("Hamsa Yoga", Planet.JUPITER, setOf(8, 11), 3),
        Definition("Malavya Yoga", Planet.VENUS, setOf(1, 6), 11),
        Definition("Shasha Yoga", Planet.SATURN, setOf(9, 10), 6)
    )

    fun detect(chart: ChartSnapshot): List<YogaResult> {
        if (chart.tradition != AstroTradition.VEDIC) return emptyList()
        return definitions.mapNotNull { definition ->
            val placement = chart.placements.firstOrNull { it.planet == definition.planet }
                ?: return@mapNotNull null
            if (placement.house !in kendras) return@mapNotNull null
            val own = placement.rashiIndex in definition.own
            val exalted = placement.rashiIndex == definition.exalted
            if (!own && !exalted) return@mapNotNull null
            val dignity = when {
                own && exalted -> YogaDignity.OWN_AND_EXALTED
                own -> YogaDignity.OWN_SIGN
                else -> YogaDignity.EXALTED
            }
            YogaResult(
                definition.name, definition.planet, placement.sign, placement.house, dignity,
                "${definition.planet.westernName} occupies ${placement.sign.vedicName} in Kendra " +
                    "house ${placement.house}, satisfying the basic ${definition.name} sign-and-house condition."
            )
        }
    }
}
