package com.saulhdev.feeder

import android.app.backup.BackupAgent
import android.app.backup.FullBackupDataOutput
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import android.os.Process
import android.os.UserHandle
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStoreFile
import com.saulhdev.feeder.data.db.NeoFeedDb
import com.saulhdev.feeder.manager.backup.BackupStore
import com.saulhdev.feeder.manager.backup.CloudBackup
import com.saulhdev.feeder.manager.backup.PlatformBackupAgent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter
import java.io.File
import java.nio.file.Files

/**
 * Szept 1004: Android's own backup never took anything of Whisper, whatever
 * the two switches on the Backup page said.
 */
@Config(shadows = [SentFiles::class])
class PlatformBackupTest : WithAppData() {

    private var agent = PlatformBackupAgent()

    /** An agent as Android starts it: with a context, the route and the direction, and nothing else of the app. */
    private fun startAgent(route: Int, direction: Int) {
        // As on every phone: a folder for libraries, and the app's own folder
        // being the one that opens with the lock screen. The simulated phone
        // has none of the first and two of the second.
        context.applicationInfo.nativeLibraryDir = File(context.dataDir, "lib").path
        ReflectionHelpers.setField(
            ReflectionHelpers.getField<Any>(context.baseContext, "mPackageInfo"), "mCredentialProtectedDataDirFile", context.dataDir,
        )
        // The manifest names the rules (checked below); the simulated phone's older reader skips that line.
        ReflectionHelpers.setField(context.applicationInfo, "dataExtractionRulesRes", R.xml.data_extraction_rules)
        // Android keeps the rules it read, with the folders of the test before.
        ReflectionHelpers.getStaticField<MutableMap<*, *>>(Class.forName("android.app.backup.FullBackup"), "kPackageBackupSchemeMap").clear()
        agent = PlatformBackupAgent().also {
            ReflectionHelpers.callInstanceMethod<Unit>(it, "attach", ClassParameter.from(Context::class.java, context))
            ReflectionHelpers.callInstanceMethod<Unit>(
                it, "onCreate",
                ClassParameter.from(UserHandle::class.java, Process.myUserHandle()),
                ClassParameter.from(Int::class.javaPrimitiveType, route),
                ClassParameter.from(Int::class.javaPrimitiveType, direction),
            )
        }
    }

    @Before
    fun nothingSent() {
        SentFiles.sent.clear()
        forgetAlone()
    }

    @After
    fun forgetAlone() {
        PlatformBackupAgent::class.java.getDeclaredField("alone").apply { isAccessible = true }.set(null, null)
    }

    private fun backUp(flags: Int): Map<String, String> {
        SentFiles.sent.clear()
        startAgent(route = if (flags == 0) TO_CLOUD else TO_PHONE, direction = BACKUP)
        agent.onFullBackup(
            ReflectionHelpers.callConstructor(
                FullBackupDataOutput::class.java,
                ClassParameter.from(Long::class.javaPrimitiveType, 25L * 1024 * 1024),
                ClassParameter.from(Int::class.javaPrimitiveType, flags),
            )
        )
        return SentFiles.sent.toMap()
    }

    private fun toGoogle() = backUp(0)
    private fun toNewPhone() = backUp(BackupAgent.FLAG_DEVICE_TO_DEVICE_TRANSFER)
    private fun toIphone() = backUp(BackupAgent.FLAG_CROSS_PLATFORM_DATA_TRANSFER_IOS)

    @Test
    fun `Android is told to ask for whole files, with the app out of the way`() {
        assertTrue(context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP != 0)
        assertTrue(context.applicationInfo.flags and FLAG_FULL_BACKUP_ONLY != 0)
        assertEquals(PlatformBackupAgent::class.java.name, context.applicationInfo.backupAgentName)
        val alone = "android.app.backup.PROPERTY_USE_RESTRICTED_BACKUP_MODE"
        assertEquals(PackageManager.PROPERTY_USE_RESTRICTED_BACKUP_MODE, alone)
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(Regex("\"$alone\"\\s+android:value=\"true\"").containsMatchIn(manifest))
        assertTrue(manifest.contains("android:dataExtractionRules=\"@xml/data_extraction_rules\""))
    }

    @Test
    fun `the switches are read when Android starts Whisper without its own start-up`() {
        stopKoin()
        write("pref_platform_backup_device", true)
        assertTrue(toNewPhone().isNotEmpty())
        assertEquals("asked separately", emptyMap<String, String>(), toGoogle())
        // The settings file is opened once, however often Android asks.
        assertTrue(toNewPhone().isNotEmpty())
    }

