package com.myastrotalk.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.myastrotalk.data.local.entity.BirthProfileEntity
import kotlinx.coroutines.flow.Flow

/**
 * Persistence operations for saved birth profiles.
 *
 * Validation and domain mapping are deliberately kept outside the DAO.
 */
@Dao
interface BirthProfileDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(profile: BirthProfileEntity)

    @Update
    suspend fun update(profile: BirthProfileEntity): Int

    @Query("SELECT * FROM birth_profiles WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): BirthProfileEntity?

    @Query("SELECT * FROM birth_profiles")
    fun observeAll(): Flow<List<BirthProfileEntity>>

    @Query("DELETE FROM birth_profiles WHERE id = :id")
    suspend fun deleteById(id: String): Int
}
