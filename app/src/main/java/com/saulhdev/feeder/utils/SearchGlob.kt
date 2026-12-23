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

/** The longest pattern asked for, in letters; searchRank checks all of the query after. */
private const val GLOB_LETTERS = 40

/** How Kotlin compares two letters with ignoreCase. */
private fun fold(c: Char): Char = c.uppercaseChar().lowercaseChar()

/** Every way of writing a letter that has more than one, by its folded form. */
private val caseForms: Map<Char, String> by lazy {
    (Char.MIN_VALUE..Char.MAX_VALUE)
        .filter { !it.isSurrogate() && (it.isLetter() || fold(it) != it) }
        .groupBy(::fold)
        .filterValues { it.size > 1 }
        .mapValues { (_, forms) -> forms.joinToString("") }
}

/**
 * [text] as an SQLite GLOB pattern that finds it anywhere, in any case.
 *
 * LIKE would be shorter, but it ignores case for A to Z only: "киев" would
 * not find "Киев", nor "istanbul" "İstanbul". So each letter is written as
 * all its forms, "[кК]". It lets through at least what `contains(ignoreCase)`
 * finds, never less; the caller still ranks what comes back.
 */
fun searchGlob(text: String): String = buildString {
    append('*')
    var cut = text.take(GLOB_LETTERS)
    // Not through the middle of an emoji.
    if (cut.isNotEmpty() && cut.last().isHighSurrogate()) cut = cut.dropLast(1)
    for (c in cut) {
        val forms = caseForms[fold(c)]
        when {
            forms != null -> append('[').append(forms).append(']')
            c == '*' || c == '?' || c == '[' -> append('[').append(c).append(']')
            else -> append(c)
        }
    }
    append('*')
}
