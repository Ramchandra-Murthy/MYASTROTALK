package com.myastrotalk.app

import android.location.Address
import android.location.Geocoder
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myastrotalk.domain.profile.BirthProfileId
import com.myastrotalk.domain.profile.BirthProfileInput
import com.myastrotalk.domain.profile.BirthProfileRepository
import com.myastrotalk.domain.profile.BirthProfileValidationResult
import com.myastrotalk.domain.profile.BirthProfileValidator
import com.myastrotalk.domain.profile.SavedBirthProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as MyAstroTalkApplication)
            .container.birthProfileRepository
        setContent {
            MaterialTheme {
                MyAstroTalkApp(repository)
            }
        }
    }
}

// ============================================================================
// 1. DOMAIN MODELS
// ============================================================================

enum class AstroTradition(val label: String) {
    VEDIC("Vedic (Sidereal)"),
    WESTERN("Western (Tropical)")
}

enum class IndianChartStyle(val label: String) {
    NORTH("North Indian (Diamond)"),
    SOUTH("South Indian (Grid)"),
    EAST("East Indian (Maithili)")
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

private data class AstroRule(
    val title: String,
    val sourceBook: String,
    val tradition: AstroTradition?,
    val traditionTag: String,
    val matches: (AstroChartResult) -> Boolean,
    val buildExplanation: (AstroChartResult) -> String
)

// ============================================================================
// 2. WESTERN & VEDIC ASTROLOGICAL + NUMEROLOGY ENGINE
// ============================================================================

object WesternVedicAstroEngine {

    private data class OrbitalElements(
        val a0: Double, val aRate: Double,
        val e0: Double, val eRate: Double,
        val i0: Double, val iRate: Double,
        val omegaNode0: Double, val omegaNodeRate: Double,
        val meanLon0: Double, val meanLonRate: Double,
        val periLon0: Double, val periLonRate: Double
    )

    private data class Vec3(val x: Double, val y: Double, val z: Double)

    private val earthElements = OrbitalElements(
        a0 = 1.00000261, aRate = 0.00000562,
        e0 = 0.01671123, eRate = -0.00004392,
        i0 = -0.00001531, iRate = -0.01294668,
        omegaNode0 = 0.0, omegaNodeRate = 0.0,
        meanLon0 = 100.46457166, meanLonRate = 35999.37244981,
        periLon0 = 102.93768193, periLonRate = 0.32327364
    )

    private val planetElements = mapOf(
        "Mercury" to OrbitalElements(
            a0 = 0.38709927, aRate = 0.00000037,
            e0 = 0.20563593, eRate = 0.00001906,
            i0 = 7.00497902, iRate = -0.00594749,
            omegaNode0 = 48.33076593, omegaNodeRate = -0.12534081,
            meanLon0 = 252.25032350, meanLonRate = 149472.67411175,
            periLon0 = 77.45779628, periLonRate = 0.16047689
        ),
        "Venus" to OrbitalElements(
            a0 = 0.72333566, aRate = 0.00000390,
            e0 = 0.00677672, eRate = -0.00004107,
            i0 = 3.39467605, iRate = -0.00078890,
            omegaNode0 = 76.67984255, omegaNodeRate = -0.27769418,
            meanLon0 = 181.97909950, meanLonRate = 58517.81538729,
            periLon0 = 131.60246718, periLonRate = 0.00268329
        ),
        "Mars" to OrbitalElements(
            a0 = 1.52371034, aRate = 0.00001847,
            e0 = 0.09339410, eRate = 0.00007882,
            i0 = 1.84969142, iRate = -0.00813131,
            omegaNode0 = 49.55953891, omegaNodeRate = -0.29257343,
            meanLon0 = -4.55343205, meanLonRate = 19140.30268499,
            periLon0 = -23.94362959, periLonRate = 0.44441088
        ),
        "Jupiter" to OrbitalElements(
            a0 = 5.20288700, aRate = -0.00011607,
            e0 = 0.04838624, eRate = -0.00013253,
            i0 = 1.30439695, iRate = -0.00183714,
            omegaNode0 = 100.47390909, omegaNodeRate = 0.20469106,
            meanLon0 = 34.39644051, meanLonRate = 3034.74612775,
            periLon0 = 14.72847983, periLonRate = 0.21252668
        ),
        "Saturn" to OrbitalElements(
            a0 = 9.53667594, aRate = -0.00125060,
            e0 = 0.05386179, eRate = -0.00050991,
            i0 = 2.48599187, iRate = 0.00193609,
            omegaNode0 = 113.66242448, omegaNodeRate = -0.28867794,
            meanLon0 = 49.95424423, meanLonRate = 1222.49362201,
            periLon0 = 92.59887831, periLonRate = -0.41897216
        )
    )

    private val rashis = listOf(
        "Mesha (Aries)", "Vrishabha (Taurus)", "Mithuna (Gemini)",
        "Karka (Cancer)", "Simha (Leo)", "Kanya (Virgo)",
        "Tula (Libra)", "Vrishchika (Scorpio)", "Dhanu (Sagittarius)",
        "Makara (Capricorn)", "Kumbha (Aquarius)", "Meena (Pisces)"
    )

    private val nakshatras = listOf(
        "Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra",
        "Punarvasu", "Pushya", "Ashlesha", "Magha", "Purva Phalguni", "Uttara Phalguni",
        "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha",
        "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta",
        "Shatabhisha", "Purva Bhadrapada", "Uttara Bhadrapada", "Revati"
    )

    private val tithis = listOf(
        "Shukla Pratipada", "Shukla Dwitiya", "Shukla Tritiya", "Shukla Chaturthi",
        "Shukla Panchami", "Shukla Shashthi", "Shukla Saptami", "Shukla Ashtami",
        "Shukla Navami", "Shukla Dashami", "Shukla Ekadashi", "Shukla Dwadashi",
        "Shukla Trayodashi", "Shukla Chaturdashi", "Purnima",
        "Krishna Pratipada", "Krishna Dwitiya", "Krishna Tritiya", "Krishna Chaturthi",
        "Krishna Panchami", "Krishna Shashthi", "Krishna Saptami", "Krishna Ashtami",
        "Krishna Navami", "Krishna Dashami", "Krishna Ekadashi", "Krishna Dwadashi",
        "Krishna Trayodashi", "Krishna Chaturdashi", "Amavasya"
    )

    private val yogas = listOf(
        "Vishkambha", "Priti", "Ayushman", "Saubhagya", "Shobhana", "Atiganda",
        "Sukarma", "Dhriti", "Shula", "Ganda", "Vriddhi", "Dhruva",
        "Vyaghata", "Harshana", "Vajra", "Siddhi", "Vyatipata", "Variyan",
        "Parigha", "Shiva", "Siddha", "Sadhya", "Shubha", "Shukla",
        "Brahma", "Indra", "Vaidhriti"
    )

