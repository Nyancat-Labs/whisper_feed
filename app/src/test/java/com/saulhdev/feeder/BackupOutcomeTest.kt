package com.saulhdev.feeder

import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.core.app.ActivityOptionsCompat
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkQuery
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.manager.backup.BackupStore
import com.saulhdev.feeder.manager.backup.BackupStore.Part
import com.saulhdev.feeder.manager.backup.BackupStore.Result
import com.saulhdev.feeder.manager.backup.BackupWork
import com.saulhdev.feeder.manager.models.exportBookmarks
import com.saulhdev.feeder.manager.models.exportOpml
import com.saulhdev.feeder.ui.pages.BackupPage
import com.saulhdev.feeder.ui.pages.OnboardingPage
import com.saulhdev.feeder.ui.pages.outcomeText
import com.saulhdev.feeder.utils.ApplicationCoroutineScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.robolectric.shadows.ShadowToast

/**
 * Szept 1003: a new reader's first sync was never asked for; a backup, a
 * restore or an import stopped when its page was left; and one that failed
 * was reported as done.
 */
class BackupOutcomeTest : WithPages() {
    private val folder by lazy { FakeFolder.open() }
    private val store by lazy { get<BackupStore>() }

    /** Answers a picker at once with [picked]. */
    private class Picker(private val picked: Uri) : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(code: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                @Suppress("UNCHECKED_CAST")
                dispatchResult(code, picked as O)
            }
        }
    }

    @Composable
    private fun Picking(uri: Uri, content: @Composable () -> Unit) =
        CompositionLocalProvider(LocalActivityResultRegistryOwner provides Picker(uri), content = content)

    private fun press(text: String) {
        val list = compose.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes()
        if (list.isNotEmpty() && text !in texts()) compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
        compose.onNodeWithText(text).performClick()
        compose.waitForIdle()
    }

    private fun welcome(uri: Uri? = null, onDone: () -> Unit) {
        var done by mutableStateOf(false)
        compose.setContent {
            Picking(uri ?: Uri.EMPTY) {
                App { if (done) Text("feed") else OnboardingPage { done = true; onDone() } }
            }
        }
        repeat(2) { press(s(R.string.tour_next)) }
        press(s(R.string.onboarding_get_started))
    }

    private fun work() = WorkManager.getInstance(context)
        .getWorkInfos(WorkQuery.fromStates(WorkInfo.State.entries)).get()

    private fun backUp() = runBlocking { store.backUp(folder.uri) }

    /** Off the main thread, which the messages it shows need. */
    private fun aside(work: suspend () -> Unit) {
        val job = get<ApplicationCoroutineScope>().launch { work() }
        waitFor("the work") { job.isCompleted }
    }

    @Test
    fun `the first sync is asked for once the welcome screens have closed`() {
        welcome {}
        press(texts().first { it.startsWith(context.resources.getQuantityString(R.plurals.starter_add, 5, 5).substringBefore("5").trim()) })
        waitForText("feed")
        waitFor("the first sync") { work().isNotEmpty() }
        assertTrue(strings("SELECT count(*) FROM Feeds").first().toInt() > 0)
    }

    @Test
    fun `a restore on the welcome screens closes them once the sources are back`() {
        feed(1, url = "https://example.org/one")
        assertTrue(backUp() is Result.Written)
        sql("DELETE FROM Feeds")
        welcome(folder.uri) {}
        press(s(R.string.starter_restore))
        waitForText("feed")
        assertEquals(listOf("https://example.org/one"), strings("SELECT url FROM Feeds"))
        assertEquals(folder.uri.toString(), runBlocking { prefs.backupFolder.getValue() })
        assertTrue(prefs.onboardingSeen.getValue())
        waitFor("the first sync") { work().isNotEmpty() }
    }

    @Test
    fun `a restore that failed leaves the welcome screens open and says so`() {
        folder["whisper-subscriptions.opml"] = "not a list of sources"
        var done = false
        welcome(folder.uri) { done = true }
        press(s(R.string.starter_restore))
        waitFor("a message") { ShadowToast.getTextOfLatestToast() != null }
        assertEquals(s(R.string.backup_read_failed), ShadowToast.getTextOfLatestToast())
        compose.waitForIdle()
        assertFalse(done)
        assertFalse(prefs.onboardingSeen.getValue())
        assertEquals("", runBlocking { prefs.backupFolder.getValue() })
        assertTrue(texts().contains(s(R.string.starter_restore)))
    }

    @Test
    fun `what to restore stays as ticked when the phone is turned`() {
        val turning = StateRestorationTester(compose)
        turning.setContent { App { BackupPage() } }
        press(s(R.string.backup_restore_button))
        press(s(R.string.backup_part_settings))
        val ticked = ticks()
        assertEquals(listOf(true, true, false), ticked)
        turning.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals(ticked, ticks())
    }

    private fun ticks() = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState))
        .fetchSemanticsNodes().filter { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any {
                it.text in setOf(s(R.string.backup_part_sources), s(R.string.backup_part_saved), s(R.string.backup_part_settings))
            } == true
        }.map { it.config[SemanticsProperties.ToggleableState] == ToggleableState.On }

    @Test
    fun `work goes on when its page is left, and says what came of it`() {
        val gate = CompletableDeferred<Unit>()
        var finished = false
        show { BackupPage() }
        val work = get<BackupWork>()
        work.start { "Said on the page" }
        waitForText("Said on the page")
        assertNull(ShadowToast.getLatestToast())
        val job = work.start {
            gate.await()
            finished = true
            "Said over the next page"
        }
        closePages()
        gate.complete(Unit)
        waitFor("the work") { job.isCompleted }
        assertTrue(finished)
        assertEquals("Said over the next page", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun `a second piece of work waits for the first`() {
        val gate = CompletableDeferred<Unit>()
        val order = java.util.Collections.synchronizedList(mutableListOf<String>())
        val work = get<BackupWork>()
        val restore = work.start { gate.await(); order += "restore"; null }
        waitFor("the restore to begin") { work.busy.value }
        val backup = work.start { order += "backup"; null }
        Thread.sleep(100)
        assertEquals(emptyList<String>(), order)
        gate.complete(Unit)
        waitFor("both") { restore.isCompleted && backup.isCompleted }
        assertEquals(listOf("restore", "backup"), order)
        assertFalse(work.busy.value)
    }

    @Test
    fun `a backup that can't be written says so and keeps the one before it`() {
        assumeTrue(FakeFolder.canFill)
        feed(1, title = "One")
        assertTrue(backUp() is Result.Written)
        val good = folder["whisper-subscriptions.opml"]
        assertTrue(good, good!!.contains("One"))
        val names = folder.names

        feed(2, title = "Two")
        folder.full = true
        val outcome = backUp()
        assertTrue(outcome.toString(), outcome is Result.Failed)
        assertEquals(s(R.string.backup_write_failed), outcomeText(outcome, context, R.string.backup_write_failed))
        assertEquals(good, folder["whisper-subscriptions.opml"])
        assertEquals(names, folder.names)

        folder.full = false
        assertTrue(backUp() is Result.Written)
        assertTrue(folder["whisper-subscriptions.opml"]!!.contains("Two"))
        assertEquals(good, folder["whisper-subscriptions.previous.opml"])
    }

    @Test
    fun `an export that can't be written says so`() {
        assumeTrue(FakeFolder.canFill)
        feed(1)
        folder["mine.opml"] = ""
        folder.full = true
        assertTrue(runBlocking { store.exportSources(folder.uri("mine.opml")) } is Result.Failed)
        aside { context.contentResolver.exportBookmarks(context, folder.uri("mine.opml"), emptyList()) }
        assertTrue(ShadowToast.showedToast(s(R.string.failed_to_export_bookmarks)))
    }

    @Test
    fun `an export over a longer file leaves nothing of it`() {
        feed(1)
        val all = runBlocking { get<SourcesRepository>().getAllSubscriptions() }
        folder["mine.opml"] = "x".repeat(20_000)
        aside { context.contentResolver.exportOpml(folder.uri("mine.opml"), mapOf("" to all)) }
        assertTrue(folder["mine.opml"]!!.trimEnd().endsWith("</opml>"))
        folder["mine.json"] = "x".repeat(20_000)
        aside { context.contentResolver.exportBookmarks(context, folder.uri("mine.json"), emptyList()) }
        assertTrue(folder["mine.json"]!!.trimEnd().endsWith("}"))
    }

    @Test
    fun `a restore says which part could not be read`() {
        feed(1, url = "https://example.org/one")
        assertTrue(backUp() is Result.Written)
        sql("DELETE FROM Feeds")
        folder["whisper-settings.json"] = folder["whisper-settings.json"]!!.let { it.take(it.length / 2) }
        val outcome = runBlocking { store.restoreFolder(folder.uri) }
        assertEquals(setOf(Part.SETTINGS), (outcome as Result.FolderRestored).unread)
        assertEquals(1, outcome.feeds)
        val said = outcomeText(outcome, context, R.string.backup_read_failed)!!
        assertTrue(said, said.endsWith("\n" + context.getString(R.string.backup_part_unread, s(R.string.backup_part_settings))))
        assertFalse(said, said.contains(context.resources.getQuantityString(R.plurals.backup_folder_settings, 0, 0)))
    }

    @Test
    fun `a photo is not a list of sources`() {
        folder["whisper-subscriptions.opml"] = "\u0089PNG and the rest of a picture"
        assertTrue(runBlocking { store.restore(folder.uri("whisper-subscriptions.opml")) } is Result.Failed)
        assertTrue(runBlocking { store.restoreFolder(folder.uri) } is Result.Failed)
        // One without a single source in it is still one.
        folder["whisper-subscriptions.opml"] = """<?xml version="1.0"?><opml version="1.1"><head/><body/></opml>"""
        assertEquals(Result.Restored(0, 0), runBlocking { store.restore(folder.uri("whisper-subscriptions.opml")) })
    }
}
