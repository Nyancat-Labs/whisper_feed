package com.nyancatlabs.whisper.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

/**
 * The app the profile is recorded with: its own ID, so the preview and the
 * Play version on the same phone are never replaced. See app/build.gradle.kts.
 */
const val PACKAGE = "com.nyancatlabs.whisper.profile"

private const val SHORT = 3_000L
private const val LONG = 60_000L
private const val WELCOME_PANES = 3
private const val TRIES = 3

/**
 * A fresh install opens on the welcome, the starter feeds and the tour.
 * Through them the way a new reader would go, taking the starter feeds so
 * the feed has articles in it. Each step is skipped if it isn't there, so
 * the same journey works on the second run, when the app already has data.
 */
fun MacrobenchmarkScope.getThroughFirstRun() {
    // The welcome is three panes: Next, Next, then Get started. Looking only
    // for Get started found nothing on the first pane, and the Skip below
    // then skipped the starter feeds too, so the feed stayed empty and every
    // run waited out its minute for articles (29 November, Szept 451).
    repeat(WELCOME_PANES) {
        if (device.hasObject(By.text("Get started"))) return@repeat
        if (!tap(By.text("Next"))) return@repeat
    }
    tap(By.text("Get started"))
    // "Add 12 feeds": take the starter feeds, whatever their number.
    tap(By.text(Pattern.compile("Add \\d+ feeds?")))
    repeat(2) { tap(By.text("Skip")) }
    // Android's notification question, if it comes.
    tap(By.text(Pattern.compile("Don.t allow")))
}

/**
 * Finds what [find] returns and taps it, finding it again if it was
 * replaced in between (a pane sliding in, a screen filling in): every tap in
 * this file goes through here, after the third run on the Pixel died on the
 * tour's Skip the same way the second died in the reader (29 November).
 * False when there is nothing to tap.
 */
private fun MacrobenchmarkScope.tapFound(find: () -> UiObject2?): Boolean {
    repeat(TRIES) {
        val view = settled(find) ?: return false
        if (settled { view.click() } != null) {
            device.waitForIdle()
            return true
        }
    }
    return false
}

private fun MacrobenchmarkScope.tap(selector: BySelector): Boolean =
    tapFound { device.wait(Until.findObject(selector), SHORT) }

/** The feed list, once it has a few articles in it (a first sync can take a while). */
fun MacrobenchmarkScope.waitForFeed(): UiObject2? {
    val deadline = System.currentTimeMillis() + LONG
    while (System.currentTimeMillis() < deadline) {
        val list = device.findObject(By.scrollable(true))
        if (list != null && (settled { list.childCount } ?: 0) >= 3) return list
        device.waitForIdle()
        Thread.sleep(1_000)
    }
    return device.findObject(By.scrollable(true))
}

/**
 * [block] on a view that may already have been replaced: null instead of a
 * crash when it has. Compose swaps views as a screen fills in, and a view
 * held across that is "stale" (the second run on the Pixel, 29 November,
 * died this way in [openAnArticle]).
 */
private inline fun <T> settled(block: () -> T): T? =
    try { block() } catch (_: StaleObjectException) { null }

/** The scrollable view on screen now, found again each time it is needed. */
private fun MacrobenchmarkScope.scrollable(): UiObject2? =
    device.wait(Until.findObject(By.scrollable(true)), SHORT)

/** One fling on whatever scrolls on screen, looked up again if it was replaced. */
private fun MacrobenchmarkScope.flingOnce(direction: Direction) {
    repeat(TRIES) {
        val view = scrollable() ?: return
        val done = settled {
            view.setGestureMargin(device.displayWidth / 5)
            view.fling(direction)
        }
        device.waitForIdle()
        if (done != null) return
    }
}

/** Down the feed and back up: what a reader does every time. */
fun MacrobenchmarkScope.scrollFeed() {
    repeat(3) { flingOnce(Direction.DOWN) }
    repeat(3) { flingOnce(Direction.UP) }
}

/**
 * Opens an article in the reader, scrolls it a little, and comes back. The
 * reader draws twice (the headline, then the full text), so the page is found
 * again for the fling rather than held from before.
 */
fun MacrobenchmarkScope.openAnArticle() {
    if (!tapFound { scrollable()?.children?.getOrNull(1) }) return
    flingOnce(Direction.DOWN)
    device.pressBack()
    device.waitForIdle()
}

/** The Filters sheet (sliders icon at the top of the feed), opened and closed. */
fun MacrobenchmarkScope.openFilters() {
    if (!tap(By.desc("Filters"))) return
    device.pressBack()
    device.waitForIdle()
}
