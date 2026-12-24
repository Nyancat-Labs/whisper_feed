# Device test plan: preview 4ba8c4b, the sweep's fixes (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-4ba8c4b` folder, never inside the repo. Each step is one helper
call (`rig <Helper>`) or one adb command: no compound shell lines.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
Test phone only (the OnePlus 6, signed in to the test FreshRSS account, with
Lawnchair as its home app and this preview as Lawnchair's feed). No quiet
hours. Build card: Szept 1036.

**What's new since 4d1f31f** (CHANGELOG.md, "Unreleased", from "A feed, article
or picture that redirects" on): every bug from the 24 December sweep (Szept
992-1010), three pages that closed the app (1013) and link code in a card's
summary (1015). The database goes from 34 to 35. This plan takes the place of
those of 1a1e807, bd16b5f and 5f8bf22, which never ran on the test phone: 4ba8c4b has
all of them, the last small faults (1023) and the looks of lists and tables
among it, category chips that work in Read later (1027), and a lighter filter
sheet (1034). Their steps: A10, A11, R2, R12, R13, F7, F8, F9 and P7.

Jobs, in this order, one Szept `rig-run` item each:
1. Install and Block A (about 75 min).
2. Blocks S and R (about 85 min; if time runs short, leave out R10, never R15).
3. Blocks P and F (about 85 min; if time runs short, leave out F1, then F9).
4. Block N, arm the idle night on battery (8 h).
5. Block M, read it, after the watch has ended.
6. Blocks B and W, Android's backup and a fresh start (about 65 min): they
   change or wipe Whisper's data, so they are the round's last job.

**The database** below is a copy, pulled anew for each check: `adb root`, then
`adb pull /data/data/com.nyancatlabs.whisper.dev/databases/NeoFeed .`
and the same for NeoFeed-wal and NeoFeed-shm beside it. The queries are for
`sqlite3 NeoFeed`. **A sync is over** when no row of Sync history says
"running": poll, don't wait a fixed time.

If a job runs short of its 90 minutes, finish the step you are on, write the
rest as "not run" and end: a job cut off by the clock reports nothing.

## Before you start
- 4d1f31f's round is over: Szept 988 has read its night. If 988 is still open,
  job 1 saves that night first: `rig OnCharger`, `rig WatchStatus idle-4d1f31f`,
  `rig PullDiag`, all in the report on 988; then it goes on.
- `rig DozeState` shows a powered line true (else `rig OnCharger`, and say so).
- `rig DeviceCheck`: from job 2 on the version ends in 4ba8c4b, else stop and
  say so. `rig PhoneQuiet`. On the charger (USB).

## Install
Before: note the counts in Diagnostics (articles, saved, pinned, sources) and
the answers to A1's second query and S2's. Then `rig FetchApk 1036 4ba8c4b` in
the run folder, `rig InstallOver` the path it prints, `rig OpenApp`. About ends
in 4ba8c4b, else stop. Saved, pinned and sources are unchanged; the articles go
down at the first sync (S2 says why).

## Block A - pages, offline, sources (about 55 min)
A1. The database: `PRAGMA user_version` gives 35, and this gives 0 (1015):
`SELECT COUNT(*) FROM Article WHERE guid LIKE 'server:%' AND description LIKE '%© %<a %'`

A2. About: "Built on" shows a letter for each author, no photos.
`rig Shot a2`.

A3. The pages that closed the app (1013). Settings › Sources › Data sources,
the menu at the top right: open "Feeds that stopped working", "Feeds still on
http" and "Import bookmarks", Back after each. Then open every row of every
page of Settings once, and confirm nothing that resets, forgets or deletes.
Expect: nothing closes, and `adb logcat -d -b crash` has nothing from Whisper.

A4. "Feeds that stopped working": "Look for a new address" on one feed.
Expect: an answer within 90 s, whichever it is. If the page is empty, say so.

