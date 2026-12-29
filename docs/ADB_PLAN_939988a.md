# Device test plan: preview 939988a, the 1.0.9 candidate (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-939988a` folder, never inside the repo. Each step is one helper
call (`rig <Helper>`) or one adb command: no compound shell lines.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
Test phone only (the OnePlus 6, signed in to the test FreshRSS account, with
Lawnchair as its home app and this preview as Lawnchair's feed). No quiet
hours. Build card: Szept 1134.

**What's new since 831e4e7**, whose three jobs passed but for D5 in Mosaic:
turning the phone there and back in the reader keeps the feed's place in Mosaic
too (Szept 1133). The change is in how the feed is put back after a turn, after
Android has closed Whisper, and as read articles leave; so those are tested
again, and nothing else is.

One job, one Szept `rig-run` item: Install, Block D, Block C, then F1 and F3
(about 75 min; if time runs short, leave out C6, then F3). Block W, a fresh
start, isn't a watcher job: the rig refuses to wipe an app (1062). A home-server
session runs it by hand, last of all, with the owner's yes to the wipe.

**The database** below is a copy, pulled anew for each check: `adb root`, then
`adb pull /data/data/com.nyancatlabs.whisper.dev/databases/NeoFeed .`
and the same for NeoFeed-wal and NeoFeed-shm beside it. The queries are for
`sqlite3 NeoFeed`. **A sync is over** when no row of Sync history says
"running": poll, don't wait a fixed time.

If a job runs short of its 90 minutes, finish the step you are on, write the
rest as "not run" and end: a job cut off by the clock reports nothing.

## Before you start
- 831e4e7's jobs are done, and no watch is running.
- `rig DozeState` shows a powered line true (else `rig OnCharger`, and say so).
- `rig DeviceCheck`, `rig PhoneQuiet`. On the charger (USB).

## Install
Before: note the counts in Diagnostics (articles, saved, pinned, sources).
Then `rig FetchApk 1134 939988a` in the run folder, `rig InstallOver` the path it
prints, `rig OpenApp`. About ends in 939988a, else stop. Saved, pinned and sources
are unchanged.

## Block D - the feed's place (about 35 min)
Note "Feed layout", the sort order (by date for this block) and "Articles you
have read" (on "Grey out"), and put them back at the end. No sync during a step.
"The same place" means the same card at the top with as much of it above the
edge: compare the headline and a line of its text in the two pictures.
Write down the headline of each story used at the top: the fault shows only at
some of them.

D1. The fault (1133; 831e4e7 failed it 2 of 2). "Feed layout" on Mosaic. Scroll
until a story across both columns is at the top, about half above the edge.
`rig Shot d1-1a`. Open another article on the screen, `rig Landscape`, 3 s,
`rig Portrait`, wait 5 s, Back, `rig Shot d1-1b`. Expect: the same place, not the
tile before or after that story. Six times, each with another wide story, some of
them far down the feed.

D2. The same with a small tile at the top, twice, and once with a wide story and
the phone turned there and back twice before Back. Expect: the same place.

D3. Then it moves on. After one of D1's rounds scroll five screens further,
open an article, turn there and back, Back. Expect: the new place, not D1's.
The same once with the top of the feed: scroll all the way up, open the first
article, turn there and back, Back. Expect: the top, header and all.

D4. One turn in Mosaic: with a wide story at the top open an article,
`rig Landscape`, Back while in landscape. Expect: that story is on the screen.
`rig Portrait`. Expect: it is on the screen still.

D5. Cards, as before (1119): D1 twice with "Feed layout" on Cards. Expect: the
same place. Then once with the feed on the screen, no article open (1092).

D6. Android closes Whisper (1073), in Mosaic with a wide story at the top:
`rig Home`, 5 s, `adb root`, `adb shell pidof com.nyancatlabs.whisper.dev`, then
`adb shell kill -9 <that number>`; never `force-stop`, which forgets the place.
Open Whisper from the recent apps. Expect: the same place. The same again with an
article open: it is open again, and after Back the feed is at the same place.
A new number from `pidof` shows that Whisper really was started again.
Then `adb logcat -d -b crash` has nothing from Whisper.

## Block C - read articles leave when you do (about 25 min; C1 to C3 and C6)
For C1 to C6: Settings › Reading, "Articles you have read" on "Hide", sorted by
date, "Feed layout" on Cards. Note both settings first and put them back after
C6. "Read" is what the feed greys out as you scroll past it. Write down the
headlines at the top of the screen before and after each step: the place is
about the article, not about how far down the page is.

C1. Nothing moves while reading (1060, 1073). Read about six by scrolling, but
leave two unread among them by jumping over them if you can (say so if not).
Open one in the reader and come back. Then Settings › Reading, "Open articles
with" on "Browser", open the next one, wait 10 s and come back with Back.
Expect: after each return the page is as it was, the same card at the top, the
read ones grey and in place. `rig Shot c1`. Put "Open articles with" back.

C2. They go on leaving (1073). Go on from C1: note the first unread headline
from the top of the screen down. `rig Home`, 5 s, `rig OpenApp`. Expect: the
read ones are gone, that headline is now at the top of the screen, and
scrolling up shows the unread ones that were above it, no read ones. Say
whether anything was seen to jump. `rig Shot c2` before Home and after.

C3. A whole screen read. Scroll on until every card on the screen is grey
(scroll down past them and back up a little), note the first unread one below.
`rig Home`, 5 s, `rig OpenApp`. Expect: that one is at the top, not one a few
screens further down. Then the same in Mosaic: that one is in the top row.

C6. The launcher page. `rig LauncherPage`, read a few by scrolling, open one
from there and go back to the page (Back out of the article gives Whisper's own
feed, a second Back the page). Expect: nothing moved, the read
ones grey. `rig Home`, then `rig LauncherPage`. Expect: they are gone, and the
first unread one of before is at the top. `rig Shot c6`.

## Block F - search and places (about 10 min)
F1. Search times: "arch" in the search box, tap All, then News, then Misc,
seconds from tap to first results, five times each. Expect: as on the
builds before (All 0.45-1.65 s, News under 1.15 s, Misc under 1.55 s).
On 831e4e7 All took 1.05-1.7 s, on f3adc07 0.8-1.2 s: say which of the two this
is like.

F3. Places (1002). Scroll the feed about ten screens, open Read later: it
starts at its top. Back: the feed is where you left it. The same with a search
and with one source's articles.

## Block W - a fresh start (about 45 min; it wipes Whisper)
By hand, by a home-server session with the owner's yes to the wipe; only after
the job above, and only on the test phone (ANDROID_SERIAL is set).

W1. Settings › Your data › "Backup and Restore": "Choose where backups go" if
no folder is chosen (one in Download), then "Back up now". Expect: "Backed up:
your sources, settings and saved articles". Note the number of sources and
saved articles, and three settings that aren't as Whisper comes (layout,
theme, a pinned source): set them first if none is.

