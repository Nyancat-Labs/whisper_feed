package com.saulhdev.feeder

import com.saulhdev.feeder.data.content.SyncAccount
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.manager.backup.BackupStore
import com.saulhdev.feeder.manager.backup.CloudBackup
import com.saulhdev.feeder.manager.backup.SettingsBackup
import com.saulhdev.feeder.manager.sync.greader.GoogleReaderState
import com.saulhdev.feeder.manager.sync.greader.matchFeeds
import com.saulhdev.feeder.manager.sync.service.SyncOutcome
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A source the server keeps under an address of another site stays one source
 * (Szept 1063). Its title is the same, but that alone doesn't pair two sites
 * (Szept 997), so what an earlier sync knew has to be remembered.
 */
class SameFeedRememberedTest : WithServer() {
    private val here = "203.0.113.1/feed"
    private val there = "198.51.100.9/front"
    private val pair = mapOf(there to here)

    private fun paper(): ReaderServer = server().apply {
        feeds = listOf(ServerFeed(9, "The Paper", "https://$there", "https://198.51.100.9/"))
    }

    private fun paperHere() = feed(1, "The Paper", url = "https://$here")

    private val addresses get() = strings("SELECT url FROM Feeds ORDER BY url")
    private val ReaderServer.edits get() = sent.filter { "subscription/edit" in it }

    private fun synced(account: SyncAccount) = sync(account).let { assertTrue("$it", it is SyncOutcome.Success) }

    /** The three files, as the backup writes them, in a folder of their own. */
    private fun backUp(): File {
        val dir = File(context.cacheDir, "backup").apply { deleteRecursively(); mkdirs() }
        runBlocking { CloudBackup.write(context, db, get()) { it.copyTo(File(dir, it.name)) } }
        return dir
    }

    @Test
    fun `signing out and in again doesn't subscribe it twice`() {
        paperHere()
        sites { Answer(404) }
        val server = paper()
        val account = signedIn(server)
        GoogleReaderState.setAliases(context, pair)
        synced(account)
        assertEquals("one to begin with", listOf("https://$here"), addresses)

        account.signOut()
        account.signIn(server.address, "reader", "token")
        synced(account)
        assertEquals(listOf("https://$here"), addresses)
        assertEquals(emptyList<String>(), server.edits)
    }

    @Test
    fun `nor does a restore on a new phone, and signing in there`() {
        paperHere()
        sites { Answer(404) }
        GoogleReaderState.setAliases(context, pair)
        val files = backUp()

        // The new phone.
        sql("DELETE FROM Feeds")
        context.getSharedPreferences("greader_state", 0).edit().clear().commit()
        val back = runBlocking { get<BackupStore>().restoreFiles(files) } as BackupStore.Result.FolderRestored
        assertEquals(1, back.feeds)
        val server = paper()
        synced(signedIn(server))
        assertEquals(listOf("https://$here"), addresses)
        assertEquals(emptyList<String>(), server.edits)
    }

    @Test
    fun `what this phone knows comes before what a backup says`() {
        val files = backUp()
        File(files, SettingsBackup.FILE_NAME).writeText(
            """{"version":1,"app":"whisper","settings":[],"sameFeeds":{"$there":"example.org/old","example.org/b":"example.org/c"}}"""
        )
        GoogleReaderState.setAliases(context, pair)
        runBlocking { get<BackupStore>().restoreFiles(files) }
        assertEquals(pair + ("example.org/b" to "example.org/c"), GoogleReaderState.aliases(context))
    }

    @Test
    fun `a server that doesn't have it doesn't make the phone forget`() {
        paperHere()
        sites { Answer(404) }
        val account = signedIn(server(2))
        GoogleReaderState.setAliases(context, pair)
        synced(account)
        assertEquals(pair, GoogleReaderState.aliases(context))
    }

    @Test
    fun `a removed feed's pair gives way to one that is here`() {
        // Its address was edited: the same feed, found by its title.
        val edited = matchFeeds(mapOf("a/new" to "A"), mapOf("b/a" to "A"), mapOf("b/a" to "a/old"), setOf("a/old"))
        assertEquals(mapOf("b/a" to "a/new"), edited.serverAs)
        // The server has the removed address as well: each stays what it is.
        val both = matchFeeds(emptyMap(), mapOf("b/a" to "A", "a/old" to "A"), mapOf("b/a" to "a/old"), setOf("a/old"))
        assertEquals(mapOf("b/a" to "b/a", "a/old" to "a/old"), both.serverAs)
        // Not removed since the last sync, as after a new sign-in: new here.
        assertEquals(mapOf("b/a" to "b/a"), matchFeeds(emptyMap(), mapOf("b/a" to "A"), mapOf("b/a" to "a/old")).serverAs)
    }

    @Test
    fun `a file without the pairs, or with nonsense for them, has none`() {
        assertEquals(emptyMap<String, String>(), SettingsBackup.sameFeeds("""{"app":"whisper","settings":[]}"""))
        assertEquals(emptyMap<String, String>(), SettingsBackup.sameFeeds("""{"app":"whisper","sameFeeds":[1]}"""))
        assertEquals(emptyMap<String, String>(), SettingsBackup.sameFeeds("no file"))
        assertEquals(
            mapOf("a" to "b"),
            SettingsBackup.sameFeeds("""{"app":"whisper","sameFeeds":{"a":"b","c":4,"":"d","e":"","f\tg":"h","i":{}}}"""),
        )
    }

    @Test
    fun `deleted here, it goes from the server and doesn't come back`() {
        paperHere()
        sites { Answer(404) }
        val server = paper()
        val account = signedIn(server)
        GoogleReaderState.setAliases(context, pair)
        synced(account)
        runBlocking { get<SourcesRepository>().deleteSources(listOf(1L)) }
        synced(account)
        assertTrue("${server.edits}", server.edits.any { "ac=unsubscribe" in it && ("feed%2F9" in it || "feed/9" in it) })
        assertEquals(emptyList<String>(), addresses)
    }
}