A5. No connection (1010). `adb shell cmd connectivity airplane-mode enable`,
5 s. Account page, "Sync now". Expect: "You're offline. The sync starts by
itself once you're connected." and no spinner left turning. Then the feed,
`rig PullRefresh`: the same words at the foot, `rig Shot a5`. Then
`rig LauncherPage` and `rig PullRefresh` there: the same. Then
`adb shell cmd connectivity airplane-mode disable`, also when a step fails.
Expect: within 3 minutes a new row in Sync history that nobody asked for.

A6. Edit source (1000, 1005). Open a source, add " test" to its title, don't
save. `rig Landscape`, `rig Portrait`. Expect: " test" is still there. Then put
"htp:/nonsense" in the address and press Save. Expect: "That isn't a web
address. It should look like https://example.org/feed" under the field, the
page stays, no crash. Leave without saving; the source is as it was.

A7. Library (1005). Settings › Sources › "Browse the feed library": open a
pack, tick two feeds, `rig Landscape`, `rig Portrait`. Expect: both still
ticked. Back. Expect: the list of packs, not Settings. Add nothing.

A8. Undo (1002). Switch a source off ("Keep this source on"), Save, select it
in Data sources, Delete, then "Undo" (it shows for a few seconds only). Expect: it
is back and still off. Switch it on again.

A9. Blocked words (993). Save one article for later and pin another, both with
a word you can see in the headline. Settings › Your feed › "Blocked words":
add that word, then a sync. Expect: both are still there. Take the word off
again, then the saved mark and the pin.

A10. "Pinned" (1023). Hold an article in the feed, "Pin to the top". Expect:
"Pinned" stands above its headline. Settings › Appearance › "Feed layout": the same
in Cards, List and List with pictures. `rig Shot a10` in List. Put the layout
back and take the pin off.

A11. Wi-Fi without internet (1023). One line at a time:
`adb shell settings put global captive_portal_https_url https://192.0.2.1/`
`adb shell settings put global captive_portal_http_url http://192.0.2.1/`
`adb shell svc wifi disable`, 5 s, `adb shell svc wifi enable`, 30 s. Look for
"VALIDATED" in the Wi-Fi network's line of `adb shell dumpsys connectivity`: if
it is still there, write "not tested" and go on with the last lines. Else the
Account page, "Sync now". Expect: the words of A5 and no spinner left turning.
In any case put it back:
`adb shell settings delete global captive_portal_https_url`
`adb shell settings delete global captive_portal_http_url`
`adb shell svc wifi disable`, 5 s, `adb shell svc wifi enable`, 30 s, and a
sync that ends "ok".

## Block P - the launcher page (about 45 min)
Not while an idle night's watch is running. `rig LauncherPage`, `rig Shot p1`.
If it isn't Whisper's page: "needs owner", and stop the block.

P1. `rig PanelWindows` with the page open. Expect: 1, and "(in front)" on its
line (Szept 1014: the helper read 0 on 4d1f31f). Then `rig Home` and
`rig PanelWindows`: no "(in front)".

P2. Home after an article (1008), five times: `rig LauncherPage`, open an
article, `rig Home` once, `rig PanelWindows`. Expect: no "(in front)", and a
screenshot shows the home screen. On 4d1f31f the page stayed open.

P3. The same with Back out of the article: the page is open where it was.
Then one `rig Home` closes it.

P4. With the page open, `adb shell input keyevent KEYCODE_SLEEP`, 5 s,
`adb shell input keyevent KEYCODE_WAKEUP`, `adb shell wm dismiss-keyguard`.
Expect: the home screen, and a swipe opens the page.

P5. `rig Shot p5` with the page open. Expect: it fills the screen from edge to
edge, nothing of the home screen beside it.

P6. Weather (1007). Settings › Your feed › "Location": note the place, choose
another town far away. Expect: the feed's row shows that town's name or its
weather, never the old figures; the same on the launcher page. Then
`adb shell am force-stop com.nyancatlabs.whisper.dev` and `rig LauncherPage`.
Expect: that town's weather within 15 s. Then "Reset" on the Location page.
Expect: "Set location" in both rows. Put the first place back.

P7. Read later and search on the page (1002). Open Read later there, scroll to
its end and back, then the feed. Expect: nothing newly marked read. Then
search for a word, Back once. Expect: the search closes, the page stays open.
Then F8 on this page, before it is done in the app (1027); leave its four
saves for that.

