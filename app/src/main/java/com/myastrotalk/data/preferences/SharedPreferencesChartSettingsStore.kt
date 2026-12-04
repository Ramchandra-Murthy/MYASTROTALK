package com.myastrotalk.data.preferences

import android.content.SharedPreferences
import com.myastrotalk.app.AstroTradition
import com.myastrotalk.app.AyanamsaSystem
import com.myastrotalk.app.ChartSettings
import com.myastrotalk.app.ChartSettingsStore
import com.myastrotalk.app.IndianChartStyle

/**
 * SharedPreferences-backed storage for chart settings.
 *
 * Stores enum names rather than display labels and falls back
 * to the established defaults for missing or invalid values.
 */
internal class SharedPreferencesChartSettingsStore(
    private val preferences: SharedPreferences
) : ChartSettingsStore {

    override fun read(): ChartSettings = ChartSettings(
        tradition = parse(
            preferences.getString(KEY_CHART_TRADITION, null),
            AstroTradition.entries,
            AstroTradition.VEDIC
        ),
        chartStyle = parse(
            preferences.getString(KEY_CHART_STYLE, null),
            IndianChartStyle.entries,
            IndianChartStyle.NORTH
        ),
        ayanamsa = parse(
            preferences.getString(KEY_CHART_AYANAMSA, null),
            AyanamsaSystem.entries,
            AyanamsaSystem.LAHIRI
        )
    )

    override fun save(settings: ChartSettings) {
        preferences.edit()
            .putString(KEY_CHART_TRADITION, settings.tradition.name)
            .putString(KEY_CHART_STYLE, settings.chartStyle.name)
            .putString(KEY_CHART_AYANAMSA, settings.ayanamsa.name)
            .apply()
    }

    private fun <T : Enum<T>> parse(
        rawValue: String?,
        entries: Iterable<T>,
        default: T
    ): T {
        return entries.firstOrNull { it.name == rawValue } ?: default
    }

    private companion object {
        const val KEY_CHART_TRADITION = "chart_tradition"
        const val KEY_CHART_STYLE = "chart_style"
        const val KEY_CHART_AYANAMSA = "chart_ayanamsa"
    }
}
