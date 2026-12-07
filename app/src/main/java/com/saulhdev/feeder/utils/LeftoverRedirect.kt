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

import okhttp3.HttpUrl
import okhttp3.Interceptor

/**
 * A redirect OkHttp gave back instead of following (Szept 563).
 *
 * OkHttp follows redirects itself, and leniently: spaces, backslashes,
 * non-ASCII and scheme-less addresses all resolve. A 3xx reaches the picture
 * loader only when the `Location` is missing or cannot be read as a web
 * address at all. The ADB run on 7 December counted 12 such pictures in 289,
 * every one "http 301", with no way to tell which case it was.
 *
 * This names the case in the response's message, which Coil carries into its
 * error and [ImageTrace.reasonOf] into the report, without the address. And
 * where the address is only wrong in a way a browser would forgive (a port
 * that is not a number, stray spaces in the host), it tries once more there.
 *
 * Above OkHttp's own redirect handling, so the retry goes through the https
 * upgrade and the private-network guard like any other request, and never
 * comes back through here: one retry at most.
 */
object LeftoverRedirect {

    const val NO_LOCATION = "no Location"
    const val OTHER_SCHEME = "Location not web"
    const val BAD_PORT = "Location bad port"
    const val BAD_HOST = "Location bad host"
    const val NOT_FOLLOWED = "not followed"

    /** Every label above, for [ImageTrace.reasonOf] to recognise. */
    val LABELS = listOf(NO_LOCATION, OTHER_SCHEME, BAD_PORT, BAD_HOST, NOT_FOLLOWED)

    private val REDIRECTS = setOf(300, 301, 302, 303, 307, 308)
    private val SCHEME = Regex("""^([A-Za-z][A-Za-z0-9+.\-]*):""")
    private val AUTHORITY = Regex("""^(https?://)([^/?#]*)(.*)$""", RegexOption.IGNORE_CASE)

    val interceptor = Interceptor { chain ->
        val request = chain.request()
        val response = chain.proceed(request)
        if (response.code !in REDIRECTS) return@Interceptor response
        val from = response.request.url
        val location = response.header("Location")
        val repaired = repaired(from, location)
        if (repaired != null && repaired != from) {
            response.close()
            return@Interceptor chain.proceed(request.newBuilder().url(repaired).build())
        }
        response.newBuilder().message(problem(from, location)).build()
    }

    /** Why OkHttp did not follow this redirect, as one of [LABELS]. */
    fun problem(from: HttpUrl, location: String?): String {
        val trimmed = location?.trim().orEmpty()
        if (trimmed.isEmpty()) return NO_LOCATION
        if (from.resolve(trimmed) != null) return NOT_FOLLOWED
        val scheme = SCHEME.find(trimmed)?.groupValues?.get(1)?.lowercase()
        if (scheme != null && scheme != "http" && scheme != "https") return OTHER_SCHEME
        val authority = AUTHORITY.find(trimmed)?.groupValues?.get(2).orEmpty()
        val port = authority.substringAfterLast('@').substringAfter(':', "")
        if (port.isNotEmpty() && !authority.endsWith("]") && port.toIntOrNull() !in 1..65535) return BAD_PORT
        return BAD_HOST
    }

    /**
     * The address a browser would have gone to, where that is clear: the
     * port dropped when it is not a number, spaces taken out of the host.
     * Null when there is nothing safe to try.
     */
    fun repaired(from: HttpUrl, location: String?): HttpUrl? {
        val trimmed = location?.trim().orEmpty()
        if (trimmed.isEmpty() || from.resolve(trimmed) != null) return null
        val parts = AUTHORITY.find(trimmed)?.groupValues ?: return null
        var authority = parts[2].replace(" ", "")
        val port = authority.substringAfterLast('@').substringAfter(':', "")
        if (port.isNotEmpty() && port.toIntOrNull() !in 1..65535) {
            authority = authority.dropLast(port.length + 1)
        }
        return from.resolve(parts[1] + authority + parts[3])
    }
}
