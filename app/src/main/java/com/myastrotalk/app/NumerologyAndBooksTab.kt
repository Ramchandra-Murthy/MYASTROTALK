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
import com.myastrotalk.domain.model.FullReadingReport
import com.myastrotalk.domain.model.YogaDignity

@Composable
internal fun NumerologyAndBooksTab(
    chart: AstroChartResult,
    readingReport: FullReadingReport
) {
    val num = chart.numerology

    // Existing numerology card — unchanged.
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "Pythagorean & Chaldean Numerology",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider()
            Text("Pythagorean Life Path: ${num.pythagoreanLifePath}")
            Text("Pythagorean Destiny / Expression: ${num.pythagoreanDestiny}")
            Text("Chaldean Name Number: ${num.chaldeanNameNumber} (Compound ${num.chaldeanCompound})")
            Text("Current Personal Year: ${num.personalYear}")
        }
    }

    // New Pancha Mahapurusha Yoga section.
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Pancha Mahapurusha Yogas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider()

            when {
                readingReport.tradition == AstroTradition.WESTERN -> {
                    Text(
                        "Pancha Mahapurusha Yoga detection is not applied " +
                            "to Western charts in the current implementation."
                    )
                }

                readingReport.panchaMahapurushaYogas.isEmpty() -> {
                    Text(
                        "No basic sign-and-Kendra conditions detected " +
                            "by the current detector."
                    )
                }

                else -> {
                    readingReport.panchaMahapurushaYogas.forEach { yoga ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                yoga.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Planet: ${yoga.planet.westernName}")
                            Text("Sign: ${yoga.sign.vedicName}")
                            Text("House: ${yoga.house}")
                            Text(
                                "Dignity: ${
                                    when (yoga.dignity) {
                                        YogaDignity.OWN_SIGN -> "Own sign"
                                        YogaDignity.EXALTED -> "Exalted"
                                        YogaDignity.OWN_AND_EXALTED ->
                                            "Own sign and exalted"
                                    }
                                }"
                            )
                            Text(yoga.explanation)
                        }
                        HorizontalDivider()
                    }
                }
            }

            Text(
                "Scope: The current detector checks basic sign-and-Kendra " +
                    "conditions only. It does not assess strength, cancellation, " +
                    "combustion, aspects, or other additional classical qualifications.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // Existing book insight cards — same content and order.
    readingReport.bookInsights.forEach { insight ->
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    insight.traditionTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    insight.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(insight.explanation, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Source: ${insight.sourceBook}",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}
