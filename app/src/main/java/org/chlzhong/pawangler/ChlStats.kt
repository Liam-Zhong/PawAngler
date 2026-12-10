package org.chlzhong.pawangler

/** The collected fish with the highest fight level, with its best collected quality. */
data class TopCatch(val fish: Fish, val quality: Int)

data class CollectionStats(
    val speciesTotal: Int,
    val speciesAny: Int,
    val speciesComplete: Int,
    val qualitiesCaught: Int,
    val qualitiesTotal: Int,
    val perQuality: List<Int>,
    val top: TopCatch?,
)

/**
 * Collection stats for the stats sheet and the share card: collected qualities in total and per quality, species caught /
 * complete, and the [TopCatch]. Ties for the top catch are broken by the best collected quality, then by its sell price.
 */
fun computeStats(fishList: List<Fish>, done: Set<String>): CollectionStats {
    val masks = fishList.map { progressMask(it.id, done) }
    val per = List(QUALITY_COUNT) { q -> masks.count { it and (1 shl q) != 0 } }
    val caught = fishList.zip(masks).filter { (_, m) -> m != 0 }.map { (f, m) -> TopCatch(f, maskTopQuality(m)) }
    val top = caught.maxWithOrNull(compareBy({ it.fish.fight }, { it.quality }, { it.fish.prices[it.quality] }))
    return CollectionStats(
        speciesTotal = fishList.size,
        speciesAny = caught.size,
        speciesComplete = masks.count { it == FULL_MASK },
        qualitiesCaught = per.sum(),
        qualitiesTotal = fishList.size * QUALITY_COUNT,
        perQuality = per,
        top = top,
    )
}

data class NearFish(val fish: Fish, val missingQuality: Int)

/** Qualities collected in a season/location group, out of every quality of the fish available there (fish x 5). */
data class GroupProgress(val id: String, val collected: Int, val total: Int)

data class Insights(
    val nearComplete: List<NearFish>,
    val bySeason: List<GroupProgress>,
    val byLocation: List<GroupProgress>,
)

/** Stats sheet data: fish one quality away from completion, plus collected-quality progress by season and location. */
fun computeInsights(fishList: List<Fish>, done: Set<String>): Insights {
    val near = fishList.mapNotNull { f ->
        val missing = FULL_MASK and progressMask(f.id, done).inv()
        if (maskCount(missing) == 1) NearFish(f, Integer.numberOfTrailingZeros(missing)) else null
    }
    fun group(order: List<String>, of: (Fish) -> List<String>): List<GroupProgress> =
        order.map { id ->
            val members = fishList.filter { id in of(it) }
            // Counted in qualities, not species: every collected quality of every fish found there.
            GroupProgress(id, members.sumOf { collectedCount(it, done) }, members.size * QUALITY_COUNT)
        }.filter { it.total > 0 }
    return Insights(near, group(SEASON_ORDER) { it.seasons }, group(LOC_ORDER) { it.locations })
}
