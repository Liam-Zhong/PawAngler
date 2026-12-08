package org.chlzhong.pawangler

import org.junit.Assert.assertEquals
import org.junit.Test

class SortingTest {
    private fun fish(id: String, initial: Char, fight: Int) = Fish(
        id = id, name = id, pinyin = id, initial = initial, description = "",
        rods = emptyList(), gear = null, fight = fight,
        locations = emptyList(), times = emptyList(), weather = emptyList(), seasons = emptyList(),
        prices = listOf(1, 2, 3, 4, 5), rarityNames = null,
    )

    // Input already sorted by pinyin / English name (same as loadFish output)
    private val shown = listOf(fish("a1", 'A', 3), fish("b1", 'B', 1), fish("b2", 'B', 3), fish("c1", 'C', 1))

    @Test fun alphabet_groupsByInitial() {
        val s = buildSections(shown, SortMode.ALPHABET, emptyList())
        assertEquals(listOf("A", "B", "C"), s.map { it.key })
        assertEquals(listOf("b1", "b2"), s[1].fish.map { it.id })
    }

    @Test fun fight_groupsAscendingAndKeepsAlphabetOrderInside() {
        val s = buildSections(shown, SortMode.FIGHT, emptyList())
        assertEquals(listOf("1", "3"), s.map { it.key })
        assertEquals(SectionTitle.Fight(1), s[0].title)
        assertEquals(listOf("b1", "c1"), s[0].fish.map { it.id })
        assertEquals(listOf("a1", "b2"), s[1].fish.map { it.id })
    }

    @Test fun fight_descending_reversesGroupOrder() {
        val s = buildSections(shown, SortMode.FIGHT, emptyList(), fightDescending = true)
        assertEquals(listOf("3", "1"), s.map { it.key })
        assertEquals(listOf("a1", "b2"), s[0].fish.map { it.id })
    }

    @Test fun game_followsTabOrder_andSkipsFilteredOutFish() {
        val tabs = listOf(listOf("c1", "a1", "zzz"), listOf("b2"))
        val s = buildSections(shown, SortMode.GAME, tabs)
        // b1 is in no tab: it joins the "Other" tab instead of creating a second "Other" heading
        assertEquals(listOf(SectionTitle.GameTab(GAME_TAB_FISH), SectionTitle.GameTab(GAME_TAB_OTHER)), s.map { it.title })
        assertEquals(listOf("c1", "a1"), s[0].fish.map { it.id })
        assertEquals(listOf("b2", "b1"), s[1].fish.map { it.id })
    }

    @Test fun game_unlistedFishGetTheirOwnOtherSection_whenTheOtherTabIsNotShown() {
        val s = buildSections(shown, SortMode.GAME, listOf(listOf("c1", "a1"), listOf("zzz")))
        assertEquals(listOf(SectionTitle.GameTab(GAME_TAB_FISH), SectionTitle.Other), s.map { it.title })
        assertEquals(listOf("b1", "b2"), s[1].fish.map { it.id })
    }

    @Test fun game_withoutTabData_fallsBackToAlphabet() {
        val s = buildSections(shown, SortMode.GAME, emptyList())
        assertEquals(listOf("A", "B", "C"), s.map { it.key })
    }

    @Test fun pagerOrder_isRowMajorAcrossSections() {
        val fight = buildSections(shown, SortMode.FIGHT, emptyList())
        assertEquals(listOf("b1", "c1", "a1", "b2"), pagerOrder(fight))
        val game = buildSections(shown, SortMode.GAME, listOf(listOf("c1", "a1"), listOf("b2")))
        assertEquals(listOf("c1", "a1", "b2", "b1"), pagerOrder(game))
    }
}