    private val dashaOrder = listOf(
        "Ketu" to 7.0, "Venus" to 20.0, "Sun" to 6.0,
        "Moon" to 10.0, "Mars" to 7.0, "Rahu" to 18.0,
        "Jupiter" to 16.0, "Saturn" to 19.0, "Mercury" to 17.0
    )

    fun calculateChart(
        profile: BirthProfile,
        tradition: AstroTradition,
        ayanamsa: AyanamsaSystem,
        referenceYear: Int = LocalDate.now().year
    ): AstroChartResult {
        val jd = toJulianDay(profile)
        val t = (jd - 2451545.0) / 36525.0
        val ayanamsaDeg = computeAyanamsa(t, ayanamsa)

        val tropSun = computeSolarLongitude(t)
        val tropMoon = computeMeeusLunarLongitude(t)
        val tropPlanets = computePlanetaryLongitudes(t, tropSun, tropMoon)

        val tropAsc = computeAscendant(jd, profile.latitude, profile.longitude, t)
        val activeAsc = if (tradition == AstroTradition.VEDIC) normalize360(tropAsc - ayanamsaDeg) else tropAsc
        val ascRashi = (activeAsc / 30.0).toInt() % 12

        val cusps = computeHouseCusps(activeAsc, profile.latitude, t)
        val maxSymmetryError = (0 until 6).maxOf { i ->
            val diff = abs(normalize360(cusps[i + 6] - cusps[i]) - 180.0)
            min(diff, 360.0 - diff)
        }

        val planetPositions = tropPlanets.map { (name, code, tropLon, retro) ->
            val sidLon = normalize360(tropLon - ayanamsaDeg)
            val activeLon = if (tradition == AstroTradition.VEDIC) sidLon else tropLon
            val rashiIdx = (activeLon / 30.0).toInt() % 12
            val degInRashi = activeLon % 30.0

            val nakSpan = 360.0 / 27.0
            val nakIdx = (sidLon / nakSpan).toInt() % 27
            val pada = (((sidLon % nakSpan) / (nakSpan / 4.0)).toInt() + 1).coerceIn(1, 4)
            val house = ((rashiIdx - ascRashi + 12) % 12) + 1

            PlanetPosition(
                name = name,
                shortCode = code,
                tropicalLongitude = tropLon,
                siderealLongitude = sidLon,
                rashiIndex = rashiIdx,
                rashiName = rashis[rashiIdx],
                degreeInRashi = degInRashi,
                nakshatra = nakshatras[nakIdx],
                pada = pada,
                house = house,
                isRetrograde = retro
            )
        }

        val moon = planetPositions.first { it.name == "Moon" }
        val sun = planetPositions.first { it.name == "Sun" }
        val dashas = computeVimshottariDasha(moon.siderealLongitude, profile.year.toDouble(), referenceYear.toDouble())
        val panchang = computePanchang(profile, sun.siderealLongitude, moon.siderealLongitude, moon.nakshatra)
        val numerology = computeNumerology(profile, referenceYear)

        return AstroChartResult(
            profile = profile,
            tradition = tradition,
            ayanamsa = ayanamsa,
            ayanamsaDegrees = ayanamsaDeg,
            ascendantDegree = activeAsc,
            ascendantRashiIndex = ascRashi,
            ascendantRashiName = rashis[ascRashi],
            houseCusps = cusps,
            oppositeCuspErrorMax = maxSymmetryError,
            planets = planetPositions,
            dashaPeriods = dashas,
            panchang = panchang,
            numerology = numerology
        )
    }

    private fun toJulianDay(p: BirthProfile): Double {
        val utHour = p.hour + p.minute / 60.0 - p.utcOffsetHours
        var y = p.year
        var m = p.month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + (a / 4)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + p.day + (utHour / 24.0) + b - 1524.5
    }

    private fun computeAyanamsa(t: Double, system: AyanamsaSystem): Double {
        val lahiri = 23.85708 + 1.396971 * t
        return when (system) {
            AyanamsaSystem.LAHIRI -> lahiri
            AyanamsaSystem.KP -> lahiri - 0.1008
            AyanamsaSystem.RAMAN -> lahiri - 1.4464
        }
    }

    private fun computeSolarLongitude(t: Double): Double {
        val l0 = normalize360(280.46646 + 36000.76983 * t + 0.0003032 * t * t)
        val m = Math.toRadians(normalize360(357.52911 + 35999.05029 * t - 0.0001537 * t * t))
        val c = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(m) +
            (0.019993 - 0.000101 * t) * sin(2 * m) +
            0.000289 * sin(3 * m)
        return normalize360(l0 + c)
    }

    private fun computeMeeusLunarLongitude(t: Double): Double {
        val lPrime = normalize360(218.3164477 + 481267.88123421 * t - 0.0015786 * t * t)
        val d = Math.toRadians(normalize360(297.8501921 + 445267.1114034 * t - 0.0018819 * t * t))
        val m = Math.toRadians(normalize360(357.5291092 + 35999.0502909 * t - 0.0001536 * t * t))
        val mPrime = Math.toRadians(normalize360(134.9633964 + 477198.8675055 * t + 0.0087414 * t * t))
        val f = Math.toRadians(normalize360(93.2720950 + 483202.0175233 * t - 0.0036539 * t * t))

        val sigmaL = 6288774 * sin(mPrime) +
            1274027 * sin(2 * d - mPrime) +
            658314 * sin(2 * d) +
            213618 * sin(2 * mPrime) -
            185116 * sin(m) -
            114332 * sin(2 * f) +
            58793 * sin(2 * d - 2 * mPrime) +
            57066 * sin(2 * d - m - mPrime) +
            53322 * sin(2 * d + mPrime) +
            45758 * sin(2 * d - m) -
            40923 * sin(m - mPrime) -
            34720 * sin(d) -
            30383 * sin(m + mPrime)

        return normalize360(lPrime + sigmaL / 1_000_000.0)
    }

    private data class RawPlanet(val name: String, val code: String, val lon: Double, val retro: Boolean)

