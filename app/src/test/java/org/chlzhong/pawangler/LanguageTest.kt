package org.chlzhong.pawangler

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageTest {
    @Test fun everyChineseLocaleUsesTheChineseContent() {
        assertEquals(LANG_ZH, appLangOf(Locale.SIMPLIFIED_CHINESE))
        assertEquals(LANG_ZH, appLangOf(Locale.TRADITIONAL_CHINESE))
        assertEquals(LANG_ZH, appLangOf(Locale.forLanguageTag("zh-Hans-SG")))
    }

    @Test fun everyOtherLocaleUsesEnglish() {
        assertEquals(LANG_EN, appLangOf(Locale.US))
        assertEquals(LANG_EN, appLangOf(Locale.JAPAN))
        assertEquals(LANG_EN, appLangOf(Locale.FRANCE))
    }
}


class EnglishFishNameFormattingTest {
    @org.junit.Test fun titleCaseEnglishFishNames() {
        org.junit.Assert.assertEquals("Seven Stars", titleCaseEnglishName("seven stars"))
        org.junit.Assert.assertEquals("Deep-Sea Fish", titleCaseEnglishName("deep-sea FISH"))
    }
}
