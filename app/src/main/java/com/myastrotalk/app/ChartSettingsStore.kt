package com.myastrotalk.app

internal data class ChartSettings(
    val tradition: AstroTradition = AstroTradition.VEDIC,
    val chartStyle: IndianChartStyle = IndianChartStyle.NORTH,
    val ayanamsa: AyanamsaSystem = AyanamsaSystem.LAHIRI
)

internal interface ChartSettingsStore {
    fun read(): ChartSettings
    fun save(settings: ChartSettings)
}
