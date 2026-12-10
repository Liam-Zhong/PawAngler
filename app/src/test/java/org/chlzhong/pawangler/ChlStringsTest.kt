package org.chlzhong.pawangler

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every translation defines exactly the keys of the default (English) file with the same format placeholders (%1$s, %2$d ...),
 * otherwise a locale could crash at runtime or show a wrong number. Add a line to [translations] with each new values-xx/.
 */
class ChlStringsTest {
    private val translations = listOf("values-zh")

    private fun load(dir: String): Map<String, String> {
        val text = File("src/main/res/$dir/strings.xml").readText(Charsets.UTF_8)
        val re = Regex("""<string name="([a-z0-9_]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
        return re.findAll(text).associate { it.groupValues[1] to it.groupValues[2] }
    }

    private fun placeholders(s: String) = Regex("""%\d\$[sd]""").findAll(s).map { it.value }.sorted().toList()

    @Test fun `the default strings file is read`() = assertTrue(load("values").size > 100)

    @Test fun `every translation has the same keys and placeholders`() {
        val base = load("values")
        for (dir in translations) {
            val other = load(dir)
            assertEquals("$dir: missing or extra keys", base.keys, other.keys)
            for ((k, v) in base) assertEquals("$dir: placeholders of $k differ", placeholders(v), placeholders(other.getValue(k)))
        }
    }
}
