/*
 * This file is part of Whisper
 * Copyright (c) 2026   Whisper contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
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

/**
 * Which articles the reader's blocked words take (Szept 789).
 *
 * Whole words, in what the reader sees of an article: its title, summary
 * and author. Until 14 December a word was looked for as a plain substring
 * of all that run together, plus the link and the full text, so "sport"
 * took every article from any site with "sport" in its address (CBS Sports
 * stored nothing, Szept 743) and every story about transport or a passport
 * from anywhere else, without a word on the screen.
 *
 * A word still catches its plural and possessive ("sport" takes "Sports"
 * and "sport's"), and a blocked phrase is matched as written ("premier
 * league"). Letters and digits on either side make it a different word.
 */
class BlockedWords(words: Collection<String>) {
    private val patterns: List<Regex> = words
        .map { it.trim().lowercase() }
        .filter { it.isNotEmpty() }
        .distinct()
        .map { Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(it) + "(?:s|es|'s|’s)?(?![\\p{L}\\p{N}])") }

    val isEmpty: Boolean get() = patterns.isEmpty()

    /** Whether any blocked word stands in one of [fields]. */
    fun blocks(vararg fields: String?): Boolean {
        if (patterns.isEmpty()) return false
        val text = fields.filterNotNull().joinToString("\n").lowercase()
        return patterns.any { it.containsMatchIn(text) }
    }

    companion object {
        /**
         * Changes whenever the rule above does, so that each feed is read
         * once more under the new rule rather than skipped as identical to
         * its last download (see parseSettingsKey).
         */
        const val RULE = "words2"
    }
}
