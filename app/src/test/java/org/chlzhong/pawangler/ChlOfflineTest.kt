package org.chlzhong.pawangler

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The app is fully offline: everything it shows is bundled. Unit tests run in app/. */
class ChlOfflineTest {
    @Test fun `the manifest asks for no internet permission`() {
        assertFalse(File("src/main/AndroidManifest.xml").readText(Charsets.UTF_8).contains("android.permission.INTERNET"))
    }

    @Test fun `the code makes no network calls`() {
        val banned = listOf("HttpURLConnection", "HttpsURLConnection", "openConnection(", "java.net.URL(", "okhttp", "DownloadManager")
        File("src/main/java").walkTopDown().filter { it.extension == "kt" }.forEach { f ->
            val text = f.readText(Charsets.UTF_8)
            for (b in banned) assertFalse("${f.name} uses $b", text.contains(b))
        }
    }

    @Test fun `fish pictures are loaded from the bundled assets only`() {
        assertTrue(fishImageModel("x", 0) == null) // not bundled: no picture rather than a download
        bundledImages = setOf("x_standard.webp")
        try {
            assertTrue(fishImageModel("x", 0) == "file:///android_asset/fish_images/x_standard.webp")
        } finally {
            bundledImages = emptySet()
        }
    }
}
