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

import com.saulhdev.feeder.utils.SyncLog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.documentfile.provider.DocumentFile
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.data.repository.SourcesRepository
import kotlinx.coroutines.flow.first
import com.saulhdev.feeder.manager.models.OPMLParser
import com.saulhdev.feeder.manager.models.SourceToRoom
import com.saulhdev.feeder.manager.models.writeOutputStream
import com.saulhdev.feeder.manager.sync.requestFeedSync
import com.saulhdev.feeder.utils.sloppyLinkToStrictURLNoThrows
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Keeping a copy of the subscription list somewhere that is not this phone.
 *
 * **Through the Storage Access Framework, not the Google Drive API**, and the
 * difference is worth the paragraph. Talking to Drive directly means an OAuth
 * client registered against this app's package and signing certificate, which
 * is a step the project cannot take for its users and which would have to be
 * repeated for the debug build, the release build, and anyone forking this.
 * Picking a folder needs none of that: Drive ships a `DocumentsProvider`, the
 * system's own picker offers it alongside everything else, and a persistable
 * permission means the app can keep writing there afterwards without asking
 * again.
 *
 * It is also simply better. Dropbox, OneDrive, Nextcloud and an SD card all
 * appear in the same picker, so this is not a Google feature that happens to
 * be spelled generically - it works with wherever the reader already keeps
 * things. And there is no Google dependency to declare, which matters for a
 * build that goes to F-Droid.
 *
 * What it writes is exactly what the existing export writes: the same OPML,
 * from the same code. This is a destination, not a second format.
 */
