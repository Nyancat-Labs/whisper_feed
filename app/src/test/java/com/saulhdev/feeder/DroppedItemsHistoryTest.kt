package com.saulhdev.feeder

import com.saulhdev.feeder.utils.FeedFetch
import com.saulhdev.feeder.utils.FeedHistoryCodec
import com.saulhdev.feeder.utils.FetchKind
import com.saulhdev.feeder.utils.newDetail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * The feed history says what was dropped before anything was stored
 * (Szept 743): CBS Sports read "new 0" sync after sync while the blocked
 * word "sport" took all 36 of its items.
 */
class DroppedItemsHistoryTest {

    @Test
    fun `nothing dropped reads as before`() {
        assertEquals("3", newDetail(3, 0, 0))
        assertEquals("0", newDetail(0, 0, 0))
    }

    @Test
    fun `blocked and too old are named`() {
        assertEquals("0 · 36 blocked", newDetail(0, 36, 0))
        assertEquals("2 · 1 blocked · 4 too old", newDetail(2, 1, 4))
        assertEquals("0 · 5 too old", newDetail(0, 0, 5))
    }

    @Test
    fun `the history line carries it`() {
        val clock = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val line = FeedHistoryCodec.describe(
            FeedFetch(0L, FetchKind.New, newDetail(0, 36, 0), 8_000),
            clock,
            now = 0L,
        )
        assertTrue(line, line.startsWith("00:00 new 0 · 36 blocked "))
        // Stored and read back whole: the separator is not the codec's field.
        val back = FeedHistoryCodec.decode(FeedHistoryCodec.encode(listOf(FeedFetch(1L, FetchKind.New, "0 · 36 blocked", 8))))
        assertEquals("0 · 36 blocked", back.single().detail)
    }

    @Test
    fun `the sync counts each step`() {
        val sync = File("src/main/java/com/saulhdev/feeder/manager/sync/RssLocalSync.kt").readText()
        assertTrue(sync.contains("val articles = recent.filterBlockedWords()"))
        assertTrue(sync.contains("tooOld = built.size - recent.size,"))
        assertTrue(sync.contains("blocked = recent.size - articles.size,"))
    }
}
