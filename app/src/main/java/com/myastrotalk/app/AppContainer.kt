package com.myastrotalk.app

import android.content.Context
import androidx.room.Room
import com.myastrotalk.data.local.AppDatabase
import com.myastrotalk.data.preferences.SharedPreferencesActiveProfileIdStore
import com.myastrotalk.data.preferences.SharedPreferencesChartSettingsStore
import com.myastrotalk.data.repository.RoomBirthProfileRepository
import com.myastrotalk.domain.profile.ActiveProfileIdStore
import com.myastrotalk.domain.profile.BirthProfileRepository

/**
 * Owns application-scoped dependencies that are constructed manually.
 *
 * The database uses Room's normal migration behavior. No destructive fallback
 * is configured, so an unsupported schema change fails rather than deleting data.
 */
class AppContainer(
    context: Context,
    databaseName: String = DATABASE_NAME,
    preferencesName: String = ACTIVE_PROFILE_PREFERENCES,
    chartSettingsPreferencesName: String = CHART_SETTINGS_PREFERENCES
) {
    private val applicationContext = context.applicationContext

    val database: AppDatabase = Room.databaseBuilder(
        applicationContext,
        AppDatabase::class.java,
        databaseName
    ).build()

    val birthProfileRepository: BirthProfileRepository =
        RoomBirthProfileRepository(database.birthProfileDao())

    val activeProfileIdStore: ActiveProfileIdStore =
        SharedPreferencesActiveProfileIdStore(
            applicationContext.getSharedPreferences(
                preferencesName,
                Context.MODE_PRIVATE
            )
        )

    internal val chartSettingsStore: ChartSettingsStore =
        SharedPreferencesChartSettingsStore(
            applicationContext.getSharedPreferences(
                chartSettingsPreferencesName,
                Context.MODE_PRIVATE
            )
        )

    companion object {
        const val DATABASE_NAME = "myastrotalk.db"
        const val ACTIVE_PROFILE_PREFERENCES = "myastrotalk_active_profile_prefs"
        const val CHART_SETTINGS_PREFERENCES = "myastrotalk_chart_settings_prefs"
    }
}
