package org.chlzhong.pawangler

import androidx.compose.runtime.Immutable

/** The game's collection book has two tabs: 1 = fish, 2 = everything else (shrimp, crabs, turtles, fossils, junk ...). */
const val GAME_TAB_FISH = 1
const val GAME_TAB_OTHER = 2

/** Section heading, kept as data so the UI can localize it. */
sealed interface SectionTitle {
    data class Letter(val text: String) : SectionTitle
    data class Fight(val level: Int) : SectionTitle
    data class GameTab(val number: Int) : SectionTitle
    data object Other : SectionTitle
}

/** One group in the list: [key] feeds the side index (letter/number), [title] is the heading. */
@Immutable
data class Section(val key: String, val title: SectionTitle, val fish: List<Fish>)

/**
 * Groups the (already filtered) fish by sort mode. [shown] is already sorted (pinyin / English name),
 * so every group keeps that order. In-game order follows the tabs in [gameTabs] (titled "Fish" and "Other"); entries missing
 * from the tabs are appended to the "Other" tab, or get an "Other" section of their own when that tab is not shown.
 */
fun buildSections(
    shown: List<Fish>,
    mode: SortMode,
    gameTabs: List<List<String>>,
    fightDescending: Boolean = false,
): List<Section> = when (mode) {
    SortMode.ALPHABET -> alphabetSections(shown)
    SortMode.FIGHT -> shown.groupBy { it.fight }
        .toSortedMap(if (fightDescending) compareByDescending<Int> { it } else compareBy<Int> { it })
        .map { (level, list) -> Section(level.toString(), SectionTitle.Fight(level), list) }
    SortMode.GAME -> if (gameTabs.isEmpty()) alphabetSections(shown) else gameSections(shown, gameTabs)
}

private fun alphabetSections(shown: List<Fish>): List<Section> =
    shown.groupBy { it.initial }.toSortedMap().map { (c, list) -> Section(c.toString(), SectionTitle.Letter(c.toString()), list) }

private fun gameSections(shown: List<Fish>, gameTabs: List<List<String>>): List<Section> {
    val byId = shown.associateBy { it.id }
    val used = HashSet<String>()
    val out = ArrayList<Section>()
    gameTabs.forEachIndexed { i, ids ->
        val list = ids.mapNotNull { byId[it] }
        list.forEach { used += it.id }
        if (list.isNotEmpty()) out += Section((i + 1).toString(), SectionTitle.GameTab(i + 1), list)
    }
    val rest = shown.filter { it.id !in used }
    if (rest.isNotEmpty()) {
        val otherTab = out.indexOfFirst { it.title == SectionTitle.GameTab(GAME_TAB_OTHER) }
        if (otherTab >= 0) out[otherTab] = out[otherTab].copy(fish = out[otherTab].fish + rest)
        else out += Section("·", SectionTitle.Other, rest)
    }
    return out
}

/** Order for swiping between detail cards: the same as the list (row by row), including filters, search and sorting. */
fun pagerOrder(sections: List<Section>): List<String> = sections.flatMap { sec -> sec.fish.map { it.id } }
