package org.chlzhong.pawangler

import android.content.Context
import android.graphics.Typeface
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

const val QUALITY_COUNT = 5
val QUALITY_IDS = listOf("standard", "uncommon", "rare", "epic", "legendary")
val QUALITY_COLORS = listOf(
    Color(0xFFB0B0B0), Color(0xFF4CAF50), Color(0xFF2196F3), Color(0xFF9C27B0), Color(0xFFFFB300)
)

/** Readable content color (the check mark) on top of each QUALITY_COLORS entry: dark on the light ones, white on purple. */
val QUALITY_ON_COLORS = listOf(
    Color(0xFF1F1F1F), Color(0xFF10210F), Color(0xFF06223A), Color(0xFFFFFFFF), Color(0xFF2B1D00)
)

/** Content languages available in data/*.json. UI strings live in res/values*/strings.xml. */
const val LANG_ZH = "zh"
const val LANG_EN = "en"

/** Every Chinese locale (zh-CN, zh-TW, ...) uses the Simplified Chinese content; everything else uses English. */
fun appLangOf(locale: Locale): String = if (locale.language == "zh") LANG_ZH else LANG_EN

private fun contentKey(lang: String) = if (lang == LANG_ZH) "zh-CN" else "en"

/** Normalize English fish names to title case so every displayed name is consistently capitalized. */
internal fun titleCaseEnglishName(name: String): String =
    Regex("[\\p{L}\\p{M}]+").replace(name) { match ->
        match.value.lowercase(Locale.ENGLISH).replaceFirstChar { it.titlecase(Locale.ENGLISH) }
    }

/** Reads a {"zh-CN": "...", "en": "..."} object in the wanted language, falling back to the other one. */
private fun JSONObject.localized(lang: String): String {
    val other = if (lang == LANG_ZH) "en" else "zh-CN"
    return optString(contentKey(lang)).ifBlank { optString(other) }
}

val SEASON_ORDER = listOf("spring", "summer", "autumn", "winter")
val LOC_ORDER = listOf("riverside", "dock", "river_bend", "midstream", "boulder", "wreckage", "pond", "ice_hole")
val TIME_ORDER = listOf("after_midnight", "dawn", "morning", "afternoon", "dusk", "night")
val WEATHER_ORDER = listOf("sunny", "foggy", "light_rain", "heavy_rain", "light_snow", "heavy_snow", "meteor_shower")

/** Rod options in the filter (the simple rod does not depend on the location, so it is not derived from it). */
val ROD_FILTER_ORDER = listOf("lure", "pond")

/** Gear classes (the site's "gear" filter): the `gear` field in fish.json, light / heavy. */
val GEAR_ORDER = listOf("light", "heavy")

/** A concrete in-game rod (data/rods.json): kind=lure/pond/simple, gear=light/heavy. [name] is already localized. */
@Immutable
data class Rod(val id: String, val name: String, val kind: String, val gear: String)

/**
 * One fish, already localized for the active content language. Marked @Immutable so Compose can skip
 * recomposing cards whose fish did not change (the List/Set fields would otherwise make it "unstable").
 */
@Immutable
data class Fish(
    val id: String,
    val name: String,
    val pinyin: String,
    val initial: Char,
    val description: String,
    val rods: List<String>,
    val gear: String?,
    val fight: Int,
    val locations: List<String>,
    val times: List<String>,
    val weather: List<String>,
    val seasons: List<String>,
    val prices: List<Int>,
    val rarityNames: List<String>?,
    /** Rod kind derived from the fish's locations (lure / pond); the site's raw `rods` field is kept as is. */
    val rodKinds: Set<String> = emptySet(),
    /** Concrete rods that can catch the fish (data/fish_rods.json, filtered by location); empty when unknown. */
    val usableRods: List<Rod> = emptyList(),
    val rarityDescs: List<String>? = null,
    val isNew: Boolean = false,
    /** Lower-case, space-free search haystacks (names in every language, full pinyin, pinyin initials). Built once at load. */
    val searchTerms: List<String> = searchTermsOf(listOf(name), pinyin),
)

