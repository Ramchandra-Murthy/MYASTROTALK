package com.myastrotalk.app

import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Test

class EngineExtractionGoldenTest {
    private data class ExpectedGolden(
        val tradition: AstroTradition,
        val ayanamsa: AyanamsaSystem,
        val chartSha256: String,
        val insightsSha256: String,
        val planetCount: Int = 9,
        val dashaCount: Int = 9,
        val houseCuspCount: Int = 12
    )

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }

    @Test
    fun extractedEnginesMatchPreExtractionGoldenBaseline() {
        val profile = BirthProfile(
            fullName = "Ramchandra Sham Murthy",
            year = 1969,
            month = 5,
            day = 30,
            hour = 12,
            minute = 0,
            utcOffsetHours = 5.5,
            placeName = "Mumbai, India",
            latitude = 19.076000,
            longitude = 72.877700
        )

        val expectedByLabel = mapOf(
            "VEDIC_LAHIRI" to ExpectedGolden(
                tradition = AstroTradition.VEDIC,
                ayanamsa = AyanamsaSystem.LAHIRI,
                chartSha256 = "79874029ff793fc3bf166bd2f9fcc0f78dbc3910cad9c93c35cd9c77b74c2bfb",
                insightsSha256 = "d2ab493e053ddc2931f0b83360685ad9247d395f2f9e1640956b52cab78355f1"
            ),
            "VEDIC_KP" to ExpectedGolden(
                tradition = AstroTradition.VEDIC,
                ayanamsa = AyanamsaSystem.KP,
                chartSha256 = "2f8e96e470be496b3fe5efc2bebf113b151a61b590ccd26c54e07d18554c7a6d",
                insightsSha256 = "d2ab493e053ddc2931f0b83360685ad9247d395f2f9e1640956b52cab78355f1"
            ),
            "WESTERN_LAHIRI" to ExpectedGolden(
                tradition = AstroTradition.WESTERN,
                ayanamsa = AyanamsaSystem.LAHIRI,
                chartSha256 = "6de10f363dd33517a33adf51eaba2ed46b441a1b928da0166b205f5de574f61e",
                insightsSha256 = "0291e17f243417bdded8f1f060c7360a3c9953281f24c79beef8fa73d20f0582"
            )
        )

        expectedByLabel.forEach { (label, expected) ->
            val chart = WesternVedicAstroEngine.calculateChart(
                profile = profile,
                tradition = expected.tradition,
                ayanamsa = expected.ayanamsa,
                referenceYear = 2026
            )
            val insights = BookRuleEngine.evaluate(chart)

            assertEquals("$label planet count", expected.planetCount, chart.planets.size)
            assertEquals("$label dasha count", expected.dashaCount, chart.dashaPeriods.size)
            assertEquals("$label house cusp count", expected.houseCuspCount, chart.houseCusps.size)
            assertEquals("$label chart SHA-256", expected.chartSha256, sha256(chart.toString()))
            assertEquals("$label insights SHA-256", expected.insightsSha256, sha256(insights.toString()))
        }
    }
}
