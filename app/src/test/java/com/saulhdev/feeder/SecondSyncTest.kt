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
package com.saulhdev.feeder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.saulhdev.feeder.data.db.ID_ALL
import com.saulhdev.feeder.manager.sync.askedSyncTag
import com.saulhdev.feeder.manager.sync.oneTimeSyncName
import com.saulhdev.feeder.manager.sync.requestFeedSync
import com.saulhdev.feeder.manager.sync.runningDoesAsMuch
import com.saulhdev.feeder.utils.SyncLog
import kotlinx.coroutines.awaitCancellation
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

/** Szept 1048: a second "Sync now" stopped the sync under way and began again. */
class SecondSyncTest : WithAppData() {
    class Endless(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result = awaitCancellation()
    }

    private val works by lazy { WorkManager.getInstance(context) }

    @After
    fun stop() { works.cancelAllWork().result.get() }

    /** A sync under way that was asked for by [origin]; null for one nobody asked for in full. */
    private fun running(origin: String?): UUID {
        val work = OneTimeWorkRequestBuilder<Endless>().apply { origin?.let { addTag(askedSyncTag(it)) } }.build()
        works.enqueueUniqueWork(oneTimeSyncName(ID_ALL), ExistingWorkPolicy.REPLACE, work).result.get()
        val end = System.currentTimeMillis() + 5_000
        while (state(work.id) != WorkInfo.State.RUNNING && System.currentTimeMillis() < end) Thread.sleep(20)
        assertEquals(WorkInfo.State.RUNNING, state(work.id))
        return work.id
    }

    private fun state(id: UUID) = works.getWorkInfoById(id).get()?.state

    /** Whether the sync asked for by [first] goes on when [second] asks for one. */
    private fun goesOn(first: String?, second: String, join: Boolean = true): Boolean {
        val id = running(first)
        requestFeedSync(ID_ALL, forceNetwork = true, origin = second, joinRunning = join)
        // Behind the request, so it has been dealt with.
        works.enqueue(OneTimeWorkRequestBuilder<Endless>().build()).result.get()
        return state(id) == WorkInfo.State.RUNNING
    }

    @Test
    fun `a second request leaves the running sync to finish`() {
        assertTrue(goesOn(SyncLog.ORIGIN_ACCOUNT, SyncLog.ORIGIN_ACCOUNT))
        assertTrue(goesOn(SyncLog.ORIGIN_PULL, SyncLog.ORIGIN_PULL))
        assertTrue(goesOn(SyncLog.ORIGIN_ACCOUNT, SyncLog.ORIGIN_PULL_PANEL))
    }

    @Test
    fun `one that would do more starts again`() {
        assertFalse("a pull doesn't ask again for what the server refused", goesOn(SyncLog.ORIGIN_PULL, SyncLog.ORIGIN_ACCOUNT))
        assertFalse("a sync after a change of sources is not a full one", goesOn(null, SyncLog.ORIGIN_PULL))
        assertFalse("signed in anew", goesOn(SyncLog.ORIGIN_ACCOUNT, SyncLog.ORIGIN_ACCOUNT, join = false))
    }

    @Test
    fun `one that is only waiting is replaced`() {
        for (state in WorkInfo.State.entries) {
            val work = WorkInfo(UUID.randomUUID(), state, setOf(askedSyncTag(SyncLog.ORIGIN_PULL)))
            assertEquals(state.name, state == WorkInfo.State.RUNNING, runningDoesAsMuch(listOf(work), SyncLog.ORIGIN_PULL))
        }
    }
}