    private fun computePlanetaryLongitudes(t: Double, tropSun: Double, tropMoon: Double): List<RawPlanet> {
        val dtCenturies = 1.0 / 36525.0
        val earthNow = heliocentricEclipticPosition(earthElements, t)
        val earthNext = heliocentricEclipticPosition(earthElements, t + dtCenturies)

        val keplerPlanets = listOf(
            "Mercury" to "Me",
            "Venus" to "Ve",
            "Mars" to "Ma",
            "Jupiter" to "Ju",
            "Saturn" to "Sa"
        ).map { (name, code) ->
            val elements = planetElements.getValue(name)
            val lonNow = geocentricLongitudeFromElements(elements, earthNow, t)
            val lonNext = geocentricLongitudeFromElements(elements, earthNext, t + dtCenturies)
            val isRetro = signedAngularDelta(lonNext, lonNow) < 0.0
            RawPlanet(name = name, code = code, lon = lonNow, retro = isRetro)
        }

        val rahu = normalize360(125.04452 - 1934.136261 * t)
        val ketu = normalize360(rahu + 180.0)

        return listOf(
            RawPlanet("Sun", "Su", tropSun, false),
            RawPlanet("Moon", "Mo", tropMoon, false)
        ) + keplerPlanets + listOf(
            RawPlanet("Rahu", "Ra", rahu, true),
            RawPlanet("Ketu", "Ke", ketu, true)
        )
    }

    private fun geocentricLongitudeFromElements(
        elements: OrbitalElements,
        earthHelio: Vec3,
        tCenturies: Double
    ): Double {
        val planetHelio = heliocentricEclipticPosition(elements, tCenturies)
        val dx = planetHelio.x - earthHelio.x
        val dy = planetHelio.y - earthHelio.y
        return normalize360(Math.toDegrees(atan2(dy, dx)))
    }

    private fun heliocentricEclipticPosition(el: OrbitalElements, t: Double): Vec3 {
        val a = el.a0 + el.aRate * t
        val e = (el.e0 + el.eRate * t).coerceIn(0.0, 0.95)
        val inc = Math.toRadians(el.i0 + el.iRate * t)
        val omegaNode = Math.toRadians(normalize360(el.omegaNode0 + el.omegaNodeRate * t))
        val meanLon = Math.toRadians(normalize360(el.meanLon0 + el.meanLonRate * t))
        val periLon = Math.toRadians(normalize360(el.periLon0 + el.periLonRate * t))
        val argPeri = periLon - omegaNode

        val meanAnomaly = wrapRadiansToPi(meanLon - periLon)
        val eccentricAnomaly = solveKeplerEquation(meanAnomaly, e)

        val cosE = cos(eccentricAnomaly)
        val sinE = sin(eccentricAnomaly)
        val xOrb = a * (cosE - e)
        val yOrb = a * sqrt(1.0 - e * e) * sinE

        val cosArg = cos(argPeri)
        val sinArg = sin(argPeri)
        val cosNode = cos(omegaNode)
        val sinNode = sin(omegaNode)
        val cosInc = cos(inc)
        val sinInc = sin(inc)

        val xEcl = (cosNode * cosArg - sinNode * sinArg * cosInc) * xOrb +
            (-cosNode * sinArg - sinNode * cosArg * cosInc) * yOrb
        val yEcl = (sinNode * cosArg + cosNode * sinArg * cosInc) * xOrb +
            (-sinNode * sinArg + cosNode * cosArg * cosInc) * yOrb
        val zEcl = (sinArg * sinInc) * xOrb + (cosArg * sinInc) * yOrb

        return Vec3(xEcl, yEcl, zEcl)
    }

    fun solveKeplerEquation(meanAnomalyRad: Double, eccentricity: Double): Double {
        var e = if (eccentricity > 0.8) Math.PI else meanAnomalyRad + eccentricity * sin(meanAnomalyRad)
        for (i in 0 until 25) {
            val f = e - eccentricity * sin(e) - meanAnomalyRad
            val fPrime = 1.0 - eccentricity * cos(e)
            if (abs(fPrime) < 1e-12) break
            val delta = f / fPrime
            e -= delta
            if (abs(delta) < 1e-12) break
        }
        return e
    }

    fun signedAngularDelta(targetDeg: Double, sourceDeg: Double): Double {
        return ((targetDeg - sourceDeg + 540.0) % 360.0) - 180.0
    }

    private fun wrapRadiansToPi(rad: Double): Double {
        val twoPi = 2.0 * Math.PI
        var wrapped = (rad + Math.PI) % twoPi
        if (wrapped < 0.0) wrapped += twoPi
        return wrapped - Math.PI
    }

    private fun computeAscendant(jd: Double, latDeg: Double, lonDeg: Double, t: Double): Double {
        val gmst = normalize360(280.46061837 + 360.98564736629 * (jd - 2451545.0) + 0.000387933 * t * t)
        val ramc = Math.toRadians(normalize360(gmst + lonDeg))
        val eps = Math.toRadians(23.439291 - 0.0130042 * t)
        val lat = Math.toRadians(latDeg)
        val y = -cos(ramc)
        val x = sin(eps) * tan(lat) + cos(eps) * sin(ramc)
        return normalize360(Math.toDegrees(atan2(y, x)))
    }

    private fun computeHouseCusps(asc: Double, latDeg: Double, t: Double): List<Double> {
        val latFactor = (latDeg.coerceIn(-60.0, 60.0) / 60.0) * 4.5 * cos(Math.toRadians(23.44 - 0.013 * t))
        val offsets = listOf(
            0.0,
            30.0 + latFactor * 0.5,
            60.0 + latFactor,
            90.0,
            120.0 - latFactor,
            150.0 - latFactor * 0.5
        )
        val firstSix = offsets.map { normalize360(asc + it) }
        val nextSix = firstSix.map { normalize360(it + 180.0) }
        return firstSix + nextSix
    }

    private fun computeVimshottariDasha(
        siderealMoon: Double,
        birthYear: Double,
        referenceYear: Double
    ): List<DashaPeriod> {
        val nakSpan = 360.0 / 27.0
        val nakIdx = (siderealMoon / nakSpan).toInt() % 27
        val elapsedFraction = (siderealMoon % nakSpan) / nakSpan
        val startLordIdx = nakIdx % 9

        val periods = mutableListOf<DashaPeriod>()
        var cursor = birthYear
        for (i in 0 until 9) {
            val (lord, fullYears) = dashaOrder[(startLordIdx + i) % 9]
            val duration = if (i == 0) fullYears * (1.0 - elapsedFraction) else fullYears
            val end = cursor + duration
            periods.add(
                DashaPeriod(
                    lord = lord,
                    durationYears = duration,
                    startYear = cursor,
                    endYear = end,
                    isCurrent = referenceYear in cursor..end
                )
            )
            cursor = end
        }
        return periods
    }

