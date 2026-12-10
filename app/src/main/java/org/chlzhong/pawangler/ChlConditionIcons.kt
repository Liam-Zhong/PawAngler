package org.chlzhong.pawangler

import androidx.annotation.DrawableRes

/** Icon categories; they match the data vocabularies (LOC_ORDER, SEASON_ORDER, ...). */
const val CAT_LOCATION = "location"
const val CAT_SEASON = "season"
const val CAT_TIME = "time"
const val CAT_WEATHER = "weather"
const val CAT_GEAR = "gear"

private val LOCATION_ICONS = mapOf(
    "boulder" to R.drawable.ic_loc_boulder, "dock" to R.drawable.ic_loc_dock, "ice_hole" to R.drawable.ic_loc_ice_hole,
    "midstream" to R.drawable.ic_loc_midstream, "pond" to R.drawable.ic_loc_pond, "river_bend" to R.drawable.ic_loc_river_bend,
    "riverside" to R.drawable.ic_loc_riverside, "wreckage" to R.drawable.ic_loc_wreckage,
)
private val SEASON_ICONS = mapOf(
    "spring" to R.drawable.ic_season_spring, "summer" to R.drawable.ic_season_summer,
    "autumn" to R.drawable.ic_season_autumn, "winter" to R.drawable.ic_season_winter,
)
private val TIME_ICONS = mapOf(
    "after_midnight" to R.drawable.ic_time_after_midnight, "dawn" to R.drawable.ic_time_dawn, "morning" to R.drawable.ic_time_morning,
    "afternoon" to R.drawable.ic_time_afternoon, "dusk" to R.drawable.ic_time_dusk, "night" to R.drawable.ic_time_night,
)
private val WEATHER_ICONS = mapOf(
    "sunny" to R.drawable.ic_weather_sunny, "foggy" to R.drawable.ic_weather_foggy, "light_rain" to R.drawable.ic_weather_light_rain,
    "heavy_rain" to R.drawable.ic_weather_heavy_rain, "light_snow" to R.drawable.ic_weather_light_snow,
    "heavy_snow" to R.drawable.ic_weather_heavy_snow, "meteor_shower" to R.drawable.ic_weather_meteor_shower,
)
private val GEAR_ICONS = mapOf("light" to R.drawable.ic_gear_light, "heavy" to R.drawable.ic_gear_heavy)

/**
 * The monochrome vector icon (tinted by the UI) for a data id, or null when there is none. The icons are the game's
 * condition icons plus four season glyphs, all single-path vectors in res/drawable/ic_<category>_<id>.xml.
 */
@DrawableRes
fun conditionIcon(category: String, id: String): Int? = when (category) {
    CAT_LOCATION -> LOCATION_ICONS[id]
    CAT_SEASON -> SEASON_ICONS[id]
    CAT_TIME -> TIME_ICONS[id]
    CAT_WEATHER -> WEATHER_ICONS[id]
    CAT_GEAR -> GEAR_ICONS[id]
    else -> null
}
