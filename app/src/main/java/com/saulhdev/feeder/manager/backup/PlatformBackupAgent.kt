/*
 * This file is part of Whisper
 * Copyright (c) 2026   Whisper contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.saulhdev.feeder.manager.backup

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.content.Context
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.saulhdev.feeder.data.content.FeedPreferences.Companion.provideDataStore
import com.saulhdev.feeder.data.db.NeoFeedDb
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.koin.core.context.GlobalContext
import java.io.File

/**
 * The reader's answer to Android's own backup, asked before anything is sent.
 *
 * `allowBackup` is a manifest attribute read by the system at install time and
 * there is no API to change it - `BackupManager` can request a backup pass but
 * cannot enable or disable one. So a settings switch cannot turn the platform
 * backup on and off directly. What it *can* do is decide what the app hands
 * over when the system asks, which is what this is: the system starts a backup,
 * this agent looks at what the reader chose, and writes nothing if they have
 * not asked for it.
 *
 * **The two routes are separate questions and get separate answers.** A
 * device-to-device transfer is a direct copy to the reader's next phone with
 * no server anywhere in it. A cloud backup puts the same data in Google's
 * hands. Somebody can quite reasonably want the first and not the second, and
 * `getTransportFlags()` says which one is running, so they are asked twice
 * rather than once.
 *
 * Both are off until turned on. A default that uploads somebody's reading
 * history before they have opened the app is not a choice they made.
 *
 * **What each route gets differs too.** A new phone gets everything Whisper
 * keeps but the sign-in; Google gets the three files in [CloudBackup].
 *
 * Until 1.0.9 neither ever ran (Szept 1004). The manifest named this class
 * without fullBackupOnly, so Android asked for the older kind of backup, piece
 * by piece, which is not kept here; and the two switches were asked of the
 * app's own start-up, which Android leaves out when it starts an app for this.
 */
class PlatformBackupAgent : BackupAgent() {

    override fun onFullBackup(data: FullBackupDataOutput) {
        // getTransportFlags arrived in API 28, and this app runs on 26. Below
        // that there is no device-to-device transfer to tell apart - the
        // feature did not exist - so every backup is a cloud backup and is
        // gated by the stricter of the two switches.
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) data.transportFlags else 0
        if (flags and TO_IPHONE != 0) {
            Log.i(TAG, "Declined a transfer to an iPhone: there is no Whisper there to read it")
            return
        }
        val deviceToDevice = flags and FLAG_DEVICE_TO_DEVICE_TRANSFER != 0
        val allowed = runCatching { isAllowed(deviceToDevice) }
            .onFailure { Log.w(TAG, "Could not read the switches", it) }
            .getOrDefault(false)

        if (!allowed) {
            // Returning without calling super writes nothing at all. The
            // system sees an app with no data rather than an error, which is
            // exactly what somebody who left both switches off asked for.
            Log.i(TAG, "Declined ${route(deviceToDevice)}: not enabled by the reader")
            return
        }

        Log.i(TAG, "Allowing ${route(deviceToDevice)}")
        if (deviceToDevice) super.onFullBackup(data)
        else runBlocking {
            val here = this@PlatformBackupAgent
            CloudBackup.write(here, NeoFeedDb.getInstance(here), settings(here)) { fullBackupFile(it, data) }
        }
    }

    /**
     * Reads the choice, refusing if it cannot be read: failing closed sends
     * nothing, and failing open would send everything.
     */
    private fun isAllowed(deviceToDevice: Boolean): Boolean {
        val key = booleanPreferencesKey(
            if (deviceToDevice) KEY_DEVICE_TRANSFER else KEY_CLOUD
        )
        return runBlocking { settings(this@PlatformBackupAgent).data.first()[key] } == true
    }

    /** On the new phone, before Whisper's first start there. */
    override fun onRestoreFile(
        data: ParcelFileDescriptor, size: Long, destination: File, type: Int, mode: Long, mtime: Long,
    ) = super.onRestoreFile(data, size, CloudBackup.placeFor(this, destination), type, mode, mtime)

    override fun onQuotaExceeded(backupDataBytes: Long, quotaBytes: Long) {
        Log.w(TAG, "Refused as too large: $backupDataBytes bytes, $quotaBytes allowed")
    }

    private fun route(deviceToDevice: Boolean) =
        if (deviceToDevice) "device-to-device transfer" else "cloud backup"

    // Key/value backup is not used - everything here is full-data backup, and
    // these two are abstract on the base class rather than optional.
    override fun onBackup(
        oldState: ParcelFileDescriptor?,
        data: BackupDataOutput?,
        newState: ParcelFileDescriptor?,
    ) = Unit

    override fun onRestore(
        data: BackupDataInput?,
        appVersionCode: Int,
        newState: ParcelFileDescriptor?,
    ) = Unit

    private companion object {
        const val TAG = "PlatformBackup"

        /** FLAG_CROSS_PLATFORM_DATA_TRANSFER_IOS, which only the newest Android has a name for. */
        const val TO_IPHONE = 8

        private var alone: DataStore<Preferences>? = null

        /**
         * The app's own settings when it is up, else the same file opened
         * here, once to a process: a second one on the same file throws.
         */
        fun settings(context: Context): DataStore<Preferences> =
            GlobalContext.getOrNull()?.get() ?: synchronized(this) {
                alone ?: provideDataStore(context).also { alone = it }
            }

        // Named here rather than imported from FeedPreferences: this class is
        // built by the system before anything else, and reaching into the
        // preference graph for two strings would be a lot of machinery to load
        // at the one moment it is least wanted.
        const val KEY_DEVICE_TRANSFER = "pref_platform_backup_device"
        const val KEY_CLOUD = "pref_platform_backup_cloud"
    }
}