class BackupStore(
    private val context: Context,
    private val sources: SourcesRepository,
    private val dataStore: DataStore<Preferences>,
    private val articles: ArticleRepository,
    private val savedStore: SavedArticlesBackup.Store,
) {

    /** The three files a backup is, restored together or apart. */
    enum class Part { SOURCES, SAVED, SETTINGS }

    /** What happened, in terms the settings screen can say out loud. */
    sealed interface Result {
        /**
         * A backup that was written, and what it consists of.
         *
         * Two names rather than one, because a backup is two files and saying
         * only the OPML's name understates what left the phone. [settingsName]
         * is null when the settings file could not be written - the
         * subscriptions are still safe, and the screen should say which half
         * it got rather than claim both.
         */
        data class Written(
            val name: String,
            val settingsName: String?,
            val at: Long,
            /** False when the saved articles could not be written; see [backUp]. */
            val savedWritten: Boolean = true,
        ) : Result
        /** [skipped]: lines whose address isn't one, left out. */
        data class Restored(val feeds: Int, val skipped: Int = 0) : Result
        data class SettingsRestored(val count: Int) : Result
        data class SavedRestored(val count: Int) : Result
        data class FolderRestored(
            val feeds: Int,
            val settings: Int,
            val saved: Int = 0,
            /** What the reader asked for; the rest was left alone. */
            val parts: Set<Part> = Part.entries.toSet(),
            /** See [Restored]. */
            val skipped: Int = 0,
        ) : Result
        data class Exported(val feeds: Int) : Result
        data object NothingFound : Result
        /** A scheduled backup skipped: one was written within the hour. */
        data object UpToDate : Result
        data object NoDestination : Result
        data class Failed(val cause: Throwable?) : Result
    }

    /**
     * Writes the current subscription list to the chosen folder.
     *
     * One file, overwritten, rather than a dated series. A backup that
     * accumulates is a folder the reader has to tidy, and the second-newest
     * copy of a subscription list has never once been the one somebody wanted.
     */
    suspend fun backUp(treeUri: Uri?, scheduled: Boolean = false): Result = withContext(Dispatchers.IO) {
        if (treeUri == null) return@withContext Result.NoDestination
        // One writer at a time. Choosing a folder writes a backup at once and
        // schedules the daily one, which WorkManager runs straight away the
        // first time; the two met in the folder, and the second createFile
        // found the names taken and left "whisper-saved (1).json" (ADB run
        // 12 December 2026, Szept 747). The scheduled one, waiting its turn,
        // then has nothing to add to a backup written minutes before it.
        writing.withLock {
            val now = System.currentTimeMillis()
            if (scheduled && writtenRecently(lastWritten, now)) return@withLock Result.UpToDate
            writeBackup(treeUri).also { if (it is Result.Written) lastWritten = it.at }
        }
    }

    private suspend fun writeBackup(treeUri: Uri): Result = withContext(Dispatchers.IO) {
        try {
            val tree = DocumentFile.fromTreeUri(context, treeUri)
                ?: return@withContext Result.NoDestination
            if (!tree.canWrite()) return@withContext Result.NoDestination

            // Replaced rather than appended to: DocumentFile has no truncate,
            // so an existing shorter file would otherwise keep the tail of the
            // longer one it replaced and produce invalid XML. The one it
            // replaces is kept beside it; see makeRoomFor.
            makeRoomFor(DocumentBackupFolder(tree), FILE_NAME)
            val file = tree.createFile(MIME_TYPE, FILE_NAME)
                ?: return@withContext Result.Failed(null)

            // Every subscription, switched off ones included. This asked for
            // the enabled ones only, the question a sync asks, so a source
            // switched off for a while was missing from every backup.
            val byTag = sources.getAllSubscriptions()
                .groupBy { it.tags.firstOrNull().orEmpty() }

            context.contentResolver.openOutputStream(file.uri)?.use { out ->
                writeOutputStream(out, byTag)
            } ?: return@withContext Result.Failed(null)

            // Beside it, not inside it: the OPML is an interchange format and
            // has to stay one. See SettingsBackup.
            //
            // Caught separately from the OPML above. A settings file that
            // cannot be written is not a failed backup - the subscriptions,
            // which are the part nobody could reconstruct, are already on
            // disk - and reporting it as one would have the reader believe
            // they have no backup at all when they have most of it.
            val settingsWritten = runCatching {
                makeRoomFor(DocumentBackupFolder(tree), SettingsBackup.FILE_NAME)
                val settingsFile = tree.createFile("application/json", SettingsBackup.FILE_NAME)
                    ?: return@runCatching false
                context.contentResolver.openOutputStream(settingsFile.uri)?.use { out ->
                    val addresses = sources.getAllSubscriptions().associate { it.id to it.url.toString() }
                    out.write(SettingsBackup.export(dataStore, addresses).toByteArray())
                    true
                } ?: false
            }.getOrElse {
                Log.e(TAG, "Settings backup failed", it)
                false
            }

            // The third file, and caught on its own for the same reason.
            val savedWritten = runCatching {
                val saved = articles.getBookmarkedFeedItems().first()
                makeRoomFor(DocumentBackupFolder(tree), SavedArticlesBackup.FILE_NAME)
                val savedFile = tree.createFile("application/json", SavedArticlesBackup.FILE_NAME)
                    ?: return@runCatching false
                context.contentResolver.openOutputStream(savedFile.uri)?.use { out ->
                    out.write(SavedArticlesBackup.encode(saved, System.currentTimeMillis()).toByteArray())
                    true
                } ?: false
            }.getOrElse {
                Log.e(TAG, "Saved articles backup failed", it)
                false
            }

            Log.i(TAG, "Wrote backup to ${file.uri}")
            Result.Written(
                name = FILE_NAME,
                settingsName = SettingsBackup.FILE_NAME.takeIf { settingsWritten },
                at = System.currentTimeMillis(),
                savedWritten = savedWritten,
            )
        } catch (t: Throwable) {
            Log.e(TAG, "Backup failed", t)
            Result.Failed(t)
        }
    }

    /**
     * Reads a backup back in.
     *
     * Additive, like the OPML import it reuses: a feed already subscribed is
     * left alone rather than duplicated, and nothing local is removed. A
     * restore that deleted whatever the file did not mention would be a
     * different and much more dangerous operation than the word suggests.
     */
    suspend fun restore(fileUri: Uri): Result = withContext(Dispatchers.IO) {
        try {
            val before = sources.getAllSubscriptions().size
            val parser = OPMLParser(SourceToRoom())
            context.contentResolver.openInputStream(fileUri)?.use { stream ->
                parser.parseInputStream(stream)
            } ?: return@withContext Result.Failed(null)

            val after = sources.getAllSubscriptions().size
            requestFeedSync(origin = SyncLog.ORIGIN_RESTORE)
            Result.Restored(after - before, parser.skipped)
        } catch (t: Throwable) {
            Log.e(TAG, "Restore failed", t)
            Result.Failed(t)
        }
    }

    /**
     * Puts the settings back from a settings file.
     *
     * Separate from restoring the feeds, and separately chosen, because the two
     * are different in kind. Adding somebody's subscriptions to a new phone is
     * additive and safe; overwriting every preference on a phone already set up
     * the way they like it is not, and one button doing both would eventually
     * do the second to somebody who wanted the first.
     */
    suspend fun restoreSettings(fileUri: Uri): Result = withContext(Dispatchers.IO) {
        try {
            val json = context.contentResolver.openInputStream(fileUri)
                ?.bufferedReader()?.use { it.readText() }
                ?: return@withContext Result.Failed(null)
            Result.SettingsRestored(
                SettingsBackup.import(dataStore, json) { address ->
                    sources.findSourceByUrl(sloppyLinkToStrictURLNoThrows(address))?.id
                }
            )
        } catch (t: Throwable) {
            Log.e(TAG, "Settings restore failed", t)
            Result.Failed(t)
        }
    }

    /**
     * Puts saved articles back from a saved-articles file, or from an
     * export made with Sources → Export bookmarks, which is the same file.
     *
     * Additive, like the sources: nothing saved here is unsaved. Read after
     * the sources, so the articles find the sources they belong to.
     */
    suspend fun restoreSaved(fileUri: Uri): Result = withContext(Dispatchers.IO) {
        try {
            val text = context.contentResolver.openInputStream(fileUri)
                ?.bufferedReader()?.use { it.readText() }
                ?: return@withContext Result.Failed(null)
            val count = SavedArticlesBackup.restore(SavedArticlesBackup.decode(text), savedStore)
            // Their full text and pictures, which the file leaves out.
            if (count > 0) articles.onSaved?.invoke()
            Result.SavedRestored(count)
        } catch (t: Throwable) {
            Log.e(TAG, "Saved articles restore failed", t)
            Result.Failed(t)
        }
    }

    /**
     * Restores everything a chosen folder holds, in one action.
     *
     * For the first run only, and the difference from the settings screen is
     * deliberate rather than an inconsistency. There, restoring the settings is
     * a separate button because overwriting every preference on a phone the
     * reader has already arranged is dangerous. Here there is nothing to
     * overwrite - the app was installed minutes ago - so making somebody pick
     * two files out of the same folder would be ceremony protecting nothing.
     *
     * The folder is remembered as the backup destination while it is open.
     * Somebody restoring from their backup folder has just told the app where
     * their backups live, and asking again on the settings screen later would
     * be asking a question already answered.
     */
    suspend fun restoreFolder(
        treeUri: Uri,
        parts: Set<Part> = Part.entries.toSet(),
    ): Result = withContext(Dispatchers.IO) {
        try {
            val tree = DocumentFile.fromTreeUri(context, treeUri)
                ?: return@withContext Result.NoDestination

            val opml = if (Part.SOURCES !in parts) null else tree.findFile(FILE_NAME)
            // Any OPML in the folder, not only one this app wrote. Somebody
            // arriving from another reader has an export of their own under
            // whatever name that reader chose, and it is the same file.
                ?: tree.listFiles().firstOrNull { it.name?.endsWith(".opml") == true }
            val settings = if (Part.SETTINGS !in parts) null else tree.findFile(SettingsBackup.FILE_NAME)
            val saved = if (Part.SAVED !in parts) null else tree.findFile(SavedArticlesBackup.FILE_NAME)

            if (opml == null && settings == null && saved == null) {
                return@withContext Result.NothingFound
            }

            val sourcesBack = opml?.let { restore(it.uri) } as? Result.Restored
            val feeds = sourcesBack?.feeds ?: 0

            val restored = settings?.let {
                when (val result = restoreSettings(it.uri)) {
                    is Result.SettingsRestored -> result.count
                    else -> 0
                }
            } ?: 0

            // After the sources, so each article finds the one it came from.
            val savedCount = saved?.let {
                when (val result = restoreSaved(it.uri)) {
                    is Result.SavedRestored -> result.count
                    else -> 0
                }
            } ?: 0

            Result.FolderRestored(feeds, restored, savedCount, parts, sourcesBack?.skipped ?: 0)
        } catch (t: Throwable) {
            Log.e(TAG, "Folder restore failed", t)
            Result.Failed(t)
        }
    }

    /**
     * The sources alone, as one OPML file, for another reader. The same file
     * the backup writes, put wherever the reader picks rather than in the
     * backup folder.
     */
    suspend fun exportSources(fileUri: Uri): Result = withContext(Dispatchers.IO) {
        try {
            val all = sources.getAllSubscriptions()
            context.contentResolver.openOutputStream(fileUri, "wt")?.use { out ->
                writeOutputStream(out, all.groupBy { it.tags.firstOrNull().orEmpty() })
            } ?: return@withContext Result.Failed(null)
            Result.Exported(all.size)
        } catch (t: Throwable) {
            Log.e(TAG, "Export failed", t)
            Result.Failed(t)
        }
    }

    /**
     * Whether the folder already holds a Whisper backup.
     *
     * Asked before a newly chosen folder is written to. Choosing one used to
     * write a backup straight away, so a reader who backed up, reinstalled and
     * pointed the new install at the same folder had their backup replaced by
     * the empty app's within a second of choosing it - which is exactly the
     * moment the backup existed for.
     */
    suspend fun hasBackup(treeUri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val tree = DocumentFile.fromTreeUri(context, treeUri) ?: return@runCatching false
            tree.findFile(FILE_NAME) != null || tree.findFile(SettingsBackup.FILE_NAME) != null ||
                tree.findFile(SavedArticlesBackup.FILE_NAME) != null
        }.getOrDefault(false)
    }

    /** Keeps the folder writable across restarts. */
    fun remember(treeUri: Uri) {
        context.contentResolver.takePersistableUriPermission(
            treeUri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
    }

    /** Whether the folder chosen earlier can still be written to. */
    fun canWrite(treeUri: Uri?): Boolean {
        if (treeUri == null) return false
        return runCatching {
            DocumentFile.fromTreeUri(context, treeUri)?.canWrite() == true
        }.getOrDefault(false)
    }

    companion object {
        private const val TAG = "Backup"
        const val FILE_NAME = "whisper-subscriptions.opml"
        const val MIME_TYPE = "text/x-opml"
    }
}

