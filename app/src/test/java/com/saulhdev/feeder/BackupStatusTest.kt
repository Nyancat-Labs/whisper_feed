package com.saulhdev.feeder

import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.ui.pages.BackupPage
import com.saulhdev.feeder.ui.pages.backupsOn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the Backup page says is on (Szept 1040). */
class BackupStatusTest : WithFeed() {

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

    /** On a phone the card is out of sight from the switches; here the whole page shows, so each is counted. */
    @Test
    fun `a switch says what leaves the phone when it is turned on`() {
        val device = s(R.string.backup_platform_on_device)
        val cloud = s(R.string.backup_platform_on_cloud)
        fun shown() = texts().let { all -> all.count { it == device } to all.count { it == cloud } }
        show { BackupPage() }
        waitForText(s(R.string.backup_off))
        assertEquals(0 to 0, shown())
        tap(s(R.string.pref_platform_cloud))
        wait("the card and the message") { shown() == 0 to 2 }
        tap(s(R.string.pref_platform_device))
        wait("the other message in its place") { shown() == 2 to 1 }
        tap(s(R.string.pref_platform_device))
        wait("the message to go with the switch") { shown() == 0 to 1 }
        val prefs = get<FeedPreferences>()
        assertTrue(prefs.platformBackupCloud.getValue())
        assertFalse(prefs.platformBackupDevice.getValue())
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
