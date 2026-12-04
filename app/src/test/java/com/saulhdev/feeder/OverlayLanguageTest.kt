package com.saulhdev.feeder

import android.app.Application
import android.content.res.Configuration
import android.os.LocaleList
import androidx.test.core.app.ApplicationProvider
import com.saulhdev.feeder.manager.service.ConfigurationOverlayController
import com.saulhdev.feeder.utils.AppLocales
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Locale

/**
 * Owner, 3 December: Whisper in French, but the launcher panel said "Cloudy",
 * "Sunrise", "All". The panel took the launcher's configuration, language and all.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class OverlayLanguageTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `the launcher panel speaks Whisper's language, not the launcher's`() {
        RuntimeEnvironment.setQualifiers("fr")
        val launcher = Configuration(app.resources.configuration).apply {
            setLocales(LocaleList(Locale.ENGLISH))
            uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL
        }
        val merged = ConfigurationOverlayController.withOwnLocales(launcher, app.resources.configuration.locales)
        val panel = app.createConfigurationContext(merged)
        assertEquals("fr", merged.locales[0].language)
        assertEquals("night mode still comes from the launcher", Configuration.UI_MODE_NIGHT_YES, merged.uiMode and Configuration.UI_MODE_NIGHT_MASK)
        assertEquals("Tout", panel.getString(R.string.all_categories))
    }

    @Test
    fun `a language chosen after the panel was made still reaches it`() {
        // Szept 624: Whisper set to Polish after the launcher had connected;
        // the panel, made in English, stayed English.
        val panel = app.createConfigurationContext(Configuration(app.resources.configuration).apply { setLocales(LocaleList(Locale.ENGLISH)) })
        app.getSystemService(android.app.LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags("pl")
        val now = AppLocales.current(panel)
        assertEquals("pl", now[0].language)
        assertEquals("Wszystko", AppLocales.localized(panel, now).getString(R.string.all_categories))
    }

    @Test
    fun `with no language of its own, Whisper follows the phone`() {
        app.getSystemService(android.app.LocaleManager::class.java).applicationLocales = LocaleList.getEmptyLocaleList()
        assertEquals(android.content.res.Resources.getSystem().configuration.locales, AppLocales.current(app))
    }
}
