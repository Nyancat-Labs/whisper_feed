package com.saulhdev.feeder

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.saulhdev.feeder.data.FeedLibrary
import com.saulhdev.feeder.data.LibraryFeed
import com.saulhdev.feeder.data.content.SyncAccount
import com.saulhdev.feeder.data.db.ID_ALL
import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.manager.sync.oneTimeSyncName
import com.saulhdev.feeder.ui.pages.AccountPage
import com.saulhdev.feeder.viewmodels.AccountViewModel
import com.saulhdev.feeder.viewmodels.SearchResult
import com.saulhdev.feeder.viewmodels.SourceListViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URL

/** Szept 1142: a source the reader added waited for the next scheduled sync. */
class AddedSourceFetchTest : WithAppData() {
    private val sources get() = get<SourcesRepository>()

    private fun asked(feedId: Long): List<WorkInfo> =
        WorkManager.getInstance(context).getWorkInfosForUniqueWork(oneTimeSyncName(feedId)).get()

    private fun source(id: Long) = Feed(title = "Source $id", url = URL("https://example.org/$id"))

    private fun ids() = strings("SELECT id FROM Feeds ORDER BY id").map { it.toLong() }

    @Test
    fun `a source added by its address is fetched at once, on mobile data too`() {
        assertTrue("the setting as it comes", prefs.syncOnlyOnWifi.getValue())
        get<SourceListViewModel>().addFeed(
            SearchResult(title = "A site", url = "https://example.org/feed", description = "", isError = false)
        )
        waitFor("the source") { ids().isNotEmpty() }
        waitFor("its fetch") { asked(ids().single()).isNotEmpty() }
        assertEquals(NetworkType.CONNECTED, asked(ids().single()).single().constraints.requiredNetworkType)
        assertTrue("the others are left alone", asked(ID_ALL).isEmpty())
    }

    @Test
    fun `each of several added one after the other is fetched`() {
        runBlocking { (1L..3L).forEach { sources.insertSource(source(it)) } }
        assertEquals(3, ids().size)
        ids().forEach { assertEquals(1, asked(it).size) }
    }

    @Test
    fun `one already there asks for nothing`() {
        feed(1)
        runBlocking { sources.insertSource(source(1)); sources.insertSources(listOf(source(1))) }
        assertTrue(asked(1).isEmpty() && asked(ID_ALL).isEmpty())
    }

    @Test
    fun `a library pack is one sync for all of it`() {
        val pack = (1..4).map { LibraryFeed(title = "Source $it", url = "https://example.org/$it", category = "News") }
        assertEquals(4, runBlocking { FeedLibrary.subscribe(sources, pack) })
        assertEquals(1, asked(ID_ALL).size)
        assertEquals(NetworkType.CONNECTED, asked(ID_ALL).single().constraints.requiredNetworkType)
        assertTrue(ids().all { asked(it).isEmpty() })
    }

    @Test
    fun `a sync that adds a source asks for no other`() {
        runBlocking { sources.insertSource(source(1), fetch = false); sources.insertSources(listOf(source(2), source(3)), fetch = false) }
        assertTrue((ids() + ID_ALL).all { asked(it).isEmpty() })
    }
}

/** Szept 1143: after Sign out the first letter of a new address went on to the login. */
class AddressAfterSignOutTest : WithPages() {
    @After
    fun leave() = get<SyncAccount>().signOut()

    @Test
    fun `after signing out on the page, an address can be typed letter by letter`() {
        get<SyncAccount>().signIn("https://example.org/api/greader.php", "reader", "token")
        show { AccountPage(get<AccountViewModel>()) }
        waitForText(s(R.string.account_sign_out))
        compose.onNodeWithText(s(R.string.account_sign_out)).performClick()
        waitForText(s(R.string.account_step_server))
        val typed = "http://192.0.2.7"
        typed.forEach {
            compose.onNode(hasSetTextAction()).performTextInput("$it")
            compose.waitForIdle()
            assertTrue("${texts()}", s(R.string.account_step_server) in texts())
        }
        val field = compose.onNode(hasSetTextAction()).fetchSemanticsNode()
        assertEquals(typed, field.config[SemanticsProperties.EditableText].text)
        compose.onNodeWithText(s(R.string.account_next)).performClick()
        waitForText(s(R.string.account_step_login))
    }
}
