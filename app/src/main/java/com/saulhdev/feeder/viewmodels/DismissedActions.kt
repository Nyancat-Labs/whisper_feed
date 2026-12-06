package com.saulhdev.feeder.viewmodels

import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.data.db.models.FeedItem
import kotlinx.coroutines.flow.first

/**
 * Bringing a dismissed article back, shared by the feed's sort-and-filter
 * sheet and the Dismissed page in Settings (Szept 569), so the two can never
 * differ: back into the feed, and the weighting its dismissal added taken
 * back, if it added some.
 */
internal suspend fun bringBackDismissed(repo: ArticleRepository, prefs: FeedPreferences, item: FeedItem) {
    val count = repo.unhideArticle(item.id, item.feed.id)
    if (count > 0 && count % DISMISSALS_PER_LESS == 0) adjustSourceAffinity(prefs, item.sourceId, 1)
}

/** Moves a source's learned weighting by [delta]; stored as "source:score" entries. */
internal suspend fun adjustSourceAffinity(prefs: FeedPreferences, sourceId: String, delta: Int) {
    val scores = prefs.sourceAffinity.get().first().mapNotNull { entry ->
        val at = entry.lastIndexOf(':')
        if (at <= 0) null
        else entry.substring(0, at) to (entry.substring(at + 1).toIntOrNull() ?: 0)
    }.toMap()
    val updated = scores + (sourceId to ((scores[sourceId] ?: 0) + delta))
    prefs.sourceAffinity.setValue(updated.map { "${it.key}:${it.value}" }.toSet())
}
