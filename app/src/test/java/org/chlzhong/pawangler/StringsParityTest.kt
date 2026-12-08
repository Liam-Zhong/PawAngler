package org.chlzhong.pawangler

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every translation must define exactly the same string keys as the default (English) file and use the same
 * format placeholders (%1$s, %2$d ...), otherwise a locale could crash at runtime or show a wrong number.
 * Add a line to LOCALES when you add values-xx/strings.xml. Unit tests run in app/, hence src/main/res.
 */
class StringsParityTest {
    private val LOCALES = listOf("values-zh")

    private fun load(dir: String): Map<String, String> {
        val text = File("src/main/res/$dir/strings.xml").readText(Charsets.UTF_8)
        val re = Regex("""<string name="([a-z0-9_]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
        return re.findAll(text).associate { it.groupValues[1] to it.groupValues[2] }
    }

    private fun placeholders(s: String) = Regex("""%\d\$[sd]""").findAll(s).map { it.value }.sorted().toList()

    @Test fun defaultFile_isNotEmpty() = assertTrue(load("values").size > 100)

    @Test fun everyLocale_hasTheSameKeysAndPlaceholders() {
        val base = load("values")
        for (dir in LOCALES) {
            val other = load(dir)
            assertEquals("$dir: missing or extra keys", base.keys, other.keys)
            for ((k, v) in base) assertEquals("$dir: placeholders of $k differ", placeholders(v), placeholders(other.getValue(k)))
        }
    }
}
