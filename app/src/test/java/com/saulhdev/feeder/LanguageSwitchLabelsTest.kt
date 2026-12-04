package com.saulhdev.feeder

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import com.saulhdev.feeder.data.content.StringSelectionPref
import com.saulhdev.feeder.ui.icons.Phosphor
import com.saulhdev.feeder.ui.icons.phosphor.ListDashes
import com.saulhdev.feeder.utils.getFeedLayouts
import com.saulhdev.feeder.utils.getSortingOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * Test build 6492a38 (owner, 30 November): after switching Whisper to French
 * while it was running, the layout names and "Title" in the sort sheet stayed
 * English. The settings are built once, and they read their labels then.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LanguageSwitchLabelsTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `a choice's labels follow a language change made while the app runs`() {
        val store = PreferenceDataStoreFactory.create { File(tmp.root, "t.preferences_pb") }
        val layout = StringSelectionPref(
            titleId = R.string.pref_feed_layout,
            icon = Phosphor.ListDashes,
            key = stringPreferencesKey("layout"),
            dataStore = store,
            entriesOf = { getFeedLayouts(app) },
        )
        val sort = StringSelectionPref(
            titleId = R.string.sorting_order,
            icon = Phosphor.ListDashes,
            key = stringPreferencesKey("sort"),
            dataStore = store,
            entriesOf = { getSortingOptions(app) },
        )
        assertTrue(layout.entries.values.contains("Mosaic"))
        RuntimeEnvironment.setQualifiers("fr")
        assertTrue("layout names in French", layout.entries.values.containsAll(listOf("Cartes", "Liste", "Mosaïque")))
        assertTrue("Title in French", sort.entries.values.contains("Titre"))
    }

    @Test
    fun `the four text-size buttons fit on one row in every language`() {
        // "Par défaut" and "Très grande" were cut to "Par dé…" and "Très g…".
        val ids = listOf(R.string.reader_text_small, R.string.reader_text_default, R.string.reader_text_large, R.string.reader_text_larger)
        for (lang in listOf("en", "fr", "pl", "es", "pt-rPT", "de", "pt-rBR", "it", "uk", "ru")) {
            RuntimeEnvironment.setQualifiers(lang)
            ids.forEach { id ->
                val label = app.getString(id)
                assertTrue("$lang: \"$label\" is too long for a quarter of the row", label.length <= 7)
            }
        }
        RuntimeEnvironment.setQualifiers("fr")
        assertEquals("Énorme", app.getString(R.string.reader_text_larger))
    }
}
