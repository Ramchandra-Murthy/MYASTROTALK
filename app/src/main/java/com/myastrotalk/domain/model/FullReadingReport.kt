package com.myastrotalk.domain.model

import com.myastrotalk.app.AstroTradition
import com.myastrotalk.app.AyanamsaSystem
import com.myastrotalk.app.BirthProfile
import com.myastrotalk.app.BookInsight

/**
 * Aggregated reading output. Profile is supplied by the caller because the
 * current B3.4 ChartSnapshot intentionally does not retain BirthProfile.
 */
data class FullReadingReport(
    val profile: BirthProfile,
    val tradition: AstroTradition,
    val ayanamsa: AyanamsaSystem,
    val chartSnapshot: ChartSnapshot,
    val panchaMahapurushaYogas: List<YogaResult> = emptyList(),
    val bookInsights: List<BookInsight> = emptyList(),
    val numerologySummary: Map<String, String> = emptyMap()
)
