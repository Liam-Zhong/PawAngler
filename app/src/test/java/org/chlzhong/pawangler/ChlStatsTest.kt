package org.chlzhong.pawangler

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChlStatsTest {
    @Test fun `no progress means no top catch`() {
        val s = computeStats(listOf(testFish("a", fight = 3)), emptySet())
        assertEquals(0, s.qualitiesCaught)
        assertNull(s.top)
    }

    @Test fun `the top catch is the collected fish with the highest fight level`() {
        val top = computeStats(listOf(testFish("a", fight = 2), testFish("b", fight = 5)), setOf(key("a", 4), key("b", 0))).top!!
        assertEquals("b", top.fish.id)
        assertEquals(0, top.quality)
    }

    @Test fun `a fight level tie goes to the higher quality`() {
        val list = listOf(testFish("a", fight = 4), testFish("b", fight = 4))
        val top = computeStats(list, setOf(key("a", 1), key("b", 3), key("b", 0))).top!!
        assertEquals("b", top.fish.id)
        assertEquals(3, top.quality)
    }

    @Test fun `counts per quality and per species`() {
        val s = computeStats(listOf(testFish("a"), testFish("b")), allQualities("a") + key("b", 2))
        assertEquals(listOf(1, 1, 2, 1, 1), s.perQuality)
        assertEquals(6, s.qualitiesCaught)
        assertEquals(2 * QUALITY_COUNT, s.qualitiesTotal)
        assertEquals(1, s.speciesComplete)
        assertEquals(2, s.speciesAny)
    }

    @Test fun `near complete lists the fish missing exactly one quality`() {
        val list = listOf(testFish("a"), testFish("b"))
        val near = computeInsights(list, (0 until 4).map { key("a", it) }.toSet() + key("b", 0)).nearComplete
        assertEquals(listOf("a"), near.map { it.fish.id })
        assertEquals(4, near[0].missingQuality)
    }

    @Test fun `season and location progress count collected qualities`() {
        val list = listOf(
            testFish("a", seasons = listOf("spring", "winter"), locations = listOf("pond")),
            testFish("b", seasons = listOf("winter"), locations = listOf("dock", "pond")),
            testFish("c", seasons = listOf("spring"), locations = listOf("dock")),
        )
        // a has 2 qualities, b has 1, c has none.
        val ins = computeInsights(list, setOf(key("a", 0), key("a", 1), key("b", 0)))
        assertEquals(GroupProgress("winter", 3, 2 * QUALITY_COUNT), ins.bySeason.first { it.id == "winter" })
        assertEquals(GroupProgress("spring", 2, 2 * QUALITY_COUNT), ins.bySeason.first { it.id == "spring" })
        assertEquals(GroupProgress("dock", 1, 2 * QUALITY_COUNT), ins.byLocation.first { it.id == "dock" })
        assertNull("groups without fish are not listed", ins.bySeason.firstOrNull { it.id == "summer" })
    }
}
