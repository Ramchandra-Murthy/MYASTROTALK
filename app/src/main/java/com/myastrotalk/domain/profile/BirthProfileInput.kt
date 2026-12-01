package com.myastrotalk.domain.profile

/**
 * Untrusted values supplied by a caller before validation.
 *
 * Numeric values remain strings so malformed text, NaN and Infinity can be
 * reported explicitly instead of being replaced with defaults.
 *
 * Supply [profileId] when editing an existing profile; leave it null to create
 * a new profile with a generated ID.
 */
data class BirthProfileInput(
    val fullName: String,
    val dateOfBirth: String,
    val timeOfBirth: String,
    val utcOffsetHours: String,
    val placeName: String,
    val latitude: String,
    val longitude: String,
    val profileId: BirthProfileId? = null
)
