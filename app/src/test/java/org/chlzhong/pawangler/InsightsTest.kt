package org.chlzhong.pawangler

import org.junit.Assert.assertEquals
import org.junit.Test

class InsightsTest {
    private fun fish(id: String, seasons: List<String>, locations: List<String>) = Fish(
        id = id, name = id, pinyin = id, initial = 'A', description = "",
        rods = emptyList(), gear = null, fight = 1,
        locations = locations, times = emptyList(), weather = emptyList(), seasons = seasons,
        prices = listOf(1, 2, 3, 4, 5), rarityNames = null,
    )

    @Test fun nearComplete_listsFishMissingExactlyOneQuality() {
        val list = listOf(fish("a", listOf("spring"), listOf("pond")), fish("b", listOf("spring"), listOf("pond")))
        val done = (0 until 4).map { key("a", it) }.toSet() + key("b", 0)
        val near = computeInsights(list, done).nearComplete
        assertEquals(1, near.size)
        assertEquals("a", near[0].fish.id)
        assertEquals(4, near[0].missingQuality)
    }

    @Test fun groupProgress_countsCollectedQualitiesPerSeasonAndLocation() {
        val list = listOf(
            fish("a", listOf("spring", "winter"), listOf("pond")),
            fish("b", listOf("winter"), listOf("dock", "pond")),
            fish("c", listOf("spring"), listOf("dock")),
        )
        // a has 2 qualities, b has 1, c has none.
        val done = setOf(key("a", 0), key("a", 1), key("b", 0))
        val ins = computeInsights(list, done)
        val winter = ins.bySeason.first { it.id == "winter" }
        assertEquals(3, winter.collected) // a: 2 + b: 1
        assertEquals(2 * QUALITY_COUNT, winter.total) // two fish x five qualities
        val spring = ins.bySeason.first { it.id == "spring" }
        assertEquals(2, spring.collected) // a: 2, c: 0
        assertEquals(2 * QUALITY_COUNT, spring.total)
        val dock = ins.byLocation.first { it.id == "dock" }
        assertEquals(1, dock.collected)
        assertEquals(2 * QUALITY_COUNT, dock.total)
        assertEquals(null, ins.bySeason.firstOrNull { it.id == "summer" }) // groups without any fish are not listed
    }
}
