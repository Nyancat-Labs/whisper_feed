package com.saulhdev.feeder

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import org.robolectric.Robolectric
import java.io.File
import java.nio.file.Files

/**
 * A folder another app offers, as the phone's own storage does: what the
 * folder and file pickers answer with.
 *
 * Opened with "w", a file keeps what it had beyond the new text, as it does
 * on Android 10 and later; with "wt" it doesn't.
 *
 * A plain provider answering as a DocumentsProvider would: that class takes
 * no question in the form Robolectric asks it in.
 */
class FakeFolder : ContentProvider() {
    val dir: File = Files.createTempDirectory("folder").toFile()

    /** No room for another byte. Linux only; see [canFill]. */
    var full = false

    /** The folder, as its picker gives it. */
    val uri: Uri get() = DocumentsContract.buildTreeDocumentUri(AUTHORITY, ROOT)

    /** One file in it, as its picker gives it. */
    fun uri(name: String): Uri = DocumentsContract.buildDocumentUri(AUTHORITY, "$ROOT/$name")

    operator fun get(name: String): String? = File(dir, name).takeIf { it.exists() }?.readText()
    operator fun set(name: String, text: String) = File(dir, name).writeText(text)
    val names: List<String> get() = dir.list().orEmpty().sorted()

    private val Uri.file: File
        get() = DocumentsContract.getDocumentId(this).let { if (it == ROOT) dir else File(dir, it.removePrefix("$ROOT/")) }

    override fun onCreate() = true

    override fun query(uri: Uri, columns: Array<String>?, where: String?, args: Array<String>?, order: String?): Cursor {
        val files = if (uri.lastPathSegment == "children") dir.listFiles().orEmpty().sorted()
        else listOf(uri.file).filter { it.exists() }
        val asked = columns ?: arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME)
        return MatrixCursor(asked).apply {
            files.forEach { file -> addRow(asked.map { column(it, file, folder = file == dir) }.toTypedArray()) }
        }
    }

    private fun column(name: String, file: File, folder: Boolean): Any? = when (name) {
        Document.COLUMN_DOCUMENT_ID -> if (folder) ROOT else "$ROOT/${file.name}"
        Document.COLUMN_DISPLAY_NAME -> file.name
        Document.COLUMN_MIME_TYPE -> if (folder) Document.MIME_TYPE_DIR else "application/octet-stream"
        Document.COLUMN_FLAGS -> Document.FLAG_SUPPORTS_WRITE or Document.FLAG_SUPPORTS_DELETE or
                Document.FLAG_SUPPORTS_RENAME or Document.FLAG_DIR_SUPPORTS_CREATE
        Document.COLUMN_SIZE -> file.length()
        Document.COLUMN_LAST_MODIFIED -> file.lastModified()
        else -> null
    }

    @Suppress("DEPRECATION")
    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val about = extras!!.getParcelable<Uri>("uri")!!
        fun named(name: String) = Bundle().apply {
            putParcelable("uri", DocumentsContract.buildDocumentUriUsingTree(about, "$ROOT/$name"))
        }
        return when (method) {
            "android:createDocument" -> named(extras.getString(Document.COLUMN_DISPLAY_NAME)!!.also { File(dir, it).createNewFile() })
            "android:renameDocument" -> named(extras.getString(Document.COLUMN_DISPLAY_NAME)!!.also { about.file.renameTo(File(dir, it)) })
            "android:deleteDocument" -> Bundle().apply { about.file.delete() }
            else -> error(method)
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (full && mode != "r") return ParcelFileDescriptor.open(FULL, ParcelFileDescriptor.MODE_WRITE_ONLY)
        val flags = ParcelFileDescriptor.parseMode(mode)
        return ParcelFileDescriptor.open(uri.file, if (mode == "w") flags and ParcelFileDescriptor.MODE_TRUNCATE.inv() else flags)
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, where: String?, args: Array<String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, where: String?, args: Array<String>?) = 0

    companion object {
        private const val AUTHORITY = "com.example.folder"
        private const val ROOT = "root"
        private val FULL = File("/dev/full")

        val canFill: Boolean get() = FULL.exists()

        fun open(): FakeFolder = Robolectric.buildContentProvider(FakeFolder::class.java).create(AUTHORITY).get()
    }
}
