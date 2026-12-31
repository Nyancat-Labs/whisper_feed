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

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode

/**
 * Takes the page's own furniture out before the article is extracted.
 *
 * Readability keeps more than the article, and what it keeps most reliably is
 * the byline block. Run over six real articles, the leftovers were:
 *
 * - How-To Geek: the author's 90px avatar, then six paragraphs of his biography
 *   ("Ever since he got his first smartphone, the legendary Nokia 6600...")
 *   before the article's first sentence;
 * - The Verge: the author card - photograph, name, "Posts from this author
 *   will be added to your daily email digest" - and five topic-follow widgets
 *   saying the same about Gaming, Microsoft, News, Tech and Xbox.
 *
 * Every one of those duplicates something the reader already shows - the
 * author and the date are in its own header - or is a control that does
 * nothing here. It has to happen *before* extraction because extraction is
 * what forgets which element was which: the extracted HTML keeps no class
 * names, and a byline paragraph is a paragraph like any other once it has been
 * through. In the page they are labelled plainly - `w-author`,
 * `article-header-author-img`, `duet--article--article-byline`.
 *
 * Two rules, both general and both about what an element says it is:
 *
 * - **`<aside>`** goes. It is the element for content tangential to the page:
 *   The Verge's follow popovers are asides, and so are most sites' pull
 *   quotes, which repeat a sentence of the article in larger type - a
 *   duplicate by design. Mozilla's own Readability drops them for the same
 *   reason; the port this app uses does not.
 * - **Anything whose class or id names it an author or byline block** goes,
 *   as long as it is not most of the page. The guard matters: a theme that
 *   tags the whole article `author-jane` must lose its label, not its
 *   article.
 * - **Anything marked `data-nosnippet`** goes, under the same guard. It is
 *   Google's attribute for "this text is not the article; do not quote it in
 *   search results", and publishers put it on precisely this furniture.
 *   How-To Geek's six-paragraph author biography carries no author label at
 *   all - it sits in `div.with-excerpt` - but it is marked `data-nosnippet`,
 *   and so is its byline. A few sites mark whole paywalled sections the same
 *   way, which is what the size guard is for.
 *
 * Only new fetches benefit: an article whose full text is already cached was
 * extracted before this existed, and stays as it was until it is fetched
 * again.
 */
fun stripPageChrome(document: Document) {
    document.select("aside").remove()
    dropQuizzes(document.body())
    imagesFromNoscript(document)
    joinSplitArticle(document)
    keepOnlyTheArticle(document)
    figuresFromCredits(document)

    val body = document.body()
    dropPlayerFallback(body)
    dropPostLists(body)
    dropSignUps(body)
    dropUnseenText(body)
    dropHiddenDrawings(body)
    dropClosedParts(body)
    dropWideCopies(body)
    separateLabels(body)
    numberedCodeToPre(body)
    val pageText = body.text().length
    body.select("[class], [id], [data-nosnippet]")
        .filter {
            it.tagName() !in NEVER_STRIPPED &&
                (it.hasAttr("data-nosnippet") || namesItselfByline(it) || namesItselfAside(it))
        }
        // Outermost first, so a removed parent is not measured again through
        // its children.
        .forEach { element ->
            if (element.parent() == null) return@forEach
            if (element.ownerDocument() == null) return@forEach
            val share = if (pageText == 0) 0.0 else element.text().length.toDouble() / pageText
            if (share <= MAX_BYLINE_SHARE) element.remove()
        }
    keepPictures(body)

    // Words inside a sentence are part of it, whatever their wrapper is called.
    // Readability drops elements named like clutter ("popup", "share",
    // "sidebar"...), and Investing.com wraps every ticker in
    // span.aqPopupWrapper: "Goosehead Insurance Inc. (NASDAQ:GSHD)" came out
    // as "Goosehead Insurance Inc. ()". Inline elements inside running text
    // lose their names, after the byline rule above has used them.
    body.select(INLINE_TAGS)
        .filter { inline -> inline.parents().any { it.tagName() in TEXT_BLOCKS } }
        .forEach { it.removeAttr("class").removeAttr("id") }
}

