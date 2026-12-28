package com.darkkaiser.kanadeck.data.catalog

import com.darkkaiser.kanadeck.data.model.KanaCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KanaCatalogTest {

    @Test
    fun catalogContainsExact104CharactersWithCorrectCategoryCounts() {
        val all = KanaCatalog.allCharacters
        assertEquals(104, all.size)
        assertEquals(46, all.count { it.category == KanaCategory.SEION })
        assertEquals(25, all.count { it.category == KanaCategory.DAKUON_HANDAKUON })
        assertEquals(33, all.count { it.category == KanaCategory.YOON })
    }

    @Test
    fun characterIdsAreUniqueAndContiguousFrom1To104() {
        val ids = KanaCatalog.allCharacters.map { it.id }
        assertEquals(104, ids.toSet().size)
        assertEquals((1..104).toList(), ids)
    }

    @Test
    fun allFieldsAreNonBlankAndHepburnRomajiIsConsistent() {
        for (c in KanaCatalog.allCharacters) {
            assertTrue("hiragana blank for ${c.id}", c.hiragana.isNotBlank())
            assertTrue("katakana blank for ${c.id}", c.katakana.isNotBlank())
            assertTrue("koreanReading blank for ${c.id}", c.koreanReading.isNotBlank())
            assertTrue("romaji blank for ${c.id}", c.romaji.isNotBlank())
        }

        val byHiragana = KanaCatalog.allCharacters.associateBy { it.hiragana }
        assertEquals("shi", byHiragana["し"]?.romaji)
        assertEquals("chi", byHiragana["ち"]?.romaji)
        assertEquals("tsu", byHiragana["つ"]?.romaji)
        assertEquals("fu", byHiragana["ふ"]?.romaji)
        assertEquals("ji", byHiragana["じ"]?.romaji)
        assertEquals("zu", byHiragana["ず"]?.romaji)
        assertEquals("sha", byHiragana["しゃ"]?.romaji)
        assertEquals("cha", byHiragana["ちゃ"]?.romaji)
        assertEquals("ja", byHiragana["じゃ"]?.romaji)
    }

    @Test
    fun chartRowsCoverEveryCharacterWithoutDuplicates() {
        val seionKeys = KanaCatalog.seionChartRowsOrder.toSet()
        val dakuonKeys = KanaCatalog.dakuonChartRowsOrder.toSet()
        val yoonKeys = KanaCatalog.yoonChartRowsOrder.toSet()

        for (c in KanaCatalog.allCharacters) {
            when (c.category) {
                KanaCategory.SEION -> assertTrue(c.chartRowKey in seionKeys)
                KanaCategory.DAKUON_HANDAKUON -> assertTrue(c.chartRowKey in dakuonKeys)
                KanaCategory.YOON -> assertTrue(c.chartRowKey in yoonKeys)
            }
        }
    }
}
