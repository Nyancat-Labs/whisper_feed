package com.saulhdev.feeder.utils

// Example strings
// www.youtube.com/embed/cjxnVO9RpaQ
// www.youtube.com/embed/cjxnVO9RpaQ?feature=oembed
// www.youtube.com/embed/cjxnVO9RpaQ/theoretical_crap
// www.youtube.com/embed/cjxnVO9RpaQ/crap?feature=oembed
// www.youtube-nocookie.com/embed/cjxnVO9RpaQ
internal val YoutubeIdPattern = """youtube(?:-nocookie)?\.com/embed/([\w-]*)""".toRegex()

/** YouTube's own words where an id would stand: the address of a list or of a channel's live video. */
private val NOT_AN_ID = setOf("", "videoseries", "live_stream")

/**
 * Other players, by the address of the page that plays one video. Opened as
 * it is, in the browser; no preview picture, as finding one means asking the
 * service for it before the reader wants the video.
 */
private val PLAYER_PAGE =
    """^https?://(?:player\.vimeo\.com/video/|(?:content\.jwplatform|cdn\.jwplayer)\.com/players/|(?:www|geo)\.dailymotion\.com/(?:embed/video/|player))"""
        .toRegex()

/** The video an embedded frame shows, or null when it is something else. */
fun getVideo(src: String?): Video? {
    if (src == null) return null
    val videoId = YoutubeIdPattern.find(src)?.groupValues?.get(1)
    return when {
        videoId != null && videoId !in NOT_AN_ID -> Video(
            src = src,
            // https, like everything else the app fetches. Cleartext is
            // blocked by the network policy, so this address could only
            // ever have failed.
            imageUrl = "https://img.youtube.com/vi/$videoId/hqdefault.jpg",
            link = "https://www.youtube.com/watch?v=$videoId"
        )

        videoId != null || PLAYER_PAGE.containsMatchIn(src) -> Video(src = src, imageUrl = null, link = src)
        else -> null
    }
}

/** The video a link in the text leads to, or null when it leads to something else. The link stays as it is: it may name a moment. */
fun getLinkedVideo(link: String): Video? {
    getVideo(link)?.let { return it }
    val id = YOUTUBE_LINK.find(link)?.groupValues?.get(1)
    return when {
        id != null -> Video(src = link, imageUrl = "https://img.youtube.com/vi/$id/hqdefault.jpg", link = link)
        VIMEO_LINK.containsMatchIn(link) -> Video(src = link, imageUrl = null, link = link)
        else -> null
    }
}

private val YOUTUBE_LINK =
    """^https?://(?:youtu\.be/|(?:www\.|m\.)?youtube\.com/(?:watch\?(?:[^#]*&)?v=|shorts/|live/))([\w-]{11})(?![\w-])""".toRegex()
private val VIMEO_LINK = """^https?://(?:www\.)?vimeo\.com/\d+""".toRegex()

data class Video(
    val src: String,
    val imageUrl: String?,
    // Youtube needs a different link than embed links
    val link: String
)
