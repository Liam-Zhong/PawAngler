package org.chlzhong.pawangler

/** Status filter values. */
const val STATUS_ALL = 0
const val STATUS_COMPLETE = 1
const val STATUS_INCOMPLETE = 2
const val STATUS_FOLLOWED = 3

/**
 * Filters: search text + status (STATUS_*) + season, time, weather, location,
 * rod and gear (light / heavy). Several picks inside one category are OR-ed, different categories are AND-ed.
 * Rods are derived from the fish's locations (pond / ice hole = pond rod, others = lure), see Fish.rodKinds.
 */
data class Filters(
    val query: String = "",
    val status: Int = STATUS_ALL,
    val seasons: Set<String> = emptySet(),
    val times: Set<String> = emptySet(),
    val weathers: Set<String> = emptySet(),
    val locations: Set<String> = emptySet(),
    val rods: Set<String> = emptySet(),
    val gears: Set<String> = emptySet(),
) {
    val activeCount: Int get() = seasons.size + times.size + weathers.size + locations.size + rods.size + gears.size

    /** Whether any filter-panel condition is active (the search text does not count: the search field is visible itself). */
    val isActive: Boolean get() = status != STATUS_ALL || activeCount > 0
}

fun Filters.matches(f: Fish, done: Set<String>, starred: Set<String> = emptySet()): Boolean {
    val okStatus = when (status) {
        STATUS_COMPLETE -> isComplete(f, done)
        STATUS_INCOMPLETE -> !isComplete(f, done)
        STATUS_FOLLOWED -> f.id in starred
        else -> true
    }
    return okStatus &&
        f.matchesQuery(query) &&
        (seasons.isEmpty() || f.seasons.any { it in seasons }) &&
        (times.isEmpty() || f.times.any { it in times }) &&
        (weathers.isEmpty() || f.weather.any { it in weathers }) &&
        (locations.isEmpty() || f.locations.any { it in locations }) &&
        (rods.isEmpty() || f.rodKinds.any { it in rods }) &&
        (gears.isEmpty() || (f.gear != null && f.gear in gears))
}
