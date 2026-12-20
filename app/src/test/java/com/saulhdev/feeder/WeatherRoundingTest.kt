package com.saulhdev.feeder

import com.saulhdev.feeder.manager.glance.GlancePlace
import com.saulhdev.feeder.manager.glance.WeatherRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The weather row sends Open-Meteo the place rounded to one decimal, so the
 * position is above Google Play's 3 km² line for "approximate location"
 * (Szept 892). Made-up and public places only.
 */
class WeatherRoundingTest {

    private fun url(lat: Double, lon: Double) =
        WeatherRepository.forecastUrl(GlancePlace("Somewhere", lat, lon))

    @Test
    fun `coordinates go out with one decimal`() {
        val u = url(48.8566, 2.3522)
        assertTrue(u, u.contains("latitude=48.9&longitude=2.4&"))
    }

    @Test
    fun `negative coordinates and a decimal point in any locale`() {
        val saved = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.GERMANY)
            val u = url(-33.8688, -151.2093)
            assertTrue(u, u.contains("latitude=-33.9&longitude=-151.2&"))
        } finally {
            java.util.Locale.setDefault(saved)
        }
    }

    @Test
    fun `no second decimal reaches the request`() {
        val u = url(12.3456, -65.4321)
        assertFalse(u, Regex("""itude=-?\d+\.\d{2}""").containsMatchIn(u))
    }
}
