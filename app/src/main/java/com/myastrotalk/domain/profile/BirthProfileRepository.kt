package com.myastrotalk.domain.profile

import kotlinx.coroutines.flow.Flow

/**
 * Domain-facing operations for validated, saved birth profiles.
 *
 * Implementations own persistence details; callers work only with validated
 * domain profiles and stable profile identifiers.
 */
interface BirthProfileRepository {
    suspend fun save(profile: SavedBirthProfile)

    suspend fun update(profile: SavedBirthProfile): Boolean

    suspend fun findById(id: BirthProfileId): SavedBirthProfile?

    fun observeAll(): Flow<List<SavedBirthProfile>>

    suspend fun deleteById(id: BirthProfileId): Boolean
}
