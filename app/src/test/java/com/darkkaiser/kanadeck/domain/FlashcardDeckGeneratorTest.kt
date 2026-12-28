package com.darkkaiser.kanadeck.domain

import com.darkkaiser.kanadeck.data.catalog.KanaCatalog
import com.darkkaiser.kanadeck.data.model.KanaItemWithProgress
import com.darkkaiser.kanadeck.data.model.KanaProgress
import com.darkkaiser.kanadeck.data.model.KanaRow
import com.darkkaiser.kanadeck.data.model.KanaScript
import com.darkkaiser.kanadeck.data.model.ReviewFilterMode
import com.darkkaiser.kanadeck.data.model.StudyFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FlashcardDeckGeneratorTest {

    private val generator = FlashcardDeckGenerator()

    private fun sampleItems(
        bookmarkedIds: Set<Int> = emptySet(),
        weakIds: Set<Int> = emptySet()
    ): List<KanaItemWithProgress> = KanaCatalog.allCharacters.map { character ->
        KanaItemWithProgress(
            character = character,
            progress = KanaProgress(
                characterId = character.id,
                isBookmarked = character.id in bookmarkedIds,
                needsReview = character.id in weakIds
            )
        )
    }

    @Test
    fun buildsUniqueDeckForSeionHiraganaOnly() {
        val filter = StudyFilter(
            includeHiragana = true,
            includeKatakana = false,
            includeSeion = true,
            includeDakuonHandakuon = false,
            includeYoon = false
        )
        val deck = generator.buildShuffledDeck(sampleItems(), filter, random = Random(42))

        assertEquals(46, deck.size)
        assertEquals(46, deck.map { it.key }.toSet().size)
        assertTrue(deck.all { it.script == KanaScript.HIRAGANA })
    }

    @Test
    fun buildsCombinedDeckWhenBothScriptsEnabled() {
        val filter = StudyFilter(
            includeHiragana = true,
            includeKatakana = true,
            includeSeion = true,
            includeDakuonHandakuon = false,
            includeYoon = false,
            selectedRows = setOf(KanaRow.A)
        )
        val deck = generator.buildShuffledDeck(sampleItems(), filter, random = Random(7))

        assertEquals(10, deck.size)
        assertEquals(5, deck.count { it.script == KanaScript.HIRAGANA })
        assertEquals(5, deck.count { it.script == KanaScript.KATAKANA })
    }

    @Test
    fun avoidsBoundaryDuplicateOnReshuffle() {
        val filter = StudyFilter(
            includeHiragana = true,
            includeKatakana = false,
            includeSeion = true,
            includeDakuonHandakuon = false,
            includeYoon = false,
            selectedRows = setOf(KanaRow.A)
        )
        val items = sampleItems()
        val firstDeck = generator.buildShuffledDeck(items, filter, random = Random(1))
        val firstKey = firstDeck.first().key

        // Using same seed would normally produce the exact same first card
        val secondDeck = generator.buildShuffledDeck(
            allItems = items,
            filter = filter,
            lastCardKey = firstKey,
            random = Random(1)
        )
        assertNotEquals(firstKey, secondDeck.first().key)
    }

    @Test
    fun reviewModesReturnBookmarkedAndWeakRegardlessOfCategoryFilter() {
        // ID 72 is きゃ (Yoon)
        val items = sampleItems(bookmarkedIds = setOf(1, 72), weakIds = setOf(72))
        val bookmarkedFilter = StudyFilter(
            includeHiragana = true,
            includeKatakana = false,
            includeSeion = true,
            includeDakuonHandakuon = false,
            includeYoon = false,
            reviewFilterMode = ReviewFilterMode.BOOKMARKED
        )
        val weakFilter = bookmarkedFilter.copy(reviewFilterMode = ReviewFilterMode.WEAK)

        val bookmarkedDeck = generator.buildShuffledDeck(items, bookmarkedFilter, random = Random(10))
        val weakDeck = generator.buildShuffledDeck(items, weakFilter, random = Random(10))

        assertEquals(setOf(1, 72), bookmarkedDeck.map { it.character.id }.toSet())
        assertEquals(setOf(72), weakDeck.map { it.character.id }.toSet())
    }
}