    private fun computePanchang(
        p: BirthProfile,
        sidSun: Double,
        sidMoon: Double,
        nakshatra: String
    ): PanchangSummary {
        val diff = normalize360(sidMoon - sidSun)
        val tithiIdx = (diff / 12.0).toInt() % 30
        val yogaIdx = (normalize360(sidSun + sidMoon) / (360.0 / 27.0)).toInt() % 27
        val date = LocalDate.of(p.year, p.month, p.day)
        val dayName = date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }

        return when (
            val solar = computeSolarDaylight(
                year = p.year,
                month = p.month,
                day = p.day,
                latitudeDeg = p.latitude,
                longitudeDeg = p.longitude,
                utcOffsetHours = p.utcOffsetHours
            )
        ) {
            is SolarDaylightResult.Normal -> PanchangSummary(
                tithi = tithis[tithiIdx],
                vara = dayName,
                nakshatra = nakshatra,
                yoga = yogas[yogaIdx],
                sunriseLocal = formatLocalHourAsClock(solar.sunriseLocalHour),
                sunsetLocal = formatLocalHourAsClock(solar.sunsetLocalHour),
                rahuKaalWindow = computeRahuKaalWindow(
                    dayOfWeek = date.dayOfWeek,
                    sunriseLocalHour = solar.sunriseLocalHour,
                    sunsetLocalHour = solar.sunsetLocalHour
                )
            )
            SolarDaylightResult.PolarDay -> PanchangSummary(
                tithi = tithis[tithiIdx],
                vara = dayName,
                nakshatra = nakshatra,
                yoga = yogas[yogaIdx],
                sunriseLocal = "No Sunset (Polar Day)",
                sunsetLocal = "24h Daylight",
                rahuKaalWindow = "N/A (Continuous Polar Daylight)"
            )
            SolarDaylightResult.PolarNight -> PanchangSummary(
                tithi = tithis[tithiIdx],
                vara = dayName,
                nakshatra = nakshatra,
                yoga = yogas[yogaIdx],
                sunriseLocal = "No Sunrise (Polar Night)",
                sunsetLocal = "0h Daylight",
                rahuKaalWindow = "N/A (Continuous Polar Night)"
            )
        }
    }

    fun computeSolarDaylight(
        year: Int,
        month: Int,
        day: Int,
        latitudeDeg: Double,
        longitudeDeg: Double,
        utcOffsetHours: Double
    ): SolarDaylightResult {
        require(latitudeDeg.isFinite() && latitudeDeg in -90.0..90.0) {
            "Latitude must be finite and in [-90.0, 90.0], got $latitudeDeg"
        }
        require(longitudeDeg.isFinite() && longitudeDeg in -180.0..180.0) {
            "Longitude must be finite and in [-180.0, 180.0], got $longitudeDeg"
        }
        require(utcOffsetHours.isFinite() && utcOffsetHours in -14.0..14.0) {
            "UTC offset must be finite and in [-14.0, 14.0], got $utcOffsetHours"
        }

        val date = LocalDate.of(year, month, day)
        val daysInYear = date.lengthOfYear().toDouble()
        val dayOfYear = date.dayOfYear.toDouble()
        val latRad = Math.toRadians(latitudeDeg)

        val gamma = (2.0 * Math.PI / daysInYear) * (dayOfYear - 1.0)

        val eqTimeMin = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2.0 * gamma) -
                0.040849 * sin(2.0 * gamma)
            )

        val declRad = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2.0 * gamma) +
            0.000907 * sin(2.0 * gamma) -
            0.002697 * cos(3.0 * gamma) +
            0.001480 * sin(3.0 * gamma)

        val cosLat = cos(latRad)
        val cosDecl = cos(declRad)
        val zenithRad = Math.toRadians(90.833)

        if (abs(cosLat) < 1e-12) {
            val sunAboveHorizon = sin(latRad) * sin(declRad) >= cos(zenithRad)
            return if (sunAboveHorizon) SolarDaylightResult.PolarDay else SolarDaylightResult.PolarNight
        }

        val rawCosHa = (cos(zenithRad) / (cosLat * cosDecl)) - tan(latRad) * tan(declRad)

        if (rawCosHa <= -1.0) return SolarDaylightResult.PolarDay
        if (rawCosHa >= 1.0) return SolarDaylightResult.PolarNight

        val hourAngleDeg = Math.toDegrees(acos(rawCosHa))
        val solarNoonUtcMin = 720.0 - 4.0 * longitudeDeg - eqTimeMin
        val sunriseLocalMin = solarNoonUtcMin - 4.0 * hourAngleDeg + utcOffsetHours * 60.0
        val sunsetLocalMin = solarNoonUtcMin + 4.0 * hourAngleDeg + utcOffsetHours * 60.0

        val sunriseHour = (((sunriseLocalMin / 60.0) % 24.0) + 24.0) % 24.0
        val sunsetHour = (((sunsetLocalMin / 60.0) % 24.0) + 24.0) % 24.0

        return SolarDaylightResult.Normal(
            sunriseLocalHour = sunriseHour,
            sunsetLocalHour = sunsetHour
        )
    }

    fun computeRahuKaalWindow(
        dayOfWeek: DayOfWeek,
        sunriseLocalHour: Double,
        sunsetLocalHour: Double
    ): String {
        val adjustedSunset = if (sunsetLocalHour <= sunriseLocalHour) sunsetLocalHour + 24.0 else sunsetLocalHour
        val daylightSpan = adjustedSunset - sunriseLocalHour
        if (daylightSpan <= 0.0 || daylightSpan >= 24.0) {
            return "N/A (Invalid Daylight Interval)"
        }

        val octantDurationHours = daylightSpan / 8.0
        val rahuOctantIndex1Based = when (dayOfWeek) {
            DayOfWeek.MONDAY -> 2
            DayOfWeek.TUESDAY -> 7
            DayOfWeek.WEDNESDAY -> 5
            DayOfWeek.THURSDAY -> 6
            DayOfWeek.FRIDAY -> 4
            DayOfWeek.SATURDAY -> 3
            DayOfWeek.SUNDAY -> 8
        }

        val startHour = sunriseLocalHour + octantDurationHours * (rahuOctantIndex1Based - 1)
        val endHour = startHour + octantDurationHours
        return "${formatLocalHourAsClock(startHour)} – ${formatLocalHourAsClock(endHour)}"
    }

    fun formatLocalHourAsClock(localHour: Double): String {
        val wrappedHour = ((localHour % 24.0) + 24.0) % 24.0
        val totalMinutes = (wrappedHour * 60.0).toInt().coerceIn(0, 24 * 60 - 1)
        val hh = totalMinutes / 60
        val mm = totalMinutes % 60
        return String.format(Locale.US, "%02d:%02d", hh, mm)
    }

    private fun computeNumerology(p: BirthProfile, referenceYear: Int): NumerologyReport {
        val lifePath = reducePythagorean(
            reducePythagorean(p.year) + reducePythagorean(p.month) + reducePythagorean(p.day)
        )
        val pythagoreanMap = mapOf(
            'A' to 1, 'J' to 1, 'S' to 1,
            'B' to 2, 'K' to 2, 'T' to 2,
            'C' to 3, 'L' to 3, 'U' to 3,
            'D' to 4, 'M' to 4, 'V' to 4,
            'E' to 5, 'N' to 5, 'W' to 5,
            'F' to 6, 'O' to 6, 'X' to 6,
            'G' to 7, 'P' to 7, 'Y' to 7,
            'H' to 8, 'Q' to 8, 'Z' to 8,
            'I' to 9, 'R' to 9
        )
        val chaldeanMap = mapOf(
            'A' to 1, 'I' to 1, 'J' to 1, 'Q' to 1, 'Y' to 1,
            'B' to 2, 'K' to 2, 'R' to 2,
            'C' to 3, 'G' to 3, 'L' to 3, 'S' to 3,
            'D' to 4, 'M' to 4, 'T' to 4,
            'E' to 5, 'H' to 5, 'N' to 5, 'X' to 5,
            'U' to 6, 'V' to 6, 'W' to 6,
            'O' to 7, 'Z' to 7,
            'F' to 8, 'P' to 8
        )
        val cleanName = p.fullName.uppercase().filter { it in 'A'..'Z' }
        val pythSum = cleanName.sumOf { pythagoreanMap[it] ?: 0 }
        val chaldCompound = cleanName.sumOf { chaldeanMap[it] ?: 0 }

        return NumerologyReport(
            pythagoreanLifePath = lifePath,
            pythagoreanDestiny = reducePythagorean(pythSum),
            chaldeanNameNumber = reduceSingleDigit(chaldCompound),
            chaldeanCompound = chaldCompound,
            personalYear = reduceSingleDigit(
                reduceSingleDigit(p.day) + reduceSingleDigit(p.month) + reduceSingleDigit(referenceYear)
            )
        )
    }

    private fun reducePythagorean(n: Int): Int {
        var cur = abs(n)
        while (cur > 9 && cur != 11 && cur != 22 && cur != 33) {
            cur = cur.toString().sumOf { it.digitToInt() }
        }
        return cur
    }

    private fun reduceSingleDigit(n: Int): Int {
        var cur = abs(n)
        while (cur > 9) {
            cur = cur.toString().sumOf { it.digitToInt() }
        }
        return cur
    }

    private fun normalize360(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0
}

