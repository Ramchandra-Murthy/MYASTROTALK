package com.myastrotalk.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.myastrotalk.data.local.dao.BirthProfileDao
import com.myastrotalk.data.local.entity.BirthProfileEntity

@Database(
    entities = [BirthProfileEntity::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun birthProfileDao(): BirthProfileDao
}
