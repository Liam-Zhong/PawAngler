package org.chlzhong.pawangler

import org.junit.Assert.assertEquals
import org.junit.Test

class ChlFiltersTest {
    private val list = listOf(
        testFish("river", seasons = listOf("spring"), locations = listOf("riverside", "dock")),
        testFish("pondfish", seasons = listOf("spring", "winter"), locations = listOf("pond")),
        testFish("ice", seasons = listOf("winter"), locations = listOf("ice_hole"), times = listOf("dawn"), weather = listOf("sunny")),
    )

    private fun ids(f: Filters, fish: List<Fish> = list, done: Set<String> = emptySet(), starred: Set<String> = emptySet()) =
        fish.filter { f.matches(it, done, starred) }.map { it.id }

    @Test fun `no filter matches everything`() = assertEquals(listOf("river", "pondfish", "ice"), ids(Filters()))

    @Test fun `picks inside one category are OR-ed`() =
        assertEquals(listOf("river", "ice"), ids(Filters(locations = setOf("dock", "ice_hole"))))

    @Test fun `different categories are AND-ed`() =
        assertEquals(listOf("pondfish"), ids(Filters(seasons = setOf("spring"), locations = setOf("pond"))))

    @Test fun `time and weather filter`() =
        assertEquals(listOf("ice"), ids(Filters(times = setOf("dawn"), weathers = setOf("sunny"))))

    @Test fun `the rod filter uses the rod kinds derived from the location`() {
        val fish = listOf(
            testFish("ballet", locations = listOf("riverside"), rodKinds = setOf("lure")),
            testFish("pondfish", locations = listOf("pond"), rodKinds = setOf("pond")),
            testFish("both", locations = listOf("pond", "dock"), rodKinds = setOf("pond", "lure")),
        )
        assertEquals(listOf("pondfish", "both"), ids(Filters(rods = setOf("pond")), fish))
        assertEquals(listOf("ballet", "both"), ids(Filters(rods = setOf("lure")), fish))
        assertEquals(1, Filters(rods = setOf("pond")).activeCount)
    }

    @Test fun `the gear filter matches light or heavy and skips fish without gear`() {
        val fish = listOf(testFish("l", gear = "light"), testFish("h", gear = "heavy"), testFish("n", gear = null))
        assertEquals(listOf("l"), ids(Filters(gears = setOf("light")), fish))
        assertEquals(listOf("l", "h"), ids(Filters(gears = setOf("light", "heavy")), fish))
        assertEquals(1, Filters(gears = setOf("heavy")).activeCount)
    }

    @Test fun `the followed status uses the follow list`() =
        assertEquals(listOf("ice"), ids(Filters(status = STATUS_FOLLOWED), starred = setOf("ice")))

    @Test fun `the complete and incomplete statuses use the collection progress`() {
        val done = allQualities("river")
        assertEquals(listOf("river"), ids(Filters(status = STATUS_COMPLETE), done = done))
        assertEquals(listOf("pondfish", "ice"), ids(Filters(status = STATUS_INCOMPLETE), done = done))
    }

    @Test fun `the search text alone does not make the filters active`() {
        assertEquals(false, Filters(query = "ice").isActive)
        assertEquals(true, Filters(status = STATUS_COMPLETE).isActive)
    }
}
