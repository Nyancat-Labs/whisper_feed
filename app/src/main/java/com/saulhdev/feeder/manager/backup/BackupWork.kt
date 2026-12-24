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
import android.util.Log
import android.widget.Toast
import com.saulhdev.feeder.R
import com.saulhdev.feeder.utils.ApplicationCoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Backups, restores, imports and exports, run apart from the page they are
 * started on.
 *
 * They were part of the page, so going back, or only turning the phone,
 * stopped them half-way without a word: a backup with one of its three files,
 * a restore with some of the sources (Szept 1003). Here they finish, and what
 * came of them is said on the page, or over whatever is on the screen once
 * that page has been left.
 */
class BackupWork(private val context: Context, private val scope: ApplicationCoroutineScope) {
    private val turn = Mutex()
    private val messages = MutableSharedFlow<String>()
    private val _busy = MutableStateFlow(false)

    /** What the page that is open shows. */
    val said: SharedFlow<String> = messages

    /** Whether something is running. */
    val busy: StateFlow<Boolean> = _busy

    /** Runs [work], one piece at a time, and says the text it ends with, if any. */
    fun start(work: suspend () -> String?): Job = scope.launch(Dispatchers.IO) {
        val text = turn.withLock {
            _busy.value = true
            try {
                work()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Backup work failed", e)
                context.getString(R.string.backup_failed)
            } finally {
                _busy.value = false
            }
        } ?: return@launch
        if (messages.subscriptionCount.value > 0) messages.emit(text)
        else withContext(Dispatchers.Main) { Toast.makeText(context, text, Toast.LENGTH_LONG).show() }
    }

    private companion object {
        const val TAG = "BackupWork"
    }
}
