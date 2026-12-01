package com.myastrotalk.data.local.dao

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.myastrotalk.data.local.entity.BirthProfileEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@Database(
    entities = [BirthProfileEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BirthProfileDaoTestDatabase : RoomDatabase() {
    abstract fun birthProfileDao(): BirthProfileDao
}

@RunWith(AndroidJUnit4::class)
class BirthProfileDaoTest {

    private lateinit var database: BirthProfileDaoTestDatabase
    private lateinit var dao: BirthProfileDao

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            BirthProfileDaoTestDatabase::class.java
        ).build()
        dao = database.birthProfileDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun insertAndRetrieveReturnsPersistedEntity() = runBlocking {
        val profile = profile()

        dao.insert(profile)

        assertEquals(profile, dao.findById(profile.id))
    }

    @Test
    fun duplicateIdAbortsWithoutReplacingExistingEntity() = runBlocking {
        val original = profile()
        dao.insert(original)

        val duplicate = original.copy(fullName = "Replacement")

        val duplicateRejected = try {
            dao.insert(duplicate)
            false
        } catch (_: SQLiteConstraintException) {
            true
        }
        assertEquals(true, duplicateRejected)
        assertEquals(original, dao.findById(original.id))
    }

    @Test
    fun findByIdReturnsNullForUnknownId() = runBlocking {
        assertNull(dao.findById(UUID.randomUUID().toString()))
    }

    @Test
    fun updateReturnsAffectedRowCountForExistingAndMissingIds() = runBlocking {
        val original = profile()
        dao.insert(original)

        val updated = original.copy(fullName = "Updated Person")
        assertEquals(1, dao.update(updated))
        assertEquals(updated, dao.findById(original.id))

        assertEquals(0, dao.update(profile()))
    }

    @Test
    fun deleteReturnsAffectedRowCountForExistingAndMissingIds() = runBlocking {
        val existing = profile()
        dao.insert(existing)

        assertEquals(1, dao.deleteById(existing.id))
        assertNull(dao.findById(existing.id))
        assertEquals(0, dao.deleteById(existing.id))
    }

    @Test
    fun observeAllEmitsChangesAfterInsertUpdateAndDelete() = runBlocking {
        val inserted = profile()

        dao.insert(inserted)
        assertEquals(
            listOf(inserted),
            dao.observeAll().first { it.singleOrNull()?.id == inserted.id }
        )

        val updated = inserted.copy(fullName = "Updated Person")
        assertEquals(1, dao.update(updated))
        assertEquals(
            listOf(updated),
            dao.observeAll().first { it.singleOrNull()?.fullName == "Updated Person" }
        )

        assertEquals(1, dao.deleteById(inserted.id))
        assertEquals(emptyList<BirthProfileEntity>(), dao.observeAll().first { it.isEmpty() })
    }

    private fun profile(
        id: String = UUID.randomUUID().toString(),
        fullName: String = "Example Person"
    ) = BirthProfileEntity(
        id = id,
        fullName = fullName,
        dateOfBirth = "2000-02-29",
        timeOfBirth = "09:30",
        utcOffsetHours = 5.5,
        placeName = "Mumbai, India",
        latitude = 19.076,
        longitude = 72.8777
    )
}
