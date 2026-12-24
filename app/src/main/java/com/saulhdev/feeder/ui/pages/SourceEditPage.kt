/*
 * This file is part of Neo Feed
 * Copyright (c) 2025   Neo Feed Team <saulhdev@hotmail.com>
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

package com.saulhdev.feeder.ui.pages

import androidx.compose.ui.res.pluralStringResource
import com.saulhdev.feeder.ui.components.rememberOnSyncServer
import androidx.compose.material3.LinearProgressIndicator
import com.saulhdev.feeder.ui.icons.phosphor.MagnifyingGlass
import com.saulhdev.feeder.viewmodels.FeedPreview
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import com.saulhdev.feeder.ui.components.BasePreference
import com.saulhdev.feeder.ui.components.SegmentedTabButton
import com.saulhdev.feeder.ui.icons.phosphor.GearSix
import com.saulhdev.feeder.ui.icons.phosphor.Article
import com.saulhdev.feeder.ui.icons.phosphor.ArrowSquareOut
import com.saulhdev.feeder.ui.icons.phosphor.Browser
import com.saulhdev.feeder.ui.theme.SEGMENT_GAP
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester.Companion.FocusRequesterFactory.component1
import androidx.compose.ui.focus.FocusRequester.Companion.FocusRequesterFactory.component2
import androidx.compose.ui.focus.FocusRequester.Companion.createRefs
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.saulhdev.feeder.R
import org.koin.compose.koinInject
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.data.entity.SourceEditViewState
import com.saulhdev.feeder.data.entity.keepEdits
import com.saulhdev.feeder.ui.components.ActionButton
import com.saulhdev.feeder.ui.components.ComposeSwitchView
import com.saulhdev.feeder.ui.components.OutlinedActionButton
import com.saulhdev.feeder.ui.components.ViewWithActionBar
import com.saulhdev.feeder.ui.components.dialog.ActionsDialogUI
import com.saulhdev.feeder.ui.components.traceFocus
import com.saulhdev.feeder.ui.icons.Phosphor
import com.saulhdev.feeder.ui.icons.phosphor.Check
import com.saulhdev.feeder.ui.icons.phosphor.TrashSimple
import com.saulhdev.feeder.utils.extensions.interceptKey
import com.saulhdev.feeder.utils.extensions.koinNeoViewModel
import com.saulhdev.feeder.utils.webAddressOrNull
import com.saulhdev.feeder.viewmodels.SourceEditViewModel
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.saulhdev.feeder.ui.icons.phosphor.Plus
import com.saulhdev.feeder.viewmodels.SourceListViewModel
import com.saulhdev.feeder.data.content.asState


@Composable
fun SourceEditPage(
    feedId: Long = -1,
    viewModel: SourceEditViewModel = koinNeoViewModel(),
    onDismiss: (() -> Unit),
) {
    val title = stringResource(id = R.string.edit_rss)
    val viewState by viewModel.viewState.collectAsState()
    val preview by viewModel.preview.collectAsState()
    // Every category already in use, so one can be picked rather than retyped.
    val sourcesViewModel: SourceListViewModel = koinNeoViewModel()
    val sourcesState by sourcesViewModel.state.collectAsState()
    val allTags = sourcesState.allTags
    val prefs: FeedPreferences = koinInject()
    val fullTextForAll by prefs.fullTextForAllFeeds.asState()
    // Initialise once per feed and do not overwrite user edits when viewState re-emits.
    // Saveable, all that the reader did here: turning or unfolding the phone
    // rebuilds the page, and what they had typed was gone (Szept 1005).
    val editState = rememberSaveable(feedId) { mutableStateOf(viewState) }
    var newTag by rememberSaveable(feedId) { mutableStateOf("") }
    var hasEdited by rememberSaveable(feedId) { mutableStateOf(false) }
    // What the form held before the reader touched it, so a late load keeps
    // their changes (keepEdits); and whether this source's own row has
    // arrived, without which Save could write another source's values.
    var started by rememberSaveable(feedId) { mutableStateOf(editState.value) }
    var hasLoaded by remember(feedId) { mutableStateOf(false) }
    var loadedHere by remember(feedId) { mutableStateOf(false) }
    val showDialog = rememberSaveable(feedId) { mutableStateOf(false) }
    // Save was pressed on an address that isn't one; the field says so.
    var notAnAddress by rememberSaveable(feedId) { mutableStateOf(false) }

    LaunchedEffect(feedId) {
        viewModel.setFeedId(feedId)
        if (feedId != -1L) {
            val freshFeed = viewModel.loadFeed(feedId)
            if (freshFeed != null) {
                val fresh = SourceEditViewState(
                    title = freshFeed.title,
                    url = freshFeed.url.toString(),
                    tag = freshFeed.tag,
                    fullTextByDefault = freshFeed.fullTextByDefault,
                    fullTextOff = freshFeed.fullTextOff,
                    isEnabled = freshFeed.isEnabled,
                    showInAll = freshFeed.showInAll,
                    openMode = freshFeed.openMode,
                )
                // Asked after the load, not before it: the reader may have
                // changed something while it was on its way.
                editState.value = if (hasEdited) keepEdits(started, editState.value, fresh) else fresh
                started = fresh
                hasLoaded = true
                loadedHere = true
            }
        }
    }

    LaunchedEffect(viewState) {
        if (!hasLoaded && !hasEdited && viewState.url.isNotBlank()) {
            editState.value = viewState
            started = viewState
            hasLoaded = true
        }
    }

    ViewWithActionBar(
        title = title,
        showBackButton = true,
        onBackAction = onDismiss,
        bottomBar = {
            // The buttons used to sit flush against the bottom of the display,
            // under the gesture bar, separated from the form by a two-pixel
            // rule - so the most consequential control on the screen was the
            // one hardest to hit and closest to the edge.
            //
            // A surface of its own with room around it, clear of the system
            // bars and lifted by the keyboard, which is what Material's bottom
            // button group is and what every picker on the phone already does.
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 3.dp,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    OutlinedActionButton(
                        text = stringResource(id = R.string.action_delete),
                        icon = Phosphor.TrashSimple,
                        positive = false,
                        destructive = true,
                    ) {
                        showDialog.value = true
                    }
                    ActionButton(
                        text = stringResource(R.string.action_save),
                        icon = Phosphor.Check,
                        modifier = Modifier.weight(1f),
                        positive = true,
                        enabled = loadedHere || feedId == -1L,
                    ) {
                        // A category typed but not committed with the + button
                        // is still a category the reader asked for. Losing it
                        // because they pressed Save instead of Done is the
                        // kind of thing nobody reports and everybody notices.
                        val pending = newTag.trim()
                        val toSave =
                            if (pending.isEmpty()) editState.value
                            else {
                                val tags = editState.value.tag
                                    .split(",").map(String::trim).filter(String::isNotEmpty)
                                    .toSet() + pending
                                editState.value.copy(tag = tags.joinToString(","))
                            }
                        // One nobody touched is not asked about: it may be an
                        // old one, and this may be about the category.
                        if (toSave.url != started.url && webAddressOrNull(toSave.url) == null) {
                            notAnAddress = true
                        } else {
                            viewModel.updateFeed(toSave)
                            onDismiss()
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier.padding(
                top = paddingValues.calculateTopPadding(),
                bottom = paddingValues.calculateBottomPadding(),
                start = 8.dp,
                end = 8.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SourceEditView(
                editState = editState,
                onEdited = { hasEdited = true },
                allTags = allTags,
                newTag = newTag,
                onNewTagChange = { newTag = it },
                fullTextForAll = fullTextForAll,
                preview = preview,
                onPreview = { viewModel.preview(editState.value.url) },
                onAddressChanged = {
                    viewModel.clearPreview()
                    notAnAddress = false
                },
                notAnAddress = notAnAddress,
            )
        }
    }

    // The saved address, not one being edited: that is what the server holds.
    val onServer = rememberOnSyncServer()
    val removesOnServer = remember(viewState.url) {
        runCatching { onServer(java.net.URL(viewState.url)) }.getOrDefault(false)
    }
    if (showDialog.value) {
        Dialog(
            onDismissRequest = { showDialog.value = false },
            DialogProperties(
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            ActionsDialogUI(
                titleText = stringResource(id = R.string.remove_title),
                messageText = stringResource(
                    id = if (removesOnServer) R.string.remove_desc_on_server else R.string.remove_desc,
                    viewState.title,
                ),
                openDialogCustom = showDialog,
                primaryText = stringResource(id = R.string.action_remove),
                primaryAction = {
                    onDismiss()
                    viewModel.deleteFeed(feedId)
                }
            )
        }
    }
}

@Composable
fun SourceEditView(
    editState: MutableState<SourceEditViewState>,
    onEdited: () -> Unit = {},
    allTags: List<String> = emptyList(),
    newTag: String = "",
    onNewTagChange: (String) -> Unit = {},
    fullTextForAll: Boolean = false,
    preview: FeedPreview? = null,
    onPreview: (() -> Unit)? = null,
    /** The address changed, so a preview of the old one no longer applies. */
    onAddressChanged: () -> Unit = {},
    notAnAddress: Boolean = false,
) {
    val (focusTitle, focusTag) = createRefs()
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    // The address is at the top, and Save is pressed from anywhere below it.
    LaunchedEffect(notAnAddress) {
        if (notAnAddress) listState.animateScrollToItem(0)
    }

    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            OutlinedTextField(
                value = editState.value.url,
                onValueChange = {
                    editState.value = editState.value.copy(url = it)
                    onAddressChanged()
                    onEdited()
                },
                label = {
                    Text(stringResource(id = R.string.add_input_hint))
                },
                isError = notAnAddress,
                supportingText = if (!notAnAddress) null else {
                    { Text(stringResource(R.string.source_address_invalid)) }
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = {
                        focusTitle.requestFocus()
                    }
                ),
                shape = MaterialTheme.shapes.large,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .traceFocus("url")
                    .interceptKey(Key.Enter) {
                        focusTitle.requestFocus()
                    }
                    .interceptKey(Key.Escape) {
                        focusManager.clearFocus()
                    },
            )
        }
        // Whether the address is the right feed, before saving it: its name
        // and newest headlines, or why there is nothing (sheet 116).
        if (onPreview != null) item {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedActionButton(
                    text = stringResource(R.string.source_preview),
                    icon = Phosphor.MagnifyingGlass,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = preview != FeedPreview.Loading && editState.value.url.isNotBlank(),
                    onClick = onPreview,
                )
                when (val p = preview) {
                    null -> Unit
                    FeedPreview.Loading -> LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                    is FeedPreview.Found -> Column(modifier = Modifier.padding(top = 8.dp)) {
                        Text(
                            text = pluralStringResource(R.plurals.source_preview_found, p.count, p.title.ifBlank { "-" }, p.count),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        p.headlines.forEach { headline ->
                            Text(
                                text = "• $headline",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                            )
                        }
                    }
                    is FeedPreview.Failed -> Text(
                        text = stringResource(
                            when (p.why) {
                                FeedPreview.Why.NotAnAddress -> R.string.source_address_invalid
                                FeedPreview.Why.NotAFeed -> R.string.source_preview_not_feed
                                FeedPreview.Why.Unreachable -> R.string.source_preview_unreachable
                                FeedPreview.Why.HomeNetwork -> R.string.add_feed_home_network_hint
                                FeedPreview.Why.BlocksApps -> R.string.blocks_apps_explanation
                            }
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
        item {
            OutlinedTextField(
                value = editState.value.title,
                onValueChange = {
                    editState.value = editState.value.copy(title = it)
                    onEdited()
                },
                label = {
                    Text(stringResource(id = R.string.title))
                },
                shape = MaterialTheme.shapes.large,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    autoCorrectEnabled = true,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = {
                        focusTag.requestFocus()
                    }
                ),
                modifier = Modifier
                    .focusRequester(focusTitle)
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .traceFocus("title")
                    .interceptKey(Key.Enter) {
                        focusTag.requestFocus()
                    }
                    .interceptKey(Key.Escape) {
                        focusManager.clearFocus()
                    },
            )
        }
        item {
            // Above the categories, not below them: the chip cloud grows with
            // every category the user has, and these switches were being
            // pushed off the bottom of the screen by it.
            ComposeSwitchView(
                titleId = R.string.fetch_full_articles_by_default,
                // Shows what this source actually does. With the global switch
                // on it was greyed out and could not leave one source out;
                // now switching it off records an opt-out (Szept 463).
                summaryId = if (fullTextForAll) R.string.fetch_full_articles_all_feeds_on
                else R.string.fetch_full_articles_summary,
                isChecked = !editState.value.fullTextOff &&
                        (fullTextForAll || editState.value.fullTextByDefault),
                onCheckedChange = {
                    editState.value = editState.value.copy(
                        fullTextByDefault = it,
                        fullTextOff = !it && fullTextForAll,
                    )
                    onEdited()
                },
                index = 0,
                groupSize = 4
            )
            Spacer(modifier = Modifier.height(SEGMENT_GAP))
            ComposeSwitchView(
                titleId = R.string.source_enabled,
                summaryId = R.string.source_enabled_summary,
                isChecked = editState.value.isEnabled,
                onCheckedChange = {
                    editState.value = editState.value.copy(isEnabled = it)
                    onEdited()
                },
                index = 1,
                groupSize = 4
            )
            Spacer(modifier = Modifier.height(SEGMENT_GAP))
            // Off with no category, the source would only turn up in search,
            // so the line under the switch says so while that is the case.
            val uncategorised = editState.value.tag.split(",").none { it.isNotBlank() }
            ComposeSwitchView(
                titleId = R.string.source_show_in_all,
                summaryId = if (!editState.value.showInAll && uncategorised) R.string.source_show_in_all_no_category
                else R.string.source_show_in_all_summary,
                isChecked = editState.value.showInAll,
                onCheckedChange = {
                    editState.value = editState.value.copy(showInAll = it)
                    onEdited()
                },
                index = 2,
                groupSize = 4
            )
            Spacer(modifier = Modifier.height(SEGMENT_GAP))
            // One source in the browser, the rest in the reader: a paid
            // newsletter that needs the browser where the reader is signed in
            // (asked by a user, 19 November; sheet 113). Both are the same
            // reader and the same browser hand-off as the setting for all.
            BasePreference(
                titleId = R.string.source_open_mode,
                summaryId = R.string.source_open_mode_summary,
                index = 3,
                groupSize = 4,
                bottomWidget = {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        val choices = listOf(
                            Triple("", R.string.source_open_as_settings, Phosphor.GearSix),
                            Triple(FeedPreferences.OPEN_MODE_READER, R.string.choice_open_reader, Phosphor.Article),
                            Triple(FeedPreferences.OPEN_MODE_TAB, R.string.choice_open_tab, Phosphor.Browser),
                            // Out of Whisper, into the browser app.
                            Triple(FeedPreferences.OPEN_MODE_BROWSER, R.string.choice_open_browser, Phosphor.ArrowSquareOut),
                        )
                        choices.forEachIndexed { i, (mode, label, icon) ->
                            SegmentedTabButton(
                                text = stringResource(label),
                                icon = icon,
                                index = i,
                                count = choices.size,
                                selected = { editState.value.openMode == mode },
                                onClick = {
                                    editState.value = editState.value.copy(openMode = mode)
                                    onEdited()
                                },
                            )
                        }
                    }
                },
            )
        }

        item {
            // Categories are picked, not typed. The field here was free text,
            // so a category was created by spelling it right and lost by
            // spelling it wrong - and it read as one value even though the
            // column has always held a comma-separated list, which is what
            // several bugs came from. Typing is still how a *new* one is made.
            val selected = editState.value.tag
                .split(",").map(String::trim).filter(String::isNotEmpty).toSet()

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(id = R.string.source_tags),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (allTags + selected).distinct().sorted().forEach { tag ->
                        FilterChip(
                            selected = tag in selected,
                            onClick = {
                                val next = if (tag in selected) selected - tag
                                else selected + tag
                                editState.value =
                                    editState.value.copy(tag = next.joinToString(","))
                                onEdited()
                            },
                            label = { Text(tag) },
                        )
                    }
                }
                OutlinedTextField(
                    value = newTag,
                    onValueChange = onNewTagChange,
                    label = { Text(stringResource(id = R.string.sources_add_tag)) },
                    shape = MaterialTheme.shapes.large,
                    singleLine = true,
                    trailingIcon = {
                        if (newTag.isNotBlank()) {
                            IconButton(onClick = {
                                val next = selected + newTag.trim()
                                editState.value =
                                    editState.value.copy(tag = next.joinToString(","))
                                onNewTagChange("")
                                onEdited()
                            }) {
                                // Named: it is the only thing saying what the
                                // button does (design audit, 21 October).
                                Icon(Phosphor.Plus, stringResource(R.string.sources_add_tag))
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (newTag.isNotBlank()) {
                                val next = selected + newTag.trim()
                                editState.value =
                                    editState.value.copy(tag = next.joinToString(","))
                                onNewTagChange("")
                                onEdited()
                            }
                            focusManager.clearFocus()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .traceFocus("add category"),
                )
            }
        }
    }
}

@Composable
@Preview
fun SourceEditPagePreview() {
    val state = remember {
        mutableStateOf(
            SourceEditViewState(
                url = "https://example.com/feed",
                title = "Example Feed",
                fullTextByDefault = true,
                isEnabled = true
            )
        )
    }

    SourceEditView(editState = state)
}