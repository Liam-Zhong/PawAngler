package org.chlzhong.pawangler

import android.content.Context

/** Progress key of one quality of one fish: "shimmerfin:3" means the 4th quality of shimmerfin is collected. */
fun key(fishId: String, q: Int) = "$fishId:$q"

/** Progress and follow list, stored locally. Progress is a set of [key]s; the follow list holds fish ids. */
class ProgressStore(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("progress", Context.MODE_PRIVATE)

    fun load(): Set<String> = prefs.getStringSet("done", emptySet())!!.toSet()

    fun save(set: Set<String>) {
        prefs.edit().putStringSet("done", HashSet(set)).apply()
    }

    fun loadStarred(): Set<String> = prefs.getStringSet("starred", emptySet())!!.toSet()

    fun saveStarred(set: Set<String>) {
        prefs.edit().putStringSet("starred", HashSet(set)).apply()
    }
}

// ---- per-fish progress bitmasks ------------------------------------------------------------
// A fish's progress is a 5-bit mask (bit q set = quality q collected). The grid folds the whole `done` set into
// fishId -> mask once, so each card receives only its own Int and collecting one quality recomposes one card.

const val FULL_MASK = 0b11111

/** The progress mask of one fish. */
fun progressMask(fishId: String, done: Set<String>): Int =
    (0 until QUALITY_COUNT).fold(0) { mask, q -> if (key(fishId, q) in done) mask or (1 shl q) else mask }

/** The progress masks of every fish that has any progress; malformed keys are skipped. */
fun progressMasks(done: Set<String>): Map<String, Int> {
    val m = HashMap<String, Int>()
    for (k in done) {
        val i = k.lastIndexOf(':')
        if (i <= 0) continue
        val q = k.substring(i + 1).toIntOrNull() ?: continue
        if (q !in 0 until QUALITY_COUNT) continue
        val id = k.substring(0, i)
        m[id] = (m[id] ?: 0) or (1 shl q)
    }
    return m
}

fun maskCount(mask: Int): Int = Integer.bitCount(mask)

/** The best collected quality, or the standard one when nothing is collected yet. */
fun maskTopQuality(mask: Int): Int = (QUALITY_COUNT - 1 downTo 0).firstOrNull { mask and (1 shl it) != 0 } ?: 0

fun isComplete(fish: Fish, done: Set<String>): Boolean = progressMask(fish.id, done) == FULL_MASK

fun collectedCount(fish: Fish, done: Set<String>): Int = maskCount(progressMask(fish.id, done))

/** The picture a fish shows: its best collected quality (the standard one when nothing is collected). */
fun displayQuality(fish: Fish, done: Set<String>): Int = maskTopQuality(progressMask(fish.id, done))
