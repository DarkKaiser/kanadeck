package com.darkkaiser.kanadeck.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.darkkaiser.kanadeck.data.model.KanaProgress

@Entity(tableName = "kana_progress")
data class KanaProgressEntity(
    @PrimaryKey
    val characterId: Int,
    val isBookmarked: Boolean = false,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val needsReview: Boolean = false,
    val lastStudiedAt: Long = 0L
) {
    fun toDomain(): KanaProgress = KanaProgress(
        characterId = characterId,
        isBookmarked = isBookmarked,
        correctCount = correctCount,
        wrongCount = wrongCount,
        needsReview = needsReview,
        lastStudiedAt = lastStudiedAt
    )
}
