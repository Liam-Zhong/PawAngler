package org.chlzhong.pawangler

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * Per-app language. The single source of truth is AppCompat: on Android 13+ it forwards to the system's
 * per-app language setting (so Settings > Apps > PawAngler > Language stays in sync); on older versions it
 * stores the choice itself (see AppLocalesMetadataHolderService in the manifest). Changing it recreates the activity.
 */
object AppLanguage {
    const val SYSTEM = "system"
    const val EN = "en"
    const val ZH = "zh-CN"

    val all = listOf(SYSTEM, EN, ZH)

    fun current(): String {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty()) return SYSTEM
        return when (locales.get(0)?.language) {
            "zh" -> ZH
            "en" -> EN
            else -> SYSTEM
        }
    }

    fun apply(code: String) {
        val list = if (code == SYSTEM) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(code)
        AppCompatDelegate.setApplicationLocales(list)
    }
}
