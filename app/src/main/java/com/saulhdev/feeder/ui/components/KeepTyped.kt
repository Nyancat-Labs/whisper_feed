package com.saulhdev.feeder.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable

/**
 * Keeps what the reader [typed] when that is held in a view model.
 *
 * A view model outlives a turn or a fold, but not Android closing the app in
 * the background: the search page came back with an empty box over the
 * ordinary feed (Szept 1192). Call it before the text is collected, so the
 * page is first drawn with it.
 */
@Composable
fun KeepTyped(typed: () -> String, restore: (String) -> Unit) {
    rememberSaveable(
        saver = Saver<Unit, String>(
            save = { typed() },
            restore = { if (typed().isEmpty() && it.isNotEmpty()) restore(it) },
        ),
    ) { }
}
