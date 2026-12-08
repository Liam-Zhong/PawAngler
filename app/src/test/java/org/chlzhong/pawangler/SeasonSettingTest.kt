package org.chlzhong.pawangler

import org.junit.Assert.assertEquals
import org.junit.Test

/** The season chosen for the live filter is stored as a comma-separated list in the settings. */
class SeasonSettingTest {
    @Test fun roundTrip_keepsGameOrderWhateverTheInputOrder() {
        assertEquals("spring,autumn", encodeSeasons(setOf("autumn", "spring")))
        assertEquals(setOf("spring", "autumn"), parseSeasons("spring,autumn"))
    }

    @Test fun nothingStored_meansNoSeason() {
        assertEquals(emptySet<String>(), parseSeasons(null))
        assertEquals(emptySet<String>(), parseSeasons(""))
        assertEquals("", encodeSeasons(emptySet()))
    }

    @Test fun unknownOrDamagedEntries_areDropped() {
        assertEquals(setOf("winter"), parseSeasons(" winter ,monsoon,,"))
    }
}
