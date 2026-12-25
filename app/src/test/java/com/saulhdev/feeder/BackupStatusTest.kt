package com.saulhdev.feeder

import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.ui.pages.BackupPage
import com.saulhdev.feeder.ui.pages.backupsOn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** What the Backup page says is on (Szept 1040). */
class BackupStatusTest : WithPages() {

    private val nothing get() = listOf(s(R.string.backup_off), s(R.string.backup_only_time))

    @Test
    fun `it says that nothing leaves the phone only while nothing does`() {
        val prefs = get<FeedPreferences>()
        show { BackupPage() }
        nothing.forEach(::waitForText)
        for ((switch, words) in listOf(
            prefs.platformBackupDevice to R.string.backup_platform_on_device,
            prefs.platformBackupCloud to R.string.backup_platform_on_cloud,
        )) {
            switch.setValue(true)
            waitForText(s(words))
            nothing.forEach { assertFalse(it, it in texts()) }
            switch.setValue(false)
            nothing.forEach(::waitForText)
            assertFalse(s(words) in texts())
        }
    }

    @Test
    fun `everything that is on is named`() {
        val here = "content://com.android.externalstorage.documents/tree/primary%3ABackup"
        val away = "content://org.example.cloud/tree/1"
        val phone = R.string.backup_platform_on_device
        val google = R.string.backup_platform_on_cloud
        assertEquals(emptyList<Int>(), backupsOn("", toNewPhone = false, toGoogle = false))
        assertEquals(listOf(phone, google), backupsOn("", toNewPhone = true, toGoogle = true))
        assertEquals(listOf(R.string.backup_on_cloud), backupsOn(away, toNewPhone = false, toGoogle = false))
        // "It is on this phone, so nothing leaves it", which a copy at Google makes untrue.
        assertEquals(listOf(R.string.backup_on_device), backupsOn(here, toNewPhone = false, toGoogle = false))
        assertEquals(listOf(R.string.backup_on_cloud, google), backupsOn(here, toNewPhone = false, toGoogle = true))
    }
}
