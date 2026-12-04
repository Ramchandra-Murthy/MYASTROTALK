package com.myastrotalk.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.myastrotalk.domain.model.ChartSnapshot
import com.myastrotalk.domain.model.FullReadingReport
import com.myastrotalk.domain.model.Planet
import com.myastrotalk.domain.model.YogaDignity
import com.myastrotalk.domain.model.YogaResult
import com.myastrotalk.domain.model.ZodiacSign
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class NumerologyAndBooksTabYogaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val profile = BirthProfile()

    private fun chart(
        tradition: AstroTradition = AstroTradition.VEDIC
    ): AstroChartResult = AstroChartResult(
        profile = profile,
        tradition = tradition,
        ayanamsa = AyanamsaSystem.LAHIRI,
        ayanamsaDegrees = 23.5,
        ascendantDegree = 10.0,
        ascendantRashiIndex = 0,
        ascendantRashiName = "Aries",
        houseCusps = emptyList(),
        oppositeCuspErrorMax = 0.0,
        planets = emptyList(),
        dashaPeriods = emptyList(),
        panchang = PanchangSummary(
            tithi = "Test Tithi",
            vara = "Test Vara",
            nakshatra = "Test Nakshatra",
            yoga = "Test Yoga",
            sunriseLocal = "06:00",
            sunsetLocal = "18:00",
            rahuKaalWindow = "10:30-12:00"
        ),
        numerology = NumerologyReport(
            pythagoreanLifePath = 7,
            pythagoreanDestiny = 5,
            chaldeanNameNumber = 3,
            chaldeanCompound = 21,
            personalYear = 8
        )
    )

    private fun report(
        sourceChart: AstroChartResult,
        yogas: List<YogaResult> = emptyList(),
        insights: List<BookInsight> = emptyList()
    ): FullReadingReport {
        return FullReadingReport(
            profile = profile,
            tradition = sourceChart.tradition,
            ayanamsa = sourceChart.ayanamsa,
            chartSnapshot = ChartSnapshot.fromAstroChartResult(sourceChart),
            panchaMahapurushaYogas = yogas,
            bookInsights = insights
        )
    }

    private fun setScreen(
        sourceChart: AstroChartResult,
        readingReport: FullReadingReport
    ) {
        composeRule.setContent {
            MaterialTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    NumerologyAndBooksTab(
                        chart = sourceChart,
                        readingReport = readingReport
                    )
                }
            }
        }
    }

    @Test
    fun numerologyAndBookInsightContentRemainVisible() {
        val sourceChart = chart()
        val insight = BookInsight(
            title = "Test Book Insight",
            sourceBook = "Test Source",
            traditionTag = "Vedic",
            explanation = "Test explanation for this insight."
        )

        setScreen(
            sourceChart,
            report(sourceChart, insights = listOf(insight))
        )

        composeRule.onNodeWithText(
            "Pythagorean & Chaldean Numerology"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Pythagorean Life Path: 7"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Pythagorean Destiny / Expression: 5"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Chaldean Name Number: 3 (Compound 21)"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Current Personal Year: 8"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Test Book Insight"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Test explanation for this insight."
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Source: Test Source"
        ).assertIsDisplayed()
    }

    @Test
    fun vedicYogaDetailsAndScopeDisclaimerAreDisplayed() {
        val sourceChart = chart()
        val yoga = YogaResult(
            name = "Ruchaka Yoga",
            planet = Planet.MARS,
            sign = ZodiacSign.CAPRICORN,
            house = 7,
            dignity = YogaDignity.EXALTED,
            explanation = "Test explanation for Ruchaka Yoga."
        )

        setScreen(
            sourceChart,
            report(sourceChart, yogas = listOf(yoga))
        )

        composeRule.onNodeWithText(
            "Pancha Mahapurusha Yogas"
        ).assertIsDisplayed()

        composeRule.onNodeWithText("Ruchaka Yoga").assertIsDisplayed()
        composeRule.onNodeWithText("Planet: Mars").assertIsDisplayed()
        composeRule.onNodeWithText("Sign: Makara").assertIsDisplayed()
        composeRule.onNodeWithText("House: 7").assertIsDisplayed()
        composeRule.onNodeWithText("Dignity: Exalted").assertIsDisplayed()

        composeRule.onNodeWithText(
            "Test explanation for Ruchaka Yoga."
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Scope: The current detector checks basic sign-and-Kendra " +
                "conditions only. It does not assess strength, cancellation, " +
                "combustion, aspects, or other additional classical qualifications."
        ).assertIsDisplayed()
    }

    @Test
    fun vedicChartWithoutDetectedYogaShowsLimitedDetectionMessage() {
        val sourceChart = chart()

        setScreen(
            sourceChart,
            report(sourceChart)
        )

        composeRule.onNodeWithText(
            "No basic sign-and-Kendra conditions detected " +
                "by the current detector."
        ).assertIsDisplayed()
    }

    @Test
    fun westernChartShowsDetectionNotAppliedMessage() {
        val sourceChart = chart(AstroTradition.WESTERN)

        setScreen(
            sourceChart,
            report(
                sourceChart,
                yogas = emptyList()
            )
        )

        composeRule.onNodeWithText(
            "Pancha Mahapurusha Yoga detection is not applied " +
                "to Western charts in the current implementation."
        ).assertIsDisplayed()
    }
}