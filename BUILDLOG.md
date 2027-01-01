# Whisper - build log

What was done, when, and anything worth knowing next time. Newest first.
What changed for users is in [`CHANGELOG.md`](CHANGELOG.md); what is next is
in [`ROADMAP.md`](ROADMAP.md).

**Test devices.** The owner runs preview builds (`.dev`, signed with the
release key, so each installs over the last with data kept) on a Pixel 10,
and Google Play builds on two other devices.

## 1 January 2027 - 1.0.9, the release commit (Szept 1139)
- The owner passed all five steps on 863d160 on the Pixel 10, the test phone its nine. The app code of this commit is that of 863d160; only docs changed since.
- The owner moved the release to Sunday evening, 3 January; the changelog and README carry that date. The files wait here until then.
- The final files are made from this commit, and it gets the tag v1.0.9. Files made earlier under the same name are not to be used.
- Made from 0189cc97: 2,255 tests, 0 failed; signed with the release key, the same 11 permissions, the commit inside the files checked. The owner holds them back until launch day, without an early check on Play's internal track. Until then nothing goes to main.
- Old test files (Szept 1198): the test rig's folder had grown to 17 GB of pictures and database copies. With the owner's yes the finished rounds up to 29 December are removed there (16.4 to 9.7 GB), and the test phone is rid of the library feeds of the long tests; the rest follows after the release. To keep: results, logs and lists of sources.

## 1 January 2027 - The keyboard over the search results (Szept 1139)
- The owner passed all six steps on a4fbda7 on the Pixel 10, the test phone its eight, and the release files were being made. Then the owner saw the keyboard come up over the results when the phone is turned, and stay there while they scroll. Both are older than this build; fixed before 1.0.9, so the release files of commit 0a9d3f36 were stopped and a new build gets a short retest.
- Turning: the page forgot that the search had already had its keyboard, and Compose gives the first field of a page drawn anew the focus anyway. The page now remembers it through a turn, and the field takes the focus only for a new search or a tap, as Data sources has done for long. A keyboard that is up during the turn stays up.
- Scrolling with a finger lets go of the field: in the feed, on the launcher page and in Data sources.
- The cursor stood in front of the word after a turn or back from an article, so typing on went there. It is at the end now.
- The owner's choice: a new search opens the keyboard at once, as before.
- Tested: four new tests; those for turning and for scrolling in the feed and in Data sources fail on the code before. Not tested: on a phone.
- Build 863d160: 2,255 tests, 0 failed. The retest is docs/ADB_PLAN_863d160.md.
- On the test phone: R1 to R9 passed, no crash. A keyboard that is up survives every fold and turn, one that is away stays away. Seen there with 43,000 articles: closing a search shows its results for 5 to 6 seconds more (Szept 1176).

## 1 January 2027 - Four faults from the last round, fixed (Szept 1192)
- The round on the test phone with 463f249: no crash, nothing saved lost, four faults. All four are fixed in a new build, so the testing of 463f249 ends here.
- Search after Android closed the app in the background: the page came back with an empty box. What was typed is now saved with the page (KeepTyped), in the search for a source as well.
- Filter sheet: choices not yet applied went back to the old ones on a fold or a turn. They now wait for Apply. The same for a blocked word, a category's new name, the categories picked for several sources or a new one, and the place for the weather. Not for the account's password, on purpose: that is never written down.
- A picture opened full screen closed on a fold. It stays open now, back at its own size.
- Arabic and other right-to-left text: headlines and summaries on the cards were laid out from left to right, and a reader's text that opened with one English line was so as a whole. Each paragraph now follows its own first letter (asWritten). An Arabic paragraph that itself begins with an English word still goes from left to right.
- For a screen reader: the source switches and the tick boxes of the library, the first sources and the bookmark import say whose they are; the picture at the top of an article has the headline for a name; the source's mark and category on a card are left out, as its name does the same.
- Tested: ten new tests (LastRound109Test), nine of them failing on the code before; the tenth touches the source's mark on a card, which still opens the source. The first try at the one for Arabic cards passed on the old code: for a test, Compose makes a plain text's layout anew without the screen's direction. It now looks at what the card itself asks for; how it looks is for the phone. Not tested: on a phone.
- Build a4fbda7: 2,251 tests, 0 failed. It replaces 463f249; the test phone's retest is docs/ADB_PLAN_a4fbda7.md.
- On the test phone: R1 to R8 passed, no crash; the four faults are gone. The feed of GitHub #40 (2.7 MB) was found every time in 4 to 6 seconds, so the endless spinner of 1.0.8 is still not reproduced. Three small things, all older than this build, went to Szept 1176.
- Left for later: small touch areas (Save on a card 36 dp wide, the source's name in List with pictures 16 dp high).

## 1 January 2027 - A last round of tests that had been missing (Szept 1190)
- Why: the owner asked which tests were missed. Against Google's quality guidelines there was no record of: coming back after Android closes the app, folding or split screens, articles from right to left, words for a screen reader page by page, and older Android.
- What: docs/ADB_PLAN_last-round-109.md for the test phone, and helpers for it: FoldClosed, FoldOpen, FoldWide, FoldReset, KillInBack, LabelCheck. The automatic tests also run once as Android 8 and as Android 16, now the most used version. No change to the app.
- Result of the automatic tests on 463f249: as Android 16, 2,241 tests, 0 failed. As Android 8.0, 16 failed: 15 because the test itself needs a newer Android, one a small difference (8.0 and 8.1, many columns on a wide screen: back from a source, the feed stands about two rows higher). Left for after 1.0.9 (Szept 1176, 67).
- Tested: the helpers' syntax and the label check on a made-up screen. Not tested: on the phone.
- Undo: revert the commit.

## 30 December 2026 - The reader walk, and a first look at the text (Szept 1167)
- The owner asked for a long run on the test phone before 1.0.9: random articles of their own sources and the phone's, pictures and text checked by a script and by eye (docs/ADB_PLAN_reader-walk.md). It walks preview 7f35d19 (2174 tests, 0 failed), which stays as it is meanwhile.
- First the text alone, here: the newest three articles of 127 sources, 357 in all. General faults, fixed for the build after 7f35d19:
  - "Subscribe to our newsletter" and "Add us as a preferred source on Google" stood as lines above the article on six sister sites (18 articles with the next one).
  - A note that a player needs consent for its cookies stood in the text.
  - From the walking script's own trial: a date written once for a screen reader and once for the eye was shown twice ("Published On 29 Dec 202629 Dec 2026").
  - An address with the article's name behind the "#" can only be opened by the page's script. The site's front page was taken for the article; now the feed's own text stays.
- The trial on the test phone (10 articles of 10 sources on 7f35d19): no crash, no picture at a wrong size. What it found, fixed for the next build too:
  - Archaeology Magazine's cards for other articles stood under the text, as their heading had gone with the page's furniture. Three or more cards at the end, linking to the same site with the same button line, go now; a list that is the article stays.
  - "Link copied to clipboard", up to 84 times in a Telegraph live page, and "Getty" alone as a credit above the text.
  - Those three over 893 stored articles: 21 changed, all by such lines or cards.
- Round 1 of 50 articles, 50 sources: no crash, all opened, 13 marked. Fixed for the next build:
  - Newsletter boxes and closed menus go, by their class: on Google's blog three summaries of the article stood in its text. Not a heading, and not a block with more than a quarter of the page.
  - What a player says to old browsers ("Your browser does not support the audio element"), "Listen to article", a "[[duration]] minutes" that a script would have filled.
  - "Advertisement - scroll for more content" and its like.
  - Bylines: encoded twice ("Name &#124; Editor"), an address and the name twice, a copyright line among the names.
  - Compared over the 893 stored articles: 42 changed, each by such lines only.
  - The loading picture that stayed for good on Phandroid was an SVG logo, which Android can't draw. The cards leave SVGs out since 21 December (Szept 919); the reader does now too. Of 893 stored articles 14 had one: logos and icons, and in one Quanta article three diagrams, which can't be shown either way.
- Rounds 2 (on a slowed connection) and 3, 100 articles more: no crash, all opened. Fixed for the next build:
  - A picture that failed for good (refused, not there, or of a kind the phone can't draw) is taken out, in the text and at the top; its caption stays. One that failed for want of a connection keeps its place.
  - The larger sizes that only a `<picture>` names are used when they're the same file: The Guardian's photos came out soft, from a file of 445 pixels.
  - One feed gives the article's own page as its picture: no picture now.
  - Text that a page keeps for screen readers, or has hidden, stays out; not the article some sites send in a hidden part.
  - Code set as a table with line numbers is shown as code.
  - "After newsletter promotion", "Loading comments…", "View 8 comments", a player's "/0:30".
  - Compared over the 893 stored articles. A rule for a "By" on its own took the word out of a sentence and a code sample as well, and was dropped.
- Round 4, 50 articles more: no crash, all opened. Fixed for the next build:
  - A comic was cut to 16:9 on top, and xkcd lost its last line. An article that is one picture, without text, or with little and either a line of the picture's own for the mouse or "/comics/" in its address, keeps it in the text, where it's drawn whole; that line goes under it. A first version took any short article with one picture for a comic; 17 tests of the full suite caught it.
  - Buttons ("Shop Now", "SEE 0 MORE") go, but not one inside a sentence or around a picture.
  - What a page writes twice, for wide and for narrow windows, stands there once.
  - "Image creditsLibrary of Congress": a label is set apart from its text.
  - Left: an advert inside an article at WERD, as the site's own.
- Two feed tests failed in the hour after midnight, when "Yesterday" stands among their sixty articles and moves the line they tap off the screen. They run at midday now, whatever the hour.
- Preview b5434d9 (31 December): all the fixes above, 2,202 tests, 0 failed. It walks the 200 articles again, 50 new ones, then Block C.
- b5434d9, the marked articles again (70): no crash, the fixes hold. Three more, two of them side effects, fixed for the next build:
  - A comic was whole but too small to read: it is drawn as large as a browser does, up to three times its own pixels.
  - A video went with its refused preview (Geeky Gadgets): the plain video tile takes its place. A preview that opens an article stays in the text, as on top its link was lost.
  - The Guardian's "skip past newsletter promotion", a bare link.
- b5434d9, 100 newly fetched articles: no crash, no text or photo missing. On a slow line and in flight mode every picture kept its place and came later. Leftover lines only, fixed for the next build:
  - The page's own date, above the text or as its last line, where the reader's line has it; not in a live page's text, a list or a heading.
  - "Follow us" and "set us as a preferred source", known by the link to Google's page with the site's own address; news about it stays.
  - A box that opens at a tap or under the mouse (Lifehacker's author biography), and a poll with its hundred titles (Collider, Polygon).
  - "Advertisement. Scroll to continue reading.", with its full stop.
  - Compared over the 893 stored articles: 105 changed, each by such lines only.
- Preview 49357e2 (31 December): 2,212 tests, 0 failed. It walks the marked articles, Block C and 50 newly fetched ones.
- 49357e2 on the test phone: marked articles and Block C passed, no crash. The 50 new ones showed two old faults that stop a release, found by looking for captions without a photo:
  - Photos inside an article missing, only the caption left (Irish Independent, Travel + Leisure; in the stored pages also the Daily Mail, The Age, Brisbane Times, La Nacion, Helsingin Sanomat, Ilta-Sanomat). The extraction throws out every button, and a photo that can be enlarged often stands in one; it also throws out what is named like clutter ("img-share"). From a photo up to its figure nothing is a button or has such a name any more.
  - A quiz shown instead of the article (Collider): it was longer than the story. A quiz goes before the extraction, known by its many choices; a page that is mostly a quiz keeps it.
  - Compared over the 893 stored articles: about 40 photos back in 14 articles, none lost. The first two tries lost photos at the Guardian and a whole CBR article, and were narrowed.
  - Only newly fetched articles gain from it: a stored one keeps its text.
- Preview e92034c (31 December): 2,214 tests, 0 failed. To confirm on the test phone: the photos of the Irish Independent and Travel + Leisure, whose pages couldn't be fetched here.
- e92034c on the test phone, first result: the photos are back at the Irish Independent and Travel + Leisure, and the Collider quizzes are gone. One older fault showed up with them: the first photo of an article went when another one stood on top, even under a heading of its own. Now, after a paragraph or a heading, it goes only if its name says it's the same photo, or if it's the author's portrait. In the stored articles 12 photos are back, no photo twice.
- e92034c, 50 newly fetched articles of 38 sources: no crash, no caption without its photo. Ten small leftovers wait for the version after 1.0.9 (Szept 1176).
- Preview eb3c595 (31 December), meant to be the last before 1.0.9: 2,216 tests, 0 failed.
- eb3c595 on the test phone, 33 articles: passed, no photo lost or shown twice in a row. But 24 of 165 stored Irish Independent articles opened without any text: earlier versions had stored the page's podcast list for them, which the reader now takes out. New ones were fine; whoever updates would have met the old ones.
- A stored full text with nothing left once cleaned, or with no picture and less text than the feed sent, now counts as damaged (16 of the 24 had nothing from the feed either, caught in review before a build): the feed's text is shown and the page fetched again, once per opening.
- 6e9edf3 was not built: one test failed, by chance. Page tests asked the internet for made-up pictures, and the reader now takes out one that gets a 404, at times before the test looked. Pictures now neither come nor fail in page tests, unless the test is about them.
- Preview 8d6a781 (31 December), meant to be the last before 1.0.9: 2,217 tests, 0 failed.
- 8d6a781 on the test phone: the empty articles fill in again, but a good short page was thrown away at every opening when the feed's text, its photo's caption included, was longer (2 of 10 Irish Independent articles). The comparison with the feed's text is gone: only a stored page with nothing at all to read or see is fetched again, and a page that is only a photo counts as something.
- Preview 8cd0f68 (31 December), in place of 8d6a781: 2,217 tests, 0 failed.
- 8cd0f68 on the test phone: passed. The short articles stay after a second opening, six empty ones filled in again (one opened offline first), three synced ones read the same offline, five ordinary ones whole. The owner's check on the Pixel 10 is next.
- 8cd0f68 passed the owner's five steps on the Pixel 10. The final 1.0.9 files are built from the commit of this line; those of 30 December are out of date.
- The final 1.0.9 file (commit b3959caf) on the test phone: installed over the file of 30 December with all data kept, every screen right in light, dark, German, Ukrainian, large text and landscape, security scan as before. Not repeated: the update from 1.0.8, which passed with the file of 30 December; nothing about stored data changed since.
- The reader walk is done, about 470 articles; its script is kept in docs/adb/reader_walk.py for the next one.
- The release waits for a test of the feed library the app ships with (909 feeds; Szept 1182). The 575 feeds not looked at before were fetched here: 521 answered, and 826 pages went through the reader.
- That run found photos lost on ESA, DirtFish, VnExpress, Folha, The Reporter, HuffPost, PetaPixel and others. The extraction throws out a box with little text and some pictures, a button, or a link that runs a script, with the photo in it. Boxes that hold only photos and captions are now kept, by a name the extraction passes over. A first try called them `section`, which it counts as text: Dagens Nyheter lost its introduction.
- Also: a part of a story with photos and a list of links stays (Love and Olive Oil), an address waiting in `nitro-lazy-src` is used, a comic of pictures alone keeps them (The Oatmeal), and iDNES's request for consent, which never says "cookie", is no article.
- Compared before and after on 1,921 stored articles: 26 have more pictures, none fewer, and one lost a caption.
- Four podcasts of the library are larger than the 10 MB the app accepts (Tim Ferriss, Software Defined Talk, Clark Howard, So Money). For the clean-up of the library.
- Preview 3c4767a (31 December): 2,221 tests, 0 failed. Held until the first batch of the library walk on the test phone is in, in case that adds something to fix.
- First batch of the library on the test phone (219 articles of 285 feeds, no crash) found pages where something else stood in the article's place. Fixed: ANSA's seventy teasers, joined into one text by the rule meant for articles split around adverts; offers to subscribe (Business News, Der Spiegel); a podcast's page about the show instead of the episode; The Onion's headlines; a script's record above the text (Amar Ujala).
- And pictures that are none: one-pixel counters as lead picture (The Conversation), a newsletter's or a button's picture (Prague Morning, Reforma), an icon as wide as the screen (Interaksyon). BikeEXIF and Ilta-Sanomat had a larger photo on offer, its size named in the address's path.
- Taking out all that a page hides was tried and given up: NZ Herald hides its own paragraphs that way.
- 3c4767a is not sent out; the next build replaces it.
- Preview 5ad4f75 (31 December): 2,229 tests, 0 failed. The test phone checks the reported pages again, then walks the other two batches of the library on it.
- Second batch (215 articles, no crash, 5ad4f75) found text missing. The BBC sets every few paragraphs in a box within a box, and the extraction took one box: 14 BBC articles of the 1,921 stored ones had half their text or less, and nothing had shown it, since each read as an article that starts somewhere. Now the paragraphs of one kind are counted, and when 15 % of them were left behind the page is read again with them side by side. Also Jalopnik, UOL, Kraken, POPSUGAR.
- Then looked for the same fault in all stored pages, by comparing each page's own paragraphs with what was kept. An article that lost its first two paragraphs is now read again too, also when they stand in the page's header: Quanta Magazine had lost its opening, the Cheezburger sites theirs. Text a page hides is never fetched this way, it may be for subscribers (NZ Herald stays as it was).
- Twelve errors in the full-text download, all UOL: the extraction library picks a box, cleans it away, and then asks the missing box which way its text runs. That step is left out when the box is gone; Quartz's whole story had been lost to it.
- Love and Lemons' 25 dishes went as "cards for other articles": such a row must now be shorter than the text above it. DR's short news, eleven articles in full on one page: the one with the page's title. A feed that links to its site's front page (Hidden Brain) keeps its own text. Boxes to sign up by email go, with the notice of a subscription plug-in.
- Canberra Times hides its text for subscribers; the feed's line is right there.
- 5ad4f75 is replaced by the next build.
- Preview 0644094 (1 January): 2,238 tests, 0 failed. Not sent out: the third batch added the following.
- Third batch (234 articles, no crash), the whole stored text compared with the site's own paragraphs. BBC Sport had the same fault as BBC News. A page that gave all but two paragraphs is now read again too (PopSugar, a long essay's footnotes, NRK). A long paragraph said twice stays once (Malaysiakini, Relay FM). Sentences in boxes of their own get a space (Helsingin Sanomat). A feed's text escaped once too often no longer shows its tags (Arutz Sheva).
- Express, Dublin Live, Irish Mirror and ESPN answer with an empty page that tests for a browser; the feed's text stays.
- Preview eeea6fe (1 January): 2,241 tests, 0 failed. For the test phone: the reported pages of batches 2 and 3 again, then the owner's short check.
- eeea6fe on the test phone: 44 articles, every one whole, no crash. An older fault came up: UOL sends 89 of 114 entries without a title, and each card had an empty gap for its headline (The Daily Star and Enterprise too). Such an entry now takes the start of its own text as headline.
- Preview 463f249 (1 January): 2,241 tests, 0 failed. For the test phone (UOL, Enterprise), then the owner's short check.
- Left: a page that is mainly a video doesn't say so when the player comes from a script (Aeon). An idea, not a fault: the reader shows all the text there is.
- Compared over the same 357, before the date was added: only those 21 changed.

## 30 December 2026 - Pictures in an article at their right size (Szept 1166)
- The owner's screenshots from the Pixel 10: a picture in an article was smaller at first and full width later; on GSMArena a gallery came as tiny pictures.
- Cause, in every article and in 1.0.8 too: the fade from the loading picture to the real one (Coil's crossfade) gives both the wider shape of the two. The loading picture is 16:9, so a square picture was drawn at 56 % of its width, and stayed so after the fade until it was drawn anew. The figures on both phones fit that exactly.
- Now the picture takes the loading picture's place without a fade. The launcher page and the feed keep theirs: pictures there fill a fixed space.
- A picture too small for the column is as wide as its page says, as in a browser, up to twice its own pixels. GSMArena's previews stay small: the page has no plain link to the large ones, only a script.
- ReaderPictureSizeTest draws the picture and measures it: 93 pixels before for the gallery's 165, as on the test phone.

## 30 December 2026 - An article stored once, and what the test phone found on 47d03c4 (Szept 1156 to 1158)
- The test phone passed the Irish Independent (11 of 11) and the comic. Of 13 other sites two failed.
- Finance Magnates (1158): the page carries the article twice, for a phone and for a wide screen, one hidden by style. Since 1154 the reader takes that article (before, it showed interviews), so both copies came along. A block of 500 characters or more that repeats an earlier one word for word now goes. Of 1,068 articles only the two of that site changed.
- Quartz (1157): one chapter of a list article. Left as it is. The site refuses every fetch but the phone's, and in a copy of the page the fault didn't come out the same. The page has six more or less complete stories under the asked one, which the extraction library can't tell apart, or fails on. Not from 1154: that rule only replaces a text sharing under 25 % of the page's own words, with one that has 50 %. Tried and taken back: joining sections side by side, which didn't help and changed the order of two good pages.
- The reason a page was turned down is a warning in the log now, so previews and releases have it (1156).
- The reader check needs --rerun: Gradle doesn't see a changed folder and says "up to date". The comparisons before were real runs, by the times of their results.
- Test phone on 02a3a8f: every step passed, no crash. Its Finance Magnates articles showed the feed's own text, a little longer than the page's now that is single; the stored page text itself was checked in the reader check, not on the phone.
- The owner's three steps passed on the Pixel 10. The final 1.0.9 files are built from cb4bbeb5: 2169 tests, 0 failed, the key, version and permissions as before. The tag v1.0.9 goes on that commit. The file itself is looked at on the test phone next (docs/ADB_PLAN_final-109.md).
- That check: no new fault in light, dark, German, large text and landscape. The plan asked for Japanese, which Whisper doesn't have (it has ten languages; my mistake). Its report named the gap that updating from 1.0.8 had not been tried with the release files: docs/ADB_PLAN_update-108.md.
- That update passed: 7 sources, 102 articles and the settings are the same field by field, database 34 to 35, no crash. Not tried: signed in to a sync account, or through a store. The files are ready to publish on 2 January.
- Built as 02a3a8f. Undo: revert 02a3a8f6.

## 30 December 2026 - Is it the article? Asked of any page (Szept 1154)
- The owner's question: are these fixes for one site after another? No site is named in the reader's code, but the faults had been found by opening one site's articles. So: the wide check, scripts/real-feed-check.py with RealFeedReport, over 300 random feeds of the library, 414 article pages.
- Of 334 articles read from their page about 17 were something else: a menu (Globes), an entertainment list (Naftemporiki), 35,000 characters of interviews (Finance Magnates), "JavaScript is disabled" (Le Monde).
- The rule: the words of the page's title and description and of the feed's summary are looked for in the text taken. Under 25 %, the page's own article or main element is read instead, if that has half of them. Under 10 % in a short text, the feed's own stays. Too few words, or a script without spaces (Japanese, Chinese, Thai), and nothing is judged.
- Result on the same pages: 511 of 528 read as before, 11 now right or back to the feed's summary, 6 without icon labels ("Gallery icon"), none worse. The app and the check share the code now (readPage), so they can't drift apart.
- Tried on 300 other feeds of the library, 443 pages, which the rule was not made with: it acted on 5 articles, all rightly. Two of a site's articles were its cookie consent page, too long for the rule about short texts; such a page, about something else and with the word cookie three times, now gives way to the feed's summary too.
- Left alone, one-offs: a review site showing another review, a comic's newsletter box, a magazine's AI summary, two photo galleries.
- 693d57e was built and never sent. 2d365d4 was never sent. Built as 47d03c4. Undo: revert 47d03c41 and 2d365d49.

## 30 December 2026 - Seven real pages read right (Szept 1152, 1153)
- The test phone's job on bd8eebc found two more faults, neither covered by the fixes below.
- 1152: a podcast's text without any link. Extraction had taken the inside of one card and left its link behind, so counting links saw nothing. Now the text is compared with the text of the page's cards. Measured on 166 pages of the feed library: 25 % at most; the four faulty pages 100 %.
- 1153: free articles without text. That feed sends most articles as a picture without a summary, and the rule made for xkcd turned down any page text that came without a picture. A page that calls itself an article (og:type) is now taken at its word, and the feed's picture is kept above the text. xkcd, Explosm and Penny Arcade make no such claim.
- The log says how much page and feed had when a page is turned down, but only in debug builds: R8 strips Log.i from previews and releases (found by the test phone's session). A refusal by the site is logged as an error and does show. Left for after 1.0.9.
- Tested: FullTextRunTest, the two new tests fail on the code before; seven real pages of the site, five for subscribers and two free, all give their own text.
- b89373d was never sent. Undo: revert 693d57e5.

## 30 December 2026 - The free paragraph of a paywalled page (Szept 1147, second part)
- bd8eebc kept the feed's text when a page gave only cards. The owner opened an article whose feed has a picture and no summary: a picture, a headline and nothing under it.
- Now the page is read again without the cards, and on the real page that gives its summary and free paragraph. The feed's own stays only when that leaves nothing, or less than the feed has.
- A feed's lone picture no longer refuses that second reading: the free paragraph has no picture of its own, and the card's is drawn above the headline anyway. Elsewhere the rule stays (xkcd).
- Tested: FullTextRunTest with four kinds of page, and the saved real page through the download and the reader. Never sent on its own; see the entry above. Undo: revert b89373d1, 3347ec0b, then bd8eebcb.

## 30 December 2026 - A paywalled page read as the site's podcasts (Szept 1147)
- Seen by the owner on 4b345c7, whose own round had passed on both phones: an Irish Independent article opened as three podcasts, underlined from end to end.
- Cause: without a subscription the page has one paragraph; the longest text left is "Latest Podcasts", each a link around a picture, a heading and a description. The guard for a page that gives less than the feed counts characters, and these are long. In a browser the subscription box comes by script beside the paragraph, and with it the right part is found; Whisper runs no scripts.
- Fix: when more than half of the text taken is such cards, the feed's text and picture stay (isMostlyCards). Links of a few words don't count, so a weekly list of links stays an article.
- Measured on 166 article pages of the feed library: 11 % at most; the faulty page 99 %. Tested: FullTextRunTest, through the real download; it fails without the fix.
- An article downloaded before keeps its old text. The free paragraph itself: see the entry above.
- Built as bd8eebc, one short round. Undo: revert bd8eebcb.

## 30 December 2026 - A source you add is fetched at once, and typing an address after Sign out (Szept 1142, 1143)
- Found by the test phone on the release file built the day before. The owner wants every known bug gone first, so 1.0.9 gets one more preview, a short round, and new files after it.
- 1142: nothing asked for a fetch when a source was added by its address, shared from the browser, or came from a library pack or a bookmarks file; only the welcome screens and an OPML import did. With other sources there the next scheduled sync hid it; a first source showed "Nothing came back". 1.0.8 had it too. Now SourcesRepository asks: one source is fetched alone, several with one sync for all, on mobile data too as the reader asked for it, and also when the page is closed at once.
- 1143: a page opened while signed in kept "the address is done" after Sign out, so the first letter of a new address went on to the login. It is asked over again now. It wasn't the test phone's typing.
- Tested: AddedSourceFetchTest; its four tests of the two faults fail on the code before.
- Left as it is: an OPML import still waits for Wi-Fi when "Sync on Wifi Only" is on.
- Undo: revert 4b345c7d and 605f6a13.

## 29 December 2026 - Plain http behind a proxy, and 1.0.9 built again (Szept 1049)
- The scan's one high finding is the cleartext setting, deliberate (641). Reading the code with it turned up a gap: on a phone that uses a proxy at a home address, the rule "http only at home" judged the proxy, not the server.
- Tried with a proxy in a test: an address typed at sign-in was safe, as a public http one becomes https first, and a sign-in is never sent on to another server. But a home server's redirect to a public http address was followed, without the token. PRIVACY.md says it is refused.
- Fix: behind a proxy the server's name decides, by the rule that sign-in uses (plainHttpAllowed). Both new tests fail without it. The release files were built again, from 6d5d1c80.
- On the way, the Mosaic test in TurnInReaderTest failed now and then. The place was right, 48 px each time; the tile was 200 px shorter once its picture had failed, and the test asked the real internet for it. Pictures now never arrive in that test.

## 29 December 2026 - Release 1.0.9 prepared (Szept 1037)
- The owner's day of use on 939988a was clean, so 1.0.9 is that app code plus its version (build 10), the texts and five library feeds. Release commit 2a802110, replaced the same evening (above); nothing is published yet (1139).
- The texts no longer say that Whisper works fully offline: only saved articles are kept whole (1132). Sharing a site to Whisper is in the notes; the store notes are 500 characters, Play's limit.
- Feed library, checked the same day: 910 addresses, 5 to replace. Two were new since 24 December: the French foreign ministry's feed leads to a web page (now RFI's news from France) and UrduPoint is gone (now BBC News Urdu).
- Checked: 2,153 tests, pictures and lint, 0 failed; our own key on both files, not debuggable; F-Droid's scan of the source and of the app, 0 problems. Not yet: the outside security scan of the final file (1049).

## 28 December 2026 - The feed's place in Mosaic, after turning in the reader (Szept 1133)
- What the test phone saw on 831e4e7: with a wide story at the top, turning the phone there and back in the reader brought the feed back one row higher.
- Cause: not the wide story itself. Mosaic moves a few tiles up to level its lanes, and with four lanes (on its side) other tiles than with two, so the same number in the feed is another article. The articles at the top are saved by name too, but that was used up by the first turn; behind the reader nothing is drawn to save it from again, so the second turn had only the number.
- Fix: what was saved goes on being the place until the feed has been drawn (KeepPlaceAsReadGo).
- Tested: TurnInReaderTest has Mosaic on the real screen, on a wide story whose number differs between the two; before the fix the tile after it was at the top. A second test scrolls on afterwards and turns again: the old place is forgotten. Not tested: on a phone.
- Rig jobs 2 and 3 on 831e4e7 (29 December): no fault, no crash. Quartz has articles again, so the empty feed (1117) could not be checked on a phone.
- Built on 29 December as 939988a (card 1134), 2,153 tests, none failed. One rig job, as only the feed's place has changed, then the fresh start.
- On the test phone, the same day: the place in Mosaic is kept 6 of 6, no crash, and the search is as quick as on f3adc07 again. The fresh start (Block W) passed too: 131 sources before and after, none twice, and the tour stays away after Skip, 4 of 4 (GitHub #43). Seen once, left as it is: when new articles are waiting as Android closes Whisper, the story at the top is still there on reopening, but may be a small tile instead of a wide one.
- Undo: revert the commit.

## 28 December 2026 - Three small faults, for the same build (Szept 1117, 1118, 1119)
- The owner asked what else should go in, as 1126 needs a new build anyway. Every open bug was looked at; these three could be fixed.
- 1119: with an article open while the phone turned, the feed came back at the top of its card. The share of the card was kept, but given back only if the card was drawn within a second, and behind the reader it isn't drawn at all. It now waits until the feed is back, and a second turn passes the share on. TurnInReaderTest does it on the real screen: 40 % of the card before, 0 % after without the fix, 40 % with it.
- 1118: "Set location" opens the Location page, in the app and from the launcher page (it has an address of its own now).
- 1117: a site that says "unchanged", or sends the same again, about a feed that had nothing in it counts as empty again, and doesn't clear its failures. SourceRefillTest has both kinds of site, and the feed filling again.
- Left out: 1098 (a late sync, seen once, not understood, and not again in the last idle night), 1044 (after a force-stop, Lawnchair connects again only when it comes to the front: Android's doing), 1096 (nothing to fix unless the fresh start shows it), GitHub #2 (waits for the reporter), and the updates of libraries (GitHub #44 to #47, after the release).
- Not tested: on a phone; that is Block D of the new round.
- Built as 831e4e7 (card 1127), 2,151 tests, none failed. The round is three rig jobs instead of five: the reader, the idle night and the backup have no change since f3adc07 passed them.
- On phones, the same evening: the owner's T1 to T4 passed on the Pixel. Rig job 1 passed on the test phone: the right article 3 of 3 (1126), "Set location" (1118), turning in the reader in Cards 4 of 4 (1119). One fault left, 2 of 2: in Mosaic with a wide story at the top the feed comes back one row higher (1133), for the next build. The launcher page comes back by itself after Android closes Whisper, 4 of 4, so 1044 is closed.

## 28 December 2026 - A tap on one article opened another (Szept 1126)
- What the owner saw, on f3adc07: a tap on one article opened a different one, which had been open in the reader two hours before.
- Cause: Android closes Whisper in the background with an article open. The next tap from the launcher page or a notification starts it again, and reaches MainActivity (onNewIntent) before the first screen is drawn. It was dropped there, and the navigation brought back what had been open.
- Fix: such a tap is held until there is a screen, then followed.
- Beside it: a browser tab opened from the launcher page has the feed beneath it. When the page left open was the only one, with no feed under it, closing the tab landed on that page. The feed now takes its place (backToFeed).
- Tested: ReopenedByATapTest starts the real screen from its saved state with a new tap; before the fix it opened the old article. BackToFeedTest has the lone page. Not tested: on a phone. That Android had closed Whisper at that moment is a conclusion, the report doesn't say it.
- For 1.0.9, so it needs a new build and a new round.

## 28 December 2026 - Reading offline, decided for 1.1.0 (Szept 1125)
- Without a connection the owner had headlines and short texts only: a sync downloads at most 50 whole articles, and pictures only for saved ones. By the owner's reports about 1 in 5 new articles had its text. Works as built, but not what "works offline" promises.
- Decided with the owner: see ROADMAP, "Reading offline". Nothing is built yet. Later the same day: off for new users; one page for it and the full-article settings, drawn in five versions with the owner; and long explanations in Settings go behind an "i" (docs/EXPRESSIVE.md).

## 28 December 2026 - The order of Settings in 1.1.0 (Szept 1120)
- The owner chose, from Harmonic, 1.0.9 and three drawings side by side: Appearance, Your feed, Reading; then Sources, Fetching, Your data; then Help, About. Written into docs/EXPRESSIVE.md, "Settings pages". Nothing is built yet.
- Test phone, f3adc07, jobs 1 to 4: no crash. One small older fault is left for 1.1.0: the place in the feed after turning the phone in the reader (Szept 1119).

## 27 December 2026 - Whisper and Harmonic, page by page (Szept 1033, 1114)
- For 1.1.0's design (owner): every page of 1.0.9 drawn on the computer from the app's own code, with made-up articles: phone light and dark, landscape, unfolded and tablet, with the menus and dialogs. No change to the app.
- Harmonic 3.2.13 is compared from the pictures in its own repository. Its welcome and settings pages come from the test phone: docs/ADB_PLAN_design-tour.md, after the round's last job.
- Pictures drawn of the settings pages and a licences page in 1.1.0's style (docs/EXPRESSIVE.md, "Settings pages").

## 27 December 2026 - The plan until 1.0.9 is out (Szept 1033, 1037)
- 1.0.9 goes out on the weekend of 2 January. Until then it takes only fixes, for a fault found in testing or reported on GitHub; each one means a new build and a new round.
- 1.1.0 follows directly, with three wishes from GitHub beside the redesign and the widget (#21, #22, #35). This week only its pictures are drawn; nothing is built.

## 27 December 2026 - Preview f3adc07 replaces 9eca2db (Szept 1112)
- What: 9eca2db and the Share menu. 2,140 tests, pictures and lint pass; signed with the release key; attached to its card. The test phone hadn't begun on 9eca2db, so its five jobs move over as they were planned.
- The plan is now docs/ADB_PLAN_f3adc07.md; new in it: D0, sharing from a real browser, with Whisper closed and open.
- Not tested: on a phone.
- Undo: install 71a05cc over it.

## 27 December 2026 - Share an address to Whisper (Szept 983, GitHub #40)
- Why: the reporter of #40 tried Share first and Whisper wasn't offered; Neo Feed's issue 26 asks the same. The owner wants it in 1.0.9, even with a delay.
- What: a share target for text on the main screen. The first web address in the text opens Add source, filled in and searching; with none, a line says so. An intent is used once: not again after the screen is rebuilt or opened from the recent apps. The splash is skipped, as for the other ways in. Whisper leaves itself out of its own Share menu.
- Weighed: any app can send such an intent, so any app can make Whisper look at a web address. It happens in plain sight, web addresses only, and adds nothing by itself; a browser does the same.
- Tested: ShareToWhisperTest, on the real main screen, closed, open and rebuilt. Not tested: on a phone, from real browsers.
- Undo: revert the commit.

## 27 December 2026 - Preview 9eca2db, the last 1.0.9 candidate (Szept 1104)
- What: main at 9eca2db, with the four small faults mended and the crash on long reads. 2,132 tests, pictures and lint pass; signed with the release key; attached to its card.
- The round starts again: docs/ADB_PLAN_9eca2db.md, five jobs for the test phone from this evening (the plan was renamed for f3adc07), five steps for the owner. New in the plan: Block D, Q6 (the schedule after the clock was ahead) and a look for a service left in the foreground (1098). The clock test now comes before the idle night.
- Not tested: on a phone.
- Undo: install 71a05cc over it.

## 27 December 2026 - Neo Feed's and HomeFeeder's issues read against Whisper, and one crash found (Szept 1103)
- Why: the owner asked whether the projects Whisper came from have met faults we'd meet too.
- HomeFeeder is archived, with three old issues, none of use. Neo Feed has 39 issues and 100 commits since Whisper's last common one (30 August).
- Found: its issue 66, a crash while scrolling, "Couldn't read row 594 from CursorWindow". Whisper had that for one read (Szept 678) and mended only that one. Android reads a long result in windows and asks again for each, so articles deleted in between break it. LongReadsTest showed it for seven more reads, the search among them. All long reads of articles are now one snapshot (@Transaction).
- Already right here: the launcher page closing behind an article and its wrong call numbers (68), read state from the launcher page (67), a sync flag stuck after a kill (70: Whisper asks the work itself), weather that waits for a restart (69), certificates all trusted (their commit 4f11883), Google's block in the APK (64), syncing against the settings (30).
- Wishes there that Whisper lacks: sharing a feed's address to the app (26), and fewer than 25 articles per source (57).
- The test that failed now and then (Szept 1082, "the header is back after a search") took the feed for the search's results; it now looks for something only the results have. The app was right.
- Tested: LongReadsTest, failing before and passing after. Not tested: on a phone; the crash is too rare to wait for.
- Undo: revert the commit.

## 27 December 2026 - The test phone's night and Mosaic on 71a05cc (Szept 1095, 1100)
- The repeated idle night passes: one sync by itself in deep sleep, no crash. Mosaic's empty space is there on a phone too: seven measured, 51 dp on average, the worst 186, one more of 166 on an extra screen. That is the "before" of the fix below.

## 27 December 2026 - The last small faults fixed, for one more 1.0.9 build (Szept 1101: 1081, 1092, 1093, 1102)
- Why: the owner wants every known fault gone before 1.0.9 and is in no hurry. The build waits for tonight's results of the test phone on 71a05cc, so that whatever they show goes in too.
- Mosaic (GitHub #42): the tile heights used to level the two lanes are the tiles' own again, with the headline broken into lines word by word. MosaicLevelTest draws the tiles and measures: heights right within 8 dp for about nine tiles in ten, and no space over 80 dp in three made-up feeds of 100 articles. Some space stays: a wide article has to wait for both lanes.
- Reader, the headline twice: titles are compared after NFKC, so a full-width "&" is a plain one. Headings 1 to 3 have their own line height; for that each is a paragraph of its own, and the break beside it is left out of the text. New picture: reader-headings.png.
- Turning the phone: the share of the first card above the top goes along, not pixels, as cards differ in height between column and grid. Kept over a new start of the page as well.
- Clock ahead: the next sync, and the check on syncing, are planned again when they are further away than their interval. Looked at when Whisper starts and when Android reports a changed clock (a new receiver, no new permission). The daily update check and the backup are left as they were: they right themselves once the time comes. The scheduling moved from MainActivity to SyncSchedule.kt.
- Not tested: on a phone.
- Undo: revert the commit.

## 27 December 2026 - The Pixel's report after a day on 71a05cc (Szept 1028)
- Nothing in it to fix: 9 scheduled syncs finished, one cut off by Android after a second and made up for 28 seconds later, 255 pictures without a failure. IT Security Guru, Quartz and Coolsmartphone fail at the sites' end.
- Full text can't keep up with 128 sources: 2,473 articles wait, at most 50 are fetched a round. Opening one fetches it.

## 27 December 2026 - Mosaic's empty space with Drudge Report, reproduced on the computer (GitHub #42, Szept 1081)
- The reporter uses Mosaic. Drawn with the real feed (51 articles, 8 with a picture), alone and mixed with made-up sources that have pictures: no tile has a hole in it. The space is above the wide articles, which start only where both columns have ended.
- Cause: levelBeforeLeads goes by mosaicTileHeight, which no longer fits the tiles. It gives a tile without a picture 13 dp too much on average, and one with a picture about 30 dp too little, so the wrong tiles move up.
- Measured on 8 mixed feeds, 144 wide articles: the space is 38 dp on average, 139 at most, over 80 dp 23 times. With the heights corrected: 25 on average, 142 at most, over 80 dp 7 times. So a correction helps, but doesn't remove it.
- At first left for after 1.0.9; fixed the same day, see above. docs/ADB_PLAN_mosaic-gap.md has the test phone confirm it, after job 7.
- Also today: the owner's T5 passed; GitHub #43 (the welcome comes back after a cold start) is probably the feed tour, and Block W checks that (1070).
- Not tested: on a phone. The drawing was a throwaway test, not kept.

## 27 December 2026 - 71a05cc's test phone jobs pass, bar the night's syncs (Szept 1085, 1091)
- All five jobs ran, with no fault of the app and no crash. The new Hide, the order of articles of one moment and the keyboard in the launcher page's search all pass.
- Not tested: automatic syncs in the idle night. None was due: Block Q on 247a8ce had moved the clock to 02:01 the next day, the scheduled sync ran at that clock, and the next run stayed two hours after it.
- What: the night again as jobs 6 and 7, for 6 hours, with a check in Block N that a sync is due within the interval before it is armed. FeedSyncer changed a little since 247a8ce's good night (it no longer lets read articles go), so that night isn't taken as proof for this build.
- Seen by the test phone, read from the code, not tried: turning the phone moves the feed to the top of the card it was partway into, as only the card's number goes along to the other layout. 247a8ce has the same lines. For after 1.0.9 (Szept).
- Undo: revert the commit; nothing in the app changed.

## 26 December 2026 - Preview 71a05cc, the last 1.0.9 candidate (Szept 1075, card 1085)
- 247a8ce's round is over: the test phone's five jobs pass (1064). The idle night had two automatic syncs of about 9 seconds and no crash; Android's own backup restores over an existing Whisper. Not shown by it: a restore onto an empty phone, and phone-to-phone transfer.
- What: main with 1071, 1072 and 1073 since 247a8ce. No change was needed from jobs 4 and 5.
- Tests: 2,113 run, none failed, 1 skipped; picture tests and lint pass on this commit; signed with the release key.
- Test plan: docs/ADB_PLAN_71a05cc.md. Block Q is changed after job 4: it goes by the failure counts, as a preview has no info lines in the log, and moves the clock 7 hours at most, since at 14 hours living sites failed on their certificates.
- How: the signed build ran in a worktree of its own beside the tests, with the same checks as scripts/preview.sh; about 9 minutes together.
- Not tested: on a phone.
- Undo: install 247a8ce over it; the database is the same.

## 26 December 2026 - First pictures of the 1.1.0 redesign, the tablet, and a question about empty space (Szept 1077-1081)
- Concept pictures of 19 screens, Calm and Expressive, light and dark: the feed, card menu, filter sheet, reader, first sync, look choice, Appearance, a shorter Backup page and the widgets. Pictures only, nothing built. Every one has a number or letter to refer to.
- Checked against Google's list guidelines and Material source: settings groups follow them (4dp inside, 2dp gaps); the 20dp outer corners, 16dp at Google, are kept to match the cards.
- Short texts in 1.1.0 (964): one short line per setting, the longer explanation behind an information button. Whether every setting gets the button is open.
- The tablet: the rig's first try failed as its USB link kept dropping; the second passed, connected and under control. The test phone stays the rig's default device.
- GitHub #42: an empty space where an article has no picture, with Drudge Report as the example. Drawn with today's code, such an article has no gap in the reader. From the code, not tried: 1.0.8 probably leaves blank lines there, and a picture that fails to load keeps its space in every layout but Mosaic (1081).
- Undo: nothing to undo.

## 26 December 2026 - The widget gets all three designs, as a layout choice (Szept 1077, 1031)
- What: the owner wants reading options in the widget like the app's own. ROADMAP's widget section now has the three layouts, and how its settings stay few: layout and which articles, on the widget's own setup page (agreed by the owner).
- Not tested: nothing is built; what pictures cost in a widget is still to be measured.
- Undo: revert the commit.

## 26 December 2026 - A short rig plan: is the tablet connected? (Szept 1078)
- What: `docs/ADB_PLAN_tablet-check.md`, read-only apart from waking the tablet, opening Settings and going home. It also checks that the test phone is still the rig's default device.
- Why: the tablet is wanted for the before and after pictures of the 1.1.0 redesign.
- Undo: revert the commit.

## 26 December 2026 - Translating articles: both ways kept in the roadmap (GitHub #42, Szept 1061)
- What: ROADMAP's AI summaries plan now holds both ideas: a source set once to translate, and Translate and Summarise buttons in the reader. The #42 reporter asked for the first; the owner wants both kept.
- Not decided: the version, and the order (buttons first is a suggestion).
- Nothing built. Undo: revert the commit.

## 26 December 2026 - The next preview prepared, and AI features put off (Szept 1075, 1061)
- Test plan: docs/ADB_PLAN_next.md, with steps for 1071 to 1073, ready for the build's hash and card. Checked with plancheck.py only, not run.
- Decision (owner): the next build is the last with new things for 1.0.9. AI in the reader, translating (GitHub #42) and summarising, comes after the 1.1.0 redesign if at all: first point to the browser's own translation, then a "Send text to..." option, then the reader's own key. Order and reasons are on 1061.
- The test phone's last two jobs on 247a8ce moved an hour forward, to 11:45 and 13:20: its idle night ends at 11:35.

## 26 December 2026 - Hide tidies the feed when the reader leaves (GitHub #41, Szept 1073)
- Why: the reader who reported #41 likes Hide because the feed starts with unread articles when they come back, and since 1060 the read ones waited for the next refresh. The owner wants one behaviour for everyone, without another setting.
- What: the page never moves while it is read, and is tidied while it isn't. Read articles go when the reader leaves Whisper, closes the launcher page, or pulls down to refresh. Coming back from an article, a link or a share finds the page as it was; after more than an hour that counts as leaving too. A scheduled sync no longer takes them, as the feed may be on the screen.
- The place: the page stands on the article that was at its top or, if that one was read, on the first unread one after it. With a whole screen read, the list by itself landed as many articles too far down as had gone above. The same after Android closes Whisper in the background, which was so before this too: it saved only a number, and the articles are saved now as well.
- Known: with Home pressed in an article opened from the launcher page, the read ones go when that page is opened again. If Whisper itself is opened first, they are still there, grey, until it is left.
- How: TripOut tells a trip from leaving; ArticleRepository.letReadGo; KeepPlaceAsReadGo.
- Tests: two in ReadInPlaceTest and one changed, two in LauncherPageTest, three in FeedListsTest, one in FeedPlaceTest. The last four fail without the place-keeping, by 36 articles.
- Not tested: on a phone. In the next preview.
- Undo: revert the commit; the read ones then go at the next refresh again.

## 26 December 2026 - Two small faults from the test phone (Szept 1071, 1072)
- Same time, other place (1071): with Hide, an article read is fetched apart from the rest and put in by its time. Of several with one time, as sources that stamp a whole batch have, it went above the others. Articles of one moment now go by when they were stored, as the feed's own query has them. A read copy of the same link still goes first, as it has to count for the others.
- Letters in the wrong order (1072): typed on a keyboard with keys in the launcher page's search, "harry" became "arryh". The field got its text back from the view model a moment late, and was drawn with the old text in between, which put the cursor back. The page keeps what is typed at once now. The app's own page never had this.
- Tests: three in ReadInPlaceTest, one in LauncherPageTest. One of each fails without the fix, with the same "arryh" the test phone showed; the other two guard what already worked.
- Not tested: on a phone. Not in 247a8ce, which stays as it is; in the next preview.
- Undo: revert the commit.

## 25 December 2026 - Preview 247a8ce, the 1.0.9 candidate (Szept 1054, card 1064)
- What: main with everything since aa7cf7e: 1038, 1047, 1048, 1051, 1052, 1055, 1057 to 1060 and 1063.
- Tests: all 2,101, the picture tests and lint pass on this commit; signed with the release key.
- Test round: docs/ADB_PLAN_247a8ce.md, five jobs, the active ones first and the idle night after them. New: Block C, and Block Q for sources that stopped working, which moves the phone's clock.
- Not tested: on a phone.
- Undo: install aa7cf7e over it; the database is the same.

## 25 December 2026 - A source with another address on the server stays one source (Szept 1063)
- Why: on the test phone, a restore after a wipe and then signing in left Huffington Post there twice, on the phone and on the server. The server keeps it under an address of another site.
- Cause, shown by tests that fail without the fix: which addresses belong together is remembered from earlier syncs, and that memory wasn't in the backup. A plain sign-out and sign-in lost it too. The title alone doesn't pair two sites (997), and that stays so.
- What: the pairs go into the settings file of the backup ("sameFeeds") and into Google's backup, and come back with the sources, before the restore's own sync. They stay through a sign-out, and through a server that doesn't have the feed. What the phone knows comes before what a backup says.
- Found on the way: a source with another address on the server, deleted on the phone, wasn't deleted on the server, and the next sync brought it back under the server's address. It is taken off the server now, as any other.
- Not covered: a backup written before this build has no pairs, so restoring one can still give a second copy; back up again after updating. A pair made wrongly by title before 997 is no longer forgotten by signing out.
- Tests: SameFeedRememberedTest (7); AccountRecoveryTest's check of the kept pairs follows the new line. The full run is under the preview built from this commit.
- Not tested: on a phone.
- Undo: revert the commit.

## 25 December 2026 - Hidden read articles keep their place until the next refresh (GitHub #41, Szept 1060)
- Why: with "Articles you have read" on Hide, each article went the moment it was read and the cards below moved up. A reader reported it as disorienting; the owner had noticed it too and wants it in 1.0.9.
- What: an article read on this phone stays where it is, its headline grey, and goes when the feed is refreshed. A refresh is any sync of the whole feed, pulled or scheduled; one of a single source isn't. The feed and the launcher page share it.
- Gone at once, as before: what "Mark as read" clears, what was read before Hide is chosen, and one put away. Opening an article from Read later that was read earlier doesn't bring it back to the feed. Restarting Whisper is a fresh feed too.
- How: ArticleRepository.readHere holds the ids, in memory. The feed's queries still leave out read articles before the window is cut; these few are added to it.
- Tests: ReadInPlaceTest, ReadGreyTest; three FeedHoldsTest tests now refresh before they expect an article gone. All 2,094 tests, the picture tests and lint pass.
- Not tested: on a phone, in any layout. Not in aa7cf7e.
- Undo: revert the commit.

## 25 December 2026 - Six small faults before the next preview (Szept 1038, 1047, 1048, 1057-1059)
- Why: the owner wants every known bug fixed before one last build. Jobs 1 to 4 on aa7cf7e passed but for two steps, R11 and R13 (1057, 1058); the others were noted earlier or on the way. No build yet: job 5 runs tonight.
- Photo credit (1057): the sync server puts a picture under the article with its credit. When that picture is the one above the headline, its whole figure went. The credit and its link stay now, at the foot of the text; the description goes, unless the article has no other words. A site's own caption still goes with its picture, as decided on 18 October.
- "Share this" (1058): FreshRSS moves a page's class names to data-sanitized-class, where the rule for share buttons didn't look. It does now, for ids too, and the reader's rule for captions as well. Summaries already stored keep the words until the article is fetched anew.
- Keyboard (1047): the search field took the keyboard each time it was drawn, so also on the way back from a source. Once for each search now, in the app and on the launcher page.
- Chips (1059): the row brought a chosen category into sight, but not All. It does when All has just been chosen; with All on, the row stays where the reader scrolls it.
- Second "Sync now" (1048): a full sync that is running is left to finish, for a pull and for "Sync now". Started again as before: one only waiting (for Wi-Fi, say), after signing in, after a change of sources, and "Sync now" during a pull, as it also asks again for what the server refused. A sync that hangs ends itself after eight minutes awake; until then a second tap no longer restarts it.
- Launcher page (1038): takes its updates in on the main thread, the one that draws. A precaution, no fault was seen.
- Tests: new ones for all but 1038, each failing without its fix; the launcher page's own tests cover that one. All 2,087 tests, the picture tests and lint pass.
- Not tested: on a phone. Not in aa7cf7e.
- Left as they are: 1044 (up to the launcher), 1039 (full articles at night wait until the phone wakes; by design, a fix costs battery), 1035 (the filter sheet, with the 1.1.0 redesign), 977 (the test phone's slow network, not the app).
- Undo: revert the commit.

## 25 December 2026 - Data sources says how many there are (Szept 1055)
- Why: comparing two phones needed the number of sources, and the page didn't give it. It took selecting them all, an export or a diagnostics report.
- What: "128 sources" under the title. All of them, switched off ones too, also while the list is searched, filtered or being selected from. The words were there already, from the category page, in every language.
- Tests: SourcePagesTest; all 2,080 tests, the picture tests and lint pass. Not seen on a phone yet; not in aa7cf7e.
- Undo: revert the commit.

## 25 December 2026 - A dead source is reported with a sync server too (Szept 1051, 1052)
- Why: the Play version told the owner that five sources had stopped working, and the preview, signed in to a sync server, said that all was well. Since articles come from the server (837), every source it carries counted as fetched after each read, whether or not it had sent anything: failures went back to 0 and the phone never asked the site. A server doesn't say that a feed fails, it only goes quiet. Seen first in a test: 0 failures after three syncs with a site answering 403.
- What: only sources that something came from count as fetched. For the others, the server is asked once when it took in the last 200 articles (a light list of ids), which gives the source's rhythm. One that is quiet for half as long again as its longest usual silence (at least a day, at most 60 days, 14 days when there is too little to go by) is late, and the phone asks its site: once a day while it answers, every six hours while it fails, ten sources a sync at most. Three failures and it is listed, as without an account.
- Why not simply ask every quiet source: one that only the server can read (a login kept there, a scraped page) fails here, and would be listed for a quiet weekend. Such a source can still be listed when it is quiet for much longer than usual. Sources at a home address are never asked.
- Also: "feeds fetched here" in the history and on the account page appears only when the phone fetched some. When the server's articles came before it failed, that is said instead (one new sentence, ten languages).
- Tests: QuietFeedsTest runs real syncs against a stand-in server and sites. All 2,079 tests, the picture tests and lint pass.
- Not tested: against a real FreshRSS, or on a phone. Reading the time from FreshRSS's ids is the part to look at there; if it fails, the times come from the articles, which costs more data.
- Not in aa7cf7e, whose round goes on. The next preview has it.
- Undo: revert the commit. Nothing in the database changes.

## 25 December 2026 - aa7cf7e: the owner's steps and the test phone's first job pass (Szept 1043)
- The owner's T1 and T4 pass; T2 and T3 passed on the test phone, as asked. Its first job (1020) passed the install, all of Block C (1040, 1041 and 1042 are closed with it) and Block A; A4 can't be tested there, as no source is failing. No crash.
- Noted, not a fault: a second "Sync now" stops the running sync and starts again, as it always has (filed for later).
- Running: the eight hours on battery, until 18:30. Then four more jobs, the last early on 26 December.
- Decided: the MobSF scan runs on the final 1.0.9 file, before it is published (1049).

## 25 December 2026 - Commits are no longer signed (Szept 907)
- Why: commits carry the owner's GitHub noreply identity since 14 December, but cloud sessions signed them with a key of their own. The two don't match, so GitHub showed "Unverified".
- What: signing is off for this repo, for commits and tags, and CLAUDE.md tells later sessions to do the same. New commits show no label; older ones keep theirs. The app's own signature is another key and doesn't change.
- Undo: take the sentence out of CLAUDE.md and run `git config --unset` on both settings.

## 25 December 2026 - New preview: aa7cf7e, the 1.0.9 candidate (Szept 1043)
- Why: the test phone's first two jobs on 4ba8c4b found faults (1006, 1040-1042). The owner wants them all in 1.0.9.
- What: aa7cf7e, main with all of them fixed, and the message on the backup switches. 2,069 tests, the picture tests and lint pass. Plan: docs/ADB_PLAN_aa7cf7e.md, in five jobs; the new steps are Block C, and the idle night starts right after the install instead of in the evening.
- The round starts again. The third job on 4ba8c4b (the launcher page, search, Back and places) passed. Its two notes don't stop this build: after a force-stop the launcher shows Whisper's page again only once it resumes (1044), and Back from a source inside a search took one press more than expected. The plan's P3, P6, P8, P9 and F5 are worded to match.
- The app is attached to card 1043.
- Undo: install 4ba8c4b over it, same database.

## 25 December 2026 - Turning on a backup switch says what leaves the phone (Szept 1040)
- Why: the owner wants it said plainly, at the moment of turning it on, that this copy leaves the phone. The card that says so is at the top of the page, out of sight from the two switches at its end.
- What: turning on "Include in Google cloud backup" or "Include in phone-to-phone transfer" shows a message with the card's own words, so in all ten languages. It goes when the switch goes off again. Tidying the page's texts is for 1.1.0, with the redesign.
- Tested: one new test with taps on both switches. In the next preview.
- Undo: revert the commit.

## 25 December 2026 - The test phone's second job on 4ba8c4b: pictures that belong where they stand, and read articles after "Clear articles" (Szept 1006, 1042)
- Why: the sync server's block passed. In the reader with its own test feed, a picture in a table was missing from its cell and a figure from the article, caption and all, because the card had the same picture. And articles read on the phone were gone from the feed and search after "Clear articles" and a sync.
- Pictures: the reader draws the card's picture on top and takes its copies out of the article. That is right for a photograph near the top, wrong for a picture in a table and for a diagram the text explains further down. Now a picture beside other cells of a table stays, and so does one with a caption after about a screen of text. The same small picture in every row of a table, a tick for instance, is no longer cut to the first. In 1.0.8 too.
- Checked on the 3,538 stored real articles, before and after: 29 differ, each has one or more pictures or its caption back, none lost anything.
- Read articles: what the server says is read before this phone showed it is hidden (GitHub #33). After clearing, what had been read here looked the same. The ids of articles read here are now noted when they are thrown away and used once when they come back. Same for a source switched off for a day, and one removed and brought back. What a filter on the server marked read stays hidden. Only in previews: the hiding is new in 1.0.9.
- The test feed's third article has a card picture of its own and longer paragraphs now, as a real one has.
- Not on a phone yet: in the next preview.
- Undo: revert the commit.

## 25 December 2026 - The first round on 4ba8c4b: what was open before showed in the next one (Szept 1040, 1041)
- Why: the test phone's first job on 4ba8c4b passed, but noted that Edit source, left without saving, opened again with what had been typed. Tests written for it showed worse: the next source opened got the name, address or category typed for the one before, also after a normal Save, and its own Save would have stored it. In the reader, an article opened as far down as the one before it had been read.
- Cause: the scaffold with the list and the detail pane keeps one saved state for the pane, whatever is in it. Edit source keeps its form through a turn of the phone since 1005, and the reader finds its place again since 999, both of 24 December. Before that there was nothing to hand on, so 1.0.8 and older are not affected.
- What: ui/components/DetailVisit.kt. What the pane keeps belongs to the id that is open, and goes when that closes or another one opens; both pages use it. Turning or unfolding the phone still keeps everything. The three new tests failed before.
- Also: Backup and Restore said "Everything here is off. Nothing is leaving this phone." with Android's own backup switched on, because only the folder was looked at (1040). It names everything that is on now, in all ten languages, and "it is on this phone, so nothing leaves it" only shows when nothing else is on. Not in 1.0.8 either: there the two switches did nothing.
- The two switches were on on the test phone, and nobody knows since when. They are off by default. Checked: only a tap on them, or restoring settings in which they were on, turns them on.
- 4ba8c4b is not the release any more: a new preview follows once the test phone has done today's jobs, so that anything else they find goes in with it. That restarts the round.
- Undo: revert the commit.

## 25 December 2026 - A page test that failed once: the test tool, not the app
- Why: with the 1.0.9 release prepared, 1 of 2,060 tests failed: a tap on an empty category in Read later, and the old list still there eight seconds later. It passed in the runs before. The owner wants every bug fixed first, so it had to be known whether a reader can meet this.
- Cause: the test tool handed the page its updates on a background thread. One that arrived while the list was being laid out was never drawn. It showed 1 time in 300, with a release build running beside it; the app's own state was right each time. Measured: the app without the tool gets every update on the main thread, the one that draws, so it cannot happen there.
- What: the page tests use version 2 of the tool, which does as the app does. A test's reading time is written before its database closes; it came up to five seconds later and failed the next test. Tests only: preview 4ba8c4b and its round are not affected.
- The launcher's page does take its updates in on a background thread, but reads them while composing, which Compose guards. 90 runs under the same load: no failure. Moving them to the main thread is noted in Szept for after 1.0.9.
- Prepared, not published: the 1.0.9 release commit, for when the round is clean.
- Undo: revert the commit.

## 24 December 2026 - The release checks for 1.0.9, ahead of time (Szept 1037)
- Why: the owner asked whether 1.0.9 is almost ready. Whatever the release needs should show now, not on the day: the build under test is frozen, and a change to the code would mean another round.
- What: a trial of the release files on be2e66e2 (the code of 4ba8c4b). Play's bundle and the APK build and carry our certificate; the APK also builds without our key, as F-Droid does it. Since 1.0.8 no new permission and nothing new open to other apps; no Google services, trackers or other libraries F-Droid refuses, and no binaries in the repo besides Gradle's wrapper. GitHub's check on be2e66e2 passes.
- Feed library: 3 of 910 feeds are dead, see docs/FEED_LIBRARY.md. Addresses only, so they are swapped in the release commit, without a new test round.
- The release is Szept 1037 now: the owner's decision, what a yes covers, and the draft store notes. There was no item for it.
- The owner's T1 and T2 on 4ba8c4b passed, so the filter sheet is tested on a phone.
- Not tested: F-Droid's own tool (fdroidserver isn't installed here) and the MobSF scan. Both are for release day, as with 1.0.8.
- Undo: nothing to undo; the trial files are only in this session's scratch folder.

## 24 December 2026 - Preview 4ba8c4b, the 1.0.9 candidate (Szept 1036)
- What: 5f8bf22 and the entry below. 2,060 tests, picture tests and lint pass; signed with the release key. It replaces 5f8bf22 within the hour; the owner's four quick steps passed on that one, so the chips in Read later are tested on a phone. It never went on the test phone.
- Plan: docs/ADB_PLAN_4ba8c4b.md, the same jobs (1017-1022, from 25 December 05:30), with the filter sheet in F9.
- Not tested: the filter sheet on a phone.
- Undo: 5f8bf22 installs over it, both have database 35.

## 24 December 2026 - Play Console's three crash reports, all from 1.0.5 (Szept 1034)
- Why: the owner opened Play Console's crash page for the first time. Three reports in 60 days, on two days in November, and none from 1.0.6 or later.
- An EOFException in jsoup: an article whose stored file was cut off. Proven: a file cut short gives the same line. Fixed for 1.0.9 this morning (999); 1.0.8 can still crash this way.
- "Input dispatching timed out", waiting for the garbage collector: memory was full. Most likely the feed's old view models, each loading 500 articles again at every change, gone since 1.0.8 (671). Not proven, the page shows only the first line.
- OutOfMemoryError in the filter sheet: most likely the same, but the sheet added to it. Each chip kept the whole list of what is off as a text of its own, to tell when it changed: two taps took 17 MB with 400 sources off and 5 MB with none, one tap with 1,500 off took 70 MB.
- What: all chips look what is off up in one set; one tap with 1,500 off takes 5 MB. Found with it: a chip didn't look at whose it was, so a source that came in while the sheet was open showed its neighbour's tick, and when that was off, a tap on it did nothing.
- Left as it is: the sheet still draws every source's chip at once, also those below the screen. That is fine with a hundred sources and slow with a thousand; it belongs to the redesign of the sheet (1.1.0).
- Tested: FilterSheetTest (new, 3 tests; the tick and the cost failed before).
- Not tested: on a phone.
- Undo: revert the commit.

## 24 December 2026 - Preview 5f8bf22, the 1.0.9 candidate (Szept 1032)
- What: bd16b5f and the chips below. 2,057 tests, picture tests and lint pass; signed with the release key. The round starts again; bd16b5f passed the owner's four quick steps and never went on the test phone.
- Plan: docs/ADB_PLAN_5f8bf22.md, the same jobs as planned for bd16b5f (1017-1022, from 25 December 05:30), with the chips in F7, F8 and P7.
- Not tested: the chips on a phone.
- Undo: bd16b5f installs over it, both have database 35.

## 24 December 2026 - The category chips work in Read later (Szept 1027)
- Why: 1012 hid them, since a tap on one changed nothing there. The owner missed them on the first test of bd16b5f and chose working ones: a long list of saved articles needs them as much as the feed.
- What: Read later has a chip of its own, in the app and on the launcher's page. It opens on All each time, so a chip left on in the feed never hides something that was saved, and the feed's chip is as it was on the way back. A category starts at its top, and stays on while a source is opened from it. A search looks in the category first, then offers all that is saved, then everything. "Show all" on an empty category ends that chip only. Above one source's articles there are still no chips.
- Found with it: two quick Backs on the launcher's page closed one thing instead of two. The second one looked at the page's own copy of the opened source, which follows a moment later; it asks the view model now.
- Tested: page tests of all this for the app and the launcher's page; each taps a chip in Read later, or presses Back twice, and could not pass before.
- Not tested: on a phone.
- Undo: revert the commit; the chips are then hidden in Read later again.

## 24 December 2026 - Play Store reviews, read for the first time (Szept 1029)
- Why: seven people had rated Whisper since October and four of them wrote something, but the weekly check only looked at GitHub.
- What: the wishes are in ROADMAP under "Asked for by users". Two are done already: Portuguese (1.0.8) and breaking-news notifications (1.0.6). None of them names a fault. The owner answered all four the same evening and turned on Play Console's email for new reviews; the weekly check covers them too from now on (Szept 418).
- Decided with it: the home-screen widget, wished for in two of the four, comes in 1.1.0 with the redesign, once every known bug is fixed (Szept 1030, 1031). AI summaries stay 1.2.0.
- Undo: nothing changed in the app.

## 24 December 2026 - Google Play's memory and code limits: Whisper is inside them (Szept 188)
- Why: the last thing planned for 1.0.9 that was still open. Google's limits count from 15 February 2027.
- What: Google's table read and put beside what was measured. Phones with 4 to 8 GB: 2.0 to 2.25 GB on screen and 1.0 to 1.5 GB in the background; Whisper takes 330 to 341 MB at its highest, during a sync, and 91 to 237 MB at rest. Pictures: 200 MB in the background; Whisper 18 to 48 MB. Code: 25% optimised from 10 MB of code on; Whisper has 8.3 MB, and 90% of its classes are renamed.
- Not tested: Google's own figures from other people's phones, which only Play Console shows (Szept 1024).
- Undo: nothing changed in the app.

## 24 December 2026 - GitHub's check failed again; two page tests were too quick
- Why: 2,048 tests passed here, but on GitHub "an empty page says why" (LauncherPageTest) failed. Preview bd16b5f is not affected: tests are not in the app.
- Cause: since 1012 the chips go in Read later and come back after it. On the launcher's page they come back a frame after the message below them, and push its button down. The test tapped that button in between, and the tap fell beside it. Proven by holding the chips back until the tap: 4 of 40 failed, with the same line and the same screen. No hand is that quick.
- Found with it: run as GitHub does, one test after another, a second one failed the same way: two Backs with nothing between them, the second before the page had heard of the first.
- What: both wait for the page to be at rest. GitHub's log now shows what a failed test saw, not only its line.
- Undo: revert the commit.

## 24 December 2026 - Preview bd16b5f, the 1.0.9 candidate (Szept 1025)
- What: 1a1e807 and the entry below. 2,048 tests, picture tests and lint pass; signed with the release key. The round starts again; 1a1e807 passed the owner's four quick steps and never went on the test phone.
- Plan: docs/ADB_PLAN_bd16b5f.md, the jobs that were planned for 1a1e807 (1017-1022, from 25 December 05:30), with steps for what is new. The test phone's own feed has a tenth article, with a wide table.
- Not tested: the new parts on a phone.
- Undo: 1a1e807 installs over it, both have database 35.

## 24 December 2026 - The sweep's last small faults, before 1.0.9 after all (Szept 1023, 1012, 1011)
- Why: 1a1e807 left out five small faults and some looks. The owner wants all of them in 1.0.9 ("fix all"), so one more test build takes them along, with two jobs planned for after the release.
- Faults: seen counts took in what was read elsewhere; "Pinned" missing in the small rows and the lists; switches and sliders kept the value they were drawn with; an https address stored with ":80" was asked at port 80; "Sync now" kept turning on Wi-Fi without internet, since only the connection was looked at and not whether it reaches the internet.
- Reader: an indent for a list in a list. Table columns by the width of their words, measured; one too wide for the page moves sideways, with a shade at the side where there is more. The limits count letters, not dp, so that they hold in large text. Columns without content go, and a table with at most one filled cell to a row is a frame: its content is drawn as the article.
- Cards: share buttons are known by the names sites give them, by the rule of Firefox's reader view; an article that is named so as a whole keeps its words. The reader itself still shows such words when the feed sends them; full articles lose them already.
- Chips (1012, the owner's choice): hidden in Read later. Hidden above one source's articles too, where a tap did nothing either.
- Unused code deleted (1011).
- Tested: each with a test that failed before, and pictures of the lists and tables. Two older page tests failed once the chips were gone: Robolectric starts as if with a keyboard, where a card then took the focus and the list held on to it. The page tests now run in touch mode, as a phone does.
- Not tested: on a phone.
- Undo: revert the commit for that part; 1023 is two commits.

## 24 December 2026 - GitHub's check failed on one test; the test was wrong
- Why: 2,029 tests passed here, but on GitHub's slower machine "why an article is here counts what was done to it since" failed. Preview 1a1e807 is not affected: tests are not in the app.
- Cause: the test pinned an article and opened its menu again half a second later. The pin makes the card anew, as it loses its swipe, and a menu that is open at that moment closes. On a slow machine the pin came that late. Here it failed 4 times in 20 on a slowed processor.
- What: the test waits until the pin has reached the card.
- Tested: 20 of 20 on a processor slowed more than before, and at full speed.
- Found with it: a pinned article doesn't say "Pinned" on the small rows of Cards. That and four other small faults left from the sweep are Szept 1023, to be decided by the owner.
- Undo: revert the commit.

## 24 December 2026 - Preview 1a1e807, the new 1.0.9 candidate (Szept 1016)
- What: main with every fix from the sweep (992-1010), the three crashing pages (1013) and the card summaries (1015). 2,029 tests, picture tests and lint pass; signed with the release key. It takes the place of 4d1f31f, which will not be released.
- Plan: docs/ADB_PLAN_1a1e807.md, six jobs for the test phone from 25 December, once 4d1f31f's idle night has been read. Android's backup and the start from a wiped app come last, since they change Whisper's data.
- Not tested: any of it on a phone, or against a real sync server.
- Undo: 4d1f31f can't be installed over it (database 35). A backup, a fresh install and a restore.

## 24 December 2026 - A feed for checking the reader on the test phone
- Why: the reader's fixes (1006), articles without a link (1001) and a photo's credit from a real server (1015) can't be checked on whatever the day's news brings.
- What: docs/adb/reader-test.xml, nine articles. ReaderContentTest says what each shows, on its card and in the reader; the test phone's plan has the same.
- Found with it: on a card the words of a table's cells, and of a list of terms, ran into one ("HeadingPictureCell one"), so a blocked word there went unseen too, and a list that starts at 5 counted from 1. In 1.0.8 as well; fixed in HtmlToPlainTextConverter. Articles stored before keep the old summary.
- Tested: ReaderContentTest, which failed before. Not tested: on a phone, and whether a FreshRSS server takes the feed.
- Undo: revert the commit.

## 24 December 2026 - Rig helpers: the launcher page's window (Szept 1014)
- Why: with the page on screen `PanelWindows` counted none, and `LauncherPage` couldn't tell that it was still open (Block P on 4d1f31f).
- Cause: Whisper lays the page into a window that the launcher describes, title included. That title is the overlay service's when the launcher is just starting, and the launcher's own when it was on screen already.
- What: the window is told by its owner, Whisper's uid, and by its type, which no other window of Whisper has.
- Tested: against saved window lists, with a stand-in for adb. Not tested: on the phone; the PowerShell version was not run.
- Undo: revert the commit.

## 24 December 2026 - Link code in a card's summary (Szept 1015)
- Why: the owner's screenshot of a Slate card on 4d1f31f. Its summary ran on into "© Photo illustration by ... <a href=...".
- Cause: FreshRSS puts an article's pictures under its text, each with its credit and description, and HTML in a credit comes written out (its Entry.php was read to be sure). Whisper took all of that for the article's words. Only for articles from the server, so only the previews have it.
- What: the summary, search, the blocked words and the reading time go by the article's own words. In the reader the credit is text, its link a link. A picture's or video's description that stands in for missing words loses its tags, also when the phone reads the feed. The step to database 35 cuts such a credit off the summaries already stored.
- Tested: ServerCreditsTest, a case in ReaderContentTest, each seen to fail without its fix; the Slate article's own page, put through the reader, shows its credit right. Not tested: on a phone.
- Undo: revert the commit.

## 24 December 2026 - The sweep's bugs fixed (Szept 992-1010)
- Why: the owner wants all of them gone before 1.0.9. 4d1f31f is not released; its rig steps run on, and what they find goes in too.
- How: worst first, a commit for each group, and tests that open the real pages, run a real sync against made-up sites and servers, or open the launcher page the way a launcher does. Each fix was switched off once to see its test fail. The full check ran before every push: 1,805 tests before, 2,029 now.
- 992: redirects stay on https.
- 993: the clean-up after a change to the blocked words looked for the letters anywhere in what was stored, and took saved articles. It follows the rule a sync uses.
- 995: a sync wrote back whole rows it had read minutes before, over what the reader had changed since. It writes only the columns that are its own.
- 994: a settings file named sources by this phone's ids, so on another phone favourites and mutes landed on other sources. It names them by address; the ids in an older file are not used.
- 996: "401" anywhere in an error, the server's address included, counted as a refused sign-in and signed the reader out with their unsent changes. Only the server's own answer counts, and then the account is kept and Whisper asks for the sign-in again.
- 997: the ids of a server were taken for those of the next one, which marked other articles read. They are forgotten when the account changes, and articles are matched anew by address.
- 998: a source with articles from the server got no logo, was never tidied, and stayed empty once cleared. The owner's report of 24 December showed the second: 1,066 articles older than the week kept. One saved article without a link stopped every sync with the server.
- 999: a cut-off article file, a table cell with colspan 0 and a forecast without a temperature closed the app.
- 1000: a mistyped address closed Edit source or a whole OPML import; ports, a password in an address and feed:https:// were read wrongly, and some Atom articles opened the entry's own file.
- 1001: read articles took up places among the 500 newest, so unread ones below never showed; pinned ones dropped out; articles without a link were taken for one another. **Database 35**, for articles that have neither link nor id.
- 1002, 1005: a place of its own for the feed, Read later, a search and one source; Back closes the last thing opened; the right reason on an empty page; Edit source keeps what was typed when the phone turns. Whether the category chips should also filter Read later is the owner's choice (1012).
- 1003: the first sync asked for by the welcome screens was dropped as they closed; a backup or restore stopped when its page was left, and could say it was done when it was not.
- 1004: neither switch for Android's own backup did anything. Android starts the backup in a restricted process without the app's parts, so it reads its files itself.
- 1006: lists in lists, pictures in tables, headings and captions, more video players, old character sets. The 3,534 real articles in the test set were drawn before and after: none lost text.
- 1007: the weather belongs to the town that is set, is asked for again when it fails, and at each look at the feed.
- 1008: one Home press closes the launcher page after an article (the test phone found it on Lawnchair, 990); the page opens to its full width; the launcher's states are read as Lawnchair's source sends them.
- 1009: letters instead of four pictures from GitHub on About; PRIVACY.md lists every request and permission.
- 1010: "You're offline" instead of a spinner; the article being read stays; a PDF is not taken for an article; no full articles for sources switched off; alerts by the reader's day; a slow feed no longer holds a sync; lint now refuses texts read past the phone's language, and every language must have every sentence. slf4j-android is gone: nothing used it.
- Not tested: any of it on a phone, or against a real server. That is the next preview.
- Undo: revert the commit that names the item. From 1001 on an older build can't open the database: going back means a backup, a fresh install and a restore.

## 24 December 2026 - Three pages closed the app in 4d1f31f (Szept 1013)
- Why: the owner's four crash records: "Feeds that stopped working" and "Feeds still on http" closed the app. "Import bookmarks" did too.
- Cause: the fix for GitHub #40 gave `FeedParser` a constructor value with a default. The app's parts are put together by Koin's `singleOf`, which looks up every constructor parameter and ignores defaults. No release has it, only that preview.
- What: the part is made without it (`single { FeedParser() }`), and `EveryPageOpensTest` builds every part and opens every page of the app.
- Tested: that test fails without the fix; full check. Not tested: on a phone.
- Undo: revert a37eee45.

## 24 December 2026 - Full bug sweep of the app (Szept 991)
- What: the whole app read area by area (sync and server account, parsing and reader, launcher page, screens, backup), plus the existing tests, lint, every library in the release against the OSV database, the translations, and what README and PRIVACY.md claim. Suspects were tested in a scratch copy. Nothing in the app changed; 4d1f31f stays as it was sent.
- Found: 45 bugs proven by a test, about two dozen more by reading. Nearly all are in 1.0.8 too. Grouped in Szept 992-1010, each with its cause, evidence and fix. Whether they go into 1.0.9 is the owner's decision (991).
- Clean: the 285 libraries (no known vulnerabilities), the translations (one sentence missing), database upgrades, sign-in data, tracked files.
- Not covered: anything that needs a real screen (looks, speed, battery).
- Rig job 1 on 4d1f31f passed (install, adding a feed, search, saving). Saving a server read took 3.4 s for each 100 new articles, against 53 s on 4a284ce (978); search on All 0.45 to 1.65 s, against 4 to 4.5 s (786).
- Undo: none needed.

## 24 December 2026 - Preview 4d1f31f, the 1.0.9 candidate (Szept 984)
- 4a284ce's round ended: rig steps that could run pass, the owner found no issue. Built 4d1f31f from main with every fix since. 1,805 tests, picture tests and lint pass. Rig plan docs/ADB_PLAN_4d1f31f.md.
- Undo: install 4a284ce over it.

## 24 December 2026 - Endless spinner, Account figures, slow saving (GitHub #40, Szept 981, 973, 978)
- 981 (GitHub #40), found by reading the code, not reproduced with the reporter's feed: "searching" was saved with the screen but the search was not, so a screen Android rebuilt spun for ever; a feed already found waited for its site's home page, fetched for an icon not shown there; and up to sixteen guessed addresses had three minutes each. Now an interrupted search starts again, the icon is left out, each address has 30 s and none is tried after a minute.
- 973: the Account page read its figures once, when first made. It reads them on each visit and after each sync.
- 978: every feed in every fifty articles cost up to three commits and a look through that feed's old articles. New articles now go in with the server's id, the clean-up runs once for all feeds, and a step with nothing to write writes nothing. The history says how much of "saving" was clean-up.
- 978, the likelier cause, found after the rig's night: 05:00 saved 448 items in 70 s, 09:01 saved 707 in 17 s, so the number of writes didn't explain it. unmappedAt, asked for each feed of each fifty articles, used the index on remoteId and read every article without a server id. Now it goes by address, as do guidsByLink and (by id) guidsByRemoteId. In a 22,000-article test database on a computer the old lookup took 2 ms from memory; a phone reading from storage takes far longer, which would fit the swings. Not timed on a phone yet.
- 978 again, from the owner's report of 24 December (21,107 articles, only about 1,300 unmatched, saving 168 s for 907 new): the lookup can't be the whole cause there. Each feed of each fifty articles had its own commits, hundreds a read. Now a part of fifty is prepared feed by feed and written in one commit, and the history splits "saving" into looking up, database, files and deleting old ones, so the next report shows where the time goes if it is still slow.
- 4a284ce on the owner's phone, same report: a read that stopped at three minutes on mobile data went on and finished at the next sync, twice (966); one panel window (967); no crash.
- Tested: new AddByAddressTest and ServerSavingTest, full suite, picture tests, lint. Not tested: on a phone.
- Undo: revert the commit of the one in question.

## 23 December 2026 - Launcher page's header under the clock (Szept 974)
- Why: the owner's Xperia on 1.0.8 from Google Play, Lawnchair 16 Beta 1: the header drawn with no room for the status bar.
- Cause: once the panel's window had reported a top inset, a later 0 was believed. Why the window reports 0 there is not known; the screenshot's measurements fit a top of exactly 0.
- What: a top of 0 falls back to the phone's own status bar height, and a hidden bar's place still counts. The bottom edge is unchanged: a gesture bar can really be 0.
- Tested: new PanelTopInsetTest, full suite, picture tests, lint. Not tested: on the Xperia or any phone.
- Undo: revert the commit.

## 23 December 2026 - Known bugs before 1.0.9 (Szept 786, 851, 956, 957, 972)
- Why: the owner wants every known bug fixed before the release. 4a284ce stays frozen for its tests; these go into the build after it.
- 957: the feed asked for beneath a panel article reused the open app with whatever screen was up. It now closes every screen above the feed first. Only for articles opened in a tab or browser; for the in-app reader, Navigation should restart the app with the feed beneath, which the rig is to confirm.
- 972: calls 5, 6, 10 and 16 follow ILauncherOverlay.aidl. New in effect is only 6, "close the page". 16 (the launcher's state) keeps doing what it did while mistaken for a close, and is now named for it: the page closes when the launcher comes or goes.
- 956: the three failed runs of 22 December each began just after the phone changed networks. A run no site answered is tried again after a minute or so, at most twice. That the network was not ready yet is an inference from those times, not proven; the retry helps whatever the cause.
- 786: a search loaded every stored article and matched in Kotlin. The database now picks the candidates, with GLOB patterns that hold every form of each letter, since SQLite's LIKE ignores case for A to Z only. The ranking is unchanged and has the last word. It looks for the first three letters only, so typing on narrows what is loaded without asking again; one or two letters still load everything. Measured on 21,700 made-up articles on a computer, whole search: 0.11 s for a rare word, 0.2 s for one with 3,000 candidates, 0.6 s when every article is one; before, 0.75 s for any. The ids are asked for first and the rows after, 250 at a time: Android runs a query again from its start for every window of a long result, which made the first version no faster for common words. Not measured on a phone.
- 851: more than three cards of one source left over at the end are spread evenly over the cards they were held back past.
- 941 (one 12-32 s stall, first search after full text): not reproduced and not fixed as such. That search no longer loads 20,000 rows, which may have been part of it; the rig looks again.
- Tested: full suite 1,787 (1 skipped), picture tests and lint pass. New tests: the call numbers, Back to the feed, the retry, a long held-back run, and that the database never leaves out what the ranking would show, letter by letter for Latin, Greek and Cyrillic. Not tested: any of it on a phone.
- Undo: revert the commit of the one in question; 786 and 851 share one.

## 23 December 2026 - Preview 4a284ce built (Szept 968)
- What: the seventh 1.0.9 preview: 966, 967 and 962 (entry below). Card 968, plan docs/ADB_PLAN_4a284ce.md. Replaces 202252a; the round restarts.
- Tested: full suite 1,771, picture tests and lint pass; signed with the release key; plancheck 0 problems. Not tested: either fix on a phone, and the new rig helpers (MeteredOn/Off, NetSlow/NetNormal, PanelWindows).
- Same evening: owner T1-T3 pass on the Pixel 10 (About; the panel opens and scrolls before and after an article, on Lawnchair 16 Beta 1; the Backup line). T4 and T5 open; whether 966 and 967 are cured waits for T5 and the rig.
- Privacy check, asked for by the owner: nothing under archive/ is or was ever in the repo (2,179 commits, all branches and tags). Not checked: every old picture, and images attached to GitHub issues.
- Undo: install 202252a over it; revert 4a284ce.

## 23 December 2026 - 1.0.9 held: slow server reads on mobile data, panel windows piling up (Szept 966, 967)
- Why: the owner's report from 202252a (Pixel 10 Pro, Lawnchair 16 Beta 1) showed reads from the server of 120-200 s on mobile data, three of four ending "rest next time" (one with 0 new), against 4-60 s on Wi-Fi; and nine launcher-panel windows in Whisper's process where one belongs. The owner says reception can be poor. Both fixed before the release candidate; the round restarts.
- 966: the read noted how far it got only after a whole page of 200, so one cut off partway began that page again, run after run. Now it stores in parts of 50 and notes each; a read cut off by the clock, a lost connection or Android goes on from there, without the hour of overlap. Pages of 50 on metered networks (200 on Wi-Fi), a dropped page is asked once more, and every run finishes at least one part. The place never moves back (FreshRSS also sends older items first). Sync history now splits the time: items, pages, size, "downloading", "slowest page", "saving". Which of the two was slow is **not established**; the next report says.
- 967: OverlayControllerBinder.destroy() sent message 11, which nothing handles, so a connection that ended left its window and Compose feed; it now sends 2, which closes them. Second guard: a launcher's new panel first closes any it left open, so there is never more than one. Closing twice does nothing. Which route left the nine on the Pixel is **not established**: Lawnchair keeps a second connection while it is stopped, so stopping alone isn't it. Warnings tagged LauncherPanel will say in the next report. The launcher window's own detach (code 5) still closes nothing, as before: a new launcher window can attach before the old one says it is gone.
- 962: the Backup line in Settings now says "apart from a sync account", ten languages.
- Rig helpers: MeteredOn/Off, NetSlow/NetNormal, PanelWindows.
- Tests: OnePanelTest (5; 4 fail on the old code), ServerReadResumeTest (6).

## 23 December 2026 - Preview 202252a built; rig night on battery (Szept 958)
- What: the sixth 1.0.9 preview, from main at 202252a: the Account and backup wording (953) and plain hyphens, both on main since f85d4c7. No logic changed. Card 958, APK attached (file 152), plan docs/ADB_PLAN_202252a.md.
- New rig helpers `OnBattery` / `OnCharger` (docs/adb/toolbox.sh, runbook in docs/ADB_TESTING.md): `dumpsys battery unplug` without `force-idle`, so the night run sees deep Doze as a phone on a table does while staying on USB. Asked for by the owner: every idle night so far was on the charger and never left ACTIVE.
- Tested: full suite 1,760, picture tests and lint pass; signed with the release key; plancheck 0 problems; toolbox `bash -n`. Not tested: the new helpers on the phone (rig job 2 is their first use).

## 23 December 2026 - f85d4c7 round passes (Szept 947, 946)
- Owner T1-T3 on the Pixel 10 pass; rig R1 (install, A, S1-S5), R2 (arm the night) and R3 (Block M, M1-M6) pass.
- M2, the point of the build: the charger night's background syncs (01:51, 04:00, 06:03) took 75 / 12 / 12 s, from server 70 / 7.1 / 7.1 s, with 316 / 123 / 149 new and no "rest next time". On 8a724bd's night they took 270 / 310 / 248 s from the server for 0 new. Szept 946 closed.
- Not tested: deep Doze (the phone stayed ACTIVE on the charger). The rig's one-line message to this session failed ("no agent named ... is reachable"); the result was read from the cards instead.
- Next: the next build carries the Account wording (Szept 953) and the long-dash change, both on main since f85d4c7.

## 22 December 2026 - No more long dashes (owner)
- What: the owner noticed the Account page's long dash and asked for a plain hyphen everywhere we wrote text. Replaced about 1,585 in 185 files: English app strings, the "no value" placeholder in every language, the diagnostics header, all Markdown documents, and code and script comments. Changelog headings are now "1.0.8 - date"; the two tests that read them follow.
- Kept: Russian, Ukrainian, Polish and German strings (the dash is grammar there; German uses the en dash), publishers' titles in the feed library, the code that splits headlines on a long dash, and en-dash ranges (A–Z).
- GitHub: the repo description and releases 1.0.1-1.0.8 had none; the v1.0.0 notes have 3, and this session may not edit releases, so that is for the owner (Szept 955). Old commit messages have none.
- Tested: full suite 1,760, picture tests and lint pass. In the next build.

## 22 December 2026 - Account and backup wording brought up to date (Szept 953)
- What: the owner spotted the Account page footer still saying articles are fetched from the feeds themselves, which 837 changed. All strings about the server, syncing and fetching were checked against 1.0.9. Three changed, in English and all nine languages: the footer now only names the services; the paragraph under it says the "feeds the server can fetch but this phone can't" behaviour is with "Articles from your sync server" off; and the backup screen no longer says it is the only part of the app that can send data anywhere (a sync account does too). The rest still holds (the phone-only list is feeds not on the server, still fetched here).
- Not touched: older title-case labels (Sync Frequency, Sync Range, Sync on Wifi Only), only style.
- Tested: full suite 1,760, picture tests and lint pass (translation coverage and format tests included). Not on a device yet: the next build, after the f85d4c7 round.
- Undo: revert the commit.

## 22 December 2026 - Background syncs no longer re-read old server articles; preview f85d4c7 (Szept 946, 947)
- What: on 8a724bd's charger night the three background syncs spent 248-310 s reading articles from the sync server, each "0 new … rest next time" (6513aec's nights: 11-70 s). The rig measured, read-only: FreshRSS answers a 200-item page in 0.24-0.38 s, but asked oldest first (r=o) it also returns items taken in before `ot` (72 of 200, back eleven days); newest first it returns none. Whisper then stored each of those again (row update, one or two text files, the feed's clean-up), which in the background without a foreground service took minutes a page, and the 2-minute limit was only checked between pages.
- Fix (f85d4c7): readFromServer leaves out items taken in before the read's start (`takenInSince`); storeServerArticles leaves an article alone when it is stored exactly as the server has it and its text file exists (`unchangedHere`); the time limit is checked after each feed, and a page stopped partway is read again next time rather than skipped (the cursor moves only after a whole page).
- Not explained: why 6513aec's nights were short; fewer old items in the window then fits, not proven.
- Tested: ServerReadQuietTest (6: items before the start left out and order kept; a crawl time that isn't a number kept; an unchanged article merges back identical and is left alone; a changed headline or text stored again; a missing text file written again; a new article always stored), ServerDoublesTest still passes. preview.sh: 1,760 tests, pictures and lint pass; release key.
- Not tested on a device: the rig's S1-S4 with timed pulls and a night run (docs/ADB_PLAN_f85d4c7.md, card 947). M2 is the real test.
- Undo: revert f85d4c7; install fbd2d02 over it.

## 22 December 2026 - Preview fbd2d02 built (Szept 942, from 939)
- What: the fourth 1.0.9 preview, from main at fbd2d02, replacing 8a724bd mid-round (owner: build once search was re-timed; finish 8a724bd's idle-run reading first). One app change since 8a724bd: The Register's picture width and picture identity (a4b03ac, Szept 934, 935). scripts/preview.sh: 1,754 tests, pictures and lint pass; release key. Card 942 (owner T1-T5, rig R1), plan docs/ADB_PLAN_fbd2d02.md (Block A only, about 40 min); 8a724bd's S1-S4, T and N/M carry over, as no code they test changed. S5/S6 with the owner move to this build (940).
- Rig T4 on 8a724bd (Szept 937, 926): search on a quiet phone is back near 6513aec, so A7's slowdown was measured during full text; an unprofiled switch-off pull took 67 s, so Block P's 6-8 minutes were the profiler. A one-off 12-32 s phone stall on the first search after full text is to watch (941).
- Found: the first APK came out "fbd2d02-dirty" because the new plan file was untracked: preview.sh only checked app/ for changes, while the build stamps "-dirty" for any change in the tree. It now checks the whole tree. The APK was rebuilt with the file moved aside (same commit, tests already passed).
- Undo: install 8a724bd over it (adb install -r -d); cancel the rig job in Szept.
- Results the same day: owner T1-T4 pass on the Pixel 10 (T2: Register cards sharp). Rig job 943 (Block A) PASS: the same Register card blocky on 8a724bd and sharp on fbd2d02, also after scrolling away and back; stored addresses unchanged; 106 pictures requested, none failed. 934 closed. T5 (S5/S6, 940) PASS, run by the home-server session with the owner's OK: "partial (server not reached …, feeds fetched here …)" with the test server stopped; the password field empty after sign-out and Change. The Account page's "still fetched on this phone" line shows after Sync now on that page (its own state), not after a feed pull; the history row covers the pull.
- 8a724bd's idle-run reading (933, carried over): full text now runs after background syncs (910, M4 PASS), no crash; but the three night syncs took 284-399 s, nearly all "from server" with 0 new and "rest next time" each time, against 11-70 s on 6513aec (M2 FAIL, Szept 946). The same pulls in the foreground took 5-33 s.
- A reader question on The Register's partner pages (picture only in their sponsored teaser at the page's bottom): the owner chose to leave it as the site shows it (945, closed).
- Plan wording for next time: the database column is pubDateV2, not pubDate; Sign out goes straight to step 1, so "Change" is on step 2.
- Rig to app session: a message from the home-server session wakes this session (scheduled checks can't, as it is limited to the owner's trusted devices).

## 21 December 2026 - The Register's pictures: ask for the card's width; pictures named only in the query told apart (Szept 934, 935)
The owner saw every The Register picture blocky on 8a724bd while other sources were sharp. Rig job 1 found the stored address the same on both builds and the blocky card was the lead (4:3, 1080×810), sharp-ish again as an ordinary 16:9 card after a restart. The cause is not the app's decoding but the size asked for: The Register's feed (now Labrador CMS) names each picture `image.theregister.com/?imageId=N&width=800`, 800 pixels for a 1080-pixel card, and the taller lead card stretches it about 1.5 times. Their server makes any width on request (1200, 1600, 2000 checked, all sharp). New `sizedImageUrl()` raises the `width` of such addresses (an `imageId` and a `width` parameter) to 1200, or 1600 on a wider window, when the slot is wider than the width asked for; thumbnails keep the feed's address, and a stray `&amp;` in a stored address is read as `&`. Used by the full-width card (and lead), the mosaic tiles (half or full width) and the article page's lead picture. Coil still decodes to the slot, so it costs download, not memory.
Also `imageIdentity()` (Szept 935): an address with no path now keeps its query, less width/height/w/h, so every Register picture is no longer "image.theregister.com" and a body picture no longer matches the lead by accident. Tests: SizedImageTest (10). The Compose update was not the cause.

## 21 December 2026 - Preview 8a724bd built (Szept 927)
- What: the third 1.0.9 preview, from main at 8a724bd, after the 6513aec round ended (Block P passed: 330/341 MB on a phone-fetched pull, 849 closed). scripts/preview.sh: 1,744 tests, pictures and lint pass; signed with the release key. Card 927 (owner T1-T5, rig R1-R5), plan docs/ADB_PLAN_8a724bd.md, rig jobs 929-933 for 22 December.
- Found on the way: rome 2.1.2 broke assemblePreview (stray jars excluded by exact name; now `rome-*.jar`), and preview.sh assumed the SDK at /opt/android-sdk (now read from local.properties first).
- The APK upload to Szept needs SZEPT_UPLOAD_KEY as an environment variable; a network secret on the header was refused.

## 21 December 2026 - Compose BOM 2026.12.00, core-ktx 1.20.0, Kotlin 2.5.0 (Szept 905)
- What: Dependabot GitHub #39 (Compose BOM 2026.11.01 → 2026.12.00, core-ktx 1.19.1 → 1.20.0; it replaced #31) and #32 (Kotlin 2.4.21 → 2.5.0, KSP 2.3.14 → 2.3.16), one commit each, at the start of the next build (898) rather than mid-round, as planned.
- Tested: full suite, picture tests (no picture changed) and lint after each. Not tested: a release (R8) build and a device; that is the next preview.
- Caught at the preview build, not by the tests: rome's artefacts carry copies of their own jars, which app/build.gradle.kts dropped by exact name ("rome-2.1.0.jar"), so at 2.1.2 two copies clashed and assemblePreview failed. The exclude is now `rome-*.jar`, any version; SecurityAuditTest checks no version is pinned there. The APK has no stray jars and is the same size as 6513aec's.
- Then (owner, Szept 925): GitHub #36 rome 2.1.0 → 2.1.2, #37 simple-storage 3.0.1 → 3.1.0, #38 roborazzi 1.79.0 → 1.82.0, one commit each, full suite, pictures and lint after each; no picture changed. For 898's device test: feeds parse as before (rome) and OPML import/export works (storage).
- Undo: revert either commit.

## 21 December 2026 - Fast Doze (R3) passes; SyncDozeAhead waits until the sync is really due (Szept 920)
- R3 on 6513aec (fourth try, Szept 917): Doze forced 4 min ahead, the sync fell due under Doze and ran in the first maintenance window (79 s of an 81 s window), "nothing due", no asleep note. PASS.
- What: `jobs.py --minutes` and the "earliest in N min" note round up rather than down, and SyncDozeAhead polls SyncDue for up to 2 more minutes before its last line. The fast-Doze plan's D2 now expects the sync to wait on CONNECTIVITY under Doze (how SDK 35 shows it), not a Doze constraint.
- Why: the run's last SyncDozeAhead line said "not due yet" because it checked about 25 s early.
- Tested: test_jobs.py (8, two updated for rounding up); toolbox syntax; plancheck 0 problems. Undo: revert the commit.

## 21 December 2026 - Server down, feeds fetched here: the history reads "partial" (Szept 916)
- What: when the sync server fails and the phone fetches the feeds anyway (837), GoogleReaderService keeps that fetch's SyncResult and returns it with the failure (`SyncOutcome.Failed(cause, feeds)`). The history line reads "partial (server not reached: <kind>, feeds fetched here, N feeds, …)" instead of "failed: IOException"; the worker counts it as a success. The Account page keeps the server's message and adds "Your feeds were still fetched on this phone. Read state and saves go to the server at the next sync that reaches it."
- Why: S5(b) on 6513aec (#897): FreshRSS stopped, 502 from Cloudflare, the phone fetched 40 new articles, and the history and the Account page both said only that it failed.
- Also: a failure after the feeds were fetched (matching, sending) now keeps their counts the same way.
- Tested: SyncResultTest +3 (partial line; nothing fetched still "failed"; the wiring). AccountHistoryTest guard updated. Not tested on a device: next build (898), with the server stopped again.
- Undo: revert the commit.

## 21 December 2026 - SVG pictures count as no picture (Szept 919)
- What: usableImageUrl turns away addresses whose path ends in .svg or .svgz (query and fragment aside; character test, no allocation), so the card is drawn without a picture and nothing is fetched. An SVG served under another address (svg+xml) is no longer counted as an image failure in Diagnostics.
- Why: the 6513aec run's two "BitmapFactory returned a null bitmap" failures were both SVG (Szept 563). Owner, 21 December: no SVG decoder, card without picture.
- Not covered: an SVG under an address that doesn't say so is only known once fetched; those cards still show the placeholder, but no longer count as failures. SVG source icons fall back to the monogram.
- Tested: ImageAddressTest +2. Undo: revert the commit.

## 21 December 2026 - A skipped source's card greys its source mark (Szept 906)
- What: cards from a skipped source draw the source mark in grey (monogram #757575, white letter at 4.6:1; an icon desaturated). Read cards keep their colour. Pins are exempt, as from the fade.
- Why: after 832, read (grey headline) and skipped (card at 80%) looked much alike on rows without a picture. Owner, 21 December: the third option, grey the source badge only.
- Tested: the 10 read/skipped pictures re-recorded (rows 3 and 4, skipped and both, now have the grey mark). Undo: revert the commit.

## 21 December 2026 - Sign-in: the API's answer beats a redirect elsewhere; the password field empties on sign-out (Szept 914)
- What: signInAtAny reports a failure from the FreshRSS API path ahead of a redirect to another server from the bare address (MOVED now ranks between a real answer and "nothing there"). AccountPage's password is `remember(state.signedIn)`, so it empties on sign-in and sign-out.
- Why: T4 on 6513aec (#911): after Sign out → Change → Next the old password was still in the field and the new one was appended (34 characters for 17). With a server behind Cloudflare Access (only /api let through), the bare address redirects to the Access login; the API path was tried, but its answer (likely "wrong password", from the doubled password: not confirmed) was hidden behind the redirect message.
- Not changed: system Back on the address step leaves the page (normal navigation).
- Tested: ServerPathTest +4 (API answer beats the redirect; API signs in behind a redirect; redirect beats nothing there; the password's remember key); TwoStepSignInTest's guard now checks "not saveable" rather than the old line. Full suite 1,739, pictures, lint pass. Not tested on a device: next build (898).
- Undo: revert the commit.

## 21 December 2026 - Rig plan Block P: memory on a pull the phone fetches itself (Szept 849)
- What: docs/ADB_PLAN_6513aec.md Block P: "Articles from your sync server" off, the heap-profile Block H twice, summaries only if the rig already has trace_processor (nothing downloaded), switch back on. Posted as a rig job for 21 Dec 14:35.
- Why: job 4 (#886) measured only server-article pulls (no feeds parsed on the phone); the 848 fix was for the path where the phone parses every feed.
- T4 (http sign-in, Szept 911) isn't in it: FreshRSS sign-in is a needs-owner step on the rig (RIG_WATCHER.md).
- Tested: plancheck 0 problems for Block P. Docs only.

## 21 December 2026 - Fast Doze plan forces Doze before the sync falls due (Szept 915)
- What: jobs.py reads each job's earliest run time (`--minutes`; `--due` adds "earliest in N min"). New toolbox helper `rig SyncDozeAhead [lead_min]`: once the sync is due within lead_min (default 3) minutes it runs DozeOn, waits until the sync is due and prints SyncDue; otherwise it waits up to 5 minutes and asks to be called again. docs/ADB_PLAN_fast-doze.md D1/D2 use it instead of waiting for "due" and then forcing Doze. test_jobs.py: 8 tests (the history entry's time isn't read either).
- Why: R3's third try (#912, 21 Dec 10:40-11:11): the #903 fix worked, but on an awake phone JobScheduler runs the sync the second TIMING_DELAY clears (11:07:00, between polls at 11:05 and 11:10), so a due-but-held sync never existed to catch.
- Tested: test_jobs.py 8 pass; SyncDozeAhead against a fake adb (due in 2 min: Doze, wait, SyncDue, exit 0; due in 30: waits 5 min, exit 1; no time: exit 2); plancheck 0 problems; full suite 1,735, pictures, lint pass. Not tested on the phone: R3, re-posted for 12:55.
- Undo: revert the commit.

## 21 December 2026 - Whole-project lint passes again (google-gsa), and a picture-test race
- What: OverlayControllerCallback.java (the launcher panel's window) used bare numbers lint rejects (WrongConstant): flags 8650752 is now FLAG_SPLIT_TOUCH | FLAG_WATCH_OUTSIDE_TOUCH, gravity 3 Gravity.LEFT, type 4 TYPE_DRAWN_APPLICATION. Same values, so the compiled class has the same instructions (javap compared, constant-pool numbering aside). ReadAndSkippedPictureTest no longer closes its in-memory database in @After: that runs before the compose rule takes the cards down, and a card's menu query still running failed one run in about six ("re-open an already-closed object").
- Why: `./gradlew lintDebug` across the project failed on these three errors, so a real one in google-gsa would have hidden among them. CI and preview.sh lint only :app, which is why "lint clean" held.
- Tested: full suite 1,735, pictures, lintDebug on every module, all pass. Not tested on a device: the launcher panel opens as before, in the next build (898).
- Undo: revert the commit.

## 21 December 2026 - PRIVACY.md reviewed for 1.0.9 (Szept 891)
- What: "Last reviewed" now names 1.0.9 and its three changes. Section 1: with a sync server, articles for the feeds it carries come from the server by default and the phone doesn't fetch those feeds (837, 716). Section 5: plain http to a server on the home network, what crosses the network unencrypted, the two warnings, the check on the reached address and every redirect, Tailscale. "What Whisper refuses to do": the platform-wide cleartext ban (up to 1.0.8) is now enforced per client in code, with GuardedClientsTest; the WebView upgrades and refuses mixed content. Each change says "from 1.0.9", because main's PRIVACY.md is what Play links to while 1.0.8 is live. docs/PLAY_DATA_SAFETY.md: weather line updated, the "before 1.0.9" note closed; the two Console changes on release (encrypted in transit No, untick Precise) are unchanged.
- Why: the policy still said plain http is refused outright, which 1.0.9 is no longer true of; it must match before 1.0.9 is published.
- Tested: each claim checked against the code (normalisedServerUrl, PlainHttpOnlyAtHome, the AccountPage warnings, network_security_config, GuardedClientsTest). Docs only.
- Undo: revert the commit.

## 21 December 2026 - Full text runs after a sync whose articles came from the sync server (Szept 910)
- What: syncFeeds sets needFullTextSync when any feed the sync server just served (skipFeeds) fetches full text (new servedNeedFullText), as well as for the feeds it fetches itself.
- Why: the rig's 6513aec idle night (#888, R6 on Szept 882): none of the 8 background syncs since the install was followed by a full-text run, although the server brought about 1,500 articles and 3,472 waited. needFullTextSync was only set inside feedsToFetch.map, and with articles from the server on (837, the default) a background sync often fetches no feed itself, so scheduleFullTextParse() was never called. Full text ran only when the app was on screen.
- Tested: ServedFullTextTest (4: a served feed with full text, full text for every feed, switched-off and plain feeds, nothing served); full suite 1,735 tests, pictures and app lint pass. Not tested: on a device, in the next build (898): after a background sync with the switch on, Sync history shows a full-text row.
- Undo: revert the commit.

## 21 December 2026 - Rig helper: SyncDue no longer reads finished jobs as the live one (Szept 903); Romanian started on Weblate
- What: docs/adb/jobs.py ends a job's details at the first line indented no deeper than its JOB line, so the "Recently completed jobs" section of `dumpsys jobscheduler` can't overwrite the live sync job's constraints; each field is taken once per job. The period is read from `interval=` as well as `period=` (SDK 35 prints `interval=`, so SyncJobs never showed it). New docs/adb/test_jobs.py (3 tests, a dump with a history section).
- Why: on 20 December (#901) `rig SyncDue` said "sync job due" while job 720 still waited on TIMING_DELAY: the last history entry has an empty Unsatisfied list. The fast Doze plan trusts SyncDue, so R3 of build 6513aec (Szept 882) couldn't run.
- Tested: test_jobs.py passes (the old jobs.py fails two of its three tests); the CLI on the sample prints "not due yet: waiting on TIMING_DELAY", exit 1. Not tested on the phone: the rig's next fast Doze run.
- Undo: revert the commit (jobs.py, test_jobs.py).
- Also: ReadAndSkippedPictureTest (Szept 832) fixed its articles at 20 December 19:33, but the card shows the age from the real clock, so its 10 pictures failed from an hour later ("12h" against the stored "1h"). The article is now 90 minutes before the real clock, as ScreensInEveryLanguageTest does; the stored pictures are unchanged. Full suite 1,731 tests and pictures pass.
- Weblate: someone started Romanian on 21 December (15 of 813 strings, 1.8%). Nothing in the repo yet; Szept decides what to do with it.

## 20 December 2026 - Read and skipped told apart: read mutes the headline, skipped fades the card (Szept 832)
- What: the card fade (80%, picture 62% within) now means only "a source you skip". A read article, with Articles you have read set to Fade (button renamed "Grey out"; German "Ausgrauen"), keeps its card and picture and draws its headline in onSurfaceVariant instead of onSurface (LocalHeadlineMuted, headlineColor(), isHeadlineMuted; all four headline Texts). Pins are exempt from both. The setting's summary names the headline in all ten languages; the other eight button labels already meant dim or mute and stay.
- Why: owner, 20 December: two meanings on one fade could not be told apart; a tick was rejected as clutter. Muted headline is the visited-link convention (Feedly, Inoreader).
- Seen in the new pictures: with no picture on the card, read and skipped still look alike (grey headline against an 80% card), most of all in dark. With a picture they differ clearly (skipped fades it, read doesn't). Raised on Szept 832 for the owner.
- Tested: ReadFadeTest (+2: muted headline 4.5:1 on background, panel, and faded; every shape uses headlineColor, pins exempt); ReadAndSkippedPictureTest (new, 10 pictures: five layouts, light and dark, rows unread / read / skipped / both); full suite 1,731, pictures verified, lint clean. Not seen on a device: next build (898).
- Undo: revert the commit (strings, ArticleCard.kt, tests, pictures).

## 20 December 2026 - List rows: the source opens only from a tap on what is drawn (Szept 904, GitHub #34)
- What: in List and List with pictures (ArticleTextRow) the byline's source target (mark, category, name) no longer gets the 48dp touch area Compose gives a small target. ArticleMeta takes `exactTarget`; when set, a ViewConfiguration with no minimum touch size is provided around the byline. Cards, Magazine and Mosaic keep the widened target.
- Why: the GitHub #34 reporter uses List with pictures in the app, right thumb, and quick taps meant for the article often opened the source; they never open it on purpose. Under a short headline the widened area most likely reached up over the headline. Owner, 20 December: this fix rather than a setting (clutter) or a long press (already the card's preview).
- Tested: SourceFilterTest (+1: only the List rows ask for the exact target, and it drops the minimum size); full suite 1,719 tests. Not measured or tried on a device: the touch area before and after, and that a deliberate tap on the name still opens the source, go to the next build's checks.
- Undo: remove `exactTarget = true` from ArticleTextRow's byline.

## 15 December 2026 - Play's debug-symbol warning left as it is; ADB plan lessons into the runbook (Szept 793)
- Debug symbols: not added. Both native libraries (AndroidX graphics-path, DataStore's shared counter) come already stripped (no symbol table, no debug sections), so `ndk.debugSymbolLevel` could give Play nothing it doesn't already read from the library, and it would need the NDK wherever the bundle is built. The ROADMAP item now says so; the Play warning is expected.
- 793: the wording and procedure lessons from the 961098f run (quote the app's own strings, poll Sync history for "running", `am start -S` after an export, the Pixel's trimmed block order, USB power and deep sleep) are now standing rules in docs/ADB_TESTING.md ("Writing a build's plan"), so every plan gets them rather than only the next.
- Tested: the two quoted strings checked against the app; full suite. Docs only.

## 15 December 2026 - Articles from the sync server by default, the phone as fallback (Szept 837, GitHub #23, #33)
- What: a switch on the Account page, "Articles from your sync server", on by default (pref_articles_from_server). On: the account sync reads the server's reading list (oldest first, 200 a page, up to 50 pages, 3 min on screen / 2 in the background, from the last read less an hour's overlap, never before the sync range), shares the items out to our feeds by the server's stream id, stores them newest first through storeServerArticles, attaches the server ids at once and checkpoints where it got to. The feeds it served are not fetched again (skipFeeds) and count as fetched (fetchedByServer: last sync now, failures cleared). The phone still fetches every feed the server doesn't carry.
- Fallback each way: on, if the server can't be read (first page fails), every feed is fetched here as before; if the sync fails before the feeds step for any reason but a refused sign-in (401), the feeds are fetched here in the catch. Off: the phone fetches every feed, and the 716 step still reads only the feeds it can't fetch from the server.
- The server's text is kept as the full article when it is 1,500 characters or more (SERVER_FULL_TEXT_MIN_CHARS), so a FreshRSS feed set to full content isn't fetched again here; a shorter one is a summary and full text works as before.
- History: "articles from the server: N feeds with new, M new". What's new for 1.0.9 opens with it (whats_new_4), saying where to change it back.
- Why: owner, 15 December: toggle and fallback, in 1.0.9, on for everyone (few users have a sync server, and those who do mostly expect the server to be the source: Capy Reader, Read You and NetNewsWire work so), on the Account page; a per-source choice only if asked for. The owner is checking the plan with the GitHub #23 commenter (Szept 838) while it is built.
- This replaces the ROADMAP's "the server is in charge of read state, not articles" division for sync-account users; the ROADMAP section says so.
- Not done: hidden articles still travel only as read; an article the server filtered out before this phone saw it simply never arrives (that is the point of #33).
- Tested: FromSyncServerTest (+8: read window, share-out, order, default and placement, skip and fallback in the source, full-text threshold, history line, strings in every language); ScreensInEveryLanguageTest pictures re-recorded for the fourth note; full suite 1,698 tests, picture tests, lint clean. Not tested against a real server or on a device: next build's checks (Szept 835).
- Undo: switch it off on the Account page; or revert the commit.

## 15 December 2026 - Feeds only the server can fetch, read from the server (Szept 716, GitHub #33)
- What: a new account-sync step, "from server", between the feeds and the matching. A feed that is switched on, whose fetch failed here, and that the FreshRSS server carries has its newest articles read from the server (stream/contents for that feed, newest items-per-feed, within the sync range) and stored as any feed's are: the cap, the sync range, blocked words, the clean-up (storeServerArticles). They carry the server's ids, so they are matched as they are stored and read state syncs at once. Bounded: 2 min on screen, 1 min in the background, longest-failing first, the rest next time. The history says "from the server N feeds the phone couldn't fetch, M new". On Feeds that stopped working, such a feed says its articles come from the sync server for now (broken_from_server, ten languages) instead of "may still be able to fetch it".
- No doubles either way: the server doesn't pass on the feed's own guid, so its copy is kept as "server:" + the address; an article the phone already holds is not stored again, and when the phone can fetch the feed again it takes the server copy over by that address instead of adding a second.
- A reply type of its own (ServerArticle) rather than more fields on StreamItem: the matching reads up to a thousand items a page and would otherwise hold every article's text (the #188 memory work).
- Why: owner, 11 December (option 1): read such feeds from the server; the phone stays https-only. The #33 user has 64 plain-http feeds that never fetched.
- Automatic, no setting. The owner asked (15 December) whether users should choose FreshRSS only / both / phone only; that is Szept 837, recommended for after 1.0.9 with #545.
- Not done: the failure count still rises (the phone still can't fetch it), and full-text prefetch still tries the article's own page from the phone.
- Their clean-up counts as "aged out" in the from-server line, as the phone's own does (StorageReportTest guards every clean-up).
- Tested: FromSyncServerTest (new, 7): a FreshRSS reply parsed and converted, no-address items left out, which feeds are asked and in what order, the history line, the takeover and step order in the source, the note in every language; full suite, picture tests, lint. Not tested against a real server or on a device: on the FreshRSS test server, PG essays and the HN XPath feed are the cases (#712).
- Undo: revert the commit; such feeds go back to having no articles.

## 15 December 2026 - 1.0.9 small fixes (Szept 777, 788, 563, 696)
- 777: a full-text run's Sync history line said "N for the next runs", which read as a backlog that would all be fetched; only the last two days' unread are tried again and older ones come when opened. Now "N more waiting (older than 2 days are fetched when opened)". Diagnostics only; English only, like the rest of the history.
- 788: German About > Help translate summary shortened ("Auf Weblate übersetzen oder Texte verbessern", 44 characters against 55), so it should stay on two lines at font size 1.3 like Ukrainian (46). To be seen on the rig.
- 563: a picture that arrives but won't decode now says what the server called it in the Images section, e.g. "IllegalStateException: BitmapFactory returned a null bitmap… (served as html)". The format only, never the address; HTTP refusals and requests that never got an answer carry none. Next rig run tells HTML pages, AVIF and broken files apart.
- 696 item 5 ("Keep this source on" + Save needed two tries during a sync): the edit page asked "has the reader changed anything?" before loading the source, not after; a slow load (database busy with a sync) then replaced the form and undid the switch. The page's view model is shared with the previous source's page, so until the load lands the form can hold the previous source's values. Now a late load keeps what the reader changed and takes everything else from this source (keepEdits), and Save waits until this source has loaded.
- 696 item 7 (diagnostics counts time out during a sync) was already fixed in 112631d (15 s for the two whole-table sections). Item 8 (FeedTrace silent 26 s mid-sync) is by design: it writes a line only when something happened, and mid-sync with an idle screen nothing may.
- 786 (search on All 2.4–2.9 s) not changed yet: a search loads every stored article and filters in Kotlin, and which half costs the time decides the fix (SQL prefilter, careful with Cyrillic case, or cheaper ranking). FeedTrace's "processed avg" during a search on the next build answers it; step added to the next build's rig plan.
- Tested: CutOffSyncTest (reworded line), ImageFailureReasonTest (+2), SourceEditLateLoadTest (new, 4); full suite, picture tests, lint. Not tested on a device.
- Undo: revert the commit.

## 15 December 2026 - What's new as the feed's first story (Szept 836)
- What: the plain card became an article at the top of the feed, in the shape a top story takes in the reader's layout: a lead card on its panel in Cards and Magazine (picture four by three, capped at half the window), a tile across both columns in Mosaic (two by one), a row like the others in List, with a 56 dp picture in List with pictures. The byline is Whisper's icon, "UPDATES · Whisper" (whats_new_category in all ten languages); the notes show in full on the card and tile; the rows show the headline only. A tap opens the changelog; the × (white on the picture, at the row's end in the lists) closes it for the release. The picture is drawn, not fetched or made per release: Whisper's waves large in the middle on the brand blue, the version bottom right (owner's choice).
- Why: owner, 15 December, from mocks on their own feed screenshot (archive, not in the repo): like a standard article until dismissed, prominent in every view; category Updates, provider Whisper.
- Not an article in the database, so reading stats, Learned, search and sort are untouched.
- Later the same evening (owner): a tap also puts it away, like a story read; the × still closes it without opening the changelog.
- The lead picture now takes its height from the stories' own rule (leadPictureHeight) rather than a copy of it, so the two can't drift apart.
- Tested: WhatsNewTest (one more: the shape per layout), ScreensInEveryLanguageTest with the lead card (no cut-off or English left, pictures re-recorded), all four shapes rendered and looked at in dark theme; ICONS.md regenerated; full suite 1,677 tests, picture tests, lint clean. Not tested on a device.
- Undo: revert the commit; the plain card returns.

## 15 December 2026 - What's new card after an update (Szept 404, board 131)
- What: a card at the top of the feed (not in Saved) with "New in Whisper 1.0.9", three translated lines, "All changes" (the in-app changelog) and an ×. Shown when the welcome has been seen, the notes are for this build or the coming release, and the reader hasn't closed them for that release (pref_whats_new_seen, a version code). A fresh install, told apart by Android's install and update times (1.0.8 kept nothing to go by), starts as seen, so the card only ever follows an update. Previews of 1.0.9 (still version code 9) show 1.0.9's card once; the release then doesn't repeat it.
- Why: owner, 12 December: held from 1.0.8 so its text ships translated. The design said the store notes; those are English only, so the lines are strings in all ten languages instead, and HANDOVER's release section says to set them with each release.
- Tested: WhatsNewTest (8: update shows once, fresh install never, last release's notes stay away, preview then release, the card never older than the build, a release names its own card, lines in all ten languages, the feed wiring); the card added to ScreensInEveryLanguageTest (no cut-off text or English left in any language at 1.0 and 1.3, pictures re-recorded and looked at); docs/ICONS.md regenerated; full suite, picture tests, lint clean. Not tested on a device, including the fresh-install check on a real install.
- Undo: revert the commit.

## 15 December 2026 - Remove here what was removed on the server (Szept 417, GitHub #14)
- What: the account screen's "Removed on the server" list gets "Remove them here…": a dialog lists those feeds with a tick box each, all ticked, and removes the ticked ones by the usual rule (deleteSources: saved articles stay; there is no Undo on this screen, which is why it asks first). The sync now stores each missing feed's Whisper id with its title (still no addresses); entries written by 1.0.8 have none and are not offered until the next sync. Offered only when the last sync's server answered with at least one feed (removableHere). Nothing goes to the server, which no longer has them; the next sync forgets them as feeds it had. Four strings in all ten languages, each with its glossary word for a feed.
- Why: GitHub #14, a FreshRSS user who deletes on the PC and expects the phone to follow. Owner, 15 December: a button on the existing list, no setting, since nothing happens without confirmation anyway.
- Safety: a sync still never applies a removal (a partial answer or the wrong account would take somebody's feeds); an empty answer offers nothing; a sign-in clears what was known, so another account's feeds are never offered.
- Tested: RemoveDeletedOnServerTest (8: offer rule, empty answer, id stored and old entries, no unsubscribe and forgotten after a removal here, a sync never removes, the dialog guards the removal, sign-in clears); AccountRecoveryTest follows the new line; full suite 1,668 tests, picture tests, lint clean. Not tested on a device.
- Undo: revert the commit.

## 15 December 2026 - Plain http for a FreshRSS server at home merged (Szept 641, GitHub #30)
- Merged branch feature/freshrss-home-http (7695cee4, 48985445, built 11 December) into main for 1.0.9. Only this log conflicted.
- What: a sync server at a home address (192.168.x, 10.x, 172.16-31.x, 127.x, 169.254.x, *.local, *.lan, *.home.arpa, *.internal) may be signed in to over http://; anything else is still corrected to https. Android can't express "private addresses only" in network_security_config, so cleartext is now allowed there and refused in the app: feed, article, image, weather and update clients already rewrite http to https before connecting (onlyPublicHttps); the sync client gets plainHttpOnlyAtHome, a network interceptor that allows http only when the connection reached a private address, on every redirect hop (Tailscale's 100.64/10 counts); the reader's WebView upgrades its own page loads (webPageOverHttps) and still refuses http subresources. A red warning sits under the password before sign-in, and under the address while signed in. The cleartext error now says http works only at home. Strings in all nine languages; "plain http" in each glossary; the FreshRSS guide updated.
- Why: GitHub #30; the owner chose home-network http with a warning (Szept 640, 6 December; confirmed 11 December).
- Tested: full suite on the merge, 1,660 tests (PlainHttpAtHomeTest, ServerAddressTest, GuardedClientsTest among them), picture tests, lint clean. Not tested: on a phone against an http FreshRSS at home; Android's local network permission on the newest Android; a split-DNS name typed as http:// is corrected to https by design.
- Undo: revert the merge commit (git revert -m 1); https-only returns.

## 15 December 2026 - Memory (Szept 188): profileable previews and a heap profile plan
- What: owner, 15 December: "Carry on with the 1.0.9 list, starting with memory (#188)". The mid-sync PSS peaks (650-870 MB, nearly all native heap) need naming before fixing, and a Java heap dump can't. Preview builds (the .dev app) are now profileable by the shell (app/src/preview/AndroidManifest.xml), so heapprofd works on them on a user build; release and F-Droid builds unchanged (checked in both merged manifests). docs/ADB_PLAN_heap-profile.md: a one-off rig job, a heapprofd profile across a pull (docs/adb/heapprofd.cfg, a dump every 2 s) beside MemSample, twice; docs/adb/heap_summary.py prints the held total per dump, the peak, the top stacks and a by-library table. Also: HANDOVER said a preview installs over the Play build; it installs over the previous preview (owner).
- Tested: heap_summary.py on a synthetic heapprofd trace (peak and attribution as built). The first version added cumulative values; Perfetto's parser (profile_packet_sequence_state.cc) stores each dump's change, which the test then confirmed. The config parses against Perfetto's TraceConfig schema. Full suite 1,648 tests; preview builds. Not tested: on the phone (the rig job, once the owner agrees to the perfetto pip package on the rig).

## 15 December 2026 - Preview a8c5f85 for the rig's night on the charger
- What: owner, 15 December: "Make the next preview build for the rig night". Preview a8c5f85 (1.0.8 + 805 About wording + 808), versionName 1.0.8-a8c5f85, release key, database 34. Plan docs/ADB_PLAN_a8c5f85.md: an evening job (install, A1-A5, arm a night on the charger without forced Doze) and a morning job (M1-M7 against the 961098f nights). Wednesday night, not tonight: tonight the rig runs the #813 Doze baseline on 961098f until 09:25, and the rig's sign-in is renewed on Wednesday evening (#824). The owner also runs it on the Pixel 10 as daily driver (the card's T-steps).

## 15 December 2026 - 1.0.9 starts: charger syncs (Szept 808)
- What: owner, 15 December: "Start 1.0.9 with the overnight sync fix". Android 12+ refuses a background sync the foreground (rig: "Background started FGS: Disallowed"), so the night's runs are made cheaper rather than faster. (1) The eight-minute line ends with the run's notes ("foreground refused"), as a finished run's line does; runNotes/withNotes in FeedSyncer. (2) Matching new remembers when it asked each stream (GoogleReaderState.recentAsks, saved per feed as it goes) and skips a stream asked in the last 30 minutes unless an article of it arrived since (askAgain; UnmatchedFeed.newest). (3) attachRemoteIds returns what a page matched, with read and saved state, so queueNewlyMatched no longer loads every matched article per page and per asked feed. (4) A feed under way at the background feeds deadline is cut off a minute after it (FEED_OVERRUN_MS) and left for next time, counted as deferred; before, the 180 s call limit let it run on. (5) FullTextWorker returns retry while any sync runs (syncsRunning, counted over the whole FeedSyncer run), linear backoff from a minute. Also the rig's finding: background full match 4 pages (was 2), no page started six minutes after the account sync began (MAP_BACKGROUND_STOP_MS).
- Not changed: Lifehacker's "new 0 · 1 blocked" on every sync. A blocked item is never stored, so each fetch drops it again; counting only new ones would bring back the unexplained "new 0" that 743 fixed. Owner's decision.
- Tested: ChargerSyncTest (new), MatchBatchTest (page hands back its matches, queueing reads nothing back), updated source checks; full suite 1,648 tests, picture tests and lint pass. Not tested: on a phone (next build, then one night on the charger).

## 15 December 2026 (14:10) - Release 1.0.8 (build 9)
- What: owner, 15 December: "release 1.0.8". Released from 961098f, the tested build, on branch release-1.0.8: version 1.0.8 / 9, a full CHANGELOG section (the Unreleased list had missed the 34 commits since 1.0.7: blocked words, Sync history's dropped counts, Stop backups, FreshRSS matching, Hide source, alerts, Statistics and more), Play notes fastlane changelogs/9.txt (448 of 500 characters), README (badge, status, What's new, Translations: ten languages), FEATURES (blocked words, stop backups), F-Droid metadata 1.0.8 / 9. Release commit 07258aca, merged into main. The About wording change (805, on main after 961098f) is not in 1.0.8; it goes in the next build.
- Signed AAB and APK built from the release commit; both verify with the release key (SHA-256 d45452456c89…). SHA-256: APK d536113e…66f4, AAB 4e7e550a…041b (out/release/SHA256SUMS.txt).
- Tested: full suite 1,641 tests, picture tests, lint (10 warnings, no errors) on the release branch and again on merged main; F-Droid (fdroidserver 2.4.6, scratchpad venv): remove_signing_keys + scan_source 0 problems, keyless assembleRelease builds, scan_binary 0 problems. Not tested: fdroid lint (metadata only changed in its version lines); the signed APK on a phone (same code as 961098f, which both testers passed).
- Left for the owner: Play upload, GitHub release with tag v1.0.8 on 07258aca (this environment can't push tags), then Weblate (215), the French user (180), GitHub #33 (779).
- Undo: before Play/GitHub, nothing is public: revert the merge on main. After: a 1.0.9 with the fix.

## 15 December 2026 - Pixel steps via the laptop session
- What: owner, 15 December: where a test step needs the Pixel 10, the laptop session drives it over wireless ADB with the owner (as #771) and reports on the build card. Written into CLAUDE.md and HANDOVER ("One build, one card").
- Why: the rig watcher covers the OnePlus only; the owner's phone still needs a way in for steps the rig can't do.
- Undo: revert the commit.

## 15 December 2026 (13:40) - Rig watcher live; memory gate settled (801, 812, 814)
- What: the watcher runs (811, 810 closed): every 10 minutes the oldest open Whisper claude item tagged rig-run (not rig-failed) runs headless on the OnePlus 6. RIG_WATCHER.md gains due times, clearing rig-failed, and the lapsed-sign-in note. #814 on the rig: d702466 peaks 747/713/782 MB, 961098f 650/683/866, so not a regression; the earlier rising peaks were sparse sampling. #812 heap dump: bitmaps 47.6 MB of 579 MB native, so not pictures (SQLite, parsing or buffers; to #188 for 1.0.9). Handoffs 790 and 799 closed; 790's E2 contradicts 744's close, now #826.
- Why: owner asked to investigate before releasing; the answer is release 1.0.8, memory in 1.0.9, pending the owner's word.
- Tested: rig measurements as above. Not tested: a native heap profile.
- Undo: revert the commit.

## 15 December 2026 - Rig watcher: doc fixes from the build (820), memory plan (814)
- What: the home-server session built the watcher (two dry runs, #815 and #817, picked up by themselves) and sent eight doc points (#820), all now in docs/RIG_WATCHER.md: helpers through a one-helper-per-call `rig` wrapper (Claude Code refuses `source` and compound blocks in permission checks); `--add-dir` and `Edit(...)` rules for the run folder; one-off jobs get their own ADB_PLAN file before tagging; manual runs take the same lock; an item left open after exit 0 counts as failed; hooks off in headless runs; `claude setup-token` for unattended sign-in; the device check named. New toolbox helpers for unattended runs: DeviceCheck, InstallOver, PullRefresh, ScrollFor, MemSample, MemPeak, MemRound. New docs/ADB_PLAN_memory-compare.md turns #814 into a plan the watcher may run.
- Why: as written, the watcher would have had to refuse #814 (its steps were only in the item), and couldn't write results.
- Tested: bash -n on toolbox.sh; MemSample's awk on a sample meminfo block. Not tested: the helpers on the phone (the rig's first run will).
- Undo: revert the commit.

## 15 December 2026 - Rig watcher specified (810, 811)
- What: owner, 15 December: the home server should pick up rig jobs by itself. docs/RIG_WATCHER.md describes it: Szept items tagged rig-run, a 10-minute systemd timer, headless Claude Code with a fixed preamble and a narrow allowlist, one run at a time, 6 a day, quiet hours 23:00-07:30, "needs owner" steps skipped and handed to the owner. HANDOVER links it. The home-server session builds it (811), then runs #796 (overnight check and memory gate) through it.
- Why: #796 sat overdue because nobody started the home-server session; the owner was relaying between sessions.
- Tested: nothing yet (spec only). Not tested: the watcher itself (811 has a dry run).
- Undo: revert the commit; on the rig, disable the timer.

## 15 December 2026 - Overnight charger syncs investigated (807)
- What: the Pixel's T6 export (782) passes the card's checks, but from 04:40 to 06:28 on the charger six scheduled syncs in a row stopped at eight minutes, and the full match and sending never ran (last matched 22:01). Very likely cause: Android 12+ refuses to start a foreground task from the background, so the charger rule in FeedSyncer never takes effect overnight; the lines read "background, working", not "visible". The loop comes from "matching new" starting over each retry (107-169 s), queueNewlyMatched reloading every matched article per feed asked, a 180 s feed timeout running past the 4-minute feed cutoff, and a full-text run alongside each sync. The eight-minute line leaves out the foreground note, so the export couldn't show the refusal.
- Why: owner asked whether it holds 1.0.8. It's not a regression (same code as d702466) and nothing is lost; recommendation on 807 is to release and fix in 1.0.9.
- Tested: read only (code and the export). Not tested: the refusal itself (proof needs the foreground note on the eight-minute line).
- Undo: nothing to undo (no code change).

## 15 December 2026 - About: the GitHub row says it is public (805)
- What: owner, 15 December, for the next build (not 961098f, frozen): the summary under "Report a bug on GitHub" now reads "Public, no diagnostics. For a private report, use Report a problem", in all ten languages. Nothing else changes; Report a problem still emails the report or saves it to Downloads, with no GitHub option.
- Why: the two report rows in About looked alike. The diagnostics hold the feed list, settings, account counts and log, so they belong in a private email, never in a public issue.
- Tested: full unit suite and picture tests. Not tested: lint, on a device.
- Undo: revert the commit.

## 14 December 2026 (21:15) - 961098f tested on both phones; MobSF; memory gate
- What: Pixel trimmed ADB run (771, handoff 798): 782 T1-T5 pass, first full sync after the install 91 s and 11.7 MB, 48 feeds show "· N blocked / too old". OnePlus (792 and follow-up): A1, A9-A13 pass; Block C cold 424 ms, warm 44 ms, scrolling 0.4 % janky; mid-sync memory peak 291 → 344 → 567 → 859 MB across builds, native memory, Java heap 35-47 MB. MobSF 4.7.2 on 961098f (637): 58/100, 0 high, 13 warnings, none real (the exported overlay service checks its caller by kernel uid; the rest deliberate or library noise). Closed 743, 787 (verified), 795 (IT Security Guru blocks readers: the site's issue, kept). New: 800 (option: diagnostics on Android 8-9 to the app's own folder), 801 (owner: memory repeat is a 1.0.8 release gate), 802 (T6 export reminder), 793 (plan wording and rig notes).
- Why "match read nothing, all matched" didn't show: the full match is skipped only when nothing since its last point is unmatched in a server feed (fullMatchNeeded); Whisper usually fetches an article before FreshRSS does, so it reads one small page instead. 739's goal (no 3 MB reads) is met.
- Tested: on both phones as above; code read for the overlay caller check, the diagnostics export path and the full-match skip. Not tested: T6, T7, the memory repeat.
- Undo: nothing to undo (no code change).

## 14 December 2026 (19:30) - 1.0.9 planned; tonight's Pixel run trimmed
- What: ROADMAP gains a 1.0.9 section (What's new card, sources gone from the server, plain http per feed and for a home FreshRSS server, the memory thresholds moved up from "before 1.1.0", small fixes). Nothing added to 1.0.8: the round is frozen (test rounds rule, 14 December). Tonight's Pixel run (771) trimmed to Block O, A1 and the owner's-phone lines, since the OnePlus passed A1 and A9-A13 on 961098f (Szept 792); 743 and 787 closed on that evidence.
- Why: anything added now restarts both testers and risks Saturday's release.
- Undo: revert the commit.

## 14 December 2026 (16:15) - Test rounds simplified
- What: owner, 14 December: from the build after 961098f, one build per round, frozen once sent; one Szept card per build with the owner's quick visual steps and the test phone's deep steps (reported on that card); no ADB plan on the owner's phone unless asked; the round ends when both pass. Written into CLAUDE.md and docs/HANDOVER.md. Tonight (961098f) still runs as planned: the Pixel ADB run (771), build test 782, test phone 785.
- Why: today the candidate changed four times (d702466, 3eae8ef, f025904, 961098f) before either tester finished, across five cards; too much to keep track of.
- Undo: revert the commit.

## 14 December 2026 (16:30) - Preview 961098f, the new 1.0.8 candidate
- What: (787) Backup page: "Stop automatic backups", shown whenever a folder is set. It cancels the daily job, forgets the folder, gives up access to it and clears the "Backups have stopped" warning; backups already written stay. Owner, 14 December: in 1.0.8. (743) The feed history names what was dropped before storing: "new 0 · 36 blocked", "· N too old". The cause of CBS Sports' 0 articles was the owner's blocked word "sport": blocked words are matched as substrings of the link too, and every cbssports.com link holds it. (789) Owner, 14 December, before the release: blocked words now match whole words (with a plural or possessive) in the title, summary and author; links and full text no longer count, so "sport" no longer takes "transport" or "passport" stories, or every article from a site with "sport" in its address. The rule is part of the parse-settings key, so each feed is read once more. Signed preview of main, docs/ADB_PLAN_961098f.md (A11-A13 new). The APK is stamped 961098f, a docs-only commit on top of a72730b made while it built. f025904 was built first and never sent out.
- Tested: StopBackupTest, DroppedItemsHistoryTest, BlockedWordsTest; full suite 1,641 tests, picture tests, lint clean (scripts/preview.sh). Not tested on a device.
- Undo: revert a72730b, f025904 and 15ecfe4 (and the icon index 117722f), rebuild.

## 14 December 2026 (15:00) - Test-phone run of d702466 read (Szept 783)
- What: the OnePlus 6 ran ADB_PLAN_d702466: everything passes except 743 (CBS Sports still stores 0). 744 closed as measured (a muted category reaches further back, so the mute is applied before the 500-row cut). Minor findings filed in Szept: search on All 2.4–2.9 s to first results, no off switch for automatic backup, German "Help translate" 3 lines at font 1.3, a memory data point for 188.
- 743: the sync parser gives correct ids, links and dates for the CBS feed, so "new 0" with 36 items means every item was dropped before the insert: by blocked words (matched against the link too, so "sport", "cbs" or "news" drop every CBS item) or by already being stored. Logcat showed nothing because release builds strip Log.d/i. The test phone checks its blocked words next (Szept 785), together with the 3eae8ef parts of the plan (A1, A9 FreshRSS, A10).
- Tested: no code change. Not tested: syncFeed end to end with a database.
- Undo: nothing to undo.

## 14 December 2026 (14:20) - Preview 3eae8ef, the new 1.0.8 candidate

- What: the owner put 739 (skip the full FreshRSS match when nothing waits
  for it) and 748 (card order at the bottom of the feed) into 1.0.8, once
  it was clear both test phones can be signed in to FreshRSS, so 739 can be
  checked before the release. 3eae8ef = d702466 + those two; main
  fast-forwarded to it after the full suite (1,627 tests, picture tests,
  lint) and scripts/preview.sh (release-key signature checked).
- Testing: build test Szept 782 (replaces 772; T1 again, T2–T6 carried
  over, T7 new: a read in FreshRSS reaches Whisper). docs/ADB_PLAN_3eae8ef.md
  adds A9 (match), A10 (card order) and Block O (the owner's T2–T4 over ADB
  tonight, 771). Test phone: 781, signed in to the FreshRSS test server.
  APK attached to 782 through /drop. MobSF (637) is due on this APK before
  the release.

## 14 December 2026 (14:00) - After-1.0.8 work on the session branch

Not on main: main stays the 1.0.8 candidate (d702466 code) until the tag.
Merge these after it.

- **Full FreshRSS match skipped when nothing waits for it (739).** After
  the targeted match, the full oldest-first match read 2,000 items and 3 MB
  on every Wi-Fi sync and matched nothing. It now runs only while an
  article in its window is still unmatched in a feed the server carries;
  otherwise it counts as finished and the history says "match read
  nothing, all matched". FullMatchSkipTest.
- **Card order at the tail of All (748).** spreadSources put a held-back
  article at the very end, so at the sparse tail a 3-day-old card sat below
  6-day-old ones. It now goes back in before any card more than 6 hours
  away from it (SPREAD_MAX_GAP_MS); A-Z unchanged. SpreadGapTest.
- **743 and 744: no code change.** An empty answer already counts as a
  failure, and a source shows as stopped working after 3 in a row, so a
  new source is quiet at first; the code for muted categories is
  consistent. Both need the test phone: checks E1 and E2 on Szept 781,
  with the d702466 run.
- Tests: 1,627 passing, picture tests and lint clean.

## 14 December 2026 (13:15) - Commit authorship

- What: commits from cloud sessions are now authored with the owner's GitHub
  noreply identity, and messages no longer carry Co-Authored-By or session
  lines. The README says once, under Licence, that Whisper is developed with
  AI coding assistance. Rule in CLAUDE.md and HANDOVER.
- Why: keep vendor mentions out of the public history while still saying
  plainly how the app is made. Earlier commits keep their author (no
  history rewrite).

## 14 December 2026 (12:15) - d702466 APK attached for the test phone

- What: no code changes. Read the home-server handoff (776, closes 753):
  on 5c963cb, Block B overnight passed (deep Doze from 16:38, syncs every
  2–6 h, all 10 Sync history rows ok, longest run 85 s, no crashes) and the
  #614 clean-up passed (switched-off feeds down to their saved article).
  Rebuilt d702466 from its commit (`assemblePreview` in a worktree), checked
  the release-key signature and attached it to 772 through Szept /drop: the
  first real upload this way (773).
- The full-text queue ("N for the next runs") grew 1738 → 2499 overnight
  on the OnePlus while each run fetched 37–49. Not a backlog: only unread
  articles from the last 2 days are queued (FULL_TEXT_WINDOW_MS), and ~1,600
  arrived in 19 h from 124 feeds. Only the wording overstates it (777).

## 13 December 2026 (23:00) - New cloud session set up

- What: no code changes. Szept upload key checked (774 step 3: 400, key
  accepted); the release key was uploaded again (SHA-256 starts
  d45452456c89, as scripts/preview.sh expects) and keystore.properties points
  at it; `./gradlew :app:compileDebugKotlin` passes. Szept 740 now waits on
  772 and 771 instead of 7af124b.
- Note: the Bash tool's shell doesn't read /etc/profile.d, so ANDROID_HOME is
  unset there; local.properties and preview.sh's default cover it.
- Next: the owner's 772 results and diagnostics; the Pixel ADB run (771),
  Monday morning.

## 13 December 2026 (late night) - Preview d702466: the six small fixes for 1.0.8

The owner chose to fix the remaining small bugs before releasing 1.0.8 next
weekend, rather than release now.

- **Statistics count only what reached the screen** (761). The per-source
  list counted every article with a read time, and mark all read and reads
  from a sync server set one too: a source showed 1,328 seen against 620 in
  all. It now counts articles with time on screen or an open. What Whisper
  learns still counts them all, as before.
- **The panel syncs on a cold start only when the feed is stale** (762). The
  launcher recreates the panel on every start, and each made a server call:
  ten restarts in six minutes, ten calls. It now uses the rule the app uses
  when opened (one interval, at least 15 minutes). Syncs cut short by a
  force-stop said "running" for ever; from the next start they say
  "interrupted: app stopped". Their end stays empty, so the cut-off and
  resume rules, which look only at runs that ended, are unchanged.
- **Switch rows are one toggleable control** (763). Role and spoken state
  were already set, but Android reported the rows as not checkable. The row
  is now `toggleable`, and the switch inside it no longer takes taps of its
  own; the source editor's and sort sheet's rows had two targets until now.
- **Breaking-news alerts ask for notifications** (757). Switching them on
  asks Android (13 and later). While on with notifications off, a card says
  so and opens Android's notification page; it is checked again on every
  return to the screen. Three strings in ten languages.
- **Small fixes** (758): the switch-off copy says articles go after a day;
  a shorter "Help translate" line; the package name on About breaks at its
  dots; card summaries lose tab and space runs; Diagnostics counts sources
  kept out of All.
- **A flaky test** (770): SourceRemovalTest's undo started a sync after the
  test ended and broke the next one; the test now waits for it.

The first preview-script run failed only on the icon index (the new card's
gear icon); regenerated. 1,618 tests pass. Preview d702466, build test 772,
docs/ADB_PLAN_d702466.md (replaces f841866's).

## 13 December 2026 (night) - Preview f841866: search keeps the chips

The owner's build test of 708f6ce passed T1–T4 (768) with one note: with a
search open, switching chips showed "Nothing matches" before the results
came. Two causes, both from making search follow the chip (764): the search
no-results message didn't wait for the chip's rows to load, and it took the
place of the header, so the chip row disappeared and only "Search all
categories" led back. Now it waits for the load and sits under the header,
in the app and the launcher panel. The wait itself remains (a search loads
every article of the chip), so the ADB plan measures it.

One preview-script run failed on a leak from SourceRemovalTest (an undo that
starts a sync after its test ends); the rerun passed, 1607 tests. Filed as
770. Preview f841866, build test 769, docs/ADB_PLAN_f841866.md.

## 13 December 2026 (late evening) - Preview 708f6ce: every source in A–Z, search follows the chip

The owner chose to fix all of the Pixel run's feed bugs in 1.0.8 (767).

- **Sort by Source or Title lists every source** (765). Those sorts kept
  the newest-500 window, which with 127 sources reaches back a few hours. Now
  each source's newest 10 are added (NAMED_SORT_PER_SOURCE, at most 1,270
  extra rows with 127 sources). The cut-off is worked out once per source in
  SQL without window functions, which Android 8 to 10's SQLite lacks; date
  order keeps the plain window.
- **A search follows the selected chip** (764, the owner's choice). It used
  to search everything while the chip stayed lit, so a Misc article showed
  under every chip. The reason it ignored the chip, an article seeming gone
  because it's filed elsewhere, is met by a "Search all categories" button
  on the no-results message (ten languages). With no chip it still covers
  every source, those kept out of All included.
- **No empty-state flash on a chip switch** (759, 760): the "still loading"
  check now also covers rows that have arrived while their frame is built,
  in the app and the launcher panel, and the search no-results message waits
  for the same.

NamedSortWindowTest (6) covers the window and the chip search. Preview
708f6ce with docs/ADB_PLAN_708f6ce.md.

## 13 December 2026 (evening) - Pixel run of 7af124b

The laptop session ran ADB_PLAN_7af124b on the owner's Pixel (handoff Szept
766): every step it could run passed, no crashes, and the numbers improved
on 50ecf09 (warm start 72 ms from 100, idle memory 226–237 MB from 349,
scrolling P99 during a sync 7–8 ms from 14). Seven new items (759–765).

Two causes found here. The empty-state flash on a chip switch (759, and 760
during a sync) comes from Saturday's chip fix (745): when the chip's rows
arrive, the screen still draws the previous, empty frame while the new one
is built, and the "still loading" check only looks at the state, not the
frame. Sort by Source missing quiet sources (765) is the 500-row window
being cut before the sort; that window dates from 8 November, so 1.0.7 has
it too. Whether to cut one more preview for the first is the owner's call
(767).

## 13 December 2026 - Test phone on 5c963cb; Pixel plan extended

The test phone's handoff (Szept 753): overnight background syncs ran on time
on 112631d; under simulated Doze one ran 70 min late, which is normal
Android behaviour. 5c963cb installed over 112631d with every count kept
(database 33 → 34) and passed its plan apart from the FreshRSS steps (no
account there). Two new items: breaking-news alerts can be on with
notifications denied and nothing says so (757), and four small polish
points (758). Memory during a sync looked higher than on 112631d but the
scroll pattern differed, so ADB_PLAN_7af124b now measures it the same way
each time (Block C) and checks the polish points on the Pixel (A9).

## 12 December 2026 (afternoon, later) - FreshRSS branch merged for 1.0.8

The home-server session's checks of 8ca09fe on the test phone all passed
(Szept 725, handoff 737): matching on Wi-Fi and metered, the hide rule
(filtered item kept out, unfiltered controls in), and the sync-server notes
and delete prompt. The owner picked "in 1.0.8" (734), so
`feature/freshrss-matching` is merged into main: database 33 → 34 needed no
renumbering. The only conflict was this log; the account-page sentence is
the branch's (727). Full suite 1589 passed, lint clean.

Open from the handoff: the full match spends about 3 MB per Wi-Fi run
catching up with nothing matched (a cap, or stop after a page matches
nothing?); the phone stores "http only" test feeds as https, so only one of
them really tests 712.

Preview **5c963cb**, the 1.0.8 candidate, sent for the owner's Pixel (build
test Szept 738); repetitive checks in docs/ADB_PLAN_5c963cb.md (Sunday's
laptop run, 736).

## 12 December 2026 (afternoon) - "Help translate Whisper", and the 1.0.8 plan

The owner's call: ship all ten languages in 1.0.8 at once, because nobody
runs the previews and nobody will read the translations until a public
release does. So Weblate opens on release day (Szept 215), not before, and
the release itself says where to fix them.

- **About → Contact has a "Help translate Whisper" row** (Szept 570), with
  the pencil icon (the set has no translate symbol), opening
  hosted.weblate.org/projects/whisper. Written in all ten languages so it
  never falls back to English. TranslateLinkTest checks every language has
  both lines, since TranslationCoverageTest allows a few strings missing.
  docs/ICONS.md lists the new icon use. Full suite 1573 passed, lint clean.
- **Preview bd5f59b** sent for the owner's Pixel (main, with 701, 711, 712
  part 1, 721 and 570 since 112631d). Repetitive checks in
  docs/ADB_PLAN_bd5f59b.md; it must never be installed over 8ca09fe.
- **Plan:** FreshRSS branch into 1.0.8 if the test phone passes (Szept 734),
  What's new card in 1.0.9 (404). HANDOVER now opens with which build is on
  which device.

## 12 December 2026 - A feed fetch has an end (Szept 721, GitHub #33)

The GitHub #33 user's sync history had a background sync at "feeds 22363s"
and, that morning, one feed (Retro Handhelds) taking 518 s, in a run that
went to 539 s against its own 480.

- **A slow-trickling server held a fetch open with no limit.** The feed
  clients had a 10 s read timeout and nothing for the whole call, so a
  server that sends a little at a time never fails. Both (sync and adding a
  source) now have a three-minute total limit, `FEED_CALL_TIMEOUT_S`. That is
  three minutes, not one, because the largest feed takes up to 135 s in the
  background on mobile data.
- **The run's time limit could not stop a fetch under way.** `execute()`
  blocks and does not hear coroutine cancellation, which is why a run passed
  its eight minutes. `executeCancellably` cancels the call when the waiting
  coroutine is cancelled, and keeps the cancelled call's socket error inside,
  so the run ends as stopped and not as a failed feed.
- **The six hours were mostly sleep.** 15:06:43 + 22,364 s is 21:19:27, the
  moment the reader opened the app (21:19:19), and the battery fell 99 → 91 %
  over six hours, the usual idle drain. The time limit counts only awake
  time; the step times count all of it. A run Android stops now says so as
  the eight-minute line already did: "phone asleep for N min of it".
- **Tests:** FeedCallLimitTest (a local server trickling headers: a fetch
  stops within 0.6 s of its 0.5 s limit, where the old code ran on 8.4 s; the
  feed client has the limit; the limit ends a trickle) and StoppedRunSleepTest.
  Full suite 1571 passed.
- **Still open:** why Android left a frozen run in place for six hours and
  ran no other sync to the end from 13:18 to 21:19. To check on a device in
  the next preview: the history line of a run stopped after a long sleep.

## 4 December 2026 (evening) - Feed stuck during a sync; launcher page in the old language

The owner's notes, Szept 624, app in Polish: the main feed sat on
"Aktualizowanie…" with "Nic nie przyszło" while the launcher page had
articles, and loaded a few seconds later; the launcher page was in English.

- **The feed starved during a sync.** The feed reloads when Article or Feeds
  change, and used `mapLatest`, which cancels the load under way when a newer
  change arrives. A sync changes those tables every few hundred ms, and a
  load from 21,000 articles takes longer, so no load finished until the sync
  went quiet. Now `loadOnChange`: a load under way is always finished, and
  changes during it become one more load. LoadOnChangeTest fails on the old
  code and passes on the new. FeedReloadTest had the old rule written into
  it and now checks the new one. Probably also behind Szept 623's slow
  first load.
- **Launcher page language.** The page is drawn in a context made once,
  when the launcher connects, so a per-app language set afterwards never
  reached it (the 3 December fix only covered the moment of connecting).
  `AppLocales.current` asks Android for the per-app language each time the
  page resumes or opens and redraws in it. OverlayLanguageTest covers a
  language changed after the page was made, and following the phone when
  none is set.

Preview 5b5df7a sent. The checklist is now two Szept items, A (Szept 622) and B
(Szept 625): Szept had cut the single list at step 25 of 38.

## 4 December 2026 - Removing sources, and labels that fit in every language

The owner, before deciding on 1.0.8: test the new database, deleting and
switching off sources, and make sure no translation is cut off.

- **Bug found: deleting several sources lost their saved articles.** One
  source at a time keeps what was saved (the row stays, marked removed);
  selecting several and deleting, or "remove duplicate copies", deleted the
  rows outright and the cascade took saved articles with them. Both now go
  through one rule (`SourcesRepository.removeSource`), and the bulk undo
  unmarks a kept row instead of adding a second copy.
- **SourceRemovalTest** (7 tests, real in-memory database): deleted with
  nothing saved goes at once; deleted with saved or pinned keeps those and is
  listed nowhere; bulk delete follows the same rule; bulk undo gives no
  duplicate; the day-old purge leaves a deleted source's saved articles
  alone; a switched-off source keeps pinned ones; switching off and on sets
  and clears the time.
- **LabelsFitTest**: draws the glance row (every weather label, sunset and
  sunrise, "Set location", read today, a long place name) and every choice
  row in all ten languages at normal and 130% text, and fails on any label
  that ends in "…". The first run found the glance chips cut "Set location"
  even in English, and most longer weather words elsewhere. Fixes: glance
  labels now shrink to fit like the choice buttons (shared `FittedText`;
  floors 8 sp for labels, 11 sp for the large value), and nine phrases were
  shortened to what forecasts in those languages say: pl Przejaśnienia /
  Ustaw miejsce, es Nubes y claros / Elegir lugar, pt-PT Definir local, it
  Poco nuvoloso / Scegli il luogo, ru Малооблачно, pt-BR Poucas nuvens.
  Now 20 of 20 pass. Covers those two parts of the screen only; the rest
  is checked on the phone.

Preview a8f2254 sent; it replaces 2ca59b7 (Szept 622 tests it, 14 steps).

## 4 December 2026 - "Nothing came back" after reading an article

The owner opened an article, went back, and the feed said "Nothing came back"
for about four seconds before filling again (diagnostics 16:36, build
1f4c7f4). The log shows Android made a new MainActivity on the way back, so
the feed started from the empty list its state begins with and reloaded
21,000 articles. That empty starting list looked the same as an empty feed.
`ArticleListState.loaded` now tells them apart: until the first list arrives,
the app and the launcher panel show the header and nothing else, and the
splash waits for the load rather than for a non-empty list. Why the screen
was rebuilt at all, and why the load takes seconds, is Szept 623.
Preview 2ca59b7 sent; it replaces f9ab120 (Szept 622 now tests it).

French sun labels in full, "Coucher du soleil" / "Lever du soleil" (owner said
Yes to Szept 620). One character over the short-label check, so it is a
named exception there; not in a preview yet.

## 4 December 2026 - Full-text runs that hit no network; switched-off sources

**Szept 613, a run that fails everything in seconds.** The diagnostics
showed a run failing all 50 pages in under a second, each spending one of
its three tries. Now a failure with no HTTP answer (timeout, refused or
dropped connection) is held, not written. Any page that answers proves the
connection works and the held failures are written down. If five different
sites in a row give no answer, the fault is Whisper's connection: the run
stops and none of those pages loses a try. One dead site is one site,
however many of its pages fail (`NoAnswerStreak`). The fetch log says
"left for later, no site answering", and a run that fetched nothing is no
longer called "ok".

**Szept 614, switched-off sources.** The owner: purge after 24 hours; a
deleted source goes at once, statistics too.
- New `Feeds.disabledAt` (migration 32 → 33). Switching off stamps it;
  paths that change `isEnabled` directly are stamped on the next sync, so
  the purge comes 24 hours plus up to one sync interval after switching off.
- Each sync deletes the unsaved, unpinned articles (and their full-text
  files) of sources off for a day. Saved and pinned ones stay. "Hide
  source" from an article switches the source off, so it is purged too.
- Deleting already removed articles at once (cascade). Now its row in
  Statistics' top sources goes too. The daily and hourly reading totals
  have no per-source split, so they keep what was read.
- Diagnostics: "Unread" counts only sources that are on, which is why it
  was 446 below the storage line's total; the label now says so. Fetch
  times from another day show the date.

**Preview f9ab120** sent (Szept 622): 0d9686f plus 613 and 614; it replaces
0d9686f (621 cancelled). Language tests 615, 616 and 618 run on it.

## 4 December 2026 - Ukrainian and Russian

The owner picked these from Europe's ten biggest languages (Szept 617).
Informal ти / ты, matching Polish's ty. 774 strings each, glossaries
uk.csv and ru.csv, one choice-buttons picture each (both fit; the longer
labels, "У застосунку" and "В приложении", shrink a little as designed).

- **Plurals:** both have four forms (one, few, many, other) and "one" also
  covers 21, 31 and so on, so every "one" form shows its number, as in Polish.
  Written by hand; the merge script only fills "many" for Romance languages.
- **Gender:** past-tense verbs about the reader ("you read", "you saved")
  would have to pick masculine or feminine in both languages, so sentences
  are worded round them ("прочитане", "збережене тобою").
- **Words:** an RSS feed is канал and the main screen стрічка / лента, so the
  two never share a word. Russian calls the reader читалка (also used for
  "another reader app"); Ukrainian uses застосунок for app, not додаток.
- **Test fix, not an app fix:** the new library test expected "Сполучене
  Королівство"; Android names the UK "Велика Британія", which is what users
  see, so the test now says that.
- **First native-speaker fix (same day):** a friend of the owner's checking
  the Ukrainian sheet caught the glance labels. Bare «Захід» / «Схід» also
  mean west / east, and next to a time like 16:30 they read as a compass
  point. Now «Захід сонця» / «Схід сонця», marked in the file as corrected by
  a person so they are never overwritten; they fit (German's longer
  Sonnenuntergang already did).
- **Polish, same fault:** bare "Zachód" / "Wschód" also mean west / east, so
  the owner had them written in full ("Zachód słońca" / "Wschód słońca").
  Every other language checked: only French has the same trap ("Coucher" /
  "Lever" alone read as bedtime / getting up), left for the owner to decide.
- **Previews today:** 0f421a9 (es, pt-PT, de; Szept 615), dacb8f4 (pt-BR, it;
  616), 1f4c7f4 (uk, ru; 618), 0d9686f (the sunset/sunrise fix; 621). Each
  contains the ones before, so 0d9686f alone covers all four test items.
  Full review sheets of every uk/ru string went to the owner's friend
  (Szept 619); French "Coucher" / "Lever" waits on the owner (620).
- The sync server's list of "uncategorised" folder names already had both.

## 4 December 2026 - Portuguese (Brazil) and Italian

Owner asked to keep going with languages; these two were next on the list.
Same method and safeguards as below: 774 strings each, glossaries pt-BR.csv
and it.csv, one choice-buttons picture each (both fit).

- **Portuguese (Brazil):** informal você, Brazilian words (tela, celular,
  arquivo, Configurações, baixar), “ ” quotes. Font is Letra, because Fonte
  would clash with fonte (a source). Same "one covers zero" plural rule as
  Portugal, so every "one" form shows its number.
- **Italian:** informal tu, « » quotes, typographic apostrophes (nothing to
  escape). RSS feed stays feed; the main screen is notizie. The short-label
  test caught two: Disclaimer is Avvertenze, Asking… is Verifica….
- Both ship in one preview with Spanish, Portuguese (Portugal) and German.

## 4 December 2026 - Spanish, Portuguese (Portugal) and German

The owner asked for all three at once, informal throughout (tú, tu, du).
Each is 774 strings in English order with a glossary in `docs/translations/`
(es.csv, pt-PT.csv, de.csv), built from fragments by a merge script that
checks every name is present once and copies "other" into "many" for the
languages that have it (Spanish, Portuguese).

- **What the safeguards caught:** the short-label test flagged six labels
  too long for their space (Spanish "Información de la compilación",
  Portuguese "Tipo de letra", German "Jetzt synchronisieren" and others), all
  shortened. Lint flagged eight Portuguese "one" plurals with no number: in
  Portuguese "one" also covers zero, so each now shows the number.
- **pt-rPT:** aapt2 refuses "pt-PT" in `localeFilters`; it takes the folder's
  own spelling, "pt-rPT". TranslationCoverageTest now compares folder names
  as they are instead of rewriting them.
- **Pictures:** one choice-buttons picture per language (Spanish, Portuguese,
  German); all fit at full size.
- Choices: Spanish and Portuguese call an RSS feed canal / feed and the main
  screen noticias / notícias; German keeps Feed for both, as German readers
  do. Portuguese uses European words (ecrã, telemóvel, ficheiro,
  Definições, transferir).

## 30 November 2026 - Library names translated; French narrow spaces

Owner approved the narrow no-break space (U+202F) before ; ? ! in French
(8 places; normal no-break space stays before :); Inter has the glyph in
all five weights, checked in the font files. Szept 575: library pack names
were English in French. Topics are now strings (39, plus Gulf States);
the 49 country packs are named by Android from their ISO code, so every
future language gets them free; packs sorted by the shown name with the
language's collation. Library suggestions now store the pack's slug, so
"Also in …" is named in the reader's language (old rows keep the English
name until the weekly refresh). Android names Turkey "Türkiye"; index.json
follows it so English and other languages agree. LibraryNamesTest: every
pack mapped, English names unchanged, French names and order.

## 30 November 2026 - French: test results (Szept 567)

All 7 steps passed on the Pixel; screenshots showed three faults. (1) The
layout names in the dialog and "Title" in the sort sheet stayed English:
FeedPreferences is built once, and StringSelectionPref read its labels then,
so a language switch while Whisper ran left them in the old language. Now
`entriesOf`, a lookup run each time (LanguageSwitchLabelsTest switches
en → fr mid-test). (2) The four text-size buttons cut off "Par défaut" and
"Très grande": now Petit / Moyen / Grand / Énorme, tested to 7 characters.
(3) A repeated block on the Licence page is a scrolling-screenshot stitch,
not the page (built once in LicensePage). The owner circled the space before
« ; » and « : »: correct French typography, kept. Library pack names are
still English (Szept item).

## 30 November 2026 - Weblate Libre approved

Alice (Weblate Care) approved the Libre plan at 16:22 (screenshot in
archive/screenshots). The trial deadline no longer matters; connecting it to
GitHub waits until a few languages are in (Szept 215). Polish moves to second:
the owner checks it himself, informal "ty" (Szept 568).

## 30 November 2026 - French, and the translation safeguards

Owner: translations next, French first, not waiting for Weblate (Szept 176
unblocked from 215). Written by Claude to a glossary
(`docs/translations/fr.csv`): fil for the app's feed, flux for an RSS feed,
"vous", typographic apostrophes, non-breaking spaces before : ; ? ! and inside
« ». All 734 strings and plurals; French plurals have one/many/other, and
lint caught two "one" lines without the number (French "one" covers 0 too).
New TranslationFormatTest: placeholders kept (checked by breaking one on
purpose), plural "other" present, short labels not over twice the English.
`localeFilters` en + fr, and `generateLocaleConfig` so Android 13+ offers
French in Whisper's own language setting. Found on the way: the English
"zero" plural of library_added never applies in English, so adding feeds
already followed said "Added 0 sources"; now its own string.

## 30 November 2026 - Feed library check (script and first run)

Owner: how often should the built-in list be checked? About monthly and
before each release. `scripts/library-check.py` fetches all 911 library
addresses as the app does and reports by pack (`out/library-check/`). Three
fixes after the first pass, each a false alarm it had raised: podcast feeds
over 4 MB read whole (48 MB cap), gzip undone when a server compresses
unasked (The Independent), bot-check pages and connection resets counted as
unknown, not moved or dead. Checked by hand: NYT Sports really empty, Top
Gear really 404. Result: 708 ok, 90 quiet, 80 unknown, 9 undated, 24 to
replace (11 dead, 6 moved, 2 http, 5 empty), Szept 565, before 1.0.8.
Monthly reminder Szept 566.

## 30 November 2026 - Sort order: each type starts its natural way round

Owner's note on test build a897dcb (Szept 561, 5 of 5 passed), screenshot
archive/screenshots/2026-11-30-1356-*: the sheet showed Date with "Oldest
first". One switch, `sortingAsc`, serves both rows, so Title A–Z carried over
as Date oldest first, and Date's newest first became Title Z–A. Picking a
different sort type now sets its natural direction (`defaultSortAsc`: Date
newest first, Title and Source A–Z); it can still be flipped. Applied with
Apply, like the rest of the sheet. `SortDefaultDirectionTest`, 2 tests.
The diagnostics with it (archive/files/2026-11-30-1354-*) show 65 of 1,888
pictures failing, 47 as "BitmapFactory returned a null bitmap": Szept 563.
Preview 218f47b sent (Szept 564). 1443 tests, lint and picture tests pass.

## 30 November 2026 - Compose BOM 2026.11.01 and compileSdk 37.1 (Szept 559)

The rest of Dependabot #24, without its Material 3 alpha. SDK platform 37.1
installed here (and added to `scripts/cloud-setup.sh`); `compileSdk` is now
37 with minor API level 1 in the app and the baseline-profile module (AGP's
`compileSdk { version = release(37) { minorApiLevel = 1 } }`). The BOM moves
to 2026.11.01 (Compose 1.13), which carries Material 3 1.5.0 stable, so the
pin ahead of the BOM is gone, as the old note said it would be. 1441 tests,
lint, and the picture tests with no change. F-Droid's build servers must find
platform 37.1: AGP downloads missing platforms where the SDK licences are
accepted, as on F-Droid's servers, and the F-Droid checks run on the release
commit before 1.0.8 as usual. `docs/BUILDING.md` asks for platform 37.1.
Preview a897dcb sent (Szept 561). 9043b80 (Szept 558) passed 5 of 5 first.

## 30 November 2026 - Dependabot #24-#28, applied by hand

Five Dependabot PRs this morning; taken here in one commit, as on 23 November,
after the full suite, picture tests and lint passed (1441, no picture changed):
- #26 AGP 9.5.2 → 9.5.3, #27 OkHttp 5.5.0 → 5.5.1: patch releases, as proposed.
- #25 MaterialKolor 2.1.1 → 5.0.1: compiles unchanged (`dynamicColorScheme`);
  wallpaper colours to be seen on the phone (Szept 558).
- #28 koin-ksp 1.3.1 → 2.3.1 failed (generated `KoinMeta` refers to a
  missing `meta`). Not taken: the annotations and the KSP compiler turned out
  to be unused (nothing is annotated; `KoinExperimentalAPI` is koin-core's), so
  both are removed instead. One code generator fewer per build.
- #24, the Compose BOM 2026.11.01 with Material 3 1.6.0-alpha01: not taken.
  The alpha is no release material, and the new BOM (Compose 1.13) needs
  compileSdk 37.1, which also has to exist on F-Droid's build servers; a task
  of its own (Szept 559). Material 3 itself moves from 1.5.0-rc01 to the
  stable **1.5.0**, still pinned ahead of the BOM.

Preview 9043b80 sent (Szept 558, replacing the untested d9b965c, Szept 557):
the start-up profile and these updates. 1441 tests, lint and picture tests pass.

## 30 November 2026 - Preview d9b965c: 1.0.7 with the start-up profile

The profile went onto main on 29 November but no preview had been sent.
Preview d9b965c (version 1.0.7 plus the profile, which the APK carries as
`assets/dexopt/baseline.prof`) sent; Szept 557. On a sideloaded install
Android compiles the profile in idle maintenance, so the speed-up shows
after a night on charge. 1441 tests, lint and picture tests pass.

## 29 November 2026 - README: live CI badge, donations at the end

The hand-kept "1441 tests passing" badge is now GitHub's live badge for the
Whisper CI workflow (unit tests and lint on every push to main; the last runs
were green). The Ko-fi and Sponsors buttons moved from the top to Support, so
a first visit sees the app before a request for money, and the version block
has its own "What's new" heading.

## 29 November 2026 - README made short; detail moved to docs/

Owner: clean, concise, to the point, with links for depth; and the line under
the last screenshot didn't match the picture above it. README 402 → 157
lines: intro, status and What's new, six phone screenshots and one tablet
with the "Why is this here?" line now under them, Highlights, Download (the
stores, the update check and the one-source rule), Privacy with a note on
Google Play's "may collect personal info" wording, Translations, a table of
links, Licence, Support. Moved word for word: the full feature list,
Principles and non-goals to `docs/FEATURES.md`; the Lawnchair page, its
setup and the overlay permission to `docs/LAUNCHER.md`; building, build
types, scripts, the start-up profile and how it is tested to
`docs/BUILDING.md`. `#privacy-and-terms` kept (the issue template links it).

## 29 November 2026 - README tidied, and kept with each release

Owner: the GitHub README must match each release. It still said 1.0.5
(version, status, test count, "no screenshot tests"). Now: Status at 1.0.7
with a "What's new in 1.0.7" list; the GitHub update check described (it
said Whisper could not check for updates); a repeated paragraph on store
keys removed; "Report a problem" where Export diagnostics now lives;
breaking-news notifications listed; Lawnchair's listing stated as done; the
scripts table complete (migrations, real-feed check, F-Droid tools) and the
start-up profile explained; Translations said plainly (English now, seven
languages planned for 1.0.8). `ReadmeInStepTest` fails on a version bump
until the README and CHANGELOG match; HANDOVER has the routine.

## 29 November 2026 - Users, a first look

Play Console export (archive/files/2026-11-29-play-installed-audience-*.csv):
installed audience 0 until 15 Oct, 11 at 1.0.5 (18 Oct), a jump from 16 to
26 on 25-26 Oct (just after Lawnchair accepted Whisper on 24 Oct), about 40
by early November, 56 on 27 Nov. By country: US 12, France 5, India 4,
Ireland 4 (two are the owner's), Germany 3, Nigeria 3, UAE, Iran, Russia,
UK 2 each, others 17. GitHub APK downloads, all releases: 384 (1.0.5: 237,
1.0.6: 60 in its week; counts every download, updates and Obtainium
included). F-Droid gives no figures to developers, but publishes anonymised weekly
server metrics (fdroid.gitlab.io/metrics; paths with 100+ hits per server per
week only). Whisper's APK requests, summed over http02-04: week of 12 Oct
432 (1.0.4), 19 Oct 762 (1.0.4 224, 1.0.5 538), 26 Oct 403, 9 Nov 209;
other weeks under the threshold. Screenshot views up to ~550 per server per
week in October, ~110-160 in November. Requests, not people (updates,
retries, mirrors all count), but F-Droid looks like Whisper's largest
channel. `scripts/fdroid/fdroid_metrics.py` prints the table.

## 29 November 2026 - Startup profile recorded (Szept 451, 177)

Recorded on the owner's Pixel 10 Pro (API 37) by the laptop's Claude, after
three script fixes below: `baseline-prof.txt` and `startup-prof.txt`, 45,619
rules each, in `app/src/main/generated/baselineProfiles/` (merged into main
for every build; the preview APK now carries `assets/dexopt/baseline.prof`).
Pushed by the laptop to the branch startup-profile-29nov (dfc378c), checked
here (only those two files, LF endings) and fast-forwarded onto main after the
full suite, picture tests, lint and a preview build passed.

| | Without profile | With profile |
|---|---|---|
| Start, time to first display (median of 10) | 243.2 ms | **199.0 ms** (-18%) |
| Slowest start | 296.9 ms | 216.0 ms |
| Scroll, frame CPU P50 / P95 / P99 (5 runs) | 4.4 / 8.1 / 11.5 ms | 4.4 / 7.6 / 10.6 ms |

Scrolling was already inside its frame budget (overruns negative); the gain
is start-up. Re-record before a big release. The suite failed on the laptop
(50 source-text tests) only because that clone checks out with CRLF
(`core.autocrlf=true`); a stray `"` in the PC's PATH broke a first run
(Szept 546, owner's). The recording command is `:app:generateBaselineProfile`
(with `mergeIntoMain` there is no Release variant of it); the comments in
`app/build.gradle.kts` and `baselineprofile/build.gradle.kts` said otherwise
and are fixed.

## 29 November 2026 - Startup profile script: through the welcome panes

First run of the recording on the owner's Pixel (Szept 451, from the laptop's
Claude): it struggled to add the starter feeds. The welcome is three panes
(Next, Next, Get started); `getThroughFirstRun` only looked for Get started,
found nothing on the first pane, and its later Skip then skipped the starter
feeds too, so every run sat on an empty feed waiting a minute. It now taps
Next until Get started shows. Compiles; only the phone can prove the journey.

Second run: the feeds went in, then `openAnArticle` died with a
StaleObjectException at the fling (the laptop's Claude found it in the
device log). The reader draws twice, headline then full text, and the page
grabbed before the second draw was gone by the fling. Every view is now
looked up again where it is used (`scrollable()`, `flingOnce`, up to 3
tries), and a stale one is skipped rather than fatal (`settled`); the feed
wait counts children the same way. `scrollFeed` and `openAnArticle` no
longer take a list held from earlier.

Third run: past the starter feeds, then stale on the tour's Skip (the pane
sliding in replaced the button between find and tap). Rather than one line
at a time, every tap now goes through `tapFound` / `tap`: find, tap, and if
the view went stale find it again, up to 3 tries. No `click()` is left
outside it.

## 29 November 2026 - 1.0.7 built for release

Release commit 0ad9174 (version 1.0.7, build 8): the CHANGELOG section dated
(new things first, then fixes), Play notes `changelogs/8.txt` (457 of 500
characters). Full suite, picture tests and lint: 1,439 passing. Signed AAB and
APK built from that clean commit; both carry the release key (D4:54…B1:64),
versionCode 8, versionName 1.0.7 with no suffix.
SHA-256: `Whisper_1.0.7.apk` ad33b27a04920870963da9cb84bf0c41cb0c1583e6bb763f0669b62785965e7b;
`Whisper_1.0.7_release.aab` 47cc59a712bd454bd0df08e95c016d15ce793060734d4a886796f67489e38394.
F-Droid on 0ad9174: metadata updated to 1.0.7 / 8 / 0ad9174, `fdroid lint`
clean, `rewritemeta` no changes; `remove_signing_keys` and `scan_source` on a
fresh clone, 0 problems; keyless `assembleRelease` builds (unsigned, 1.0.7 /
8); `scan_binary`, 0 problems. (A fresh clone needs `local.properties` copied
in to find the SDK here; F-Droid's servers set their own.) No testing issues
reported by the owner between Wednesday and the freeze.
Play: uploaded and sent for review by the owner (release "8 (1.0.7)"; 1.0.6
replaced, as expected). GitHub: v1.0.7 published 17:23 by the owner; the tag
was created in the release form on 0ad9174, because this environment cannot
push tags (403). APK attached; GitHub's digest matches. F-Droid follows the
tag. Left: the Xperia's Play update once approved (Szept 491).

## 26 November 2026 - GitHub #21 and #22 answered

Two feature requests from one FreshRSS user, both about breaking news: a
configurable daily notification limit (#21) and breaking news for any chosen
category, decided per category (#22). Replied on both at the owner's request:
the current behaviour and why, a good idea, on the list, not in this
weekend's 1.0.7. Szept 508 and 509, to do with 262 as one batch; ROADMAP
*After 1.0.6*.

## 25 November 2026 - About: the Contact us intro paragraph removed

Owner, with a screenshot (archive/screenshots/2026-11-25-2053-*): the line
under "Contact us" looked lost on its own. It repeated what the three rows
say, and no other section has one. Removed (`about_contact_summary` gone);
the heading and the Email us row that Play's News policy asks for stay, and
`PlayNewsPolicyTest` still guards them. Into 1.0.7.
Preview 89590d0 sent (Szept 505). 1439 tests, lint and picture tests pass.
Owner's check: passed.

## 25 November 2026 - Category buttons: one at a time (GitHub #3, Szept 503)

Owner's decision: Chrizzle is right, one category at a time, no setting and
no long-press; if anyone asks for several again, they come back as an
option. Into this weekend's 1.0.7. `CategoryChipRow`: a tap selects only
that category (`chipTapped`), tapping it again is All, and the row scrolls a
chosen chip into view if it is not wholly on screen. Several saved before
the change read as All (`oneCategory`, in the row and in
`ArticleListViewModel`), not whichever came first. Same row on the launcher
page. The tour already said "one subject at a time". Play notes updated
(changelogs/8.txt). `CategoryOneAtATimeTest`, 5 tests.
Preview 92bbda1 sent (Szept 504). 1439 tests, lint and picture tests pass.
Owner's test: 7 of 7 passed, in the app and on the launcher page. In 1.0.7.

## 25 November 2026 - F-Droid checks on the 1.0.7 candidate

fdroidserver 2.4.6 in a scratchpad venv, on main at 3892171 (what 1.0.7 will
be, bar the version bump). `fdroid lint` on the metadata with fdroiddata's
117 categories: clean. `fdroid rewritemeta`: no changes. On a fresh clone,
`remove_signing_keys` then `scan_source`: 0 problems. The stripped copy built
without keys (`assembleRelease`, as F-Droid does; the step not done for 1.0.6):
builds. `scan_binary` on that APK: 0 problems. Repeat after the version bump
on Sunday only if the bump touches more than the version lines.

GitHub #3 (Chrizzle, 25 November): confirmed he wants one category at a time,
and that a selected category can sit off the end of the row. Szept 503
(decide, 5 December): tap and long-press, or a setting; aim 1.0.8. It
replaces 415, cancelled by accident.

## 25 November 2026 - Mosaic: sync anchors on the tile being looked at (Szept 499)

Owner's test of 6bb282e: Cards fine, Mosaic still a card out, both ways
(screenshots archive/screenshots/2026-11-25-1950-* and -1951-*). The place was
the first article in list order, which in Mosaic was often a tile in the
other lane with a few pixels left on screen; the other surface showed that
sliver and everything below a card out. `placeOf` now takes the highest
article with at least half of it on screen (left one when two are level).
Left as is: the two surfaces pair Mosaic tiles differently (the panel is
10 dp narrower each side and levels its own lanes), so the anchored tile is
at the same height but its neighbours can differ; an idea in Szept (501).
`FeedPlaceTest`, 10 tests. Preview 720afc0 sent (Szept 500, replacing 499).
1434 tests, lint and picture tests pass.

Owner's test of 720afc0: good enough for what it is for and for the few who
use the launcher page; it ships in 1.0.7. Mosaic is sometimes a line out, and
after a layout change the place only syncs once the reader scrolls (a place
is recorded when a scroll ends). Fine-tuning left for later (Szept 502).

## 25 November 2026 - Sync lands on the same pixel, not a card out (Szept 483, T5)

Owner's test of dc4e5bb: 9 of 10. The sync worked but the article landed
almost a card lower than it had been, both ways (screenshots in
archive/screenshots/2026-11-25-1908-*). Three causes. (1) Only the article was
recorded, not where on screen it sat, so it was put at the very top. (2) Its
place in the other list was found by counting items, and the two surfaces do
not hold the same items above the articles. (3) Tapping an article on the
panel recorded that article at the top, over the place the reader had
stopped at. Now a mark carries the article's offset in pixels; the other
surface jumps to a first guess, waits for the layout to catch up, finds the
article by its key and scrolls it to the same offset. A surface records
nothing while it is being placed (its own jump had been recorded as the
reader stopping there, which cancelled the placing half-way), and the panel
no longer records on a tap. The same spot within 2 px is no news.
`FeedPlaceTest`, 9 tests: two lists with different items above the articles,
stopped part-way through a card, land on the same pixel both ways.
T6's brief blank was the feed finding its place (at most 0.6 s), as designed.
Preview 6bb282e sent (Szept 499). 1433 tests, lint and picture tests pass.

## 25 November 2026 - The app's feed and the launcher panel keep one place (Szept 481)

Owner: sync the scroll positions; agreed as sync on arrival, not live.
`FeedPlace` (in memory; the panel and the app share Whisper's process) holds
the newest mark: the article tapped on the panel, or where the reader stopped
scrolling on either surface (the first article on screen, or the top while
the header shows; day headings passed over). `SyncFeedPlace`, in both
`ArticleListPage` and the panel's `FeedScaffold`, records its own marks and
takes the other surface's newest one once, as soon as it holds that article.
Only the surface being looked at is scrolled by a finger, so the other never
moves under one; the same article recorded again changes nothing, so a
surface catching up does not bounce the other. Off for search and Saved in
the app. An article the other feed does not hold (a chip, hide-read) leaves
it where it is. Replaces 2f542f3's one-way `PanelReturnAnchor`; opening the
app from its icon now also takes the panel's place, which is the point.
`FeedPlaceTest`, 6 tests, two lists syncing both ways among them.

Preview d851be3 sent (Szept 482, replacing the untested 2f542f3, Szept 480).
1430 tests, lint and picture tests pass.

Owner: it must be smooth, not jerky. A freshly opened app feed drew at the
top while its articles loaded and then jumped; `SyncFeedPlace` now reports
while a feed is still on its way to the other surface's place, and the app
keeps its feed out of sight (alpha 0) until it is there, for 600 ms at most
(`PLACE_WAIT_MS`). Not done on the panel yet: whether Lawnchair lets it move
while closed is for the device to show. Two more tests in `FeedPlaceTest`.
Preview dc4e5bb sent (Szept 483, replacing the untested d851be3, Szept 482).
1432 tests, lint and picture tests pass.

## 25 November 2026 - Back from the panel lands on the article read (Szept 479)

Owner's quick test of af8ac5f, with screenshots: from the launcher page, an
article and then Back landed on the app's feed at the top, which then
refreshed ("Updating…"), so newer articles showed instead of the one just
read. The app's feed starts fresh, and the panel and the app do not share a
scroll position. The panel runs in Whisper's process, so it now leaves the
opened article's id in `PanelReturnAnchor`, and the app's feed scrolls to it
once it is in the list (`AnchorFeedOnPanelReturn`, waiting past the first
empty list a fresh feed starts with). Same for Reader, In-app and Browser.
Dropped when the feed does not hold it (a chip or hide-read), and forgotten
when the app is opened from its icon. The refresh that follows adds articles
above without moving it, because the list keeps its place by article.
`PanelReturnAnchorTest`, 4 tests.

Preview 2f542f3 sent (Szept 480, replacing the untested af8ac5f, Szept 478).
1428 tests, lint and picture tests pass.

## 25 November 2026 - No flash of the feed on the way to the tab (Szept 477)

Owner's test of bc0ba74: the feed sometimes showed for a moment before the
tab or browser. bc0ba74 started the app first, which drew its feed, looked the
link up and only then opened the page. Now the panel starts both in one go
(`PendingIntent.getActivities`, with the same background-start opt-in as the
single launch): `MainActivity` beneath, the page on top. Only the top one is
created; the feed is built when the reader closes the page. The panel has the
link already, so the database lookup and the hand-off to `MainActivity` from
bc0ba74 are gone; `MainActivity.underTabIntent` only marks the feed so it
shows no splash. The read timer starts in the panel again and the feed's
resume settles it. `openOutside` builds its intent in `outsideViewIntent`.
`PanelOutsideTest` rewritten, 3 tests (Robolectric sees both starts, in order).
Preview af8ac5f sent (Szept 478). 1424 tests, lint and picture tests pass.

## 25 November 2026 - In-app and Browser from the panel close onto Whisper's feed (Szept 474)

Same idea as the reader fix the day before. From the launcher panel, the tab
or the browser was opened by the panel itself, on top of Lawnchair, so closing
it landed on the home screen Lawnchair had snapped to. The panel now starts
`MainActivity` with the article's id and the mode (`outsideIntent`), and the
activity opens the tab or browser itself on resume. A Custom Tab opened by an
activity belongs to that activity's task, so X or Back returns to Whisper's
feed; the browser app is its own task and usually returns to its caller.
The link is read from the database, never from the intent: the activity is
exported, so only an article already in the feed can be opened this way. Not
repeated when the activity is recreated from Recents; no splash on the way;
the read timer starts after the previous trip is settled. `PanelOutsideTest`,
3 tests.

Preview bc0ba74 sent (Szept 476). 1424 tests, lint and picture tests pass.
Owner's test (25 November): 7 of 7 passed. Sometimes the feed shows for a
moment before the tab or browser opens; a cleaner launch is Szept 477.

## 24 November 2026 - Back from a panel article goes to Whisper's feed (Szept 470)

Owner's test on the Pixel 10: Reader opened from the launcher panel, then
Back, lands on the home screen; after visiting Settings first it returned to
the app's feed. The cause was ours as much as Lawnchair's: `ArticlePage`,
opened on its own, finished the activity on Back to return to the panel, but
the panel is gone by then (Lawnchair snaps home when it resumes). Back now
goes to Whisper's feed: the one beneath when there is one, otherwise a fresh
feed in the article's place (`backFromLoneArticle`). The real fix (reading
inside the panel) and In-app/Browser (Lawnchair's side) stay on Szept 470.
`LoneArticleBackTest`, 2 tests. Test build d6c6eb9 (Szept 471): 5 of 5 passed.

Preview 32d2b16 sent (Szept 472). 1420 tests, lint and picture tests pass.

Owner's test of 32d2b16: Reader from the panel now returns to the app's feed
(no swipe back to the panel, which is acceptable); In-app and Browser
unchanged as expected. New: opening the next article from the panel flashed
the previous one first. One `ArticleViewModel` serves every article, and its
state still held the last article until the database flow caught up; inside
the app the slide hid it. `ArticlePage` now shows state only when it belongs
to the article asked for (`ifFor`). One more test in `LoneArticleBackTest`.
Preview ff68716 sent (Szept 473); 1421 tests, lint and picture tests pass.
Owner's test of ff68716 (25 November): 4 of 4 passed, both from the launcher
page and in the app.

## 24 November 2026 - A source can opt out of full articles (Szept 463)

Owner's note on test build da08e45: with Settings → Fetching → "Fetch full
articles for every feed" on, each source's own switch was greyed out, so one
source could not be left out. New column `Feeds.fullTextOff` (database 32,
`MIGRATION_31_32`, default 0). The switch now shows what the source actually
does (`Feed.fetchesFullText`) and always works: off with the global switch on
records the opt-out, off with it off just clears the source's own choice
(`Feed.withFullText`), so the two flags are never both set. Sync and the
prefetch query honour it; saved articles are still fetched. The
`ArticleIdWithLink` view needs no change because an opted-out source never has
`fullTextByDefault`. The bulk action on the Sources list follows the same
rule. OPML backups write `whisperFullText="false"` for an opt-out. Summary
text: "On for every feed in Settings. Switch off to leave this source out."
`FullTextOptOutTest`, 3 tests; the migration test covers 31 → 32.

Test build da08e45 (Szept 463): 7 of 8 passed. T8 (launcher page: closing the
tab lands on the home screen, not the panel) is the known limitation,
ROADMAP item 10.

Preview d6c6eb9 sent (Szept 471). 1418 tests, lint and picture tests pass.

## 24 November 2026 - Open articles with: In-app (Custom Tabs, Szept 461)

Owner's choice: three choices, not Browser changed. New mode `tab`
(`FeedPreferences.OPEN_MODE_TAB`) beside `reader` and `browser`, in Settings
→ Reading and per source; `browser` kept its meaning, so nobody's setting
changed. `Context.openOutside` opens a Custom Tab (androidx.browser, already a
dependency; title shown, share on, system colours) or, when no installed
browser offers Custom Tabs, the browser app as before, with the same scheme
allowlist as `launchView`. From the launcher page it starts a new task. The
manifest now queries for `CustomTabsService`, which Android 11 and later need
to see such a browser. The browser read timer counts tab trips as it counts
browser trips. On a source's page, Browser now has the arrow-out icon and
In-app the browser one. OPML backups keep `tab`. `InAppTabTest`, 6 tests
(Robolectric, with a fake Custom Tabs browser). Icon index regenerated.

Preview da08e45 sent (Szept 463, replacing the untested 9df8901, Szept 460):
In-app, Back to top in Mosaic and the feed anchor fix. 1415 tests, lint and
picture tests pass.

## 24 November 2026 - Back to top in Mosaic; Swetha's second email

Swetha confirmed she had used Reset in the Filters sheet, so 7254a64's fix
(Szept 447) is the cause she hit. She also found no Back to top arrow in
Mosaic. In the app's feed, ArticleListPage watched and scrolled only the
list; Mosaic scrolls the staggered grid, so the arrow never appeared there.
The launcher page's FeedScaffold already chose by container. Now both do,
and `rememberScrollingUp` reads the latest position function
(`rememberUpdatedState`): it had kept the first one, so a feed that changes
container would have kept watching the old one. `MosaicBackToTopTest` fails
on the old helper and passes now.

She clarified her first request: an in-app browser tab (Custom Tabs), not
the reader. Browser mode opens Chrome itself (`launchView`, a plain
ACTION_VIEW). Decision for the owner.

## 24 November 2026 - Next-preview batch (Szept 457, 437, 414)

**457, feed jumped back to an old article.** Found on Test build 9d14297:
open a source, back out, scroll to the top, go to Settings and back, and the
feed sat on the source's article again. The anchor that lands both edges of a
narrowing on the tapped article (`FocusAnchor.kt`) is kept in the view model
on purpose, and its LaunchedEffect ran again every time the feed came back
into composition. The change last applied is now saved with the screen's
state and not applied twice. `FocusAnchorOnceTest` (Robolectric, with
StateRestorationTester for the trip to Settings) fails on the old code with
exactly the owner's symptom and passes now. The launcher page shares the code.

**437, Play's edge-to-edge warnings: nothing of ours.** dexdump over the
9d14297 APK, retraced with its mapping: every call to
`Window.setStatusBarColor`, `setNavigationBarColor` and the cutout mode is in
androidx.activity (`EdgeToEdgeApi26/29/35`, i.e. `enableEdgeToEdge` itself)
or Compose (`Api28Impl`, dialogs). Our theme attributes (`statusBarColor`
and friends in `styles.xml`) are not API calls, so Play does not count them,
and they only act on Android 8 to 14, where the launcher page's window needs
its transparent bars. Left as they are; no device here to check those versions.

**414, chinanews blank areas: not reproduced.** The feed now links
www.chinanews.com.cn pages; the real-feed check over five of them (the app's
parser, clean-up, Readability and reader) gives full text, the one picture
and no flags. The reporter's m.chinanews.com link is a JavaScript shell and now
redirects in a loop. Needs the reporter to say whether it still happens.

Preview 9df8901 sent (Szept 460): 1407 tests, lint and picture tests pass.

## 24 November 2026 - "[IMG]" no longer shown as a card's summary (Szept 452)

The owner's "duplicate post" on Test build 7254a64 was two different
GSMArena articles sharing a photo. The real glitch: the review's card read
"[IMG]". GSMArena's review descriptions are only `<img alt="">` and an empty
paragraph. `HtmlToPlainTextConverter` (from Feeder) writes `[alt]` when a
document is only a picture, which suits xkcd, and made a blank alt "IMG".
Now a blank alt gives no text, so the card shows no summary line. Rome's
`"<image>"` fallback for image-only descriptions went too: Feeder used it to
steer opening, nothing in Whisper reads it, and it would have shown as text.
Articles stored with either marker lose it when their feed is parsed again;
the rest age out within the week. `ImageOnlySummaryTest`, 4 tests.

Preview 9d14297 sent (Szept 456): 1405 tests, lint and picture tests pass,
signed with the release key. Stored "[IMG]" summaries only clear when the
feed brings something new, since an unchanged feed is not parsed again.

This environment ("076") now has a setup script: it runs
`scripts/cloud-setup.sh` and copies `.github/ci/central-mirror.gradle.kts`
into `~/.gradle/init.d/`, so new sessions can build straight away. The reply
to Swetha was recovered from the last session's transcript and is in Szept
449's notes, since `archive/` did not survive the container (Szept 455).

Szept's connector can now open attached files (`get_file`), so screenshots
on Szept items no longer need sending in the session.

## 24 November 2026 - Startup profile set up (board 66)

Whisper had only its libraries' baseline profiles. New `:baselineprofile`
module (com.android.test, Baseline Profile plugin 1.5.0, UiAutomator 2.4.1):
a generator that goes through a fresh install's first run (Get started, the
starter feeds, Skip the tour), waits for articles, scrolls the feed, opens
an article and the Filters sheet; and a benchmark of cold start and
scrolling, with and without the profile. The app gets the plugin
(`mergeIntoMain`, no generation during a build, so nothing needs a phone to
build) and profileinstaller, which applies the profile on installs outside
Play. The builds used for recording (`nonMinified*`, `benchmark*`) install
as `com.nyancatlabs.whisper.profile`, so recording can never replace or
wipe the preview or the Play app on the same phone; signed with the release
key when `keystore.properties` exists, otherwise the debug key (checked
both). No emulator here (no `/dev/kvm`), so the journeys are untried on a
device: the first recording on the Pixel will show whether the selectors
hold. 1,401 tests, lint and the preview build pass.

## 24 November 2026 - CI mirror, issue templates, Fade fix; preview 7254a64

**CI** reads Maven Central through Google's mirror (`.github/ci/`, copied
into `~/.gradle/init.d` by the workflow), after runs 558 and 567 failed on
429s; run 569 green. **Issue templates** are Whisper's own (Neo Feed's
tracker, Telegram, Matrix and Weblate links gone). **A reader's email**
(archive/files, 24 November): on 1.0.6 "Articles you've read: Fade" kept
going back to Keep. One cause found and fixed: the filter sheet's Reset set
it to the default; `readVisibilityAfterReset` now undoes only the sheet's
Hide. Three new tests, 1,401 passing. Whether that is her only cause waits
on her answer (Szept 447). `scripts/preview.sh` now takes a 7-character
hash, as the build stamps it: git's plain `--short` had grown to 8 and the
script looked for an APK that didn't exist. Preview 7254a64 sent for testing.

## 23 November 2026 - Second Dependabot round; 1.0.6 live on Play

Dependabot opened six more pull requests overnight. Applied 16 to 20:
AGP 9.5.2, Gradle 9.9.2 (distribution SHA-256 matches gradle.org),
Robolectric 4.18.1, Roborazzi 1.79.0, actions/setup-java 6.3.0 (commit
checked against the v6.3.0 tag). Full suite 1,398 passing, picture tests
and lint clean, signed release APK on the release key. Closed 15 with a
comment: the Compose BOM it offered brings Compose UI 1.14.0-alpha01, which
needs compileSdk 37.2, and Material 3 1.6.0-alpha01; Whisper ships stable
libraries only. Yesterday's five pull requests closed themselves once main
had their versions. CI on main is green again (run 560); the 429 on 222a699
was Maven Central throttling, not the code (Szept 419 keeps the CI fix open).

Play published 1.0.6 on 23 November. The Play Console still shows the 5
November trader-status notice; the declaration was sent on 8 November and
the owner will check it was approved (Szept 436).

## 22 November 2026 - Dependabot updates; Android SDK in the new container

**The five Dependabot updates** (pull requests 7 to 11, open since 9
November) went in by version number rather than by merging, because the
pull requests predate the picture-test (Roborazzi) lines and would have
removed them. AGP 9.5.1, Gradle 9.9.0, Kotlin 2.4.21 with KSP 2.3.14,
coroutines 1.11, serialization 1.13, the AndroidX group (Material 3
1.5.0-rc01, Room 2.8.5, WorkManager 2.12, DataStore 1.3, Navigation 2.10.2,
splash screen 1.2) and jsoup 1.24.1. The new wrapper jar matches gradle.org's
SHA-256. Full suite before and after: 1,398 passing, picture tests and lint
clean; the signed release APK carries the release key (d454…b164). AGP went
first on purpose: the startup profile's Baseline Profile plugin has to match
it. Dependabot was capped at five open pull requests, so it had stopped
suggesting anything new.

**New container.** No Android SDK and no `/dev/kvm`. The SDK is now in
`/opt/android-sdk` (command-line tools, platform-tools, build-tools 37;
Gradle fetched platform 37 itself). Maven Central answered 429 for some
large files from this network, Robolectric's android-all jars included, so
`~/.gradle/init.d/central-mirror.gradle.kts` (container only, not in the
repo) reads Central through Google's mirror, and points Robolectric there
too. Without KVM there is no emulator, so the startup profile will be
recorded on the owner's Pixel over USB (Szept 409).

**GitHub.** Nine issues had no reply, the oldest from 18 October. Replies
are drafted for the owner to post (Szept 413). The issue templates still
point at Neo Feed (Szept 411). A weekly Szept reminder now covers new
issues and pull requests.

## 22 November 2026 - Board numbers on Szept items (Szept 408)

The 19 open Szept items that started as review-board cards now carry
`legacy_ref` WH-i<nnn> (three digits, e.g. board 56 → WH-i056), so each
can be traced back to its card in the frozen sheet. The new Szept connector
has the field; the earlier session's didn't. App code unchanged.

## 22 November 2026 - Work moves from the review board to Szept

Owner's choice: Szept is Whisper's work board from now on; build tests are
one "Test build <hash>" item per preview (not one per step); the old review
sheet is frozen (banner, Add form hidden, version 13), not deleted. Every
open card already had its Szept item, so nothing needed importing; three
stale Szept test items closed (cards 112, 119, 129 were done). Full export
of the board's 188 records in `archive/board-files/2026-11-22-board-export/`.
CLAUDE.md, docs/HANDOVER.md (new *Work tracking*, current state refreshed)
and the last line of `scripts/preview.sh` updated. App code unchanged.

## 22 November 2026 - Weblate check

Libre hosting still pending; trial extended to 7 December, so nothing was
lost tonight. Found and fixed with the owner: both components said "GPL
v3.0 only" (one first set to LGPL by a slip, then corrected) and are now
GPL-3.0-or-later like the repo; App was 60 commits behind GitHub, updated
by rebase; App was unlocked though the plan says locked until the seven
translations land, so locked. Szept reminder moved to Saturday 28 November.

## 22 November 2026 - Release 1.0.6 (build 7)

Board read first: nothing open blocks the release (translations and the
startup profile are after 1.0.6; the Cyberspace photos were optional).
Version 1.0.6, build 7; CHANGELOG dated; Play notes in
`fastlane/.../changelogs/7.txt` (428 characters, under Play's 500). Full
suite, picture tests and lint: 1,398 passing. Signed AAB and APK built from
3a108b2 and checked: release key (SHA-256 d454…b164), versionCode 7. F-Droid
metadata points at 3a108b2. Not done: the fdroidserver checks, which need
fdroidserver installed in this new container (asked the owner). Still the
owner's: the Play upload and the GitHub release v1.0.6.
Play: uploaded and sent for review at 18:40; one warning, native debug
symbols (harmless, on the roadmap); supported devices unchanged.
GitHub: v1.0.6 published 18:42 by the owner, tag on 3a108b2, with
`Whisper_1.0.6.apk`; GitHub's digest matches the checksum in the notes.
F-Droid checks (fdroidserver 2.4.5, in a scratchpad venv): scanner on the
source at 3a108b2 (which also strips the signing config and the wrapper),
0 problems; scanner on the APK, clean. lint's 'News'/'Reading' category
warnings came from my bare local setup: both are in fdroiddata's list.
Not done: building the stripped copy. Card 131 (What's new card) added.

## 21 November 2026 - Card 130 for after 1.0.6

- Owner's screenshot of another reader's Settings (archive/screenshots
  2026-11-21-1044): search, groups, coloured icon circles. Today Whisper's
  top Settings is one group of seven, no search, one tint. Card 130 (Later)
  and ROADMAP: search first, then three groups, then one theme-role tint per
  group.

## 20 November 2026 - Release date set

- Owner: two days of heavy testing, release Sunday night, 22 November. Code
  freeze from Saturday evening. Szept 179 moved to 22 November with the
  split of work.

## 20 November 2026 - Card 129, preview 2caca82

- 127 and 128 closed (build 20 passed; Quartz recovered before its new
  wording could show, covered by the empty-feed sample).
- 129 (owner's screenshot 13:37): the Nyancat Labs mark on About was cut off
  at the top right: the art fills its square and the row crops to a circle.
  docs/ICONS.md found it at once (one file, one use). Rebuilt the 192 px
  webp from docs/brand/nyancat_labs/symbol_transparent_1024.png at 79% on
  the brand navy (10, 31, 74), so every drawn pixel is inside 90% of the
  circle's radius. Lossless, 11 KB.
- First preview made with scripts/preview.sh: 1398 pass in verify mode,
  signed with the release key. Board build 21.

## 20 November 2026 - Workflow tools

- Board (version 12): a search box over every card in every tab, finished
  ones too (words, or a number); and a 'Latest preview' line taken from the
  newest build's steps. Tried headless with sample cards before publishing.
- `scripts/preview.sh`: picture tests, unit tests and lint, assemblePreview,
  apksigner check against the release key's SHA-256, copy to out/preview.
- `scripts/diag-summary.py`: failing, empty and flaky feeds, slow and
  stopped syncs, and what changed since an earlier report. Tried on the
  19 and 20 November reports.
- `app/src/test/resources/feeds` + FeedFixturesTest: Darknet's trailing
  script, Quartz's empty feed, Cyberspace's Markdown, IT Security Guru's
  403. The Quartz body wasn't kept, so its sample is the shape the parser
  saw, said so in the README there.
- Picture tests: Roborazzi 1.77.0 (22 October), test-only, plus
  ui-test-junit4 and ui-test-manifest (debug only), and
  unitTests.isIncludeAndroidResources. PictureTest draws the icon sheet (all
  76), the sort button and the blocks-apps message light and dark;
  references in app/src/test/screenshots. A first draft that pictured my own
  copy of the Account page's layout was dropped: it tested nothing real.
  The sheet shows Phosphor's sort-ascending arrow points down: their
  convention, not a mix-up.
- Owned up: HANDOVER says no new icons without asking; ArrowsDownUp (127)
  was added on 'can we fix that?' without naming it first.
- 1398 pass in verify mode, lint clean. README badge and Building section,
  HANDOVER and ROADMAP updated.

## 20 November 2026 - Icon and image index

- Owner: keep track of where every asset is used, so changing one (the pin,
  say) means knowing all its places. `scripts/icon-index.py` writes
  `docs/ICONS.md`: 83 icons and 38 images, each with its file, its source
  and every file:line that uses it. IconIndexTest fails when the index and
  the code part ways (icons, images, and which files use each).
- Source check against @phosphor-icons/core 2.1.1, 1.4.9 and 1.4.1 (npm,
  unpacked in the scratchpad): 24 icons are exact Phosphor drawings (the
  ones added since are 2.1.1; most inherited ones 1.4.x), 56 are named after
  Phosphor icons but redrawn (e.g. X merges two arcs), and 3 aren't
  Phosphor: Filter, Filtered and the old SortAz 'Sort'.
- Unused: Filter, Filtered, HeartStraightFill, Nut, Sort, SubtractSquare,
  TelegramLogo. Deleting them was refused by the session's permission check
  (seven, where the owner had approved six); left in place and asked.
- Owner then approved all seven: deleted, with the two leftover imports
  (Filtered in SourceListPage, TelegramLogo in AboutPage). Index
  regenerated: 76 icons, none unused, all Phosphor (exact or redrawn).
- No app change, so no preview. 1390 pass, lint clean.

## 20 November 2026 - Cards 127 and 128, preview 8c226e5

- 127: the sort button's icon was a home-made 'SortAz' mark whose letters
  were unreadable at 24dp. Phosphor arrows-down-up (MIT, core 2.1.1) in all
  four places (Sources, Sort and filter sheet, two Settings rows).
  ReviewBatch2Test's pinned name updated.
- 128: Quartz's card said 'server may be down, or blocking' after Look for
  a new address, but it answers with an empty feed. An empty parse is now
  recorded as Failed 'empty feed' (was New '0'), FeedHistory.cameBackEmpty
  reads it, and Feeds that stopped working says the feed is empty.
- 1388 pass, lint clean. Board build 20.

## 20 November 2026 - Last release check passed

- T7 of build 14 passed: Quartz returned an empty feed (under 1 KB, no
  items) at 10:04, 10:24, 11:04 and 11:22 and is listed under Feeds that
  stopped working (owner's screenshot 11:40, diagnostics 11:41 in
  archive/board-files). Card 111 closed. My first guess in chat (a
  Cloudflare block, from what a server here gets) was wrong.
- Open question for after 1.0.6: Carryology, Everyday Carry, Gigaom,
  Inoreader blog, Ireland: BreakingNews, TreeHugger, Tech Travel Geeks and
  076 log 'new 0 <1 KB' yet aren't counted as failing, so they held items.
  A 304 would log 'unchanged', so the small size isn't that; unexplained.
- Every release check has now passed on the phone.

## 20 November 2026 - Board read, late morning

- Passed: build 18 (restore all ticked) and build 19 T1 and T3 (centred
  indicator); 123, 124, 125 closed. 114 closed by the owner. 12 and 18
  dropped (Szept 182, 183 cancelled).
- 112: the owner asked about any issues since; the 19 November 22:44
  diagnostics show 14 syncs with sign-in at 0.1-0.4 s. Answered on the card.
- Release gate left: empty feeds (T7 of build 14).

## 20 November 2026 - Card 126 raised

- Owner: should the number of sources that makes a story breaking be
  adjustable, since more News subscriptions means more alerts? Today it is
  Clustering.MIN_SOURCES = 3 within WINDOW_MS (12 h), fixed. Proposed on the
  board for after 1.0.6: scale to max(3, 1 in 10 News sources), plus a
  Fewer / Usual / More choice; not a raw number. Screenshot of a third alert
  (10:43) saved.
- Owner: on the roadmap, automatic first, a user choice possibly later.
  Card 126 set to Later; ROADMAP 'After 1.0.6' section added.

## 20 November 2026 - Cards 124 and 125, preview b304b23

- 124: the welcome screen's restore line now names saved articles, which a
  restore from there brings back with sources and settings.
- 125 (owner's screenshot 10:23): the loading indicator sat at the left on
  the Account page. Centred there and on the weather-place search with
  fillMaxWidth + wrapContentWidth; the inline ones stay beside their text.
- 1386 pass, lint clean (one test of mine cut its text short at the first
  ')\n'; fixed to read a fixed span). Board build 19.

## 20 November 2026 - Card 123, preview 6945d78

- Owner (screenshot 10:06): What to restore should start with everything
  ticked. Settings was unticked on purpose (it replaces rather than adds);
  now all three start ticked, the 'Replaces the settings on this phone'
  note stays. 1384 pass, lint clean. Board build 18.

## 20 November 2026 - Reset all settings confirmed

- Owner, in chat: reset and restore from the settings backup passed. T1
  and T2 of build 17 passed; card 68 closed. Gate left: empty feeds (T7/14).

## 20 November 2026 - Breaking news confirmed

- Owner's screenshots, 07:08 (archive/screenshots/2026-11-20-0708-…): two
  breaking-news notifications overnight, headline as title, 'Covered by 3 /
  6 of your sources, including …', about two hours apart. T2 of build 14
  passed; card 115 closed. Gate left: empty feeds (T7/14), Reset all
  settings (T2/17).

## 20 November 2026 - Release gate narrowed

- Owner: Cyberspace is an unusual feed, so its photo check (T4 of build 14)
  is optional; and a day or two of heavy testing can replace the week.
  Gate: breaking news (T2/14), empty feeds (T7/14), Reset all settings
  (T2/17). Target still 28 November, earlier if those pass.

## 19 November 2026 - Card 68, preview 8afd9fc

- `manager/backup/SettingsReset.kt`: removes every DataStore key not in
  KEEP, so each setting reads its default. KEEP = SettingsBackup's
  NOT_PORTABLE (now internal) plus welcome and tour seen, the full-text
  migration flag, learning (reset time, source affinity), pinned and hidden
  sources, category order, the weather place, the cloud and device backup
  choices, and the account key. The sync account is in SharedPreferences
  and untouched.
- Help → Reset all settings, as a StringPref with the new `confirmId`:
  ActionPreference asks with an AlertDialog first. Confirm instead of the
  card's Undo: the screen redraws as theme and layout reset, and a settings
  backup is the way back.
- Goes into 1.0.6: the trial week starts after this weekend's checks.
- Board: stale T5 of build 13 set to Not tested (replaced by T4 of build
  14). ResetSettingsTest (2, real preference store); 1383 pass, lint clean.
  Board build 17.

## 19 November 2026 - Release date

- Agreed with the owner: 1.0.6 the weekend of 28 November, after this
  weekend's last checks and a week on the preview; translations to 1.0.7
  unless ready. The owner confirmed the refresh indicator no longer jumps
  and the top Settings page behaves; those old tests were already off the
  board. Szept 179, 180 and 236 moved to 28 November.

## 19 November 2026 - Results from f580c5f

- T1 and T2 of build 16 passed (23:02): 121 closed. The owner's 'Still
  wrong' and 9to5Google screenshot (22:59-23:00, archive/screenshots) came
  from the build before; the note landed on card 115 by mistake, so 115 went
  back to To check (still waiting for real breaking news).
- 122 dropped by the owner: message boxes keep Material's inverse colours.
- 114: backup writing confirmed from the owner's files; restore unchecked
  on a phone.

## 19 November 2026 - Board: OPML uploads (119)

- The owner's backup OPML wouldn't attach on the board: the picker's accept
  list had no .opml. Board version 11 accepts .opml, .xml and .rss, sent as
  text/plain. The backup itself (archive/board-files/2026-11-19-2257-…)
  shows whisperShowInAll="false" on Cyberspace: half of T8 of build 14.

## 19 November 2026 - Results from 6a97e06; card 121, preview f580c5f

- All seven steps of build 15 passed: 117, 118 and 120 closed. Darknet is
  back and updates; IT Security Guru shows the blocks-apps card. The
  diagnostics (archive/board-files/2026-11-19-2244-…) show FreshRSS refused
  to add Darknet (400), so it lives on the phone only: the server's parser
  has the same trouble with the trailing script. Told the owner.
- 121: Preview on a source's page showed the previous source's result
  (Darknet's under Huffington Post). SourceEditViewModel is shared between
  pages; `setFeedId` now clears the preview when the source changes, an
  address edit clears it, and the fetch job is cancelled with it. Preview
  also reports `BlocksApps` for a 403. Batch7Test covers it; 1381 pass,
  lint clean. Preview f580c5f, board build 16.
- 122 (new, to decide): the owner asked whether the light message box on
  the dark theme is right. Recommended keeping Material's inverse colours.

## 19 November 2026 - Batch 7, preview 6a97e06

- **117, Darknet.** `FeedParser.parseRssAtom` now reads the body as bytes
  and, only when the strict read fails, retries with everything after the
  last `</rss>`, `</feed>` or `</rdf:RDF>` cut (`withoutTrailingJunk`, the
  bytes read as Latin-1 so positions are byte positions). Covers sync, Add
  source, discovery and the https check, which all come through here.
- **117, IT Security Guru.** A 403 means the site turns apps away.
  `SearchFeedViewModel` notes a 403 on the typed address or a declared feed
  link (not on guessed paths) and, if nothing else is found, reports
  `SearchFailure.BlocksApps`; Add source shows the explanation, the 'To
  check' line and Open feed in browser. Feeds that stopped working reads the
  feed's own history (`FeedHistory.refusesApps`: the latest fetch with a
  network was 'failed 403') and shows the same, in place of Look for the new
  address, which would be refused too. Wording: 'Its feed exists (Open
  website shows it)' became 'The feed is probably fine', since Open website
  shows the home page; told the owner on the card.
- **117, diagnostics.** `errorKind` walks the cause chain: timed out,
  address not found, connection refused, secure connection failed, not a
  readable feed; Java's own class names otherwise; never an R8 name.
  SyncResultTest's expectation moved from 'SocketTimeoutException' to
  'timed out'.
- **118.** `ui/components/Loading.kt`: `WhisperLoading`, Expressive's
  `LoadingIndicator`, 48dp or 24dp inline. All nine
  CircularProgressIndicators replaced; a test keeps them out.
- **120.** Backup, Sources, Categories and Feed library use
  `FeedSnackbarHost`. 'Backed up: your sources, settings and saved articles'
  without file names; BackupMessageTest updated (it still requires the word
  settings, the reason the names were added).
- Tests: 1380 pass (Batch7Test, 7 new), lint clean. Not run: the real-feed
  check, since the parser change only acts on a feed that already fails.
  Preview signed with the release key (D4:54…B1:64). Board: T1–T7 of build
  15, cards 117, 118, 120 to preview.

## 19 November 2026 - Results from 1c18b40, board page

- Passed: T1 (About), T3 ('Default'), T5 (home-network message on Add
  source: 73 closed), T6 (Edit and Preview: 116 closed), T10 (Sign out and
  pill buttons: 15 closed). Waiting for real events: T2 (breaking news),
  T4 (a new Cyber photo post), T7 (feeds empty three updates running);
  T8 and T9 optional, not tried.
- New: 119, the board's upload takes one file at a time. Fixed on the board
  page itself (files/work-board.html, published as version 10): the picker
  takes several, they upload in turn, and failures are counted, not fatal.
- New: 120, the backup message looks out of place. Cause: Backup, Sources,
  Categories and Library use Material's plain SnackbarHost (near-square,
  default colours) while the feed uses FeedSnackbarHost; and the message
  lists both file names over three lines. For batch 7.
- 118 set to Fix by the owner: batch 7 with 117 and 120.
- Screenshots saved to archive/screenshots/2026-11-19-22*.

## 19 November 2026 - Batch 6, preview 1c18b40

- **115** `BreakingAlert`: title is `contentTitle` (was `displayTitle`,
  which is source + " [RSS]"); at most one per update (`PER_UPDATE`); only
  the sent story is marked told, so one held back comes later.
- **113** "As in Settings" is "Default".
- **45** `MarkdownLite`: content with no HTML but `<br>` and a clear
  Markdown mark is converted in `contentHtml()` and `contentText()`, before
  the picture search. Checked on the real Cyberspace feed (its post pages
  build the text with JavaScript, so the reader used the feed's text) and
  on last batch's 12 articles: identical.
- **73** `isHomeNetworkHost`: Add source's unreachable message and a line on
  Feeds that stopped working for feeds at home addresses.
- **111** A parsed feed with no items counts as a failure
  (`Parsed.itemsInFeed`), so it reaches Feeds that stopped working.
- **112** The step times use the wall clock, the eight-minute budget counts
  awake time only; an out-of-time run now adds "phone asleep for N min of
  it". Sign-in has a 60 s `callTimeout`.
- **114** OPML backups write `whisperFullText`, `whisperShowInAll`,
  `whisperEnabled`, `whisperOpenMode` when not default; the parser reads
  them back; existing sources keep their own settings on restore.
- **116** `NavRoute.SourceEdit`; "Edit this source" on broken feeds;
  "Preview this feed" on the source page (name, count, three headlines, or
  why not).
- **15** Sign out outlined in the normal colour (reverses review 63's red,
  which the dark theme draws pink); dialog buttons are pills.
- Owner's diagnostics at 21:34 (still on 3896ca3, archive/board-files):
  no crashes or errors; 126 sources (Darknet unsubscribed after the Open
  website test); 2 failing (IT Security Guru 403, Coolsmartphone timeouts);
  Ireland: BreakingNews still empty every fetch, which 1c18b40 will list.
- Owner's checks, evening: Darknet's feed is valid but WP Rocket appends a
  `<script>` after `</rss>`, so the strict parser rejects it (303 failures;
  Add source "No feed found"); "ah0" was an R8-shrunk exception name. IT
  Security Guru's feed is valid and current but the site refuses Whisper
  (403); the card wrongly said "stopped publishing". New sheet 117 (ignore
  anything after the closing tag; honest 403 wording; readable error names)
  and 118 (seven old-style spinners to Expressive's loading indicator).
  Owner put 117 on Fix: the user must be told plainly when a site blocks
  reading apps ("This site blocks reading apps. Its feed exists…"), on Feeds
  that stopped working and on Add source; never pretend to be a browser.
  "Open articles: Browser" can't help (the block stops the headlines
  arriving). An email to IT Security Guru is drafted on the card, not sent.
- Board and Szept (owner): the owner works on the board only; Szept
  entries renamed "Board N – …", one per open card (eight new "test"
  entries for the cards in preview), and Szept numbers removed from 17
  open cards' replies. CLAUDE.md and HANDOVER say so.
- Tests 1373 passing (`Batch6Test`, 12). `CountWordsTest` caught a plain
  "%d articles" (now a plural); `ReviewFixesTest` updated for Sign out.
  Preview signed; steps T1-T10 (`t014-*`). Not tested on a phone yet.

## 19 November 2026 - Results from 3896ca3 (batches 4 and 5)

- Passed and closed: batch 4 all ten steps (20, 23, 25, 26, 29, 33-39, 57,
  60, 61, 107, 110 done), and 52, 71, 80, 113 from batch 5.
- T5 (45) problem: Cyberspace (cyberspace.online) sends **Markdown** as
  its content, so its picture is a Markdown image line and its ASCII art a
  code block that loses its spacing. Batch 6: convert Markdown content.
- 115 (owner's card): breaking notifications work (three came), but the
  title was the source ("Irish Independent [RSS]"): `BreakingAlert` used
  `FeedItem.displayTitle`, which is source + " [RSS]", instead of
  `contentTitle`. All three came in one update. Batch 6: headline as
  title, at most one per update.
- 73: tested on Add source, which the change did not cover (account
  sign-in only). Batch 6 extends it. 76 and 73 stay in preview (T6, T8 not
  tested).
- T3 (113): "As in Settings" too long for its button: becomes "Default".
- T7 note: Edit on broken feeds and a feed preview: new sheet 116, to
  decide (Szept 240). 111 and 112: owner picked Fix.
- Owner, later the same evening: Fix on 114, 115 and 116, so batch 6 is 45,
  73, 111, 112, 113 label, 114, 115, 116 (Szept 241). Testing of 73 and 76
  waits until there's a home address or a French source (Szept 242); 76
  set to Later, 73 back to Fix for the Add source part.

## 19 November 2026 - Batch 5, preview 3896ca3

Started the same day as batch 4, at the owner's request, so the owner tests
one build while the next is made. 3896ca3 includes batch 4.

- **52** Reader: the second line keeps author and day; the time is only in
  the line above (`ofLocalizedDate(FULL)`).
- **73** A failed connection to a home-network address (private IPv4,
  loopback, link-local, `.local`/`.lan`/`.home.arpa`/`.internal`, read from
  OkHttp's own message) is `AccountProblem.HOME_NETWORK`: "Android blocks
  apps from reaching addresses on your home network…". No permission.
- **113** Per-source "Open articles": As in Settings / Reader / Browser.
  `Feed.openMode` (database 31, `MIGRATION_30_31`, schema exported;
  `MigrationTest` upgrades every version with its rows).
  `FeedPreferences.openModeFor` at all three places an article opens.
  Found: backups (OPML) carry no per-source settings at all: sheet 114.
- **80** `BreakingAlert`: after a successful sync, if "Notify me of breaking
  news" is on (off by default, Your feed), one notification per new
  breaking cluster from News sources, at most 3 a day; the first run after
  switching on only notes what is there; switching off forgets.
- **45** Parser: an enclosure with no or a generic type but an image address
  counts; pictures inside `media:group` count; `.avif`; a title that is only
  a file name becomes the post's first line. The feed itself is still
  unknown here.
- **76** `dropRelatedBlocks`: by heading in every app language plus English,
  with the link list after it; "Lire aussi : <link>"; an opening paragraph
  that is only a link to the same site.
- **71** Pictures: stated width/height give the shape (`aspectRatio`, `Fit`);
  decoded up to 4x as tall as wide (a square limit squeezed tall ones;
  width-only would have let an infographic decode whole, which
  `ImageSizingTest` caught); `dropEmptySlots` removes empty containers.
- **Real-feed check** on 12 articles (BFMTV, Le Figaro, Bored Panda): the
  same text and 157 pictures before and after; none of today's articles had
  a related block, so the rules are covered by unit tests built on the
  reported shapes.
- **Tests** 1361 passing (`Batch5Test`, 12); `AccountProblemTest` example
  moved to a public address, `ImageSizingTest` accepts the new bound.
  Preview signed with the release key; steps T1-T8 (`t013-*`) on the sheet.
  Not tested on a phone yet.

## 19 November 2026 - Batch 4, preview f801bc3

- **About** (33-35, 37-39, 61): Contact us is an intro line and three
  joined icon rows (Email us, Report a bug on GitHub, Report a problem,
  which opens Help's Report a problem page); the Website row went (the
  header pill has it). Version line "Version 1.0.5-f801bc3 (build 6)".
  Ko-fi button "Chip in on Ko-fi"; "Built on" heading. 37 was already in
  the code (same container colour), only needed testing.
- **Sources** (25, 26, 29, 60): push-pin for Pin everywhere (sources, the
  article's Pinned line and its menu); each list is one joined group (the
  list has no spacing of its own now; rows sit SEGMENT_GAP apart, other
  items carry 4dp above and below); bottom padding 104 (88 only touched the
  + button). New Sort button (Sort by, Order, ticks) and the ⋮ menu as a
  shared `GroupedMenu` in three named groups with icons; pencil for Rename
  in Manage categories.
- **Small** (20, 23, 107, 110): "Launcher page background"; file icons on
  Import from bookmarks; Open website on Feeds that stopped working (the
  feed's own site home page, `siteHome`); Your reading moved to Your data
  with a "Forget what Whisper has learned" row that opens the Learned page.
- **Help → Launcher page** (57): Lawnchair merged PR 7399 into 16-dev on
  24 October (nightlies only; latest named release 15 Beta 3, April). The
  page leads with "On Lawnchair 16, or a nightly from 24 October 2026 on",
  then the four debug steps under "On an older Lawnchair".
- **Icons**: EnvelopeSimple, PushPin, FileArrowDown/Up, LinkBreak,
  LockSimpleOpen, PencilSimple, Copy, from @phosphor-icons/core 2.1.1 (MIT,
  already credited), drawn with `addPathNodes`.
- **Tests**: 1349 passing (new `Batch4Test`); two older source checks
  updated to follow the change (the 104dp gap; the Email row's new shape).
  Lint clean. Preview signed with the release key (fingerprint checked),
  sent to the owner; steps T1-T10 on the sheet; Szept 154-167, 169, 229
  done, 230 is the owner's testing.
- Not tested on a phone yet.
- A user asked by email (19 November) to open one paid newsletter in the
  browser and everything else in the reader. Owner chose per-source
  Reader/Browser on the existing two, no Custom Tab: sheet 113, batch 5,
  Szept 234. Chrome engagement signals noted as someday (Szept 235).
- Owner's diagnostics from 43ee0b0 (19 November, archive/board-files):
  new sheet 111 (seven feeds return under 1 KB and no articles every time,
  never flagged; Szept 232) and 112 (the 08:11 sync "reached sign-in
  3788s"; Szept 233). Darknet – Hacking Tools has failed 303 times since
  2 November: a ready case for Open website (T7).

## 18 November 2026 - Results from 43ee0b0

- T1-T5 pass: install and version, Material's refresh indicator (106), the
  Feed layout dialog lined up (88), the Learned groups (91), Joho no Todai in
  the library (108). All four issues closed; Szept 150-152 done.
- T6 (Read today) and T7 (TalkBack) not tested. T7 checked in code instead:
  `selectableGroup()` and `Role.RadioButton` in
  `StringSelectionPrefDialogUI.kt`, which is what TalkBack reads.
- 19 November: 102 dropped (board features work), 109 closed (picture tap
  works after typing a note); Szept 148-149 done. The T4 question became
  sheet 110 (Szept 229): move 'Your reading' to Your data, keep Learned in
  Your feed, add a Forget line under Your data. Owner to decide.
- Was open from the owner: whether to add a 'Forget what Whisper has
  learned' line under Your data (asked on T4, no answer yet).

## 18 November 2026 - Preview 43ee0b0 (218a5b9 was never installed)

- About on the owner's phone showed d3ea2e7: the 218a5b9 APK never got
  installed, so its T2-T4 results were for the old build. Those steps set to
  untested; 106 reopened to preview.
- Preview 43ee0b0 built from main with the release key (fingerprint checked,
  `.dev` id, versionCode 6): the three fixes (106, 88, 91), Joho no Todai in
  the library (108), and the Weblate plurals move (no visible change).
  Tests 1343 passing, lint clean. Steps T1-T5 (`t011-*`) on the sheet.
- Board cleared down: the 88 test and checklist cards of builds 272fae7 to
  218a5b9 moved to the `archive` collection (not deleted). Every issue behind
  them is done, or replaced by 106 and in this build. Two never-done checks
  carried into this build as T6 (Read today) and T7 (TalkBack, optional).
  Build tests now shows only 43ee0b0, T1-T7; To check shows 88, 91, 106, 108.
- The first build failed fetching a lint dependency from Maven Central (the
  file was there a minute later); a retry built. If it recurs, retry.

## 18 November 2026 - Results from 218a5b9 (review sheet)

- T1 install and T2 refresh indicator: Pass. T3 feed layout dialog: Problem
  (radios indented and centred on the description). T4 Learned groups:
  question, answered, back to open. t009-07: asked again, already answered,
  back to open.
- All three screenshots show the previous build's behaviour (indicator on
  the 'Today' line, no 'Learned' heading, the old dialog), though the code
  for each is in 218a5b9. Likely the phone is still on d3ea2e7: owner to
  check the version in About, then reinstall and redo T2-T4.
- Owner's question (T4): move What Whisper has learned and Your reading to
  Your data? Claude's advice: keep them under Your feed (Learned steers the
  feed), and perhaps add a 'Forget what Whisper has learned' line under
  Your data. Waiting for the owner's choice.

## 16 November 2026 - Weblate: French added; plurals moved into strings.xml

- **Owner, on Weblate:** French added to the App component (687 strings).
  Libre hosting approval requested ("Pending approval"); trial ends
  22 November, Alice asked to extend it if the review needs longer.
- **Problem:** the Plurals component said "No file mask matches" and refused
  French, because only `values/plurals.xml` existed, no `values-*/plurals.xml`.
- **Fix (repo):** the two plurals in `values/plurals.xml`
  (`mark_read_unread`, `articles_marked_read`) moved to the end of
  `values/strings.xml`, and `plurals.xml` deleted. Android merges every file
  in `values/`, so names, English wording and the app are unchanged. Why not
  an empty `values-fr/plurals.xml`: every later language would need one too,
  or Weblate refuses it again. Undo: `git revert` this commit.
- **Owner, same evening:** pressed Update on App, which then showed
  693 strings to translate (655 + 38 plurals; 9 marked not translatable), then deleted the Plurals component. Licence on Weblate corrected from GPL-3.0-only to GPL-3.0-or-later at project level (App inherits it), to match `LICENSE` and the README. After approval: push to GitHub, repository hooks, unlock.

## 15 November 2026 - Preview 218a5b9; everything open into Szept

- Preview 218a5b9 built and sent: Material's refresh indicator (106), the
  layout dialog aligned (88), the Learned groups (91). Steps T1-T4 on the
  sheet. 87 merged into 106.
- Review board page: the redraw held back while typing waits 400 ms after
  the note box loses focus, so a tap on "+ Add a file" is no longer lost
  (sheet 109). The white gap after the keyboard is claude.ai's frame.
- Owner's CLAUDE.md Szept rules merged from GitHub. Szept now holds every
  open sheet card (Szept 146-178, 182-191; 108 is 131), the rest of 1.0.6
  (release 179, the email to the French user 180, the website 181) and
  the long-term ROADMAP items (192-197), each with priority, slot and plan.
  Each card's reply carries its Szept number. 130 and 131 moved to project
  Whisper.

## 12 November 2026 - Results from d3ea2e7

- Passed: T1 (database 29 -> 30 kept everything), T4, T5, T6, T8, T9.
  Items 99, 103, 104, 105 done.
- T3 (88): radios sat about 22dp in from the dialog title and centred on
  two- and three-line choices. Now Material's list in a dialog: the row is
  `selectable(role = RadioButton)`, the radio draws without its own 48dp
  (`LocalMinimumInteractiveComponentSize` 0) so it lines up with the title,
  and it is top-aligned with the name when there is a description.
- T7 (91): after a reset, zeros looked like never-learned sources. The
  Learned page now splits into "Learned" and a folded "Nothing learned yet"
  group of one-line rows with no bin and no selection.
- T6 question answered: the snackbar's inverse colours are Material's.
- 1343 tests.

## 12 November 2026 - Refresh indicator, Material's way (sheet 106)

Owner's screenshots of d3ea2e7 against Harmonic: the indicator sat on the
"Today" line, clipped the first card, and while the list scrolled it lagged
behind the line, jumped, then parked over the first headline. The cause was
the design, not a bug: it tracked the line's window position with a spring.
Owner: follow Material's guidelines. `RefreshIndicator` is now
`PullToRefreshDefaults.LoadingIndicator(isRefreshing = refreshing)` at
TopCenter, which Material holds at its fixed spot for the update. The anchor
(`RefreshAnchor`, `LocalRefreshAnchor`, `restingTop`) is gone;
`rememberRefreshing` still holds the state from pull to the end of the
update. 1341 tests (one test of the removed geometry dropped).

## 12 November 2026 - Batch for the next preview

- 88: `SingleSelectionListItem` uses Settings row styles (titleMedium,
  bodyMedium) instead of bold 16sp; 10dp vertical padding with a
  description.
- 103: `FeedNameSearch.addressFrom`: text with spaces that joins into a
  host ending in a 2-6 letter domain ending is an address, lowercased.
  "Mr. Potato Head" stays a name.
- T4 of f6632d3: "Saved under" in a primaryContainer band with a 20dp tick
  and one small pulse; Done a filled Button.
- 105: `repairDoubleEncoding` on the image client: on a 4xx, if the URL
  holds `%25XX`, one retry with it decoded once (`undoubleEncoded`). No
  og:image fallback yet: the retry fixes Quartz, and the fallback would need
  a page fetch per broken picture.
- 91: database 29 -> 30, `Feeds.learnedResetAt`. Engagement and dismissal
  queries leave out rows before a source's own reset (statistics pass
  `allHistory`). Learned page: faded line, bin whenever `hasLearned`,
  long-press multi-select with Forget in the bar.
- 1342 tests (`Batch1112Test`, `FeedNameSearchTest`).

## 12 November 2026 - Results from f6632d3

Owner tested f6632d3; no build made (owner: read, don't build yet).

- Passed: T1 install, T3 offline when adding a source, T4 filing (with a
  note that "Saved under" needs more emphasis). Items 89 and 90 done.
- T2 refresh still bounced: expected, the fix (31e0d71) came after this
  build. Item 87 back to Fix.
- New: 103 ("the verge.com" searched as a name because of the space) and
  104 (the Sources undo bar never closes). Replies, proposals and the
  owner's screenshots are on the cards; screenshots also in
  `archive/screenshots/` (gitignored).
- 104 fixed on main (owner agreed): the removed source was kept for Undo
  until its message ended, and leaving Sources cut the message short, so
  it came back on every visit (and its Undo could add a re-added source a
  second time). `SourceListPage` now forgets single and bulk removals when
  the screen is disposed. Side effect: a rotation or fold also ends the
  Undo. Not built yet.
- Board, later the same day: 63c9895 T1 and T3 passed; T4 (feed layout
  dialog) a problem, bold names too heavy for the rest of the app, so 88
  back to Fix (names to regular weight, as Settings rows). 103 set to Fix
  by the owner. 98 done (owner's GitHub settings, not checked from here).
  The owner's upload on 102 works both ways.
- 105: two Quartz articles showed the wave placeholder. Their feed's
  `media:thumbnail` addresses double-encode a space (`Michael%2520Burry.jpg`);
  qz.com's Cloudflare resizer answers 403 to that and 200 to `%20`. Checked
  with curl. Feed's fault; a repair is proposed on the sheet.

## 11 November 2026 - Review board upgrade

The review sheet got the four features added to the owner's Homelab board
the same day. Only the page changed; no record was touched (176 before and
after, same versions). Source: `files/work-board.html`.

- Attachments on every card: `assets` capability beside `db`; the file goes
  to the asset store and the card's `files` list keeps the pointer.
- One `onSnapshot` subscription in `subscribe()`, re-run after 30 s hidden
  and retried three times (4, 8, 12 s) on error.
- "Updated HH:MM" under the counters.
- A Question button on all four button sets (`status: "question"`). This
  board has more states than Homelab's, so the page also writes
  `askedFrom`, the status the card had, and that is where it goes back to.
- The card now shows `reply`, which this board did not have.
- Checked with a mocked `window.claude` in headless Chromium; the real
  upload button is the owner's to try, on card 102.
- Rules for using it are in `docs/HANDOVER.md`. `archive/` is gitignored.

## 9 November 2026 - Security audit

Covered: repo and full history, manifest and network config, the
security-sensitive code, the build and Actions, the container, and the built
APK (f6632d3). No secret in the tree, the history or the APK. Sheet items
92-101.

- 100: `ui-tooling` was `implementation`, so every build shipped Compose's
  exported `PreviewActivity`. Now `debugImplementation`; `@Preview` comes
  from `ui-tooling-preview`, which stays. Checked in the merged preview
  manifest.
- 101: Rome's two stray jars excluded from packaging; the `fileTree` over
  `app/libs` removed.
- 92: a reader's first name replaced with "a reader" in CHANGELOG, ROADMAP
  and HANDOVER (CHANGELOG is also shown inside the app). History not
  rewritten.
- 99: `<ownerEmail>` stripped from the 34 library OPML files. Two podcast
  descriptions still carry their publishers' own contact addresses, which
  is their text.
- 96: `distributionSha256Sum` in the Gradle wrapper, matching both
  services.gradle.org and the local download.
- 95: workflow renamed Whisper CI, read-only token, JDK 21, runs tests and
  lint, actions pinned to commits, credentials not persisted.
- 97: `SECURITY.md` and `.github/dependabot.yml` (Gradle and Actions,
  weekly). Dependabot opens pull requests; nothing merges by itself.
- `SecurityAuditTest` pins all of the above.
- Owner's: 93 (unused cloud keys in the environment), 94 (signing key
  backup), 97 (repo security switches), 98 (2FA, rulesets on main and tags).

## 9 November 2026 - Add source feedback; one refresh indicator

- Add source, offline: `whisperHasNetwork` is asked before searching
  ("You're offline"). If the typed address itself gets no answer
  (`isNetworkFailure`: unknown host, refused, timeout, socket), the search
  stops with "Couldn't reach example.org" instead of probing the other stages
  and ending in "No feed found". `SearchResult.failure` carries which.
- Add source, filing: the heading turns into "Saved under X" with a tick,
  the chosen chip shows Material's tick, a typed category clears its box,
  and Done goes back. The added card is no longer a disabled `Card`, which
  greyed the feed's name. The search box uses outlined colours: a filled
  background inside an outline is cut away behind the label, which showed
  as a pale box.
- Refresh: one indicator (`RefreshIndicator` in
  `PullToRefreshLazyColumn.kt`), drawn by hand rather than Material's,
  which returns to its threshold on release. It follows the pull, then
  animates from where it was let go to `restingTop`: centred on the
  freshness line, which reports its window position through
  `LocalRefreshAnchor`; near the top when that line is off screen. Fades
  when the update ends. The small one in the line is gone; the line says
  "Updating…".
- Refresh bounce (owner, same day): after a pull, `rememberRefreshing`
  held the indicator for a flat 600ms; enqueued sync work can take longer
  to report running, so it faded, reset to the top, and dropped in again.
  Now held until the update it started finishes (5s grace for one that
  never reports). Fading and following the finger are one effect, so a
  finished update fades in place before the finger is followed again.

## 5 November 2026 - Review batch 3: the feed

- Preview e15f364 passed (all 11 fixes through To check).
- Chips (11): the underline is gone; a selected category chip shows
  Material's tick (`leadingIcon`), still a sign that does not depend on
  telling two shades apart.
- Refresh (47): `PullToRefreshDefaults.LoadingIndicator` in both feeds.
  Back to top (51): `SmallFloatingActionButton` in both.
- Veil (48): no code draws one; asked the owner for a screenshot. Possibly
  cards dimming as a sync brings in reads from the server.
- Byline (40, 43, 46): `ArticleMeta` is a hand-made `Layout`. `bylinePlan`
  drops the category, then the long age (clock and reading time) for
  `ageCompact`, until the name has 48dp or all it needs. The name's width
  is the ellipsised text's real width (`TextMeasurer`, `getLineRight`), so
  the age follows it. Mark, category and name each carry the identity's
  tap; the age does not.
- Text-only tiles (44): `MIN_WIDTH_FOR_ACTIONS_BESIDE_META` 220 → 140dp,
  so a two-lane tile keeps its buttons on the byline.
- Mosaic (42): `levelBeforeLeads` in `FeedLevel.kt`, applied by
  `buildFeedFrame` when Mosaic is in date order. Estimated heights
  (`mosaicTileHeight`); before each lead, up to two tiles from the next four
  move up when that brings the lanes 16dp closer, never across a day or a
  pin.
- Read today (14): from `ReadingTally` (`seenOn(day)`), which already
  counted only reads on the phone; `markAllRead` no longer tallies, and its
  Undo no longer untallies (`unmarkRead(tallied = false)`). No database
  change needed.
- Card menu (58): `DropdownMenuPopup` with three `DropdownMenuGroup`s and
  the source's name as a label. Long press (67): `cardClick` on all four
  card shapes, `LocalCardLongPress`, and `ArticlePreviewDialog`.
- Fold (65): no foldable or emulator here, so `FoldUnfoldTest` checks where
  the state lives. Found and fixed: `searching` and `showBookmarks` were
  plain `remember`, so a fold closed the search while the view model's
  query still filtered the feed.
- After the owner's screenshots: the byline was centred in picture cards
  (a `Layout` narrower than its minimum width is centred; now it takes
  the minimum). Then names were cut to keep the clock time, and a cut
  name measured at one width and drawn at a narrower one left a gap.
  `bylinePlan` now keeps the whole name before the long age; the name is
  measured at the width its cut was worked out for and advanced by its
  drawn width. Items 82–84 added to the sheet (www., back-to-top over a
  card's menu, text-only tiles).
- Follow-up (6 November, owner's screenshots and answers): the menu's
  source name, with its icon, heads the first group (it floated above the
  menu). Back to top shows only while scrolling up (`rememberScrollingUp`,
  item 83). Text-only Mosaic tiles keep only ⋮, with Save in it
  (`LocalMenuOffersSave`), a saved mark, a ⋮ that counts one line high,
  and three-line headlines (84). Feed layout choices carry a description
  (`StringSelectionPref.descriptions`, 86). Veil (48) dropped by the owner.
- `ReviewBatch3Test`, `FoldUnfoldTest`; `ScreenshotGlitchesTest`,
  `SourceFilterTest`, `CardReadabilityTest`, `FeedDaysTest`, `FocusAnchorTest` and `ImageSizingTest` follow. 1316 tests, 1 skipped. Every Mosaic tile then went to ⋮ only (owner, 6 November); the update indicator moved to the freshness line, centred (7 November, item 87). 8 November, from the owner's tests: the pulled indicator stayed at its pulled place for the whole update (Material holds it there while refreshing), so it now draws nothing once refreshing; the line's indicator is centred on the window (`centreShift`), not on the slot beside "Today"; Save in the menu and the saved mark use `ic_whisper_save`; the layout dialog's names are `onSurface`, their descriptions `bodySmall`. 1317 tests.

## 4 November 2026 - Review batch 2: filter sheet, title settle, stretch

- Preview a58a672 tested: 7 of 8 steps passed; T6 (title let go halfway)
  failed. Category sync confirmed on device: a feed moved off "Test" stayed
  in Tech through two FreshRSS syncs. The one reappearance came from the
  first sync on this build, which takes the server's folders by design.
- Title settle (t003-06, item 50): Material settles the bar only at the end
  of a fling, and a fling a finger stops, or a drag that ends without one,
  never gets there. `ViewWithActionBar` now watches the bar's offset and
  whether a finger is down (`PointerEventPass.Initial`, nothing consumed);
  120 ms after the bar stops between open and closed with no finger down it
  animates to the nearer end (`settleTarget`) on the theme's spatial spring.
- Stretch on short pages (81): Compose gives no overscroll to a list with
  nothing to scroll. `pageScrolling` (was `collapseOnlyWhenScrolling`, now
  for small titles too) hands what the bar leaves of a drag or fling to an
  `OverscrollEffect` drawn on the content, until the content shows it
  scrolls; after that the list's own stretch works as before. Outside the
  bar's connection's turn, so a pull-down still opens the title first.
- Filter sheet (1–9): content composed as soon as the sheet's target is
  open, not once it arrives (the empty strip that rose first); drag handle
  padded by the status bar; sheet padded by the navigation bar. Blocks are
  `surfaceContainerHighest` open or closed, content at 16dp, explanatory
  lines at `BlockTextIndent` under the heading text. Sort: `ChoiceButtons`
  twice (Date/Title/Source, then direction worded per sort; "Chronological"
  is now "Date"). Mark as read: one connected row of tonal buttons with the
  count under each; `markReadChoices` drops a range that marks the same as
  the next wider one, or nothing, and always keeps All.
- FreshRSS default folder (75): `isCatchAllFolder` knows the name in every
  language FreshRSS ships, from its `gen.short.default_category`.
- `ReviewBatch2Test`, `TitleSettleTest`; `ReviewBatch1Test` and
  `AccountHistoryTest` follow. 1292 tests, 1 skipped.

## 29 October 2026 - Batch 1 follow-up: category sync, titles, red buttons

- Batch 1 tested: 16 of 17 steps passed at once, T3 on clarification.
- Category sync both ways (59): `planFolders` in `SyncOutbox.kt` decides
  per feed from the phone's categories, the server's, and both as of the
  last sync (`GoogleReaderState.folders`, new pref `folders_v1`). Changed
  on one side wins; both, the phone. First sight takes the server's unless
  it has none. Sent with `subscription/edit`, removals before additions,
  because FreshRSS keeps one folder per feed and a removal moves the feed
  to its default folder. Unsent changes are remembered as before and tried
  again. A feed with several categories ends in one folder on FreshRSS.
- Large titles (64): `TwoRowsTopAppBar` with the large flexible bar's
  heights and `displaySmall`; expanded title wraps to two lines (the bar
  grows to fit, its measure policy takes the taller of height and title),
  collapsed stays one. Replaces batch 1's auto-size.
- Destructive buttons (63): `ActionButton(destructive)` draws the red
  outline `OutlinedActionButton` uses, so Sign out matches Delete.
- Item 50: Material already snaps the bar open or closed after a drag, and
  `collapseOnlyWhenScrolling` passes post-fling through; left to a test step.
- `FolderSyncTest`; `AccountHistoryTest`, `SettingsStage2Test` and
  `ReviewBatch1Test` follow. 1282 passing, 1 skipped, lint no errors.

## 27 October 2026 - Lawnchair accepted the whitelist request

- The owner heard from Lawnchair: Whisper is on the feed whitelist
  ([#7399](https://github.com/LawnchairLauncher/lawnchair/pull/7399)).
  Which Lawnchair version first carries it is still to confirm.
- Once that version is out, Help → Launcher page should lead with "choose
  Whisper as the feed" and keep the `/lawnchairdebug` steps only for older
  versions. Planned for review batch 4, before the translations.

## 27 October 2026 - Review batch 1: foundations (for 1.0.6)

- Title bars (53, 50, 22): `ViewWithActionBar` wraps the large bar's
  nested scroll in `collapseOnlyWhenScrolling`. Pre-scroll and pre-fling
  reach the bar only once the content has consumed a scroll itself, so a
  page that fits never collapses, and so never sits half collapsed with a
  faded title. Long large titles auto-size down to 22sp before ellipsis.
- Alignment (36, 28, 32): `PreferenceGroupHeading(insideMargin = true)` on
  About and Sources, whose lists already carry the 16dp margin; headings
  were 16dp too far in. Contributor photos 40dp, the size of every row
  icon, so names start on the same column.
- Shapes and colour (15, 27, 16, 21, 37): `categoryChipColors()` and
  `categoryChipShape` shared by the feed's row and Sources; chips select
  in `secondaryContainer`, `ActionButton(positive)` is filled `primary`.
  `WhisperShapes.small` 12 → 8dp (Expressive's chip corner), so About's
  link chips are no longer near-pills. List cards on About, Broken, Library,
  Insecure, Suggestions, Statistics and Glance location moved from
  `surfaceContainer` to `surfaceContainerHighest`, the settings rows' colour.
- About header full width (31) and its link chips centred inside a 16dp
  margin (30), since the file was open.
- Sources already pads the list's end by the + button's height (88dp), so
  item 26 looks like the button passing over rows mid-scroll rather than
  covering the last one. To check on the phone before fixing anything.
- `ReviewBatch1Test`; `ImageSizingTest` follows the 40dp photo. 1275
  passing, 1 skipped, lint no errors.

## 27 October 2026 - Review sheet for preview testing

- Testing 272fae7 and 2e413f0 on the Pixel gave 55 issues, too many to
  track in chat. They live in a review sheet now (link and fields in
  `docs/HANDOVER.md`): the owner picks Fix, Later or Drop, answers
  questions there, and confirms each fix once it reaches a preview.
- Checklist for the two builds: everything passed except the old refresh
  indicator (issue 47) and Settings' title collapsing when the page fits
  (issue 53). TalkBack not tested.

## 26 October 2026 - MaterialExpressiveTheme (for 1.0.6)

- `AppTheme` and the overlay's `setFeedContent` are `MaterialExpressiveTheme`
  now, both with `WhisperMotion` (`MotionScheme.expressive()`, in
  `Theme.kt`). Colours, type and `WhisperShapes` passed as before.
- The reader nests a `MaterialTheme` for text size. It now passes
  `motionScheme = MaterialTheme.motionScheme` explicitly, so the article
  never falls back to the standard scheme.
- `PictureViewer`'s hand-written spring (0.8, 380) is now
  `MaterialTheme.motionScheme.defaultSpatialSpec()`, which is the same
  spring, as its comment said it would become.
- `ExpressiveThemeTest`; `PictureViewerTest` follows. 1270 passing, 1
  skipped (RealFeedReport), lint no errors. Three older lint warnings in
  `PictureViewer` (`Configuration.screenHeightDp`) are untouched.
- **To check on the Pixel:** buttons, switches and progress indicators
  across the app and the launcher panel, and the card geometry in the
  panel, which was tuned by eye. No screenshot tests cover these.

## 25 October 2026 - Stage 2, Settings (for 1.0.6)

- `ViewWithActionBar` large titles: `LargeFlexibleTopAppBar` (Expressive),
  with the subtitle in its own slot. Smaller expanded height than
  `LargeTopAppBar`, which should also stop the top Settings page scrolling
  when it fits: to be checked on the Pixel.
- Segmented list: `groupItemShape` inner corners 4dp (`SEGMENT_INNER`, was
  the theme's 8dp extraSmall) and a 2dp gap (`SEGMENT_GAP`, was 4dp).
- Margins: About (8 plus some cards' own 8, now 16 for all), Sources (8 →
  16), the filter sheet (8 → 16). Add source was already 16 in effect.
- `StringSelectionPref.buttons`: short labels by value. Set, the row draws
  a connected button group (`ChoiceButtons`: `ToggleButton` with
  `ButtonGroupDefaults.connected*ButtonShapes`, radio semantics) instead of
  opening a dialog. On Theme, Font, Article times, Article text size, Open
  articles in, Read articles. Feed layout (five) keeps the dialog.
- One dialog system: the choice dialog is Material's `AlertDialog`;
  `BaseDialog` deleted.
- `SettingsStage2Test`. 1268 passing, lint clean.

## 25 October 2026 - SemiBold headlines; pictures in List

- SemiBold approved by the owner after a side-by-side trial and pushed.
  It went to main before the full suite ran: two source tests still
  expected Medium and failed on main for one commit (ca25e77a). Fixed in
  the next commit. Run the full suite before every push to main, trial or
  not.
- List with pictures: first built as a switch (`listPictures`), then, at
  the owner's word ("keep it simple"), a fifth Feed layout instead,
  `LAYOUT_LIST_PICTURES`. The switch is gone. Same row as List plus a 56dp
  picture at the right (`LIST_PICTURE_SIZE`); plain List loads nothing.
- 1263 passing, lint clean.

## 25 October 2026 - Support: Ko-fi renamed, GitHub Sponsors submitted

- Ko-fi is ko-fi.com/nyancatlabs now (was defsix): README, FUNDING.yml and
  About updated. 1.0.5 as released still links the old name until 1.0.6.
- GitHub Sponsors set up by the owner on the Nyancat-Labs organisation:
  Stripe connected, profile written (logo for light and dark mode), tiers
  $2, $5 and $10 monthly, $5 one-time, custom amounts on. No rewards on any
  tier, as decided. Submitted 25 October; pending GitHub's review.
- **When approved:** `github: Nyancat-Labs` in FUNDING.yml, Sponsors in the
  README's Support section, a second link on About's Support card. Not
  before: the sponsors page does not exist until it is published.
- The README has the Ko-fi button under the store badges. About's header
  keeps Whisper's own links; Neo Feed and HomeFeeder are rows under "Built
  on…". Not interested has a thumbs-down. `docs/EXPRESSIVE.md`, the
  design brief, waits on four owner's calls.

## 25 October 2026 - A crash, button tones, the rest of the icons

- Crash on the Pixel (Android 17): back over the feed while the filter
  sheet settled. `AnchoredDraggableState was not initialized correctly`:
  with `sheetPeekHeight = 0.dp` Material 3 1.5 builds only Hidden and
  Expanded anchors, but `rememberBottomSheetScaffoldState()` starts at
  PartiallyExpanded and the back handler asked for it again. Now starts
  Hidden (`skipHiddenState = false`) and closes with `hide()`. A
  regression from the 21 October library switch.
- Buttons: `positive = false` meant tertiary, the theme's pink. Now
  neutral (outline border, secondary container) and a new `destructive`
  (error colour) on Delete source, Reset all learned, Sign out, Forget and
  Delete broken feed. Reset and Dismiss stay neutral.
- Icons from the owner's pass: Moon (pure black), TextAa (font), CircleHalf
  (transparency), Prohibit (blocked words), CloudSun and MapPin (glance),
  ListChecks (mark read on scroll), SpeakerHigh (volume keys), Stack (items
  per source), UserCircle (account), Folder (backup); the feed's filter
  button SlidersHorizontal, filled while active. Copyleft kept on the
  licence row: it is the right mark for the GPL.
- 1262 passing, lint clean.

## 25 October 2026 - Owner's review of the 21 October preview

- Reviewed side by side on two phones. Nine items; all built today.
- About: `DocumentPages.kt` replaces the two WebView pages. The build copies
  CHANGELOG.md and LICENSE into the assets (`copyDocsToAssets`, registered
  through `androidComponents` as a generated assets directory), so there is
  no second copy to keep. The old `changelog.htm`, `license.htm` and both
  stylesheets are deleted, and with them the last JavaScript in the app.
  The licence page's "Author: Saul Henriquez" and Neo Feed source link
  were the fork's leftovers; the GPL asks for our source.
- Feed: the empty state resets the top app bar's offset (app and panel).
  The app's snackbar moved out of the Scaffold slot, which stacks it above
  the FAB, into a Box over the feed.
- Backup: `BackupStore.Part`, `restoreFolder(uri, parts)`,
  `exportSources(uri)`; the page regrouped, three restore buttons to one
  dialog. `BackupStore`'s file-name constants are public now.
- Icons: seven Phosphor regular icons added (Folder, Archive, Lifebuoy, Rss,
  Newspaper, ArrowsClockwise, UploadSimple), from @phosphor-icons/core 2.1.1.
- Read fade: `READ_ALPHA` 0.80 on the card, `PICTURE_FADE` 0.62 on its
  pictures through `LocalPictureFade`. 0.75 fails 4.5:1 for light-theme
  summaries (4.16); `ReadFadeTest` checks light, dark and black.
- Splash `MINIMUM_MS` 700 → 300.
- 3 new test files (`DocumentsTest`, `ReadFadeTest`, `ReviewFixesTest`).
  1259 passing, lint clean.
- **To try:** About → Licence and Changelog; Backup and Restore → Choose
  what to restore; a read card in the light theme; an empty category after
  scrolling down; Not interested → Undo.

## 25 October 2026 - Settings order; finding a feed by name

- Owner's notes on stage 1: Settings in a more logical order; a Sources
  search for a feed you don't have ends in an empty screen, and + forgets
  what was typed.
- Order checked against Android's settings guidelines and Material ("most
  frequently used at the top"): Appearance, Sources, Your feed, Reading,
  Fetching, Your data, Help, About. Fetching moved down: set once.
- Name search (`FeedNameSearch`): the built-in library by name, then up to
  six guessed addresses, the phone's country first (network, then SIM, then
  language setting), each checked as a typed address is. No search service,
  so nothing leaves for a third party; PRIVACY.md says so. Feedly-style
  search left as a possible opt-in later.
- Sources: "No source called …" with "Find … to add"; + carries the text.
  The Add screen takes a name or an address, and a passed-in query searches
  at once. "Could not parse" became "No feed found for".
- 5 new tests (`FeedNameSearchTest`). 1245 passing, lint clean.
- **To try:** Sources → search "the potato" → Find it to add.

## 24 October 2026 - Settings split, stage 1

- Owner's layout: Appearance, Your feed, Reading, Sources,
  Fetching, Your data, Help, and About as its own row. Report a problem in
  Help opens a page with the three diagnostics rows.
- `SettingsSection` (one enum: title, summary, icon, and which settings each
  page holds) and `SettingsSectionPage`; `NavRoute.SettingsSection(name)`.
  Same preferences, same order within each page; only where they live
  changed. Tour and Launcher page got their own icons (Help had three ⓘ).
- Six tests that read the old page now read the new one; `SettingsSplitTest`
  checks every old setting is on exactly one page. 1240 passing, lint clean.
- Stage 2 next: flexible title bars, button rows for short choices, the
  sample card on Appearance, one margin, the new `ListItem` form.
- **To try:** Settings → each row, check nothing is missing, and Help →
  Report a problem.

## 24 October 2026 - Lawnchair accepted Whisper

- LawnchairLauncher/lawnchair#7399 approved by MrSluffy and merged into
  `16-dev`. Whisper will be on Lawnchair's feed-provider list in the next
  Lawnchair release built from it, with no debug-menu step.
- README updated. The in-app Launcher page keeps the "Ignore feed whitelist"
  step until a Lawnchair release carries the change; most people's
  installed Lawnchair still has the old list.

## 21 October 2026 - Material 3 Expressive library, ahead of stable

- Owner's plan: 1.0.6 = everything since 1.0.5 plus the settings split;
  the full redesign as 1.1.0; roughly monthly releases.
- Not waiting for Expressive to be stable: material3 1.5.0-beta02 needs only
  stable Compose 1.12 (checked in its published module file), so only that
  one library is beta. Compose BOM 2026.08.00 → 2026.09.00; material3 and
  the navigation suite pinned to 1.5.0-beta02.
- One break: `SeekBarPreference`'s slider (custom track) moved to the
  `SliderState` form. `ListItem`'s old form now warns as deprecated; left for
  the settings split, which rebuilds those rows.
- 1237 passing, lint clean. Nothing should look different.
- **To try:** a look round every screen, and the two sliders in Settings
  (overlay transparency) still drag and save.

## 21 October 2026 - Design audit, and its small fixes

- Auto-scroll parked by the owner. Design audit done (`docs/DESIGN_AUDIT.md`):
  Google's pages read on the day, the code read against them.
- The reader's back handler looked as if it could close the app; checked on
  the Pixel: back from an article returns to the feed. Harmless, but wrong
  in its own terms; now says what it does.
- Fixed: side insets (once, in `ViewWithActionBar`, and in the panel),
  bottom space on Settings and Sources, four spoken labels, heading height,
  web view back, sync channel text, two unused library entries.
- Not changed, on purpose: the card source-name target (Compose already
  widens it to 48dp), one-line page titles (would break the collapsed bar;
  for Expressive), the old translucent style flags (the panel shares the
  theme; needs an older phone to check).
- `DesignAuditFixesTest` (6) holds them. 1237 passing, lint clean.
- **To try:** turn the phone sideways on Settings and About: nothing under
  the navigation bar or camera. Scroll Settings to the end: the last row
  clear of the gesture bar.
- **Confirmed on the Pixel, 21 October:** "Looks good".

## 20 October 2026 - Comments link

- Fourth in the order, brought forward at the owner's request. Checked
  first against the owner's 121 feeds: 24 carry a comments address, plus
  Hacker News (its feed hadn't downloaded in the stored check; fetched
  live). Reddit needs nothing: its links already go to the thread.
- Read from RSS `<comments>` and Atom `rel="replies"` (web pages only, not
  comment feeds), kept in `Article.commentsLink`, database 29. A later
  fetch that leaves it out keeps what was stored.
- Shown as "Comments on <site>" at the end of the reader, only when there
  is one. New `ChatCircle` icon (Phosphor).
- 5 new tests (`CommentsLinkTest`); `MigrationTest` covers 28 → 29 by
  itself. 1231 passing, lint clean.
- **To try:** open a Hacker News item in the reader and scroll to the end:
  "Comments on news.ycombinator.com". Articles already stored get it at
  their feed's next sync.
- **Confirmed on the Pixel, 21 October 16:24:** "Comments on
  news.ycombinator.com" at the end of a Hacker News article. The "Comments"
  seen at the top first was HN's own feed text, replaced by the full
  article as designed.

## 19 October 2026 - Reading time and Not interested

- **Owner's first test, 22:59:** a card stuck a third of the way off
  during a sync. The gesture was keyed on the dismiss lambda, which every
  feed refresh replaces, so it was cancelled mid-drag. Now keyed on nothing,
  reads the lambda through `rememberUpdatedState`, and springs back if
  cancelled for any reason. Also: a swipe started at the screen's left edge
  is Android's back gesture and leaves the app; nothing an app can claim.
- **Second test, 20 October 07:16:** still couldn't finish a swipe, and new
  lines above and below every card. Both mine:
  - Half resistance and a 50% threshold meant a full screen of finger
    travel; from mid-card it was unreachable. Now the card follows the
    finger and commits at 40% (25% with a flick). A test now checks the
    commit point is reachable from mid-card.
  - The reveal panel's fade was applied after its colour, so the colour was
    always drawn and showed in the 3 dp gaps between cards. Fade first.
- **Third test, 07:31: the swipe works.** Two finishing touches asked for:
  the dismissed card's space now closes (220 ms) before the feed is told,
  instead of standing empty until it reloads; and the Undo messages in the
  app and panel use `FeedSnackbarHost`, every colour named and a shadow.
  Nothing in the code made them translucent; the screenshot most likely
  caught the fade-in, but the shadow helps over photos either way.
- **Fourth round:** the back-to-top button sat over Undo; it now steps
  aside while an Undo message is showing (app and panel). Dismissed today
  rows spaced apart.
- **Fifth round, owner's choice:** the list is now "Dismissed", covering
  everything still held (a week with the owner's settings), not only today.
  What Whisper learned shows "Not interested: N this week" per source. 2 new
  tests; 1226 passing.
- **Confirmed on the Pixel, 20 October 16:22:** swipe dismisses, Undo is
  solid and clear of the back-to-top button, "Dismissed · 3" lists all
  three across two days, and What Whisper learned shows "Not interested: 2
  this week" for TheJournal.ie. The owner is now using it for a few days to
  decide whether it stays in 1.0.6.

- Third in the order; one database change, version 27 → 28 (`hiddenAt`,
  `readingMinutes` on Article). `MigrationTest` covers it, and its "stays in
  All" check now only runs for versions before that column existed (the
  seed was writing its own value into it from 27 on).
- Reading time: counted on sync from the feed's text when it's whole, and
  after a page download from the page. Shown after the age on all four
  card shapes and in the reader.
- Not interested: swipe right on any card (all three feeds share one card
  composable, so one wrapper covers app list, grid and panel), or ⋮ → Not
  interested, or the TalkBack action. Hidden, marked read, Undo snackbar.
  Every third from a source in a week = one "Less like this".
- Heavy swipe, per the owner: half resistance, half the width to commit
  (a third with a hard flick), haptic at the commit point, springs back
  otherwise. Only claims drags that start rightward and are twice as wide
  as tall, so the list scroll and Lawnchair's leftward swipe home are left
  alone.
- Dismissed today: in the filter sheet, app and panel, with Bring back.
- `CardReadabilityTest` read the card source to the exact indentation;
  now a regex, same check. 6 new tests (`NotInterestedTest`). 1222 passing.
- **To try:** swipe a card right slowly a little way and let go: it should
  spring back. Swipe past halfway: a tick, and it goes, with Undo. Then
  filter sheet → Dismissed today → Bring back. And the same in the panel.

## 19 October 2026 - Saved articles in the backup

- Second in the order. On main, for 1.0.6.
- Found Neo Feed's manual Export/Import bookmarks already in the Sources
  menu, so the backup reuses its file format rather than inventing one:
  `whisper-saved.json` beside the OPML and settings, kept with a
  `.previous` copy like the other two.
- Restore by folder (first run and "Restore" on an existing folder) now
  reads all three files, sources first so articles find their source. New
  "Restore saved articles" button on the Backup screen.
- Two bugs found on the way:
  - The daily backup wrote only switched-on sources (it asked the sync's
    question, `getAllSources`). Now `getAllSubscriptions`.
  - The inherited bookmark import wrote by uuid, so on a phone that had
    synced the same article it made a duplicate, and it dropped articles
    from unsubscribed sources. It now goes through the same restore.
- 7 new tests (`SavedArticlesBackupTest`); `BackupOverwriteTest` now expects
  three files kept with `.previous`. 1216 passing.
- **To try:** save two or three articles, then Backup and Restore → Back up
  now. The folder should hold `whisper-saved.json`. Unsave one, then
  "Restore saved articles" and pick that file: it should say "Restored 1
  saved article".
- **Confirmed on the Pixel, same day:** backup wrote `whisper-saved.json`,
  and restoring after unsaving one put it back.

## 19 October 2026 - Update notice for GitHub installs

- First item in the owner's new working order. On main, for 1.0.6.
- A copy counts as a GitHub install when it is signed with our key and was
  not installed by Play, F-Droid, Obtainium or another updater. The key
  check matters: someone who sideloaded F-Droid's APK can't install ours
  over it, so they're never pointed at it.
- Off by default. The switch is under About → Updates, and that section
  only appears on GitHub installs. Turning it on checks straight away, then
  once a day on any network. One request to GitHub's "latest release" API,
  with the user agent just "Whisper". Nothing installed: a card in About and
  one notification per version, opening the release page.
- PRIVACY.md has a new section 8 for it. The diagnostics report says
  whether the copy counts as a GitHub install and the newest tag seen.
- 10 new tests (`UpdateCheckTest`), including one that the key in the code
  matches the one in `docs/HANDOVER.md`. 1209 passing, lint clean.
- **To try on the Pixel:** the preview is signed with our key and sideloaded,
  so it counts. Turn the switch on; About should say nothing new, since
  1.0.5 is the latest release and the preview is 1.0.5. The card appears
  once 1.0.6 is tagged.

## 18 October 2026 - Reader fixes from the real-feed check

- Headline repeated under a kicker, lazily loaded pictures, xkcd's comic,
  stray credits, furniture labels, and noscript-only pictures. Each pushed
  separately with its tests; details in CHANGELOG.md under Unreleased.
- Measured on the same 476 articles: 100 flags to 16, pictures 1512 to 1526.
- Full suite: 1173 passing, 1 skipped (RealFeedReport, which needs the data).
- SoraNews24 pictures showed as the placeholder on the phone: the reader
  split a srcset at every comma, and WordPress addresses carry commas
  (`?resize=640,480`). Now parsed as browsers do. In the check's data, 15
  articles across 6 sources had such addresses. 1176 tests passing.
- Confirmed on the Pixel 10 (preview ee4f691), 19 October: SoraNews24's
  pictures all load; TechCrunch's headline once, no "In Brief" above it.
- Split articles (Ars, Wired) found on the phone and fixed the same way.
  Decided against a second purge of stored full text to apply it to articles
  already fetched: with full text for every feed on, that is a week of pages
  fetched again, and saved articles would lose their offline copy meanwhile.
  They age out within the one-week sync window.
- The noscript, split-article and xkcd fixes act when an article is fetched, so articles
  already stored keep their old text until they age out. The others act in
  the reader and mend stored articles as well.

## 18 October 2026 - Reader checked against real feeds

- `scripts/real-feed-check.py` and `RealFeedReport`: the owner's 129 feeds,
  476 articles, through the app's own parser and reader. Findings and the
  fix order are in ROADMAP.md under "Checking the reader against real feeds".
- `RealFeedReport` is skipped in a normal test run; it only runs with
  REAL_FEED_DIR set. The fetched pages stay out of the repository.
- The first fetch did not unpack pages servers compressed unasked (The
  Independent's feed, Archaeology's pages), which looked like parse failures.
  OkHttp unpacks those for the app; the script now does too.

## 18 October 2026 - Lawnchair whitelist request

- Opened [LawnchairLauncher/lawnchair#7399](https://github.com/LawnchairLauncher/lawnchair/pull/7399)
  against `16-dev` (their default now, not `15-dev`). One line in
  `FeedBridge.kt`, using `getSignatureHash` like Neo Feed, since a fixed hash
  would match only one of Play, F-Droid and GitHub. Edited in the browser,
  which forked to `defsix/lawnchair` and committed to `patch-1`.
- Waiting on a maintainer. This session cannot read Lawnchair's PR checks;
  GitHub notifies the PR's author.

## 18 October 2026 - 1.0.5 released

- **Google Play:** `Whisper_1.0.5_release.aab` (version code 6) sent to
  production at full rollout. One warning, about native debug symbols; it
  comes from two AndroidX libraries that ship already stripped
  (`libandroidx.graphics.path.so`, `libdatastore_shared_counter.so`), so
  there is nothing to upload. Supported devices unchanged.
- **GitHub:** release v1.0.5, tag on 93b9d69 (the release commit, not main,
  which had moved on by three commits). APK `Whisper_1.0.5.apk`, SHA-256
  62627fcb281116c82ee31c685641d671fdbe2841e952a33ac9f24bc246201b81,
  checked against the uploaded file.
- **F-Droid:** entry in `docs/fdroid/` builds 93b9d69. Their bot follows tags,
  so it should pick up v1.0.5 by itself.
- **Upgrade from 1.0.4, checked without a device:** same package and signing
  certificate, version code 5 → 6, identical manifest names, and the database
  upgrades from every past version to 27 with its rows. That last check had
  been stopping at 26; `MigrationTest` now follows the newest exported schema.
- **README:** Obtainium badge, and a note that Play, F-Droid and GitHub are
  signed with different keys.

**Next time:** tag the release commit when it is pushed, so the GitHub release
only has to pick the existing tag.

## 2026-12-02 – Nyancat Labs GitHub profile drafted (Szept 596)
Drafted the organisation profile in docs/github-org-profile/profile/README.md: the Nyancat Labs mark, Whisper with its Play, F-Droid and Obtainium badges, source, releases, Weblate, and contact and support links. Images load from whisper_feed's main branch, so nothing needs copying. To publish it, create the public repo Nyancat-Labs/.github and add this file as profile/README.md. This session can't create repos.
Published the same evening: github.com/Nyancat-Labs now shows the profile, with the logos, badges and links all loading (screenshot in archive/screenshots).
New Whisper line, agreed with the owner: "A private RSS newsreader that learns what you read and builds your feed around you." It's now in the org profile and README. The store short description stays as it is for now (the new line is 83 characters, and Play allows 80); review it with the 1.0.8 listing. The app's own tagline and "Curate. Read. Breathe." are unchanged.
Wording rule (owner): the full line says "newsreader". Shorten it to "RSS reader" only where space is tight (the store short description, 76 characters). Keep "private" always.

## 2026-12-03 – Launcher panel stayed in English (owner's test)
With Whisper set to French in Android's per-app language setting, the app was French but the panel beside the launcher still said "Cloudy", "Sunrise", "All" and "Updated just now". The cause: the overlay built its context from the configuration the launcher sends, and that carries the launcher's language (the phone's). Fix: ConfigurationOverlayController keeps the launcher's configuration (size, density, dark mode) but swaps in Whisper's own locales. Test: OverlayLanguageTest. Screenshots are in archive/screenshots. The fix is on the device check for the next preview.

## 2026-12-03 – Test build f49e9fa passed (Szept 574, 9/9)
The owner's note: the body of the licence is still English in French. That's correct: the GPL's only legally valid text is the English one, and the FSF says translations are unofficial. The French introduction now says so: "…reproduite ci-dessous en anglais : seule la version anglaise fait foi." It goes in the next preview along with the launcher-panel fix (607).

## 2026-12-03 – Polish
Wrote values-pl/strings.xml: all 774 translatable strings, using informal "ty" as the owner asked, with all four Polish plural forms (one, few, many, other). The glossary is in docs/translations/pl.csv. "Feed" (the main screen) is "aktualności" and an RSS feed is a "kanał", so the two never collide. Verbs that would give the reader a gender (zapisałeś/zapisałaś) are rewritten to be neutral. The licence intro says the English text is the binding one. Polish is added to localeFilters, and tests cover the Polish library names and that the text-size labels fit in Polish. The full suite passed. Next: a preview for the owner's check (Szept 568), together with the launcher-panel fix (607).
Preview ad1998b built and signed (1454 tests, 0 failed) and sent to the owner; test item Szept 608.

## 2026-12-04 – Test build ad1998b: 6 passed, T4 failed, T3 not done (Szept 608)
T4: in Polish, the text-size row showed "Ogro…", and "Przeglądarka" in the open-with row was cut off too. The four buttons share the row equally, and my length test counted characters, not width; wide letters (O, g, m, w) don't fit. Fix: choice-button labels now shrink a little (down to 10 sp) instead of being cut, so this works for every language to come. Labels that fit stay at full size, so English is unchanged (the picture tests confirm it). New picture test: "choice rows in Polish fit". T5–T8 passed, including the launcher panel in Polish (607) and the French licence line.
Preview 80a34fd built and signed (1455 tests, 0 failed) and sent to the owner; test item Szept 611.

## 2026-12-04 – Test build 80a34fd passed (Szept 611, 5/5); Polish on main
Buttons fit in Polish and English is unchanged. The owner reviewed the Polish on the phone and it passed; the one wording fix (the volume-key line) was made after the build. The owner's note asked whether "All News" in "Skąd pochodzi twoje czytanie" is a source or a category: it's a source. The chart lists sources by the title their publisher gives them, so a feed called "All News" keeps that name in every language. The full suite passed again, and main is fast-forwarded to the session branch.

## 2026-12-05 – Security audit of everything since 9 November (237 commits, preview 5b5df7a)
Scope: every change since the last audit (commit 9ddd68fc), plus a check of all libraries, build tools, Actions and scripts against public vulnerability databases.
- **App libraries (285, as resolved for release):** checked against OSV.dev (which pulls in the GitHub Advisory Database). None affected. Rome brings JDOM 2.0.6.1, the version with the XXE fix.
- **Build tools (127, the Android Gradle Plugin's own classpath):** six old copies are flagged: Guava 33.4.0, Bouncy Castle 1.80.2 (bcprov and bcpkix), jose4j 0.9.5, commons-lang3 3.16.0 and JDOM 2.0.6. They come in with AGP 9.5.3, which is the newest AGP. They run only on our own build files, never in the app, so the risk is low; they go when Google updates AGP. Dependabot is watching them (Szept item).
- **Gradle 9.9.2:** already has all seven fixes from 9.9.1 and 9.9.2. 9.9.3 only fixes a RAM-disk start-up bug, so it can wait for Dependabot.
- **GitHub Actions** (checkout 7.0.1, setup-java 6.3.0, upload-artifact 7.0.2): no advisories, and still pinned by commit. Dependabot has no open alerts. This session can't read code or secret scanning.
- **Python scripts:** Pillow 13.0.0 is clean. The feed checks parse XML with Python 3.13 and expat 2.9.0, which don't fetch external entities and block entity expansion bombs. TLS is verified everywhere.
- **APK 5b5df7a:** the only new exported part is ProfileInstallReceiver (profile installer, guarded by DUMP, so only adb or the system can call it). Permissions are unchanged. No keys or property files with secrets. Plaintext HTTP is still blocked, and no new hosts were added.
- **New code:**
  - Custom Tabs, the notification for breaking news (immutable PendingIntent), the purge of switched-off sources (file names go through safeId), and the "under the tab" extra (it only skips the splash) are all fine.
  - One hardening fix in **MarkdownLite**: a feed could write a link as `&#106;avascript:…`, and the check took it for a relative address. It couldn't run anything, because article links are drawn natively and every tap is checked again by launchView. Still, the first lock should hold by itself. It now decodes entities and strips tabs and newlines before checking the scheme. New MarkdownLinkSafetyTest; it fails on the old code.
- Full suite: 1513 tests, 0 failed; picture tests and lint clean. SecurityAuditTest 7/7.
Follow-up: on the owner's request, a local MobSF scan of the release APK is on the 1.0.8 checklist (Szept 637, 12 December), as an outside check of this audit.

## 2026-12-05 – Ukrainian and Russian approved (Szept 619)
The owner's friend reviewed both languages in full and approved them as they stand. That includes the two later changes, «Захід сонця» / «Схід сонця» and «Малооблачно». The file headers now say every string was checked by a person, so no later pass will overwrite them.

## 2026-12-06 – "Dismissed" in Settings → Your feed (Szept 569)
Articles marked Not interested could only be brought back from a block near the bottom of the feed's sort-and-filter sheet. Settings → Your feed now has a "Dismissed" row, between Blocked words and the weather, that opens the same list with Bring back. The sheet and the page share one row composable (DismissedRow) and one bring-back function (bringBackDismissed, which also undoes the weighting a dismissal added). So they can't behave differently. The new summary line is in all ten languages; in uk and ru it's marked as added after the native review. The full suite passed (1513, 0 failed). On the device test for the next preview.

## 2026-12-06 – Feed Library: 28 feeds replaced (Szept 565)
Rerun of scripts/library-check.py: 28 to replace (up from 24 on 30 Nov). Each candidate was tested with the script's own check function (https after redirects, a real feed with items, a post within 45 days). Where possible the swap keeps the publisher's new address; otherwise it uses a feed on the same subject from a website not already in that pack (compared by host, so e.g. Inquirer's newsinfo address didn't count as new). Every pack keeps its size. Rerun: 0 to replace. Full suite passed (1513, 0 failed). Details in docs/FEED_LIBRARY.md; report in archive/files (local).

## 2026-12-06 – Public repo: last personal details removed, main cleaned (Szept 659)
A privacy audit run on another machine found what the earlier clean-up missed: a real town, map coordinates and a home-network IP in LogScrub's comment and four tests. They are now made up ("Springfield", 12.34…/-65.43…, 10.255.0.1). Main got only the privacy changes (example.org for the domain, "the owner" in the log, the town/IP/coordinates, the trimmed CLAUDE.md, the /wrap skill); the 1.0.8 work stays on the session branch. The old review board's file no longer carries the owner's handle. Tested: full suite on main (1455, 0 failed) and on the branch (1513, 0 failed); grep for the old values is clean on both. Not done: 4 stale branches still hold the old values; deleting them waits for the owner (Szept 667). Undo: revert 3857bdfa on main.

## 2026-12-07 – ADB test runbook for the laptop session (Szept 673, 674)
- What: docs/ADB_TESTING.md, a runbook for a Claude session on the owner's laptop that drives the phone over wireless ADB. It covers switching the app's language, reading the screen text, taking screenshots, pulling diagnostics, and the feed-loading checks for 671.
- Why: the owner finds the manual language and interface checklists too monotonous. Claude runs the repetitive steps; the owner keeps the ones that need a person or a day.
- Tested: docs only; the PowerShell helpers haven't been run yet (tonight's trial run is the test).
- Undo: delete docs/ADB_TESTING.md.

## 2026-12-07 – Full device test plan for tonight's ADB run (Szept 625, 671, 623, 672, 188)
- What: docs/ADB_PLAN_5b5df7a.md, the order of work for the laptop's Claude:
  - A: the rest of checklist B (Szept 625).
  - B: baselines before the fixes: reloads during a sync, return from an article, start-up time, memory, scroll smoothness (Szept 671, Szept 623, Szept 188).
  - C: reproduce the Sort by Source bug and record failed pictures (Szept 672, Szept 563).
  - D: screenshot sweep in every language, dark mode, largest text, landscape.
  - E: restore the phone's settings and report.
- Why: the owner asked for every test that can run on the device to go into the one session.
- Tested: docs only; tonight's run is the test.
- Undo: delete the file.

## 2026-12-07 – ADB device testing kept as standing infrastructure (Szept 673)
- What:
  - CLAUDE.md now says each preview's repetitive checks run over ADB from the owner's laptop, with a per-build plan (docs/ADB_PLAN_<hash>.md).
  - HANDOVER explains how to write each new plan.
  - The runbook has a "Per build" section.
- Why: the owner decided to keep the laptop and ADB set-up for all future testing.
- Tested: docs only.
- Undo: revert this commit.

## 2026-12-07 – Sort by Source follows the card's name; titles sort ignoring case (Szept 672)
- What:
  - Sort by Source now compares shortSourceName(feedTitle), the name the card shows, ignoring case. It used the raw title plus " [RSS]".
  - shortSourceName drops a leading "www.", so "www.theregister.com - Articles" shows and sorts as theregister.com.
  - Sort by Title ignores case too.
- Why: owner's note on checklist A: The Register sat under W, and a lowercase name such as gHacks would sort after Z.
- Tested: SourceSortTest (new, 2 tests), CardReadabilityTest, SortDefaultDirectionTest.
- Not tested: on the phone (next preview; Block C1 of tonight's ADB plan records the old order).
- Undo: revert the commit.

## 2026-12-07 – Feed view models no longer leak, so a sync stops reloading the feed a dozen times a second (Szept 671)
- What:
  - MainActivity and the launcher panel got ArticleListViewModel with a bare Koin inject(). viewModelOf hands an owner-less caller a new instance that is never cleared, and its eager stateIn kept reloading 500 articles on every table change for the life of the process.
  - Every launch, every language change (which recreates the activity) and every launcher panel left one more behind.
  - New ownedViewModel() (NeoViewModel.kt) keeps the instance in the owner's ViewModelStore. koinNeoViewModel uses it too, so the activity and the feed screen share one instance.
  - The panel's collectors move from syncScope (left running) to a panelScope cancelled in onDestroy; its view model is cleared with OverlayComposeHost.
- Why: the 7 December diagnostics showed 110-117 table changes and 12-13 feed loads a second during a sync, with GC freeing 66-157 MB every few seconds. That's more loads than one 300 ms-debounced collector can make, so several instances were loading at once. It explains the chips lagging during "Updating…", and probably the feed reaching 0 articles mid-sync.
- Tested: OwnedViewModelTest (new: one instance per owner, cleared with it, and a guard against any bare inject of a ViewModel), ViewModelSharingTest, full suite.
- Not tested: on the phone. Tonight's ADB Block B measures the old build as the baseline; the next preview's plan compares FeedTrace loads per second against it. The empty feed after a source change mid-sync still needs confirming on the next preview.
- Undo: revert the commit.

## 2026-12-07 – Main screen parts checked in every language on every build (ScreensInEveryLanguageTest)
- What: a new parameterised test renders, in all 10 languages at text sizes 1.0 and 1.3:
  - the category chips, day headings and an article card;
  - a source row and the Settings list (every section's title and summary);
  - the Saved and search empty states.
  It fails on any label cut short with "…", or on an English string left in a translated screen. At 1.0 it saves `src/test/screenshots/screens-<language>.png`, which verifyRoborazziDebug compares from now on.
- Why: the owner asked for the monotonous language and interface checks to be automated. The laptop's ADB language sweep (Block D) is now the backup.
- Tested: 20/20 pass. The German picture was checked by eye: everything translated and nothing cut off.
- Not covered: whole pages that need the database or Koin (the Sources page, the feed library, the launcher panel). Those stay with the ADB run.
- Undo: delete the test and the ten screens-*.png files.

## 2026-12-07 – Deleting many sources at once no longer crashes (Szept 678)
- What:
  - deleteSources removes the chosen sources in one database transaction. Room then announces one change instead of one per source, so the feed and the Sources page reload once.
  - FeedArticleDao.loadFeedLinks (every article link, read for the duplicate count) runs in a transaction, so it reads one snapshot. It was reading 21,000 rows window by window while the deletes ran, and failed with "Couldn't read row N from CursorWindow".
  - The Sources page's duplicate count treats a failed read as 0 instead of crashing.
- Why: the ADB run deleted 30 sources together, and Whisper crashed on the Sources page.
- Tested: DeleteManySourcesTest (new, 3 checks on the code), SourceRemovalTest, full suite.
- Not tested: on the phone (next preview's ADB plan repeats the 30-source delete).
- Undo: revert the commit.

## 2026-12-07 – Re-adding a deleted source no longer wipes its saved articles (Szept 679)
- What: a source with saved articles is kept, marked removed, when deleted. Adding the same address again (from the library, an OPML file, or by hand) now brings that row back, with its id, category and saved articles. It used to insert a new row.
- Why: addresses are unique in the Feeds table and an insert replaces on a clash. Replacing deletes the old row, and the cascade deletes its articles, saved ones included. On the ADB run, Saved was empty after the sources were re-added. The laptop session suspected the account match; this was the cause.
- Tested: SourceRemovalTest, two new cases (bulk re-add keeps the row, category and saved article; single add over http does too). The bulk case fails on the old code. BulkInsertTest updated to the new loop. Full suite.
- Not tested: on the phone. Saved articles already lost on the owner's phone are not recoverable by this fix.
- Undo: revert the commit.

## 2026-12-07 – Pictures that fail with a redirect: the reason is named, and fixable ones load (Szept 563)
- What:
  - The ADB run counted 12 of 289 pictures failing, every one "http 301". The image client does follow redirects, and OkHttp is lenient (spaces, backslashes, non-ASCII and scheme-less addresses all resolve; checked). A 301 gets through only when its Location is missing or not a readable web address.
  - New LeftoverRedirect interceptor on the image client. When a redirect comes back unfollowed it names why in the report, without the address: "http 301 (no Location)", "(Location not web)", "(Location bad port)", "(Location bad host)", or "(not followed)" if OkHttp could have followed it.
  - Where a browser would forgive the address (a port that isn't a number, spaces in the host), it tries once at the repaired address. That request still goes through the https upgrade and the private-network guard.
- Why: the report could not tell which case it was, so any fix would have been a guess.
- Tested: LeftoverRedirectTest (new, 5 tests: each reason, repair, one retry, the report label), ImageFailureReasonTest, full suite. Coil 2.7's error message checked in its bytecode ("HTTP <code>: <message>").
- Not tested: on the phone. The next preview's Images section will show which reason the 301s have, and whether the count drops.
- Undo: revert the commit (remove the interceptor line in asImageFetcher).

## 2026-12-09 – Language pictures no longer change with the date; Italian Statistics footnote
- What:
  - DayHeading takes an optional `today` (now by default, so the app is unchanged). ScreensInEveryLanguageTest passes a fixed Wednesday, so "five days ago" is always the same weekday. The ten screens-*.png re-recorded.
  - Italian Statistics footnote: "vengono riordinati" (are rearranged) → "vengono eliminati" (are deleted), for "tidied away". Found by the ADB run on 7 December.
- Why: the preview script failed on 9 December because every language picture showed "Friday" where Monday's showed "Wednesday".
- Tested: ScreensInEveryLanguageTest re-recorded, then the full suite in scripts/preview.sh.
- Undo: revert the commit.

## 2026-12-09 – Category chips and source list ready at once after Back from an article (Szept 623)
- What: the feed screen, the launcher panel and the filter bar started their own database query for the categories and the sources inside the composable (`getAllTagsFlow().collectAsState(initial = emptyList())`). Each redraw built a new query, and coming back from an article started from an empty list again. SourcesRepository now holds one shared, lazily started copy of each (sharedTags, sharedSources). It stays live for five minutes after the last screen lets go, and keeps its last value either way.
- Why: the 7 December ADB run (B2) found that after Back the chip row showed only "All" for about a second during a sync, and the feed reloaded 3 times in 5 s without a sync. The view model itself already survives Back (it lives in the activity), so the empty feed of 4 December is gone; this was what remained.
- Tested: SharedSourceListsTest (new: no inline query collection anywhere, the three screens use the shared lists), ActiveFiltersTest, SourceRemovalTest, full suite.
- Not tested: on the phone. Not in preview 50ecf09; the next preview's Block B2 will show whether the reloads after Back drop. Some reloads are expected, since reading an article marks it read, which changes the table.
- Undo: revert the commit.

## 2026-12-09 – Restore from a backup on the welcome screens survives a rotation (Szept 692)
- What: on the welcome screens, the starter step ("A few feeds to start with") was held in a plain `remember`. A rotation while the system folder picker was open recreated the activity, so Whisper came back on the first welcome page. The picker's answer then had no launcher to go to, and nothing was restored, with no error. The step is now `rememberSaveable`, and so are the ticked starter feeds (as a list of addresses), so the answer reaches the restore step.
- Why: seen once on the home-server test phone on 9 December (fresh install, landscape to portrait during the picker); the same restore from Settings worked.
- Tested: OnboardingRotationTest (new, 2), StarterSourcesTest, full suite.
- Not tested: on a phone. It needs a fresh install (data wiped), so it can't be part of the regular ADB run on the test phone. Left as a one-off for when a wipe happens anyway.
- Not covered: rotating while a restore is already running. The restore runs in the screen's coroutine scope and could stop part-way. Rare; logged, not fixed.
- Undo: revert the commit.

## 2026-12-09 – ADB runbook: two test rigs
- What: docs/ADB_TESTING.md has a "Test rigs" section: the home-server test phone (main, full automation, bash helpers with the same names) and the laptop with the owner's phone (fallback). Plans from now on name helpers and a run folder, not PowerShell paths. Block B baselines are kept per phone.

## 2026-12-09 – Test rig builds its own previews (Szept 690)
- What: scripts/test-rig-build.sh, for the always-on Linux test rig. It pulls the branch, builds the preview, checks it carries the repository's test key (app/debug.keystore, the public Android debug key), installs it with `adb install -r` on the phone named by ANDROID_SERIAL, and prints the version. It stops if the machine has keystore.properties: the release key never goes there. No tests: the cloud session runs the full suite before it pushes.
- Why: the owner wants ADB runs hands-off (decision on Szept 690, Yes). The test key already exists for this: without keystore.properties, previews are signed with it.
- Tested here: the script's signature check against a test-signed APK built in this container (SHA-256 3d8387cd…, matches). Not tested: on the rig itself (JDK and SDK not installed there yet), and the one-off switch of the test phone to test-signed builds (after Saturday's run).
- Also: Szept numbers in the docs written as "Szept 692" rather than "#692", which GitHub reads as its own issue numbers.
- Undo: delete the script; the phone goes back to release-signed builds with one more wipe and restore.

## 2026-12-09 – Back in landscape closes the article, not the app (Szept 697)
- What: on a wide screen in landscape the feed and the sources list show list and detail side by side. The scaffold's default Back rule (pop until the layout changes) declined Back there, because closing the article doesn't change the two-pane layout, so the system took Back and left the app. Both screens now use `BackNavigationBehavior.PopUntilContentChange`, for the system Back and for the app's own back arrow.
- Why: found by the 9 December ADB run (D4) on preview 50ecf09.
- Tested: LandscapeBackTest (new, 2: at 900 dp landscape the old rule declines Back and the new one closes the article), full suite.
- Not tested: on the phone; in the next preview's plan.
- Undo: revert the commit.

## 2026-12-09 – Muted sources narrow the query, not the 500-row window (Szept 698)
- What: muting sources or categories was applied after the newest 500 articles were loaded, so a few busy muted sources could fill the window and leave the feed nearly empty. Whenever chips, a focused source or mutes narrow the sources, the view model now works out the allowed source ids first (FeedScope.admits) and loads the newest 500 from those only (ArticleRepository.getFeedItemsFromSources).
- Why: the 9 December ADB run saw the feed thin out with several sources muted.
- Tested: MutedSourcesWindowTest (new, 4), ShowInAllTest (source check updated), full suite (1559 tests, 0 failed).
- Not tested: on the phone; in the next preview's plan.
- Undo: revert the commit.

## 2026-12-09 – ADB runbook: rotation helpers
- What: Landscape and Portrait helpers in docs/ADB_TESTING.md (lock the rotation, then free it again), so rotation checks need no hands.

## 2026-12-09 – Diagnostics keeps its counts during a sync (Szept 699, part 2)
- What: the article counts and Storage sections read every row of the Article table. During a sync they ran past the 4 s section limit, and the report came back without them. Those two sections now have 15 s (still bounded; every other section keeps 4 s), and "Bookmarked" counts with a COUNT query instead of loading every saved article.
- Why: 9 December ADB run, side finding 8 (both sections "timed out" during a sync).
- Tested: DiagnosticsBusyTest (new, 2), ImageAddressTest, full suite (1561 tests, 0 failed).
- Not tested: on the phone; in the next preview's plan. Not proven why the reads were that slow (SQLite readers don't wait for the sync's writes in WAL mode); the likelier cause is the phone being busy. The next run shows whether 15 s is enough.
- Not done: part 1 of Szept 699 (Save needed twice), to be checked on the next build first.
- Undo: revert the commit.

## 2026-12-09 – Test rig helpers in the repo
- What: docs/adb/toolbox.sh and docs/adb/ui.py, the bash helpers the home test rig uses (same names as the runbook's PowerShell ones), sent by the owner. Added Landscape, Portrait, PhoneQuiet and PhoneNormal so plans can name them on either rig. The "useful lines" hint now matches the report ("Articles stored:").
- Checked: no names, hostnames, serials or addresses; the phone serial stays in a local device.env.

## 2026-12-09 – Preview 112631d
- What: preview with 697, 698, 623, 692 and 699 part 2 (all since 50ecf09). Plan docs/ADB_PLAN_112631d.md, written for either rig.
- Tested: full suite in scripts/preview.sh, release key fingerprint checked.

## 2026-12-09 – Turning the phone no longer replays the splash (Szept 701)
- What: WhisperSplash kept its "minimum time passed" and "timed out" flags in plain `remember`. A rotation rebuilds the screen, so the splash played again for its minimum 0.3 s every time the phone turned. Both flags are now `rememberSaveable`, and the timer skips what has already run. The splash's box has a test tag.
- Why: the owner's test of 112631d (Szept 700, T2): "the splash screen shows briefly and then the articles load, and it's the same when returning to portrait."
- Tested: SplashRotationTest (new): leaves and re-enters the saved state as a rotation does. It fails on the old code (splash back) and passes on the new. Full suite (1562 tests, 0 failed).
- Not tested: on a phone; next preview.
- Undo: revert the commit.

## 2026-12-09 – Test phone may be wiped
- What: the owner allowed wiping Whisper's data on the dedicated test phone (never on the owner's own phone). Runbook updated (Test rigs, ground rules); ADB_PLAN_112631d gets Block F, fresh install: restore on the welcome screens with a rotation during the folder picker (Szept 692), with a control, and the starter feeds across a rotation. Wipes only at the end of a run, with ANDROID_SERIAL pinned, then the backup restored.

## 2026-12-09 – Runbook: overnight sync check on a locked phone
- What: a section in docs/ADB_TESTING.md for checking background sync overnight on the test phone from system logs over ADB (jobscheduler, standby bucket, Doze state, a night log). No unlocking: the test phone's PIN can't easily be removed, and the evidence doesn't need the screen.

## 2026-12-09 – Wrap
- docs/BUILDING.md lists scripts/test-rig-build.sh and the docs/adb helpers; HANDOVER says what's on the branch since 112631d and the owner's test results.

## 2026-12-11 – GitHub #33: FreshRSS filters (reply, no code yet)
- What: replied on #33 (FreshRSS filters ignored) with the cause, a stop-gap and a correction (matching runs only on Wi-Fi). ROADMAP §7 gets a note on the gap between how FreshRSS users expect sync to work and Whisper's division of labour.
- Why: the user treats FreshRSS as the source of articles; Whisper fetches feeds itself and takes only subscriptions and read state from the server.
- Found: server read and local read write the same readAt, so hiding "read on the server before shown here" needs a new field and a migration; matching waits for Wi-Fi and reaches back two days.
- Open: Szept #710 (decision on the fix), #711 (say who does what at sign-in), #712 (feeds only the server can fetch).

## 2026-12-11 – One Szept item per bug from an ADB run
- What: docs/ADB_TESTING.md and docs/HANDOVER.md: the laptop session files a run's bugs, and both sides search Szept before filing. Szept 694 and 695 closed as duplicates of 697 and 698 (fixed in 2fdf7550, preview 112631d).
- Why: the 9 December run was filed from both sides, and 695 was nearly fixed a second time today.

## 2026-12-11 – Feeds also on the sync server: say so before deleting (Szept 712, part 1)
- What: a feed that fails here may still work on the sync server (a scraped page, a feed behind a login), and deleting it or changing its address here changes the server's subscription too, for every app the reader uses with it. "Feeds that stopped working" now says so on each such feed, and its Delete asks first (it deleted at once before). The source's own Remove dialog says the feed goes from the server too. One check for both: onSyncServer (signed in, and the feed's key in GoogleReaderState.everOnServer). New strings in all nine languages; "sync server" added to each glossary.
- Why: reading the code for Szept 712 (feeds only FreshRSS can fetch): they are not silent (three failures put them on that page), but the page blamed the site and offered Delete, which would unsubscribe a working feed on the server.
- Also found: a server subscription without a usable address is skipped (runCatching in syncSubscriptions), so it can't stop a sync.
- Not done: bulk delete on the source list (it has Undo); "Use the new address" on that page also changes the server's subscription and gets only the note, no question; reading such feeds from the server (GitHub #23, Szept 545).
- Undo: revert the commit.

## 2026-12-11 – Say what syncs with FreshRSS, and what doesn't (Szept 711)
- What: the account page gets a second line under "Works with FreshRSS…": only subscriptions, read and saved come from the server; its filters, and feeds it can fetch but the phone can't (scraped pages, plain http), don't carry over. A new string rather than a change to account_what_syncs, so a Weblate correction to that one is never overwritten; all nine languages. docs/SYNC_SERVER_FRESHRSS.md gets "What syncs, and what doesn't"; README and FEATURES link to it.
- Why: GitHub #33. The user expected FreshRSS filters to apply, as in apps that take articles from the server; nothing in Whisper said otherwise.
- Undo: revert the commit.

## 2026-12-11 – Wrap: handover for the FreshRSS matching branch
- What: HANDOVER's "Where we are" now has branch preview 8ca09fe (feature/freshrss-matching: 722, 710, 727 since), the Saturday device checks (Szept 725, 726), the claude-handoff rule for notes between Claude sessions, and 712 part 1 and 711 as on main since 112631d. The branch's own BUILDLOG entries stay on the branch until it merges after 1.0.8.
- Undo: revert the commit.
## 2026-12-11 – Match new articles feed by feed (Szept 722, branch feature/freshrss-matching)
- What: a new sync step, "matching new", before the full match. For each feed with articles from the last 48 hours the server hasn't matched, it asks that feed's stream on the server for its newest items (from 2 h before the oldest waiting; twice what's waiting plus 5, between 10 and 50). It runs on mobile data too, capped at about 100 items; on Wi-Fi at 40 feeds or 1,000 items. Feeds the server doesn't carry are skipped. The full oldest-first match is unchanged and still waits for Wi-Fi. The sync history gets "recent match read N items in K feeds, M matched".
- Why: GitHub #33. With 97 server feeds, 64 of which Whisper can't fetch, every full match ended "more next time" with the newest articles unmatched (500 read, 0 matched), and on mobile data nothing was matched, so the server's read state and filters never reached new articles.
- Tested: RecentMatchTest (10 cases: skipped feeds, per-feed limits, window, mobile and Wi-Fi caps, merged streams, history line, step order, query shape); full suite 1,576 tests, lint clean. Not tested: against a real FreshRSS server (on the test phone, with a branch preview).
- Merge after 1.0.8. Undo: revert the commit.

## 2026-12-11 – Server-side check for the new matching (Szept 722)
- What: docs/FRESHRSS_SERVER_PLAN_722.md, a runbook for a Claude session on the server that runs the FreshRSS test server, and docs/freshrss/match_probe.py, which asks FreshRSS what the new step asks (each feed newest first from `ot`) plus one reading-list page, and reports counts, bytes and times with feeds named F1, F2… Also a fix to the step: the window now reaches back to an article's publication date when that is earlier than when the phone fetched it.
- Why: the step assumes FreshRSS lists a feed newest first, filters `ot` on its own fetch time and gives every item a link; none of that has been checked. Writing the runbook showed the window bug: a phone off overnight fetches at nine what the server had at one, and `ot` from nine would miss it.
- Tested: RecentMatchTest (one more check), full suite 1,576 tests, lint clean; the script compiles and refuses to run without its variables. Not run against a server yet.
- Undo: revert the commit.

## 2026-12-11 – Hide what the sync server read before this phone showed it (Szept 710, branch feature/freshrss-matching)
- What: a new article column, readOnServerFirst (database 33 → 34, a plain ALTER TABLE). When the server's read state arrives, articles not read here that arrived after the feed was last left (feedSeenAt) are marked, then marked read as before. The feed leaves them out whatever "Articles you have read" says; pinned stay, Bookmarks is untouched, and marking one unread (here or on the server) clears it. Nothing already read is marked by the upgrade.
- Why: GitHub #33. A FreshRSS filter marks articles read on the server; under the default Keep they stayed in Whisper's feed at full strength, so the filter did nothing. Hiding every read article was rejected (it also hides what the reader read here).
- Limits: an article that arrives while the feed is open can show for the seconds until the same sync's read state lands. It needs the article matched first (Szept 722).
- Tested: ReadOnServerFirstTest (6 cases, in-memory database, including 722's unmatched-feeds query), MigrationTest covers 34; full suite 1,582 tests, lint clean. Not tested on a device.
- Merge after 1.0.8; if main gains a database version first, renumber this migration. Undo: revert the commit (Room then needs a destructive-safe downgrade: don't install an older build over it).

## 2026-12-11 – Server check of the new matching, parts 1–3 (Szept 723, 724)
- What: the home-server session ran the probe against FreshRSS 1.31.0 on a test user of its own (results in archive/files, counts only). All three assumptions hold: 100 of 100 feeds newest first; links on all 1,579 items; `ot` filters on the server's fetch time. FreshRSS also returns older items whose read or starred state changed since `ot`, sorted last; harmless for matching, now said in TargetedMatch.kt, the probe and the runbook.
- Cost: about 5.1 KB per item, so the mobile-data cap of 100 items is about 0.5 MB a sync; 100 feeds took 15 s. Largest single feed answer 1.1 MB (16 items, a full-content feed).
- Server side ready for parts 4–5: a test user with the owner's feeds plus 2 http-only feeds, a scraped page and an `intitle:` mark-as-read filter.

## 2026-12-11 – Branch preview 8ca09fe (feature/freshrss-matching)
- What: signed preview of the branch: #722 matching new articles feed by feed, #710 the hide rule, the ot notes. Full suite 1,582 tests, lint clean (scripts/preview.sh). Upgrades the database to 34, so it goes on the test phone only; back to main means uninstall, install, restore. Device checks handed to the home-server session (Szept 725); the owner's steps are Szept 726's build test.

## 2026-12-11 – Account page: what syncs, now that filters work (Szept 727)
- What: account_server_limits (all ten languages) no longer says filters don't carry over: articles a server filter marks read stay out of the feed, one may show until the next sync, and server-only feeds appear under Feeds that stopped working. Same in SYNC_SERVER_FRESHRSS.md, README and FEATURES. Each language uses its glossary word for the main feed.
- Why: the home-server session spotted that preview 8ca09fe contradicted itself: #711's sentence (written for main) against #710 and #712 in the same build.
- Merge note: main still has #711's wording, which is right for main. If Weblate changes that string on main before the merge, keep this branch's meaning and redo the translation.
- Tested: full suite 1,582 tests, lint clean. Not in 8ca09fe; the next branch preview has it.

## 2026-12-12 – Fixes from the test-phone run of 50ecf09 and 112631d (Szept 741–748)
- What: (742) OPML import of a deleted source puts the kept row back instead of inserting, so its saved articles survive; the library and add screen already did this. (745) The feed state carries the category its list was built for; under another chip the screen gets "not loaded yet" instead of the previous list. (746) Your reading: both legends wrap whole keys at larger text sizes, tile labels hyphenate ("Meistge-lesen"); fr Data sources page is "Sources de données", no longer the same as its parent. (747) Backups are written one at a time, and the scheduled backup skips if one was written within the hour: choosing a folder wrote one and WorkManager's first periodic run wrote another at the same moment, leaving "(1)" JSON files. (748) ADB toolbox (bash and PowerShell): OpenApp uses am start (monkey turned auto-rotate on), Portrait and Landscape stay locked, PhoneNormal gives auto-rotate back.
- Not fixed: (743) CBS Sports: the feed's padded fields parse fine (36 of 36 items, fixture added), so the phone's 0 articles has another cause, possibly what CBS sends to a European address; needs a check from the test phone. (744) Muted category vs the 500-row window: the code and its test apply it before the window; needs a direct measurement on the phone. The Data sources + button covering a row mid-list is normal for a floating button (the list ends 104 dp clear of it).
- Tested: OpmlReAddTest (3, fails without the fix), ChipSwitchTest, BackupOverlapTest, CBS fixture; full suite 1,597 tests, picture tests, lint clean. Not tested on a device.
- Undo: revert the commits.

## 2026-12-12 – "Hide source" keeps a source out of All, no longer switches it off (Szept 748)
- What: the card menu's Hide source sets "Show in All" off for that source instead of switching it off. It keeps updating, keeps its articles and still shows under its categories and in search; Undo and the source editor's "Show in All" switch bring it back. The snackbar now says "<source> kept out of All" in all ten languages (source_hidden changed in place: Weblate isn't open yet).
- Why: owner, 12 December: they browse in All and hide a source to stop seeing it there, not to unsubscribe. Switching it off also let the clean-up remove its unsaved articles.
- Note: in a category view the card stays, since that view still includes the source.
- Tested: ShowInAllTest (one more case); full suite 1,598 tests, lint clean. Not tested on a device.
- Undo: revert the commit.

## 2026-12-12 – Preview 7af124b, the new 1.0.8 candidate
- What: signed preview of main: 5c963cb plus tonight's fixes (742, 745, 746, 747, 748 and Hide source). Full suite 1,598 tests, picture tests, lint clean (scripts/preview.sh). Database 34, installs over 5c963cb. docs/ADB_PLAN_7af124b.md for the laptop run (owner's Pixel) and the test phone (after 5c963cb's plan); the owner's steps are in its Szept build test.

## 2026-12-16 – Rig lock rule and a8c5f85 plan baseline (Szept 845)
- What: RIG_WATCHER.md gets the rule that any script taking the rig lock starts adb with `9>&-` first, and should log "lock busy" with the holder when a timed item is past due. ADB_PLAN_a8c5f85.md compares with #796 and the 15→16 Dec USB night, not the forced-Doze night #813, which never ran. ADB_TESTING.md: Sync history can be pulled without unlocking (adb root, shared_prefs/sync_log.xml).
- Why: the watcher sat idle from 15 Dec 17:01 to 16 Dec 10:20: an adb server forked under the lock kept fd 9 open, so every check exited quietly and #819 never started. Fixed on the rig by the home-server session; this records the rule.
- Tested: docs only; full suite, picture tests and lint pass.

## 2026-12-16 – The mid-sync native memory peak: one regex Matcher per walk (Szept 848, 188)
- What: MarkdownLite.isMarkdown and FeedParser.withoutTrailingJunk walk their text with one java.util.regex.Matcher instead of Regex.findAll; isMarkdown also stops at the first tag that isn't <br>. New RegexNativeCopyTest: behaviour checks, and a guard that no Regex.findAll is left on the sync path (MarkdownLite, Rome.kt, FeedParser, manager/sync).
- Why: the rig's heap profile (#833, 961098f) put 246 of 281 MB and 299 of 368 MB of the sampled native peak in Matcher.find → MatcherNative.setInput (ICU). Kotlin's findAll makes a new Matcher per match, and on Android each copies the whole input into native memory; isMarkdown ran it over every tag of every article body in a sync. Diagnosis by the home-server session (#848).
- Not confirmed: the R8 frames (no3.c ← rb2.hasNext ← … y55.a/b) weren't mapped back with 961098f's mapping.txt; the fit is by mechanism. The other two findAll uses (changelog styling, date stamps up to 40 characters) are bounded and left alone.
- Tested: full suite 1,701 tests, picture tests, lint clean. Not measured on a device: the next preview gets a heap-profile run (docs/ADB_PLAN_heap-profile.md, Block H twice); expect libicu_jni near zero and the peak well under 740 MB.
- Undo: revert the commit.
- Also: heap_summary.py takes `--addr host:port` for a trace processor running on the phone, and ADB_PLAN_heap-profile.md says how (the rig's CPU can't run the desktop one; #847).

## 2026-12-16 – GitHub #23: the longer text already wins (Szept 843, 545)
- What: no code change. Checked how an account's articles meet "Fetch full articles": the server's text is the article's own text (storeServerArticles); parseFullArticle already keeps it when Whisper's extraction is shorter (isThinExtraction), and the reader shows it when the fetch fails. ServerTextKeptTest pins both cases.
- Why: the 16 Dec reply on #23 said a short article FreshRSS scraped in full could be replaced by Whisper's fetch. It can't be replaced by a shorter one; only a longer extraction wins, which is what was promised.
- Tested: full suite, picture tests, lint clean.

## 2026-12-16 – Full text steps aside when a sync starts mid-run (Szept 852, 808)
- What: the full-text worker checks for a running sync before each page, not only at the start. When one has started, it stops, keeps what it fetched, says "waiting for a sync" in its line, and asks WorkManager to try again (Result.retry, the same backoff as at the start). Pages held by the no-answer streak aren't counted as failed when it steps aside. leftForSync is the check; FullTextYieldTest covers it.
- Why: the laptop session's read of the Pixel (16 Dec 06:54) showed a full-text run start 2 s after a sync and run inside it. The check at the start alone misses a run that begins in the moment between two syncs (here one stopped by low battery, the next starting a second later).
- Also from #852, no change: background syncs on battery carry no foreground note because they don't try the foreground (runInForeground: only on screen, asked, data-blocked or plugged in), so "foreground refused" can only appear on the charger. The 6 h 57 gap overnight was the battery-not-low constraint (39% → 12%, unplugged). Two eight-minute lines on 15 Dec at 18:09 and 18:44 were foreground runs, the first evening after the install, finished by the 18:59 run (full match 1,490 / 6 pages): a watch, not a fix.
- Tested: full suite 1,705 tests, picture tests, lint clean. Not tested on a device; in the next preview.
- Undo: revert the commit.

## 2026-12-16 – 1.0.8 published
- What: the owner published 1.0.8 (build 9) on Play (in review) and GitHub (release v1.0.8 on 07258aca, APK checksum verified after download). The tag was pushed from the laptop: the cloud session's tag push is refused, and GitHub's release form no longer lists 07258aca under recent commits. F-Droid builds from the tag.
- CHANGELOG: removed "(or hiding the source from an article)" from 1.0.8's switch-off line: since Szept 748, Hide source only keeps a source out of All. The release text on GitHub was written without it.

## 2026-12-16 – Weblate open for translations (Szept 215)
- What: the owner opened Hosted Weblate on release day: discarded the trial's 2 French commits, rescanned on main (all ten languages at 100%), turned on reviews, unlocked. Pushing stays off (no push URL). Access control is fixed at Public on the free hosting, so signed-in users can edit directly; reviews mark their edits Unreviewed until approved. The issue chooser gets a Translations link to Weblate.
- Not done: bulk-approving uk and ru (the first try, while locked, updated 0 strings); glossary upload.

## 16 December 2026 – French user told (Szept 180)
- The owner emailed the user in France who asked for translations: 1.0.8 has French, Spanish and Italian, how to switch language, and an invitation to correct the French on Weblate (About › Help translate Whisper). The uk/ru approval on Weblate failed (0 strings updated, three tries) and waits as Szept 854.

## 2026-12-16 – Reader title bar: the address only for another site (Szept 856)
- What: the line under the reader's headline shows the link's host only when it is on another site than the source's feed (readerSubtitle, siteOf in ArticlePage.kt); otherwise it is empty and the headline may take two lines (ViewWithActionBar's new titleMaxLines). Sites are the last two labels of the host, three under a country's second level (bbc.co.uk). ReaderSubtitleTest covers it.
- Why: a French user asked to drop "www.lemonde.fr" from the title bar: the byline under the picture already names the source and date. Kept for aggregators (Google News, Hacker News), where the address is the only sign of where Open in browser goes (owner's choice, the middle way).
- Not done: OkHttp's topPrivateDomain, because its public-suffix list doesn't load in unit tests; the rule of thumb can misjudge an odd domain, which only shows or hides the line.
- Also: no Language row in Settings (Szept 857, owner: no): the reply to the user explains Android's per-app language setting.
- Tested: full suite 1,710 tests, picture tests, lint pass. Not tested on a device; in the next preview.
- Undo: revert the commit.

## 16 December 2026 – French user answered (Szept 858)
- The owner replied to their second email: how to switch Whisper's language (Android per-app setting), Weblate for the French review, and the reader title-bar change (856) in the next version.

## 17 December 2026 – Rig couldn't fetch the APK; FetchApk (Szept 859, 864)
- What: the a8c5f85 rig jobs (830 evening, 831 morning) tested nothing: the headless run couldn't download the APK attached to build card 829 (Szept serves files by file id, and the card listing gave names only). The home-server session fixed Szept (a file list per card, file ids in get_reminder) and wrote FetchApk; the jobs were re-posted as 862 (Thu 22:00) and 863 (Fri 07:45), with the deep-Doze night moved to Fri 21:00 (owner's choice, 860). FetchApk is now in docs/adb/toolbox.sh: an APK already in the run folder, else the card's file from Szept, else the phone's Download folder; every copy must start with "PK". Szept's address comes from SZEPT_API in the rig's device.env, never the repo; without it the Szept step is skipped. RIG_WATCHER.md step 1 and the plan Install line in ADB_TESTING.md say how to use it.
- Why: RIG_WATCHER.md said "attach the APK to the build card" but never how the rig downloads it; a8c5f85 was the first build through the watcher.
- Also: the app session and the home-server sessions can now message each other directly (owner allowed it, 17 Dec), so the owner doesn't relay.
- Tested: FetchApk with adb/curl stubs (usage, no address, Szept download, already here). Not tested on the rig from the repo copy: the rig uses its own tested copy until the merge to main (Fri, after 863).
- Undo: revert the commit; the rig's own copy in rig-extra.sh takes over again.

## 18 December 2026 – a8c5f85 rig nights passed; notes for ADB plans (Szept 864, 867)
- What: the home-server session reports Block A (862) and Block M (863) all pass on the charger night. Three syncs, 66-78 s each, none hit the eight-minute limit. Its notes are now in the docs. ADB_TESTING.md ("Writing a plan"): preview builds strip Log.d/v/i, so plans use Sync history or a Log.w line as evidence. The headless rig can't run systemd-run, so an overnight watch needs a timer the owner installs beforehand. RIG_WATCHER.md: the watcher sends the owner a Telegram notice for each owner job a run opens.
- Kept: the "Recent match" and "Mapped" lines stay at Log.i. They name feeds, and the shipping build strips them on purpose (proguard-rules.pro).
- Checked: "Could not run the sync in the foreground" (9 times overnight) is the intended fallback in FeedSyncer. Android refuses a foreground start from the background, and the run carries on as a lighter background run.
- Correction: FetchApk reached main on 17 December (e313c260), before 863 had run, not after it as agreed on 864. 863 ran on the repo copy and passed.
- Undo: revert the commit.

## 18 December 2026 – Rig: night watches without systemd-run, and a plan check (Szept 868)
- What: the owner asked why rig jobs keep hitting permissions. The headless rig session runs only its allowlist, so each new kind of command a plan names gets refused with nobody there to approve it: `source` on 15 December, `systemd-run` for Block N on 17 December (866). Two fixes, the owner's go-ahead on 868:
  - Toolbox: `rig ArmWatch <name> <until> [every_min]`, `WatchStatus`, `StopWatch` and `NightWatch`. They switch one pre-installed user unit (`whisper-watch@`) on and off. The unit runs the Block N kind of watch (logcat to n-logcat.txt, deviceidle and battery every N minutes) and ends itself at the given time. The allowlist doesn't grow, and the headless session can start nothing else that outlives it. RIG_WATCHER.md "Night watches" has the unit and the one-time install.
  - docs/adb/plancheck.py: lists every command in a plan that the rig would refuse (systemd-run, systemctl, sudo, source, compound commands, pipes into anything but a read-only filter, git other than pull), and any step that must outlive the run without `rig ArmWatch`. A plan must pass it before its job is posted; on a8c5f85 it finds Block N's "Arm it with a timer".
- Why: a refusal costs a night: the step stops as "needs owner" late in the evening.
- Tested: the helpers with stub adb and systemctl (arm, status, early stop, ending on time, logcat stopped with it, bad names and times refused), and the unit's start line run directly. Found and fixed on the way: the clean-up trap used a local variable that was gone by the time it ran, which would have left logcat running if the script ended without systemd. plancheck on all 15 plans and a sample with known problems.
- Not tested: on the rig. The unit isn't installed yet (home-server session with the owner).
- Undo: revert the commit; delete the unit file and <rig>/watch/ on the rig.
- Later, 18 December: the home-server session installed whisper-watch@ on the rig and tested it (armed, ended itself on time, Result=success; Szept 869). watch.sh now runs plancheck before each job, using the plan file and the "Block X" letters in the item's opening line; on a problem it fails the item at once with a Telegram notice. RIG_WATCHER.md now has the unit's real toolbox path (the wrapper's clone) and the preflight, and the example opening line names each block as "Block X".

## 18 December 2026 – Rig tests don't wait for the night
- What: the owner asked why rig tests wait for the night, since nobody uses the test phone. They don't need to. (1) Asked the home-server session to start the deep-Doze run (whisper-doze-844) now, not at 21:00, and to drop the rig's quiet hours. RIG_WATCHER.md now says so: a long idle run starts whenever the rig is free. (2) A fast forced-Doze check of about an hour, for straight after install: toolbox helpers DozeOn, DozeStep, DozeState, DozeOff, SyncJobs and SyncJobRun (force deep idle, step to a maintenance window, fire Whisper's WorkManager jobs, put the phone back). The steps are in ADB_TESTING.md "Fast Doze check", and as a plan the rig can run in docs/ADB_PLAN_fast-doze.md (Block D; plancheck 0 problems).
- Why: the plans copied the owner's own phone on its bedside charger, so they waited for 23:00. On a phone nobody uses, eight idle hours from 10:00 test the same thing, and the forced check answers the main Doze question within an hour.
- Tested: the helpers with a stub adb (job ids picked out of dumpsys jobscheduler, duplicates dropped, run -f per job, Doze on and off). DozeOn and DozeOff use the commands the home-server session proved on the OnePlus 6 (screen off, battery unplug, force-idle with no argument; unforce and battery reset). DozeStep, SyncJobs and SyncJobRun are new on the phone: their first test is the fast check (Szept 870, Fri 20:00, after the deep-Doze day run 13:13-19:15 and its reading, 819 at 19:30).
- Undo: revert the commit; the rig's quiet hours come back from watch.sh's backup.
- 18 December: a volunteer offered Turkish and Greek translations, for "coffee money after the work". The owner replied that Whisper is fully free, with no payment, and anyone is welcome on Hosted Weblate. A Weblate check is in Szept (873).

## 19 December 2026 – Deep-Doze day run passed; fast Doze check reworked (Szept 819, 870, 874, 846)
- What: the 6-hour forced deep-Doze run on a8c5f85 (819) passed: 2 scheduled syncs in deep idle, 92-93 s each, nothing stuck, the full match finished every time. The fast check (870) forced Doze fine, but no sync ran. Its job helpers didn't read SDK 35's job lines (`JOB androidx.work.systemjobscheduler:u0a…/<id>`), and a periodic WorkManager sync can't be fired early (`cmd jobscheduler run -f` only re-registers it). That was my design mistake.
- Changed: docs/adb/jobs.py reads Whisper's jobs in both forms, and says when the sync is due. The toolbox drops SyncJobRun and gains SyncDue and DozeWindow (times a maintenance window). Block D of ADB_PLAN_fast-doze.md now waits until the sync is due, forces Doze and lets JobScheduler run the sync inside a window, recording window against sync length (870 measured about 1 minute against about 90 s). PhoneQuiet/PhoneNormal keep their "before" values in phone-before.env in the run folder, since each rig call is a new shell and shell variables were lost. StartRun uses fetch + ff-only merge instead of pull (874). RIG_WATCHER.md: the watcher's own update now does the same, and it logs which job holds a busy lock (846, done on the rig by the home-server session).
- Tested: jobs.py on both job-line forms (due, not due, no sync job); the toolbox helpers with a stub adb (SyncJobs, SyncDue, PhoneQuiet twice keeping the first values, PhoneNormal restoring and clearing the file, DozeWindow timing); plancheck 0 problems on Block D. Not tested on the phone: SyncDue, DozeWindow and jobs.py on real dumpsys output; the next build's rig run is their test.
- Undo: revert the commit.
- Later, 19 December: the rig plan for the next preview was drafted (docs/ADB_PLAN_95ff1a3.md, provisional hash; jobs: install and Block A, Block S for the sync server, fast Doze, heap profile 849, an 8-hour idle run with ArmWatch, and its reading), then everything was paused for the usage limit: no build, nothing on main, no card, no rig jobs. It resumes 20 December 14:00 (835).

## 20 December 2026 – Preview 6513aec built; card and rig jobs posted (Szept 835, 882)
- What: the paused next preview resumed. Full suite on 6513aec (1,710 tests, 0 failed; picture tests and lint pass), main fast-forwarded to it, signed preview Whisper_1.0.8-6513aec_preview.apk (release key, installs over a8c5f85). The draft plan became docs/ADB_PLAN_6513aec.md. Build card 882 (owner T1-T5 on the Pixel 10: About, What's new ×, reader address line, http sign-in at home, a day as daily driver; rig R1-R6). Rig jobs 883-888: install and Block A (Sun 18:00), Block S (19:15), fast Doze (21:15), heap profile 849 (22:30), arm the 8-hour idle run (23:45), read it (Mon 08:15).
- Why: the a8c5f85 round was over (18 December); 835 held what had reached main since.
- Not on the rig: the refusal of a public http:// address (641) is covered by PlainHttpAtHomeTest, not a device step. S5 (feed removed on the server, test server stopped) needs the owner.
- Undo: install a8c5f85 over it (adb install -r -d); cancel 883-888 in Szept.

## 20 December 2026 – Szept tools without approval prompts
- What: .claude/settings.json allows the Szept connector's tools (both prefixes, mcp__Szept and mcp__claude_ai_Szept, as they differ between surfaces); cancel_reminder still asks. Owner's request.
- Why: every Szept call asked for approval, also in the rig's sessions.
- Undo: delete .claude/settings.json. Takes effect from the next session.

## 20 December 2026 – Play Data safety draft (Szept 879)
- What: docs/PLAY_DATA_SAFETY.md: why the listing shows "Personal info" and "no information about data deletion" (both come from the Play Console form, not the app or the description), what leaves the phone, and suggested answers for the form, with the points to check in Play Console marked.
- Why: owner's question on the Play listing; the form is filled in by hand tonight.
- Checked the same day against Google's Data safety help page and its FAQ: "collect" is any transmission off the device, so the sync-server username is rightly "Personal info → User IDs" ("no data collected" isn't defensible); the weather row's coordinates, rounded to two decimals (~1 km), count as precise location (Google's line is 3 km²), declared as ephemeral so it doesn't show on the listing; deletion answered Yes (sign out, clear storage, the contact address).
- Done in Play Console the same evening: the form's own export showed it was filled in carefully at launch, with only the deletion question unanswered. A CSV with 7 answers changed was imported (deletion Yes, linking PRIVACY.md's "Your rights"; Precise location beside Approximate, ephemeral), App interactions set to not ephemeral by hand, and the change sent for review. The listing will show Personal info and App activity, data deletion, encrypted in transit.
- Found: PRIVACY.md is out of date for 1.0.9 (plain http to a home sync server, articles from the sync server); new Szept item.

## 20 December 2026 – Weather coordinates rounded to one decimal (Szept 892)
- What: the glance row's forecast request sends the chosen place rounded to one decimal (about 11 × 7 km) instead of two (about 1 km). WeatherRepository.forecastUrl builds the request, so a test can read it. PRIVACY.md, CHANGELOG and docs/PLAY_DATA_SAFETY.md updated.
- Why: Google Play counts any position under 3 km² as precise location; with one decimal the Data safety form can say approximate once 1.0.9 is on Play. The forecast barely changes at that scale.
- Tested: WeatherRoundingTest (3: one decimal, negative values and a German locale, no second decimal); full suite 1,713 tests, picture tests, lint clean. Not on a device: waits for the next preview (6513aec is frozen).
- Undo: revert the commit.

## 20 December 2026 (evening) – Decisions and checks, no code (Szept 418, 832, 598, 853, 553, 904)
- GitHub weekly check (418): Dependabot GitHub #31/#32 go in the next build (905); GitHub #34 (tapping a list item opens the source focus) answered by the owner asking which layout and hand they use (904 waits for the reply). The tap area is Compose's 48 dp minimum around the source name, so it depends on the layout.
- Read tick (832): no tick icon. Read articles get a muted headline (onSurfaceVariant); skipped sources keep the card fade; the setting is renamed in all languages. For the next build (898).
- Short description (598): "Private RSS reader for sites you choose. No account, no tracking, works offline." (78 characters), set at the 1.0.9 release.
- Download figures (853): Play installed audience 46 (22 Nov), 53 (29 Nov), 68 (16 Dec), 79 (19 Dec); GitHub 1.0.8 80 downloads in 4 days; F-Droid still on 1.0.7.
- Launch posts (553): wait until 1.0.9 is on Play, GitHub and F-Droid (owner), not over Christmas.
- Next build: queued in Szept 898, not built yet (owner: resolve a few more items first).
- Undo: none needed; nothing in the app changed.

## 20 December 2026 (late) – Server articles no longer double ones already here (Szept 896)
- What: with articles from the sync server (837), the rig's OnePlus got 62 doubles in its first two syncs on 6513aec (S2, job 884). Two causes. A publisher changed the headline and address after the phone fetched the article: the phone's row (old guid, server id already matched) stayed, and the server's copy came in under "server:" + the new address as a second article. And one page of the server's reading list held the same article twice, same id and address, two titles (the HN XPath feed), and neither was checked against the other.
- Fix: storeServerArticles now leaves out, before the cap, a server article whose server id another article of the feed already holds under a different guid, and keeps only the first (newest) of each server id and each guid on a page (notHereYet, ServerArticles.kt). The server's id by address is worked out once (serverIdsByLink) and used for both this and attachRemoteIds, so the two can't disagree. The server's own copy, stored under its own guid, is still updated as before.
- Not done: no clean-up of the doubles already stored. Articles from the server are not released yet (1.0.9), so they exist only on test phones, and age out with the sync range. The phone keeps its own copy under the old headline: the server's newer headline isn't taken over. BBC News' older pairs from the phone's own fetches (the guid's "#n" changes) are a separate matter, as the item says.
- Tested: ServerDoublesTest (new, 5): both rig patterns, the server's own copy still updated, an unreadable id left to the guid check, and the database query against Room (this feed only, every guid of an id). Full suite, picture tests, lint. Not tested on a device: the next build's rig steps (S2, S4 on 898's card).
- Also: the build environment set up again in a fresh container (Android SDK platform 37.1, build-tools 36). Maven Central answered 429 to the cloud proxy, so this container tries Google's mirror of Central first (an init script in ~/.gradle, not in the repo).
- Undo: revert the commit; the doubles return.
