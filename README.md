# PawAngler: 爪爪钓客

An unofficial fishing collection guide for *Party Animals* (《猛兽派对》), built with Kotlin and Jetpack Compose.
Look up fish, track every quality of every fish, filter by season / time / weather / spot, follow favorites, see your
progress, and back it up locally. **Available in English and 简体中文.**

## Build

The app is built, tested and released by GitHub Actions (`.github/workflows/android-release.yml`): every push to `main`
runs the unit tests and builds a signed release APK (kept as a workflow artifact); pushing a `v*` tag also publishes it as a
GitHub Release. Signing uses the repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.

Toolchain: JDK 17, Gradle 8.13, AGP 8.13.2, Kotlin 2.3.0 (see `build.gradle.kts`).

## Project layout

Every Kotlin file starts with `Chl`; its name says what it holds.

```
ChlMainActivity → PawAnglerTheme (ChlTheme, ChlPalette) → CollectionScreen
CollectionScreen          top bar (title opens stats, progress subtitle), search, detail sheet (phone) / pane (tablet)
├── ChlFishGrid           FishGrid: sections, FishCard, active-filter chips, letter index
├── ChlTopSheet           TopSheet: modal panel that grows out of and folds back into its trigger (stats, filters)
├── ChlFilterPanel        filter panel: status, category tabs, "Show N"
├── ChlFishDetail         FishDetail: quality tracker, conditions, lore
├── ChlStatsPanel · ChlShareCard · ChlDataDialogs
└── ChlSettingsScreen     settings pages + licenses (overlay)
CollectionViewModel → ChlFishData (data/*.json) · ChlProgress · ChlSettingsStore · ChlBackup
Logic (unit tested): ChlFilters · ChlLiveFilter · ChlSorting · ChlStats · ChlProgress · ChlBackup
```

Each `Chl<Name>Test` tests `Chl<Name>.kt`; `ChlDataFilesTest` checks `data/`, `ChlStringsTest` the translations and
`ChlOfflineTest` that the app never touches the network.

## Disclaimer

PawAngler is a fan-made helper for reference and personal collection logs. Data may be incomplete, wrong or out of date. Fish data, pictures and icons come from the game *Party Animals* (https://store.steampowered.com/app/1260320/Party_Animals/). *Party Animals* and its names, characters, art and other assets belong to their owners.
