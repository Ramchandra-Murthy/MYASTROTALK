package com.myastrotalk.app

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import com.myastrotalk.data.repository.RoomBirthProfileRepository
import com.myastrotalk.domain.profile.BirthProfileInput
import com.myastrotalk.domain.profile.BirthProfileValidationResult
import com.myastrotalk.domain.profile.BirthProfileValidator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppContainerTest {

    @Test
    fun containerWiresRoomRepositoryToItsDatabase() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "sp02_6_container_test.db"
        context.deleteDatabase(databaseName)

        val container = AppContainer(context, databaseName)
        try {
            assertTrue(container.birthProfileRepository is RoomBirthProfileRepository)

            val validation = BirthProfileValidator.validate(
                BirthProfileInput(
                    fullName = "Test Profile",
                    dateOfBirth = "1990-01-02",
                    timeOfBirth = "10:30",
                    utcOffsetHours = "5.5",
                    placeName = "Mumbai",
                    latitude = "19.0760",
                    longitude = "72.8777"
                )
            )
            assertTrue("Test profile should validate", validation is BirthProfileValidationResult.Valid)
            val profile = (validation as BirthProfileValidationResult.Valid).profile

            container.birthProfileRepository.save(profile)
            val loaded = container.birthProfileRepository.findById(profile.id)

            assertNotNull(loaded)
            assertEquals(profile, loaded)
        } finally {
            container.database.close()
            context.deleteDatabase(databaseName)
        }
    }
}
