package com.myastrotalk.domain.profile

enum class BirthProfileField {
    FULL_NAME,
    DATE_OF_BIRTH,
    TIME_OF_BIRTH,
    UTC_OFFSET_HOURS,
    PLACE_NAME,
    LATITUDE,
    LONGITUDE
}

enum class BirthProfileValidationCode {
    REQUIRED,
    INVALID_FORMAT,
    NON_FINITE,
    OUT_OF_RANGE
}

data class BirthProfileValidationError(
    val field: BirthProfileField,
    val code: BirthProfileValidationCode,
    val message: String
)

sealed interface BirthProfileValidationResult {
    data class Valid(
        val profile: SavedBirthProfile
    ) : BirthProfileValidationResult

    data class Invalid(
        val errors: List<BirthProfileValidationError>
    ) : BirthProfileValidationResult
}