/**
 * Takes out a quiz, before the page is searched for its article.
 *
 * Collider puts one in the middle of a story, longer than the story itself, so
 * the quiz was taken for the article and nothing else was left (Szept 1174).
 * Known by its answers: eight or more choices, to more than one question. What
 * holds most of the page's writing is no quiz, but an article with one or two
 * in it (CBR); so a page that is a quiz and little else keeps it.
 */
internal fun dropQuizzes(body: Element) {
    val quizzes = body.select("input[type=radio]").mapNotNull { choice ->
        choice.parents().firstOrNull { around ->
            val choices = around.select("input[type=radio]")
            choices.size >= QUIZ_CHOICES && choices.map { it.attr("name") }.distinct().size > 1
        }
    }.distinct()
    val all = body.select("p").sumOf { it.text().length }
    quizzes.filter { quiz -> quizzes.none { it !== quiz && quiz in it.parents() } }.forEach { quiz ->
        if (quiz.parent() == null || quiz === body || quiz.selectFirst("h1, [itemprop=articleBody]") != null) return@forEach
        val within = quiz.select("p").sumOf { it.text().length }
        if (all - within >= STORY_CHARS && all - within > within) quiz.remove()
    }
}

private const val QUIZ_CHOICES = 8
private const val STORY_CHARS = 500

/**
 * Keeps the photos of a story through the extraction.
 *
 * Readability throws out every button, and what is named like clutter. The
 * photos of The Age and Helsingin Sanomat stand in a button that enlarges them,
 * the Daily Mail's are called "img-share": their captions came through without
 * them (Szept 1174). So from a photo up to its figure nothing is a button any
 * more or has such a name; other names stay, as extraction goes by them too. A
 * button outside a figure is left alone: that is an icon.
 */
internal fun keepPictures(body: Element) {
    // A link that only runs a script is made plain text by the extraction, the photo in it with it (VnExpress).
    body.select("a[href^=javascript:]:has(img)").forEach { it.tagName("span").removeAttr("href") }
    // Asked of each box once: a page of a hundred photos would have the same ones read a hundred times.
    val onlyPhotos = java.util.IdentityHashMap<Element, Boolean>()
    body.select("figure img").forEach { img ->
        val figure = img.closest("figure") ?: return@forEach
        // One by one: an Element is also a list of all it holds, so "+ figure" would add those.
        generateSequence(img) { if (it === figure) null else it.parent() }.forEach { element ->
            if (element.tagName() == "button") unbutton(element)
            if (element.attr("role") == "button") element.removeAttr("role")
            if (CLUTTER_NAME.containsMatchIn(element.className() + " " + element.id())) element.removeAttr("class").removeAttr("id")
        }
        if (!isPartOfLink(img)) keepAround(img, figure, body) { onlyPhotos.getOrPut(it) { holdsOnlyPhotos(it) } }
    }
    keepSections(body)
}

/**
 * Keeps a part of the story that is set in a box of its own, with a paragraph
 * and a photo in it. WordPress calls that a group; with a list of links under
 * the photo, all three went (Love and Olive Oil, Szept 1182). Only inside what
 * the page names as its article's text.
 */
private fun keepSections(body: Element) {
    body.select("[class]").filter { ARTICLE_BODY_CLASS.containsMatchIn(it.className()) }.forEach { story ->
        story.select("div:has(figure img):has(p)")
            .filter { box ->
                box !== story && box.select("figure img").any { !isPartOfLink(it) } &&
                    box.select("p").any { it.text().length - it.select("a").text().length >= STORY_LINE_CHARS }
            }
            .forEach { it.tagName(KEPT_BOX) }
    }
}

