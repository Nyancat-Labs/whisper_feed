package com.saulhdev.feeder.ui.pages

import com.saulhdev.feeder.ui.components.asWritten
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import com.saulhdev.feeder.ui.icons.phosphor.ThumbsDown
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.TextButton
import com.saulhdev.feeder.data.db.models.FeedItem
import kotlinx.coroutines.flow.Flow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.saulhdev.feeder.R
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.ui.components.ActionButton
import com.saulhdev.feeder.ui.components.DeSelectAll
import com.saulhdev.feeder.ui.components.ComposeSwitchView
import com.saulhdev.feeder.ui.components.ExpandableItemsBlock
import com.saulhdev.feeder.ui.components.OutlinedActionButton
import com.saulhdev.feeder.ui.components.SelectChip
import com.saulhdev.feeder.ui.icons.Phosphor
import com.saulhdev.feeder.ui.icons.phosphor.ArrowUUpLeft
import com.saulhdev.feeder.ui.icons.phosphor.Check
import com.saulhdev.feeder.ui.icons.phosphor.CheckCircle
import com.saulhdev.feeder.utils.READ_HIDE
import com.saulhdev.feeder.utils.readVisibilityAfterReset
import com.saulhdev.feeder.utils.readVisibilityOnShow
import com.saulhdev.feeder.utils.extensions.koinNeoViewModel
import com.saulhdev.feeder.viewmodels.MarkReadRange
import com.saulhdev.feeder.viewmodels.SortFilterViewModel
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.saulhdev.feeder.data.entity.SORT_CHRONOLOGICAL
import com.saulhdev.feeder.ui.components.BlockTextIndent
import com.saulhdev.feeder.ui.components.ChoiceButtons
import com.saulhdev.feeder.ui.icons.phosphor.Article
import com.saulhdev.feeder.ui.icons.phosphor.Hash
import com.saulhdev.feeder.ui.icons.phosphor.Rss
import com.saulhdev.feeder.ui.icons.phosphor.ArrowsDownUp
import com.saulhdev.feeder.viewmodels.markReadChoices
import java.text.NumberFormat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.koin.compose.koinInject
import com.saulhdev.feeder.data.content.asState

/** Not a listSaver: that keeps nothing of an empty list, and everything switched on came back as it was before. */
private val stagedSaver = Saver<SnapshotStateList<String>, ArrayList<String>>({ ArrayList(it) }, { it.toMutableStateList() })

