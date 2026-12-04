package com.myastrotalk.domain.profile

/**
 * Stores the identifier of the currently active saved birth profile.
 *
 * The saved profile itself remains owned by BirthProfileRepository.
 */
interface ActiveProfileIdStore {
    fun readActiveProfileId(): BirthProfileId?

    fun saveActiveProfileId(id: BirthProfileId)

    fun clearActiveProfileId()
}
