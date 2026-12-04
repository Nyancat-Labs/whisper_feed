package com.saulhdev.feeder

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.saulhdev.feeder.data.LibraryNames
import com.saulhdev.feeder.data.LibraryPack
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * Szept 575: the library's pack names were English in a French Whisper.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LibraryNamesTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    private val packs: List<LibraryPack> = JSONArray(File("src/main/assets/library/index.json").readText()).let { a ->
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            LibraryPack(o.getString("slug"), o.getString("name"), o.getString("kind"), o.getInt("count"))
        }
    }

    @Test
    fun `every pack has a name that can be translated`() {
        val missing = packs.map { it.slug }.filter { it !in LibraryNames.STRINGS && it !in LibraryNames.COUNTRIES }
        assertTrue("no translatable name for $missing", missing.isEmpty())
    }

    @Test
    fun `in English every pack keeps the name it had`() {
        RuntimeEnvironment.setQualifiers("en")
        val changed = packs.filter { LibraryNames.of(app, it.slug, it.name) != it.name }
            .map { "${it.slug}: ${it.name} -> ${LibraryNames.of(app, it.slug, it.name)}" }
        assertTrue(changed.joinToString("\n"), changed.isEmpty())
    }

    @Test
    fun `in French topics and countries are French, sorted the French way`() {
        RuntimeEnvironment.setQualifiers("fr")
        assertEquals("Beauté", LibraryNames.of(app, "beauty"))
        assertEquals("Royaume-Uni", LibraryNames.of(app, "united_kingdom"))
        assertEquals("Allemagne", LibraryNames.of(app, "germany"))
        val countries = LibraryNames.sorted(app, packs.filter { it.kind == "country" }).map { LibraryNames.of(app, it.slug) }
        assertEquals("Afrique du Sud first, as French sorts it", "Afrique du Sud", countries.first())
    }

    @Test
    fun `in Polish topics and countries are Polish`() {
        RuntimeEnvironment.setQualifiers("pl")
        assertEquals("Uroda", LibraryNames.of(app, "beauty"))
        assertEquals("Niemcy", LibraryNames.of(app, "germany"))
        assertEquals("Wielka Brytania", LibraryNames.of(app, "united_kingdom"))
    }

    @Test
    fun `in Spanish topics and countries are Spanish`() {
        RuntimeEnvironment.setQualifiers("es")
        assertEquals("Belleza", LibraryNames.of(app, "beauty"))
        assertEquals("Alemania", LibraryNames.of(app, "germany"))
        assertEquals("Reino Unido", LibraryNames.of(app, "united_kingdom"))
    }

    @Test
    fun `in Portuguese topics and countries are Portuguese`() {
        RuntimeEnvironment.setQualifiers("pt-rPT")
        assertEquals("Beleza", LibraryNames.of(app, "beauty"))
        assertEquals("Alemanha", LibraryNames.of(app, "germany"))
        assertEquals("Reino Unido", LibraryNames.of(app, "united_kingdom"))
    }

    @Test
    fun `in German topics and countries are German`() {
        RuntimeEnvironment.setQualifiers("de")
        assertEquals("Beauty", LibraryNames.of(app, "beauty"))
        assertEquals("Deutschland", LibraryNames.of(app, "germany"))
        assertEquals("Vereinigtes Königreich", LibraryNames.of(app, "united_kingdom"))
    }

    @Test
    fun `in Brazilian Portuguese topics and countries are Brazilian`() {
        RuntimeEnvironment.setQualifiers("pt-rBR")
        assertEquals("Esportes", LibraryNames.of(app, "sports"))
        assertEquals("Alemanha", LibraryNames.of(app, "germany"))
        assertEquals("Reino Unido", LibraryNames.of(app, "united_kingdom"))
    }

    @Test
    fun `in Italian topics and countries are Italian`() {
        RuntimeEnvironment.setQualifiers("it")
        assertEquals("Bellezza", LibraryNames.of(app, "beauty"))
        assertEquals("Germania", LibraryNames.of(app, "germany"))
        assertEquals("Regno Unito", LibraryNames.of(app, "united_kingdom"))
    }

    @Test
    fun `in Ukrainian topics and countries are Ukrainian`() {
        RuntimeEnvironment.setQualifiers("uk")
        assertEquals("Краса", LibraryNames.of(app, "beauty"))
        assertEquals("Німеччина", LibraryNames.of(app, "germany"))
        assertEquals("Велика Британія", LibraryNames.of(app, "united_kingdom"))
    }

    @Test
    fun `in Russian topics and countries are Russian`() {
        RuntimeEnvironment.setQualifiers("ru")
        assertEquals("Красота", LibraryNames.of(app, "beauty"))
        assertEquals("Германия", LibraryNames.of(app, "germany"))
        assertEquals("Великобритания", LibraryNames.of(app, "united_kingdom"))
    }

    @Test
    fun `a pack this list does not know keeps its own name`() {
        assertEquals("Knitting", LibraryNames.of(app, "knitting", "Knitting"))
    }
}