@OptIn(
    ExperimentalCoroutinesApi::class,
    ExperimentalLayoutApi::class
)
@Composable
fun SortFilterSheet(
    viewModel: SortFilterViewModel = koinNeoViewModel(),
    prefs: FeedPreferences = koinInject(),
    // Both or neither. The app passes them; the launcher panel has no undo
    // for a batch of reads yet, so it does not offer one.
    markReadCounts: (suspend (nowMs: Long) -> Map<MarkReadRange, Int>)? = null,
    onMarkRead: ((MarkReadRange, nowMs: Long) -> Unit)? = null,
    /** Today's "Not interested", and the way back for each. Both or neither. */
    dismissedToday: Flow<List<FeedItem>>? = null,
    onBringBack: ((FeedItem) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val nestedScrollConnection = rememberNestedScrollInteropConnection()
    val state by viewModel.sheetState.collectAsState()

    var sortPrefVar by prefs.sortingFilter
    var sortAscPrefVar by prefs.sortingAsc
    var sourcesPrefVar by prefs.sourcesFilter
    var tagsPrefVar by prefs.tagsFilter
    var readVisibilityPrefVar by prefs.readVisibility
    val readVisibility by prefs.readVisibility.asState()
    // Staged until Apply, like everything else in this sheet. A control that
    // acts the moment it is touched, sitting above an Apply button, leaves the
    // reader unsure which of the two did the work. Staged through a turn or a
    // fold too, which threw the choices away (Szept 1192).
    var showReadOption by rememberSaveable(readVisibility) {
        mutableStateOf(readVisibility != READ_HIDE)
    }

    var sortOption by rememberSaveable(state.sortFilter.sort) {
        mutableStateOf(state.sortFilter.sort)
    }
    var sortAscOption by rememberSaveable(state.sortFilter.sortAsc) {
        mutableStateOf(state.sortFilter.sortAsc)
    }
    val sourcesOption = rememberSaveable(state.sortFilter.sourcesFilter, saver = stagedSaver) {
        mutableStateListOf(*state.sortFilter.sourcesFilter.toTypedArray())
    }

    val tagsOption = rememberSaveable(state.sortFilter.tagsFilter, saver = stagedSaver) {
        mutableStateListOf(*state.sortFilter.tagsFilter.toTypedArray())
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        bottomBar = {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                HorizontalDivider(thickness = 2.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedActionButton(
                        modifier = Modifier.weight(1f),
                        text = stringResource(id = R.string.action_reset),
                        icon = Phosphor.ArrowUUpLeft,
                        positive = false,
                    ) {
                        sortPrefVar = prefs.sortingFilter.defaultValue
                        sortAscPrefVar = prefs.sortingAsc.defaultValue
                        sourcesPrefVar = prefs.sourcesFilter.defaultValue
                        tagsPrefVar = prefs.tagsFilter.defaultValue
                        // Undoes the sheet's Hide, never a Keep or Fade set
                        // in Settings: see readVisibilityAfterReset.
                        val afterReset = readVisibilityAfterReset(
                            prefs.readVisibility.getValue(),
                            prefs.readVisibilityBeforeHide.getValue(),
                        )
                        if (afterReset != prefs.readVisibility.getValue()) {
                            readVisibilityPrefVar = afterReset
                        }
                        onDismiss()
                    }
                    ActionButton(
                        text = stringResource(id = R.string.action_apply),
                        icon = Phosphor.Check,
                        modifier = Modifier.weight(1f),
                        positive = true,
                        onClick = {
                            sortPrefVar = sortOption
                            sortAscPrefVar = sortAscOption
                            sourcesPrefVar = sourcesOption.toSet()
                            tagsPrefVar = tagsOption.toSet()
                            // Turning them back on restores whichever of Keep
                            // or Fade was set when this switch hid them. It
                            // used to be Keep every time, which quietly undid
                            // a Fade chosen in Settings.
                            if (showReadOption) {
                                if (readVisibility == READ_HIDE) {
                                    readVisibilityPrefVar = readVisibilityOnShow(
                                        prefs.readVisibilityBeforeHide.getValue()
                                    )
                                }
                            } else {
                                if (readVisibility != READ_HIDE) {
                                    prefs.readVisibilityBeforeHide.set(readVisibility)
                                }
                                readVisibilityPrefVar = READ_HIDE
                            }
                            onDismiss()
                        }
                    )
                }
            }
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .padding(
                    bottom = paddingValues.calculateBottomPadding(),
                    start = paddingValues.calculateStartPadding(LayoutDirection.Ltr),
                    end = paddingValues.calculateEndPadding(LayoutDirection.Ltr),
                )
                .nestedScroll(nestedScrollConnection)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            item {
                ExpandableItemsBlock(
                    heading = stringResource(id = R.string.sorting_order),
                    icon = Phosphor.ArrowsDownUp,
                    preExpanded = true,
                ) {
                    // Two button groups, what to sort by and which way, in
                    // plain words (review 4, brief 8.4). It was chips above a
                    // segmented Ascending/Descending: two kinds of control for
                    // one kind of choice.
                    ChoiceButtons(
                        options = prefs.sortingFilter.entries,
                        selected = sortOption,
                        onSelect = {
                            // A new kind of order starts the natural way
                            // round. One switch serves both rows, so Title
                            // A–Z carried over as Date "Oldest first", and
                            // Date's newest first became Title Z–A (owner,
                            // 30 November). Flipping it afterwards still works.
                            if (it != sortOption) sortAscOption = defaultSortAsc(it)
                            sortOption = it
                        },
                    )
                    ChoiceButtons(
                        options = sortDirections(sortOption),
                        selected = if (sortAscOption) SORT_ASC else SORT_DESC,
                        onSelect = { sortAscOption = it == SORT_ASC },
                    )
                }
            }

            item {
                // The way back. Hiding read articles is set in Settings, but
                // the filter that made something vanish is the one place a
                // reader looks for it - and a switch buried two screens away
                // is indistinguishable from the articles being gone for good.
                ComposeSwitchView(
                    titleId = R.string.show_read_articles,
                    icon = Phosphor.Article,
                    isChecked = showReadOption,
                    onCheckedChange = { showReadOption = it },
                    index = 0,
                    groupSize = 1,
                )
            }

            if (dismissedToday != null && onBringBack != null) item {
                DismissedTodayBlock(dismissedToday, onBringBack)
            }

            if (markReadCounts != null && onMarkRead != null) item {
                MarkReadBlock(
                    counts = markReadCounts,
                    onMark = { range, now ->
                        onMarkRead(range, now)
                        onDismiss()
                    },
                )
            }

            item {
                ExpandableItemsBlock(
                    heading = stringResource(id = R.string.title_sources),
                    icon = Phosphor.Rss,
                    preExpanded = sourcesOption.isNotEmpty(),
                ) {
                    DeSelectAll(state.activeSources.map { it.id.toString() }, sourcesOption)
                    OnOffChips(
                        state.activeSources.sortedBy { it.title.lowercase() }.map { it.id.toString() to it.title },
                        off = sourcesOption,
                    )
                }
            }

            item {
                ExpandableItemsBlock(
                    heading = stringResource(id = R.string.source_tags),
                    icon = Phosphor.Hash,
                    preExpanded = tagsOption.isNotEmpty(),
                ) {
                    DeSelectAll(state.activeTags.map { it }, tagsOption)
                    OnOffChips(state.activeTags.sortedBy { it.lowercase() }.map { it to it }, off = tagsOption)
                }
            }
        }
    }
}

