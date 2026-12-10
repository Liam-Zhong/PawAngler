# Source icons (kept locally, verbatim)

These are the SVG files exactly as they were supplied for the project (the game-style condition icons from the game *Party Animals*, plus four season glyphs). They are **source art only**: they are not packaged into the APK
and nothing downloads them. The app uses the Android vector drawables made from them, which live in
`app/src/main/res/drawable/ic_<category>_<id>.xml`, so every icon is read locally from the app's own resources.

| Source file | Data id | Drawable |
|---|---|---|
| `Location/Boulder.svg` | location `boulder` | `ic_loc_boulder` |
| `Location/Dock.svg` | location `dock` | `ic_loc_dock` |
| `Location/Ice Hole.svg` | location `ice_hole` | `ic_loc_ice_hole` |
| `Location/Mid Stream.svg` | location `midstream` | `ic_loc_midstream` |
| `Location/Pond.svg` | location `pond` | `ic_loc_pond` |
| `Location/River Bend.svg` | location `river_bend` | `ic_loc_river_bend` |
| `Location/Riverside.svg` | location `riverside` | `ic_loc_riverside` |
| `Location/Wreckage.svg` | location `wreckage` | `ic_loc_wreckage` |
| `Seasons/Spring.svg` | season `spring` | `ic_season_spring` |
| `Seasons/Summer.svg` | season `summer` | `ic_season_summer` |
| `Seasons/Autumn.svg` | season `autumn` | `ic_season_autumn` |
| `Seasons/Snow.svg` | season `winter` | `ic_season_winter` |
| `Time/After Midnight.svg` | time `after_midnight` | `ic_time_after_midnight` |
| `Time/Dawn.svg` | time `dawn` | `ic_time_dawn` |
| `Time/Moring.svg` (sic) | time `morning` | `ic_time_morning` |
| `Time/Afternoon.svg` | time `afternoon` | `ic_time_afternoon` |
| `Time/Dusk.svg` | time `dusk` | `ic_time_dusk` |
| `Time/Night.svg` | time `night` | `ic_time_night` |
| `Weather/Sunny.svg` | weather `sunny` | `ic_weather_sunny` |
| `Weather/Foggy.svg` | weather `foggy` | `ic_weather_foggy` |
| `Weather/Light Rain.svg` | weather `light_rain` | `ic_weather_light_rain` |
| `Weather/Heavy Rain.svg` | weather `heavy_rain` | `ic_weather_heavy_rain` |
| `Weather/Light Snow.svg` | weather `light_snow` | `ic_weather_light_snow` |
| `Weather/Heavy Snow.svg` | weather `heavy_snow` | `ic_weather_heavy_snow` |
| `Weather/Meteor Shower.svg` | weather `meteor_shower` | `ic_weather_meteor_shower` |
| `light.svg` | gear `light` | `ic_gear_light` |
| `heavy.svg` | gear `heavy` | `ic_gear_heavy` |
| `icon_001.svg` | (not used: the site's fish logo) | none |

Notes: `Ice Hole.svg` and `Pond.svg` are the same drawing in the supplied files. The drawables are normalized to a padded square
viewport so no icon is clipped and all have the same optical size.

## Changing or adding an icon (no scripts, no network)

1. Put the new SVG here (keep the original next to it).
2. In Android Studio: right-click `res/drawable` -> New -> Vector Asset -> *Local file (SVG, PSD)* and choose the file. Name it
   `ic_<category>_<id>`, size 24dp, and keep the fill color black (the UI tints it).
3. Add the id to `ChlConditionIcons.kt` and a row to this table (and to `ChlConditionIconsTest`), which fails if any
   location / season / time / weather / gear in the data has no icon or an icon has no source SVG.
