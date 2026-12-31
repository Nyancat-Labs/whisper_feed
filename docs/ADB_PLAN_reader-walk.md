# Device test plan: the reader walk, many articles picked at random (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Asked for by
the owner on 30 December 2026, before 1.0.9: open random articles of many sources in
the reader and see that the pictures and the text are right, over several hours if
needed. Read the runbook (helpers and ground rules) first. Output to the rig's
`run/<date>-reader-walk` folder, never inside the repo.

Package: `com.nyancatlabs.whisper.dev`, never the release app beside it
(`com.nyancatlabs.whisper`). Never `monkey` with random events. Test phone only (the
OnePlus 6). The build is named on the Szept job.

**Why.** Two faults in a row came from the owner opening an article by chance. The
earlier wide checks read the pages' text without a phone, so they could not see how
large a picture is drawn or what stands beside it (Szept 1166).

## The sources
- The owner's own sources, from an OPML file they export, and the ones already on the
  test phone. The file and the list stay on the rig and in Szept: no source, address or
  title from it goes into the repo, a commit or a public page.
- Before the import: the test phone is signed out of its sync account, or the sources
  would be sent to the test server. Keep a copy of its own sources (Export feeds to OPML).
- Nothing is deleted afterwards without the owner's yes.

## How an article is picked and opened
- From a copy of the app's database: random, at most 3 of one source, so that each source
  gets its turn before one gets its second. The seed is written down, so that the same
  walk can be done again on the next build.
- Opened by its own link, the one a notification uses, so no list is scrolled:
  `am start -n com.nyancatlabs.whisper.dev/com.saulhdev.feeder.MainActivity -a
  android.intent.action.VIEW -d nf-navigation://androidx.navigation/article_page/<uuid>`
- Wait until the progress line is gone (30 s at most). Then per screen: a screenshot and a
  screen dump, one screen down, to the end or 8 screens. Pictures get 5 s to arrive.

## What the script looks for (every article)
The script is docs/adb/reader_walk.py. Its lists, results and pictures stay on the rig.

1. A picture narrower than 90 % of the text's column. Small icons and previews are
   allowed: each is listed with its size, and looked at.
2. A picture whose size changes between two looks 5 s apart.
3. The loading picture (blue waves) still there after 15 s.
4. An empty space taller than a third of the screen between two blocks.
5. The same paragraph twice; the headline again as a paragraph.
6. Text over text or outside the screen; signs of code (`&amp;`, `<p`, `{"`).
7. Under 300 characters of text where the source's other articles have more.
8. A crash or a stop, from the log.

## What is looked at by eye
- Everything the script marked.
- One in five of the rest, at random: the script can miss what it was not told about.
- For each of those, the same article in the built-in browser (the reader's "open in
  browser" button): are all pictures and paragraphs there, in the page's order, and is
  what's left out only menus, adverts and links to other articles?

## Block A - the trial (10 articles, all looked at)
Expect: the script marks what an eye sees, and little else. Correct it before going on.
Write down the time per article. One of the ten is the HMD G55 Pro article (Szept 1166):
its gallery is a column of small pictures, wider than on 02a3a8f. Known, not a fault.

## Block B - the walk (rounds of 50)
Each round is its own list. After each, a comment on the Szept job: articles, sources, marked,
faults by kind. A fault seen on two sites or more is a general one; the same fault is
reported once, with its other places counted. Go on until **100 articles in a row bring no
new fault of Whisper's**, or until 300 articles.

## Block C - other settings (20 articles from Block B's list)
Light and dark, the largest reader text, and landscape: 5 each.

## How a fault is sorted
- **Whisper's, on any site:** fixed before 1.0.9.
- **One site's own page:** noted, no fix for one site alone.
- **Known, not reported again:** Szept 1157, 1161, and GSMArena's gallery previews.
A crash or lost data is reported at once, not at the end of the round.

The build stays as it is during the walk. All faults are fixed together in the next
build, which is then walked like this (changed on 31 December):

1. The marked articles of the earlier rounds, for what is put right as an article
   is shown: pictures, comics, buttons, bylines, advert lines.
2. Two rounds of 50 articles that reached the phone after the new build was
   installed, first from the sources that had faults, the rest at random. What is
   put right as a page is fetched (newsletter boxes, hidden text, a player's words,
   code) shows only there: an article fetched before keeps the text it has.

## The end
`adb logcat -d -b crash` has nothing from Whisper. `rig PhoneNormal`.

## Report
On the Szept job: articles and sources opened, looked at by eye, compared with the browser;
faults by kind with a screenshot and the article's address; what was not tested.
