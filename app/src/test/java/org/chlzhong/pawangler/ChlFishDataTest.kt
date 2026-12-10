package org.chlzhong.pawangler

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChlFishDataTest {
    // ---- search ----

    private val sevenStars = testFish("seven_stars", name = "七星刀", pinyin = "qi xing dao", initial = 'Q')

    /** The same fish shown in English: names in every language stay searchable. */
    private val sevenStarsEn = sevenStars.copy(
        name = "Seven Stars",
        searchTerms = searchTermsOf(listOf("Seven Stars", "七星刀", "Seven Stars"), "qi xing dao"),
    )

    @Test fun `search matches the Chinese name`() = assertTrue(sevenStars.matchesQuery("七星"))

    @Test fun `search matches full pinyin ignoring spaces and case`() {
        assertTrue(sevenStars.matchesQuery("qixing"))
        assertTrue(sevenStars.matchesQuery("qi xing"))
        assertTrue(sevenStars.matchesQuery("QIXING"))
    }

    @Test fun `search matches pinyin initials`() = assertTrue(sevenStars.matchesQuery("qxd"))

    @Test fun `a blank query matches everything`() = assertTrue(sevenStars.matchesQuery("   "))

    @Test fun `a query that matches nothing`() {
        assertFalse(sevenStars.matchesQuery("金蛙"))
        assertFalse(sevenStarsEn.matchesQuery("golden"))
    }

    @Test fun `English search ignores case and spaces`() {
        assertTrue(sevenStarsEn.matchesQuery("seven"))
        assertTrue(sevenStarsEn.matchesQuery("SEVEN STARS"))
        assertTrue(sevenStarsEn.matchesQuery("sevenst"))
    }

    @Test fun `the English list still finds Chinese names and pinyin`() {
        assertTrue(sevenStarsEn.matchesQuery("七星"))
        assertTrue(sevenStarsEn.matchesQuery("qxd"))
    }

    // ---- rod row ----

    private val kindNames = mapOf("lure" to "路亚", "pond" to "池钓", "simple" to "简易")
    private val kindLabel: (String) -> String = { kindNames.getValue(it) }
    private val toyTruck = Rod("toy_truck", "大黄车", "lure", "heavy")
    private val frost = Rod("frost", "冰霜", "lure", "heavy")
    private val stick = Rod("stick", "树杈子", "simple", "light")

    private fun rodRow(kinds: Set<String>, usable: List<Rod>) = testFish(rodKinds = kinds, usableRods = usable).rodDisplay(kindLabel)

    @Test fun `a single usable rod shows that rod instead of the kind`() = assertEquals("大黄车", rodRow(setOf("lure"), listOf(toyTruck)))

    @Test fun `several usable rods show the kinds from the location`() = assertEquals("路亚", rodRow(setOf("lure"), listOf(frost, toyTruck)))

    @Test fun `a usable simple rod adds the simple kind`() =
        assertEquals("路亚/简易", rodRow(setOf("lure"), listOf(Rod("icicle", "冰凌", "lure", "light"), stick)))

    @Test fun `without rod data the row falls back to the kinds`() = assertEquals("池钓", rodRow(setOf("pond"), emptyList()))

    // ---- content language and names ----

    @Test fun `every Chinese locale uses the Chinese content`() {
        assertEquals(LANG_ZH, appLangOf(Locale.SIMPLIFIED_CHINESE))
        assertEquals(LANG_ZH, appLangOf(Locale.TRADITIONAL_CHINESE))
        assertEquals(LANG_ZH, appLangOf(Locale.forLanguageTag("zh-Hans-SG")))
    }

    @Test fun `every other locale uses the English content`() {
        assertEquals(LANG_EN, appLangOf(Locale.US))
        assertEquals(LANG_EN, appLangOf(Locale.JAPAN))
        assertEquals(LANG_EN, appLangOf(Locale.FRANCE))
    }

    @Test fun `English fish names are shown in title case`() {
        assertEquals("Seven Stars", titleCaseEnglishName("seven stars"))
        assertEquals("Deep-Sea Fish", titleCaseEnglishName("deep-sea FISH"))
    }
}
