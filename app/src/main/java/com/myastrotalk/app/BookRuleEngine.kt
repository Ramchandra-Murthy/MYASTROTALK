package com.myastrotalk.app

import kotlin.math.abs
import kotlin.math.min

private data class AstroRule(
    val title: String,
    val sourceBook: String,
    val tradition: AstroTradition?,
    val traditionTag: String,
    val matches: (AstroChartResult) -> Boolean,
    val buildExplanation: (AstroChartResult) -> String
)

internal object BookRuleEngine {

    private val rashiLords = listOf(
        "Mars",    // 0: Mesha (Aries)
        "Venus",   // 1: Vrishabha (Taurus)
        "Mercury", // 2: Mithuna (Gemini)
        "Moon",    // 3: Karka (Cancer)
        "Sun",     // 4: Simha (Leo)
        "Mercury", // 5: Kanya (Virgo)
        "Venus",   // 6: Tula (Libra)
        "Mars",    // 7: Vrishchika (Scorpio)
        "Jupiter", // 8: Dhanu (Sagittarius)
        "Saturn",  // 9: Makara (Capricorn)
        "Saturn",  // 10: Kumbha (Aquarius)
        "Jupiter"  // 11: Meena (Pisces)
    )

    private val exaltationRashi = mapOf(
        "Sun" to 0,     // Aries
        "Moon" to 1,    // Taurus
        "Mars" to 9,    // Capricorn
        "Mercury" to 5, // Virgo
        "Jupiter" to 3, // Cancer
        "Venus" to 11,  // Pisces
        "Saturn" to 6   // Libra
    )

    fun rashiLordName(rashiIndex: Int): String {
        val normalized = ((rashiIndex % 12) + 12) % 12
        return rashiLords[normalized]
    }

    fun houseRashiIndex(chart: AstroChartResult, houseNumber: Int): Int {
        require(houseNumber in 1..12) {
            "House number must be between 1 and 12"
        }
        val hOffset = houseNumber - 1
        return (chart.ascendantRashiIndex + hOffset) % 12
    }

    fun bhaveshaLordName(chart: AstroChartResult, houseNumber: Int): String {
        return rashiLordName(houseRashiIndex(chart, houseNumber))
    }

    fun bhaveshaPlanet(chart: AstroChartResult, houseNumber: Int): PlanetPosition? {
        val lordName = bhaveshaLordName(chart, houseNumber)
        return chart.planets.firstOrNull { it.name.equals(lordName, ignoreCase = true) }
    }

    private fun isOwnOrExalted(planet: PlanetPosition): Boolean {
        val ownsRashi = rashiLordName(planet.rashiIndex).equals(planet.name, ignoreCase = true)
        val isExalted = exaltationRashi[planet.name] == planet.rashiIndex
        return ownsRashi || isExalted
    }

