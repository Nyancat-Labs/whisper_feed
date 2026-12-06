package com.saulhdev.feeder.ui.pages

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.saulhdev.feeder.R
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.ui.components.ViewWithActionBar
import com.saulhdev.feeder.ui.navigation.LocalNavController
import com.saulhdev.feeder.viewmodels.bringBackDismissed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Everything marked Not interested that Whisper still holds, each with Bring
 * back. The same list as the Dismissed block in the feed's sort-and-filter
 * sheet, which few people would find; this one sits in Settings → Your feed,
 * beside Blocked words and What Whisper has learned (Szept 569).
 */
@Composable
fun DismissedPage(
    prefs: FeedPreferences = koinInject(),
    articleRepository: ArticleRepository = koinInject(),
) {
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()
    val dismissed = remember { articleRepository.hiddenSince(1L) }
    val items by dismissed.collectAsState(initial = emptyList())

    ViewWithActionBar(
        title = stringResource(R.string.dismissed_today),
        largeTitle = true,
        onBackAction = { navController.popBackStack() },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = paddingValues.calculateTopPadding() + 8.dp,
                bottom = paddingValues.calculateBottomPadding() + 16.dp,
            ),
        ) {
            item {
                Text(
                    text = stringResource(
                        if (items.isEmpty()) R.string.dismissed_today_empty else R.string.dismissed_today_summary
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            items(items, key = { it.id }) { item ->
                DismissedRow(item) {
                    scope.launch(Dispatchers.IO) { bringBackDismissed(articleRepository, prefs, it) }
                }
            }
        }
    }
}
