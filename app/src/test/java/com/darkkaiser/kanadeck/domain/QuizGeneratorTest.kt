package com.darkkaiser.kanadeck.domain

import com.darkkaiser.kanadeck.data.catalog.KanaCatalog
import com.darkkaiser.kanadeck.data.model.KanaItemWithProgress
import com.darkkaiser.kanadeck.data.model.KanaProgress
import com.darkkaiser.kanadeck.data.model.KanaScript
import com.darkkaiser.kanadeck.data.model.QuizSource
import com.darkkaiser.kanadeck.data.model.QuizType
import com.darkkaiser.kanadeck.data.model.StudyFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuizGeneratorTest {

    private val quizGenerator = QuizGenerator(FlashcardDeckGenerator())

    private fun allItems(weakIds: Set<Int> = emptySet()): List<KanaItemWithProgress> =
        KanaCatalog.allCharacters.map { character ->
            KanaItemWithProgress(
                character = character,
                progress = KanaProgress(
                    characterId = character.id,
                    needsReview = character.id in weakIds
                )
            )
        }

    @Test
    fun generatesRequestedQuestionCountWithFourDistinctOptions() {
        val filter = StudyFilter(
            includeHiragana = true,
            includeKatakana = false,
            includeSeion = true,
            includeDakuonHandakuon = true,
            includeYoon = true
        )
        val questions = quizGenerator.generateQuiz(
            allItems = allItems(),
            studyFilter = filter,
            source = QuizSource.CURRENT_FILTER,
            quizType = QuizType.KANA_TO_READING,
            questionCount = 20,
            random = Random(99)
        )

        assertEquals(20, questions.size)
        for (q in questions) {
            assertEquals(4, q.options.size)
            assertEquals(1, q.options.count { it.isCorrect })
            // No duplicate romaji among options (prevents じ/ぢ, ず/づ, お/を ambiguity)
            assertEquals(4, q.options.map { it.character.romaji }.toSet().size)
            assertEquals(4, q.options.map { it.character.koreanReading }.toSet().size)
        }
    }

    @Test
    fun avoidsHomophoneCollisionForAll104Characters() {
        val filter = StudyFilter(
            includeHiragana = true,
            includeKatakana = false,
            includeSeion = true,
            includeDakuonHandakuon = true,
            includeYoon = true
        )
        val questions = quizGenerator.generateQuiz(
            allItems = allItems(),
            studyFilter = filter,
            source = QuizSource.CURRENT_FILTER,
            quizType = QuizType.LISTENING_TO_KANA,
            questionCount = null,
            random = Random(1234)
        )

        assertEquals(104, questions.size)
        for (q in questions) {
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.map { it.character.romaji }.toSet().size)
        }
    }

    @Test
    fun retryMissedCharactersUsesExactCustomIds() {
        // ID 53 = じ, ID 58 = ぢ, ID 45 = を
        val customIds = setOf(45, 53, 58)
        val filter = StudyFilter(includeHiragana = true, includeKatakana = false)

        val questions = quizGenerator.generateQuiz(
            allItems = allItems(),
            studyFilter = filter,
            source = QuizSource.CURRENT_FILTER,
            quizType = QuizType.READING_TO_KANA,
            questionCount = null,
            customCharacterIds = customIds,
            random = Random(7)
        )

        assertEquals(3, questions.size)
        assertEquals(customIds, questions.map { it.target.id }.toSet())
        assertTrue(questions.all { it.options.size == 4 })
    }

    @Test
    fun retryMissedTargetsUsesExactCharacterAndScriptPairs() {
        val tsu = KanaCatalog.findById(18)!! // つ / ツ
        val ku = KanaCatalog.findById(8)!!   // く / ク
        val ne = KanaCatalog.findById(24)!!  // ね / ネ
        val missedTargets = listOf(
            QuizTarget(tsu, KanaScript.KATAKANA),
            QuizTarget(ku, KanaScript.HIRAGANA),
            QuizTarget(ne, KanaScript.HIRAGANA),
            QuizTarget(ne, KanaScript.KATAKANA)
        )
        // Even when both scripts are enabled in studyFilter, only the exact missed pairs should appear
        val filter = StudyFilter(includeHiragana = true, includeKatakana = true)

        val questions = quizGenerator.generateQuiz(
            allItems = allItems(),
            studyFilter = filter,
            source = QuizSource.CURRENT_FILTER,
            quizType = QuizType.KANA_TO_READING,
            questionCount = null,
            customTargets = missedTargets,
            random = Random(42)
        )

        assertEquals(4, questions.size)
        assertEquals(
            missedTargets.map { it.character.id to it.script }.toSet(),
            questions.map { it.target.id to it.script }.toSet()
        )
        assertTrue(questions.all { it.options.size == 4 })
    }
}
