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

/**
 * A picture address asking for at least [slotWidthPx] pixels, where the
 * publisher's image server takes the width as a parameter.
 *
 * The Register's feed (Labrador CMS) names every picture
 * `image.theregister.com/?imageId=N&width=800`, and the server makes whatever
 * width it is asked for. 800 is a third short of a 1080-pixel phone's card,
 * and the lead card, taller at 4:3, stretched it by half again: on the owner's
 * phone every Register picture looked blocky while other sources, which send
 * 1200 or more, were sharp (Szept 934). Asking for the card's width costs a
 * larger download and nothing in memory, since Coil still decodes to the slot.
 *
 * Only addresses with both an `imageId` and a `width` parameter, the Labrador
 * shape, are touched; a width is only raised, to 1200 or 1600, and only when
 * the slot is wider than the width asked for, so thumbnails keep the feed's. A literal `&amp;` in such an address (an escaping slip in a few
 * stored ones) is read as `&`.
 */
fun sizedImageUrl(url: String, slotWidthPx: Int): String {
    val query = url.indexOf('?')
    if (query < 0 || slotWidthPx <= 0) return url
    val fixed = if (url.indexOf("&amp;", query) >= 0) {
        url.substring(0, query) + url.substring(query).replace("&amp;", "&")
    } else url
    val params = fixed.substring(query + 1).substringBefore('#').split('&')
    if (params.none { it.startsWith("imageId=") }) return url
    val widthParam = params.firstOrNull { it.startsWith("width=") } ?: return url
    val current = widthParam.removePrefix("width=").toIntOrNull() ?: return url
    if (current >= slotWidthPx) return fixed
    val wanted = if (slotWidthPx <= 1200) 1200 else 1600
    if (current >= wanted) return fixed
    return fixed.replaceFirst(
        Regex("([?&])width=$current(?=&|#|$)"),
        "$1width=$wanted",
    )
}