/**
 * Keeps what stands around a photo: every box from the photo out to the last
 * one that holds nothing but photos and their captions.
 *
 * Readability weighs each `div` and throws out one with little text and a few
 * pictures, or a link or two. That is what a gallery is, and the box ESA, Love
 * and Olive Oil or The Reporter put around a single photo; it only looks three
 * levels up for a figure (Szept 1182). See KEPT_BOX.
 */
private fun keepAround(img: Element, figure: Element, body: Element, onlyPhotos: (Element) -> Boolean) {
    generateSequence(img.parent()) { it.parent() }
        .takeWhile { it !== body && it.tagName() !in NEVER_STRIPPED && (it === figure || figure in it.parents() || onlyPhotos(it)) }
        .toList()
        .forEach { box ->
            if (box.tagName() == "button") unbutton(box)
            if (box.tagName() == "div") box.tagName(KEPT_BOX)
            if (box.attr("role") == "button") box.removeAttr("role")
            if (CLUTTER_NAME.containsMatchIn(box.className() + " " + box.id())) box.removeAttr("class").removeAttr("id")
        }
}

/** Makes a box of a button around a photo, without what it said of itself: "view larger image" (Yonhap). */
private fun unbutton(button: Element) {
    button.tagName("div")
    button.textNodes().forEach { it.remove() }
    button.children().filter { it.tagName() !in PHOTO_PARTS && it.selectFirst("img, picture, figcaption") == null }.forEach { it.remove() }
}

private val PHOTO_PARTS = setOf("img", "picture", "source", "noscript", "figcaption")

/** Whether [box] says nothing outside the figures in it, or no more than "1 of 12". */
private fun holdsOnlyPhotos(box: Element): Boolean {
    val figures = box.select("figure").filter { it.parents().none { p -> p.tagName() == "figure" && box in p.parents() } }
    return figures.isNotEmpty() && box.text().length <= figures.sumOf { it.text().length + 1 } + COUNTER_CHARS
}

private const val COUNTER_CHARS = 10

/**
 * What a box to be kept is called during the extraction. Readability neither
 * weighs this one nor counts it when it looks for the article, as it does a
 * `section`: with that, Dagens Nyheter lost its introduction. A `div` again
 * afterwards; see extractArticle.
 */
internal const val KEPT_BOX = "center"

/** A picture that leads to another page belongs to that page: it is a card, not a photo of this story. */
private fun isPartOfLink(img: Element): Boolean {
    val href = img.closest("a[href]")?.attr("href")?.trim() ?: return false
    return !href.startsWith("#") && !href.startsWith("javascript:") && !PICTURE_FILE.containsMatchIn(href)
}

private val PICTURE_FILE = Regex("""(?i)\.(?:jpe?g|png|webp|gif|avif)(?:$|[?#/])""")

/** The names Readability counts against an element, and those of what enlarges a photo. */
private val CLUTTER_NAME = Regex(
    "(?i)banner|breadcrumb|combx|com-|comment|community|contact|cover-wrap|disqus|extra|foot|header|hid|legends|masthead|media|menu|meta|" +
        "outbrain|pager|pagination|popup|promo|related|remark|replies|rss|scroll|share|sharing|shopping|shoutbox|sidebar|skyscraper|social|" +
        "sponsor|supplemental|tags|tool|widget|button|carousel|enlarge|expand|gallery|lightbox|modal|overlay|placeholder|slide|zoom"
)

/**
 * Brings out pictures a page offers only inside `<noscript>`.
 *
 * Inverse draws every picture in its articles with a script and puts the
 * real `<picture>` in a `<noscript>` beside it for browsers without one.
 * Readability removes `noscript` blocks, so those articles came out with
 * their captions and none of their pictures. Mozilla's Readability unwraps
 * such images first; the port used here does not. A `noscript` holding a
 * picture is replaced by its contents, unless its parent already has a
 * working picture of its own, which is then the one to keep. A blank
 * stand-in beside it goes.
 */
