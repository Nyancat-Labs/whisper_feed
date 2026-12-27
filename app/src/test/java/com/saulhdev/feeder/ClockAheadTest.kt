package com.saulhdev.feeder

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.saulhdev.feeder.manager.sync.SyncWatchdog
import com.saulhdev.feeder.manager.sync.nextRunTooFar
import com.saulhdev.feeder.manager.sync.waitingWork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.TimeUnit

/** After the clock was ahead, nothing synced until that time came (Szept 1093). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ClockAheadTest {
    class Nothing(context: Context, params: WorkerParameters) : Worker(context, params) {
        override fun doWork() = Result.success()
    }

    private var ahead = 0L
    private lateinit var workManager: WorkManager

    @Before
    fun start() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setExecutor(SynchronousExecutor()).setClock { System.currentTimeMillis() + ahead }.build(),
        )
        workManager = WorkManager.getInstance(context)
    }

    private fun every2Hours(policy: ExistingPeriodicWorkPolicy) = workManager.enqueueUniquePeriodicWork(
        "sync", policy,
        PeriodicWorkRequestBuilder<Nothing>(2, TimeUnit.HOURS).setInitialDelay(2, TimeUnit.HOURS).build(),
    ).result.get()

    private fun tooFar(name: String = "sync") = nextRunTooFar(waitingWork(workManager, name)!!)

    @Test
    fun `a run planned by a clock that was ahead is planned again`() {
        ahead = TimeUnit.HOURS.toMillis(7)
        every2Hours(ExistingPeriodicWorkPolicy.KEEP)
        ahead = 0
        assertTrue(tooFar())
        every2Hours(ExistingPeriodicWorkPolicy.UPDATE)
        assertTrue("UPDATE keeps the wrong time", tooFar())
        every2Hours(ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE)
        assertFalse(tooFar())
    }

    @Test
    fun `a plan by the right clock, or one a minute out, is left alone`() {
        ahead = TimeUnit.MINUTES.toMillis(1)
        every2Hours(ExistingPeriodicWorkPolicy.KEEP)
        assertFalse(tooFar())
        ahead = -TimeUnit.HOURS.toMillis(7)
        every2Hours(ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE)
        assertFalse("late is not too far", tooFar())
    }

    @Test
    fun `the check on syncing is planned again too, and otherwise kept`() {
        ahead = TimeUnit.HOURS.toMillis(24)
        SyncWatchdog.schedule(workManager)
        val wrong = waitingWork(workManager, "sync_watchdog")
        ahead = 0
        // Run at once by the test's own scheduler, or waiting for a wrong time: never the latter after this.
        SyncWatchdog.schedule(workManager)
        assertFalse(waitingWork(workManager, "sync_watchdog")?.let { nextRunTooFar(it) } ?: false)
        val kept = waitingWork(workManager, "sync_watchdog")?.id
        SyncWatchdog.schedule(workManager)
        assertEquals(kept, waitingWork(workManager, "sync_watchdog")?.id)
        assertTrue(wrong != null)
    }

    @Test
    fun `Android tells Whisper when the clock is changed`() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val receiver = manifest.substringAfter(".manager.sync.ClockChangedReceiver").substringBefore("</receiver>")
        assertTrue(receiver.contains("android:exported=\"false\"") && receiver.contains("android.intent.action.TIME_SET"))
    }
}