P8. `rig PanelWindows` after all of the above. Expect: 1 at most. Then
`rig PullDiag` after an export: every log line with "LauncherPanel" into
results.md.

P9. After a restart (1007; on 4d1f31f the page said "Set location" until the
app was opened). `adb reboot`, `adb wait-for-device`, then
`adb shell getprop sys.boot_completed` until it says 1, `adb shell wm dismiss-keyguard`.
Don't open Whisper. `rig LauncherPage`. Expect: the town's name straight away,
its weather within 90 s. `rig Shot p9`. (`adb root` is gone after a restart:
ask for it again.)

P10. Dark (965). Note `adb shell cmd uimode night`, then
`adb shell cmd uimode night yes`, `rig LauncherPage`, `rig Shot p10`. Expect: a
dark page with light text, nothing unreadable, no light flash as it opens. If
it stays light, say what Settings › Appearance › "Theme" is on. Then put
`adb shell cmd uimode night` back to what it was.

## Block S - the server read (about 35 min)
S1. `rig PullRefresh`. When it is over, copy the newest rows of Sync history
in full. Expect: ok; compare the saving time with 4d1f31f's S1 and S2 (about
10 ms an item).

S2. Old articles (998), before the install and after a sync:
`SELECT COUNT(*) FROM Article WHERE bookmarked = 0 AND pinned = 0 AND primarySortTime < (strftime('%s','now') - 9 * 86400) * 1000`
Expect: near 0 after it (sync range 1 week; say so if it is another).
Diagnostics' line "older than 1 week, not saved" says the same.

S3. Logos (998). Data sources, scroll through, `rig Shot s3`. Expect: sources
whose articles come from the server have a logo. Give how many have none:
`SELECT COUNT(*) FROM Feeds WHERE feedImage = ''`

S4. Changes during a sync (995). `rig PullRefresh`, and while the newest row
says "running": open a source, switch "Keep this source on" off, Save; then
save one article for later. When it is over: the source is still off, the
article still saved. Put both back. If the sync was over before you were done,
do it once more; the row's times say so.

S5. A cleared source fills (998). Select one source in Data sources, "Clear
articles", then "Sync now". Expect: it has articles again.

S6. Read state (997). Read three articles, "Sync now", and "Sync now" again.
Expect: they stay read, and the Account page counts them as sent.

## Block R - the reader, with a feed made for it (about 45 min)
docs/adb/reader-test.xml holds ten articles, "Reader test 1" to "10"; what each
must show comes from ReaderContentTest. On the Add source page put in this
address, press "Search" and add what it finds:
`https://cdn.jsdelivr.net/gh/nyancat-labs/whisper_feed@4ba8c4b/docs/adb/reader-test.xml`
If the phone or the server can't get it there, use this one and say so (a sync
server may refuse it, since it is served as plain text):
`https://raw.githubusercontent.com/nyancat-labs/whisper_feed/main/docs/adb/reader-test.xml`
In the source's settings switch "Fetch full articles by default" off, and
Settings › Reading › "Open articles with" to "Built-in reader". In each step
open the article from the feed and read the screen. A bar runs for a moment at
the top: the reader looks for the page, which isn't there, and the feed's own
text stays.

R1. All ten show (1001): 7 and 8 have one link, 6 has none.

R2. "1: lists". Expect, each on its own line: Fruit, Apple, Pear, Conference
and Bread with bullets; "5. Five", "6. Six", "9. Nine"; "Term", and under it
"What it means." Apple and Pear start further in than Fruit and Bread, and
Conference further still (1023).

R3. "2: tables". Expect: no crash; "Heading", "Picture", "Cell one", the
Whisper icon in the cell beside it, "Across both". On its card the words are
apart: "Heading Picture Cell one".

R4. "3: headings, lines and quotations". Expect: a heading on two lines; a
dividing line between "Words after the heading." and "Words after the line.";
“just this” with one pair of marks; under the picture a caption with a link
and a second line.

R5. "4: videos". Expect: two video boxes, between "Before the videos.",
"Between the videos." and "After the videos."; a tap on each opens its site.

