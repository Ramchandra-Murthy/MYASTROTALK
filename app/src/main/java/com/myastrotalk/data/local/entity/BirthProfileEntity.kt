package com.myastrotalk.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room representation of a validated saved birth profile.
 *
 * Date and time use strict ISO date (YYYY-MM-DD) and 24-hour time (HH:mm)
 * representations. Domain validation remains the mapper's responsibility.
 */
@Entity(tableName = "birth_profiles")
data class BirthProfileEntity(
    @PrimaryKey
    val id: String,
    val fullName: String,
    val dateOfBirth: String,
    val timeOfBirth: String,
    val utcOffsetHours: Double,
    val placeName: String,
    val latitude: Double,
    val longitude: Double
)
