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

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.data.db.NeoFeedDb
import com.saulhdev.feeder.manager.models.writeOutputStream
import com.saulhdev.feeder.manager.sync.greader.GoogleReaderState
import java.io.File

/**
 * What Google's backup of the phone gets of Whisper: the three files its own
 * backup folder holds, and not the database they come from.
 *
 * Google keeps 25 MB for an app, and nothing at all of one that has more. A
 * month of articles from a hundred sources is past that, and can be fetched
 * again; the sources, the settings and the saved articles can't, and are
 * small.
 *
 * On a new phone Android puts the three back as it installs Whisper, and the
 * first start restores from them.
 */
object CloudBackup {
    /** Made here for Android to read, and gone again once it has. */
    private const val OUT = "cloud_backup"

    /** Where Android puts them back: not in [OUT], so one left there is never taken for one to restore. */
    private const val IN = "cloud_restore"

    /** Makes the three files and hands each to [give], which has read it when it returns. */
    suspend fun write(context: Context, db: NeoFeedDb, settings: DataStore<Preferences>, give: (File) -> Unit) {
        val dir = File(context.filesDir, OUT)
        try {
            dir.mkdirs()
            val all = db.feedSourceDao().loadAllFeeds()
            File(dir, BackupStore.FILE_NAME).let { file ->
                file.outputStream().use { writeOutputStream(it, all.groupBy { feed -> feed.tags.firstOrNull().orEmpty() }) }
                give(file)
            }
            File(dir, SettingsBackup.FILE_NAME).let { file ->
                file.writeText(
                    SettingsBackup.export(
                        settings, all.associate { it.id to it.url.toString() }, GoogleReaderState.aliases(context),
                    )
                )
                give(file)
            }
            File(dir, SavedArticlesBackup.FILE_NAME).let { file ->
                val saved = db.feedArticleDao().loadAllBookmarkedFeedItems()
                file.writeText(SavedArticlesBackup.encode(saved, System.currentTimeMillis()))
                give(file)
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    /**
     * Where [file], as Android puts it back, is to go: one of the three to
     * wait for the first start, any other where it was. Android names the
     * folders by their real path, which can differ from the app's own.
     */
    fun placeFor(context: Context, file: File): File =
        if (file.canonicalFile.parentFile == File(context.filesDir, OUT).canonicalFile) {
            File(File(context.filesDir, IN), file.name)
        } else file

    /**
     * Restores what Android has put back, if anything, and returns what came
     * of it. The welcome screens stay away, unless there turn out to be no
     * sources to show.
     */
    suspend fun restore(context: Context, store: BackupStore, prefs: FeedPreferences): BackupStore.Result? {
        val dir = File(context.filesDir, IN)
        if (dir.list().isNullOrEmpty()) return null
        prefs.onboardingSeen.setValue(true)
        val outcome = store.restoreFiles(dir)
        if (outcome !is BackupStore.Result.FolderRestored || BackupStore.Part.SOURCES in outcome.unread) {
            prefs.onboardingSeen.setValue(false)
        }
        dir.deleteRecursively()
        return outcome
    }
}
