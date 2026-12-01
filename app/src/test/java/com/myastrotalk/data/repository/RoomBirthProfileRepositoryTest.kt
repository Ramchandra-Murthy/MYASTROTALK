package com.myastrotalk.data.repository

import com.myastrotalk.data.local.dao.BirthProfileDao
import com.myastrotalk.data.local.entity.BirthProfileEntity
import com.myastrotalk.domain.profile.BirthProfileId
import com.myastrotalk.domain.profile.BirthProfileInput
import com.myastrotalk.domain.profile.BirthProfileValidationResult
import com.myastrotalk.domain.profile.BirthProfileValidator
import com.myastrotalk.domain.profile.SavedBirthProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomBirthProfileRepositoryTest {

    @Test
    fun saveAndFindByIdRoundTripValidatedProfile() = runBlocking {
        val repository = RoomBirthProfileRepository(FakeBirthProfileDao())
        val profile = validProfile()

        repository.save(profile)

        assertEquals(profile, repository.findById(profile.id))
    }

    @Test
    fun findByIdReturnsNullWhenProfileDoesNotExist() = runBlocking {
        val repository = RoomBirthProfileRepository(FakeBirthProfileDao())

        assertNull(repository.findById(BirthProfileId.generate()))
    }

    @Test
    fun updateReturnsTrueForExistingProfileAndPersistsChanges() = runBlocking {
        val repository = RoomBirthProfileRepository(FakeBirthProfileDao())
        val original = validProfile()
        repository.save(original)
        val updated = original.copy(fullName = "Updated Person")

        assertTrue(repository.update(updated))
        assertEquals(updated, repository.findById(original.id))
    }

    @Test
    fun updateReturnsFalseWhenProfileDoesNotExist() = runBlocking {
        val repository = RoomBirthProfileRepository(FakeBirthProfileDao())

        assertFalse(repository.update(validProfile()))
    }

    @Test
    fun observeAllEmitsValidatedDomainProfiles() = runBlocking {
        val repository = RoomBirthProfileRepository(FakeBirthProfileDao())
        val first = validProfile()
        val second = validProfile(name = "Second Person")

        repository.save(first)
        repository.save(second)

        assertEquals(
            setOf(first, second),
            repository.observeAll().first().toSet()
        )
    }

    @Test
    fun deleteReturnsTrueForExistingProfileAndFalseAfterDeletion() = runBlocking {
        val repository = RoomBirthProfileRepository(FakeBirthProfileDao())
        val profile = validProfile()
        repository.save(profile)

        assertTrue(repository.deleteById(profile.id))
        assertFalse(repository.deleteById(profile.id))
        assertNull(repository.findById(profile.id))
    }

    @Test
    fun rejectsInvalidPersistedProfileInsteadOfReturningIt() = runBlocking {
        val dao = FakeBirthProfileDao()
        val invalid = BirthProfileEntity(
            id = BirthProfileId.generate().value,
            fullName = "Example Person",
            dateOfBirth = "2025-02-29",
            timeOfBirth = "09:30",
            utcOffsetHours = 5.5,
            placeName = "Mumbai, India",
            latitude = 19.076,
            longitude = 72.8777
        )
        dao.insert(invalid)
        val repository = RoomBirthProfileRepository(dao)

        val failure = runCatching { repository.findById(BirthProfileId.from(invalid.id)) }

        assertTrue(failure.isFailure)
        assertNotNull(failure.exceptionOrNull())
    }

    private fun validProfile(name: String = "Example Person"): SavedBirthProfile {
        val input = BirthProfileInput(
            fullName = name,
            dateOfBirth = "2000-02-29",
            timeOfBirth = "09:30",
            utcOffsetHours = "5.5",
            placeName = "Mumbai, India",
            latitude = "19.076",
            longitude = "72.8777"
        )
        return when (val result = BirthProfileValidator.validate(input)) {
            is BirthProfileValidationResult.Valid -> result.profile
            is BirthProfileValidationResult.Invalid ->
                error("Test profile should be valid: ${result.errors}")
        }
    }

    private class FakeBirthProfileDao : BirthProfileDao {
        private val profiles = MutableStateFlow<List<BirthProfileEntity>>(emptyList())

        override suspend fun insert(profile: BirthProfileEntity) {
            check(profiles.value.none { it.id == profile.id }) {
                "Duplicate profile ID"
            }
            profiles.value = profiles.value + profile
        }

        override suspend fun update(profile: BirthProfileEntity): Int {
            val existingIndex = profiles.value.indexOfFirst { it.id == profile.id }
            if (existingIndex < 0) return 0
            profiles.value = profiles.value.toMutableList().also {
                it[existingIndex] = profile
            }
            return 1
        }

        override suspend fun findById(id: String): BirthProfileEntity? =
            profiles.value.firstOrNull { it.id == id }

        override fun observeAll(): Flow<List<BirthProfileEntity>> = profiles

        override suspend fun deleteById(id: String): Int {
            val updated = profiles.value.filterNot { it.id == id }
            val deleted = profiles.value.size - updated.size
            profiles.value = updated
            return deleted
        }
    }
}
