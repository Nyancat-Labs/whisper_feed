package com.saulhdev.feeder

import com.saulhdev.feeder.manager.models.NoAnswerStreak
import com.saulhdev.feeder.manager.models.retriesNoAnswer
import com.saulhdev.feeder.utils.fullTextOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Szept 613: a run that fails everything in seconds keeps the articles' tries. */
class NoAnswerStreakTest {

    @Test
    fun `five different sites with no answer stop the run and spend no tries`() {
        val streak = NoAnswerStreak()
        var written = 0
        val sites = listOf("a.com", "b.org", "c.net", "d.ie", "e.pl")
        val stops = sites.map { streak.noAnswer("https://$it/story") { written++ } }
        assertEquals(listOf(false, false, false, false, true), stops)
        assertEquals(5, streak.dropped)
        assertEquals(0, written)
    }

    @Test
    fun `one dead site is one site however many of its pages fail`() {
        val streak = NoAnswerStreak()
        var written = 0
        repeat(20) { n ->
            assertFalse(streak.noAnswer("https://www.dead.example/$n") { written++ })
        }
        assertEquals(20, streak.holding)
        // Then a page elsewhere answers: the connection works, so those
        // twenty were the site's own failures after all.
        assertEquals(20, streak.answered())
        assertEquals(20, written)
    }

    @Test
    fun `an answer in between starts the count again`() {
        val streak = NoAnswerStreak()
        listOf("a.com", "b.org", "c.net", "d.ie").forEach { streak.noAnswer("https://$it/") {} }
        streak.answered()
        listOf("e.pl", "f.de", "g.it", "h.es").forEach {
            assertFalse(streak.noAnswer("https://$it/") {})
        }
        assertTrue(streak.noAnswer("https://i.fr/") {})
    }

    @Test
    fun `a run that fetched nothing is not called ok`() {
        assertEquals("failed (0 fetched, 50 failed)", fullTextOutcome(0, 50, null))
        assertEquals(
            "failed (0 fetched, 50 left for later, no site answering)",
            fullTextOutcome(0, 0, null, noAnswer = 50),
        )
        assertEquals("ok (2 fetched, 3 failed)", fullTextOutcome(2, 3, null))
    }

    /** Szept 956: runs that start as the phone joins Wi-Fi, before anything answers. */
    @Test
    fun `a run no site answered is tried again, twice`() {
        assertTrue(retriesNoAnswer(noAnswer = 50, attempt = 0))
        assertTrue(retriesNoAnswer(noAnswer = 50, attempt = 1))
        assertFalse(retriesNoAnswer(noAnswer = 50, attempt = 2))
        assertFalse(retriesNoAnswer(noAnswer = 0, attempt = 0))
    }
}
