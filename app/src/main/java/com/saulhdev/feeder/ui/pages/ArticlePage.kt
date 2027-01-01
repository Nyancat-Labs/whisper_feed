package com.saulhdev.feeder.ui.pages


import androidx.compose.runtime.saveable.rememberSaveable
import com.saulhdev.feeder.ui.components.OutlinedActionButton
import com.saulhdev.feeder.ui.icons.phosphor.ChatCircle
import com.saulhdev.feeder.ui.components.PictureViewer
import com.saulhdev.feeder.ui.components.PictureRequest
import com.saulhdev.feeder.ui.components.LocalPictureViewer
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.clickable
import androidx.compose.runtime.CompositionLocalProvider
import com.saulhdev.feeder.ui.overlay.LocalTimeFormat
import com.saulhdev.feeder.utils.neverComes
import com.saulhdev.feeder.utils.usableImageUrl
import androidx.activity.compose.BackHandler
import androidx.navigation.NavController
import com.saulhdev.feeder.ui.navigation.LocalNavController
import com.saulhdev.feeder.ui.navigation.NavRoute
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.saulhdev.feeder.ui.overlay.TrackArticleReading
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.saulhdev.feeder.viewmodels.ArticlePageState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.sp
import com.saulhdev.feeder.R
import com.saulhdev.feeder.data.db.models.authorName
import com.saulhdev.feeder.ui.overlay.CARD_MARGIN
import com.saulhdev.feeder.ui.components.HeaderAction
import com.saulhdev.feeder.ui.components.RoundButton
import com.saulhdev.feeder.ui.components.SaveButton
import com.saulhdev.feeder.ui.overlay.articlePlaceholder
import com.saulhdev.feeder.ui.components.ViewWithActionBar
import com.saulhdev.feeder.ui.components.WithBidiDeterminedLayoutDirection
import com.saulhdev.feeder.ui.icons.Phosphor
import com.saulhdev.feeder.ui.icons.phosphor.ArrowSquareOut
import com.saulhdev.feeder.ui.icons.phosphor.ShareNetwork
import com.saulhdev.feeder.utils.ReaderBody
import com.saulhdev.feeder.utils.blobFullFile
import com.saulhdev.feeder.utils.storedArticle
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.data.content.asState
import org.koin.compose.koinInject
import com.saulhdev.feeder.ui.theme.scaled
import com.saulhdev.feeder.utils.readerTextScale
import com.saulhdev.feeder.utils.extensions.koinNeoViewModel
import com.saulhdev.feeder.utils.extensions.launchView
import com.saulhdev.feeder.utils.extensions.shareIntent
import com.saulhdev.feeder.utils.readerBody
import com.saulhdev.feeder.utils.sizedImageUrl
import androidx.compose.ui.platform.LocalWindowInfo
import com.saulhdev.feeder.utils.readerBodyText
import com.saulhdev.feeder.utils.formatArticleTime
import com.saulhdev.feeder.ui.overlay.ArticleMeta
import com.saulhdev.feeder.ui.overlay.withReadingTime
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.saulhdev.feeder.utils.unicodeWrap
import com.saulhdev.feeder.viewmodels.ArticleViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toLocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.DisposableEffect

