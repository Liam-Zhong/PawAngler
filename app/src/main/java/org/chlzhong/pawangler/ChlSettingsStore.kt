package org.chlzhong.pawangler

import android.content.Context
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark);

    /** The matching AppCompat night mode, so the window background (before Compose draws) follows the in-app choice. */
    val nightMode: Int
        get() = when (this) {
            SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            DARK -> AppCompatDelegate.MODE_NIGHT_YES
        }
}

/** List sorting: alphabetical (default) / fight difficulty / in-game order (the two tabs of the game's collection book, 3 per row). */
enum class SortMode(@StringRes val labelRes: Int) {
    ALPHABET(R.string.sort_alphabet),
    FIGHT(R.string.sort_fight),
    GAME(R.string.sort_game),
}

/** Card size: compact (default) / standard / large. */
val CARD_SIZE_LABEL_RES = listOf(R.string.card_compact, R.string.card_standard, R.string.card_large)
val CARD_MIN_DP = listOf(88, 112, 140)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    /** True-black backgrounds in dark mode. */
    val pureBlack: Boolean = false,
    val cardSize: Int = 0,
    val lastBackupAt: Long = 0L,
    val sortMode: SortMode = SortMode.ALPHABET,
    /** Sort by fight difficulty from hardest to easiest. */
    val fightDescending: Boolean = false,
    val showQualityDots: Boolean = true,
    /** Show fish in gray until all five qualities are collected. */
    val grayscaleUncollected: Boolean = true,
    val haptics: Boolean = true,
    val alphabetIndex: Boolean = true,
    val startInSearch: Boolean = false,
    /** Lock the Time filter to the current in-game phase and start with "Incomplete" selected. */
    val liveFilter: Boolean = false,
    /**
     * Seasons the user picked in Settings (empty = none). With the live filter on they are locked into the Season filter next to
     * the live Time phase; with it off they are only remembered.
     */
    val liveSeasons: Set<String> = emptySet(),
)

class SettingsStore(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val modes = ThemeMode.values()
        val idx = prefs.getInt("theme_mode", 0)
        return AppSettings(
            themeMode = if (idx in modes.indices) modes[idx] else ThemeMode.SYSTEM,
            dynamicColor = prefs.getBoolean("dynamic_color", false),
            pureBlack = prefs.getBoolean("pure_black", false),
            cardSize = prefs.getInt("card_size", 0).coerceIn(0, CARD_MIN_DP.size - 1),
            lastBackupAt = prefs.getLong("last_backup_at", 0L),
            fightDescending = prefs.getBoolean("fight_desc", false),
            sortMode = SortMode.values().getOrElse(prefs.getInt("sort_mode", 0)) { SortMode.ALPHABET },
            showQualityDots = prefs.getBoolean("show_dots", true),
            grayscaleUncollected = prefs.getBoolean("grayscale", true),
            haptics = prefs.getBoolean("haptics", true),
            alphabetIndex = prefs.getBoolean("alphabet_index", true),
            startInSearch = prefs.getBoolean("start_in_search", false),
            liveFilter = prefs.getBoolean("live_filter", false),
            liveSeasons = parseSeasons(prefs.getString("live_seasons", null)),
        )
    }

    fun save(s: AppSettings) {
        prefs.edit()
            .putInt("theme_mode", s.themeMode.ordinal)
            .putBoolean("dynamic_color", s.dynamicColor)
            .putBoolean("pure_black", s.pureBlack)
            .putInt("card_size", s.cardSize)
            .putLong("last_backup_at", s.lastBackupAt)
            .putInt("sort_mode", s.sortMode.ordinal)
            .putBoolean("fight_desc", s.fightDescending)
            .putBoolean("show_dots", s.showQualityDots)
            .putBoolean("grayscale", s.grayscaleUncollected)
            .putBoolean("haptics", s.haptics)
            .putBoolean("alphabet_index", s.alphabetIndex)
            .putBoolean("start_in_search", s.startInSearch)
            .putBoolean("live_filter", s.liveFilter)
            .putString("live_seasons", encodeSeasons(s.liveSeasons))
            .apply()
    }
}

/** Seasons are stored as a comma-separated list; unknown ids (from a damaged or future file) are dropped. */
fun parseSeasons(raw: String?): Set<String> =
    raw.orEmpty().split(',').map { it.trim() }.filter { it in SEASON_ORDER }.toSet()

fun encodeSeasons(seasons: Set<String>): String = SEASON_ORDER.filter { it in seasons }.joinToString(",")
