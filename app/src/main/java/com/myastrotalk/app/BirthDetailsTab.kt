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

@Composable
internal fun BirthDetailsTab(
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
                text = "${if (saved.id == selectedProfileId) "âœ“ " else ""}${saved.fullName} â€¢ ${saved.dateOfBirth} â€¢ ${saved.placeName}",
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

internal fun SavedBirthProfile.toChartProfile(): BirthProfile = BirthProfile(
    fullName = fullName, year = dateOfBirth.year, month = dateOfBirth.monthValue, day = dateOfBirth.dayOfMonth,
    hour = timeOfBirth.hour, minute = timeOfBirth.minute, utcOffsetHours = utcOffsetHours,
    placeName = placeName, latitude = latitude, longitude = longitude
)
