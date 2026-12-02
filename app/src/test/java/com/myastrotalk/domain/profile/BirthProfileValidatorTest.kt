package com.myastrotalk.domain.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class BirthProfileValidatorTest {
    private fun validInput(
        date: String = "2000-02-29",
        time: String = "09:30",
        offset: String = "5.5",
        latitude: String = "19.0760",
        longitude: String = "72.8777",
        name: String = "Example Person",
        place: String = "Mumbai, India",
        id: BirthProfileId? = null
    ) = BirthProfileInput(name, date, time, offset, place, latitude, longitude, id)

    private fun valid(input: BirthProfileInput): SavedBirthProfile {
        val result = BirthProfileValidator.validate(input)
        assertTrue("Expected valid profile, got $result", result is BirthProfileValidationResult.Valid)
        return (result as BirthProfileValidationResult.Valid).profile
    }

    private fun errors(input: BirthProfileInput): List<BirthProfileValidationError> {
        val result = BirthProfileValidator.validate(input)
        assertTrue("Expected invalid profile, got $result", result is BirthProfileValidationResult.Invalid)
        return (result as BirthProfileValidationResult.Invalid).errors
    }

    @Test
    fun acceptsRealLeapDay() {
        assertEquals(LocalDate.of(2000, 2, 29), valid(validInput()).dateOfBirth)
    }

    @Test
    fun rejectsLeapDayInNonLeapYear() {
        val result = errors(validInput(date = "2025-02-29"))
        assertTrue(result.any { it.field == BirthProfileField.DATE_OF_BIRTH &&
            it.code == BirthProfileValidationCode.INVALID_FORMAT })
    }

    @Test
    fun rejectsImpossibleAndMalformedCalendarDates() {
        listOf("2024-13-01", "2024-04-31", "2024-2-01", "not-a-date").forEach { date ->
            assertTrue(date, errors(validInput(date = date)).any {
                it.field == BirthProfileField.DATE_OF_BIRTH
            })
        }
    }

    @Test
    fun acceptsAnyValidFutureCalendarDate() {
        assertEquals(LocalDate.of(2099, 12, 31),
            valid(validInput(date = "2099-12-31")).dateOfBirth)
    }

    @Test
    fun acceptsMidnightAndLastMinuteOfDay() {
        assertEquals(LocalTime.MIDNIGHT, valid(validInput(time = "00:00")).timeOfBirth)
        assertEquals(LocalTime.of(23, 59), valid(validInput(time = "23:59")).timeOfBirth)
    }

    @Test
    fun rejectsInvalidOrMalformedTimes() {
        listOf("24:00", "12:60", "9:30", "12:30:00", "not-time").forEach { time ->
            assertTrue(time, errors(validInput(time = time)).any {
                it.field == BirthProfileField.TIME_OF_BIRTH &&
                    it.code == BirthProfileValidationCode.INVALID_FORMAT
            })
        }
    }

    @Test
    fun acceptsInclusiveCoordinateAndOffsetBoundaries() {
        val profile = valid(validInput(offset = "-14", latitude = "-90", longitude = "180"))
        assertEquals(-14.0, profile.utcOffsetHours, 0.0)
        assertEquals(-90.0, profile.latitude, 0.0)
        assertEquals(180.0, profile.longitude, 0.0)
    }

    @Test
    fun rejectsCoordinatesOutsideGeographicRanges() {
        val result = errors(validInput(latitude = "90.0001", longitude = "-180.0001"))
        assertTrue(result.any { it.field == BirthProfileField.LATITUDE &&
            it.code == BirthProfileValidationCode.OUT_OF_RANGE })
        assertTrue(result.any { it.field == BirthProfileField.LONGITUDE &&
            it.code == BirthProfileValidationCode.OUT_OF_RANGE })
    }

    @Test
    fun rejectsNonFiniteCoordinateValues() {
        val result = errors(validInput(latitude = "NaN", longitude = "Infinity"))
        assertTrue(result.any { it.field == BirthProfileField.LATITUDE &&
            it.code == BirthProfileValidationCode.NON_FINITE })
        assertTrue(result.any { it.field == BirthProfileField.LONGITUDE &&
            it.code == BirthProfileValidationCode.NON_FINITE })
    }

    @Test
    fun rejectsMalformedNumericInputs() {
        val result = errors(validInput(offset = "five", latitude = "north", longitude = "east"))
        assertEquals(3, result.count { it.code == BirthProfileValidationCode.INVALID_FORMAT })
    }

    @Test
    fun rejectsUtcOffsetsOutsideInclusiveRange() {
        val result = errors(validInput(offset = "14.01"))
        assertTrue(result.any { it.field == BirthProfileField.UTC_OFFSET_HOURS &&
            it.code == BirthProfileValidationCode.OUT_OF_RANGE })
    }

    @Test
    fun rejectsNonFiniteUtcOffset() {
        val result = errors(validInput(offset = "NaN"))
        assertTrue(result.any { it.field == BirthProfileField.UTC_OFFSET_HOURS &&
            it.code == BirthProfileValidationCode.NON_FINITE })
    }

    @Test
    fun rejectsBlankNameAndPlace() {
        val result = errors(validInput(name = "  ", place = " "))
        assertTrue(result.any { it.field == BirthProfileField.FULL_NAME &&
            it.code == BirthProfileValidationCode.REQUIRED })
        assertTrue(result.any { it.field == BirthProfileField.PLACE_NAME &&
            it.code == BirthProfileValidationCode.REQUIRED })
    }

    @Test
    fun aggregatesIndependentFieldErrors() {
        val result = errors(validInput(
            date = "2025-02-29",
            time = "25:70",
            offset = "15",
            latitude = "91",
            longitude = "181",
            name = "",
            place = ""
        ))
        assertEquals(
            setOf(
                BirthProfileField.FULL_NAME,
                BirthProfileField.DATE_OF_BIRTH,
                BirthProfileField.TIME_OF_BIRTH,
                BirthProfileField.UTC_OFFSET_HOURS,
                BirthProfileField.PLACE_NAME,
                BirthProfileField.LATITUDE,
                BirthProfileField.LONGITUDE
            ),
            result.map { it.field }.toSet()
        )
    }

    @Test
    fun generatesDistinctStableProfileIdentifiers() {
        val first = valid(validInput()).id
        val second = valid(validInput()).id
        assertNotEquals(first, second)
        assertEquals(first, BirthProfileId.from(first.value))
    }

    @Test
    fun preservesSuppliedIdentifierWhenValidatingEditedProfile() {
        val existingId = BirthProfileId.generate()
        val updated = valid(validInput(name = "Updated Name", id = existingId))
        assertEquals(existingId, updated.id)
        assertEquals("Updated Name", updated.fullName)
    }

    @Test
    fun trimsNameAndPlaceWithoutChangingOtherValues() {
        val profile = valid(validInput(name = "  Example Person  ", place = "  Mumbai, India  "))
        assertEquals("Example Person", profile.fullName)
        assertEquals("Mumbai, India", profile.placeName)
    }

    @Test
    fun doesNotAcceptNonCanonicalProfileIdentifiers() {
        assertFalse(runCatching { BirthProfileId.from("not-a-uuid") }.isSuccess)
    }
}
