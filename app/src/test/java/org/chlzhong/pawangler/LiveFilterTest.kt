package org.chlzhong.pawangler

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The in-game day is one real hour: six 10-minute phases (after midnight, dawn, morning, afternoon, dusk, night). */
class LiveFilterTest {
    @Test fun phasesFollowTheGameOrder() {
        assertEquals(listOf("after_midnight", "dawn", "morning", "afternoon", "dusk", "night"), TIME_ORDER)
        for ((i, phase) in TIME_ORDER.withIndex()) {
            for (minute in i * 10 until i * 10 + 10) assertEquals("minute $minute", phase, livePhaseForMinute(minute))
        }
    }

    @Test fun boundaries() {
        assertEquals("after_midnight", livePhaseForMinute(0))
        assertEquals("after_midnight", livePhaseForMinute(9))
        assertEquals("dawn", livePhaseForMinute(10))
        assertEquals("night", livePhaseForMinute(50))
        assertEquals("night", livePhaseForMinute(59))
    }

    @Test fun minutesLeftCountsUpToTheNextPhase() {
        assertEquals(10, livePhaseAt(0, 0).minutesLeft)
        assertEquals(10, livePhaseAt(0, 1).minutesLeft)
        assertEquals(5, livePhaseAt(5, 30).minutesLeft)
        assertEquals(1, livePhaseAt(9, 0).minutesLeft)
        assertEquals(1, livePhaseAt(9, 59).minutesLeft)
        assertEquals(10, livePhaseAt(10, 0).minutesLeft)
        assertEquals(1, livePhaseAt(59, 59).minutesLeft)
    }

    @Test fun usesTheDevicesLocalClock() {
        val instant = 1767227130000L // 2026-01-01T00:25:30Z
        assertEquals(LivePhase("morning", 5), livePhaseAt(instant, TimeZone.getTimeZone("UTC")))
        // In a +05:30 zone the local minute is 55, a different phase: the local clock decides.
        assertEquals("night", livePhaseAt(instant, TimeZone.getTimeZone("Asia/Kolkata")).id)
    }

    @Test fun nextCheckIsWithinTheNextMinute() {
        for (now in listOf(0L, 1L, 59_999L, 60_000L, 1_767_227_130_000L)) {
            val wait = millisToNextMinute(now)
            assertTrue("wait=$wait", wait in 1L..60_020L)
            assertEquals(0L, (now + wait - 20L) % 60_000L)
        }
    }

    @Test fun lockingReplacesTheTimeFilterOnly() {
        val f = Filters(query = "q", seasons = setOf("autumn"), times = setOf("dawn", "night"), status = 3)
        val locked = f.lockedToPhase("dusk")
        assertEquals(setOf("dusk"), locked.times)
        assertEquals(setOf("autumn"), locked.seasons)
        assertEquals(3, locked.status)
        assertEquals("q", locked.query)
    }

    @Test fun liveDefaultsSelectIncomplete() {
        val d = Filters().liveDefaults("morning")
        assertEquals(setOf("morning"), d.times)
        assertEquals(STATUS_INCOMPLETE, d.status)
        assertEquals(2, STATUS_INCOMPLETE) // 0 all / 1 complete / 2 incomplete / 3 followed
    }
}
