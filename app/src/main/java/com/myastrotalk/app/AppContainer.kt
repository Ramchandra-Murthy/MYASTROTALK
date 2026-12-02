package com.myastrotalk.app

import android.content.Context
import androidx.room.Room
import com.myastrotalk.data.local.AppDatabase
import com.myastrotalk.data.repository.RoomBirthProfileRepository
import com.myastrotalk.domain.profile.BirthProfileRepository

/**
 * Owns application-scoped dependencies that are constructed manually.
 *
 * The database uses Room's normal migration behavior. No destructive fallback
 * is configured, so an unsupported schema change fails rather than deleting data.
 */
class AppContainer(
    context: Context,
    databaseName: String = DATABASE_NAME
) {
    val database: AppDatabase = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        databaseName
    ).build()

    val birthProfileRepository: BirthProfileRepository =
        RoomBirthProfileRepository(database.birthProfileDao())

    companion object {
        const val DATABASE_NAME = "myastrotalk.db"
    }
}
