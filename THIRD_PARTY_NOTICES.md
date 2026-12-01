# Third-party notices

## Libraries shipped in the app (also listed in Settings → About → Open-source licenses)

| Library | Artifact | Version | License |
|---|---|---|---|
| Jetpack Compose (UI, Foundation, Material 3, Material Icons Core) | `androidx.compose:compose-bom` | 2025.08.00 | Apache-2.0 |
| AndroidX Activity Compose | `androidx.activity:activity-compose` | 1.13.0 | Apache-2.0 |
| AndroidX AppCompat | `androidx.appcompat:appcompat` | 1.7.0 | Apache-2.0 |
| AndroidX Core KTX | `androidx.core:core-ktx` | 1.16.0 | Apache-2.0 |
| AndroidX Lifecycle (ViewModel / runtime for Compose) | `androidx.lifecycle:lifecycle-*-compose` | 2.9.0 | Apache-2.0 |
| Kotlin Coroutines for Android | `org.jetbrains.kotlinx:kotlinx-coroutines-android` | 1.10.2 | Apache-2.0 |
| Kotlin Standard Library | `org.jetbrains.kotlin:kotlin-stdlib` | 2.3.0 | Apache-2.0 |
| Coil | `io.coil-kt:coil-compose` | 2.7.0 | Apache-2.0 |

Transitive dependencies of these libraries are covered by their own licenses (the AndroidX / Kotlin / Coil families are Apache-2.0).
Keep this table, `Libraries.kt` and `app/build.gradle.kts` in sync.

## Build-only and test-only tools (not shipped in the APK)

Android Gradle Plugin 8.13.2 (Apache-2.0) · Kotlin Gradle / Compose compiler plugins 2.3.0 (Apache-2.0) ·
JUnit 4.13.2 (EPL-1.0) · org.json 20240303 (JSON License) — tests only.

## Design reference (no code used)

The Settings screen layout was inspired by [Aegis Authenticator](https://github.com/beemdevelopment/Aegis) (GPL-3.0).
No Aegis source code, strings, layouts or icons were copied. If you ever copy code or resources from Aegis, this project
must be released under GPL-3.0 as well.

## Condition icons

The 27 location / time / weather / gear icons and the 4 season icons were supplied by the project owner as SVG files, which are kept verbatim in
`design/icons/`, and converted to Android vector drawables (`app/src/main/res/drawable/ic_*.xml`). The game-style icons come from the game *Party Animals*. **To verify:** the four season icons (leaf, snowflake, seedling, sun) carry Font Awesome
class names in their SVG source. If they come from Font Awesome Free, the icons are licensed CC BY 4.0 and need attribution
(https://fontawesome.com/license/free); if from Font Awesome Pro, check that your license covers redistribution inside an app. Update this section accordingly.

## Content

Fish data, pictures and icons come from the game *Party Animals* ([Steam](https://store.steampowered.com/app/1260320/Party_Animals/)).
*Party Animals* and its names, characters and art belong to their owners.
The store feature graphic was typeset with Noto Sans CJK (SIL Open Font License 1.1).
