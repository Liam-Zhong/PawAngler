package org.chlzhong.pawangler

import org.junit.Assert.assertEquals
import org.junit.Test

class ChlSortingTest {
    // Already sorted by pinyin / English name, like the output of loadFish.
    private val shown = listOf(
        testFish("a1", initial = 'A', fight = 3), testFish("b1", initial = 'B', fight = 1),
        testFish("b2", initial = 'B', fight = 3), testFish("c1", initial = 'C', fight = 1),
    )

    @Test fun `alphabetical order groups by initial`() {
        val s = buildSections(shown, SortMode.ALPHABET, emptyList())
        assertEquals(listOf("A", "B", "C"), s.map { it.key })
        assertEquals(listOf("b1", "b2"), s[1].fish.map { it.id })
    }

    @Test fun `fight order groups ascending and keeps alphabetical order inside`() {
        val s = buildSections(shown, SortMode.FIGHT, emptyList())
        assertEquals(listOf("1", "3"), s.map { it.key })
        assertEquals(SectionTitle.Fight(1), s[0].title)
        assertEquals(listOf("b1", "c1"), s[0].fish.map { it.id })
        assertEquals(listOf("a1", "b2"), s[1].fish.map { it.id })
    }

    @Test fun `descending fight order reverses the groups`() {
        val s = buildSections(shown, SortMode.FIGHT, emptyList(), fightDescending = true)
        assertEquals(listOf("3", "1"), s.map { it.key })
        assertEquals(listOf("a1", "b2"), s[0].fish.map { it.id })
    }

    @Test fun `game order follows the tabs and skips filtered-out fish`() {
        val s = buildSections(shown, SortMode.GAME, listOf(listOf("c1", "a1", "zzz"), listOf("b2")))
        // b1 is in no tab: it joins the Other tab instead of creating a second Other heading.
        assertEquals(listOf(SectionTitle.GameTab(GAME_TAB_FISH), SectionTitle.GameTab(GAME_TAB_OTHER)), s.map { it.title })
        assertEquals(listOf("c1", "a1"), s[0].fish.map { it.id })
        assertEquals(listOf("b2", "b1"), s[1].fish.map { it.id })
    }

    @Test fun `fish in no tab get their own Other section when the Other tab is not shown`() {
        val s = buildSections(shown, SortMode.GAME, listOf(listOf("c1", "a1"), listOf("zzz")))
        assertEquals(listOf(SectionTitle.GameTab(GAME_TAB_FISH), SectionTitle.Other), s.map { it.title })
        assertEquals(listOf("b1", "b2"), s[1].fish.map { it.id })
    }

    @Test fun `game order without tab data falls back to alphabetical`() {
        assertEquals(listOf("A", "B", "C"), buildSections(shown, SortMode.GAME, emptyList()).map { it.key })
    }

    @Test fun `swiping between details follows the list row by row`() {
        assertEquals(listOf("b1", "c1", "a1", "b2"), pagerOrder(buildSections(shown, SortMode.FIGHT, emptyList())))
        val game = buildSections(shown, SortMode.GAME, listOf(listOf("c1", "a1"), listOf("b2")))
        assertEquals(listOf("c1", "a1", "b2", "b1"), pagerOrder(game))
    }
}
