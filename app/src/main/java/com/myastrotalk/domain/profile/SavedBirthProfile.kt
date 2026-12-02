package com.myastrotalk.domain.profile

import java.time.LocalDate
import java.time.LocalTime
import kotlin.ConsistentCopyVisibility

/**
 * Typed birth profile produced by [BirthProfileValidator].
 *
 * The internal constructor keeps ordinary callers on the validation path.
 * Persistence can later reconstitute records through the same validated
 * contract, while retaining the stable [id].
 */
@ConsistentCopyVisibility
data class SavedBirthProfile internal constructor(
    val id: BirthProfileId,
    val fullName: String,
    val dateOfBirth: LocalDate,
    val timeOfBirth: LocalTime,
    val utcOffsetHours: Double,
    val placeName: String,
    val latitude: Double,
    val longitude: Double
)