internal fun imagesFromNoscript(document: Document) {
    document.body().select("noscript").forEach { noscript ->
        val inner = Jsoup.parseBodyFragment(noscript.html(), document.location()).body()
        if (inner.select("img").none { it.attr("src").isNotBlank() || it.attr("srcset").isNotBlank() }) return@forEach
        val parent = noscript.parent() ?: return@forEach
        val working = parent.select("img").any { img ->
            img.parents().none { it.tagName() == "noscript" } && img.attr("src").let { it.startsWith("http") || it.startsWith("/") }
        }
        if (working) return@forEach
        // The stand-in the script would have filled: blank, with nowhere to get a picture from.
        parent.select("img")
            .filter { img ->
                img.attr("src").let { it.isBlank() || it.startsWith("data:") } &&
                    img.attributes().none { it.key.startsWith("data-") && it.key.endsWith("src") }
            }
            .forEach { it.remove() }
        inner.childNodes().toList().forEach { noscript.before(it) }
        noscript.remove()
    }
}

/**
 * Puts an article the page split around its adverts back into one piece.
 *
 * Ars Technica sets each article in several `div.post-content` blocks, two
 * to eight of them, each in its own wrapper with an advert between. Readability
 * takes the largest single block for the article, so every Ars article lost
 * the rest: one opened on "…the company said" with the eight paragraphs
 * saying which company gone. Blocks carrying the same article-body class,
 * none inside another, are joined into the first, in page order.
 *
 * Not the teasers of other articles: ANSA calls the text of each of its seventy
 * "article-content", and joined they outweighed the story (Szept 1182). Three
 * or more of one name, each in an `<article>` of its own, are teasers when a
 * block of another name, outside them, says more than any of them; they go.
 */
internal fun joinSplitArticle(document: Document) {
    val blocks = document.body().select("[class]").filter { ARTICLE_BODY_CLASS.containsMatchIn(it.className()) }
    val groups = blocks.groupBy { it.className() }.values
    val teasers = groups.filter { group ->
        val articles = group.mapNotNull { it.closest("article") }.distinct()
        if (articles.size < MIN_TEASERS || articles.size < group.size) return@filter false
        val longest = group.maxOf { it.text().length }
        blocks.any { other -> other !in group && other.text().length > longest && other.parents().none { it in articles } && group.none { other in it.parents() } }
    }
    teasers.flatten().forEach { it.remove() }
    (groups - teasers.toSet())
        .forEach { parts ->
            val outermost = parts.filter { part -> part.parents().none { it in parts } }
            if (outermost.size < 2) return@forEach
            val first = outermost.first()
            outermost.drop(1).forEach { part ->
                part.childNodes().toList().forEach { first.appendChild(it) }
                part.remove()
            }
        }
}

private const val MIN_TEASERS = 3

private val ARTICLE_BODY_CLASS = Regex(
    """(?:^|\s)(?:post-content|post-body|article-body|article-content|article__body|entry-content|story-body)(?:\s|$)""",
)

/**
 * Narrows the page to its article when it names one plainly: a single
 * `<article>` holding the page's `<h1>` and a few paragraphs of story.
 * Pop-ups (see namesItselfPopup) and "Skip to content" go first.
 *
 * The Independent's bulletins are a headline and five bullet points, too
 * little text for Readability to tell from the page around it, so it took a
 * wrapper of the whole page: a sign-in notice ("Thank you for registering"),
 * "Skip to content", a membership pop-up and its "You're all set!", the
 * headline again, and the notice once more at the end. The page had said
 * where its article was all along. With one `<article>` and the headline
 * inside it, everything outside goes before extraction. Two or more, or the
 * headline elsewhere, and the page is left to Readability as before.
 * Checked on 290 real pages: what went was a date line, a sign-in prompt,
 * a "Published" stamp and a newsletter box; no article text.
 */
