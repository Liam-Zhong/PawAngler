package org.chlzhong.pawangler

import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Validates the fish data in data/ (also the only data source packaged into the app). Unit tests run in app/, hence ../data. */
class DataValidationTest {
    private fun read(name: String) = File("../data/$name").readText(Charsets.UTF_8)

    private fun idSet(array: JSONArray): Set<String> =
        (0 until array.length()).map { array.getJSONObject(it).getString("id") }.toSet()

    private fun strings(a: JSONArray): List<String> = (0 until a.length()).map { a.getString(it) }

    @Test fun gameOrder_coversEveryFishExactlyOnce() {
        val fishIds = JSONArray(read("fish.json")).let { idSet(it) }
        val tabs = JSONObject(read("game_order.json")).getJSONArray("tabs")
        val all = (0 until tabs.length()).flatMap { strings(tabs.getJSONObject(it).getJSONArray("fish")) }
        assertEquals("each fish may appear only once in the in-game order", all.size, all.toSet().size)
        assertEquals("the in-game order must cover every fish", fishIds, all.toSet())
    }

    @Test fun rods_andFishRods_areConsistent() {
        val rodIds = idSet(JSONArray(read("rods.json")))
        val fishIds = idSet(JSONArray(read("fish.json")))
        val fr = JSONObject(read("fish_rods.json")).getJSONObject("rods")
        for (k in fr.keys()) {
            assertTrue("$k is not a known fish", k in fishIds)
            assertTrue("rod ids of $k are not in rods.json", rodIds.containsAll(strings(fr.getJSONArray(k))))
        }
    }

    @Test fun everyLocation_hasARodKind() {
        val locs = JSONArray(read("locations.json"))
        val rods = idSet(JSONObject(read("equipment.json")).getJSONArray("rod_types"))
        for (i in 0 until locs.length()) {
            val l = locs.getJSONObject(i)
            val kinds = strings(l.getJSONArray("rods"))
            assertTrue("${l.getString("id")} has no rod type", kinds.isNotEmpty())
            assertTrue("${l.getString("id")} has a rod type outside the vocabulary", rods.containsAll(kinds))
        }
    }

    @Test fun fishRecords_areWellFormed() {
        val fish = JSONArray(read("fish.json"))
        val ids = idSet(fish)
        assertEquals("fish ids must be unique", fish.length(), ids.size)

        val locations = idSet(JSONArray(read("locations.json")))
        val times = idSet(JSONArray(read("times.json")))
        val weather = idSet(JSONArray(read("weather.json")))
        val seasons = idSet(JSONArray(read("seasons.json")))
        val rods = idSet(JSONObject(read("equipment.json")).getJSONArray("rod_types"))

        for (i in 0 until fish.length()) {
            val f = fish.getJSONObject(i)
            val id = f.getString("id")
            assertTrue("$id has no pinyin", f.optString("pinyin").isNotBlank())
            assertTrue("$id has a location outside the vocabulary", locations.containsAll(strings(f.getJSONArray("locations"))))
            assertTrue("$id has a time outside the vocabulary", times.containsAll(strings(f.getJSONArray("times"))))
            assertTrue("$id has a weather outside the vocabulary", weather.containsAll(strings(f.getJSONArray("weather"))))
            assertTrue("$id has a season outside the vocabulary", seasons.containsAll(strings(f.getJSONArray("seasons"))))
            assertTrue("$id has a rod type outside the vocabulary", rods.containsAll(strings(f.getJSONArray("rods"))))
            assertTrue("$id needs at least one location", f.getJSONArray("locations").length() > 0)
            val prices = f.getJSONObject("sell_price_treats")
            for (q in QUALITY_IDS) assertTrue("$id has no $q price", prices.has(q))
        }
    }

    @Test fun everyFish_hasEnglishAndChineseText() {
        val fish = JSONArray(read("fish.json"))
        for (i in 0 until fish.length()) {
            val f = fish.getJSONObject(i)
            val id = f.getString("id")
            for (lang in listOf("zh-CN", "en")) {
                assertTrue("$id has no $lang name", f.getJSONObject("name").optString(lang).isNotBlank())
                assertTrue("$id has no $lang description", f.getJSONObject("description").optString(lang).isNotBlank())
            }
            assertTrue("$id has no description source", f.optString("description_en_source") in setOf("site", "translation"))
            assertTrue("$id must not carry a web link", !f.has("detail_url") && !f.has("detail_url_en"))
        }
    }

    @Test fun everyRod_hasAnEnglishName() {
        val rods = JSONArray(read("rods.json"))
        for (i in 0 until rods.length()) {
            val r = rods.getJSONObject(i)
            assertTrue("${r.getString("id")} has no English name", r.optString("name_en").isNotBlank())
        }
    }
}
