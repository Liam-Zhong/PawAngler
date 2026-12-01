package org.chlzhong.pawangler

/** An open-source library shipped inside the app (shown in Settings > About > Open-source licenses). */
data class OpenSourceLib(
    val name: String,
    val artifact: String,
    val version: String,
    val license: String,
    val url: String,
)

/**
 * Keep in sync with app/build.gradle.kts. Test-only and build-only tools (JUnit, org.json, AGP, Kotlin compiler)
 * are not shipped in the APK and are listed in THIRD_PARTY_NOTICES.md instead.
 */
val OPEN_SOURCE_LIBS = listOf(
    OpenSourceLib("Jetpack Compose (UI, Foundation, Material 3, Material Icons Core)", "androidx.compose:compose-bom", "2025.08.00", "Apache-2.0", "https://developer.android.com/jetpack/compose"),
    OpenSourceLib("AndroidX Activity Compose", "androidx.activity:activity-compose", "1.13.0", "Apache-2.0", "https://developer.android.com/jetpack/androidx/releases/activity"),
    OpenSourceLib("AndroidX AppCompat", "androidx.appcompat:appcompat", "1.7.0", "Apache-2.0", "https://developer.android.com/jetpack/androidx/releases/appcompat"),
    OpenSourceLib("AndroidX Core KTX", "androidx.core:core-ktx", "1.16.0", "Apache-2.0", "https://developer.android.com/jetpack/androidx/releases/core"),
    OpenSourceLib("AndroidX Lifecycle (ViewModel & runtime for Compose)", "androidx.lifecycle:lifecycle-*-compose", "2.9.0", "Apache-2.0", "https://developer.android.com/jetpack/androidx/releases/lifecycle"),
    OpenSourceLib("Kotlin Coroutines for Android", "org.jetbrains.kotlinx:kotlinx-coroutines-android", "1.10.2", "Apache-2.0", "https://github.com/Kotlin/kotlinx.coroutines"),
    OpenSourceLib("Kotlin Standard Library", "org.jetbrains.kotlin:kotlin-stdlib", "2.3.0", "Apache-2.0", "https://kotlinlang.org"),
    OpenSourceLib("Coil (image loading)", "io.coil-kt:coil-compose", "2.7.0", "Apache-2.0", "https://coil-kt.github.io/coil/"),
)
