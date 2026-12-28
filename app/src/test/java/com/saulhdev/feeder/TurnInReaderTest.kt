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

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import org.robolectric.shadows.ShadowLooper

/**
 * Szept 1119: with an article open while the phone turned, the feed stood at
 * the top of the card it had been partway into. On the real screen, as three
 * parts of the app put the feed back in its place.
 */
class TurnInReaderTest : WithAppData() {

    @get:Rule
    val compose = createEmptyComposeRule()

    private lateinit var app: ActivityController<MainActivity>

    @Before
    fun aLongFeed() {
        prefs.onboardingSeen.setValue(true)
        prefs.tourSeen.setValue(true)
        prefs.sortingFilter.setValue("chronological")
        feed(1)
        for (n in 10..59) article("a$n", title = "Story a$n with a headline that takes more than one line on a phone held upright", at = 100_000L - n)
        RuntimeEnvironment.setQualifiers(UPRIGHT)
        app = Robolectric.buildActivity(MainActivity::class.java).setup()
        compose.waitUntil(8_000) { compose.onAllNodes(feedList).fetchSemanticsNodes().isNotEmpty() }
    }

    /** The reader's text is a list too, but holds no article. */
    private val feedList = hasScrollToIndexAction() and SemanticsMatcher("holds the articles") { node ->
        SemanticsProperties.IndexForKey in node.config && node.config[SemanticsProperties.IndexForKey]("a30") >= 0
    }

    private fun card(id: String): SemanticsNode? =
        compose.onAllNodes(hasText("Story $id", substring = true) and hasClickAction()).fetchSemanticsNodes().firstOrNull()

    /** The share of the first card on screen that is above the top of the feed, and which one it is. */
    private fun place(): Pair<String, Float> {
        val top = compose.onAllNodes(feedList).fetchSemanticsNodes().first().positionInRoot.y
        val (id, node) = (10..59).firstNotNullOf { n ->
            card("a$n")?.takeIf { it.positionInRoot.y + it.size.height > top + 1 }?.let { "a$n" to it }
        }
        return id to (top - node.positionInRoot.y) / node.size.height
    }

    /** With time to read: longer than anything waits for a card to be drawn. */
    private fun settle() {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(3_000)
        ShadowLooper.idleMainLooper(3, java.util.concurrent.TimeUnit.SECONDS)
        compose.waitForIdle()
    }

    private fun turn(to: String) {
        RuntimeEnvironment.setQualifiers(to)
        app.recreate()
        settle()
    }

    private fun back() {
        compose.runOnUiThread { app.get().onBackPressedDispatcher.onBackPressed() }
        compose.waitUntil(8_000) { compose.onAllNodes(feedList).fetchSemanticsNodes().isNotEmpty() }
        settle()
    }

    private fun partwayInto(index: Int, by: Float) {
        val list = compose.onAllNodes(feedList).onFirst()
        list.performScrollToIndex(index)
        list.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, by) }
        settle()
    }

    private fun same(what: String, was: Pair<String, Float>, now: Pair<String, Float>) {
        assertEquals(what, was.first, now.first)
        assertEquals(what, was.second, now.second, 0.06f)
    }

    private fun open(id: String) {
        compose.onAllNodes(hasText("Story $id", substring = true) and hasClickAction()).onFirst()
            .performSemanticsAction(SemanticsActions.OnClick)
        settle()
        compose.waitUntil(8_000) { compose.onAllNodes(feedList).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun `turned with the feed on the screen`() {
        partwayInto(12, 130f)
        val was = place()
        turn(SIDEWAYS)
        same("sideways", was, place())
        turn(UPRIGHT)
        same("and back", was, place())
            }

    @Test
    fun `turned and turned back in the reader`() {
        partwayInto(12, 130f)
        val was = place()
        open(was.first)
        turn(SIDEWAYS)
        turn(UPRIGHT)
        back()
        same("back in the feed", was, place())
            }

    @Test
    fun `turned once in the reader`() {
        partwayInto(12, 130f)
        val was = place()
        open(was.first)
        turn(SIDEWAYS)
        back()
        same("back in the feed", was, place())
            }

    @org.junit.After
    fun close() {
        app.pause().stop().destroy()
        settle()
    }

    private companion object {
        const val UPRIGHT = "w411dp-h731dp-port-mdpi"
        const val SIDEWAYS = "w731dp-h411dp-land-mdpi"
    }
}
