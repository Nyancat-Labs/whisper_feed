package com.saulhdev.feeder

import android.app.Application
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.saulhdev.feeder.ui.overlay.FeedScrolls
import com.saulhdev.feeder.ui.overlay.StartListsAtTop
import com.saulhdev.feeder.ui.overlay.rememberFeedScrolls
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Where the feed, a source, a search and Saved each stand (Szept 1002). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class FeedScrollTest {
    @get:Rule
    val compose = createComposeRule()

    private val restore by lazy { StateRestorationTester(compose) }
    private lateinit var scrolls: FeedScrolls
    private var isGrid by mutableStateOf(false)
    private var saved by mutableStateOf(false)
    private var source by mutableStateOf<String?>(null)
    private var query by mutableStateOf("")
    private var typed by mutableStateOf("")
    private var category by mutableStateOf(emptySet<String>())

    private var gridCard by mutableStateOf(100.dp)
    private var turnOnRestore = false

    @Before
    fun show() {
        restore.setContent {
            remember { turnOnRestore.also { if (it) isGrid = true } }
            scrolls = rememberFeedScrolls(isGrid)
            StartListsAtTop(scrolls, saved, source, query, typed, category)
            val place = scrolls.of(saved, source, query)
            if (isGrid) LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(2), state = place.grid) {
                items(100) { Text("$it", Modifier.height(gridCard)) }
            } else LazyColumn(state = place.list) {
                items(100) { Text("$it", Modifier.height(100.dp)) }
            }
        }
    }

    private var at: Int
        get() = compose.runOnIdle {
            val place = scrolls.of(saved, source, query)
            if (isGrid) place.grid.firstVisibleItemIndex else place.list.firstVisibleItemIndex
        }
        set(index) {
            compose.runOnIdle {
                val place = scrolls.of(saved, source, query)
                if (isGrid) place.grid.requestScrollToItem(index) else place.list.requestScrollToItem(index)
            }
            compose.waitForIdle()
        }

    @Test
    fun `each has its own place, and the next search and source start at the top`() {
        at = 40
        typed = "rain"; query = "rain"
        assertEquals("a search", 0, at)
        at = 20
        source = "1"; query = ""
        assertEquals("a source tapped among its results", 0, at)
        at = 10
        source = null; query = "rain"
        assertEquals("the results as they were", 20, at)
        typed = "rainbow"; query = "rainbow"
        assertEquals("another search", 0, at)
        at = 20
        saved = true
        assertEquals("the same words in Saved", 0, at)
        at = 20
        typed = ""; query = ""
        assertEquals("Saved", 0, at)
        at = 30
        saved = false
        assertEquals("the feed as it was", 40, at)
        source = "2"
        assertEquals("another source", 0, at)
        source = null; typed = "rainbow"; query = "rainbow"
        assertEquals("a search typed again", 0, at)
        typed = ""; query = ""; saved = true
        assertEquals("Saved as it was", 30, at)
    }

    /** Closing Saved ends its chip: what was on screen then is somewhere else in the longer list. */
    @Test
    fun `Saved starts at its top for a category, and for all of it again`() {
        at = 40
        saved = true
        at = 30
        category = setOf("News")
        assertEquals("one category", 0, at)
        at = 20
        saved = false; source = "1"
        assertEquals("a source of it", 0, at)
        saved = true; source = null
        assertEquals("the same category on the way back", 20, at)
        saved = false
        category = emptySet()
        assertEquals("the feed as it was", 40, at)
        saved = true
        assertEquals("all of it again", 0, at)
        at = 10
        saved = false; saved = true
        assertEquals("and the same again as it was", 10, at)
    }

    @Test
    fun `the place goes along between one column and several, the top too`() {
        at = 40
        isGrid = true
        assertEquals(40, at)
        at = 0
        isGrid = false
        assertEquals("up in the grid is up in the column", 0, at)
        source = "1"
        at = 30
        isGrid = true
        assertEquals("one source's as well", 30, at)
        source = null
        assertEquals(0, at)
    }

    /** Szept 1092: it went to the top of the card. The grid's are half as high here. */
    @Test
    fun `as much of the card stays above the top when the phone turns`() {
        gridCard = 50.dp
        compose.runOnIdle { scrolls.feed.list.requestScrollToItem(40, 60) }
        compose.waitForIdle()
        val share = compose.runOnIdle { scrolls.feed.share(false)!! }
        isGrid = true
        assertEquals(40, at)
        assertEquals("in the grid", share, compose.runOnIdle { scrolls.feed.share(true)!! }, 0.03f)
        isGrid = false
        assertEquals(40, at)
        assertEquals("and back", share, compose.runOnIdle { scrolls.feed.share(false)!! }, 0.03f)
        // The turn starts the page anew: the grid had never been drawn.
        turnOnRestore = true
        restore.emulateSavedInstanceStateRestore()
        assertEquals(40, at)
        assertEquals("after a new start", share, compose.runOnIdle { scrolls.feed.share(true)!! }, 0.03f)
    }

    /** Back from Settings on a wide screen, the feed went where the column had once been. */
    @Test
    fun `coming back is not a change of container`() {
        at = 40
        isGrid = true
        at = 10
        typed = "rain"; query = "rain"
        at = 20
        restore.emulateSavedInstanceStateRestore()
        assertEquals("the search as it was", 20, at)
        typed = ""; query = ""
        assertEquals("the feed as it was", 10, at)
    }
}
