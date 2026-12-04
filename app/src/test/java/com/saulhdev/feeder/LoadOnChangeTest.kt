package com.saulhdev.feeder

import com.saulhdev.feeder.data.repository.loadOnChange
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Szept 624: during a sync the feed showed "Nothing came back" until the sync
 * went quiet, because every change cancelled the load in progress.
 */
class LoadOnChangeTest {

    @Test
    fun `a slow load finishes even while changes keep coming`() = runTest {
        // A change every 400ms for 10s: each one quiet long enough to pass the
        // 300ms debounce. Each load takes 1s, longer than the gap.
        val changes = flow { repeat(25) { emit(Unit); delay(400) } }
        var loads = 0
        val arrived = mutableListOf<Long>()
        val job = launch {
            loadOnChange(changes, 300) { delay(1_000); ++loads }.collect { arrived += currentTime }
        }
        job.join()
        assertTrue("first list came at ${arrived.firstOrNull()}ms", arrived.first() <= 1_000)
        // Every load that started finished; with mapLatest only the last did.
        assertEquals(loads, arrived.size)
        assertTrue("only ${arrived.size} lists in 10s", arrived.size >= 5)
    }

    @Test
    fun `changes during a load become one more load, not a queue`() = runTest {
        val changes = flow { emit(Unit); repeat(10) { delay(350); emit(Unit) } }
        val got = loadOnChange(changes, 300) { delay(5_000); currentTime }.toList()
        // The first, then one for everything that happened while it ran.
        assertEquals(2, got.size)
    }
}
