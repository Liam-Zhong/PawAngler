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

