package com.saulhdev.feeder

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The category and source lists the feed screens show come from one shared
 * query in SourcesRepository, not a query started inside a composable
 * (Szept 623, ADB run 7 December 2026: after Back from an article the chip
 * row showed only "All" for a second, and every redraw queried again).
 */
class SharedSourceListsTest {

    private val main = File("src/main/java")

    private fun kotlinFiles() = main.walkTopDown().filter { it.extension == "kt" }

    @Test
    fun `no screen collects the category or source query inline`() {
        val inline = Regex("""(getAllTagsFlow|getAllSourcesFlow)\(\)\s*\.collectAsState""")
        val offenders = kotlinFiles().filter { inline.containsMatchIn(it.readText()) }.map { it.name }.toList()
        assertTrue("Use SourcesRepository.sharedTags / sharedSources in: $offenders", offenders.isEmpty())
    }

    @Test
    fun `the feed screen, the launcher panel and the filter bar use the shared lists`() {
        val uses = mapOf(
            "ui/pages/ArticleListPage.kt" to listOf("sharedTags", "sharedSources"),
            "manager/service/OverlayView.kt" to listOf("sharedTags"),
            "ui/overlay/ActiveFilters.kt" to listOf("sharedSources"),
        )
        uses.forEach { (path, names) ->
            val text = File(main, "com/saulhdev/feeder/$path").readText()
            names.forEach { assertTrue("$path should use $it", text.contains("$it.collectAsState()")) }
        }
    }

    @Test
    fun `the shared lists stay warm long enough to read an article and are built lazily`() {
        val repo = File(main, "com/saulhdev/feeder/data/repository/SourcesRepository.kt").readText()
        assertTrue(repo.contains("val sharedTags: StateFlow<List<String>> by lazy"))
        assertTrue(repo.contains("val sharedSources: StateFlow<List<Feed>> by lazy"))
        assertTrue(repo.contains("SharingStarted.WhileSubscribed(KEEP_WARM_MS)"))
    }
}
