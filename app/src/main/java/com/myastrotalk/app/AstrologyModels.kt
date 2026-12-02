package com.myastrotalk.app

enum class AstroTradition(val label: String) {
    VEDIC("Vedic (Sidereal)"),
    WESTERN("Western (Tropical)")
}

enum class AyanamsaSystem(val label: String) {
    LAHIRI("Lahiri (Chitrapaksha)"),
    KP("KP (Krishnamurti)"),
    RAMAN("B.V. Raman")
}

sealed interface SolarDaylightResult {
    data class Normal(
        val sunriseLocalHour: Double,
        val sunsetLocalHour: Double
    ) : SolarDaylightResult

    data object PolarDay : SolarDaylightResult
    data object PolarNight : SolarDaylightResult
}

data class BirthProfile(
    val fullName: String = "Ramchandra Sham Murthy",
    val year: Int = 1969,
    val month: Int = 5,
    val day: Int = 30,
    val hour: Int = 12,
    val minute: Int = 0,
    val utcOffsetHours: Double = 5.5,
    val placeName: String = "Mumbai, India",
    val latitude: Double = 19.0760,
    val longitude: Double = 72.8777
)

data class PlanetPosition(
    val name: String,
    val shortCode: String,
    val tropicalLongitude: Double,
    val siderealLongitude: Double,
    val rashiIndex: Int,
    val rashiName: String,
    val degreeInRashi: Double,
    val nakshatra: String,
    val pada: Int,
    val house: Int,
    val isRetrograde: Boolean = false
)

data class DashaPeriod(
    val lord: String,
    val durationYears: Double,
    val startYear: Double,
    val endYear: Double,
    val isCurrent: Boolean
)

data class PanchangSummary(
    val tithi: String,
    val vara: String,
    val nakshatra: String,
    val yoga: String,
    val sunriseLocal: String,
    val sunsetLocal: String,
    val rahuKaalWindow: String
)

data class NumerologyReport(
    val pythagoreanLifePath: Int,
    val pythagoreanDestiny: Int,
    val chaldeanNameNumber: Int,
    val chaldeanCompound: Int,
    val personalYear: Int
)

data class AstroChartResult(
    val profile: BirthProfile,
    val tradition: AstroTradition,
    val ayanamsa: AyanamsaSystem,
    val ayanamsaDegrees: Double,
    val ascendantDegree: Double,
    val ascendantRashiIndex: Int,
    val ascendantRashiName: String,
    val houseCusps: List<Double>,
    val oppositeCuspErrorMax: Double,
    val planets: List<PlanetPosition>,
    val dashaPeriods: List<DashaPeriod>,
    val panchang: PanchangSummary,
    val numerology: NumerologyReport
)

data class BookInsight(
    val title: String,
    val sourceBook: String,
    val traditionTag: String,
    val explanation: String
)

