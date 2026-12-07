package com.saulhdev.feeder

import com.saulhdev.feeder.utils.SOURCE_ORDER
import com.saulhdev.feeder.utils.shortSourceName
import org.junit.Assert.assertEquals
import org.junit.Test

/** Sort by Source follows the name on the card, ignoring case (Szept 672). */
class SourceSortTest {

    @Test
    fun `a feed named by its address loses the www`() {
        assertEquals("theregister.com", shortSourceName("www.theregister.com - Articles"))
        assertEquals("theregister.com", shortSourceName("WWW.theregister.com"))
        // Too short to be an address once cut: left alone.
        assertEquals("www.a", shortSourceName("www.a"))
    }

    @Test
    fun `source order uses the card name and ignores case`() {
        val titles = listOf(
            "www.theregister.com - Articles",
            "Wired",
            "gHacks",
            "Ars Technica",
            "Zdnet",
            "Blog – Hackaday",
        )
        assertEquals(
            listOf(
                "Ars Technica",
                "gHacks",
                "Blog – Hackaday",
                "www.theregister.com - Articles",
                "Wired",
                "Zdnet",
            ),
            titles.sortedWith(SOURCE_ORDER),
        )
    }
}
