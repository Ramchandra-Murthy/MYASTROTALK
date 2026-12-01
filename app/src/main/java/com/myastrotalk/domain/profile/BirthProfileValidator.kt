package com.myastrotalk.domain.profile

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/**
 * Validates untrusted profile input without silently correcting or clamping it.
 *
 * Any valid calendar date is accepted, including future dates. Timezone/DST
 * resolution is intentionally outside this foundation's scope.
 */
object BirthProfileValidator {
    private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val timeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT)

    fun validate(input: BirthProfileInput): BirthProfileValidationResult {
        val errors = mutableListOf<BirthProfileValidationError>()

        val fullName = input.fullName.trim().also {
            if (it.isEmpty()) {
                errors += error(BirthProfileField.FULL_NAME, BirthProfileValidationCode.REQUIRED,
                    "Enter a name for this birth profile.")
            }
        }

        val dateOfBirth = parseDate(input.dateOfBirth, errors)
        val timeOfBirth = parseTime(input.timeOfBirth, errors)

        val utcOffsetHours = parseNumber(
            input.utcOffsetHours, BirthProfileField.UTC_OFFSET_HOURS, "UTC offset", errors
        )?.also {
            if (it !in -14.0..14.0) {
                errors += error(BirthProfileField.UTC_OFFSET_HOURS, BirthProfileValidationCode.OUT_OF_RANGE,
                    "UTC offset must be between -14 and +14 hours.")
            }
        }

        val placeName = input.placeName.trim().also {
            if (it.isEmpty()) {
                errors += error(BirthProfileField.PLACE_NAME, BirthProfileValidationCode.REQUIRED,
                    "Enter the birth place.")
            }
        }

        val latitude = parseNumber(input.latitude, BirthProfileField.LATITUDE, "Latitude", errors)
            ?.also {
                if (it !in -90.0..90.0) {
                    errors += error(BirthProfileField.LATITUDE, BirthProfileValidationCode.OUT_OF_RANGE,
                        "Latitude must be between -90 and +90 degrees.")
                }
            }

        val longitude = parseNumber(input.longitude, BirthProfileField.LONGITUDE, "Longitude", errors)
            ?.also {
                if (it !in -180.0..180.0) {
                    errors += error(BirthProfileField.LONGITUDE, BirthProfileValidationCode.OUT_OF_RANGE,
                        "Longitude must be between -180 and +180 degrees.")
                }
            }

        if (errors.isNotEmpty()) {
            return BirthProfileValidationResult.Invalid(errors.toList())
        }

        // All nullable parsed values are known to be present when errors is empty.
        return BirthProfileValidationResult.Valid(
            SavedBirthProfile(
                id = input.profileId ?: BirthProfileId.generate(),
                fullName = fullName,
                dateOfBirth = requireNotNull(dateOfBirth),
                timeOfBirth = requireNotNull(timeOfBirth),
                utcOffsetHours = requireNotNull(utcOffsetHours),
                placeName = placeName,
                latitude = requireNotNull(latitude),
                longitude = requireNotNull(longitude)
            )
        )
    }

    private fun parseDate(
        raw: String,
        errors: MutableList<BirthProfileValidationError>
    ): LocalDate? {
        if (raw.isBlank()) {
            errors += error(BirthProfileField.DATE_OF_BIRTH, BirthProfileValidationCode.REQUIRED,
                "Enter the birth date in YYYY-MM-DD format.")
            return null
        }
        return try {
            LocalDate.parse(raw, dateFormatter)
        } catch (_: Exception) {
            errors += error(BirthProfileField.DATE_OF_BIRTH, BirthProfileValidationCode.INVALID_FORMAT,
                "Birth date must be a real calendar date in YYYY-MM-DD format.")
            null
        }
    }

    private fun parseTime(
        raw: String,
        errors: MutableList<BirthProfileValidationError>
    ): LocalTime? {
        if (raw.isBlank()) {
            errors += error(BirthProfileField.TIME_OF_BIRTH, BirthProfileValidationCode.REQUIRED,
                "Enter the birth time in 24-hour HH:mm format.")
            return null
        }
        return try {
            LocalTime.parse(raw, timeFormatter)
        } catch (_: Exception) {
            errors += error(BirthProfileField.TIME_OF_BIRTH, BirthProfileValidationCode.INVALID_FORMAT,
                "Birth time must be valid 24-hour time in HH:mm format.")
            null
        }
    }

    private fun parseNumber(
        raw: String,
        field: BirthProfileField,
        label: String,
        errors: MutableList<BirthProfileValidationError>
    ): Double? {
        if (raw.isBlank()) {
            errors += error(field, BirthProfileValidationCode.REQUIRED, "$label is required.")
            return null
        }

        val parsed = raw.trim().toDoubleOrNull()
        if (parsed == null) {
            errors += error(field, BirthProfileValidationCode.INVALID_FORMAT, "$label must be numeric.")
            return null
        }
        if (!parsed.isFinite()) {
            errors += error(field, BirthProfileValidationCode.NON_FINITE, "$label must be a finite number.")
            return null
        }
        return parsed
    }

    private fun error(
        field: BirthProfileField,
        code: BirthProfileValidationCode,
        message: String
    ) = BirthProfileValidationError(field, code, message)
}
