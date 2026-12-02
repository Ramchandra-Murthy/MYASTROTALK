package com.myastrotalk.domain

import com.myastrotalk.app.BirthProfile
import com.myastrotalk.app.BookInsight
import com.myastrotalk.domain.model.ChartSnapshot
import com.myastrotalk.domain.model.FullReadingReport
import com.myastrotalk.domain.model.PanchaMahapurushaYogaEngine
import com.myastrotalk.domain.model.YogaResult

fun interface NumerologySummaryProvider {
    fun buildSummary(snapshot: ChartSnapshot): Map<String, String>
}

/**
 * Coordinates interpretation of an already-computed chart snapshot.
 * It never invokes WesternVedicAstroEngine or recalculates planetary positions.
 */
class AstroNumerologyCoordinator(
    private val yogaDetector: (ChartSnapshot) -> List<YogaResult> = PanchaMahapurushaYogaEngine::detect,
    private val numerologySummaryProvider: NumerologySummaryProvider =
        NumerologySummaryProvider { emptyMap() }
) {
    fun buildReport(
        snapshot: ChartSnapshot,
        profile: BirthProfile,
        precomputedInsights: List<BookInsight> = emptyList()
    ): FullReadingReport {
        val yogas = yogaDetector(snapshot)
        val summary = numerologySummaryProvider.buildSummary(snapshot)

        return FullReadingReport(
            profile = profile,
            tradition = snapshot.tradition,
            ayanamsa = snapshot.ayanamsa,
            chartSnapshot = snapshot,
            panchaMahapurushaYogas = yogas,
            bookInsights = precomputedInsights.toList(),
            numerologySummary = summary.toMap()
        )
    }
}