W2. `adb shell pm clear com.nyancatlabs.whisper.dev`, `rig OpenApp`. Expect:
the welcome screens. `rig Shot w2`.

W3. `adb shell mkdir -p /sdcard/Download/empty-939988a`, then "Restore from a
backup" on the welcome screens (the page after "Get started"), with that empty folder first. Expect: "No
backup was found in that folder", and the welcome doesn't go on as if it were
done (1003). Then the right folder. Expect: the sources, saved articles and
settings of W1, with the favourite on the same source (994).

W4. Go on to the feed. Expect: articles arrive by themselves within a minute
or so, without a pull (1003). `rig Shot w4`. The feed tour stays away: the backup
holds that it was seen. To test the tour, Settings › Help › "Show the tour again".

W5. Settings › Your data › Account: sign in with `rig TestServer`,
`rig TestUser`, `rig TestApiPass`, then "Sync now". The keyboard hides the password
field: `adb shell input keyevent 61` (Tab) before `rig TestApiPass`. Expect: ok, no article
marked read that wasn't, and as many sources as in W1, on the server too
(1063: aa7cf7e had Huffington Post twice).

W6. `rig LauncherPage`, `rig Shot w6`. Expect: Whisper's page. If it isn't
there, say so: "Display over other apps" may be off after the wipe.
`rig PhoneNormal`.

## Report
On each job's item and on the build card: PASS / FAIL per step with the
evidence (text read, screenshot names), "needs owner" steps listed, and
results.md attached.
