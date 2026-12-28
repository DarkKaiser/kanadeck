package com.darkkaiser.kanadeck.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [KanaProgressEntity::class],
    version = 1,
    exportSchema = false
)
abstract class KanaDeckDatabase : RoomDatabase() {
    abstract fun kanaProgressDao(): KanaProgressDao
}