R6. "5: a PDF". Its link leads to a real PDF. Expect: only its own words, "The
page of this article is a PDF.", no pages of signs. Then switch "Fetch full
articles by default" on for this source, "Sync now", wait a minute and open it
again: the same. Switch it off again.

R7. "6: no link". Expect: it opens in Whisper, also with "Open articles with"
on "Default browser". Put that back.

R8. "7" and "8". Expect: two articles, each with its own text.

R9. Turn the phone in "3" (`rig Landscape`, `rig Portrait`). Expect: the place
in the article is kept.

R10. Two real articles of other sources, one of them long and with pictures:
they read as before, no crash. `rig Shot r10`.

R11. A photo's credit from a real server (1015). "Sync now" twice, so that the
server has the feed. If the Account page lists it under "On this phone only",
copy that and write "not tested". Else "Clear articles" on it and "Sync now":
its articles now come from the server. The card of "Reader test 9: a photo's
credit" says "Only these words belong on the card." and nothing after it, and
this gives a guid that starts with "server:":
`SELECT guid, description FROM Article WHERE title LIKE 'Reader test 9%'`
In the reader the credit stands under the picture, "New Africa" is a link, and
no code shows. `rig Shot r11`.

R12. "10: a wide table" (1023). Expect: the names of the columns are whole
words on one line, none is broken; a soft shade at the right edge, and a
finger moves the table sideways, to "Camera"; no empty column after "Phone";
under it "3. Three", "2. Two", "1. One". `rig Shot r12` before and after moving
it.

R13. The card of "Reader test 10" starts with "Before the wide table.", not
with "Share this" (1023). In the reader those two words stay.

R14. Search for "Africa" on All. Expect: "Reader test 9" is not among them.

R15. Delete the source and "Sync now", so that it leaves the server too.

## Block F - search, Back and places (about 35 min)
F1. As on 4d1f31f: "arch" in the search box, tap All, then News, then Misc,
seconds from tap to first results, three times each. Expect: as then (All
0.45-1.65 s, News under 1.15 s, Misc under 1.55 s).

F2. Back (1002). Search for a word, Back: the feed, not the home screen. Open
Read later, Back: the feed. Back once more: the home screen.

F3. Places (1002). Scroll the feed about ten screens, open Read later: it
starts at its top. Back: the feed is where you left it. The same with a search
and with one source's articles.

F4. Search in Read later (1002) finds only saved articles; "Search all
articles" goes on in all of them.

F5. Tap a source's name in a search result. Expect: all of its articles, not
only the matches.

F6. `rig PullRefresh` with the feed at its top. Expect: "Updated ..." is there
as soon as the list shows; the first card doesn't jump down.

F7. Category chips above the feed (1012). Tap a source's name: none above its
articles. Back: they are there.

F8. Category chips in Read later (1027). Save two articles of News sources for
later and two of another category's. Choose "News" above the feed, then open
Read later. Expect: its chip is on "All" and everything that is saved shows.
Tap "News" there: only the saved ones of News, from the top. Tap a source's
name: its articles, no chips. Back: Read later, still on "News". Search for a
word of the other category's saved article: nothing found, and "Search all
categories" finds it. Close the search. Tap a category with nothing saved (say
so if there is none): "Nothing matches", and "Show all" brings everything back,
on "All". Tap "News" once more, then Back: the feed, still on "News". Open Read
later: "All" again, from its top. `rig Shot f8`. Then "All" above the feed, and
take the four saves off.

F9. The filter sheet (1034; Play Console had it running out of memory in
1.0.5). `adb shell dumpsys meminfo com.nyancatlabs.whisper.dev`, note "Java
Heap" and "TOTAL PSS". Open the sheet (the sliders at the top of the feed), go
down to "Data sources" and open it. "Deselect all": every chip goes off. Tap
ten of them on, one after another: each comes on at once and no other changes.
`rig Shot f9`, and the same two numbers again. "Select all", then Back without
"Apply": the feed is as it was. Expect: nothing closes, and both numbers go up
by less than 100 MB.

