package org.chlzhong.pawangler

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The in-game day is one real hour: six 10-minute phases (after midnight, dawn, morning, afternoon, dusk, night). */
class ChlLiveFilterTest {
    @Test fun `each 10 minutes of the hour is one phase in game order`() {
        assertEquals(listOf("after_midnight", "dawn", "morning", "afternoon", "dusk", "night"), TIME_ORDER)
        for ((i, phase) in TIME_ORDER.withIndex()) {
            for (minute in i * 10 until i * 10 + 10) assertEquals("minute $minute", phase, livePhaseAt(minute, 0).id)
        }
    }

    @Test fun `the countdown rounds up to whole minutes until the next phase`() {
        assertEquals(10, livePhaseAt(0, 0).minutesLeft)
        assertEquals(10, livePhaseAt(0, 1).minutesLeft)
        assertEquals(5, livePhaseAt(5, 30).minutesLeft)
        assertEquals(1, livePhaseAt(9, 0).minutesLeft)
        assertEquals(1, livePhaseAt(9, 59).minutesLeft)
        assertEquals(10, livePhaseAt(10, 0).minutesLeft)
        assertEquals(1, livePhaseAt(59, 59).minutesLeft)
    }

    @Test fun `the local clock of the device decides the phase`() {
        val instant = 1767227130000L // 2026-01-01T00:25:30Z
        assertEquals(LivePhase("morning", 5), livePhaseAt(instant, TimeZone.getTimeZone("UTC")))
        // In a +05:30 zone the local minute is 55: a different phase.
        assertEquals("night", livePhaseAt(instant, TimeZone.getTimeZone("Asia/Kolkata")).id)
    }

    @Test fun `the next check comes right after the next whole minute`() {
        for (now in listOf(0L, 1L, 59_999L, 60_000L, 1_767_227_130_000L)) {
            val wait = millisToNextMinute(now)
            assertTrue("wait=$wait", wait in 1L..60_020L)
            assertEquals(0L, (now + wait - 20L) % 60_000L)
        }
    }

    @Test fun `locking to a phase replaces only the time filter`() {
        val locked = Filters(query = "q", seasons = setOf("autumn"), times = setOf("dawn", "night"), status = STATUS_FOLLOWED)
            .lockedToPhase("dusk")
        assertEquals(setOf("dusk"), locked.times)
        assertEquals(setOf("autumn"), locked.seasons)
        assertEquals(STATUS_FOLLOWED, locked.status)
        assertEquals("q", locked.query)
    }

    @Test fun `the live defaults lock the phase and select incomplete fish`() {
        val d = Filters().liveDefaults("morning")
        assertEquals(setOf("morning"), d.times)
        assertEquals(STATUS_INCOMPLETE, d.status)
    }

    @Test fun `seasons chosen in Settings are locked next to the live phase`() {
        val f = Filters(seasons = setOf("winter"), times = setOf("dawn")).liveDefaults("dusk", setOf("spring", "autumn"))
        assertEquals(setOf("spring", "autumn"), f.seasons)
        assertEquals(setOf("dusk"), f.times)
    }

    @Test fun `no chosen season leaves the season filter alone`() {
        assertEquals(setOf("winter"), Filters(seasons = setOf("winter")).liveDefaults("dusk").seasons)
        assertEquals(setOf("winter"), Filters(seasons = setOf("winter")).lockedToSeasons(emptySet()).seasons)
    }

    @Test fun `locked seasons and phase filter together`() {
        val f = Filters().liveDefaults("dawn", setOf("summer"))
        assertFalse(f.matches(testFish("a", seasons = listOf("spring"), times = listOf("dawn")), emptySet()))
        assertTrue(f.matches(testFish("b", seasons = listOf("summer", "autumn"), times = listOf("dawn", "night")), emptySet()))
        assertFalse(f.matches(testFish("c", seasons = listOf("summer"), times = listOf("night")), emptySet()))
    }
}