@OptIn(ExperimentalTime::class)
@Composable
fun ArticlePage(
    articleId: String,
    viewModel: ArticleViewModel = koinNeoViewModel(),
    onDismiss: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val timeFormat = LocalTimeFormat.current
    val prefs: FeedPreferences = koinInject()
    val textSize by prefs.readerTextSize.asState()

    // One view model serves every article, so for a moment after each tap it
    // still holds the article read before. Shown only once it is the one
    // asked for: opened from the launcher panel, with no slide to hide it,
    // the previous article flashed up before the new one (Szept 472).
    val loaded = viewModel.articleState.collectAsState(initial = null)
    val currentId by rememberUpdatedState(articleId)
    val state by remember { derivedStateOf { loaded.value.ifFor(currentId) } }

    // Times the read. Counts forward only while this screen is resumed, so
    // closing the app or locking the phone mid-article stops it rather than
    // leaving a start time for a later resume to turn into a three-day read.
    TrackArticleReading(articleId = articleId, onRead = viewModel::addReading)

    LaunchedEffect(articleId) {
        viewModel.setArticleId(articleId)
    }

    // The readable article, fetched when this screen opens unless it is
    // already stored. It used to be shown only when the *feed* had "fetch full
    // articles" set, which is off by default - so opening an article normally
    // showed the paragraph the feed sent rather than the article, which is
    // what sent people to the browser instead.
    val fullText by viewModel.fullText.collectAsState()
    LaunchedEffect(articleId, state?.article?.uuid, state?.article?.link) {
        val article = state?.article

        // The id and the link must belong to the same article, and for a
        // moment after every tap they do not. `articleId` is the navigation
        // argument and changes instantly; `state` is fed by a database flow
        // and still holds the article that was open before. This effect used
        // to key on the id and the link alone, so it fired on the pair
        // (new id, previous article's link) - which has never been a real
        // article - and fetched the previous page into the new one's file.
        //
        // Permanently, because loadFullText returns early when the file
        // already exists. Every later opening of that article then showed the
        // one read before it: the right headline in the bar, somebody else's
        // article underneath. It survived being closed and reopened, which is
        // what made it look like the reader rather than the fetch.
        if (article == null || article.uuid != articleId) return@LaunchedEffect

        val link = article.link
        if (!link.isNullOrBlank()) {
            viewModel.loadFullText(articleId, link, context.filesDir)
        }
    }
    DisposableEffect(articleId) {
        viewModel.setOpen(articleId, true)
        onDispose {
            viewModel.setOpen(articleId, false)
            viewModel.resetFullText(articleId)
        }
    }

    val appName = stringResource(R.string.app_name)
    // Both of these fell back to the literal "Neo Feed", which is the wrong
    // app and, in the second case, not an address either - it was handed
    // straight to the open-in-browser and share actions. An untitled article
    // now falls back to this app's own name, and a linkless one to nothing at
    // all, which is what it has.
    val title by remember(appName) { derivedStateOf { state?.article?.title ?: appName } }
    val currentUrl by remember { derivedStateOf { state?.article?.link.orEmpty() } }
    // The link's site, only when it isn't the source's own: the byline under
    // the picture already names the source, so "www.lemonde.fr" under a Le
    // Monde headline said it twice (French user, Szept 856). An aggregator's
    // link (Google News, Hacker News) keeps it: there the address is the only
    // sign of where Open in browser goes. Without it the headline gets two lines.
    val subTitle by remember {
        derivedStateOf { readerSubtitle(currentUrl, state?.source?.url?.toString()) }
    }
    val feedTitle by remember(appName) { derivedStateOf { state?.source?.title ?: appName } }

    // Opened on its own, from the launcher panel, back goes to Whisper's own
    // feed. It used to finish the activity to return to the panel, but the
    // panel is gone by then: the article stopped Lawnchair, and Lawnchair
    // snaps to the home screen when it comes back (ROADMAP, *Back from an
    // article lands on the home screen*), so the reader was dropped on the
    // desktop (Szept 470). Inside the feed's two panes [onDismiss] is set and
    // the panes handle back.
    val navController = LocalNavController.current
    BackHandler(onDismiss == null) { backFromLoneArticle(navController) }

    // From the configuration rather than from Locale.getDefault(), which
    // Compose cannot observe: change the phone's language and every date on
    // this screen keeps the old one until something unrelated happens to
    // recompose it.
    val locale = LocalConfiguration.current.locales[0]
    // The date only: the line above already gives the time ("4m · 13:42"),
    // so "Tuesday 27 October 2026 at 13:42" said it twice (sheet 52).
    val dateTimeFormat: DateTimeFormatter =
        remember(locale) {
            DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
                .withLocale(locale)
        }

    // Cleaned here as well as on the way in, for articles stored before.
    val author = authorName(state?.article?.author)
    val baseUrl = state?.article?.link ?: ""
    val cardPicture = usableImageUrl(state?.article?.imageUrl)
    // The article's picture, when it turned out that there is none to be had.
    var neverCame by rememberSaveable(articleId) { mutableStateOf<String?>(null) }

    val commentsLink = state?.article?.commentsLink
    val found = state != null
    val missing by remember { derivedStateOf { loaded.value?.missing == currentId } }

    // The article's text, read once and off the main thread: its opening
    // picture is drawn above the headline, and has to come out of the body
    // first so it is not drawn twice. See readerBody. It was unpacked while
    // the list was drawn, and again every five seconds, whenever the reading
    // time was saved (Szept 999).
    var refetched by remember(articleId) { mutableStateOf(false) }
    val stored by produceState<StoredText?>(null, articleId, found, baseUrl, title, author, cardPicture) {
        // The id is the half that matters. One view model serves every
        // article the reader opens, so a Ready left behind by the article read
        // before this one says nothing of this one. Below the effect that
        // loads the full text, so one already here is what is read first.
        if (found) viewModel.fullText.map { it.isReadyFor(articleId) }.distinctUntilChanged().collectLatest { full ->
            val body = withContext(Dispatchers.IO) {
                storedArticle(articleId, context.filesDir, full) {
                    readerBody(it, baseUrl, articleTitle = title, leadImageUrl = cardPicture, author = author)
                }
            }
            value = StoredText(articleId, body)
            // Its file was damaged, and is gone: fetched again, once.
            if (full && !refetched && !blobFullFile(articleId, context.filesDir).isFile) {
                refetched = true
                viewModel.loadFullText(articleId, baseUrl, context.filesDir)
            }
        }
    }
    val text = stored?.takeIf { it.articleId == articleId }
    val authorDate = when {
        author == null && state?.article?.pubDate != null && (state?.article?.pubDate
            ?: 0L) > 0L ->
            stringResource(
                R.string.on_date,
                Instant.fromEpochMilliseconds(state?.article?.pubDate ?: 0L)
                    .toLocalDateTime(TimeZone.currentSystemDefault())
                    .toJavaLocalDateTime()
                    .format(dateTimeFormat)
            )

        author != null && (state?.article?.pubDate ?: 0L) > 0L ->
            stringResource(
                R.string.by_author_on_date,
                // Must wrap author in unicode marks to ensure it formats
                // correctly in RTL
                context.unicodeWrap(author),
                Instant.fromEpochMilliseconds(state?.article?.pubDate ?: 0L)
                    .toLocalDateTime(TimeZone.currentSystemDefault())
                    .toJavaLocalDateTime()
                    .format(dateTimeFormat)
            )

        else -> null
    }

    // Read here rather than at the call sites: those are inside LazyListScope,
    // which is not a composable context.
    val placeholder = articlePlaceholder()

    ViewWithActionBar(
        title = title,
        titleSize = 16.sp,
        titleMaxLines = if (subTitle.isEmpty()) 2 else 1,
        subTitle = subTitle,
        showBackButton = true,
        onBackAction = onDismiss,
        actions = {
            // Hidden rather than disabled when there is nothing to open: an
            // article without a link is rare enough that a permanently dead
            // button would read as a bug in the app rather than a gap in the
            // feed. The same goes for sharing it.
            if (currentUrl.isNotBlank()) {
                RoundButton(
                    icon = Phosphor.ArrowSquareOut,
                    description = stringResource(id = R.string.article_open_original),
                ) {
                    context.launchView(currentUrl)
                }
            }
            // The reader kept upstream's heart while the feed moved to the
            // Whisper save mark, so the same action had two different icons
            // depending on which screen it was pressed from - and this one was
            // labelled "Share" for screen readers, which it has never done.
            SaveButton(
                saved = state?.article?.bookmarked ?: false,
                onSavedChange = { viewModel.bookmarkArticle(articleId, it) },
            )
            // Share, as a button rather than the first item of a menu. The
            // menu held two things and the second was a third-party summary
            // service nobody here uses, so it existed to hide one action
            // behind two taps.
            if (currentUrl.isNotBlank()) {
                HeaderAction(
                    icon = Phosphor.ShareNetwork,
                    description = stringResource(id = R.string.share),
                    onClick = { context.shareIntent(currentUrl, title) },
                )
            }
        }
    ) { paddingValues ->
      // The picture tapped, full screen. See PictureViewer.
      var viewing by rememberSaveable(stateSaver = PictureRequest.Saver) { mutableStateOf<PictureRequest?>(null) }
      viewing?.let { request ->
          PictureViewer(request, onOpenLink = context::launchView, onDismiss = { viewing = null })
      }
      CompositionLocalProvider(LocalPictureViewer provides { viewing = it }) {
      // The article's text at the reader's chosen size, and only the article:
      // the top bar above stays the app's own size. See readerTextScale.
      MaterialTheme(
          colorScheme = MaterialTheme.colorScheme,
          motionScheme = MaterialTheme.motionScheme,
          shapes = MaterialTheme.shapes,
          typography = MaterialTheme.typography.scaled(readerTextScale(textSize)),
      ) {
        SelectionContainer {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                // At most about 75 characters a line. A phone on its side or a
                // tablet gave over a hundred, and the eye loses its place
                // between the end of one line and the start of the next. In
                // ems of the body text, so a larger text size keeps the same
                // count rather than the same width.
                val measure = with(LocalDensity.current) {
                    (MaterialTheme.typography.bodyLarge.fontSize * READER_MEASURE_EM).toDp()
                }
                val side = max(CARD_MARGIN, (maxWidth - measure) / 2)
                // Nothing until the article is read, so that the headline
                // doesn't jump when a picture turns out to go above it, and
                // the list finds its place again after the phone was turned:
                // it looks for it among the first items it is given. With a
                // picture from the card, and no place to go back to, the
                // headline needn't wait for the text.
                val list = rememberLazyListState()
                val atTop = remember { list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset == 0 }
                val article = text?.body
                // None on top when it is the article itself, as a comic is.
                val picture = if (article != null) article.leadImage else cardPicture
                LazyColumn(
                    state = list,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = paddingValues.calculateTopPadding(),
                            bottom = paddingValues.calculateBottomPadding() + 8.dp
                        ),
                    // The margin the feed uses, or more where the screen is wide.
                    // Both of these screens sat at four points, so an article
                    // opened from a card that started sixteen points in began four
                    // points in, and the two screens read as different apps.
                    // Padding inside the list rather than around it, so the wide
                    // margins still scroll.
                    contentPadding = PaddingValues(horizontal = side),
                ) {
                    if (missing) item { NotFoundView() }
                    if (!found || text == null && !(atTop && cardPicture != null)) return@LazyColumn

                    // The picture first and edge to edge, then the headline, as a
                    // card has them, so an article opens looking like the card it
                    // was opened from. It sat between the byline and the text,
                    // inset by the margins, and the two screens read as two apps.
                    if (picture != null && picture != neverCame) {
                        item {
                            AsyncImage(
                                // Edge to edge, so as wide as the window from a
                                // server that sizes on request (Szept 934).
                                model = sizedImageUrl(picture, LocalWindowInfo.current.containerSize.width),
                                // Tapped, so it needs a name of its own; a
                                // feed gives the picture none.
                                contentDescription = title,
                                placeholder = painterResource(placeholder),
                                error = painterResource(placeholder),
                                onError = { if (neverComes(it.result.throwable)) neverCame = picture },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .bleed(CARD_MARGIN)
                                    .aspectRatio(16f / 9f)
                                    // Said aloud, so TalkBack can tell the
                                    // reader that tapping enlarges it.
                                    .clickable(onClickLabel = stringResource(R.string.picture_enlarge)) {
                                        viewing = PictureRequest(picture)
                                    },
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    item {
                        WithBidiDeterminedLayoutDirection(paragraph = title) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineMedium,
                                // Medium, as the cards' headlines are.
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        // The card's byline, the same line in the same type: the
                        // source's mark, its category, the publication's name and
                        // the article's age. The name was a line of its own at
                        // headline size, in full - "GSMArena.com - Latest
                        // articles" - and louder than anything but the title.
                        ArticleMeta(
                            category = state?.source?.tags?.firstOrNull().orEmpty(),
                            source = feedTitle,
                            age = state?.article?.let {
                                withReadingTime(
                                    context,
                                    formatArticleTime(
                                        context, it.primarySortTime.toEpochMilliseconds(), timeFormat,
                                    ),
                                    it.readingMinutes,
                                )
                            }.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            iconUrl = usableImageUrl(state?.source?.feedImage?.toString()),
                        )

                        if (authorDate != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            WithBidiDeterminedLayoutDirection(paragraph = authorDate) {
                                Text(
                                    text = authorDate,
                                    // Quiet: the card's byline above already says
                                    // how long ago and at what time; this is for
                                    // who, and which day.
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Also matched on the id: a progress bar for the article
                    // read before this one is a progress bar that never finishes.
                    val loading = fullText.articleId == articleId && fullText.state == ArticleViewModel.FullText.Loading
                    if (loading) {
                        item {
                            // The feed's own excerpt stays on screen while the full
                            // article is fetched, so the screen has something to
                            // read immediately rather than a spinner over nothing.
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }

                    if (article != null) {
                        readerBodyText(
                            article = article,
                            baseUrl = baseUrl,
                            imagePlaceholder = placeholder,
                            onLinkClick = context::launchView,
                        )
                        // Where the article is discussed, when its feed says.
                        // At the end, where the reading stops and the wish to
                        // see what others made of it starts. Named by its
                        // site, so it is clear where the tap goes.
                        commentsLink?.let { link ->
                            item(key = "comments") {
                                OutlinedActionButton(
                                    text = stringResource(R.string.reader_comments, commentsSite(link)),
                                    icon = Phosphor.ChatCircle,
                                    positive = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 24.dp, bottom = 16.dp),
                                    onClick = { context.launchView(link) },
                                )
                            }
                        }
                    } else if (text != null && !loading) {
                        item {
                            NotFoundView()
                        }
                    }
                }
            }
        }
      }
      }
    }
}

/** What was read of the article [articleId]; no [body] when nothing of it is stored. */
private class StoredText(val articleId: String, val body: ReaderBody?)

private fun ArticleViewModel.FullTextState.isReadyFor(id: String) =
    articleId == id && state == ArticleViewModel.FullText.Ready

/**
 * The line under the reader's headline: [link]'s host when it is on another
 * site than the source's feed at [feedUrl], else nothing. Sites are compared by
 * [siteOf], so feeds.bbci.co.uk and www.bbc.co.uk differ but www.lemonde.fr and
 * lemonde.fr/rss don't. A link with no host shows nothing.
 */
internal fun readerSubtitle(link: String?, feedUrl: String?): String {
    val linkHost = link?.toHttpUrlOrNull()?.host ?: return ""
    val feedHost = feedUrl?.toHttpUrlOrNull()?.host ?: return linkHost
    return if (siteOf(feedHost) == siteOf(linkHost)) "" else linkHost
}

/**
 * A host's site: its last two labels, or three under a country's second level
 * (bbc.co.uk, abc.net.au). A rule of thumb rather than the public-suffix list,
 * which OkHttp loads from a resource that unit tests don't have; a miss only
 * shows or hides the address under a headline.
 */
internal fun siteOf(host: String): String {
    val labels = host.lowercase().trimEnd('.').split('.')
    if (labels.size <= 2) return labels.joinToString(".")
    val countrySecondLevel = labels.last().length == 2 &&
        labels[labels.size - 2] in setOf("co", "com", "org", "net", "ac", "gov", "edu", "or", "ne", "gob", "gouv")
    return labels.takeLast(if (countrySecondLevel) 3 else 2).joinToString(".")
}

/** "news.ycombinator.com" out of a comments address, for the button. */
internal fun commentsSite(link: String): String =
    runCatching { java.net.URI(link).host?.removePrefix("www.") }.getOrNull()
        ?.takeIf { it.isNotBlank() } ?: link

/** The reading column's widest, in ems of the body text: about 75 characters. */
private const val READER_MEASURE_EM = 36f

/**
 * Out through the list's side margins to the screen's edges: the reader's
 * text keeps the feed's margin, and its lead picture runs the full width as a
 * card's does. Where the screen is wider than the reading column, it reaches
 * one margin past the text instead, not the screen's edges.
 */
private fun Modifier.bleed(margin: Dp): Modifier = layout { measurable, constraints ->
    val edge = margin.roundToPx()
    val width = constraints.maxWidth + 2 * edge
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-edge, 0) }
}

@Composable
fun NotFoundView() {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(text = stringResource(id = R.string.article_not_found))
    }
}

/**
 * Back from an article opened on its own (from the launcher panel): to the
 * feed beneath it when there is one, otherwise to a fresh feed in its place.
 */
internal fun backFromLoneArticle(navController: NavController) {
    if (navController.previousBackStackEntry != null) {
        navController.popBackStack()
    } else {
        navController.navigate(NavRoute.Main()) {
            popUpTo<NavRoute.ArticleView> { inclusive = true }
        }
    }
}

/** This page state, but only when it holds the article [id]. */
internal fun ArticlePageState?.ifFor(id: String) =
    this?.takeIf { it.article?.uuid == id }
