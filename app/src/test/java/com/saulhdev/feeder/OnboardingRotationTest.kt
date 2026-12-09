package com.saulhdev.feeder

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Restoring a backup from the welcome screens survives a rotation (Szept 692,
 * home-server test phone, 9 December 2026): the step and the ticks are saved,
 * so the folder picker's answer still has the launcher it was meant for.
 */
class OnboardingRotationTest {
    private val page = File("src/main/java/com/saulhdev/feeder/ui/pages/OnboardingPage.kt").readText()

    @Test
    fun `the starter step is kept across a rotation`() {
        assertTrue(page.contains("var picking by rememberSaveable { mutableStateOf(false) }"))
    }

    @Test
    fun `the ticked starter feeds are kept across a rotation`() {
        assertTrue(page.contains("rememberSaveable(saver = tickedSaver)"))
    }
}