fun searchTermsOf(names: List<String>, pinyin: String): List<String> {
    val out = ArrayList<String>()
    for (n in names) {
        val t = n.lowercase().replace(" ", "")
        if (t.isNotEmpty()) out += t
    }
    val joined = pinyin.replace(" ", "").lowercase()
    if (joined.isNotEmpty()) out += joined
    val initials = pinyin.split(" ").filter { it.isNotEmpty() }.joinToString("") { it.take(1) }.lowercase()
    if (initials.isNotEmpty()) out += initials
    return out
}

/** Search matches names (any language), full pinyin and pinyin initials ("qxd" finds Seven Stars). Spaces are ignored. */
fun Fish.matchesQuery(raw: String): Boolean {
    val q = raw.trim().lowercase().replace(" ", "")
    if (q.isEmpty()) return true
    return searchTerms.any { it.contains(q) }
}

/** File names found in assets/fish_images (scanned once at start-up). */
var bundledImages: Set<String> = emptySet()

/** Fish images are bundled with the app (works offline). Returns null when the file is missing; the UI then shows no thumbnail. */
fun fishImageModel(id: String, quality: Int): String? {
    val file = "${id}_${QUALITY_IDS[quality]}.webp"
    return if (file in bundledImages) "file:///android_asset/fish_images/$file" else null
}

/** Optional font: drop a font file named app_font.ttf into assets/fonts/; the system font is used otherwise. */
fun loadAppTypeface(ctx: Context): Typeface? = try {
    Typeface.createFromAsset(ctx.assets, "fonts/app_font.ttf")
} catch (e: Exception) {
    null
}

fun loadAppFont(ctx: Context): FontFamily? = loadAppTypeface(ctx)?.let { FontFamily(it) }

private fun JSONArray.strings(): List<String> = List(length()) { getString(it) }

private fun readAsset(ctx: Context, name: String): String = ctx.assets.open(name).bufferedReader().use { it.readText() }

/** Rod kinds used at each location (locations.json); falls back to the built-in mapping (pond/ice hole = pond rod). */
fun loadLocationRods(ctx: Context): Map<String, List<String>> {
    val fallback = LOC_ORDER.associateWith { if (it == "pond" || it == "ice_hole") listOf("pond") else listOf("lure") }
    return try {
        val arr = JSONArray(readAsset(ctx, "locations.json"))
        val map = HashMap<String, List<String>>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val rods = o.optJSONArray("rods")?.strings()
            if (!rods.isNullOrEmpty()) map[o.getString("id")] = rods
        }
        if (map.isEmpty()) fallback else fallback + map
    } catch (e: Exception) {
        fallback
    }
}

/** game_order.json: the in-game codex tabs and order, as lists of fish ids; empty when missing (the UI falls back to alphabetical). */
fun loadGameOrder(ctx: Context): List<List<String>> = try {
    val tabs = JSONObject(readAsset(ctx, "game_order.json")).getJSONArray("tabs")
    List(tabs.length()) { tabs.getJSONObject(it).getJSONArray("fish").strings() }
} catch (e: Exception) {
    emptyList()
}

fun loadRods(ctx: Context, lang: String = LANG_ZH): Map<String, Rod> = try {
    val arr = JSONArray(readAsset(ctx, "rods.json"))
    (0 until arr.length()).map { arr.getJSONObject(it) }.associate { o ->
        val zh = o.getString("name")
        val name = if (lang == LANG_EN) o.optString("name_en").ifBlank { zh } else zh
        o.getString("id") to Rod(o.getString("id"), name, o.getString("kind"), o.getString("gear"))
    }
} catch (e: Exception) {
    emptyMap()
}

/** fish_rods.json: fish id -> usable rod ids; empty when missing (the UI shows the rod type instead). */
fun loadFishRods(ctx: Context): Map<String, List<String>> = try {
    val o = JSONObject(readAsset(ctx, "fish_rods.json")).getJSONObject("rods")
    o.keys().asSequence().associateWith { k -> o.getJSONArray(k).strings() }
} catch (e: Exception) {
    emptyMap()
}

