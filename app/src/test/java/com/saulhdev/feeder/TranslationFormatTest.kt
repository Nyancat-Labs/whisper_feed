package com.saulhdev.feeder

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A translation that drops or adds a placeholder crashes the screen that
 * formats it, or shows the wrong number in the wrong place. These checks run
 * on every language in res/ (ROADMAP *Translations*, safeguards).
 */
class TranslationFormatTest {

    private val res = File("src/main/res")
    private val stringRe = Regex("""<string name="([^"]+)"([^>]*)>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
    private val pluralsRe = Regex("""<plurals name="([^"]+)">(.*?)</plurals>""", RegexOption.DOT_MATCHES_ALL)
    private val itemRe = Regex("""<item quantity="([a-z]+)">(.*?)</item>""", RegexOption.DOT_MATCHES_ALL)
    private val placeholderRe = Regex("""%(\d+\$)?[-+ #0,(]*\d*(\.\d+)?[sdfxX]""")

    private fun placeholders(text: String) = placeholderRe.findAll(text).map { it.value }.sorted().toList()

    private fun strings(file: File) = stringRe.findAll(file.readText())
        .filterNot { it.groupValues[2].contains("translatable=\"false\"") }
        .associate { it.groupValues[1] to it.groupValues[3] }

    private fun plurals(file: File) = pluralsRe.findAll(file.readText()).associate { p ->
        p.groupValues[1] to itemRe.findAll(p.groupValues[2]).associate { it.groupValues[1] to it.groupValues[2] }
    }

    private val english = File(res, "values/strings.xml")

    /** The text as shown: "\u00A0" (French spacing) is one character, not six. */
    private fun shown(text: String) = Regex("""\\u([0-9a-fA-F]{4})""")
        .replace(text) { it.groupValues[1].toInt(16).toChar().toString() }.replace("\\'", "'")

    private val languages: List<File> by lazy {
        res.listFiles().orEmpty()
            .filter { it.isDirectory && it.name.matches(Regex("""values-[a-z]{2,3}(-r[A-Z]{2})?""")) }
            .map { File(it, "strings.xml") }.filter { it.isFile }
    }

    @Test
    fun `every translated string keeps the English placeholders`() {
        val base = strings(english)
        val wrong = languages.flatMap { file ->
            strings(file).mapNotNull { (name, text) ->
                val want = base[name] ?: return@mapNotNull "${file.parentFile.name}/$name is not in English"
                if (placeholders(want) == placeholders(text)) null
                else "${file.parentFile.name}/$name has ${placeholders(text)}, English ${placeholders(want)}"
            }
        }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    @Test
    fun `every translated plural has "other" and keeps the placeholders of English "other"`() {
        val base = plurals(english)
        val wrong = languages.flatMap { file ->
            plurals(file).flatMap { (name, items) ->
                val want = base[name]?.get("other") ?: return@flatMap listOf("${file.parentFile.name}/$name is not in English")
                val missing = if ("other" !in items) listOf("${file.parentFile.name}/$name has no \"other\"") else emptyList()
                // "one" may spell the number out ("un seul"), so only "other" and "many" must carry it.
                missing + items.filterKeys { it == "other" || it == "many" }.mapNotNull { (q, text) ->
                    if (placeholders(want) == placeholders(text)) null
                    else "${file.parentFile.name}/$name[$q] has ${placeholders(text)}, English ${placeholders(want)}"
                } + items.filterKeys { it != "other" && it != "many" }.mapNotNull { (q, text) ->
                    // Any placeholder a "one" uses must exist in English.
                    val extra = placeholders(text) - placeholders(want).toSet()
                    if (extra.isEmpty()) null else "${file.parentFile.name}/$name[$q] adds $extra"
                }
            }
        }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    @Test
    fun `short labels stay short`() {
        // A button or chip that is twice the English wraps or is cut off. Long
        // sentences are free to grow; labels of up to 20 characters are not.
        val base = strings(english)
        // Chosen longer on purpose, and checked on the phone. Sunset in
        // French: bare "Coucher" says nothing about the sun (owner, Szept 620).
        val allowed = setOf("values-fr/glance_sunset")
        val wrong = languages.flatMap { file ->
            strings(file).mapNotNull { (name, text) ->
                if ("${file.parentFile.name}/$name" in allowed) return@mapNotNull null
                val en = shown(base[name] ?: return@mapNotNull null)
                val tr = shown(text)
                if (en.length in 4..20 && tr.length > en.length * 2 + 4) "${file.parentFile.name}/$name: \"$text\" for \"$en\"" else null
            }
        }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }
}
