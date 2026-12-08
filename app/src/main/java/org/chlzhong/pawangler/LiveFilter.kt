package org.chlzhong.pawangler

import java.util.Calendar
import java.util.TimeZone

/**
 * Live filter: the in-game day lasts one real-world hour and cycles through six 10-minute phases:
 * after midnight, dawn, morning, afternoon, dusk and night (the order of TIME_ORDER). With the live filter on, the Time
 * filter is locked to the phase the game is in right now, and the Season filter to the seasons the user chose in Settings
 * (the game's season is not something the clock can tell, so the user says which one is on).
 *
 * Assumption: the phases are aligned to the top of the clock hour (minutes 00-09 = after midnight, 10-19 = dawn, ...,
 * 50-59 = night). If the game's own clock turns out to be offset, change [LIVE_PHASE_OFFSET_MINUTES].
 */
const val LIVE_PHASE_MINUTES = 10
const val LIVE_PHASE_OFFSET_MINUTES = 0

/** The phase now, and how many whole minutes (rounded up) remain until the next one. */
data class LivePhase(val id: String, val minutesLeft: Int)

/** Phase id for a minute of the real-world hour (0..59). */
fun livePhaseForMinute(minuteOfHour: Int): String {
    val shifted = Math.floorMod(minuteOfHour - LIVE_PHASE_OFFSET_MINUTES, 60)
    return TIME_ORDER[shifted / LIVE_PHASE_MINUTES]
}

fun livePhaseAt(minuteOfHour: Int, secondOfMinute: Int): LivePhase {
    val shifted = Math.floorMod(minuteOfHour - LIVE_PHASE_OFFSET_MINUTES, 60)
    val remainingSeconds = (LIVE_PHASE_MINUTES - shifted % LIVE_PHASE_MINUTES) * 60 - secondOfMinute
    return LivePhase(livePhaseForMinute(minuteOfHour), (remainingSeconds + 59) / 60)
}

/** The phase at [millis] on the device's clock. */
fun livePhaseAt(millis: Long = System.currentTimeMillis(), zone: TimeZone = TimeZone.getDefault()): LivePhase {
    val c = Calendar.getInstance(zone).apply { timeInMillis = millis }
    return livePhaseAt(c.get(Calendar.MINUTE), c.get(Calendar.SECOND))
}

/** Milliseconds until the next whole minute (plus a small margin), when the phase or the countdown can next change. */
fun millisToNextMinute(millis: Long = System.currentTimeMillis()): Long = 60_000L - millis % 60_000L + 20L

/** Filters with the Time condition locked to [phaseId]. */
fun Filters.lockedToPhase(phaseId: String): Filters = copy(times = setOf(phaseId))

/** Filters with the Season condition locked to the seasons chosen in Settings; no chosen season means no lock. */
fun Filters.lockedToSeasons(seasons: Set<String>): Filters = if (seasons.isEmpty()) this else copy(seasons = seasons)

/**
 * The live filter's starting point: time locked to the current phase, the seasons chosen in Settings (if any) locked in next to it,
 * and the "Incomplete" status selected.
 */
fun Filters.liveDefaults(phaseId: String, seasons: Set<String> = emptySet()): Filters =
    lockedToPhase(phaseId).lockedToSeasons(seasons).copy(status = STATUS_INCOMPLETE)

const val STATUS_INCOMPLETE = 2
