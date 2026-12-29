package com.darkkaiser.kanadeck.data.repository

import com.darkkaiser.kanadeck.data.catalog.KanaCatalog
import com.darkkaiser.kanadeck.data.local.db.KanaProgressDao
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
        progressDao.toggleBookmarkAtomic(characterId)
    }

    suspend fun toggleWeakFlag(characterId: Int) {
        progressDao.toggleWeakFlagAtomic(characterId)
    }

    suspend fun recordQuizAnswer(
        characterId: Int,
        isCorrect: Boolean,
        timestampMillis: Long = System.currentTimeMillis(),
        clearWeakOnCorrect: Boolean = true
    ) {
        progressDao.recordQuizAnswerAtomic(
            characterId = characterId,
            isCorrect = isCorrect,
            timestampMillis = timestampMillis,
            clearWeakOnCorrect = clearWeakOnCorrect
        )
    }

    suspend fun clearStudyStats() {
        progressDao.clearStudyStats()
    }

    suspend fun clearBookmarks() {
        progressDao.clearBookmarks()
    }
}