internal fun keepOnlyTheArticle(document: Document) {
    val body = document.body()
    // Pop-ups and notices first, wherever they are: a modal is never the
    // article, nor is a hint. The Independent's bulletins carried both.
    body.select("[class], [id]").filter { namesItselfPopup(it) && it.tagName() !in NEVER_STRIPPED }
        .forEach { if (it.parent() != null) it.remove() }
    // "Skip to content": a jump within the page for keyboards and screen
    // readers, which in the reader is a link to nowhere.
    body.select("a[href^=#]").filter { SKIP_LINK.matches(it.text().trim()) }.forEach { it.remove() }

    val headlines = body.select("h1")
    // The headline, and a story of a few full paragraphs under it. Narrowed
    // to a <main> holding three words (a Cyberspace post), Readability took
    // its longest line, "Log in to read the replies", for the article; left
    // whole, it keeps the post as it always did.
    fun holdsTheStory(e: Element) =
        headlines.any { it.parents().contains(e) } &&
            e.select("p, li").count { it.text().trim().length >= STORY_LINE_CHARS } >= MIN_STORY_LINES
    // One <article> holding the headline. Not a <main> on the same terms:
    // tried, and within The Independent's <main> Readability took a related
    // story's link for the article and dropped the bulletin itself.
    val region = body.select("article").singleOrNull()?.takeIf(::holdsTheStory) ?: ownOfSeveral(body) ?: return
    body.children().toList().forEach { it.remove() }
    body.appendChild(region)
}

/**
 * The article a page is about, when it runs all its latest ones in full below
 * one another, as DR's short news does (Szept 1182): the one whose
 * heading opens the page's title, of three or more of the same name, each with a heading of its own.
 */
private fun ownOfSeveral(body: Element): Element? {
    val title = body.ownerDocument()?.title().orEmpty().trim()
    // The first of that name: a teaser further down may repeat it (AppleInsider).
    val own = body.select("h1, h2, h3, h4")
        .firstOrNull { it.text().trim().length >= OWN_TITLE_CHARS && title.startsWith(it.text().trim()) }
        ?.closest("article") ?: return null
    val others = body.select("article").filter { it !== own && it.className() == own.className() && own !in it.parents() && it !in own.parents() }
    return own.takeIf {
        others.size >= MIN_TEASERS - 1 && others.all { it.selectFirst("h1, h2, h3, h4") != null } &&
            own.select("p").any { it.text().trim().length >= STORY_LINE_CHARS }
    }
}

/**
 * Takes out a box to sign up to something by email, with the words around the
 * form: Afford Anything offers its "Takeaway" above every article, picture
 * included (Szept 1182). And the notice of a subscription plug-in many papers
 * use, "This article did not finish loading", which is there for a browser
 * whose script did not run.
 */
private fun dropSignUps(body: Element) {
    body.select(".leaky-paywall-js-fallback-notice, #leaky_paywall_message").remove()
    val most = minOf(SIGN_UP_CHARS, (body.text().length * MAX_BYLINE_SHARE).toInt())
    body.select("form:has(input[type=email])").forEach { form ->
        if (form.parent() == null || form.text().length > most) return@forEach
        generateSequence(form) { it.parent() }
            .takeWhile { it !== body && it.tagName() !in NEVER_STRIPPED && it.text().length <= most }
            .last().remove()
    }
}

private const val SIGN_UP_CHARS = 600
private const val OWN_TITLE_CHARS = 20

/**
 * Whether an element names itself a pop-up: "modal" or "popover" as a word in
 * its class or id, or "hint" in its id. The Independent's "You're all set!"
 * sits in `#mos-already-subscribed-modal`, its "Thank you for registering" in
 * `#success-hint` and `#success-hint-header`, and "Removed from bookmarks" in
 * `#popover-content-…`. "Hint" only in an id, the
 * page's own name for a part of itself: a tutorial may well style a tip
 * inside its article with a "hint" class. What "has-modal" opens one and is
 * none: ESA's photos are "image--has-modal". See namesItselfByline.
 */
