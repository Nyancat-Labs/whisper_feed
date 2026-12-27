package com.saulhdev.feeder

import android.app.Application
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.SuccessResult
import com.saulhdev.feeder.data.db.models.Article
import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.data.db.models.FeedItem
import com.saulhdev.feeder.ui.overlay.ArticleMosaicTile
import com.saulhdev.feeder.ui.overlay.FeedEmphasis
import com.saulhdev.feeder.ui.overlay.feedEmphasisFor
import com.saulhdev.feeder.ui.overlay.levelBeforeLeads
import com.saulhdev.feeder.ui.overlay.mosaicTileHeight
import com.saulhdev.feeder.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.net.URL
import kotlin.math.abs
import kotlin.time.Instant

/**
 * Mosaic drawn, and the empty space above its wide articles measured (GitHub
 * #42, Szept 1081): a feed almost without pictures, mixed with others.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w411dp-h16000dp-mdpi")
class MosaicLevelTest {
    @get:Rule
    val compose = createComposeRule()

    private val now = System.currentTimeMillis()
    private val words = "council reveals plans for new harbour bridge after months of delay as researchers find older galaxy than expected".split(' ')

    private fun mixed(seed: Long): List<FeedItem> {
        val r = java.util.Random(seed)
        fun title(from: Int, to: Int) = List(from + r.nextInt(to - from + 1)) { words[r.nextInt(words.size)] }.joinToString(" ")
        fun item(id: String, feed: Long, title: String, picture: Boolean, minutes: Int) = FeedItem(
            Article(
                uuid = id, title = title, imageUrl = if (picture) "https://example.org/$id.jpg" else null,
                description = "Some words of summary.", primarySortTime = Instant.fromEpochMilliseconds(now - minutes * 60_000L),
            ),
            Feed(id = feed, title = "Source $feed", url = URL("https://example.org/$feed")),
        )
        return (0 until 50).flatMap { i ->
            listOf(
                item("plain$i", 1, title(3, 11) + "...", i % 7 == 2, 2 * i),
                item("other$i", 2L + i % 12, title(5, 13), true, 2 * i + 1),
            )
        }
    }

    @After
    fun ownLoader() = Coil.reset()

    private fun draw(items: List<FeedItem>, sizes: List<FeedEmphasis>): Map<Int, Rect> {
        Coil.setImageLoader(ImageLoader.Builder(ApplicationProvider.getApplicationContext()).components {
            add(Interceptor { SuccessResult(ColorDrawable(0xFF7A9CC6.toInt()), it.request, DataSource.MEMORY) })
        }.build())
        val at = HashMap<Int, Rect>()
        compose.setContent {
            AppTheme(mode = "light", dynamicColor = false, pureBlack = false, fontPref = "inter") {
                LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(2), Modifier.fillMaxSize()) {
                    itemsIndexed(items, span = { i, _ ->
                        if (sizes[i] == FeedEmphasis.Large) StaggeredGridItemSpan.FullLine else StaggeredGridItemSpan.SingleLane
                    }) { i, item ->
                        ArticleMosaicTile(
                            item, {}, {}, Modifier.onGloballyPositioned { at[i] = it.boundsInRoot() },
                            menu = { IconButton({}) { Text("⋮") } }, size = sizes[i],
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals("all drawn", items.size, at.size)
        return at
    }

    private fun check(seed: Long) {
        val all = mixed(seed)
        val sizes = feedEmphasisFor(all, emptyMap(), now)
        val order = levelBeforeLeads(all, sizes, 2)
        val items = order.map { all[it] }
        val size = order.map { sizes[it] }
        val at = draw(items, size)

        val wrong = items.indices.filter { size[it] != FeedEmphasis.Large }
            .groupBy({ items[it].imageUrl != null }, { mosaicTileHeight(items[it], size[it]) - at.getValue(it).height })
        val gaps = items.indices.filter { size[it] == FeedEmphasis.Large && it > 0 }.map { lead ->
            val ends = FloatArray(2)
            for (i in 0 until lead) {
                val tile = at.getValue(i)
                if (size[i] == FeedEmphasis.Large) ends.fill(tile.bottom) else (if (tile.left < 200) 0 else 1).let { ends[it] = maxOf(ends[it], tile.bottom) }
            }
            at.getValue(lead).top - ends.min()
        }
        val seen = wrong.map { (picture, by) ->
            "picture $picture: ${by.average()} on average, off by ${by.map { abs(it) }.average()}, right ${by.count { abs(it) < 8 }}/${by.size}"
        }.toString() + " gaps $gaps, ${gaps.average()} on average, ${gaps.count { it > 80 }} over 80"
        println("MOSAIC $seed $seen")
        wrong.values.forEach { by -> assertTrue(seen, abs(by.average()) < 8 && by.map { abs(it) }.average() < 10) }
        assertTrue(seen, gaps.average() < 40)
    }

    @Test
    fun `the heights it goes by are the tiles' own, and the gaps stay small`() = check(3)

    @Test
    fun `the same with other headlines`() = check(11)

    @Test
    fun `and once more`() = check(14)
}
