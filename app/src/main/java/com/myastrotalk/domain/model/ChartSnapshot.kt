package com.myastrotalk.domain.model

import com.myastrotalk.app.AstroChartResult
import com.myastrotalk.app.AstroTradition
import com.myastrotalk.app.AyanamsaSystem
import com.myastrotalk.app.BirthProfile
import com.myastrotalk.app.WesternVedicAstroEngine
import com.myastrotalk.app.PlanetPosition as AppPlanetPosition
import java.time.LocalDate

// Zero-based Rashi indices: Aries=0 ... Pisces=11. Houses remain one-based: 1..12.
enum class ZodiacSign(val rashiIndex: Int, val vedicName: String, val westernName: String, val element: String) {
    ARIES(0, "Mesha", "Aries", "Fire"), TAURUS(1, "Vrishabha", "Taurus", "Earth"),
    GEMINI(2, "Mithuna", "Gemini", "Air"), CANCER(3, "Karka", "Cancer", "Water"),
    LEO(4, "Simha", "Leo", "Fire"), VIRGO(5, "Kanya", "Virgo", "Earth"),
    LIBRA(6, "Tula", "Libra", "Air"), SCORPIO(7, "Vrishchika", "Scorpio", "Water"),
    SAGITTARIUS(8, "Dhanu", "Sagittarius", "Fire"), CAPRICORN(9, "Makara", "Capricorn", "Earth"),
    AQUARIUS(10, "Kumbha", "Aquarius", "Air"), PISCES(11, "Meena", "Pisces", "Water");

    companion object {
        fun fromRashiIndex(index: Int): ZodiacSign {
            val normalized = ((index % 12) + 12) % 12
            return entries.first { it.rashiIndex == normalized }
        }
        fun fromLongitude(longitude: Double): ZodiacSign {
            require(longitude.isFinite()) { "Longitude must be finite" }
            val normalized = ((longitude % 360.0) + 360.0) % 360.0
            return fromRashiIndex((normalized / 30.0).toInt() % 12)
        }
    }
}

enum class Planet(val vedicName: String, val westernName: String, val codes: Set<String>) {
    SUN("Surya", "Sun", setOf("SU", "SUN")), MOON("Chandra", "Moon", setOf("MO", "MOON")),
    MARS("Mangala", "Mars", setOf("MA", "MARS")), MERCURY("Budha", "Mercury", setOf("ME", "MERC", "MERCURY")),
    JUPITER("Guru", "Jupiter", setOf("JU", "JUP", "JUPITER")), VENUS("Shukra", "Venus", setOf("VE", "VEN", "VENUS")),
    SATURN("Shani", "Saturn", setOf("SA", "SAT", "SATURN")), RAHU("Rahu", "North Node", setOf("RA", "RAHU", "NN")),
    KETU("Ketu", "South Node", setOf("KE", "KETU", "SN"));

    companion object {
        fun fromAppPlanet(name: String, shortCode: String): Planet? {
            val code = shortCode.trim().uppercase()
            val normalizedName = name.trim().uppercase()
            return entries.firstOrNull { p ->
                code in p.codes || normalizedName == p.name ||
                    normalizedName == p.vedicName.uppercase() || normalizedName == p.westernName.uppercase()
            }
        }
    }
}

data class UnmappedPlanetRecord(val name: String, val shortCode: String, val reason: String)
data class MappedPlanetPlacement(
    val planet: Planet, val rawName: String, val shortCode: String,
    val activeLongitude: Double, val tropicalLongitude: Double, val siderealLongitude: Double,
    val sign: ZodiacSign, val rashiIndex: Int, val degreeInRashi: Double,
    val nakshatra: String, val pada: Int, val house: Int, val isRetrograde: Boolean
)

data class ChartSnapshot(
    val tradition: AstroTradition, val ayanamsa: AyanamsaSystem, val ayanamsaDegrees: Double,
    val ascendantDegree: Double, val ascendantRashiIndex: Int, val ascendantSign: ZodiacSign,
    val placements: List<MappedPlanetPlacement>, val unmappedPlanets: List<UnmappedPlanetRecord>,
    val houseToPlanets: Map<Int, List<Planet>>, val signToPlanets: Map<ZodiacSign, List<Planet>>
) {
    val isVedic: Boolean get() = tradition == AstroTradition.VEDIC

    companion object {
        fun fromEngine(profile: BirthProfile, tradition: AstroTradition, ayanamsa: AyanamsaSystem,
                       referenceYear: Int = LocalDate.now().year): ChartSnapshot {
            val result = WesternVedicAstroEngine.calculateChart(profile, tradition, ayanamsa, referenceYear)
            return fromAstroChartResult(result)
        }

        fun fromAstroChartResult(result: AstroChartResult): ChartSnapshot {
            val ascSign = ZodiacSign.fromRashiIndex(result.ascendantRashiIndex)
            val mapped = mutableListOf<MappedPlanetPlacement>()
            val unmapped = mutableListOf<UnmappedPlanetRecord>()
            result.planets.forEach { p: AppPlanetPosition ->
                val planet = Planet.fromAppPlanet(p.name, p.shortCode)
                if (planet == null) {
                    unmapped += UnmappedPlanetRecord(p.name, p.shortCode, "Unrecognized planetary name/code")
                    return@forEach
                }
                val activeLongitude = if (result.tradition == AstroTradition.VEDIC) p.siderealLongitude else p.tropicalLongitude
                val sign = if (result.tradition == AstroTradition.VEDIC)
                    ZodiacSign.fromRashiIndex(p.rashiIndex) else ZodiacSign.fromLongitude(p.tropicalLongitude)
                mapped += MappedPlanetPlacement(
                    planet, p.name, p.shortCode, activeLongitude, p.tropicalLongitude, p.siderealLongitude,
                    sign, sign.rashiIndex, ((activeLongitude % 30.0) + 30.0) % 30.0,
                    p.nakshatra, p.pada, p.house, p.isRetrograde
                )
            }
            return ChartSnapshot(
                result.tradition, result.ayanamsa, result.ayanamsaDegrees, result.ascendantDegree,
                ascSign.rashiIndex, ascSign, mapped, unmapped,
                mapped.groupBy { it.house }.mapValues { (_, ps) -> ps.map { it.planet } },
                mapped.groupBy { it.sign }.mapValues { (_, ps) -> ps.map { it.planet } }
            )
        }
    }
}
