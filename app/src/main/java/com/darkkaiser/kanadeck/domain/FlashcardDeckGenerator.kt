package com.darkkaiser.kanadeck.domain

import com.darkkaiser.kanadeck.data.model.KanaCharacter
import com.darkkaiser.kanadeck.data.model.KanaItemWithProgress
import com.darkkaiser.kanadeck.data.model.KanaScript
import com.darkkaiser.kanadeck.data.model.ReviewFilterMode
import com.darkkaiser.kanadeck.data.model.StudyFilter
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

data class FlashcardCard(
    val character: KanaCharacter,
    val script: KanaScript
) {
    val key: String get() = "${character.id}_${script.name}"
    val displayText: String get() = character.textFor(script)
}

@Singleton
class FlashcardDeckGenerator @Inject constructor() {

    fun filterCharacters(
        allItems: List<KanaItemWithProgress>,
        filter: StudyFilter
    ): List<KanaItemWithProgress> {
        if (!filter.hasAnyScript) return emptyList()

        return when (filter.reviewFilterMode) {
            ReviewFilterMode.BOOKMARKED -> allItems.filter { it.progress.isBookmarked }
            ReviewFilterMode.WEAK -> allItems.filter { it.progress.needsReview }
            ReviewFilterMode.ALL -> {
                val categories = filter.enabledCategories()
                if (categories.isEmpty() || filter.selectedRows.isEmpty()) {
                    emptyList()
                } else {
                    allItems.filter { item ->
                        item.character.category in categories &&
                            item.character.row in filter.selectedRows
                    }
                }
            }
        }
    }

    fun buildShuffledDeck(
        allItems: List<KanaItemWithProgress>,
        filter: StudyFilter,
        lastCardKey: String? = null,
        random: Random = Random.Default
    ): List<FlashcardCard> {
        val scripts = filter.enabledScripts()
        if (scripts.isEmpty()) return emptyList()

        val matchedItems = filterCharacters(allItems, filter)
        if (matchedItems.isEmpty()) return emptyList()

        val cards = mutableListOf<FlashcardCard>()
        for (item in matchedItems) {
            for (script in scripts) {
                cards.add(FlashcardCard(character = item.character, script = script))
            }
        }

        cards.shuffle(random)

        if (cards.size >= 2 && lastCardKey != null && cards.first().key == lastCardKey) {
            val swapIndex = cards.lastIndex
            val first = cards[0]
            cards[0] = cards[swapIndex]
            cards[swapIndex] = first
        }

        return cards
    }
}
