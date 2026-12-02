package com.myastrotalk.data.mapper

import com.myastrotalk.data.local.entity.BirthProfileEntity
import com.myastrotalk.domain.profile.BirthProfileId
import com.myastrotalk.domain.profile.BirthProfileInput
import com.myastrotalk.domain.profile.BirthProfileValidationResult
import com.myastrotalk.domain.profile.BirthProfileValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

class BirthProfileMapperTest {
    private fun validProfile() =
        when (
            val result = BirthProfileValidator.validate(
                BirthProfileInput(
                    fullName = "Example Person",
                    dateOfBirth = "2000-02-29",
                    timeOfBirth = "09:30",
                    utcOffsetHours = "5.5",
                    placeName = "Mumbai, India",
                    latitude = "19.076",
                    longitude = "72.8777"
                )
            )
        ) {
            is BirthProfileValidationResult.Valid -> result.profile
            is BirthProfileValidationResult.Invalid -> error("Test fixture is invalid: ${result.errors}")
        }

    private fun validEntity(): BirthProfileEntity =
        BirthProfileMapper.toEntity(validProfile())

    @Test
    fun mapsDomainProfileToEntityAndBackWithoutChangingValuesOrId() {
        val profile = validProfile()

        val entity = BirthProfileMapper.toEntity(profile)
        val restored = BirthProfileMapper.toDomain(entity)

        assertEquals(profile.id.value, entity.id)
        assertEquals("2000-02-29", entity.dateOfBirth)
        assertEquals("09:30", entity.timeOfBirth)
        assertEquals(LocalDate.of(2000, 2, 29), restored.dateOfBirth)
        assertEquals(LocalTime.of(9, 30), restored.timeOfBirth)
        assertEquals(profile, restored)
    }

    @Test
    fun preservesCanonicalLowercaseUuidAtBothBoundaries() {
        val profile = validProfile()
        val entity = BirthProfileMapper.toEntity(profile)

        assertEquals(profile.id.value, entity.id)
        assertEquals(entity.id, BirthProfileMapper.toDomain(entity).id.value)
        assertEquals(entity.id, entity.id.lowercase())
        assertEquals(UUID.fromString(entity.id).toString(), entity.id)
    }

    @Test
    fun rejectsUppercaseUuidWhenReadingPersistedEntity() {
        val uppercaseId = UUID.randomUUID().toString().uppercase()

        assertThrows(IllegalArgumentException::class.java) {
            BirthProfileMapper.toDomain(validEntity().copy(id = uppercaseId))
        }
    }

    @Test
    fun rejectsMalformedUuidWhenReadingPersistedEntity() {
        assertThrows(IllegalArgumentException::class.java) {
            BirthProfileMapper.toDomain(validEntity().copy(id = "not-a-uuid"))
        }
    }

    @Test
    fun rejectsNonCanonicalUuidWhenWritingEntity() {
        val uppercaseId = UUID.randomUUID().toString().uppercase()
        val profile = validProfile().copy(id = BirthProfileId.from(uppercaseId))

        assertThrows(IllegalArgumentException::class.java) {
            BirthProfileMapper.toEntity(profile)
        }
    }

    @Test
    fun rejectsInvalidPersistedCalendarDate() {
        assertThrows(IllegalArgumentException::class.java) {
            BirthProfileMapper.toDomain(validEntity().copy(dateOfBirth = "2025-02-29"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BirthProfileMapper.toDomain(validEntity().copy(dateOfBirth = "2000-2-29"))
        }
    }

    @Test
    fun rejectsInvalidOrNonCanonicalPersistedTime() {
        listOf("24:00", "9:30", "09:30:00").forEach { value ->
            assertThrows(IllegalArgumentException::class.java) {
                BirthProfileMapper.toDomain(validEntity().copy(timeOfBirth = value))
            }
        }
    }

    @Test
    fun rejectsPersistedValuesThatValidatorWouldTrim() {
        assertThrows(IllegalArgumentException::class.java) {
            BirthProfileMapper.toDomain(validEntity().copy(fullName = " Example Person "))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BirthProfileMapper.toDomain(validEntity().copy(placeName = " Mumbai, India "))
        }
    }

    @Test
    fun rejectsBlankRequiredPersistedFields() {
        assertThrows(IllegalArgumentException::class.java) {
            BirthProfileMapper.toDomain(validEntity().copy(fullName = " "))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BirthProfileMapper.toDomain(validEntity().copy(placeName = ""))
        }
    }

    @Test
    fun rejectsPersistedNumbersOutsideValidatorRanges() {
        assertThrows(IllegalArgumentException::class.java) {
            BirthProfileMapper.toDomain(validEntity().copy(utcOffsetHours = 14.01))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BirthProfileMapper.toDomain(validEntity().copy(latitude = 90.01))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BirthProfileMapper.toDomain(validEntity().copy(longitude = -180.01))
        }
    }

    @Test
    fun rejectsNonFinitePersistedNumbers() {
        assertThrows(IllegalArgumentException::class.java) {
            BirthProfileMapper.toDomain(validEntity().copy(utcOffsetHours = Double.NaN))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BirthProfileMapper.toDomain(validEntity().copy(latitude = Double.POSITIVE_INFINITY))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BirthProfileMapper.toDomain(validEntity().copy(longitude = Double.NEGATIVE_INFINITY))
        }
    }
}
