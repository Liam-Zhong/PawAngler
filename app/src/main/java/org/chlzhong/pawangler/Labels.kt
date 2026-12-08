package org.chlzhong.pawangler

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

private val LOCATION_RES = mapOf(
    "boulder" to R.string.loc_boulder, "dock" to R.string.loc_dock, "ice_hole" to R.string.loc_ice_hole,
    "midstream" to R.string.loc_midstream, "pond" to R.string.loc_pond, "river_bend" to R.string.loc_river_bend,
    "riverside" to R.string.loc_riverside, "wreckage" to R.string.loc_wreckage,
)
private val SEASON_RES = mapOf(
    "spring" to R.string.season_spring, "summer" to R.string.season_summer,
    "autumn" to R.string.season_autumn, "winter" to R.string.season_winter,
)
private val WEATHER_RES = mapOf(
    "foggy" to R.string.weather_foggy, "heavy_rain" to R.string.weather_heavy_rain, "heavy_snow" to R.string.weather_heavy_snow,
    "light_rain" to R.string.weather_light_rain, "light_snow" to R.string.weather_light_snow,
    "meteor_shower" to R.string.weather_meteor_shower, "sunny" to R.string.weather_sunny,
)
private val TIME_RES = mapOf(
    "dawn" to R.string.time_dawn, "morning" to R.string.time_morning, "afternoon" to R.string.time_afternoon,
    "dusk" to R.string.time_dusk, "night" to R.string.time_night, "after_midnight" to R.string.time_after_midnight,
)
private val ROD_RES = mapOf("lure" to R.string.rod_lure, "pond" to R.string.rod_pond, "simple" to R.string.rod_simple)
private val GEAR_RES = mapOf("light" to R.string.gear_light, "heavy" to R.string.gear_heavy)
private val QUALITY_RES = listOf(
    R.string.quality_standard, R.string.quality_uncommon, R.string.quality_rare, R.string.quality_epic, R.string.quality_legendary,
)
private val STATUS_RES = listOf(R.string.status_all, R.string.status_complete, R.string.status_incomplete, R.string.status_starred)

/**
 * Turns data ids (locations, seasons, ...) into text in the current UI language.
 * A plain class (not composable functions) so it can be used from ordinary lambdas, e.g. when building chip labels.
 */
class Labels(private val ctx: Context) {
    private fun s(@StringRes r: Int) = ctx.getString(r)
    fun location(id: String) = LOCATION_RES[id]?.let { s(it) } ?: id
    fun season(id: String) = SEASON_RES[id]?.let { s(it) } ?: id
    fun weather(id: String) = WEATHER_RES[id]?.let { s(it) } ?: id
    fun time(id: String) = TIME_RES[id]?.let { s(it) } ?: id
    fun rod(id: String) = ROD_RES[id]?.let { s(it) } ?: id
    fun gear(id: String) = GEAR_RES[id]?.let { s(it) } ?: id
    fun quality(q: Int) = s(QUALITY_RES[q])
    fun status(i: Int) = s(STATUS_RES[i])
    fun list(ids: List<String>, one: (String) -> String) = ids.joinToString(s(R.string.list_sep)) { one(it) }
}

/** A [Labels] bound to the current configuration, so it refreshes when the language changes. */
@Composable
fun rememberLabels(): Labels {
    val ctx = LocalContext.current
    val config = LocalConfiguration.current
    return remember(ctx, config) { Labels(ctx) }
}

/** Content language (zh / en) matching the active UI language. */
@Composable
fun rememberContentLang(): String = appLangOf(LocalConfiguration.current.locales[0])
