package com.darkkaiser.kanadeck.domain

import com.darkkaiser.kanadeck.data.model.KanaCharacter
import com.darkkaiser.kanadeck.data.model.KanaItemWithProgress
import com.darkkaiser.kanadeck.data.model.KanaScript
import com.darkkaiser.kanadeck.data.model.QuizSource
import com.darkkaiser.kanadeck.data.model.QuizType
import com.darkkaiser.kanadeck.data.model.ReviewFilterMode
import com.darkkaiser.kanadeck.data.model.StudyFilter
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

data class QuizTarget(
    val character: KanaCharacter,
    val script: KanaScript
)

data class QuizOption(
    val character: KanaCharacter,
    val script: KanaScript,
    val isCorrect: Boolean
)

data class QuizQuestion(
    val index: Int,
    val target: KanaCharacter,
    val script: KanaScript,
    val quizType: QuizType,
    val options: List<QuizOption>
)

@Singleton
class QuizGenerator @Inject constructor(
    private val deckGenerator: FlashcardDeckGenerator
) {

    fun resolveCandidateItems(
        allItems: List<KanaItemWithProgress>,
        studyFilter: StudyFilter,
        source: QuizSource,
        customCharacterIds: Set<Int>? = null
    ): List<KanaItemWithProgress> {
        if (customCharacterIds != null) {
            return allItems.filter { it.character.id in customCharacterIds }
        }

        return when (source) {
            QuizSource.CURRENT_FILTER -> deckGenerator.filterCharacters(
                allItems = allItems,
                filter = studyFilter.copy(reviewFilterMode = ReviewFilterMode.ALL)
            )
            QuizSource.WEAK_ONLY -> allItems.filter { it.progress.needsReview }
            QuizSource.BOOKMARKED_ONLY -> allItems.filter { it.progress.isBookmarked }
        }
    }

    fun generateQuiz(
        allItems: List<KanaItemWithProgress>,
        studyFilter: StudyFilter,
        source: QuizSource,
        quizType: QuizType,
        questionCount: Int?,
        customCharacterIds: Set<Int>? = null,
        customTargets: List<QuizTarget>? = null,
        random: Random = Random.Default
    ): List<QuizQuestion> {
        val cardPool = if (customTargets != null) {
            customTargets
                .distinctBy { it.character.id to it.script }
                .map { it.character to it.script }
                .toMutableList()
        } else {
            val scripts = studyFilter.enabledScripts().ifEmpty { listOf(KanaScript.HIRAGANA) }
            val candidates = resolveCandidateItems(
                allItems = allItems,
                studyFilter = studyFilter,
                source = source,
                customCharacterIds = customCharacterIds
            )
            if (candidates.isEmpty()) return emptyList()

            mutableListOf<Pair<KanaCharacter, KanaScript>>().apply {
                for (item in candidates) {
                    for (script in scripts) {
                        add(item.character to script)
                    }
                }
            }
        }
        if (cardPool.isEmpty()) return emptyList()
        cardPool.shuffle(random)

        val selectedTargets = if (questionCount != null && questionCount > 0) {
            cardPool.take(questionCount)
        } else {
            cardPool
        }

        val allCharacters = allItems.map { it.character }

        return selectedTargets.mapIndexed { idx, (target, script) ->
            val distractors = pickDistractors(
                target = target,
                allCharacters = allCharacters,
                count = 3,
                random = random
            )
            val options = (listOf(QuizOption(target, script, isCorrect = true)) +
                distractors.map { QuizOption(it, script, isCorrect = false) })
                .shuffled(random)

            QuizQuestion(
                index = idx,
                target = target,
                script = script,
                quizType = quizType,
                options = options
            )
        }
    }

    private fun pickDistractors(
        target: KanaCharacter,
        allCharacters: List<KanaCharacter>,
        count: Int,
        random: Random
    ): List<KanaCharacter> {
        val usedRomaji = mutableSetOf(target.romaji)
        val usedKorean = mutableSetOf(target.koreanReading)
        val picked = mutableListOf<KanaCharacter>()

        val sameCategoryPool = allCharacters
            .filter { it.id != target.id && it.category == target.category }
            .shuffled(random)

        for (candidate in sameCategoryPool) {
            if (picked.size >= count) break
            if (candidate.romaji !in usedRomaji && candidate.koreanReading !in usedKorean) {
                picked.add(candidate)
                usedRomaji.add(candidate.romaji)
                usedKorean.add(candidate.koreanReading)
            }
        }

        if (picked.size < count) {
            val fallbackPool = allCharacters
                .filter { it.id != target.id && it.category != target.category }
                .shuffled(random)
            for (candidate in fallbackPool) {
                if (picked.size >= count) break
                if (candidate.romaji !in usedRomaji && candidate.koreanReading !in usedKorean) {
                    picked.add(candidate)
                    usedRomaji.add(candidate.romaji)
                    usedKorean.add(candidate.koreanReading)
                }
            }
        }

        return picked
    }
}