internal fun namesItselfPopup(element: Element): Boolean =
    (element.className() + " " + element.id()).lowercase().split(NON_WORD).let { words ->
        words.indices.any { words[it] in POPUP_WORDS && words.getOrNull(it - 1) != "has" }
    } ||
        element.id().lowercase().split(NON_WORD).any { it == "hint" }

private val POPUP_WORDS = setOf("modal", "popover")

private val SKIP_LINK = Regex("""(?i)skip to (?:main )?(?:content|article|story|navigation)""")

/** A paragraph or list item this long is the story's own text, not a label. */
private const val STORY_LINE_CHARS = 80

/** Fewer of those than this, and a region is a card, a teaser or a short post. */
private const val MIN_STORY_LINES = 3

private const val INLINE_TAGS =
    "span, a, em, strong, b, i, u, s, abbr, small, sup, sub, mark, cite, q, time, code, font"
private val TEXT_BLOCKS = setOf("p", "li", "blockquote", "dd", "figcaption")

/**
 * Whether an element's class or id says "author" or "byline" as a word.
 *
 * As a word, split on anything that is not a letter or a digit, so
 * `w-author`, `article-header-author-img` and `author_byline_lead` all
 * qualify and `coauthored` or `authority` do not - Android Authority's
 * elements should keep its name in them without losing their contents.
 */
internal fun namesItselfByline(element: Element): Boolean {
    val label = element.className() + " " + element.id()
    return label.lowercase().split(NON_WORD).any { it in BYLINE_WORDS }
}

/**
 * Whether a block's class says it is a newsletter box or a menu that is closed
 * until it's tapped: Google's blog keeps three summaries of the article in one,
 * and all three stood in the text (Szept 1167). A class only, and no headings:
 * an id may be made from a heading's words, "the-newsletter-boom".
 */
internal fun namesItselfAside(element: Element): Boolean =
    element.tagName() in ASIDE_TAGS && element.className().lowercase().split(NON_WORD).any { it in ASIDE_WORDS }

private val ASIDE_TAGS = setOf("div", "section", "form")
private val ASIDE_WORDS = setOf("newsletter", "dropdown")

/**
 * What the page itself doesn't show: a line only for screen readers ("list 1
 * of 3", "end of list" at Al Jazeera), and a part marked `hidden` (Der
 * Spiegel's "you can no longer open this article"; Szept 1167).
 *
 * Not a long one, nor one with a picture: Quartz and Yahoo send the article
 * itself in a hidden part, "S:1", that their script then puts in its place.
 */
private fun dropUnseenText(body: Element) {
    val pageText = body.text().length
    body.select("[class], [hidden]").forEach { element ->
        if (element.ownerDocument() == null || element.parent() == null || element.tagName() in NEVER_STRIPPED) return@forEach
        if (element.selectFirst("img, picture, video, iframe") != null) return@forEach
        val classes = element.classNames()
        val forReadersOnly = classes.any { it.lowercase() in SCREEN_READER_CLASSES } &&
            classes.none { "not-sr-only" in it } && element.text().length <= SCREEN_READER_CHARS
        val hidden = element.hasAttr("hidden") && element.attr("hidden").lowercase() != "until-found" &&
            !STREAMED_PART.matches(element.id()) && element.text().length <= pageText * MAX_BYLINE_SHARE
        if (forReadersOnly || hidden) element.remove()
    }
}

/**
 * The drawings a page hides in the element itself: a loading picture (Amar
 * Ujala), the cross that closes an enlarged photo, which became Reforma's lead
 * picture (Szept 1182).
 *
 * No words, whatever they are: a "read more" may open them, NZ Herald
 * hides its paragraphs so, and the extraction chose another part of the page
 * without them. Nor a photo, which a script may show once it has loaded.
 */
