package com.myastrotalk.data.preferences

import android.content.SharedPreferences
import com.myastrotalk.domain.profile.ActiveProfileIdStore
import com.myastrotalk.domain.profile.BirthProfileId

/**
 * SharedPreferences-backed storage for the active saved-profile identifier.
 *
 * Only the canonical profile UUID is stored here. Profile records remain
 * exclusively in the Room-backed BirthProfileRepository.
 */
class SharedPreferencesActiveProfileIdStore(
    private val preferences: SharedPreferences
) : ActiveProfileIdStore {

    override fun readActiveProfileId(): BirthProfileId? {
        val storedValue = preferences.getString(KEY_ACTIVE_PROFILE_ID, null)
            ?: return null

        return try {
            BirthProfileId.from(storedValue)
        } catch (_: IllegalArgumentException) {
            clearActiveProfileId()
            null
        }
    }

    override fun saveActiveProfileId(id: BirthProfileId) {
        preferences.edit()
            .putString(KEY_ACTIVE_PROFILE_ID, id.value)
            .apply()
    }

    override fun clearActiveProfileId() {
        preferences.edit()
            .remove(KEY_ACTIVE_PROFILE_ID)
            .apply()
    }

    private companion object {
        const val KEY_ACTIVE_PROFILE_ID = "active_profile_id"
    }
}