/** The few things [makeRoomFor] asks of a folder, so it can be tested without one. */
internal interface BackupFolder {
    fun exists(name: String): Boolean
    fun delete(name: String)
    fun rename(from: String, to: String): Boolean
}

private class DocumentBackupFolder(private val tree: DocumentFile) : BackupFolder {
    override fun exists(name: String) = tree.findFile(name) != null
    override fun delete(name: String) {
        tree.findFile(name)?.delete()
    }
    override fun rename(from: String, to: String) =
        runCatching { tree.findFile(from)?.renameTo(to) == true }.getOrDefault(false)
}

/** "whisper-subscriptions.opml" -> "whisper-subscriptions.previous.opml". */
internal fun previousName(name: String): String {
    val dot = name.lastIndexOf('.')
    return if (dot <= 0) "$name.previous" else name.substring(0, dot) + ".previous" + name.substring(dot)
}

/**
 * Clears the way for a new backup file, keeping the one it replaces.
 *
 * One copy back, not a dated series: enough that a backup written over by
 * mistake - the new install's empty one over the old phone's - can still be
 * had, without a folder that fills up. A folder that cannot rename gets the
 * old behaviour, the file deleted, since the new backup has to go somewhere.
 */
internal fun makeRoomFor(folder: BackupFolder, name: String) {
    if (!folder.exists(name)) return
    val previous = previousName(name)
    folder.delete(previous)
    if (!folder.rename(name, previous)) folder.delete(name)
}

/** Held while a backup is written; process-wide, whoever holds a BackupStore. */
private val writing = Mutex()

/** When this process last wrote a backup; read and written under [writing]. */
private var lastWritten = 0L

/** How long after a backup the scheduled one has nothing to add. */
internal const val BACKUP_FRESH_MS = 60 * 60 * 1000L

internal fun writtenRecently(lastRun: Long, now: Long): Boolean =
    lastRun in 1..now && now - lastRun < BACKUP_FRESH_MS
