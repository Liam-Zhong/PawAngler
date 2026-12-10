package org.chlzhong.pawangler

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChlBackupTest {
    private val ids = setOf("seven_stars", "shimmerfin")

    private fun reasonOf(text: String) = (Backup.decode(text, ids).exceptionOrNull() as BackupException).reason

    @Test fun `a backup round trip keeps progress and the follow list`() {
        val text = Backup.encode(setOf("seven_stars:0", "shimmerfin:4"), setOf("shimmerfin"), 123L)
        val r = Backup.decode(text, ids).getOrThrow()
        assertEquals(setOf("seven_stars:0", "shimmerfin:4"), r.data.progress)
        assertEquals(setOf("shimmerfin"), r.data.starred)
        assertEquals(0, r.ignored)
    }

    @Test fun `unknown fish and malformed keys are skipped and counted`() {
        val text = Backup.encode(setOf("seven_stars:1", "ghost_fish:2", "seven_stars:9", "garbage"), setOf("nobody"), 1L)
        val r = Backup.decode(text, ids).getOrThrow()
        assertEquals(setOf("seven_stars:1"), r.data.progress)
        assertTrue(r.data.starred.isEmpty())
        assertEquals(4, r.ignored)
    }

    @Test fun `a file that is not a backup is rejected as such`() {
        assertEquals(BackupException.Reason.NOT_BACKUP, reasonOf("""{"format":"other","version":1}"""))
        assertTrue(Backup.decode("not json", ids).isFailure)
    }

    @Test fun `a backup from a newer app version is rejected as unsupported`() {
        assertEquals(BackupException.Reason.UNSUPPORTED_VERSION, reasonOf("""{"format":"pawangler-backup","version":99}"""))
        assertEquals(BackupException.Reason.UNSUPPORTED_VERSION, reasonOf("""{"format":"fishbox-backup","version":99}"""))
    }

    @Test fun `backups from the old FishBox name are still accepted`() {
        val legacy = """{"format":"fishbox-backup","version":1,"progress":["seven_stars:2"],"starred":["shimmerfin"]}"""
        val r = Backup.decode(legacy, ids).getOrThrow()
        assertEquals(setOf("seven_stars:2"), r.data.progress)
        assertEquals(setOf("shimmerfin"), r.data.starred)
    }

    @Test fun `new backups are written in the PawAngler format`() {
        assertTrue(Backup.encode(emptySet(), emptySet(), 0L).contains("\"pawangler-backup\""))
    }
}
