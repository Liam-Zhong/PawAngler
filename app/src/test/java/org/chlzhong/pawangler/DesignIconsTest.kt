package org.chlzhong.pawangler

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The original icon SVGs are kept in design/icons/ and the app uses the vector drawables made from them. Unit tests run in app/,
 * hence the ../ paths. Keep the table in sync with design/icons/README.md.
 */
class DesignIconsTest {
    private val sourceToDrawable = mapOf(
        "Location/Boulder.svg" to "ic_loc_boulder", "Location/Dock.svg" to "ic_loc_dock", "Location/Ice Hole.svg" to "ic_loc_ice_hole",
        "Location/Mid Stream.svg" to "ic_loc_midstream", "Location/Pond.svg" to "ic_loc_pond", "Location/River Bend.svg" to "ic_loc_river_bend",
        "Location/Riverside.svg" to "ic_loc_riverside", "Location/Wreckage.svg" to "ic_loc_wreckage",
        "Seasons/Spring.svg" to "ic_season_spring", "Seasons/Summer.svg" to "ic_season_summer",
        "Seasons/Autumn.svg" to "ic_season_autumn", "Seasons/Snow.svg" to "ic_season_winter",
        "Time/After Midnight.svg" to "ic_time_after_midnight", "Time/Dawn.svg" to "ic_time_dawn", "Time/Moring.svg" to "ic_time_morning",
        "Time/Afternoon.svg" to "ic_time_afternoon", "Time/Dusk.svg" to "ic_time_dusk", "Time/Night.svg" to "ic_time_night",
        "Weather/Sunny.svg" to "ic_weather_sunny", "Weather/Foggy.svg" to "ic_weather_foggy", "Weather/Light Rain.svg" to "ic_weather_light_rain",
        "Weather/Heavy Rain.svg" to "ic_weather_heavy_rain", "Weather/Light Snow.svg" to "ic_weather_light_snow",
        "Weather/Heavy Snow.svg" to "ic_weather_heavy_snow", "Weather/Meteor Shower.svg" to "ic_weather_meteor_shower",
        "light.svg" to "ic_gear_light", "heavy.svg" to "ic_gear_heavy",
    )

    @Test fun everySourceSvgIsSavedLocally() {
        for (src in sourceToDrawable.keys) {
            val f = File("../design/icons/$src")
            assertTrue("missing source icon design/icons/$src", f.isFile)
            val text = f.readText(Charsets.UTF_8)
            assertTrue("$src is not an SVG", text.contains("<svg") && text.contains("</svg>") && text.contains("<path"))
        }
    }

    @Test fun everySourceSvgHasItsDrawable() {
        for ((src, name) in sourceToDrawable) {
            assertTrue("$src has no drawable $name.xml", File("src/main/res/drawable/$name.xml").isFile)
        }
    }

    @Test fun noStraySvgsInTheSourceFolder() {
        val svgs = File("../design/icons").walkTopDown().filter { it.extension == "svg" }.map {
            it.relativeTo(File("../design/icons")).path.replace(File.separatorChar, '/')
        }.toSet()
        // icon_001.svg (the site's fish logo) is kept as source art but is not used by the app.
        assertTrue("unexpected SVGs: ${svgs - sourceToDrawable.keys - "icon_001.svg"}", (svgs - "icon_001.svg") == sourceToDrawable.keys)
    }

    // ---- the app is fully offline: everything it shows is a local file ----

    @Test fun appHasNoInternetPermission() {
        val manifest = File("src/main/AndroidManifest.xml").readText(Charsets.UTF_8)
        assertFalse(manifest.contains("android.permission.INTERNET"))
    }

    @Test fun appCodeContainsNoNetworkCalls() {
        val banned = listOf("HttpURLConnection", "openConnection(", "java.net.URL(", "okhttp", "HttpsURLConnection", "DownloadManager")
        File("src/main/java").walkTopDown().filter { it.extension == "kt" }.forEach { f ->
            val text = f.readText(Charsets.UTF_8)
            for (b in banned) assertFalse("${f.name} uses $b", text.contains(b))
        }
    }

    @Test fun imagesAreOnlyLoadedFromBundledAssets() {
        // Coil is given file:///android_asset/... models only; a remote model would need http(s) in a data-loading call.
        val data = File("src/main/java/org/chlzhong/pawangler/Data.kt").readText(Charsets.UTF_8)
        assertTrue(data.contains("file:///android_asset/fish_images/"))
        assertFalse(data.contains("\"http"))
    }

    @Test fun thereIsNoToolsFolder() {
        assertFalse(File("../tools").exists())
    }
}
