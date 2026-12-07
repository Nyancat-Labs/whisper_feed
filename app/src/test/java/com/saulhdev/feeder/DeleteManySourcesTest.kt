package com.saulhdev.feeder

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Deleting several sources crashed the app part-way (ADB run, 7 December 2026,
 * Szept 678): each source's delete woke the duplicate count, whose read of every
 * article's address ran while the next delete removed rows under it.
 *
 * The race needs a real phone's timing to show, so these pin the three parts
 * of the fix in the source instead.
 */
class DeleteManySourcesTest {

    private fun source(path: String) = File("src/main/java/com/saulhdev/feeder/$path").readText()

    @Test
    fun `several sources go in one transaction`() {
        val repo = source("data/repository/SourcesRepository.kt")
        assertTrue(repo.contains("db.withTransaction { feeds.forEach { removeSource(it.id) } }"))
    }

    @Test
    fun `the address read is one snapshot`() {
        val dao = source("data/db/dao/FeedArticleDao.kt")
        val at = dao.indexOf("suspend fun loadFeedLinks()")
        assertTrue(at > 0)
        assertTrue(
            "loadFeedLinks must be @Transaction",
            dao.substring(maxOf(0, at - 300), at).contains("@Transaction"),
        )
    }

    @Test
    fun `a failed duplicate count cannot crash the screen`() {
        val vm = source("viewmodels/SourceListViewModel.kt")
        assertTrue(vm.contains("runCatching { feedsRepo.duplicateGroups().size }.getOrDefault(0)"))
    }
}
