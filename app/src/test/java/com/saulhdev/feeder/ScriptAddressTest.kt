package com.saulhdev.feeder

import com.saulhdev.feeder.manager.models.isScriptAddress
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Behind such an address the server sends its front page, whatever article was asked for (Szept 1167). */
class ScriptAddressTest {
    @Test
    fun `an article named behind the hash can't be fetched`() {
        listOf("https://example.org/#guide/a-lamp", "https://example.org/#/post/12", "https://example.org/#!article")
            .forEach { assertTrue(it, isScriptAddress(it)) }
    }

    @Test
    fun `a place on a page can`() {
        listOf("https://example.org/a/b", "https://example.org/a#comments", "https://example.org/a#", "https://example.org/a#:~:text=1/2")
            .forEach { assertFalse(it, isScriptAddress(it)) }
    }
}
