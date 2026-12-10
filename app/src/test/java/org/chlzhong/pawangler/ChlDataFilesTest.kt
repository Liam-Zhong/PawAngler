package org.chlzhong.pawangler

import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Validates data/ (the only data source packaged into the app). Unit tests run in app/, hence ../data. */
class ChlDataFilesTest {
    private fun read(name: String) = File("../data/$name").readText(Charsets.UTF_8)

    private fun idSet(array: JSONArray): Set<String> = (0 until array.length()).map { array.getJSONObject(it).getString("id") }.toSet()

    private fun strings(a: JSONArray): List<String> = (0 until a.length()).map { a.getString(it) }

    private val fish = JSONArray(read("fish.json"))
    private val fishIds = idSet(fish)

    @Test fun `fish ids are unique`() = assertEquals(fish.length(), fishIds.size)

    @Test fun `the in-game order covers every fish exactly once`() {
        val tabs = JSONObject(read("game_order.json")).getJSONArray("tabs")
        val all = (0 until tabs.length()).flatMap { strings(tabs.getJSONObject(it).getJSONArray("fish")) }
        assertEquals("each fish may appear only once", all.size, all.toSet().size)
        assertEquals("every fish must appear", fishIds, all.toSet())
    }

    @Test fun `usable rods refer to known fish and rods`() {
        val rodIds = idSet(JSONArray(read("rods.json")))
        val fr = JSONObject(read("fish_rods.json")).getJSONObject("rods")
        for (k in fr.keys()) {
            assertTrue("$k is not a known fish", k in fishIds)
            assertTrue("rods of $k are not in rods.json", rodIds.containsAll(strings(fr.getJSONArray(k))))
        }
    }

    @Test fun `every rod has an English name`() {
        val rods = JSONArray(read("rods.json"))
        for (i in 0 until rods.length()) {
            val r = rods.getJSONObject(i)
            assertTrue("${r.getString("id")} has no English name", r.optString("name_en").isNotBlank())
        }
    }

    @Test fun `every location has a known rod type`() {
        val locs = JSONArray(read("locations.json"))
        val rodTypes = idSet(JSONObject(read("equipment.json")).getJSONArray("rod_types"))
        for (i in 0 until locs.length()) {
            val l = locs.getJSONObject(i)
            val kinds = strings(l.getJSONArray("rods"))
            assertTrue("${l.getString("id")} has no rod type", kinds.isNotEmpty())
            assertTrue("${l.getString("id")} has an unknown rod type", rodTypes.containsAll(kinds))
        }
    }

    @Test fun `fish conditions use the vocabularies and every quality has a price`() {
        val vocabularies = mapOf(
            "locations" to idSet(JSONArray(read("locations.json"))),
            "times" to idSet(JSONArray(read("times.json"))),
            "weather" to idSet(JSONArray(read("weather.json"))),
            "seasons" to idSet(JSONArray(read("seasons.json"))),
            "rods" to idSet(JSONObject(read("equipment.json")).getJSONArray("rod_types")),
        )
        for (i in 0 until fish.length()) {
            val f = fish.getJSONObject(i)
            val id = f.getString("id")
            assertTrue("$id has no pinyin", f.optString("pinyin").isNotBlank())
            assertTrue("$id needs at least one location", f.getJSONArray("locations").length() > 0)
            for ((field, known) in vocabularies) {
                assertTrue("$id has a $field value outside the vocabulary", known.containsAll(strings(f.getJSONArray(field))))
            }
            val prices = f.getJSONObject("sell_price_treats")
            for (q in QUALITY_IDS) assertTrue("$id has no $q price", prices.has(q))
        }
    }

    @Test fun `every fish has English and Chinese text and no web link`() {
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
}
