package com.saulhdev.feeder

import com.saulhdev.feeder.data.repository.FeedHoldings
import com.saulhdev.feeder.ui.components.FeedEmptyReason
import com.saulhdev.feeder.viewmodels.FeedScope
import com.saulhdev.feeder.viewmodels.emptyReason
import org.junit.Assert.assertEquals
import org.junit.Test

/** Why the feed is empty, from what there is rather than from the settings (Szept 1002). */
class FeedEmptyReasonTest {
    private val all = scope()
    private val news = scope(chips = setOf("News"))
    private val muted = scope(muted = setOf("1"))

    private fun scope(chips: Set<String> = emptySet(), muted: Set<String> = emptySet()) = FeedScope(
        chips = chips, searching = false, all = chips.isEmpty(), focused = null, muted = muted, mutedTags = emptySet(),
    )

    private fun reason(
        scope: FeedScope, sources: Boolean = true, shown: Boolean = false, others: Boolean = false, awaited: Boolean = false,
        syncing: Boolean = false,
    ) = FeedHoldings(anySource = sources, shown = shown, others = others, awaited = awaited).emptyReason(scope, syncing)

    @Test
    fun `without sources there is one to add, whatever else is set`() {
        assertEquals(FeedEmptyReason.NoSources, reason(all, sources = false))
        assertEquals(FeedEmptyReason.NoSources, reason(news, sources = false, syncing = true))
    }

    @Test
    fun `articles in the sources shown are read or turned down, a chip or not`() {
        assertEquals(FeedEmptyReason.AllRead, reason(all, shown = true))
        assertEquals(FeedEmptyReason.AllRead, reason(news, shown = true, others = true))
        // A sync may bring more, but the message must not come and go with each one.
        assertEquals(FeedEmptyReason.AllRead, reason(all, shown = true, syncing = true))
    }

    @Test
    fun `a sync is waited for only when it can fill this feed`() {
        assertEquals("the first one", FeedEmptyReason.Syncing, reason(all, awaited = true, syncing = true))
        assertEquals("a source just added here", FeedEmptyReason.Syncing, reason(news, others = true, awaited = true, syncing = true))
        assertEquals("nothing anywhere yet", FeedEmptyReason.Syncing, reason(news, syncing = true))
        assertEquals("these came back empty before", FeedEmptyReason.FilteredOut, reason(news, others = true, syncing = true))
    }

    @Test
    fun `with no article anywhere nothing came back, a filter or not`() {
        assertEquals(FeedEmptyReason.NothingFetched, reason(all))
        assertEquals(FeedEmptyReason.NothingFetched, reason(news))
        assertEquals(FeedEmptyReason.NothingFetched, reason(muted))
    }

    @Test
    fun `articles elsewhere are kept out by the filter, or by Show in All`() {
        assertEquals(FeedEmptyReason.FilteredOut, reason(news, others = true))
        assertEquals(FeedEmptyReason.FilteredOut, reason(muted, others = true))
        assertEquals(FeedEmptyReason.KeptOutOfAll, reason(all, others = true))
    }
}