/**
 * A chip for each of [options], a key and its name, on unless its key is in [off].
 *
 * What is off is looked up in one set for all of them. Each chip kept the
 * whole list as a text of its own, to tell when it changed: megabytes with a
 * few hundred sources off, and more with every tap. It didn't look at whose
 * chip it was either, so a source that came in while the sheet was open
 * showed its neighbour's tick.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnOffChips(options: List<Pair<String, String>>, off: SnapshotStateList<String>) {
    val isOff = off.toSet()
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (id, name) ->
            key(id) {
                val checked = id !in isOff
                SelectChip(text = name, checked = checked) { if (checked) off.add(id) else off.remove(id) }
            }
        }
    }
}

/**
 * What was turned down today, each with a way back.
 *
 * Here because this sheet is where a reader looks for something the feed no
 * longer shows. Acts at once, like Mark as read below it: bringing one back
 * is not a filter to stage until Apply. Today only, so it stays short; the
 * articles themselves are kept until they age out like any other.
 */
@Composable
private fun DismissedTodayBlock(
    dismissed: Flow<List<FeedItem>>,
    onBringBack: (FeedItem) -> Unit,
) {
    val items by dismissed.collectAsState(initial = emptyList())
    ExpandableItemsBlock(
        heading = stringResource(R.string.dismissed_today) +
            if (items.isNotEmpty()) " \u00b7 ${items.size}" else "",
        icon = Phosphor.ThumbsDown,
        preExpanded = false,
    ) {
        Text(
            text = stringResource(
                if (items.isEmpty()) R.string.dismissed_today_empty else R.string.dismissed_today_summary
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = BlockTextIndent),
        )
        items.forEach { item -> DismissedRow(item, onBringBack) }
    }
}

/** One dismissed article with its way back; also used by [DismissedPage]. */
@Composable
internal fun DismissedRow(item: FeedItem, onBringBack: (FeedItem) -> Unit) {
    Row(
        // Apart, so each title reads as its own (owner's screenshot,
        // 20 October: two ran together).
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.contentTitle,
                style = MaterialTheme.typography.bodyMedium.asWritten(),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.feedTitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(onClick = { onBringBack(item) }) {
            Text(stringResource(R.string.dismissed_bring_back))
        }
    }
}

