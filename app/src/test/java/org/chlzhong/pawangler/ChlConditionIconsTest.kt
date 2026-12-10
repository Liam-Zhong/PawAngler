package org.chlzhong.pawangler

import java.io.File
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every condition that can appear on a fish or in a filter has a vector icon made from a source SVG. Unit tests run in app/. */
class ChlConditionIconsTest {
    private val vocabulary = mapOf(
        CAT_LOCATION to LOC_ORDER, CAT_SEASON to SEASON_ORDER, CAT_TIME to TIME_ORDER,
        CAT_WEATHER to WEATHER_ORDER, CAT_GEAR to GEAR_ORDER,
    )

    /** design/icons source file of every drawable; keep in sync with design/icons/README.md. */
    private val sourceSvg = mapOf(
        "ic_loc_boulder" to "Location/Boulder.svg", "ic_loc_dock" to "Location/Dock.svg", "ic_loc_ice_hole" to "Location/Ice Hole.svg",
        "ic_loc_midstream" to "Location/Mid Stream.svg", "ic_loc_pond" to "Location/Pond.svg", "ic_loc_river_bend" to "Location/River Bend.svg",
        "ic_loc_riverside" to "Location/Riverside.svg", "ic_loc_wreckage" to "Location/Wreckage.svg",
        "ic_season_spring" to "Seasons/Spring.svg", "ic_season_summer" to "Seasons/Summer.svg",
        "ic_season_autumn" to "Seasons/Autumn.svg", "ic_season_winter" to "Seasons/Snow.svg",
        "ic_time_after_midnight" to "Time/After Midnight.svg", "ic_time_dawn" to "Time/Dawn.svg", "ic_time_morning" to "Time/Moring.svg",
        "ic_time_afternoon" to "Time/Afternoon.svg", "ic_time_dusk" to "Time/Dusk.svg", "ic_time_night" to "Time/Night.svg",
        "ic_weather_sunny" to "Weather/Sunny.svg", "ic_weather_foggy" to "Weather/Foggy.svg", "ic_weather_light_rain" to "Weather/Light Rain.svg",
        "ic_weather_heavy_rain" to "Weather/Heavy Rain.svg", "ic_weather_light_snow" to "Weather/Light Snow.svg",
        "ic_weather_heavy_snow" to "Weather/Heavy Snow.svg", "ic_weather_meteor_shower" to "Weather/Meteor Shower.svg",
        "ic_gear_light" to "light.svg", "ic_gear_heavy" to "heavy.svg",
    )

    private val iconFiles = File("src/main/res/drawable")
        .listFiles { f -> Regex("ic_(loc|season|time|weather|gear)_.*\\.xml").matches(f.name) }!!.toList()

    @Test fun `every vocabulary id has an icon`() {
        for ((cat, ids) in vocabulary) for (id in ids) assertNotNull("no icon for $cat $id", conditionIcon(cat, id))
    }

    @Test fun `unknown ids and categories have no icon`() {
        assertNull(conditionIcon(CAT_WEATHER, "tornado"))
        assertNull(conditionIcon("nonsense", "sunny"))
    }

    @Test fun `every condition used by the fish data has an icon`() {
        val fish = JSONArray(File("../data/fish.json").readText(Charsets.UTF_8))
        val fields = mapOf("locations" to CAT_LOCATION, "seasons" to CAT_SEASON, "times" to CAT_TIME, "weather" to CAT_WEATHER)
        for (i in 0 until fish.length()) {
            val f = fish.getJSONObject(i)
            for ((field, cat) in fields) {
                val arr = f.getJSONArray(field)
                for (j in 0 until arr.length()) {
                    assertNotNull("${f.getString("id")}: no icon for $cat ${arr.getString(j)}", conditionIcon(cat, arr.getString(j)))
                }
            }
            if (!f.isNull("gear")) assertNotNull(conditionIcon(CAT_GEAR, f.getString("gear")))
        }
    }

    @Test fun `there is exactly one drawable per vocabulary id`() {
        assertEquals(vocabulary.values.sumOf { it.size }, iconFiles.size)
    }

    @Test fun `every icon is a single path vector with a square viewport`() {
        for (f in iconFiles) {
            val text = f.readText(Charsets.UTF_8)
            assertEquals("${f.name}: one path", 1, Regex("<path").findAll(text).count())
            fun viewport(axis: String) = Regex("viewport$axis=\"([\\d.]+)\"").find(text)!!.groupValues[1]
            assertEquals("${f.name}: square viewport", viewport("Width"), viewport("Height"))
        }
    }

    @Test fun `every icon keeps its source SVG in design icons`() {
        assertEquals(iconFiles.map { it.nameWithoutExtension }.toSet(), sourceSvg.keys)
        for ((drawable, src) in sourceSvg) {
            val f = File("../design/icons/$src")
            assertTrue("$drawable: missing source design/icons/$src", f.isFile && f.readText(Charsets.UTF_8).contains("<svg"))
        }
    }
}