private fun dropHiddenDrawings(body: Element) {
    val own = body.ownerDocument()?.selectFirst("meta[property=og:image]")?.attr("content").orEmpty().substringAfterLast('/')
    body.select("[style]").filter { HIDDEN_STYLE.containsMatchIn(it.attr("style")) }.forEach { element ->
        if (element.parent() == null || element.tagName() in NEVER_STRIPPED) return@forEach
        val pictures = if (element.tagName() == "img") listOf(element) else element.select("img, picture, video, iframe")
        if (!element.hasText() && pictures.isNotEmpty() && pictures.all { it.tagName() == "img" && isDrawing(it, own) }) element.remove()
    }
}

/** A drawing, not a photo that waits for its script, nor the picture the page gives as its [own], which Google's blog hides in the text. */
private fun isDrawing(img: Element, own: String): Boolean {
    if (own.isNotEmpty() && img.attr("src").endsWith("/$own")) return false
    val src = img.attr("src").substringBefore('?').lowercase()
    return (src.endsWith(".png") || src.endsWith(".gif") || src.endsWith(".svg")) && img.attributes().none { it.key.startsWith("data-") }
}

private val HIDDEN_STYLE = Regex("""(?i)(?:^|;)\s*display\s*:\s*none""")

/**
 * WordPress's own list of other posts, a block with a name of its own. The
 * Onion runs its headlines past the top of every article in one, and they
 * came first (Szept 1182). One that holds an article's text is a page of articles.
 */
private fun dropPostLists(body: Element) {
    body.select(".wp-block-query").filter { it.selectFirst(".wp-block-post-content") == null }.forEach { it.remove() }
}

/**
 * What only a wide window shows, when the same words stand in the page once
 * more for a narrow one: Lifehacker's prices came twice (Szept 1167).
 */
internal fun dropWideCopies(body: Element) {
    body.select("[class~=(?:^|\\s)hidden(?:\\s|$)]").forEach { element ->
        if (element.parent() == null || element.classNames().none { WIDE_ONLY.matches(it) }) return@forEach
        if (element.selectFirst("img, picture, video, iframe") != null) return@forEach
        val words = element.text()
        if (words.isBlank() || words.length > SCREEN_READER_CHARS) return@forEach
        if (body.text().split(words).size > 2) element.remove()
    }
}

private val WIDE_ONLY = Regex("""(?:sm|md|lg|xl|2xl):(?:block|flex|grid|table|inline|inline-block|inline-flex)""")

/** A space after a label that only the page's style sets apart: "Image creditsLibrary of Congress". */
private fun separateLabels(body: Element) {
    body.select("span[class*=label] + span").forEach { text ->
        val label = text.previousElementSibling() ?: return@forEach
        if (text.previousSibling() === label && label.text().isNotBlank()) label.after(TextNode(" "))
    }
}

/**
 * What opens at a tap or under the mouse, and a tool to vote with.
 *
 * Alpine, a common script, says it in the page: `x-show="open"` within
 * `x-data="{ open: false }"`. At Lifehacker that is the author's whole
 * biography, above the article. A group with a progress bar is a poll: Collider's
 * and Polygon's put a hundred titles in the text (Szept 1167).
 */
private fun dropClosedParts(body: Element) {
    val most = body.text().length * MAX_BYLINE_SHARE
    body.select("[x-show]").forEach { part ->
        val name = part.attr("x-show").trim()
        if (part.parent() == null || !SCRIPT_NAME.matches(name) || part.text().length > most) return@forEach
        val data = part.parents().firstOrNull { Regex("""\b$name\s*:""").containsMatchIn(it.attr("x-data")) } ?: return@forEach
        if (Regex("""\b$name\s*:\s*false\b""").containsMatchIn(data.attr("x-data"))) part.remove()
    }
    body.select("[role=group]:has([role=progressbar])").forEach { if (it.parent() != null && it.text().length <= most) it.remove() }
}