// ============================================================================
// 3. REFERENCE-BOOK RULE ENGINE (BHAVESHAS + SIMPLIFIED PLACEMENT INDICATORS)
// ============================================================================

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

// ============================================================================
// 4. NORTH, SOUTH & EAST INDIAN CHART CANVAS
// ============================================================================

@Composable
private fun IndianAstroChartCanvas(
    chart: AstroChartResult,
    style: IndianChartStyle,
    modifier: Modifier = Modifier
) {
    val strokeColor = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onSurface
    val accentColor = MaterialTheme.colorScheme.tertiary

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(8.dp)
    ) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 3f)

        drawRect(color = strokeColor, topLeft = Offset.Zero, size = Size(w, h), style = stroke)

        when (style) {
            IndianChartStyle.NORTH -> drawNorthIndianChart(chart, w, h, strokeColor, textColor, accentColor)
            IndianChartStyle.SOUTH -> drawSouthIndianChart(chart, w, h, strokeColor, textColor, accentColor)
            IndianChartStyle.EAST -> drawEastIndianChart(chart, w, h, strokeColor, textColor, accentColor)
        }
    }
}

private fun DrawScope.drawNorthIndianChart(
    chart: AstroChartResult,
    w: Float,
    h: Float,
    lineColor: Color,
    textColor: Color,
    accentColor: Color
) {
    drawLine(lineColor, Offset(0f, 0f), Offset(w, h), 3f)
    drawLine(lineColor, Offset(w, 0f), Offset(0f, h), 3f)
    drawLine(lineColor, Offset(w / 2f, 0f), Offset(w, h / 2f), 3f)
    drawLine(lineColor, Offset(w, h / 2f), Offset(w / 2f, h), 3f)
    drawLine(lineColor, Offset(w / 2f, h), Offset(0f, h / 2f), 3f)
    drawLine(lineColor, Offset(0f, h / 2f), Offset(w / 2f, 0f), 3f)

    val houseCenters = listOf(
        Offset(w * 0.50f, h * 0.25f),
        Offset(w * 0.25f, h * 0.12f),
        Offset(w * 0.12f, h * 0.25f),
        Offset(w * 0.25f, h * 0.50f),
        Offset(w * 0.12f, h * 0.75f),
        Offset(w * 0.25f, h * 0.88f),
        Offset(w * 0.50f, h * 0.75f),
        Offset(w * 0.75f, h * 0.88f),
        Offset(w * 0.88f, h * 0.75f),
        Offset(w * 0.75f, h * 0.50f),
        Offset(w * 0.88f, h * 0.25f),
        Offset(w * 0.75f, h * 0.12f)
    )

    houseCenters.forEachIndexed { idx, center ->
        val houseNum = idx + 1
        val rashiNum = ((chart.ascendantRashiIndex + idx) % 12) + 1
        val occupants = chart.planets.filter { it.house == houseNum }.joinToString(" ") {
            if (it.isRetrograde && it.name !in listOf("Rahu", "Ketu")) "${it.shortCode}(R)" else it.shortCode
        }
        drawCenteredText(
            text = if (houseNum == 1) "Asc ($rashiNum)" else "$rashiNum",
            x = center.x,
            y = center.y - 14f,
            color = if (houseNum == 1) accentColor else textColor.copy(alpha = 0.7f),
            sizePx = 28f,
            bold = houseNum == 1
        )
        if (occupants.isNotEmpty()) {
            drawCenteredText(occupants, center.x, center.y + 20f, textColor, 30f, true)
        }
    }
}

