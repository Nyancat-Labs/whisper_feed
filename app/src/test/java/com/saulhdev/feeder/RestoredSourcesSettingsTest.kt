package com.saulhdev.feeder

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.manager.backup.SettingsBackup
import com.saulhdev.feeder.manager.models.OPMLParser
import com.saulhdev.feeder.manager.models.SourceToRoom
import com.saulhdev.feeder.manager.models.writeOutputStream
import com.saulhdev.feeder.utils.sloppyLinkToStrictURLNoThrows
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * What a settings file says about sources ends up on the same sources on
 * another phone, whatever numbers they have there (Szept 994).
 */
class RestoredSourcesSettingsTest : WithAppData() {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val favourites = stringSetPreferencesKey("pref_favourite_sources")
    private val hidden = stringSetPreferencesKey("pref_hidden_sources")
    private val muted = stringSetPreferencesKey("filter_sources")
    private val taught = stringSetPreferencesKey("pref_source_affinity")

    @After
    fun done() = scope.cancel()

    private fun settings(name: String): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = scope) { File(context.cacheDir, "$name.preferences_pb").also { it.delete() } }

    private suspend fun restore(to: DataStore<Preferences>, file: String): Int = SettingsBackup.import(to, file) {
        get<SourcesRepository>().findSourceByUrl(sloppyLinkToStrictURLNoThrows(it))?.id
    }

    /** The titles these settings name here, by this phone's own numbers. */
    private fun titles(entries: Set<String>?): List<String> = entries.orEmpty().map { entry ->
        strings("SELECT title FROM Feeds WHERE id = ${entry.substringBefore(':')}").single() + entry.removePrefix(entry.substringBefore(':'))
    }.sorted()

    @Test
    fun `favourites, muted and hidden sources and More and Less follow their source`() = runBlocking {
        // The old phone: added one at a time, so numbered in that order.
        feed(1, "Races", tag = "Sport"); feed(2, "World", tag = "News"); feed(3, "Code", tag = "Tech"); feed(4, "Home", tag = "News")
        val old = settings("old")
        old.edit {
            it[favourites] = setOf("4", "1"); it[hidden] = setOf("3"); it[muted] = setOf("2"); it[taught] = setOf("4:2", "2:-1")
        }
        val sources = get<SourcesRepository>()
        val all = sources.getAllSubscriptions()
        val opml = ByteArrayOutputStream()
        writeOutputStream(opml, all.groupBy { it.tags.first() })
        val file = SettingsBackup.export(old, all.associate { it.id to it.url.toString() })

        // The new one: the file is written category by category, so the
        // numbers come out otherwise, and one source was there already.
        sql("DELETE FROM Feeds")
        feed(1, "Garden", url = "https://example.org/garden")
        OPMLParser(SourceToRoom()).parseInputStream(opml.toByteArray().inputStream())
        assertEquals(listOf("Garden", "Races", "World", "Home", "Code"), strings("SELECT title FROM Feeds ORDER BY id"))
        val new = settings("new")
        assertEquals(4, restore(new, file))
        val prefs = new.data.first()
        assertEquals(listOf("Home", "Races"), titles(prefs[favourites]))
        assertEquals(listOf("Code"), titles(prefs[hidden]))
        assertEquals(listOf("World"), titles(prefs[muted]))
        assertEquals(listOf("Home:2", "World:-1"), titles(prefs[taught]))
    }

    @Test
    fun `a source that isn't here is left out, and none here leaves the setting alone`() = runBlocking {
        feed(7, "Here")
        val old = settings("old")
        old.edit { it[favourites] = setOf("1", "2"); it[muted] = setOf("2") }
        val file = SettingsBackup.export(old, mapOf(1L to "https://example.org/7", 2L to "https://example.org/gone"))
        val new = settings("new")
        new.edit { it[favourites] = setOf("9"); it[muted] = setOf("7") }
        assertEquals(1, restore(new, file))
        assertEquals(setOf("7"), new.data.first()[favourites])
        assertEquals(setOf("7"), new.data.first()[muted])
    }

    @Test
    fun `a file from before the addresses were written leaves these settings alone`() = runBlocking {
        feed(1, "Races"); feed(2, "World")
        val new = settings("new")
        new.edit { it[favourites] = setOf("2") }
        val file = """{"version":1,"app":"whisper","settings":[""" +
                """{"key":"pref_favourite_sources","type":"stringSet","value":["1"]},""" +
                """{"key":"pref_hidden_sources","type":"stringSet","value":["2"]},""" +
                """{"key":"filter_tags","type":"stringSet","value":["News"]}]}"""
        assertEquals(1, restore(new, file))
        val prefs = new.data.first()
        assertEquals(setOf("2"), prefs[favourites])
        assertEquals(null, prefs[hidden])
        assertEquals(setOf("News"), prefs[stringSetPreferencesKey("filter_tags")])
    }

    @Test
    fun `the file holds the addresses of the sources it names and no others`() = runBlocking {
        val old = settings("old")
        old.edit { it[favourites] = setOf("1"); it[taught] = setOf("2:1") }
        val file = SettingsBackup.export(old, mapOf(1L to "https://example.org/1", 2L to "https://example.org/2", 3L to "https://example.org/3"))
        assertEquals(listOf(true, true, false), listOf(1, 2, 3).map { file.contains("https://example.org/$it") })
    }
}