## Block B - Android's own backup (about 20 min)
Only after Block M, just before Block W (1004: until now neither switch did
anything). First `adb shell bmgr enabled` and
`adb shell bmgr list transports`; note both. If the local one is listed, choose
it: `adb shell bmgr transport com.android.localtransport/.LocalTransport`. If
there is none, write "no transport" and stop the block. If backup is off,
`adb shell bmgr enable true`, and off again at the end.

B1. Both switches of Settings › Your data › "Backup and Restore" off, then
`adb shell bmgr backupnow com.nyancatlabs.whisper.dev`. Copy what it prints.
Expect: no bytes of Whisper's, no crash.

B2. "Include in Google cloud backup" on, the same command. Expect: "Success"
and some kilobytes. Copy the lines. (Local transport: nothing goes to Google.)

B3. `adb shell bmgr list sets`, note the token. Then
`adb shell bmgr restore <token> com.nyancatlabs.whisper.dev`
Expect: it says "restoreFinished: 0". Then `rig OpenApp`: sources and settings
are there and nothing crashes; say whether the sync account is still signed
in. If not, sign in again with `rig TestServer`, `rig TestUser`,
`rig TestApiPass`.

B4. The switch off again, and the transport back to the one you noted.

## Block N - the idle night on battery (arm; 8 hours, any time of day)
`rig NetNormal` and `rig MeteredOff` first. Phone on USB, Whisper not on
screen. Then `rig OnBattery` (AC and USB powered false),
`rig ArmWatch idle-4ba8c4b <now + 8 h, as HH:MM> 30` and
`rig WatchStatus idle-4ba8c4b`: active, and the log's first line names
4ba8c4b. Leave the phone still.

## Block M - read the idle night (after it has ended)
`rig WatchStatus idle-4ba8c4b`: inactive with a stop line (if still running:
`rig StopWatch idle-4ba8c4b`). Then `rig OnCharger`, `rig OpenApp`, wait
10 s, `rig PullDiag`. Sync history is in sync_log.xml (docs/ADB_TESTING.md).
M1. Did deep Doze happen (deep IDLE for most readings after the first hour)?
M2. The night's automatic syncs: start, length, "from server" and its
brackets. None stuck "running"; "from server" under 2 minutes each.
M3. Over the night at least one has more than 0 new.
M4. No crash or ANR (crash buffer, dropbox, n-logcat).
M5. The Account page before anything else syncs: "Last synced" is the night's
last sync, and today's counts are not 0 if it moved any (973).
M6. `rig DozeState`: powered line true again. `rig PhoneNormal`.

## Block W - a fresh start (about 45 min; it wipes Whisper)
Only after Blocks M and B, and only on the test phone (ANDROID_SERIAL is set).

W1. Settings › Your data › "Backup and Restore": "Choose where backups go" if
no folder is chosen (one in Download), then "Back up now". Expect: "Backed up:
your sources, settings and saved articles". Note the number of sources and
saved articles, and three settings that aren't as Whisper comes (layout,
theme, a favourite source).

W2. `adb shell pm clear com.nyancatlabs.whisper.dev`, `rig OpenApp`. Expect:
the welcome screens. `rig Shot w2`.

W3. `adb shell mkdir -p /sdcard/Download/empty-4ba8c4b`, then "Restore from a
backup" on the welcome screens, with that empty folder first. Expect: "No
backup was found in that folder", and the welcome doesn't go on as if it were
done (1003). Then the right folder. Expect: the sources, saved articles and
settings of W1, with the favourite on the same source (994).

W4. Go on to the feed. Expect: articles arrive by themselves within a minute
or so, without a pull (1003). `rig Shot w4`.

W5. Settings › Your data › Account: sign in with `rig TestServer`,
`rig TestUser`, `rig TestApiPass`, then "Sync now". Expect: ok, and no article
marked read that wasn't.

W6. `rig LauncherPage`, `rig Shot w6`. Expect: Whisper's page. If it isn't
there, say so: "Display over other apps" may be off after the wipe.
`rig PhoneNormal`.

## Report
On each job's item and on the build card: PASS / FAIL per step with the
evidence (text read, screenshot names), "needs owner" steps listed, and
results.md attached.
