package com.saulhdev.feeder

import com.saulhdev.feeder.utils.MarkdownLite
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Security audit, 5 December 2026: Markdown from a feed becomes HTML, and its
 * links must stay web links however the feed spells the scheme. Tapping one
 * is checked again by launchView; this is the first of the two locks.
 */
class MarkdownLinkSafetyTest {
    private fun html(href: String) = MarkdownLite.toHtml("See [this](${href}) and ![x](${href})")

    @Test
    fun `scripts and data are refused however they are spelt`() {
        listOf(
            "javascript:alert(1)",
            "JavaScript:alert(1)",
            "&#106;avascript:alert(1)",
            "&#x6A;avascript:alert(1)",
            "java&#9;script:alert(1)",
            "javascript&colon;alert(1)",
            "data:text/html;base64,PHNjcmlwdD4=",
            "vbscript:x",
            "file:///data/data",
            "content://x",
            "intent://x#Intent;end",
        ).forEach { href ->
            assertFalse(href, html(href).contains("href=") || html(href).contains("<img"))
        }
    }

    @Test
    fun `web, mail and relative links still work`() {
        listOf("https://example.com/a?b=1&amp;c=2", "http://example.com", "mailto:a@example.com", "/relative/page", "#top")
            .forEach { href -> assertTrue(href, html(href).contains("href=")) }
    }
}