    private val rules = listOf(
        AstroRule(
            title = "Gajakesari & Kendra Moon Alignment",
            sourceBook = "Brihat Parashara Hora Shastra (BPHS) — Yoga Adhyaya",
            tradition = AstroTradition.VEDIC,
            traditionTag = "Vedic • Parashari",
            matches = { chart ->
                val moon = chart.planets.first { it.name == "Moon" }
                val jupiter = chart.planets.first { it.name == "Jupiter" }
                val diff = ((jupiter.rashiIndex - moon.rashiIndex + 12) % 12) + 1
                diff in listOf(1, 4, 7, 10)
            },
            buildExplanation = { chart ->
                val moon = chart.planets.first { it.name == "Moon" }
                val jupiter = chart.planets.first { it.name == "Jupiter" }
                "Jupiter in ${jupiter.rashiName} occupies a Kendra (1/4/7/10) from Moon in ${moon.rashiName} (${moon.nakshatra} Pada ${moon.pada}), conferring enduring reputation and disciplined judgment."
            }
        ),
        AstroRule(
            title = "Trikona Dharma Houses (1, 5, 9) Activation",
            sourceBook = "Phaladeepika — Bhava Phala",
            tradition = AstroTradition.VEDIC,
            traditionTag = "Vedic • Classical",
            matches = { chart ->
                chart.planets.count { it.house in listOf(1, 5, 9) } >= 2
            },
            buildExplanation = { chart ->
                val dharmaPlanets = chart.planets.filter { it.house in listOf(1, 5, 9) }
                    .joinToString { "${it.name} (H${it.house})" }
                "Multiple grahas occupy Dharma Trikona houses ($dharmaPlanets), reinforcing scholarship, mentoring, and principled decision-making."
            }
        ),
        AstroRule(
            title = "Lagnesha (1st Lord) in Kendra or Trikona (Simplified Placement Indicator)",
            sourceBook = "Simplified classical placement indicator — BPHS / Phaladeepika (unverified verse reference)",
            tradition = AstroTradition.VEDIC,
            traditionTag = "Vedic • Simplified Placement Indicator",
            matches = { chart ->
                val lagnesha = bhaveshaPlanet(chart, 1)
                lagnesha != null && lagnesha.house in listOf(1, 4, 5, 7, 9, 10)
            },
            buildExplanation = { chart ->
                val lagnesha = bhaveshaPlanet(chart, 1)!!
                val dignityNote = if (isOwnOrExalted(lagnesha)) " with own/exalted sign placement" else ""
                "Simplified placement check (does not evaluate aspects, combustion, or full planetary strength): 1st Bhavesha ${lagnesha.name} sits in House ${lagnesha.house} (${lagnesha.rashiName}, ${lagnesha.nakshatra} P${lagnesha.pada})$dignityNote."
            }
        ),
        AstroRule(
            title = "Karmesha (10th Lord) Placement & Sign Dignity (Simplified Placement Indicator)",
            sourceBook = "Simplified classical placement indicator — BPHS / Saravali (unverified verse reference)",
            tradition = AstroTradition.VEDIC,
            traditionTag = "Vedic • Simplified Placement Indicator",
            matches = { chart ->
                val karmesha = bhaveshaPlanet(chart, 10)
                karmesha != null && (karmesha.house in listOf(1, 4, 5, 7, 9, 10, 11) || isOwnOrExalted(karmesha))
            },
            buildExplanation = { chart ->
                val karmesha = bhaveshaPlanet(chart, 10)!!
                val dignityNote = if (isOwnOrExalted(karmesha)) " in own/exalted sign placement" else ""
                "Simplified placement check (does not evaluate full career combinations or strength factors): 10th Bhavesha ${karmesha.name} is placed in House ${karmesha.house} (${karmesha.rashiName})$dignityNote."
            }
        ),
        AstroRule(
            title = "Bhagyadhipati (9th Lord) in Kendra, Trikona, or 11th (Simplified Placement Indicator)",
            sourceBook = "Simplified classical placement indicator — Phaladeepika / BPHS (unverified verse reference)",
            tradition = AstroTradition.VEDIC,
            traditionTag = "Vedic • Simplified Placement Indicator",
            matches = { chart ->
                val bhagyadhipati = bhaveshaPlanet(chart, 9)
                bhagyadhipati != null && bhagyadhipati.house in listOf(1, 4, 5, 7, 9, 10, 11)
            },
            buildExplanation = { chart ->
                val bhagyadhipati = bhaveshaPlanet(chart, 9)!!
                "Simplified placement check (does not assess full 9th-lord strength or planetary associations): 9th Bhavesha ${bhagyadhipati.name} occupies House ${bhagyadhipati.house} (${bhagyadhipati.rashiName})."
            }
        ),
        AstroRule(
            title = "Sun–Moon Angular / Trine Harmony",
            sourceBook = "Modern Psychological & Classical Tropical Synthesis",
            tradition = AstroTradition.WESTERN,
            traditionTag = "Western • Tropical",
            matches = { chart ->
                val sun = chart.planets.first { it.name == "Sun" }
                val moon = chart.planets.first { it.name == "Moon" }
                val sep = abs(sun.tropicalLongitude - moon.tropicalLongitude)
                val angle = min(sep, 360.0 - sep)
                listOf(0.0, 60.0, 90.0, 120.0, 180.0).any { abs(angle - it) <= 8.0 }
            },
            buildExplanation = { chart ->
                val sun = chart.planets.first { it.name == "Sun" }
                val moon = chart.planets.first { it.name == "Moon" }
                "Tropical Sun in ${sun.rashiName} forms a major Ptolemaic aspect with Moon in ${moon.rashiName}, uniting conscious purpose with emotional intuition."
            }
        ),
        AstroRule(
            title = "Chaldean Compound Vibration & Life Path Resonance",
            sourceBook = "Cheiro's Book of Numbers & Pythagorean Harmonics",
            tradition = null,
            traditionTag = "Numerology • Pythagorean & Chaldean",
            matches = { true },
            buildExplanation = { chart ->
                val num = chart.numerology
                "Pythagorean Life Path ${num.pythagoreanLifePath} pairs with Chaldean Compound ${num.chaldeanCompound} (Root ${num.chaldeanNameNumber}) and Personal Year ${num.personalYear} for structured long-term planning."
            }
        )
    )

    fun evaluate(chart: AstroChartResult): List<BookInsight> {
        return rules
            .filter { it.tradition == null || it.tradition == chart.tradition }
            .filter { it.matches(chart) }
            .map { rule ->
                BookInsight(
                    title = rule.title,
                    sourceBook = rule.sourceBook,
                    traditionTag = rule.traditionTag,
                    explanation = rule.buildExplanation(chart)
                )
            }
    }
}
