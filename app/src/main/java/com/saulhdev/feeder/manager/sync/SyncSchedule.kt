/*
 * This file is part of Whisper
 * Copyright (c) 2026   Whisper contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.saulhdev.feeder.manager.sync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.workDataOf
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.utils.SyncLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.java.KoinJavaComponent.get
import java.util.concurrent.TimeUnit

/** Queues the scheduled sync as the settings have it now, or takes it away. Reads from disk: not on the main thread. */
fun configurePeriodicSync(workManager: WorkManager, prefs: FeedPreferences) {
    val shouldSync = (prefs.syncFrequency.getValue().toDouble()) > 0
    if (!shouldSync) {
        workManager.cancelUniqueWork(PERIODIC_SYNC_WORK)
        workManager.cancelUniqueWork(AUTOMATIC_SYNC_WORK)
        return
    }

    val constraints = Constraints.Builder()
    if (prefs.syncOnlyOnWifi.getValue()) {
        constraints.setRequiredNetworkType(NetworkType.UNMETERED)
    } else {
        constraints.setRequiredNetworkType(NetworkType.CONNECTED)
    }
    // Nobody with a phone at four percent wants it fetching forty
    // feeds. This is the scheduled sync, which nobody asked for at
    // this particular moment - it waits, and runs when the phone can
    // afford it. Pull-to-refresh is a different request and carries no
    // such constraint, because that one was asked for.
    constraints.setRequiresBatteryNotLow(true)

    // Stricter than battery-not-low, and off unless asked for.
    // Not-low is satisfied most of the time; charging is satisfied for
    // a few hours a night, so WorkManager can hold this work for a
    // long time with nothing on screen saying why. The source list's
    // never-updated and not-updating marks are what make that legible,
    // and pull-to-refresh, which carries no constraints at all, is
    // what makes it recoverable. See prefs.syncOnlyWhenCharging.
    if (prefs.syncOnlyWhenCharging.getValue()) {
        constraints.setRequiresCharging(true)
    }
    val wanted = constraints.build()
    val timeInterval = (prefs.syncFrequency.getValue().toDouble() * 60).toLong()

    // Nothing to do when the schedule already says this. The collector
    // in MainActivity calls here on every cold start as well as on every change,
    // and re-enqueuing with UPDATE is not free: the report caught it
    // cancelling a scheduled sync that had just started ("stopped:
    // cancelled by the app", 0s) - and the panel sync cleared below would
    // have gone with it, running or not. So only a real change to the
    // settings touches WorkManager at all - or a next run planned by a clock
    // that was ahead, see [nextRunTooFar].
    val existing = waitingWork(workManager, PERIODIC_SYNC_WORK)
    val tooFar = existing != null && nextRunTooFar(existing)
    if (!tooFar && scheduleMatches(existing, wanted, TimeUnit.MINUTES.toMillis(timeInterval))) return

    // A panel sync already waiting was queued under the old switches, and
    // KEEP means the next panel open will not replace it. Cleared here so
    // the next one is queued under the settings the reader has now.
    workManager.cancelUniqueWork(AUTOMATIC_SYNC_WORK)

    val syncWork = PeriodicWorkRequestBuilder<FeedSyncer>(timeInterval, TimeUnit.MINUTES)
        .setConstraints(wanted)
        .addTag("PeriodicFeedSyncer")
        .setInputData(workDataOf(SyncLog.ORIGIN_KEY to SyncLog.ORIGIN_SCHEDULED))
        .build()

    workManager.enqueueUniquePeriodicWork(
        PERIODIC_SYNC_WORK,
        // UPDATE keeps the time of the next run, and that is what is wrong then.
        if (tooFar) ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE else ExistingPeriodicWorkPolicy.UPDATE,
        syncWork
    )
}

/** Whether the scheduled sync is already waiting with exactly these conditions. */
private fun scheduleMatches(existing: WorkInfo?, wanted: Constraints, intervalMs: Long): Boolean =
    existing != null && existing.constraints == wanted &&
        existing.periodicityInfo?.repeatIntervalMillis == intervalMs

internal fun waitingWork(workManager: WorkManager, name: String): WorkInfo? = runCatching {
    workManager.getWorkInfosForUniqueWork(name).get().firstOrNull { !it.state.isFinished }
}.getOrNull()

/**
 * Whether [work]'s next run is planned further ahead than its interval, which
 * no schedule does by itself: it last ran while the phone's clock was ahead,
 * and the clock has been put right since. Nothing would sync until that wrong
 * time comes (Szept 1093). A run that is to be tried again may wait for longer
 * than a short interval.
 */
internal fun nextRunTooFar(work: WorkInfo, now: Long = System.currentTimeMillis()): Boolean {
    val interval = work.periodicityInfo?.repeatIntervalMillis ?: return false
    if (work.state != WorkInfo.State.ENQUEUED || work.nextScheduleTimeMillis == Long.MAX_VALUE) return false
    val longest = if (work.runAttemptCount > 0) maxOf(interval, WorkRequest.MAX_BACKOFF_MILLIS) else interval
    return work.nextScheduleTimeMillis - now > longest + CLOCK_SLACK_MS
}

/** Clocks are put right by seconds all the time. */
private const val CLOCK_SLACK_MS = 5 * 60_000L

/** The phone's clock was changed: plans made by the old one are made again. */
class ClockChangedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_TIME_CHANGED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val workManager = WorkManager.getInstance(context.applicationContext)
                if (waitingWork(workManager, PERIODIC_SYNC_WORK)?.let { nextRunTooFar(it) } == true) {
                    configurePeriodicSync(workManager, get(FeedPreferences::class.java))
                }
                SyncWatchdog.schedule(workManager)
            } finally {
                pending.finish()
            }
        }
    }
}
