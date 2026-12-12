package com.saulhdev.feeder

import com.saulhdev.feeder.manager.backup.BACKUP_FRESH_MS
import com.saulhdev.feeder.manager.backup.writtenRecently
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Choosing a folder that already held a backup left "(1)" copies of the two
 * JSON files (ADB run 12 December 2026, Szept 747): the screen's backup and
 * the scheduled one's first run wrote at the same time.
 */
class BackupOverlapTest {

    @Test
    fun `a scheduled backup within the hour of the last one is skipped`() {
        val now = 10 * BACKUP_FRESH_MS
        assertTrue(writtenRecently(now - 60_000, now))
        assertFalse(writtenRecently(now - BACKUP_FRESH_MS, now))
        assertFalse("never written", writtenRecently(0, now))
        assertFalse("a clock set back", writtenRecently(now + 60_000, now))
    }

    @Test
    fun `backups are written one at a time, and only the scheduled one is skipped`() {
        val store = File("src/main/java/com/saulhdev/feeder/manager/backup/BackupStore.kt").readText()
        assertTrue(store.contains("writing.withLock {"))
        assertTrue(store.contains("if (scheduled && writtenRecently(lastWritten, now)) return@withLock Result.UpToDate"))
        val worker = File("src/main/java/com/saulhdev/feeder/manager/backup/BackupWorker.kt").readText()
        assertTrue(worker.contains("store.backUp(destination.toUri(), scheduled = true)"))
    }
}
