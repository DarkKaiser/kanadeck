package com.darkkaiser.kanadeck.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface KanaProgressDao {

    @Query("SELECT * FROM kana_progress")
    fun observeAll(): Flow<List<KanaProgressEntity>>

    @Query("SELECT * FROM kana_progress WHERE characterId = :characterId")
    suspend fun getById(characterId: Int): KanaProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: KanaProgressEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entity: KanaProgressEntity)

    @Query("UPDATE kana_progress SET isBookmarked = NOT isBookmarked WHERE characterId = :characterId")
    suspend fun flipBookmark(characterId: Int)

    @Query("UPDATE kana_progress SET needsReview = NOT needsReview WHERE characterId = :characterId")
    suspend fun flipWeakFlag(characterId: Int)

    @Query(
        "UPDATE kana_progress SET correctCount = correctCount + 1, needsReview = 0, lastStudiedAt = :timestampMillis WHERE characterId = :characterId"
    )
    suspend fun recordCorrect(characterId: Int, timestampMillis: Long)

    @Query(
        "UPDATE kana_progress SET correctCount = correctCount + 1, lastStudiedAt = :timestampMillis WHERE characterId = :characterId"
    )
    suspend fun recordCorrectKeepWeak(characterId: Int, timestampMillis: Long)

    @Query(
        "UPDATE kana_progress SET wrongCount = wrongCount + 1, needsReview = 1, lastStudiedAt = :timestampMillis WHERE characterId = :characterId"
    )
    suspend fun recordWrong(characterId: Int, timestampMillis: Long)

    @Transaction
    suspend fun toggleBookmarkAtomic(characterId: Int) {
        insertIfAbsent(KanaProgressEntity(characterId = characterId))
        flipBookmark(characterId)
    }

    @Transaction
    suspend fun toggleWeakFlagAtomic(characterId: Int) {
        insertIfAbsent(KanaProgressEntity(characterId = characterId))
        flipWeakFlag(characterId)
    }

    @Transaction
    suspend fun recordQuizAnswerAtomic(
        characterId: Int,
        isCorrect: Boolean,
        timestampMillis: Long,
        clearWeakOnCorrect: Boolean = true
    ) {
        insertIfAbsent(KanaProgressEntity(characterId = characterId))
        if (isCorrect) {
            if (clearWeakOnCorrect) {
                recordCorrect(characterId, timestampMillis)
            } else {
                recordCorrectKeepWeak(characterId, timestampMillis)
            }
        } else {
            recordWrong(characterId, timestampMillis)
        }
    }

    @Query("UPDATE kana_progress SET correctCount = 0, wrongCount = 0, needsReview = 0, lastStudiedAt = 0")
    suspend fun clearStudyStats()

    @Query("UPDATE kana_progress SET isBookmarked = 0")
    suspend fun clearBookmarks()
}
