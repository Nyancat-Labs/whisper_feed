package com.saulhdev.feeder

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The GitHub README is the first page people read, and it is to match each
 * release (owner, 29 November 2026): it still said 1.0.5 after 1.0.6 and 1.0.7
 * had shipped. Bumping versionName for a release makes this fail until the
 * README's badge, status line and "What's new" and the CHANGELOG say the same.
 */
class ReadmeInStepTest {
    private val version = Regex("""versionName = "([^"]+)"""")
        .find(File("build.gradle.kts").readText())!!.groupValues[1]
    private val readme = File("../README.md").readText()
    private val changelog = File("../CHANGELOG.md").readText()

    @Test
    fun `the README names the version being built`() {
        assertTrue("version badge for $version", readme.contains("badge/version-$version-"))
        assertTrue("status line for $version", readme.contains("**Version $version, released "))
        assertTrue("What's new for $version", readme.contains("**What's new in $version:**"))
    }

    @Test
    fun `the CHANGELOG has a section for it`() {
        assertTrue("CHANGELOG section for $version", changelog.contains("\n$version — "))
    }
}