    /** As the app left it: written and closed. */
    private fun write(name: String, on: Boolean) = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + Job())
        PreferenceDataStoreFactory.create(scope = scope) { context.preferencesDataStoreFile("neo_feed") }
            .edit { it[booleanPreferencesKey(name)] = on }
        scope.coroutineContext.job.cancelAndJoin()
    }

    @Test
    fun `with both switches off nothing is given`() {
        prefs.platformBackupCloud.setValue(false)
        prefs.platformBackupDevice.setValue(false)
        assertEquals(emptyMap<String, String>(), toGoogle())
        assertEquals(emptyMap<String, String>(), toNewPhone())
    }

    @Test
    fun `an iPhone gets nothing`() {
        prefs.platformBackupCloud.setValue(true)
        prefs.platformBackupDevice.setValue(true)
        assertEquals(emptyMap<String, String>(), toIphone())
    }

    @Test
    fun `a new phone gets everything but the sign-in`() {
        prefs.platformBackupDevice.setValue(true)
        File(context.filesDir, "one.txt.gz").writeText("text")
        context.getDatabasePath("NeoFeed").apply { parentFile!!.mkdirs() }.writeText("database")
        for (name in listOf("whisper_account", "whisper_account_sealed", "greader_state"))
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().putString("a", "b").commit()
        val sent = toNewPhone().keys
        assertTrue(sent.toString(), sent.containsAll(listOf("f/one.txt.gz", "db/NeoFeed", "sp/greader_state.xml", "f/datastore/neo_feed.preferences_pb")))
        assertTrue(sent.toString(), sent.none { "whisper_account" in it })
    }

    @Test
    fun `Google gets three small files, and the new phone's first start restores from them`() {
        NeoFeedDb::class.java.getDeclaredField("instance").apply { isAccessible = true }.set(null, db)
        feed(4, title = "One", url = "https://example.org/one", tag = "News")
        feed(7, title = "Two", url = "https://example.org/two")
        article("a", title = "Kept", feedId = 7, saved = 1, link = "https://example.org/two/a")
        article("b", title = "Not kept", feedId = 7, link = "https://example.org/two/b")
        prefs.platformBackupCloud.setValue(true)
        prefs.syncRange.setValue("1m")
        val sent = toGoogle()
        assertEquals(
            setOf("f/cloud_backup/whisper-subscriptions.opml", "f/cloud_backup/whisper-settings.json", "f/cloud_backup/whisper-saved.json"),
            sent.keys,
        )
        assertFalse("nothing is left behind", File(context.filesDir, "cloud_backup").exists())
        assertFalse(sent.values.any { "Not kept" in it })

        // The new phone: Android puts the files back, then Whisper starts.
        sql("DELETE FROM Article")
        sql("DELETE FROM Feeds")
        prefs.syncRange.setValue("1w")
        prefs.onboardingSeen.setValue(false)
        // By the folder's other name, as on a phone: /data/data for the app's own /data/user/0.
        val otherName = File(context.cacheDir, "other").toPath()
        Files.createSymbolicLink(otherName, context.dataDir.toPath())
        sent.forEach { (path, text) -> putBack(File(otherName.toFile(), "files/" + path.removePrefix("f/")), text) }
        assertFalse(File(context.filesDir, "cloud_backup").exists())
        val outcome = runBlocking { CloudBackup.restore(context, get(), prefs) } as BackupStore.Result.FolderRestored
        assertEquals(2, outcome.feeds)
        assertEquals(1, outcome.saved)
        assertEquals(emptySet<BackupStore.Part>(), outcome.unread)
        assertEquals(listOf("https://example.org/one", "https://example.org/two"), strings("SELECT url FROM Feeds ORDER BY url"))
        assertEquals(listOf("Kept"), strings("SELECT title FROM Article WHERE bookmarked = 1"))
        assertEquals("1m", prefs.syncRange.getValue())
        assertTrue(prefs.onboardingSeen.getValue())
        assertNull("once", runBlocking { CloudBackup.restore(context, get(), prefs) })
    }

    @Test
    fun `a Google backup that can't be read leaves the welcome screens to come`() {
        prefs.onboardingSeen.setValue(false)
        putBack(File(context.filesDir, "cloud_backup/whisper-subscriptions.opml"), "cut off")
        assertTrue(runBlocking { CloudBackup.restore(context, get(), prefs) } is BackupStore.Result.Failed)
        assertFalse(prefs.onboardingSeen.getValue())
        assertNull(runBlocking { CloudBackup.restore(context, get(), prefs) })
    }

    @Test
    fun `any other file goes back where it was`() {
        putBack(File(context.filesDir, "one.txt.gz"), "text")
        assertEquals("text", File(context.filesDir, "one.txt.gz").readText())
    }

    private fun putBack(file: File, text: String) {
        startAgent(TO_CLOUD, RESTORE)
        val stored = File(context.cacheDir, "stored").apply { writeText(text) }
        ParcelFileDescriptor.open(stored, ParcelFileDescriptor.MODE_READ_ONLY).use {
            agent.onRestoreFile(it, stored.length(), file, BackupAgent.TYPE_FILE, 384, 1000)
        }
    }

    private companion object {
        // Android's own numbers for these, which are hidden.
        const val FLAG_FULL_BACKUP_ONLY = 1 shl 26
        const val TO_CLOUD = 0
        const val TO_PHONE = 1
        const val BACKUP = 0
        const val RESTORE = 1
    }
}

/** What an agent hands to Android: by kind of folder and path, with the text. */
@Implements(className = "android.app.backup.FullBackup", isInAndroidSdk = false)
class SentFiles {
    companion object {
        val sent = mutableMapOf<String, String>()

        @JvmStatic
        @Implementation
        fun backupToTar(
            packageName: String?, domain: String?, link: String?, root: String?, path: String?, output: FullBackupDataOutput?,
        ): Int {
            val file = File(path!!)
            if (file.isFile) sent["$domain/" + file.path.removePrefix(root!!).removePrefix("/")] = file.readText()
            return 0
        }
    }
}
