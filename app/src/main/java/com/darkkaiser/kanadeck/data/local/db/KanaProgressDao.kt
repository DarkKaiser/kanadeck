package com.darkkaiser.kanadeck.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KanaProgressDao {

    @Query("SELECT * FROM kana_progress")
    fun observeAll(): Flow<List<KanaProgressEntity>>

    @Query("SELECT * FROM kana_progress WHERE characterId = :characterId")
    suspend fun getById(characterId: Int): KanaProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: KanaProgressEntity)

    @Query("UPDATE kana_progress SET correctCount = 0, wrongCount = 0, needsReview = 0, lastStudiedAt = 0")
    suspend fun clearStudyStats()

    @Query("UPDATE kana_progress SET isBookmarked = 0")
    suspend fun clearBookmarks()
}
