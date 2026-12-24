package com.saulhdev.feeder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The saved and the pinned articles are found by index, the thousands of
 * others never are (Szept 1001).
 */
class SavedIndexTest : WithAppData() {
    private fun plan(query: String): String =
        db.openHelper.readableDatabase.query("EXPLAIN QUERY PLAN $query").use { c ->
            buildString { while (c.moveToNext()) appendLine(c.getString(c.getColumnIndexOrThrow("detail"))) }
        }

    @Test
    fun `saved and pinned articles are looked up`() {
        for (column in listOf("bookmarked", "pinned")) {
            val plan = plan("SELECT Article.* FROM Article JOIN Feeds ON Article.feedId = Feeds.id WHERE Article.$column = 1 ORDER BY pubDateV2 DESC")
            assertTrue(plan, "INDEX index_Article_$column" in plan)
        }
    }

    /** SQLite takes an index to find a handful, and "= 0" is nearly every row. */
    @Test
    fun `a query for the others keeps off that index`() {
        val plan = plan("SELECT uuid FROM Article WHERE feedId IN (1, 2) AND +bookmarked = 0 AND +pinned = 0")
        assertTrue(plan, "INDEX index_Article_feedId" in plan)
        assertFalse(plan, "index_Article_bookmarked" in plan || "index_Article_pinned" in plan)

        val dao = File("src/main/java/com/saulhdev/feeder/data/db/dao/FeedArticleDao.kt").readText()
        val bare = Regex("""(WHERE|AND|OR|NOT|\() *(Article\.)?(bookmarked|pinned) = 0""")
            .findAll(dao).map { found -> dao.substring(dao.lastIndexOf('\n', found.range.first) + 1, dao.indexOf('\n', found.range.last)).trim() }
            // Counted over the whole table in any case.
            .filterNot { "SUM(" in it || "CASE WHEN" in it }
            .toList()
        assertEquals(emptyList<String>(), bare)
    }
}
