package org.chlzhong.pawangler

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChlProgressTest {
    @Test fun `progress keys fold into one bitmask per fish`() {
        val m = progressMasks(setOf("a:0", "a:3", "b:4"))
        assertEquals(0b01001, m["a"])
        assertEquals(0b10000, m["b"])
        assertNull(m["c"])
    }

    @Test fun `malformed keys are skipped`() {
        assertEquals(mapOf("a" to 0b00100), progressMasks(setOf("a:9", "a:x", ":1", "garbage", "a:2")))
    }

    @Test fun `the mask of one fish agrees with the map of all masks`() {
        val done = setOf("a:1", "a:2", "b:0")
        assertEquals(progressMasks(done)["a"], progressMask("a", done))
        assertEquals(0, progressMask("c", done))
    }

    @Test fun `a full mask means all five qualities`() {
        assertEquals(FULL_MASK, progressMask("f", allQualities("f")))
        assertEquals(QUALITY_COUNT, maskCount(FULL_MASK))
    }

    @Test fun `the picture shown is the best collected quality or standard when none`() {
        assertEquals(3, maskTopQuality(0b01011))
        assertEquals(0, maskTopQuality(0))
        assertEquals(2, displayQuality(testFish("f"), setOf("f:1", "f:2")))
    }

    @Test fun `complete and collected count follow the progress`() {
        val f = testFish("f")
        assertTrue(isComplete(f, allQualities("f")))
        assertFalse(isComplete(f, setOf("f:0")))
        assertEquals(2, collectedCount(f, setOf("f:1", "f:4", "g:0")))
    }
}
