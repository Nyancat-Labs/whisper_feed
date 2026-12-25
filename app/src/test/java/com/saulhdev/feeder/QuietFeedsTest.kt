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

import com.saulhdev.feeder.data.content.SyncAccount
import com.saulhdev.feeder.manager.sync.greader.GoogleReaderState
import com.saulhdev.feeder.manager.sync.greader.ItemRef
import com.saulhdev.feeder.manager.sync.greader.QUIET_AT_MOST_MS
import com.saulhdev.feeder.manager.sync.greader.QUIET_UNKNOWN_MS
import com.saulhdev.feeder.manager.sync.greader.lateFrom
import com.saulhdev.feeder.manager.sync.greader.quietCheckDue
import com.saulhdev.feeder.manager.sync.service.SyncOutcome
import com.saulhdev.feeder.utils.FeedFetch
import com.saulhdev.feeder.utils.FetchKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Szept 1051: with articles from the sync server on, a source that had
 * stopped working was never reported. Every source the server carries counted
 * as fetched, whether or not the server had anything from it.
 */
class QuietFeedsTest : WithServer() {

    private val day = 86_400_000L

    /** An article that came [daysAgo], here and on the server. */
    private fun had(feed: Int, daysAgo: Long): ServerItem {
        val item = ServerItem(feed, "f$feed-$daysAgo", feed * 1000L + daysAgo, daysAgo)
        article(item.name, title = item.name, feedId = feed.toLong(), at = System.currentTimeMillis() - daysAgo * day, link = item.link)
        return item
    }

    /** Signed in for a while: what the server had is read, and only what is new comes. */
    private fun account(server: ReaderServer): SyncAccount {
        syncPrefs.articlesFromServer.setValue(true)
        return signedIn(server).apply { lastSync = 1 }.also {
            GoogleReaderState.setServerReadDone(context, System.currentTimeMillis())
        }
    }

    /** One sync, each a good while after the last. */
    private fun later(account: SyncAccount) {
        context.getSharedPreferences("feed_history", 0).edit().clear().commit()
        sql("UPDATE Feeds SET lastSync = 1")
        sync(account).let { assertTrue("$it", it is SyncOutcome.Success) }
    }

    private fun failures(feed: Int) = strings("SELECT consecutiveFailures FROM Feeds WHERE id = $feed").single().toInt()

    @Test
    fun `a daily source gone quiet that refuses the phone is one that stopped working`() {
        siteFeed(1); siteFeed(2)
        sites { if (it.source == 1L) Answer(403) else rss(2, "x") }
        val server = server(1, 2).apply {
            items = (3L..8L).map { had(1, it) } + (0L..6L).map { had(2, it) }
            unread = items.map { it.id }.toSet()
        }
        val account = account(server)
        repeat(3) { later(account) }
        assertEquals(3, failures(1))
        assertEquals("the other one is as it was", 0, failures(2))
        assertEquals("not made to look fresh", "1", strings("SELECT lastSync FROM Feeds WHERE id = 1").single())
    }

    @Test
    fun `something from the server clears it, and so does the site answering`() {
        siteFeed(1); siteFeed(2)
        var up = false
        sites { if (up) rss(2, "back") else Answer(403) }
        val server = server(1, 2).apply {
            items = (3L..8L).flatMap { listOf(had(1, it), had(2, it)) }
            unread = items.map { it.id }.toSet()
        }
        val account = account(server)
        repeat(3) { later(account) }
        assertEquals(listOf(3, 3), listOf(failures(1), failures(2)))
        server.items += ServerItem(1, "new", 1999)
        up = true
        later(account)
        assertEquals(listOf(0, 0), listOf(failures(1), failures(2)))
        assertEquals("what the server missed is here", listOf("back"), strings("SELECT title FROM Article WHERE title = 'back'"))
    }

    @Test
    fun `a source quiet for no longer than usual is left to the server`() {
        siteFeed(1)
        val web = sites { Answer(403) }
        // Every other week, and the last a week ago.
        val server = server(1).apply { items = listOf(7L, 21L, 35L, 49L).map { had(1, it) } }
        sql("UPDATE Feeds SET consecutiveFailures = 4, failingSince = 5")
        val account = account(server)
        repeat(3) { later(account) }
        assertEquals("what was counted against it is gone too", 0, failures(1))
        assertEquals(emptyList<Any>(), web.asked.filter { it.path == "/feed" })
        assertEquals("the server was asked about it once", 1, server.asked.count { "stream/contents/feed/1" in it })
    }

