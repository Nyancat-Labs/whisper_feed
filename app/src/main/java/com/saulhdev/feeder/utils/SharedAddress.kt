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
package com.saulhdev.feeder.utils

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.saulhdev.feeder.MainActivity

/**
 * The web address in text shared to Whisper, or null when there is none.
 *
 * Browsers share the bare address; other apps put a headline before it or
 * their own name after it. So the first http(s) or feed address counts,
 * without the punctuation of the sentence around it. An address without
 * https:// counts only when it is all there is: in a sentence it could be
 * any word with a dot in it.
 */
fun sharedAddress(text: String): String? {
    val written = ADDRESS.find(text)?.value?.withoutSentence()
    val address = written ?: text.trim().takeIf { it.isNotEmpty() && it.none(Char::isWhitespace) } ?: return null
    return address.takeIf { webAddressOrNull(it) != null }
}

/** The address another app shared, "" when what it shared holds none, null for any other intent. */
fun Intent.sharedAddress(): String? {
    if (action != Intent.ACTION_SEND) return null
    // Anything may be in there, from any app.
    val text = runCatching { getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString() }.getOrNull().orEmpty()
    return sharedAddress(text.take(LONGEST_SHARE)).orEmpty()
}

/** Whisper's own Share menu, without Whisper in it: what it shares is an article or a report, not a source. */
fun Context.chooserForOthers(share: Intent, title: CharSequence): Intent =
    Intent.createChooser(share, title).putExtra(
        Intent.EXTRA_EXCLUDE_COMPONENTS,
        arrayOf(ComponentName(this, MainActivity::class.java)),
    )

/** Drops what belongs to the sentence: "(see https://example.org/a)." A bracket opened in the address stays. */
private fun String.withoutSentence(): String {
    var s = this
    while (s.isNotEmpty()) {
        val last = s.last()
        val drop = last in ".,;:!?\"'»”’…*" ||
            (last == ')' && s.count { it == ')' } > s.count { it == '(' }) ||
            (last == ']' && s.count { it == ']' } > s.count { it == '[' })
        if (!drop) break
        s = s.dropLast(1)
    }
    return s
}

private const val LONGEST_SHARE = 20_000
private val ADDRESS = Regex("""(?:feed:(?://)?)?https?://[^\s<>"]+|feed://[^\s<>"]+""", RegexOption.IGNORE_CASE)
