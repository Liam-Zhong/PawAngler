package org.chlzhong.pawangler

import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressMaskTest {
    @Test fun foldsKeysIntoPerFishBitmasks() {
        val m = progressMasks(setOf("a:0", "a:3", "b:4"))
        assertEquals(0b01001, m["a"])
        assertEquals(0b10000, m["b"])
        assertEquals(null, m["c"])
    }

    @Test fun badKeysAreSkipped() {
        val m = progressMasks(setOf("a:9", "a:x", ":1", "garbage", "a:2"))
        assertEquals(mapOf("a" to 0b00100), m)
    }

    @Test fun fullMaskMeansAllFiveQualities() {
        val m = progressMasks((0 until QUALITY_COUNT).map { "f:$it" }.toSet())
        assertEquals(FULL_MASK, m["f"])
        assertEquals(QUALITY_COUNT, maskCount(FULL_MASK))
    }

    @Test fun topQualityIsTheBestCollected_orStandardWhenNone() {
        assertEquals(3, maskTopQuality(0b01011))
        assertEquals(0, maskTopQuality(0))
    }

    @Test fun maskAgreesWithTheSetBasedHelpers() {
        val fish = Fish(
            id = "f", name = "f", pinyin = "f", initial = 'F', description = "", rods = emptyList(), gear = null, fight = 1,
            locations = emptyList(), times = emptyList(), weather = emptyList(), seasons = emptyList(),
            prices = listOf(1, 2, 3, 4, 5), rarityNames = null,
        )
        val done = setOf("f:1", "f:2")
        val mask = progressMasks(done)["f"] ?: 0
        assertEquals(collectedCount(fish, done), maskCount(mask))
        assertEquals(displayQuality(fish, done), maskTopQuality(mask))
    }
}
