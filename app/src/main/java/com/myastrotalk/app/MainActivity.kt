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
import com.myastrotalk.domain.AstroNumerologyCoordinator
import com.myastrotalk.domain.model.ChartSnapshot
import com.myastrotalk.domain.model.FullReadingReport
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
    val readingCoordinator = remember {
        AstroNumerologyCoordinator()
    }

    val chartSnapshot = remember(chartResult) {
        ChartSnapshot.fromAstroChartResult(chartResult)
    }

    val readingReport: FullReadingReport = remember(
        readingCoordinator,
        chartSnapshot,
        profile,
        bookInsights
    ) {
        readingCoordinator.buildReport(
            snapshot = chartSnapshot,
            profile = profile,
            precomputedInsights = bookInsights
        )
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
                    2 -> NumerologyAndBooksTab(
                        chart = chartResult,
                        readingReport = readingReport
                    )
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
