package org.chlzhong.pawangler

data class NearFish(val fish: Fish, val missingQuality: Int)

/** Qualities collected in a season/location group, out of every quality of the fish available there (fish x 5). */
data class GroupProgress(val id: String, val collected: Int, val total: Int)

data class Insights(
    val nearComplete: List<NearFish>,
    val bySeason: List<GroupProgress>,
    val byLocation: List<GroupProgress>,
)

/** Stats panel data: fish one quality away from completion, plus collected-quality progress by season and location. */
fun computeInsights(fishList: List<Fish>, done: Set<String>): Insights {
    val near = fishList.mapNotNull { f ->
        val missing = (0 until QUALITY_COUNT).filter { key(f.id, it) !in done }
        if (missing.size == 1) NearFish(f, missing[0]) else null
    }
    fun group(order: List<String>, of: (Fish) -> List<String>): List<GroupProgress> =
        order.map { id ->
            val members = fishList.filter { id in of(it) }
            // Counted in qualities, not species: every collected quality of every fish found there.
            GroupProgress(id, members.sumOf { collectedCount(it, done) }, members.size * QUALITY_COUNT)
        }.filter { it.total > 0 }
    return Insights(near, group(SEASON_ORDER) { it.seasons }, group(LOC_ORDER) { it.locations })
}
