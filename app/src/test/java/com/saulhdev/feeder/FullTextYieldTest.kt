package com.saulhdev.feeder

import com.saulhdev.feeder.manager.models.leftForSync
import org.junit.Assert.assertEquals
import org.junit.Test

/** Szept 852: a full-text run under way steps aside when a sync starts. */
class FullTextYieldTest {

    @Test
    fun `no sync running, nothing is left`() {
        assertEquals(0, leftForSync(syncs = 0, index = 3, size = 46))
    }

    @Test
    fun `a sync started, the rest wait for it`() {
        assertEquals(43, leftForSync(syncs = 1, index = 3, size = 46))
        assertEquals(46, leftForSync(syncs = 2, index = 0, size = 46))
    }
}