private val SCRIPT_NAME = Regex("""\w+""")

private val SCREEN_READER_CLASSES =
    setOf("screen-reader-text", "sr-only", "visually-hidden", "visuallyhidden", "u-hidden-visually")
private const val SCREEN_READER_CHARS = 120
private val STREAMED_PART = Regex("""[A-Z]:\w*""")

/**
 * Code set as a table of two cells, the line numbers and the code, made the
 * code alone. As a table the numbers stood beside plain text (Szept 1167).
 */
private fun numberedCodeToPre(body: Element) {
    body.select("table").forEach { table ->
        val cells = table.select("tr").singleOrNull()?.children() ?: return@forEach
        if (cells.size != 2 || table.selectFirst("table table, img") != null) return@forEach
        // With a space after each: "1</div><div>2" has none of its own.
        val numbers = cells[0].allElements.map { it.ownText() }.filter { it.isNotBlank() }
            .joinToString(" ").trim().split(SPACES).map { it.toIntOrNull() ?: return@forEach }
        if (numbers.size < 2 || numbers.zipWithNext().any { (a, b) -> b != a + 1 }) return@forEach
        val code = cells[1]
        code.select("br").forEach { it.replaceWith(TextNode("\n")) }
        code.select("div, p").filter { it.selectFirst("div div, p, div:has(div)") == null && it.children().none { c -> c.tagName() == "div" } }
            .forEach { it.appendText("\n") }
        val pre = Element("pre").text(code.wholeText().trim('\n', ' ', '\t', '\r'))
        table.replaceWith(pre)
    }
}

private val SPACES = Regex("""\s+""")

/** What a browser too old for a player would say: "Your browser does not support the audio element." */
private fun dropPlayerFallback(body: Element) {
    body.select("audio, video").forEach { player ->
        player.childNodes().toList()
            .filter { it !is Element || it.`is`("p, span, a, div, strong, em") && it.selectFirst("img, picture, iframe, source") == null }
            .forEach { it.remove() }
    }
}

private val NON_WORD = Regex("[^a-z0-9]+")
private val BYLINE_WORDS = setOf("author", "authors", "byline")
private val NEVER_STRIPPED = setOf("html", "head", "body", "main", "article")

/**
 * The most of a page's text a byline block may hold and still be removed.
 * How-To Geek's, biography included, is a few percent of its article.
 */
private const val MAX_BYLINE_SHARE = 0.25

/**
 * A picture and its credit side by side in a plain wrapper, made a figure.
 *
 * Engadget sets its pictures as `div > picture + span.gallery-image-credit`,
 * no `<figure>`, and extraction then drops the class that said which line
 * was the credit. When the reader moved the opening picture above the
 * headline, "Joshua Westbrook/Getty Images" stayed behind as a paragraph of
 * its own (18 October 2026). Said with the elements made for it - figure and
 * figcaption - the pairing survives extraction, a lifted picture takes its
 * credit along, and a picture further down keeps its credit under it.
 *
 * Only a wrapper holding one picture and nothing else but the caption or
 * credit, so a container of article text is never renamed.
 */
internal fun figuresFromCredits(document: Document) {
    document.body().select("[class*=credit], [class*=caption]")
        .filter { it.tagName() != "figcaption" && it.closest("figure") == null }
        .forEach { credit ->
            val wrapper = credit.parent() ?: return@forEach
            if (wrapper == document.body() || wrapper.tagName() == "figure") return@forEach
            if (wrapper.select("img").size != 1) return@forEach
            val others = wrapper.children().filter { it != credit && it.select("img").isEmpty() }
            if (others.any { it.text().isNotBlank() }) return@forEach
            if (wrapper.ownText().isNotBlank()) return@forEach
            wrapper.tagName("figure")
            credit.tagName("figcaption")
        }
}

