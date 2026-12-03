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

internal enum class IndianChartStyle(val label: String) {
    NORTH("North Indian (Diamond)"),
    SOUTH("South Indian (Grid)"),
    EAST("East Indian (Maithili)")
}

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

@Composable
internal fun ChartAndPlanetsTab(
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
