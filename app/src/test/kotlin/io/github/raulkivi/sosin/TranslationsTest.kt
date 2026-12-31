package io.github.raulkivi.sosin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Every text exists in every language, with the same placeholders. */
class TranslationsTest {
    private val placeholder = Regex("""%\d+\$[sd]""")

    /** Name → text of every string and every plural form ("name#quantity") in the file. */
    private fun texts(folder: String): Map<String, String> {
        val file = File("src/main/res/$folder/strings.xml")
        assertTrue("$file is missing", file.exists())
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val result = mutableMapOf<String, String>()
        val nodes = root.childNodes
        for (i in 0 until nodes.length) {
            val element = nodes.item(i) as? Element ?: continue
            val name = element.getAttribute("name")
            when (element.tagName) {
                "string" -> result[name] = element.textContent
                "plurals" -> {
                    val items = element.getElementsByTagName("item")
                    for (j in 0 until items.length) {
                        val item = items.item(j) as Element
                        result["$name#${item.getAttribute("quantity")}"] = item.textContent
                    }
                }
            }
        }
        return result
    }

    private val english = texts("values")
    private val estonian = texts("values-et")

    @Test
    fun `the user interface texts are in the resources`() {
        assertTrue("expected the texts of all screens, found ${english.size}", english.size > 60)
    }

    @Test
    fun `Estonian has exactly the texts English has`() {
        assertEquals(english.keys, estonian.keys)
    }

    @Test
    fun `a translation uses the same placeholders as the original`() {
        for ((name, text) in english) {
            val expected = placeholder.findAll(text).map { it.value }.toSortedSet()
            val actual = placeholder.findAll(estonian.getValue(name)).map { it.value }.toSortedSet()
            assertEquals("placeholders of $name", expected, actual)
        }
    }

    @Test
    fun `no text is left empty or untranslated by accident`() {
        // These are the same in both languages: names, numbers with units and loan words.
        val same = setOf("app_name", "send_length", "tone_range", "settings_tone_value", "history_entry_header", "sos_action")
        for ((name, text) in estonian) {
            assertTrue("$name is empty", text.isNotBlank())
            if (name !in same) assertTrue("$name is not translated", text != english.getValue(name))
        }
    }
}