    @Test
    fun `a server that doesn't say when its articles came is left to it`() {
        siteFeed(1)
        val web = sites { Answer(403) }
        val server = server(1).apply { tellsWhen = false; items = (3L..8L).map { had(1, it) } }
        val account = account(server)
        // One with no time counts as new, as before; so nothing comes at all.
        server.before = { if (it.endsWith("contents/user/-/state/com.google/reading-list")) server.items = emptyList() else server.items = (3L..8L).map { d -> ServerItem(1, "f1-$d", 1000L + d, d) } }
        repeat(3) { later(account) }
        assertEquals(0, failures(1))
        assertEquals(emptyList<Any>(), web.asked.filter { it.path == "/feed" })
    }

    @Test
    fun `it isn't asked at every sync`() {
        siteFeed(1)
        val web = sites { Answer(403) }
        val server = server(1).apply { items = (3L..8L).map { had(1, it) } }
        val account = account(server)
        repeat(4) { assertTrue(sync(account) is SyncOutcome.Success) }
        assertEquals(1, web.asked.count { it.path == "/feed" })
        assertEquals(1, failures(1))
        assertTrue("one refusal, and it still counts as up to date", strings("SELECT lastSync FROM Feeds").single().toLong() > 1)
    }

    @Test
    fun `a source at home is never held against its site`() {
        feed(1, url = "https://192.168.1.50/feed")
        sites { Answer(403) }
        val server = server().apply { feeds = listOf(ServerFeed(1, url = "https://192.168.1.50/feed")) }
        val account = account(server)
        repeat(3) { later(account) }
        assertEquals(0, failures(1))
    }

    @Test
    fun `late is longer than a source is ever quiet`() {
        val now = 1_000 * day
        val hour = day / 24
        assertEquals("nothing there at all", 0L, lateFrom(emptyList()))
        // All of it came the day it was added.
        assertEquals(now + QUIET_UNKNOWN_MS, lateFrom(List(50) { now - it * 1_000L }))
        assertEquals("many a day", now + day, lateFrom(List(100) { now - it * hour }))
        // Twice a day on weekdays: a weekend is nothing.
        val weekdays = (0L..27L).filter { it % 7 < 5 }.flatMap { listOf(now - it * day, now - it * day - 9 * hour) }
        assertTrue(lateFrom(weekdays) > now + 3 * day)
        assertTrue(lateFrom(weekdays) < now + 5 * day)
        // One long silence in a daily source is no habit.
        assertEquals(now + day * 3 / 2, lateFrom(List(12) { now - it * day } + (now - 90 * day)))
        assertEquals("never longer than two months", now + QUIET_AT_MOST_MS, lateFrom(listOf(now, now - 90 * day, now - 180 * day)))
    }

    @Test
    fun `daily while it answers, four times a day while it fails`() {
        val now = 1_000 * day
        fun ago(hours: Long, kind: FetchKind = FetchKind.New) = FeedFetch(now - hours * day / 24, kind)
        assertTrue(quietCheckDue(now, emptyList(), 0))
        assertFalse(quietCheckDue(now, listOf(ago(23)), 0))
        assertTrue(quietCheckDue(now, listOf(ago(24)), 0))
        assertFalse(quietCheckDue(now, listOf(ago(5, FetchKind.Failed)), 1))
        assertTrue(quietCheckDue(now, listOf(ago(6, FetchKind.Failed)), 1))
        assertTrue("no network is no answer", quietCheckDue(now, listOf(ago(1, FetchKind.NoNetwork), ago(30)), 0))
        assertTrue("a clock set back doesn't stop it", quietCheckDue(now, listOf(ago(-50)), 0))
    }

    @Test
    fun `when the server took an article in, from its id where that says`() {
        val now = 1_798_000_000_000L
        assertEquals(1_797_000_000_123L, ItemRef("1797000000123456").takenInAt(now))
        assertEquals(1_797_000_000_123L, ItemRef("12", timestampUsec = "1797000000123456").takenInAt(now))
        assertEquals("a number like any other", null, ItemRef("48213").takenInAt(now))
    }
}
