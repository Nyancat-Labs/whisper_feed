package com.saulhdev.feeder

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import com.saulhdev.feeder.manager.glance.GlanceState
import com.saulhdev.feeder.manager.glance.GlanceStateHolder
import com.saulhdev.feeder.manager.glance.GlanceWeather
import com.saulhdev.feeder.ui.overlay.GlanceRow
import com.saulhdev.feeder.ui.pages.ArticleListPage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicInteger

/** Weather for every place, as warm as its latitude, from the request on that [ready] says yes to. */
internal fun weatherService(ready: (Int) -> Boolean = { true }): FakeWeb {
    val asked = AtomicInteger()
    return FakeWeb { request ->
        val latitude = request.path.substringAfter("latitude=").substringBefore('&')
        if (!ready(asked.incrementAndGet())) Answer(503)
        else Answer(200, """{"utc_offset_seconds":0,"current":{"temperature_2m":$latitude,"weather_code":1},"daily":{}}""")
    }
}

/** Which place's weather the row above the feed has, and when it is asked for (Szept 1007). */
class GlanceWeatherTest : WithAppData() {
    private var web: FakeWeb? = null
    private val holder by lazy { get<GlanceStateHolder>() }
    private val row get() = holder.state.value

    @After
    fun closeWeb() {
        web?.close()
    }

    private fun service(ready: (Int) -> Boolean = { true }) = weatherService(ready).also { web = it }

    private fun live(name: String, coordinates: String) {
        prefs.glanceEnabled.setValue(true)
        prefs.glancePlaceName.setValue(name)
        prefs.glancePlaceCoords.setValue(coordinates)
    }

    @Test
    fun `another town never has the old one's weather, and Reset leaves none`() {
        service()
        live("Town A", "11.0,1.0")
        holder.refreshIfStale()
        waitFor("Town A's") { row.weather?.temperatureC == 11.0 }
        live("Town B", "22.0,2.0")
        waitFor("Town A's to go") { row.weather == null }
        assertEquals("Town B", row.placeName)
        holder.refreshIfStale()
        waitFor("Town B's") { row.weather?.temperatureC == 22.0 }
        live("", "")
        waitFor("none") { row.weather == null && row.placeName.isEmpty() }
    }

    @Test
    fun `however often the feed is opened, one request in half an hour`() {
        val web = service()
        live("Town A", "11.0,1.0")
        repeat(5) { holder.refreshIfStale() }
        waitFor("the weather") { row.weather != null }
        repeat(3) {
            // What comes next, sunset or sunrise, is looked at again all the same.
            val before = row
            Thread.sleep(5)
            holder.refreshIfStale()
            waitFor("the row to be looked at again") { row != before }
        }
        Thread.sleep(300)
        assertEquals(1, web.asked.size)
    }

    /** A phone that has just started has no network yet when the launcher connects. */
    @Test
    fun `a request that failed is sent again, and the town is known meanwhile`() {
        val web = service { it > 1 }
        live("Town A", "11.0,1.0")
        holder.refreshIfStale()
        waitFor("the first request") { web.asked.size == 1 }
        waitFor("the town") { row.placeName == "Town A" }
        assertEquals(null, row.weather)
        // The next one goes five seconds later.
        Thread.sleep(3_000)
        waitFor("the second one's weather") { row.weather != null }
    }
}

/** What the row itself says. */
class GlanceRowTest : WithPages() {
    private var state by mutableStateOf(GlanceState(enabled = true))

    @Test
    fun `it says what is missing, a place or its weather`() {
        show { GlanceRow(state, onSetLocation = {}) }
        assertTrue("${texts()}", s(R.string.glance_set_location) in texts())
        state = state.copy(placeName = "Town A, Somewhere")
        compose.waitForIdle()
        assertEquals(listOf(s(R.string.weather_unknown), "-", "Town A", s(R.string.glance_read_today), "0"), texts())
    }

    @Test
    fun `after sunset it is sunrise that comes next, once the feed is opened again`() {
        val now = LocalDateTime.now(ZoneOffset.UTC)
        val weather = GlanceWeather(
            place = "Town A", temperatureC = 11.0, weatherCode = 1, utcOffsetSeconds = 0,
            sunrises = listOf("${now.plusHours(14)}"), sunsets = listOf("${now.plusSeconds(3)}", "${now.plusHours(24)}"),
            fetchedAt = System.currentTimeMillis(),
        )
        state = GlanceState(enabled = true, placeName = "Town A", weather = weather, openedAt = 1)
        show { GlanceRow(state, onSetLocation = {}) }
        assertTrue("${texts()}", s(R.string.glance_sunset) in texts())
        Thread.sleep(3_200)
        state = state.copy(openedAt = 2)
        compose.waitForIdle()
        assertTrue("${texts()}", s(R.string.glance_sunrise) in texts())
    }
}

/** The row on the app's own feed. */
class GlanceOnTheFeedTest : WithFeed() {
    @Test
    fun `the weather is asked for when Whisper is back in view`() {
        weatherService().use {
            prefs.glanceEnabled.setValue(true)
            show { ArticleListPage() }
            wait("the row") { s(R.string.glance_set_location) in texts() }
            compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
            prefs.glancePlaceName.setValue("Town A")
            prefs.glancePlaceCoords.setValue("11.0,1.0")
            compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
            wait("the weather") { "11°" in texts() }
        }
    }
}
