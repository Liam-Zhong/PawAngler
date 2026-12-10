package org.chlzhong.pawangler

import org.junit.Assert.assertEquals
import org.junit.Test

/** The seasons chosen for the live filter are stored as a comma-separated list. */
class ChlSettingsStoreTest {
    @Test fun `seasons round trip in game order whatever the input order`() {
        assertEquals("spring,autumn", encodeSeasons(setOf("autumn", "spring")))
        assertEquals(setOf("spring", "autumn"), parseSeasons("spring,autumn"))
    }

    @Test fun `nothing stored means no season`() {
        assertEquals(emptySet<String>(), parseSeasons(null))
        assertEquals(emptySet<String>(), parseSeasons(""))
        assertEquals("", encodeSeasons(emptySet()))
    }

    @Test fun `unknown or damaged season entries are dropped`() {
        assertEquals(setOf("winter"), parseSeasons(" winter ,monsoon,,"))
    }
}
