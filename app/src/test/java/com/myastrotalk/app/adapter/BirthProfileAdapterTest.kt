package com.myastrotalk.app.adapter

import com.myastrotalk.domain.profile.BirthProfileInput
import com.myastrotalk.domain.profile.BirthProfileValidationResult
import com.myastrotalk.domain.profile.BirthProfileValidator
import com.myastrotalk.domain.profile.BirthProfileId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class BirthProfileAdapterTest {
    private fun savedProfile() =
        BirthProfileValidator.validate(
            BirthProfileInput(
                fullName = "Test Person",
                dateOfBirth = "1988-12-31",
                timeOfBirth = "23:45",
                utcOffsetHours = "5.5",
                placeName = "Pune, India",
                latitude = "18.5204",
                longitude = "73.8567"
            )
        ).let { result ->
            check(result is BirthProfileValidationResult.Valid)
            result.profile
        }

    @Test
    fun mapsEveryBirthFieldToExistingEngineInput() {
        val saved = savedProfile()
        val adapted = BirthProfileAdapter.toBirthProfile(saved)

        assertEquals(saved.fullName, adapted.fullName)
        assertEquals(1988, adapted.year)
        assertEquals(12, adapted.month)
        assertEquals(31, adapted.day)
        assertEquals(23, adapted.hour)
        assertEquals(45, adapted.minute)
        assertEquals(5.5, adapted.utcOffsetHours, 0.0)
        assertEquals(saved.placeName, adapted.placeName)
        assertEquals(18.5204, adapted.latitude, 0.0)
        assertEquals(73.8567, adapted.longitude, 0.0)
    }

    @Test
    fun mappingPreservesDateTimeAndDoesNotDependOnProfileIdentifier() {
        val first = savedProfile()
        val second = first.copy(id = BirthProfileId.generate())
        val firstEngineInput = BirthProfileAdapter.toBirthProfile(first)
        val secondEngineInput = BirthProfileAdapter.toBirthProfile(second)

        assertNotSame(firstEngineInput, secondEngineInput)
        assertEquals(first.dateOfBirth, LocalDate.of(
            firstEngineInput.year, firstEngineInput.month, firstEngineInput.day
        ))
        assertEquals(first.timeOfBirth, LocalTime.of(
            firstEngineInput.hour, firstEngineInput.minute
        ))
        assertEquals(firstEngineInput, secondEngineInput)
    }
}
