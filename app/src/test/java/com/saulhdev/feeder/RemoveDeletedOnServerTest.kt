package com.saulhdev.feeder

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.saulhdev.feeder.manager.sync.greader.GoogleReaderState
import com.saulhdev.feeder.manager.sync.greader.MissingFeed
import com.saulhdev.feeder.manager.sync.greader.MissingKind
import com.saulhdev.feeder.manager.sync.greader.planSubscriptions
import com.saulhdev.feeder.manager.sync.greader.rememberAfter
import com.saulhdev.feeder.manager.sync.greader.removableHere
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

private const val STATE_FILE = "greader_state"

/**
 * GitHub #14 / Szept 417: feeds removed on the sync server can be removed
 * here too, but only when the reader ticks them on the account screen. A sync
 * still never applies a removal from the server by itself.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RemoveDeletedOnServerTest {

    private val gone = MissingFeed("Gone there", MissingKind.REMOVED_THERE, feedId = 7)
    private val refused = MissingFeed("Refused", MissingKind.REFUSED, 403, feedId = 8)
    private val noWrite = MissingFeed("No write", MissingKind.NO_WRITE, feedId = 9)
    private val oldEntry = MissingFeed("Kept by an older version", MissingKind.REMOVED_THERE)

    @Test
    fun `only feeds removed on the server, with an id, are offered`() {
        assertEquals(listOf(gone), removableHere(listOf(gone, refused, noWrite, oldEntry), serverFeeds = 40))
    }

    @Test
    fun `an empty answer from the server offers nothing`() {
        // An empty or failed answer makes every feed look removed there.
        assertEquals(emptyList<MissingFeed>(), removableHere(listOf(gone), serverFeeds = 0))
    }

    @Test
    fun `the feed id survives being stored`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        GoogleReaderState.setNotOnServer(context, listOf(gone, refused))
        val read = GoogleReaderState.notOnServer(context)
        assertEquals(setOf(gone, refused), read.toSet())
    }

    @Test
    fun `an entry stored without an id reads back with none`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        // What 1.0.8 wrote: title, kind, status.
        context.getSharedPreferences(STATE_FILE, 0).edit()
            .putStringSet("not_on_server_v2", setOf("Old\tREMOVED_THERE\t0")).commit()
        val read = GoogleReaderState.notOnServer(context).single()
        assertEquals(0L, read.feedId)
        assertTrue(removableHere(listOf(read), serverFeeds = 10).isEmpty())
    }

    @Test
    fun `removing one here after the server dropped it sends nothing and forgets it`() {
        val x = "example.org/gone"
        val y = "example.org/kept"
        // Last sync: both here, both once on the server; the server has since dropped x.
        val lastLocal = setOf(x, y)
        val ever = setOf(x, y)
        val server = setOf(y)
        // The reader ticks x on the account screen: it is no longer here.
        val local = setOf(y)
        val plan = planSubscriptions(local, server, lastLocal, ever)
        assertTrue(plan.subscribe.isEmpty())
        assertTrue(plan.unsubscribe.isEmpty())
        assertTrue(plan.addLocal.isEmpty())
        val (nextLocal, nextEver) = rememberAfter(plan, local, server, lastLocal, ever, emptySet(), emptySet())
        assertEquals(setOf(y), nextLocal)
        assertEquals(setOf(y), nextEver)
    }

    @Test
    fun `kept here, a feed dropped on the server is never removed by a sync`() {
        val x = "example.org/gone"
        val plan = planSubscriptions(setOf(x), emptySet(), setOf(x), setOf(x))
        assertTrue(plan.subscribe.isEmpty())
        assertTrue(plan.unsubscribe.isEmpty())
        assertTrue(plan.addLocal.isEmpty())
    }

    @Test
    fun `the account screen removes by the usual rule and only what was ticked`() {
        val vm = File("src/main/java/com/saulhdev/feeder/viewmodels/AccountViewModel.kt").readText()
        val body = vm.substringAfter("fun removeHere(").substringBefore("fun signOut")
        // deleteSources: the usual rule, saved articles stay.
        assertTrue(body.contains("sources.deleteSources(feedIds)"))
        val page = File("src/main/java/com/saulhdev/feeder/ui/pages/AccountPage.kt").readText()
        assertTrue(page.contains("RemoveHere(removableHere(notOnServer, tally.serverFeeds), onRemoveHere)"))
        // Nothing is removed without the dialog's confirm.
        val dialog = page.substringAfter("private fun RemoveHere(").substringBefore("private fun TallyLine")
        assertTrue(dialog.contains("onClick = { asking = false; onRemove(ticked) }"))
    }

    @Test
    fun `a sign-in starts from nothing, so another account's feeds are never offered`() {
        val account = File("src/main/java/com/saulhdev/feeder/data/content/SyncAccount.kt").readText()
        val signIn = account.substringAfter("fun signIn(").substringBefore("fun signOut")
        assertTrue(signIn.contains("GoogleReaderState.clear(appContext)"))
    }
}
