package com.myastrotalk.data.repository

import com.myastrotalk.data.local.dao.BirthProfileDao
import com.myastrotalk.data.mapper.BirthProfileMapper
import com.myastrotalk.domain.profile.BirthProfileId
import com.myastrotalk.domain.profile.BirthProfileRepository
import com.myastrotalk.domain.profile.SavedBirthProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed implementation of [BirthProfileRepository].
 *
 * The DAO remains persistence-focused while this adapter translates between
 * Room entities and validated domain profiles.
 */
class RoomBirthProfileRepository(
    private val dao: BirthProfileDao
) : BirthProfileRepository {

    override suspend fun save(profile: SavedBirthProfile) {
        dao.insert(BirthProfileMapper.toEntity(profile))
    }

    override suspend fun update(profile: SavedBirthProfile): Boolean =
        dao.update(BirthProfileMapper.toEntity(profile)) > 0

    override suspend fun findById(id: BirthProfileId): SavedBirthProfile? =
        dao.findById(id.value)?.let(BirthProfileMapper::toDomain)

    override fun observeAll(): Flow<List<SavedBirthProfile>> =
        dao.observeAll().map { entities ->
            entities.map(BirthProfileMapper::toDomain)
        }

    override suspend fun deleteById(id: BirthProfileId): Boolean =
        dao.deleteById(id.value) > 0
}