/**
 * What the "Rod" row shows: when exactly one concrete rod can catch the fish, just that rod's name;
 * otherwise the rod kinds derived from its locations (plus "simple" when the simple rod works).
 * [kindLabel] turns a kind id (lure / pond / simple) into display text.
 */
fun Fish.rodDisplay(kindLabel: (String) -> String): String {
    if (usableRods.size == 1) return usableRods[0].name
    val kinds = ROD_FILTER_ORDER.filter { it in rodKinds }.map(kindLabel).toMutableList()
    if (usableRods.any { it.kind == "simple" }) kinds += kindLabel("simple")
    return kinds.joinToString("/")
}

/** Reads data/fish.json for the given content language. Sorted by pinyin (zh) or by English name (en). */
fun loadFish(ctx: Context, lang: String = LANG_ZH): List<Fish> {
    val locRods = loadLocationRods(ctx)
    val rods = loadRods(ctx, lang)
    val fishRods = loadFishRods(ctx)
    val arr = JSONArray(readAsset(ctx, "fish.json"))
    val zh = lang == LANG_ZH
    val rows = List(arr.length()) { i ->
        val o: JSONObject = arr.getJSONObject(i)
        val id = o.getString("id")
        val pinyin = o.optString("pinyin", "")
        val nameObj = o.getJSONObject("name")
        val localizedName = nameObj.localized(lang)
        val name = if (zh) localizedName else titleCaseEnglishName(localizedName)
        val pr = o.getJSONObject("sell_price_treats")
        // Per-quality aliases only exist in the Chinese data; the English site does not show them.
        val rn = if (zh) o.optJSONObject("rarity_names_zh") else null
        val rd = if (zh) o.optJSONObject("rarity_descriptions_zh") else null
        val locations = o.getJSONArray("locations").strings()
        val kinds = locations.flatMap { locRods[it].orEmpty() }.toSet()
        val initial = if (zh) {
            pinyin.firstOrNull()?.uppercaseChar() ?: '#'
        } else {
            name.firstOrNull()?.takeIf { it.isLetter() }?.uppercaseChar() ?: '#'
        }
        val sortKey = if (zh) pinyin.replace(" ", "") else name.lowercase()
        sortKey to Fish(
            id = id,
            name = name,
            pinyin = pinyin,
            initial = initial,
            description = o.getJSONObject("description").localized(lang),
            rods = o.getJSONArray("rods").strings(),
            gear = if (o.isNull("gear")) null else o.getString("gear"),
            fight = o.getInt("fight"),
            locations = locations,
            times = o.getJSONArray("times").strings(),
            weather = o.getJSONArray("weather").strings(),
            seasons = o.getJSONArray("seasons").strings(),
            prices = QUALITY_IDS.map { pr.getInt(it) },
            rarityNames = rn?.let { r -> QUALITY_IDS.map { r.getString(it) } },
            rodKinds = kinds,
            usableRods = (fishRods[id] ?: emptyList()).mapNotNull { rods[it] }.filter { it.kind == "simple" || it.kind in kinds },
            rarityDescs = rd?.let { r -> QUALITY_IDS.map { r.optString(it, "") } },
            isNew = o.optBoolean("is_new", false),
            // Names in every language stay searchable, whichever language is shown.
            searchTerms = searchTermsOf(
                listOf(name, nameObj.optString("zh-CN"), nameObj.optString("en")),
                pinyin,
            ),
        )
    }
    return rows.sortedWith(compareBy({ it.first }, { it.second.id })).map { it.second }
}

fun key(fishId: String, q: Int) = "$fishId:$q"

/** Progress and follow list, stored locally. Progress keys look like "shimmerfin:3" (4th quality collected); the follow list holds fish ids. */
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
// The grid shows ~76 cards. Looking progress up by building "id:q" strings on every recomposition is
// wasteful, and handing every card the whole `done` set makes all of them recompose when any one
// changes. Instead the set is folded once into fishId -> 5-bit mask, and each card receives only its Int.

const val FULL_MASK = 0b11111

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
