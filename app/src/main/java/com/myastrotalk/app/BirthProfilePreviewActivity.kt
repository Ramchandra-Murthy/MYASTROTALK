package com.myastrotalk.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myastrotalk.domain.profile.BirthProfileId
import com.myastrotalk.domain.profile.BirthProfileInput
import com.myastrotalk.domain.profile.BirthProfileRepository
import com.myastrotalk.domain.profile.BirthProfileValidationResult
import com.myastrotalk.domain.profile.BirthProfileValidator
import com.myastrotalk.domain.profile.SavedBirthProfile
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class BirthProfilePreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = (application as MyAstroTalkApplication)
            .container.birthProfileRepository
        setContent {
            MaterialTheme {
                BirthProfilePreviewScreen(
                    repository = repository,
                    onOpenAstrologyWorkspace = {
                        startActivity(Intent(this, MainActivity::class.java))
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthProfilePreviewScreen(
    repository: BirthProfileRepository,
    onOpenAstrologyWorkspace: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var dateOfBirth by remember { mutableStateOf("") }
    var timeOfBirth by remember { mutableStateOf("") }
    var utcOffset by remember { mutableStateOf("5.5") }
    var placeName by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<BirthProfileId?>(null) }
    val scope = rememberCoroutineScope()
    val profiles by produceState(
        initialValue = emptyList<SavedBirthProfile>(),
        repository
    ) {
        repository.observeAll().collect { value = it }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("MYASTROTALK", fontWeight = FontWeight.Bold)
                        Text("Birth profile workspace", style = MaterialTheme.typography.labelMedium)
                    }
                }
            )
        }
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Create a birth profile", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Enter the birth details you want to save on this device.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = dateOfBirth,
                        onValueChange = { dateOfBirth = it },
                        label = { Text("Birth date (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = timeOfBirth,
                        onValueChange = { timeOfBirth = it },
                        label = { Text("Birth time (HH:mm, 24-hour)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = utcOffset,
                        onValueChange = { utcOffset = it },
                        label = { Text("UTC offset in hours") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = placeName,
                        onValueChange = { placeName = it },
                        label = { Text("Birth place") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = latitude,
                            onValueChange = { latitude = it },
                            label = { Text("Latitude") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = longitude,
                            onValueChange = { longitude = it },
                            label = { Text("Longitude") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Button(
                        onClick = {
                            val validation = BirthProfileValidator.validate(
                                BirthProfileInput(
                                    fullName = fullName,
                                    dateOfBirth = dateOfBirth,
                                    timeOfBirth = timeOfBirth,
                                    utcOffsetHours = utcOffset,
                                    placeName = placeName,
                                    latitude = latitude,
                                    longitude = longitude
                                )
                            )
                            when (validation) {
                                is BirthProfileValidationResult.Invalid -> {
                                    feedback = validation.errors.joinToString("\n") { it.message }
                                }
                                is BirthProfileValidationResult.Valid -> {
                                    scope.launch {
                                        runCatching { repository.save(validation.profile) }
                                            .onSuccess {
                                                feedback = "Birth profile saved."
                                                fullName = ""
                                                dateOfBirth = ""
                                                timeOfBirth = ""
                                                placeName = ""
                                                latitude = ""
                                                longitude = ""
                                            }
                                            .onFailure {
                                                feedback = "Could not save profile: ${it.localizedMessage ?: "unknown error"}"
                                            }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Validate and save profile")
                    }
                    feedback?.let {
                        Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Saved profiles", style = MaterialTheme.typography.titleLarge)
                Text("${profiles.size} saved", style = MaterialTheme.typography.labelLarge)
            }
            if (profiles.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No saved profiles yet. Add one using the form above.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                profiles.forEach { profile ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(profile.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Born: ${profile.dateOfBirth} at ${profile.timeOfBirth}")
                            Text("Place: ${profile.placeName}")
                            Text("Coordinates: ${profile.latitude}, ${profile.longitude}")
                            Text("UTC offset: ${profile.utcOffsetHours}")
                            HorizontalDivider()
                            TextButton(onClick = { pendingDelete = profile.id }) {
                                Text("Delete profile")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onOpenAstrologyWorkspace,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open astrology chart workspace")
            }
            Text(
                "The chart workspace is the existing MYASTROTALK screen. Passing a selected saved profile into its chart calculation is a separate integration step.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    pendingDelete?.let { profileId ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete birth profile?") },
            text = { Text("This removes the selected profile from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        scope.launch {
                            runCatching { repository.deleteById(profileId) }
                                .onFailure {
                                    feedback = "Could not delete profile: ${it.localizedMessage ?: "unknown error"}"
                                }
                        }
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
