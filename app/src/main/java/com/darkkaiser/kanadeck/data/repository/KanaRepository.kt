package com.darkkaiser.kanadeck.data.repository

import com.darkkaiser.kanadeck.data.catalog.KanaCatalog
import com.darkkaiser.kanadeck.data.local.db.KanaProgressDao
import com.darkkaiser.kanadeck.data.local.db.KanaProgressEntity
import com.darkkaiser.kanadeck.data.model.KanaItemWithProgress
import com.darkkaiser.kanadeck.data.model.KanaProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class KanaRepository @Inject constructor(
    private val progressDao: KanaProgressDao
) {

    fun observeAllKanaWithProgress(): Flow<List<KanaItemWithProgress>> =
        progressDao.observeAll().map { entities ->
            val progressById = entities.associateBy { it.characterId }
            KanaCatalog.allCharacters.map { character ->
                val progress = progressById[character.id]?.toDomain()
                    ?: KanaProgress(characterId = character.id)
                KanaItemWithProgress(character = character, progress = progress)
            }
        }

    suspend fun toggleBookmark(characterId: Int) {
        val current = progressDao.getById(characterId)
            ?: KanaProgressEntity(characterId = characterId)
        progressDao.upsert(current.copy(isBookmarked = !current.isBookmarked))
    }

    suspend fun toggleWeakFlag(characterId: Int) {
        val current = progressDao.getById(characterId)
            ?: KanaProgressEntity(characterId = characterId)
        progressDao.upsert(current.copy(needsReview = !current.needsReview))
    }

    suspend fun recordQuizAnswer(
        characterId: Int,
        isCorrect: Boolean,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        val current = progressDao.getById(characterId)
            ?: KanaProgressEntity(characterId = characterId)

        val updated = if (isCorrect) {
            current.copy(
                correctCount = current.correctCount + 1,
                needsReview = false,
                lastStudiedAt = timestampMillis
            )
        } else {
            current.copy(
                wrongCount = current.wrongCount + 1,
                needsReview = true,
                lastStudiedAt = timestampMillis
            )
        }
        progressDao.upsert(updated)
    }

    suspend fun clearStudyStats() {
        progressDao.clearStudyStats()
    }

    suspend fun clearBookmarks() {
        progressDao.clearBookmarks()
    }
}