private fun DrawScope.drawSouthIndianChart(
    chart: AstroChartResult,
    w: Float,
    h: Float,
    lineColor: Color,
    textColor: Color,
    accentColor: Color
) {
    val cw = w / 4f
    val ch = h / 4f

    for (i in 1..3) {
        drawLine(lineColor, Offset(cw * i, 0f), Offset(cw * i, h), 3f)
        drawLine(lineColor, Offset(0f, ch * i), Offset(w, ch * i), 3f)
    }
    drawRect(
        color = Color.White,
        topLeft = Offset(cw + 2f, ch + 2f),
        size = Size(cw * 2f - 4f, ch * 2f - 4f)
    )
    drawCenteredText("SOUTH INDIAN", w / 2f, h / 2f - 10f, accentColor, 30f, true)
    drawCenteredText(chart.ayanamsa.name, w / 2f, h / 2f + 24f, textColor, 26f, false)

    val rashiGrid = listOf(
        1 to 0, 2 to 0, 3 to 0, 3 to 1,
        3 to 2, 3 to 3, 2 to 3, 1 to 3,
        0 to 3, 0 to 2, 0 to 1, 0 to 0
    )

    rashiGrid.forEachIndexed { rashiIdx, (col, row) ->
        val cx = col * cw + cw / 2f
        val cy = row * ch + ch / 2f
        val isAsc = rashiIdx == chart.ascendantRashiIndex
        val occupants = chart.planets.filter { it.rashiIndex == rashiIdx }.joinToString(" ") { it.shortCode }

        if (isAsc) {
            drawLine(accentColor, Offset(col * cw, row * ch + 28f), Offset(col * cw + 28f, row * ch), 4f)
        }
        drawCenteredText(
            text = if (isAsc) "Asc" else "${rashiIdx + 1}",
            x = cx,
            y = cy - 16f,
            color = if (isAsc) accentColor else textColor.copy(alpha = 0.65f),
            sizePx = 26f,
            bold = isAsc
        )
        if (occupants.isNotEmpty()) {
            drawCenteredText(occupants, cx, cy + 20f, textColor, 28f, true)
        }
    }
}

private fun DrawScope.drawEastIndianChart(
    chart: AstroChartResult,
    w: Float,
    h: Float,
    lineColor: Color,
    textColor: Color,
    accentColor: Color
) {
    val x1 = w / 3f
    val x2 = 2f * w / 3f
    val y1 = h / 3f
    val y2 = 2f * h / 3f

    drawLine(lineColor, Offset(x1, 0f), Offset(x1, h), 3f)
    drawLine(lineColor, Offset(x2, 0f), Offset(x2, h), 3f)
    drawLine(lineColor, Offset(0f, y1), Offset(w, y1), 3f)
    drawLine(lineColor, Offset(0f, y2), Offset(w, y2), 3f)
    drawLine(lineColor, Offset(0f, 0f), Offset(x1, y1), 3f)
    drawLine(lineColor, Offset(w, 0f), Offset(x2, y1), 3f)
    drawLine(lineColor, Offset(0f, h), Offset(x1, y2), 3f)
    drawLine(lineColor, Offset(w, h), Offset(x2, y2), 3f)

    drawCenteredText("EAST INDIAN", w / 2f, h / 2f, accentColor, 28f, true)

    val eastCenters = listOf(
        Offset(w * 0.50f, h * 0.16f),
        Offset(w * 0.22f, h * 0.10f),
        Offset(w * 0.10f, h * 0.22f),
        Offset(w * 0.16f, h * 0.50f),
        Offset(w * 0.10f, h * 0.78f),
        Offset(w * 0.22f, h * 0.90f),
        Offset(w * 0.50f, h * 0.84f),
        Offset(w * 0.78f, h * 0.90f),
        Offset(w * 0.90f, h * 0.78f),
        Offset(w * 0.84f, h * 0.50f),
        Offset(w * 0.90f, h * 0.22f),
        Offset(w * 0.78f, h * 0.10f)
    )

    eastCenters.forEachIndexed { rashiIdx, pt ->
        val isAsc = rashiIdx == chart.ascendantRashiIndex
        val occupants = chart.planets.filter { it.rashiIndex == rashiIdx }.joinToString(" ") { it.shortCode }
        drawCenteredText(
            text = if (isAsc) "Asc" else "${rashiIdx + 1}",
            x = pt.x,
            y = pt.y - 10f,
            color = if (isAsc) accentColor else textColor.copy(alpha = 0.65f),
            sizePx = 24f,
            bold = isAsc
        )
        if (occupants.isNotEmpty()) {
            drawCenteredText(occupants, pt.x, pt.y + 18f, textColor, 26f, true)
        }
    }
}

private fun DrawScope.drawCenteredText(
    text: String,
    x: Float,
    y: Float,
    color: Color,
    sizePx: Float,
    bold: Boolean
) {
    val paint = Paint().apply {
        this.color = color.toArgb()
        textSize = sizePx
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }
    drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
}

