package com.saulhdev.feeder

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Automatic backup can be stopped once a folder is chosen (Szept 787).
 *
 * Before, the Backup page could change the folder but never clear it, and the
 * app re-stated the daily job on every start, so one test backup meant a
 * backup a day for good.
 */
class StopBackupTest {

    private val worker = File("src/main/java/com/saulhdev/feeder/manager/backup/BackupWorker.kt").readText()
    private val page = File("src/main/java/com/saulhdev/feeder/ui/pages/BackupPage.kt").readText()
    private val app = File("src/main/java/com/saulhdev/feeder/NeoApp.kt").readText()
    private val stop = worker.substringAfter("suspend fun stopAutomaticBackup(")

    @Test
    fun `stopping cancels the job, forgets the folder and gives up access`() {
        assertTrue(stop.contains("BackupWorker.cancel(context)"))
        assertTrue(stop.contains("prefs.backupFolder.setValue(\"\")"))
        assertTrue("no stale \"Backups have stopped\" warning", stop.contains("prefs.backupStoppedAt.setValue(0L)"))
        assertTrue(stop.contains("releasePersistableUriPermission("))
    }

    @Test
    fun `an emptied folder is not scheduled again at the next start`() {
        assertTrue(app.contains("if (folder.isNotEmpty()) BackupWorker.schedule("))
    }

    @Test
    fun `the page offers it whenever a folder is set, writable or not`() {
        val button = page.substringBefore("R.string.backup_stop)").substringAfterLast("if (")
        assertTrue(button.startsWith("folder.isNotEmpty()) {"))
        assertTrue(page.contains("stopAutomaticBackup(context, prefs)"))
    }

    @Test
    fun `both strings exist in every language`() {
        File("src/main/res").listFiles()!!
            .filter { it.name.startsWith("values") && File(it, "strings.xml").exists() }
            .map { File(it, "strings.xml").readText() }
            .filter { it.contains("name=\"backup_now\"") }
            .forEach {
                assertTrue(it.contains("name=\"backup_stop\""))
                assertTrue(it.contains("name=\"backup_stopped\""))
            }
    }
}
