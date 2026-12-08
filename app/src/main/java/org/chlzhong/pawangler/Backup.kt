package org.chlzhong.pawangler

import org.json.JSONArray
import org.json.JSONObject

data class BackupData(val progress: Set<String>, val starred: Set<String>)

/** ignored: entries in the backup that could not be recognized (unknown fish or bad format) and were skipped. */
data class RestoreResult(val data: BackupData, val ignored: Int)

/** Why a backup was rejected; the UI maps it to a localized message. */
class BackupException(val reason: Reason) : Exception(reason.name) {
    enum class Reason { NOT_BACKUP, UNSUPPORTED_VERSION }
}

/** Backup file encoding/decoding (pure logic, unit-tested). Every entry is validated before restoring. */
object Backup {
    const val FORMAT = "pawangler-backup"

    /** Backups written by the app's previous name (FishBox) are still accepted. */
    private val ACCEPTED_FORMATS = setOf(FORMAT, "fishbox-backup")
    const val VERSION = 1
    private val KEY = Regex("^[A-Za-z0-9_]+:[0-4]$")

    fun encode(progress: Set<String>, starred: Set<String>, exportedAt: Long): String =
        JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("exportedAt", exportedAt)
            .put("progress", JSONArray(progress.sorted()))
            .put("starred", JSONArray(starred.sorted()))
            .toString(2)

    fun decode(text: String, fishIds: Set<String>): Result<RestoreResult> = runCatching {
        val o = JSONObject(text)
        if (o.optString("format") !in ACCEPTED_FORMATS) throw BackupException(BackupException.Reason.NOT_BACKUP)
        if (o.optInt("version", -1) !in 1..VERSION) throw BackupException(BackupException.Reason.UNSUPPORTED_VERSION)
        var ignored = 0
        val progress = HashSet<String>()
        val pa = o.optJSONArray("progress") ?: JSONArray()
        for (i in 0 until pa.length()) {
            val k = pa.optString(i, "")
            if (KEY.matches(k) && k.substringBefore(':') in fishIds) progress += k else ignored++
        }
        val starred = HashSet<String>()
        val sa = o.optJSONArray("starred") ?: JSONArray()
        for (i in 0 until sa.length()) {
            val id = sa.optString(i, "")
            if (id in fishIds) starred += id else ignored++
        }
        RestoreResult(BackupData(progress, starred), ignored)
    }
}
