package org.chlzhong.pawangler

import java.io.File
import org.json.JSONArray
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every condition that can appear on a fish or in a filter must have a vector icon. Unit tests run in app/. */
class ConditionIconsTest {
    private val vocab = mapOf(
        CAT_LOCATION to LOC_ORDER, CAT_SEASON to SEASON_ORDER, CAT_TIME to TIME_ORDER,
        CAT_WEATHER to WEATHER_ORDER, CAT_GEAR to GEAR_ORDER,
    )

    @Test fun everyVocabularyIdHasAnIcon() {
        for ((cat, ids) in vocab) for (id in ids) assertNotNull("no icon for $cat/$id", conditionIcon(cat, id))
    }

    @Test fun unknownIdsHaveNoIcon() {
        assertTrue(conditionIcon(CAT_WEATHER, "tornado") == null)
        assertTrue(conditionIcon("nonsense", "sunny") == null)
    }

    @Test fun everyConditionUsedByTheFishDataHasAnIcon() {
        val fish = JSONArray(File("../data/fish.json").readText(Charsets.UTF_8))
        val fields = mapOf("locations" to CAT_LOCATION, "seasons" to CAT_SEASON, "times" to CAT_TIME, "weather" to CAT_WEATHER)
        for (i in 0 until fish.length()) {
            val f = fish.getJSONObject(i)
            for ((field, cat) in fields) {
                val arr = f.getJSONArray(field)
                for (j in 0 until arr.length()) assertNotNull("${f.getString("id")}: no icon for $cat/${arr.getString(j)}", conditionIcon(cat, arr.getString(j)))
            }
            if (!f.isNull("gear")) assertNotNull(conditionIcon(CAT_GEAR, f.getString("gear")))
        }
    }

    @Test fun everyIconIsAWellFormedSinglePathVector() {
        val dir = File("src/main/res/drawable")
        val files = dir.listFiles { f -> Regex("ic_(loc|season|time|weather|gear)_.*\\.xml").matches(f.name) }!!
        assertTrue("expected 27 condition icons, found ${files.size}", files.size == 27)
        for (f in files) {
            val text = f.readText(Charsets.UTF_8)
            assertTrue("${f.name}: one path", Regex("<path").findAll(text).count() == 1)
            assertTrue("${f.name}: square viewport", Regex("viewportWidth=\"([\\d.]+)\"").find(text)!!.groupValues[1] ==
                Regex("viewportHeight=\"([\\d.]+)\"").find(text)!!.groupValues[1])
        }
    }
}
