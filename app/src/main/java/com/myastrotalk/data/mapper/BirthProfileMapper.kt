package com.myastrotalk.data.mapper

import com.myastrotalk.data.local.entity.BirthProfileEntity
import com.myastrotalk.domain.profile.BirthProfileId
import com.myastrotalk.domain.profile.BirthProfileInput
import com.myastrotalk.domain.profile.BirthProfileValidationResult
import com.myastrotalk.domain.profile.BirthProfileValidator
import com.myastrotalk.domain.profile.SavedBirthProfile
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.UUID

/**
 * Converts between the validated domain profile and its Room representation.
 *
 * Persisted values are validated through [BirthProfileValidator]. The mapper
 * also rejects non-canonical representations rather than silently trimming,
 * normalizing, or replacing stored values.
 */
object BirthProfileMapper {
    private val timeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT)

    fun toEntity(profile: SavedBirthProfile): BirthProfileEntity {
        requireCanonicalId(profile.id.value)

        return BirthProfileEntity(
            id = profile.id.value,
            fullName = profile.fullName,
            dateOfBirth = profile.dateOfBirth.toString(),
            timeOfBirth = profile.timeOfBirth.format(timeFormatter),
            utcOffsetHours = profile.utcOffsetHours,
            placeName = profile.placeName,
            latitude = profile.latitude,
            longitude = profile.longitude
        )
    }

    fun toDomain(entity: BirthProfileEntity): SavedBirthProfile {
        val profileId = requireCanonicalId(entity.id)

        val result = BirthProfileValidator.validate(
            BirthProfileInput(
                fullName = entity.fullName,
                dateOfBirth = entity.dateOfBirth,
                timeOfBirth = entity.timeOfBirth,
                utcOffsetHours = entity.utcOffsetHours.toString(),
                placeName = entity.placeName,
                latitude = entity.latitude.toString(),
                longitude = entity.longitude.toString(),
                profileId = profileId
            )
        )

        val profile = when (result) {
            is BirthProfileValidationResult.Valid -> result.profile
            is BirthProfileValidationResult.Invalid -> {
                val details = result.errors.joinToString { "${it.field}: ${it.code}" }
                throw IllegalArgumentException("Invalid persisted birth profile: $details")
            }
        }

        require(profile.fullName == entity.fullName) {
            "Persisted fullName must already be trimmed."
        }
        require(profile.placeName == entity.placeName) {
            "Persisted placeName must already be trimmed."
        }
        require(profile.dateOfBirth.toString() == entity.dateOfBirth) {
            "Persisted dateOfBirth must use canonical YYYY-MM-DD format."
        }
        require(profile.timeOfBirth.format(timeFormatter) == entity.timeOfBirth) {
            "Persisted timeOfBirth must use canonical HH:mm format."
        }

        return profile
    }

    private fun requireCanonicalId(value: String): BirthProfileId {
        val canonical = try {
            UUID.fromString(value).toString()
        } catch (exception: IllegalArgumentException) {
            throw IllegalArgumentException("Persisted birth profile ID must be a UUID.", exception)
        }

        require(canonical == value) {
            "Persisted birth profile ID must be a canonical lowercase UUID."
        }

        return BirthProfileId.from(value)
    }
}
