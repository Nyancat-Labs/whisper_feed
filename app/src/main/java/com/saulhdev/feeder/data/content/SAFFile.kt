package com.saulhdev.feeder.data.content

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import com.saulhdev.feeder.R
import java.io.FileInputStream
import java.io.IOException
import java.io.OutputStream

/**
 * Opens [uri] to be written as a whole new file; throws when it can't be.
 *
 * "w" on its own leaves the end of an older, longer file standing on Android
 * 10 and later: an export over last month's then had two endings, and no
 * other app would read it (Szept 1003). A provider that doesn't know "wt"
 * still gets "w".
 */
fun ContentResolver.openToReplace(uri: Uri): OutputStream =
    runCatching { openOutputStream(uri, "wt") }.getOrElse { openOutputStream(uri, "w") }
        ?: throw IOException("Nothing to write to at $uri")

// Source: Neo Store
class SAFFile(context: Context, val uri: Uri) {

    private val mContext: Context = context

    fun read(): String? {
        try {
            val pfd = mContext.contentResolver.openFileDescriptor(uri, "r")
            val inStream = FileInputStream(pfd?.fileDescriptor).buffered()

            return try {
                inStream.reader().readText()
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to read the chosen file", t)
                null
            } finally {
                inStream.close()
                pfd?.close()
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to read the chosen file", t)
            return null
        }
    }

    fun delete(): Boolean {
        return try {
            mContext.contentResolver.delete(uri, null, null) != 0
        } catch (e: UnsupportedOperationException) {
            DocumentFile.fromSingleUri(mContext, uri)?.delete() ?: false
        }
    }

    fun share(context: Context) {
        val shareTitle = context.getString(R.string.share)
        val shareText = context.getString(R.string.file_share_text)
        val shareIntent = Intent(Intent.ACTION_SEND)
        shareIntent.type = MAIN_MIME_TYPE
        shareIntent.putExtra(Intent.EXTRA_STREAM, uri)
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, shareTitle)
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText)
        context.startActivity(Intent.createChooser(shareIntent, shareTitle))
    }

    companion object {
        const val TAG: String = "SAFFile"

        const val MAIN_MIME_TYPE = "application/octet-stream"
        const val BOOKMARKS_EXTENSION = "bkm"
        const val BOOKMARKS_MIME_TYPE = "application/vnd.neostore.bkm"
        val BOOKMARKS_MIME_ARRAY = arrayOf(BOOKMARKS_MIME_TYPE, MAIN_MIME_TYPE)
    }
}