/**
 * Marking read, in the sheet but not of it.
 *
 * Everything else here is staged until Apply; these act the moment they are
 * tapped, close the sheet, and are offered back in the feed. So they are
 * buttons rather than chips, under their own heading, with a line saying so -
 * a control that looks like a filter and marks four hundred articles read is
 * the one mistake this sheet must not invite.
 *
 * Each shows what it would mark, counted when the sheet opened, and the
 * marking uses that same moment so the number and the result agree.
 */
@Composable
private fun MarkReadBlock(
    counts: suspend (nowMs: Long) -> Map<MarkReadRange, Int>,
    onMark: (MarkReadRange, nowMs: Long) -> Unit,
) {
    val now = remember { System.currentTimeMillis() }
    val counted by produceState<Map<MarkReadRange, Int>?>(null) { value = counts(now) }
    ExpandableItemsBlock(
        heading = stringResource(R.string.mark_read_title),
        icon = Phosphor.CheckCircle,
        preExpanded = true,
    ) {
        Text(
            text = stringResource(R.string.mark_read_pick),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = BlockTextIndent),
        )
        // One joined row, 1 h · 24 h · 48 h · All, each with what it would
        // mark beneath (review 8, option A). Four full-width outlined buttons
        // were the heaviest thing in the sheet for its least used action.
        // A choice that would mark the same as a wider one is left out
        // (review 7); see markReadChoices.
        val shown = counted?.let(::markReadChoices) ?: return@ExpandableItemsBlock
        val last = shown.size - 1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            shown.forEachIndexed { i, range ->
                val count = counted?.get(range) ?: 0
                val full = stringResource(range.label()) + " \u00b7 " +
                    pluralStringResource(R.plurals.mark_read_unread, count, count)
                FilledTonalButton(
                    onClick = { onMark(range, now) },
                    enabled = count > 0,
                    shape = joinedShape(i, last),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = full },
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(range.shortLabel()), maxLines = 1)
                        Text(
                            text = NumberFormat.getIntegerInstance().format(count),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private const val SORT_ASC = "asc"
private const val SORT_DESC = "desc"

/** The natural direction for [sort]: newest first by date, A–Z by title or source. */
internal fun defaultSortAsc(sort: String): Boolean = sort != SORT_CHRONOLOGICAL

/** Which way, in words that fit what is sorted: by date, or alphabetically. */
@Composable
private fun sortDirections(sort: String): Map<String, String> =
    if (sort == SORT_CHRONOLOGICAL) linkedMapOf(
        SORT_DESC to stringResource(R.string.sort_newest_first),
        SORT_ASC to stringResource(R.string.sort_oldest_first),
    ) else linkedMapOf(
        SORT_ASC to stringResource(R.string.sort_a_to_z),
        SORT_DESC to stringResource(R.string.sort_z_to_a),
    )

/** A connected group's corners: round on the outside ends, tight between. */
private fun joinedShape(index: Int, last: Int): Shape {
    val round = CornerSize(50)
    val tight = CornerSize(4.dp)
    return when {
        last == 0 -> RoundedCornerShape(round, round, round, round)
        index == 0 -> RoundedCornerShape(round, tight, tight, round)
        index == last -> RoundedCornerShape(tight, round, round, tight)
        else -> RoundedCornerShape(tight, tight, tight, tight)
    }
}

private fun MarkReadRange.shortLabel(): Int = when (this) {
    MarkReadRange.Everything -> R.string.mark_read_short_all
    MarkReadRange.OlderThanHour -> R.string.mark_read_short_hour
    MarkReadRange.OlderThanDay -> R.string.mark_read_short_day
    MarkReadRange.OlderThanTwoDays -> R.string.mark_read_short_two_days
}

private fun MarkReadRange.label(): Int = when (this) {
    MarkReadRange.Everything -> R.string.mark_read_everything
    MarkReadRange.OlderThanHour -> R.string.mark_read_older_hour
    MarkReadRange.OlderThanDay -> R.string.mark_read_older_day
    MarkReadRange.OlderThanTwoDays -> R.string.mark_read_older_two_days
}
