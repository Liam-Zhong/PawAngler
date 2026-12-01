# PawAngler: 爪爪钓客

An unofficial fishing collection guide for *Party Animals* (《猛兽派对》), built with Kotlin and Jetpack Compose.
Look up fish, track every quality of every fish, filter by season / time / weather / spot, follow favorites, see your
progress, and back it up locally. **Available in English and 简体中文.**

## Build

```
./gradlew testDebugUnitTest          # unit tests (search, sorting, filters, stats, backup, string parity, data validation)
./gradlew assembleDebug
```

Requires JDK 17, Gradle 8.13, AGP 8.13.2, Kotlin 2.3.0 (see `build.gradle.kts`).

## Fish card and filter page

- **Fish card** (detail sheet / tablet pane): a framed hero panel with the five-quality tracker (thick quality-colored rings, a
  check badge when collected, equal-width slots), then full-width **Active time / Active spot / Active weather / Rod & gear**
  rows made of icon + text chips, then the flavor text clamped to 3 lines with an inline *More*.
- **Filter page**: equal-width icon tiles (4 / 3 / 4 columns for season / time / weather, 4 for spots, 2 for gear), a check badge on
  selected tiles, the live result count as a pill, and icons in the floating filter menu and the active-filter chips.
- **Icons**: 27 monochrome single-path vector drawables (`res/drawable/ic_<category>_<id>.xml`, tinted by the theme), read locally from the app's own
  resources. The original SVG files are kept verbatim in `design/icons/` (source art, not packaged; see its README for the file-to-icon table).
  `ConditionIcons.kt` maps data ids to the drawables; `ConditionIconsTest` fails if a location / season / time / weather / gear in the data has
  no icon, and `DesignIconsTest` keeps `design/icons/` and the drawables in sync.
- **Offline**: the app and the repo download nothing. Fish pictures are bundled in `assets/fish_images`, icons are bundled drawables, and the data is in `data/`.

## Live filter, stats and look

- **Live filter** (Settings → Behavior): locks the Time filter to the game's current phase and starts with *Incomplete* selected. The in-game day
  lasts one real-world hour and cycles through six 10-minute phases: after midnight, dawn, morning, afternoon, dusk, night (minutes 00-09, 10-19, ...,
  50-59 of the device's clock; the alignment is the one assumption, see `LiveFilter.kt`). While it is on, the Time tiles are locked and the Time
  chip is shown with a lock; the phase is re-read every whole minute while the app is visible. Turning it off restores the previous filters.
- **Active filter chips** (top of the list) are ordered: gear, rod, location, weather, time, season, status.
- **Stats sheet** (tap the title): counted in qualities, not species. Only percentages are shown; tap one for a small tip with the exact numbers.
- **Colors**: warm caramel-amber primary on the cream background, teal reserved for "live" things, no pure-white blocks (attribute chips and the
  fish picture frame use the same warm tones as the grid cards). *Clear collection* is an outlined error-colored button, not a filled one.
- **Design rules** (Material 3, not Expressive). *Roles*: primary container = "on" (collected card, selected filter tile, closed filter button),
  tertiary = live only, secondary container = static info chips, error = destructive only. *Shapes*: only the five theme shapes (4 / 8 / 12 / 16 / 28 dp),
  no per-screen radii. *Containers*: tonal fills, no extra hairlines. *Disabled*: `DISABLED_ALPHA` (38%) everywhere. *Scrim*: the M3 default (32%).
- **Accessibility**: all hand-picked colors live in `Colors.kt` and `ThemeContrastTest` checks them (4.5:1 text, 3:1 icons / dots / rings, light and dark).
  The five quality colors are a separate light / dark palette (`QualityPalette`) because one set cannot reach 3:1 on both. Status never relies on color
  alone (collected = check mark + ring weight, followed = filled vs outlined star, selected tile = check badge). Touch targets are at least 48 dp,
  and the About page uses real icons instead of text glyphs.
- **Assets** (fish data, pictures, icons) come from the game *Party Animals*; About links to its Steam page. There is no web "source page" link any more.

## Project layout

```
MainActivity (AppCompatActivity)  → PawAnglerTheme → CodexApp
CodexApp
├── CodexContent / FishCard   list, search, quick-scroll index
├── FilterFabMenu / FacetSheet filters (icon tiles)
├── FishSheet / DetailPane    fish card (phone sheet / tablet pane)
├── StatsSheet · ShareDialog · Reset / Restore dialogs
└── SettingsHost              Settings pages + licenses (overlay)
CodexViewModel → Data (fish.json, language-aware) · ProgressStore · SettingsStore · Backup
```

## Disclaimer

PawAngler is a fan-made helper for reference and personal collection logs. Data may be incomplete, wrong or out of date;  Fish data, pictures and icons come from the game *Party Animals* (https://store.steampowered.com/app/1260320/Party_Animals/). *Party Animals* and its names, characters, art and other assets belong to their owners.

