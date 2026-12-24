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
package com.saulhdev.feeder.manager.glance

import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.data.repository.ArticleRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

/** What the glance row shows. Any field may be absent. */
data class GlanceState(
    val enabled: Boolean = false,
    /** The place that is set, or empty for none. */
    val placeName: String = "",
    /** That place's weather, or null while there is none to show. */
    val weather: GlanceWeather? = null,
    val readToday: Int = 0,
    /** Which of sunset and sunrise comes next is worked out again each time the feed is opened. */
    val openedAt: Long = 0,
)

/**
 * Backs the strip of chips above the feed.
 *
 * The two counts come from the database and update themselves. Weather does
 * not: it is a network call, so it is fetched at most once every [REFRESH_MS]
 * for one place and held in memory, and a failure leaves the previous value on
 * screen rather than blanking the chip. Nothing is fetched at all unless the
 * row is enabled and a place has been chosen, so the default install makes no
 * network request for this feature.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GlanceStateHolder(
    private val prefs: FeedPreferences,
    private val articleRepo: ArticleRepository,
    private val weatherRepo: WeatherRepository,
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    /** The last weather that came, and the coordinates it is for: another place's is not shown. */
    private val weather = MutableStateFlow<Pair<String, GlanceWeather>?>(null)

    /**
     * When the feed was last opened, as a value that can change.
     *
     * The process outlives a day: a phone left overnight would otherwise keep
     * counting from the previous midnight and report yesterday's reading as
     * today's. The day is taken again whenever the feed is opened, which is the
     * only time the count is looked at anyway.
     */
    private val openedAt = MutableStateFlow(System.currentTimeMillis())

    val state: StateFlow<GlanceState> = combine(
        prefs.glanceEnabled.get(),
        combine(prefs.glancePlaceName.get(), prefs.glancePlaceCoords.get(), ::Pair),
        // Read on this phone, not everything marked read since midnight: a
        // FreshRSS sync or one bulk Mark as read added hundreds (review 14).
        openedAt.map { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }
            .distinctUntilChanged()
            .flatMapLatest { articleRepo.readOnPhone(it) }
            .distinctUntilChanged(),
        weather,
        openedAt,
    ) { enabled, (placeName, coords), readToday, weather, openedAt ->
        GlanceState(
            enabled = enabled,
            // A name without coordinates is no place to ask the weather of.
            placeName = placeName.takeIf { coords.isNotBlank() }.orEmpty(),
            weather = weather?.takeIf { it.first == coords }?.second,
            readToday = readToday,
            openedAt = openedAt,
        )
    }.stateIn(scope, SharingStarted.Eagerly, GlanceState())

    private var tries: Job? = null
    private val asking = Mutex()

    /**
     * Fetches weather if it is enabled, a place is set, and what we have is
     * stale or another place's. For every time the feed comes into view: it is
     * a no-op most of the time.
     *
     * Asks again after a failure, for a minute and a half. The launcher
     * connects before a phone that has just started has a network, and that
     * one failed request was all there was until the app was opened (Szept 1007).
     */
    @Synchronized
    fun refreshIfStale() {
        openedAt.value = System.currentTimeMillis()
        tries?.cancel()
        tries = scope.launch {
            for (pause in PAUSES_MS) {
                delay(pause)
                if (fetchIfStale()) break
            }
        }
    }

    /** Whether nothing is left to ask for. */
    private suspend fun fetchIfStale(): Boolean = asking.withLock {
        val coords = prefs.glancePlaceCoords.getValue()
        val name = prefs.glancePlaceName.getValue()
        if (!prefs.glanceEnabled.getValue() || coords.isBlank() || name.isBlank()) return true

        val age = weather.value?.takeIf { it.first == coords }
            ?.let { System.currentTimeMillis() - it.second.fetchedAt }
        if (age != null && age in 0 until REFRESH_MS) return true

        val (lat, lon) = coords.split(",").mapNotNull { it.toDoubleOrNull() }.takeIf { it.size == 2 } ?: return true
        // A failed fetch leaves the last good reading in place; a stale
        // temperature is more useful than a chip that vanishes. One that has
        // been sent is kept, whatever is asked for meanwhile.
        val fetched = withContext(NonCancellable) {
            weatherRepo.fetch(GlancePlace(name, lat, lon))?.also { weather.value = coords to it }
        }
        fetched != null
    }

    companion object {
        /** Weather changes slowly and the chip is glanceable, not a forecast app. */
        private const val REFRESH_MS = 30 * 60 * 1000L

        /** Before the first try, and between it and the next ones. */
        private val PAUSES_MS = listOf(0L, 5_000L, 20_000L, 60_000L)
    }
}