// ============================================================================
// 5. JETPACK COMPOSE UI
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyAstroTalkApp(repository: BirthProfileRepository) {
    var profile by remember { mutableStateOf(BirthProfile()) }
    var tradition by remember { mutableStateOf(AstroTradition.VEDIC) }
    var chartStyle by remember { mutableStateOf(IndianChartStyle.NORTH) }
    var ayanamsa by remember { mutableStateOf(AyanamsaSystem.LAHIRI) }
    var selectedTab by remember { mutableIntStateOf(0) }

    var nameInput by remember { mutableStateOf(profile.fullName) }
    var dateInput by remember { mutableStateOf("1969-05-30") }
    var timeInput by remember { mutableStateOf("12:00") }
    var utcOffsetInput by remember { mutableStateOf(profile.utcOffsetHours.toString()) }
    var placeInput by remember { mutableStateOf(profile.placeName) }
    var latInput by remember { mutableStateOf(profile.latitude.toString()) }
    var lonInput by remember { mutableStateOf(profile.longitude.toString()) }
    var selectedProfileId by remember { mutableStateOf<BirthProfileId?>(null) }
    var profileFeedback by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val savedProfiles by produceState(
        initialValue = emptyList<SavedBirthProfile>(),
        repository
    ) {
        repository.observeAll().collect { value = it }
    }

    val chartResult = remember(profile, tradition, ayanamsa) {
        WesternVedicAstroEngine.calculateChart(profile, tradition, ayanamsa)
    }
    val bookInsights = remember(chartResult) {
        BookRuleEngine.evaluate(chartResult)
    }

    val tabs = listOf("Chart & Planets", "Dasha & Panchang", "Numerology & Books", "Birth Details")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("MYASTROTALK", fontWeight = FontWeight.Bold)
                        Text(
                            "${chartResult.ascendantRashiName} Lagna • ${ayanamsa.label}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            PrimaryScrollableTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> ChartAndPlanetsTab(
                        chart = chartResult,
                        tradition = tradition,
                        onTraditionChange = { tradition = it },
                        chartStyle = chartStyle,
                        onChartStyleChange = { chartStyle = it },
                        ayanamsa = ayanamsa,
                        onAyanamsaChange = { ayanamsa = it }
                    )
                    1 -> DashaAndPanchangTab(chartResult)
                    2 -> NumerologyAndBooksTab(chartResult, bookInsights)
                    3 -> BirthDetailsTab(
                        name = nameInput,
                        onNameChange = { nameInput = it },
                        date = dateInput,
                        onDateChange = { dateInput = it },
                        time = timeInput,
                        onTimeChange = { timeInput = it },
                        utcOffset = utcOffsetInput,
                        onUtcOffsetChange = { utcOffsetInput = it },
                        place = placeInput,
                        onPlaceChange = { placeInput = it },
                        lat = latInput,
                        onLatChange = { latInput = it },
                        lon = lonInput,
                        onLonChange = { lonInput = it },
                        savedProfiles = savedProfiles,
                        selectedProfileId = selectedProfileId,
                        feedback = profileFeedback,
                        onNewProfile = {
                            selectedProfileId = null
                            nameInput = ""
                            dateInput = ""
                            timeInput = ""
                            utcOffsetInput = "5.5"
                            placeInput = ""
                            latInput = ""
                            lonInput = ""
                            profileFeedback = "Enter details for a new birth profile."
                        },
                        onSelectProfile = { saved ->
                            profile = saved.toChartProfile()
                            selectedProfileId = saved.id
                            nameInput = saved.fullName
                            dateInput = saved.dateOfBirth.toString()
                            timeInput = saved.timeOfBirth.toString().substring(0, 5)
                            utcOffsetInput = saved.utcOffsetHours.toString()
                            placeInput = saved.placeName
                            latInput = saved.latitude.toString()
                            lonInput = saved.longitude.toString()
                            profileFeedback = "Loaded " + saved.fullName + ". Chart, Dasha, Panchang and Numerology recalculated."
                            selectedTab = 0
                        },
                        onSaveProfile = {
                            val validation = BirthProfileValidator.validate(
                                BirthProfileInput(
                                    fullName = nameInput,
                                    dateOfBirth = dateInput,
                                    timeOfBirth = timeInput,
                                    utcOffsetHours = utcOffsetInput,
                                    placeName = placeInput,
                                    latitude = latInput,
                                    longitude = lonInput,
                                    profileId = selectedProfileId
                                )
                            )
                            when (validation) {
                                is BirthProfileValidationResult.Invalid -> {
                                    profileFeedback = validation.errors.joinToString("\n") { it.message }
                                }
                                is BirthProfileValidationResult.Valid -> {
                                    scope.launch {
                                        runCatching {
                                            if (selectedProfileId == null) {
                                                repository.save(validation.profile)
                                            } else if (!repository.update(validation.profile)) {
                                                error("The selected birth profile no longer exists.")
                                            }
                                        }.onSuccess {
                                            profile = validation.profile.toChartProfile()
                                            selectedProfileId = validation.profile.id
                                            profileFeedback = "Birth profile saved. Chart, Dasha, Panchang and Numerology recalculated."
                                        }.onFailure {
                                            profileFeedback = "Could not save profile: " +
                                                (it.localizedMessage ?: "unknown error")
                                        }
                                    }
                                }
                            }
                        },
                        onApply = {
                            val validation = BirthProfileValidator.validate(
                                BirthProfileInput(
                                    fullName = nameInput,
                                    dateOfBirth = dateInput,
                                    timeOfBirth = timeInput,
                                    utcOffsetHours = utcOffsetInput,
                                    placeName = placeInput,
                                    latitude = latInput,
                                    longitude = lonInput,
                                    profileId = selectedProfileId
                                )
                            )
                            when (validation) {
                                is BirthProfileValidationResult.Invalid -> {
                                    profileFeedback = validation.errors.joinToString("\n") { it.message }
                                }
                                is BirthProfileValidationResult.Valid -> {
                                    profile = validation.profile.toChartProfile()
                                    profileFeedback = "Chart, Dasha, Panchang and Numerology recalculated."
                                    selectedTab = 0
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
@Composable
private fun ChartAndPlanetsTab(
    chart: AstroChartResult,
    tradition: AstroTradition,
    onTraditionChange: (AstroTradition) -> Unit,
    chartStyle: IndianChartStyle,
    onChartStyleChange: (IndianChartStyle) -> Unit,
    ayanamsa: AyanamsaSystem,
    onAyanamsaChange: (AyanamsaSystem) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AstroTradition.entries.forEach { item ->
            FilterChip(
                selected = tradition == item,
                onClick = { onTraditionChange(item) },
                label = { Text(item.label) }
            )
        }
    }

    if (tradition == AstroTradition.VEDIC) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AyanamsaSystem.entries.forEach { item ->
                FilterChip(
                    selected = ayanamsa == item,
                    onClick = { onAyanamsaChange(item) },
                    label = { Text(item.name) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IndianChartStyle.entries.forEach { style ->
                FilterChip(
                    selected = chartStyle == style,
                    onClick = { onChartStyleChange(style) },
                    label = { Text(style.name) }
                )
            }
        }
    }

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "${chart.profile.fullName} • ${chart.profile.placeName}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = String.format(
                    Locale.US,
                    "Ayanamsa: %.4f° | Opposite-Cusp Symmetry Error: %.4f°",
                    chart.ayanamsaDegrees,
                    chart.oppositeCuspErrorMax
                ),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
            IndianAstroChartCanvas(chart = chart, style = chartStyle)
        }
    }

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Planetary Longitudes & Nakshatra Pada", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            HorizontalDivider()
            chart.planets.forEach { p ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${p.name}${if (p.isRetrograde) " (R)" else ""}",
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "%s %.2f° • H%d • %s P%d",
                            p.rashiName.substringBefore(" "),
                            p.degreeInRashi,
                            p.house,
                            p.nakshatra,
                            p.pada
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun DashaAndPanchangTab(chart: AstroChartResult) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Birth Panchang (${chart.profile.placeName})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            HorizontalDivider()
            Text("Vara (Weekday): ${chart.panchang.vara}")
            Text("Tithi: ${chart.panchang.tithi}")
            Text("Nakshatra: ${chart.panchang.nakshatra}")
            Text("Yoga: ${chart.panchang.yoga}")
            Text("Sunrise / Sunset: ${chart.panchang.sunriseLocal} – ${chart.panchang.sunsetLocal}")
            Text("Rahu Kaal: ${chart.panchang.rahuKaalWindow}")
        }
    }

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Vimshottari Mahadasha (120-Year Cycle)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            HorizontalDivider()
            chart.dashaPeriods.forEach { d ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (d.isCurrent) "${d.lord} (Active)" else d.lord,
                        fontWeight = if (d.isCurrent) FontWeight.Bold else FontWeight.Normal,
                        color = if (d.isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f – %.1f (%.1f yrs)", d.startYear, d.endYear, d.durationYears),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun NumerologyAndBooksTab(chart: AstroChartResult, insights: List<BookInsight>) {
    val num = chart.numerology
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Pythagorean & Chaldean Numerology", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            HorizontalDivider()
            Text("Pythagorean Life Path: ${num.pythagoreanLifePath}")
            Text("Pythagorean Destiny / Expression: ${num.pythagoreanDestiny}")
            Text("Chaldean Name Number: ${num.chaldeanNameNumber} (Compound ${num.chaldeanCompound})")
            Text("Current Personal Year: ${num.personalYear}")
        }
    }

    insights.forEach { insight ->
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(insight.traditionTag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(insight.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(insight.explanation, style = MaterialTheme.typography.bodyMedium)
                Text("Source: ${insight.sourceBook}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun BirthDetailsTab(
    name: String, onNameChange: (String) -> Unit,
    date: String, onDateChange: (String) -> Unit,
    time: String, onTimeChange: (String) -> Unit,
    utcOffset: String, onUtcOffsetChange: (String) -> Unit,
    place: String, onPlaceChange: (String) -> Unit,
    lat: String, onLatChange: (String) -> Unit,
    lon: String, onLonChange: (String) -> Unit,
    savedProfiles: List<SavedBirthProfile>,
    selectedProfileId: BirthProfileId?,
    feedback: String?,
    onNewProfile: () -> Unit,
    onSelectProfile: (SavedBirthProfile) -> Unit,
    onSaveProfile: () -> Unit,
    onApply: () -> Unit
) {
    val context = LocalContext.current
    var placeSuggestions by remember { mutableStateOf<List<Address>>(emptyList()) }
    var placeLookupMessage by remember { mutableStateOf<String?>(null) }
    var placeLookupRequested by remember { mutableStateOf(false) }

    LaunchedEffect(place, placeLookupRequested) {
        if (!placeLookupRequested) return@LaunchedEffect
        val query = place.trim()
        placeSuggestions = emptyList()
        placeLookupMessage = null
        if (query.length < 3) {
            placeLookupRequested = false
            return@LaunchedEffect
        }
        delay(800)
        val matches = runCatching {
            withContext(Dispatchers.IO) {
                if (!Geocoder.isPresent()) emptyList()
                else Geocoder(context, Locale.getDefault())
                    .getFromLocationName(query, 5)
                    .orEmpty()
            }
        }.getOrElse { emptyList() }
        if (place.trim() == query) {
            placeSuggestions = matches
            placeLookupMessage = if (matches.isEmpty()) {
                "No matching place found. You can enter coordinates manually."
            } else {
                "Select a matching place to fill its coordinates."
            }
        }
        placeLookupRequested = false
    }

    Text("Saved birth profiles", style = MaterialTheme.typography.titleMedium)
    if (savedProfiles.isEmpty()) Text("No saved profiles yet.")
    else savedProfiles.forEach { saved ->
        TextButton(onClick = { onSelectProfile(saved) }, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "${if (saved.id == selectedProfileId) "✓ " else ""}${saved.fullName} • ${saved.dateOfBirth} • ${saved.placeName}",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    if (selectedProfileId != null) {
        TextButton(onClick = onNewProfile) {
            Text("Create a new profile")
        }
    }
    HorizontalDivider()
    Text(if (selectedProfileId == null) "New birth profile" else "Edit selected birth profile",
        style = MaterialTheme.typography.titleMedium)
    val fieldTextStyle = MaterialTheme.typography.bodyLarge
    val fieldLabel: @Composable (String) -> Unit = { label ->
        Text(label, fontSize = 14.sp)
    }
    OutlinedTextField(
        value = name, onValueChange = onNameChange,
        label = { fieldLabel("Full Name") },
        textStyle = fieldTextStyle,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = date, onValueChange = onDateChange,
        label = { fieldLabel("Birth Date (YYYY-MM-DD)") },
        textStyle = fieldTextStyle,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = time, onValueChange = onTimeChange,
        label = { fieldLabel("Birth Time (HH:MM 24h)") },
        textStyle = fieldTextStyle,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = utcOffset, onValueChange = onUtcOffsetChange,
        label = { fieldLabel("UTC Offset (hours)") },
        textStyle = fieldTextStyle,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth()
    )
    Column {
        OutlinedTextField(
            value = place,
            onValueChange = { value ->
                onPlaceChange(value)
                placeLookupRequested = true
            },
            label = { fieldLabel("Birth Place") },
            textStyle = fieldTextStyle,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.fillMaxWidth()
        )
        DropdownMenu(
            expanded = placeSuggestions.isNotEmpty(),
            onDismissRequest = { placeSuggestions = emptyList() },
            modifier = Modifier.fillMaxWidth()
        ) {
            placeSuggestions.forEach { address ->
                val suggestion = address.getAddressLine(0)
                    ?: listOfNotNull(address.locality, address.adminArea, address.countryName).joinToString(", ")
                DropdownMenuItem(
                    text = { Text(suggestion, fontSize = 16.sp) },
                    onClick = {
                        placeLookupRequested = false
                        onPlaceChange(suggestion)
                        onLatChange(String.format(Locale.US, "%.6f", address.latitude))
                        onLonChange(String.format(Locale.US, "%.6f", address.longitude))
                        placeSuggestions = emptyList()
                        placeLookupMessage = "Coordinates filled from the selected place."
                    }
                )
            }
        }
        placeLookupMessage?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = lat, onValueChange = onLatChange,
            label = { fieldLabel("Latitude") },
            textStyle = fieldTextStyle,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = lon, onValueChange = onLonChange,
            label = { fieldLabel("Longitude") },
            textStyle = fieldTextStyle,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            modifier = Modifier.weight(1f)
        )
    }
    Button(onClick = onSaveProfile, modifier = Modifier.fillMaxWidth()) {
        Text(if (selectedProfileId == null) "Validate and save profile" else "Validate and update profile")
    }
    Button(onClick = onApply, modifier = Modifier.fillMaxWidth()) { Text("Recalculate Chart & Rules") }
    feedback?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
}

private fun SavedBirthProfile.toChartProfile(): BirthProfile = BirthProfile(
    fullName = fullName, year = dateOfBirth.year, month = dateOfBirth.monthValue, day = dateOfBirth.dayOfMonth,
    hour = timeOfBirth.hour, minute = timeOfBirth.minute, utcOffsetHours = utcOffsetHours,
    placeName = placeName, latitude = latitude, longitude = longitude
)
