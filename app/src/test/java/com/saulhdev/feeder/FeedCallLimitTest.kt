package com.saulhdev.feeder

import com.saulhdev.feeder.manager.models.FEED_CALL_TIMEOUT_S
import com.saulhdev.feeder.manager.models.feedCallLimits
import com.saulhdev.feeder.manager.models.getResponse
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.ServerSocket
import java.net.URL
import kotlin.concurrent.thread

/**
 * A feed fetch has an end (Szept 721, GitHub #33).
 *
 * One background sync's feeds step ran 518 s for a single feed, past the
 * run's own eight minutes: the server sent a little at a time, so no read
 * ever waited the 10 s that would have failed it, and the fetch blocked in
 * `execute()`, which the run's time limit could not stop.
 */
class FeedCallLimitTest {

    private lateinit var server: ServerSocket
    private lateinit var trickler: Thread

    /** Answers every request with headers one byte at a time, for [TRICKLE_MS] in all. */
    @Before
    fun startTrickle() {
        server = ServerSocket(0)
        trickler = thread(isDaemon = true) {
            runCatching {
                server.accept().use { socket ->
                    // Reads the request line so the client sees a server that answered.
                    socket.getInputStream().read(ByteArray(1024))
                    val out = socket.getOutputStream()
                    val start = System.currentTimeMillis()
                    val header = "HTTP/1.1 200 OK\r\nX-Slow: "
                    for (b in header.toByteArray()) {
                        out.write(b.toInt()); out.flush()
                    }
                    while (System.currentTimeMillis() - start < TRICKLE_MS) {
                        out.write('a'.code); out.flush()
                        Thread.sleep(200)
                    }
                }
            }
        }
    }

    @After
    fun stop() {
        runCatching { server.close() }
    }

    @Test
    fun aRunThatStopsStopsTheFetchUnderWay() = runBlocking {
        val url = URL("http://127.0.0.1:${server.localPort}/feed.xml")
        val started = System.currentTimeMillis()
        val response = withTimeoutOrNull(500) {
            OkHttpClient().getResponse(url)
        }
        val took = System.currentTimeMillis() - started
        assertNull(response)
        assertTrue("stopped after ${took} ms, not soon after the 500 ms limit", took < 3_000)
    }

    @Test
    fun aFeedCallHasATotalLimitOfThreeMinutes() {
        val client = OkHttpClient.Builder().feedCallLimits().build()
        assertEquals(FEED_CALL_TIMEOUT_S * 1000, client.callTimeoutMillis.toLong())
        assertEquals(180L, FEED_CALL_TIMEOUT_S)
    }

    @Test
    fun theTotalLimitEndsATrickle() {
        val client = OkHttpClient.Builder()
            .callTimeout(1, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        val url = URL("http://127.0.0.1:${server.localPort}/feed.xml")
        val started = System.currentTimeMillis()
        val failed = runCatching { runBlocking { client.getResponse(url).close() } }.isFailure
        val took = System.currentTimeMillis() - started
        assertTrue(failed)
        assertTrue("ended after ${took} ms", took < 3_000)
    }

    private companion object {
        const val TRICKLE_MS = 8_000L
    }
}

/** A run Android stops says how long the phone slept through it (Szept 721). */
class StoppedRunSleepTest {
    @Test
    fun aStoppedRunSaysHowLongThePhoneSlept() {
        val line = "stopped: out of background quota; reached sign-in 0.4s, feeds 22363s"
        val asleep = com.saulhdev.feeder.manager.sync.asleepMinutes(totalMs = 22_364_000, awakeMs = 300_000)
        assertEquals(
            "$line; phone asleep for 367 min of it",
            com.saulhdev.feeder.manager.sync.withSleep(line, asleep),
        )
    }

    @Test
    fun underAMinuteAsleepIsNotMentioned() {
        assertEquals("stopped: x", com.saulhdev.feeder.manager.sync.withSleep("stopped: x", 0))
    }
}
