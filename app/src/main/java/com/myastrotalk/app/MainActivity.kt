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
import java.time.LocalDate
import java.util.Locale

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
enum class IndianChartStyle(val label: String) {
    NORTH("North Indian (Diamond)"),
    SOUTH("South Indian (Grid)"),
    EAST("East Indian (Maithili)")
}


// ============================================================================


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

    val referenceYear = LocalDate.now().year
    val chartResult = remember(profile, tradition, ayanamsa, referenceYear) {
        WesternVedicAstroEngine.calculateChart(
            profile = profile,
            tradition = tradition,
            ayanamsa = ayanamsa,
            referenceYear = referenceYear
        )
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

