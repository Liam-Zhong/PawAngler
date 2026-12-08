package org.chlzhong.pawangler

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTest {
    private val fish = Fish(
        id = "seven_stars", name = "七星刀", pinyin = "qi xing dao", initial = 'Q', description = "",
        rods = emptyList(), gear = null, fight = 1,
        locations = emptyList(), times = emptyList(), weather = emptyList(), seasons = emptyList(),
        prices = listOf(1, 2, 3, 4, 5), rarityNames = null,
    )

    @Test fun matchesChineseName() = assertTrue(fish.matchesQuery("七星"))
    @Test fun matchesFullPinyinIgnoringSpaces() {
        assertTrue(fish.matchesQuery("qixing"))
        assertTrue(fish.matchesQuery("qi xing"))
        assertTrue(fish.matchesQuery("QIXING"))
    }
    @Test fun matchesPinyinInitials() = assertTrue(fish.matchesQuery("qxd"))
    @Test fun blankQueryMatchesEverything() = assertTrue(fish.matchesQuery("   "))
    @Test fun nonMatchingQuery() = assertFalse(fish.matchesQuery("金蛙"))

    // Names in every language stay searchable whichever language is shown.
    private val bilingual = fish.copy(
        name = "Seven Stars",
        searchTerms = searchTermsOf(listOf("Seven Stars", "七星刀", "Seven Stars"), "qi xing dao"),
    )

    @Test fun english_matchesIgnoringCaseAndSpaces() {
        assertTrue(bilingual.matchesQuery("seven"))
        assertTrue(bilingual.matchesQuery("SEVEN STARS"))
        assertTrue(bilingual.matchesQuery("sevenst"))
    }
    @Test fun english_listStillFindsChineseNameAndPinyin() {
        assertTrue(bilingual.matchesQuery("七星"))
        assertTrue(bilingual.matchesQuery("qxd"))
    }
    @Test fun english_nonMatching() = assertFalse(bilingual.matchesQuery("golden"))
}
