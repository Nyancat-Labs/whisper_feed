package com.saulhdev.feeder

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.saulhdev.feeder.data.db.models.Article
import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.data.db.models.FeedItem
import com.saulhdev.feeder.ui.overlay.FeedArticleItem
import com.saulhdev.feeder.ui.theme.AppTheme
import com.saulhdev.feeder.utils.LAYOUT_CARDS
import com.saulhdev.feeder.utils.LAYOUT_LIST
import com.saulhdev.feeder.utils.LAYOUT_LIST_PICTURES
import com.saulhdev.feeder.utils.LAYOUT_MAGAZINE
import com.saulhdev.feeder.utils.LAYOUT_MOSAIC
import kotlin.time.Instant
import androidx.room.Room
import com.saulhdev.feeder.data.db.NeoFeedDb
import com.saulhdev.feeder.data.repository.ArticleRepository
import org.koin.dsl.module
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RuntimeEnvironment
import com.saulhdev.feeder.data.content.FeedPreferences
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.net.URL

/**
 * Read and skipped, told apart (Szept 832): in each layout, four of the same
 * article: unread, read (muted headline), from a skipped source (card faded),
 * and both. Read with Fade chosen; no pictures, so nothing is fetched.
 *
 *   ./gradlew recordRoborazziDebug   saves new pictures
 *   ./gradlew verifyRoborazziDebug   fails if one changed
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w400dp-h900dp-xhdpi")
class ReadAndSkippedPictureTest {

    @get:Rule
    val compose = createComposeRule()

    private val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), NeoFeedDb::class.java)
        .allowMainThreadQueries().build()

    // The card's menu reads the settings and reading habits (why an article
    // sits where it does), so it needs them, empty.
    @Before
    fun koin() {
        startKoin {
            androidContext(RuntimeEnvironment.getApplication())
            modules(FeedPreferences.prefsModule, module { single { ArticleRepository(db) } })
        }
    }

    // The in-memory database isn't closed: @After runs before the compose rule
    // takes the cards down, and a card's menu query still running then failed
    // with "re-open an already-closed object". It goes with the test.
    @After
    fun noKoin() {
        stopKoin()
    }

    // Relative to the real clock: the card shows the article's age, so a fixed date
    // changed the pictures every hour. 90 minutes ago always reads "1h".
    private val at = Instant.fromEpochMilliseconds(System.currentTimeMillis() - 90 * 60_000)

    private fun item(id: String, read: Boolean) = FeedItem(
        article = Article(
            uuid = id,
            title = "Storm Darragh brings red warnings to the west coast",
            description = "Met Éireann has issued its highest warning level as gusts reach 130 km/h.",
            primarySortTime = at,
            readAt = if (read) 1L else 0L,
        ),
        feed = Feed(id = 1, title = "The Irish Times", tag = "News", url = URL("https://news.example.org/feed")),
    )

    private fun picture(layout: String, dark: Boolean) {
        compose.setContent {
            AppTheme(mode = if (dark) "dark" else "light", dynamicColor = false, pureBlack = false, fontPref = "inter") {
                Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
                    listOf(false to false, true to false, false to true, true to true).forEachIndexed { i, (read, skipped) ->
                        FeedArticleItem(
                            item = item("a$i", read),
                            // Past the lead, so every row has the layout's ordinary shape.
                            index = 5 + i,
                            onClick = {},
                            onBookmark = {},
                            onShare = {},
                            layout = layout,
                            dimRead = true,
                            dimSource = skipped,
                        )
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage(
            "src/test/screenshots/read-skipped-$layout-${if (dark) "dark" else "light"}.png",
        )
    }

    @Test fun `cards, light`() = picture(LAYOUT_CARDS, dark = false)
    @Test fun `cards, dark`() = picture(LAYOUT_CARDS, dark = true)
    @Test fun `magazine, light`() = picture(LAYOUT_MAGAZINE, dark = false)
    @Test fun `magazine, dark`() = picture(LAYOUT_MAGAZINE, dark = true)
    @Test fun `mosaic, light`() = picture(LAYOUT_MOSAIC, dark = false)
    @Test fun `mosaic, dark`() = picture(LAYOUT_MOSAIC, dark = true)
    @Test fun `list, light`() = picture(LAYOUT_LIST, dark = false)
    @Test fun `list, dark`() = picture(LAYOUT_LIST, dark = true)
    @Test fun `list with pictures, light`() = picture(LAYOUT_LIST_PICTURES, dark = false)
    @Test fun `list with pictures, dark`() = picture(LAYOUT_LIST_PICTURES, dark = true)
}
