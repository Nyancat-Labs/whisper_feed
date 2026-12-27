# Device test plan: preview 71a05cc, the 1.0.9 candidate (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-71a05cc` folder, never inside the repo. Each step is one helper
call (`rig <Helper>`) or one adb command: no compound shell lines.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
Test phone only (the OnePlus 6, signed in to the test FreshRSS account, with
Lawnchair as its home app and this preview as Lawnchair's feed). No quiet
hours. Build card: Szept 1085.

**What's new since 247a8ce**: with "Hide" on, read articles go when the reader
leaves Whisper, and the page keeps its place by the article (GitHub #41, Szept
1073); articles of one moment keep their order when read (1071); letters typed
on a keyboard with keys keep theirs in the launcher page's search (1072). These
are Block C, C1 to C8. The rest repeats the round of 247a8ce on this build.

Jobs, in this order, one Szept `rig-run` item each. The active ones come
first this time, so that a fault is known by the morning:
1. Install, Block C, then A1, A3 and A5 (about 85 min).
2. Blocks R and F (about 85 min; if time runs short, leave out F1, then F9).
3. Block P, then arm the idle night (Block N, 8 h, any time of day; about
   60 min). If time runs short, leave out P10, never N.
4. Block M, read the idle night, then Blocks S and Q (about 80 min).
5. Block B, Android's backup, then the rest of Block A (about 60 min).
6. The night again (27 December, Szept 1091): the check of Block N, then Block N
   for 6 hours, watch `idle2-71a05cc` (about 15 min).
7. Block M for watch `idle2-71a05cc`, nothing else (about 15 min).
Jobs 6 and 7 are there because no sync was due in the first night: Block Q of
247a8ce had moved the clock, and the schedule with it.
Block W, a fresh start, isn't a watcher job: the rig refuses to wipe an app
(1062). A home-server session runs it by hand, last of all, with the owner's
yes to the wipe.

**The database** below is a copy, pulled anew for each check: `adb root`, then
`adb pull /data/data/com.nyancatlabs.whisper.dev/databases/NeoFeed .`
and the same for NeoFeed-wal and NeoFeed-shm beside it. The queries are for
`sqlite3 NeoFeed`. **A sync is over** when no row of Sync history says
"running": poll, don't wait a fixed time.

If a job runs short of its 90 minutes, finish the step you are on, write the
rest as "not run" and end: a job cut off by the clock reports nothing.

## Before you start
- 247a8ce's jobs are done, and no watch is running.
- `rig DozeState` shows a powered line true (else `rig OnCharger`, and say so).
- `rig DeviceCheck`: from job 2 on the version ends in 71a05cc, else stop and
  say so. `rig PhoneQuiet`. On the charger (USB).

## Install
Before: note the counts in Diagnostics (articles, saved, pinned, sources).
Then `rig FetchApk 1085 71a05cc` in the run folder, `rig InstallOver` the path it
prints, `rig OpenApp`. About ends in 71a05cc, else stop. Saved, pinned and sources
are unchanged.

## Block C - what is new in 71a05cc (about 45 min)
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

C4. A sync by itself leaves them (1073). `adb shell cmd connectivity airplane-mode enable`,
5 s, `rig PullRefresh`: it says it is offline, and a sync now waits for the
connection. Read four by scrolling and stay in the feed. Then
`adb shell cmd connectivity airplane-mode disable`, also when a step fails, and
wait for the new row in Sync history (read it from sync_log.xml, so that the
feed stays open). Expect: the four are still there, grey, and the page didn't
move. Then `rig PullRefresh`: they are gone.

C5. Closed by Android (1073). Read three by scrolling and note the first unread
headline on the screen. `rig Home`, 5 s, `adb shell pidof com.nyancatlabs.whisper.dev`,
`adb shell kill -9 <pid>`, `rig OpenApp`. Expect: the feed opens with that
headline at the top, not at the start of the feed and not somewhere else.
If the feed opens at its start, say so: the phone may have dropped its state.

C6. The launcher page. `rig LauncherPage`, read a few by scrolling, open one
from there and go back to the page (as in P3). Expect: nothing moved, the read
ones grey. `rig Home`, then `rig LauncherPage`. Expect: they are gone, and the
first unread one of before is at the top. `rig Shot c6`.

C7. One moment, one order (1071). Look for articles with the same time:
`SELECT primarySortTime, COUNT(*), group_concat(title, ' | ') FROM Article WHERE readAt = 0 GROUP BY primarySortTime HAVING COUNT(*) > 1 ORDER BY primarySortTime DESC LIMIT 10`
Find a pair that stands one above the other in the feed, with "Hide" on. Read
both by scrolling and go back up. Expect: the same order as before. If there is
none near the top, write "nothing to test with".

C8. A keyboard with keys (1072). `rig LauncherPage`, open its search,
`adb shell input text Harry`. Expect: the box says "Harry" and finds what the
app's own search finds. `rig Shot c8`. Then letter by letter, the same.

C9. The sources and the server, again. Data sources says how many there are,
the same as `SELECT COUNT(*) FROM Feeds` (1055), with one Huffington Post at
most (1063). Take a source with another address on the server ("aliases" in
`adb pull /data/data/com.nyancatlabs.whisper.dev/shared_prefs/greader_state.xml .`),
note its address, delete it in Data sources, wait until "Undo" has gone, "Sync
now" twice: it stays away. Add it again with its own address, "Sync now".

C10. A second "Sync now" (1048). "Sync now" on the Account page and again
within two seconds. Expect: one new row in Sync history, ending "ok", none
"cancelled".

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

A6. Edit source (1000). Put "htp:/nonsense" in a source's address and press
Save. Expect: "That isn't a web address. It should look like
https://example.org/feed" under the field, the page stays, no crash. Leave
without saving; the source is as it was.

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

A10. "Pinned" (1023). In an article's ⋮ menu, "Pin to the top" (holding the
card opens a preview, without it). Expect:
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

P3. The same with Back out of the article. Expect: Whisper's own feed, as
meant (957); a second Back gives the page, open where it was. Then one
`rig Home` closes it.

P4. With the page open, `adb shell input keyevent KEYCODE_SLEEP`, 5 s,
`adb shell input keyevent KEYCODE_WAKEUP`, `adb shell wm dismiss-keyguard`.
Expect: the home screen, and a swipe opens the page.

P5. `rig Shot p5` with the page open. Expect: it fills the screen from edge to
edge, nothing of the home screen beside it.

P6. Weather (1007). Settings › Your feed › "Location": note the place, choose
another town far away. Expect: the feed's row shows that town's name or its
weather, never the old figures; the same on the launcher page. Then
`adb shell am force-stop com.nyancatlabs.whisper.dev`, the screen off and on
as in P4 (after a force-stop the launcher connects again only then, 1044), and
`rig LauncherPage`.
Expect: that town's weather within 15 s. Then "Reset" on the Location page.
Expect: "Set location" in both rows. Put the first place back.

P7. Read later and search on the page (1002). Open Read later there, scroll to
its end and back, then the feed. Expect: nothing newly marked read. Then
search for a word and press Back: the first closes the keyboard, the second the
search. Expect: the page stays open.
Then F8 on this page, before it is done in the app (1027); leave its four
saves for that.

P8. `rig PanelWindows` after all of the above. Expect: 1 at most. Then
`rig PullDiag` after an export: the log lines with "ReadGate" and "panel" into
results.md (a preview writes none with "LauncherPanel").

P9. After a restart (1007; on 4d1f31f the page said "Set location" until the
app was opened). `adb shell reboot`, `adb wait-for-device`, then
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
in full. Expect: ok; aa7cf7e saved an item in 3-6 ms.

S2. Old articles (998), after a sync:
`SELECT COUNT(*) FROM Article WHERE bookmarked = 0 AND pinned = 0 AND primarySortTime < (strftime('%s','now') - 9 * 86400) * 1000`
Expect: about 20, all still in their feeds (sync range 1 week; say so if it
is another). Diagnostics counts otherwise: note its line, don't compare it.

S3. Logos (998). This gives 0 (Data sources itself draws none):
`SELECT COUNT(*) FROM Feeds WHERE feedImage = ''`

S4. Changes during a sync (995). `rig PullRefresh`, and while the newest row
says "running": open a source, switch "Keep this source on" off, Save; then
save one article for later. When it is over: the source is still off, the
article still saved. Put both back. If the sync was over before you were done,
do it once more; the row's times say so. A sync takes about 3 s here: tap
everything open first and send the last tap by adb inside it, as job 2 of
aa7cf7e did.

S5. A cleared source fills (998). Select one source in Data sources, "Clear
articles", then "Sync now". Expect: it has articles again.

S6. Read state (997). Read three articles, "Sync now", and "Sync now" again.
Expect: they stay read, and the Account page counts them as sent.

## Block R - the reader, with a feed made for it (about 45 min)
docs/adb/reader-test.xml holds ten articles, "Reader test 1" to "10"; what each
must show comes from ReaderContentTest. On the Add source page put in this
address, press "Search" and add what it finds:
`https://cdn.jsdelivr.net/gh/nyancat-labs/whisper_feed@71a05cc/docs/adb/reader-test.xml`
If the phone or the server can't get it there, use this one and say so (a sync
server may refuse it, since it is served as plain text):
`https://raw.githubusercontent.com/nyancat-labs/whisper_feed/main/docs/adb/reader-test.xml`
In the source's settings switch "Fetch full articles by default" off, and
Settings › Reading › "Open articles with" to "Reader". In each step
open the article from the feed and read the screen. A bar runs for a moment at
the top: the reader looks for the page, which isn't there, and the feed's own
text stays.

R1. All ten show (1001): 7 and 8 have one link, 6 has none. Don't open 9 yet,
and don't scroll past it: do R11 first.

R2. "1: lists". Expect, each on its own line: Fruit, Apple, Pear, Conference
and Bread with bullets; "5. Five", "6. Six", "9. Nine"; "Term", and under it
"What it means." Apple and Pear start further in than Fruit and Bread, and
Conference further still (1023).

R3. "2: tables". Expect: no crash; "Heading", "Picture", "Cell one", the
Whisper icon in the cell beside it, "Across both". The icon is above the
headline too, since the card has it. On its card the words are
apart: "Heading Picture Cell one".

R4. "3: headings, lines and quotations". Expect: a heading on two lines; a
dividing line between "Words after the heading, ..." and "Words after the line,
...";
“just this” with one pair of marks; then the dark icon, and under it a caption
with a link and a second line. Whisper's sheet of logos is above the headline.

R5. "4: videos". Expect: two video boxes, between "Before the videos.",
"Between the videos." and "After the videos."; a tap on each opens its site.

R6. "5: a PDF". Its link leads to a real PDF. Expect: only its own words, "The
page of this article is a PDF.", no pages of signs. Then switch "Fetch full
articles by default" on for this source, "Sync now", wait a minute and open it
again: the same. Switch it off again.

R7. "6: no link". Expect: it opens in Whisper, also with "Open articles with"
on "Browser". Put that back.

R8. "7" and "8". Expect: two articles, each with its own text.

R9. Turn the phone in "3" (`rig Landscape`, `rig Portrait`). Expect: the place
in the article is kept.

R10. Two real articles of other sources, one of them long and with pictures:
they read as before, no crash. `rig Shot r10`.

R11. A photo's credit from a real server (1015). "Sync now" twice, so that the
server has the feed. If the Account page lists it under "On this phone only",
copy that and write "not tested". Else "Clear articles" on it and "Sync now":
its articles now come from the server (from here 9 may be read). The card of "Reader test 9: a photo's
credit" says "Only these words belong on the card." and nothing after it, and
this gives a guid that starts with "server:":
`SELECT guid, description FROM Article WHERE title LIKE 'Reader test 9%'`
In the reader the credit stands at the foot of the text, "New Africa" is a link
(1057; it was missing in aa7cf7e), and no code shows. `rig Shot r11`.

R12. "10: a wide table" (1023). Expect: the names of the columns are whole
words on one line, none is broken; a soft shade at the right edge, and a
finger moves the table sideways, to "Camera"; no empty column after "Phone";
under it "3. Three", "2. Two", "1. One". `rig Shot r12` before and after moving
it.

R13. The card of "Reader test 10" starts with "Before the wide table.", not
with "Share this" (1023), also as the server's copy after R11 (1058; aa7cf7e
showed the words there). In the phone's own copy the reader keeps them.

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
only the matches. Then Back until the feed is there, with a `rig Shot` and
`adb shell dumpsys input_method | grep mInputShown` after each press: write
down how many it took and whether the keyboard was open. Expect: two presses,
the source to the results and the results to the feed, and the keyboard stays
away on the way back (1047).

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
on "All", and that chip is in sight (1059). Tap "News" once more, then Back: the feed, still on "News". Open Read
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
Only after Block M. First `adb shell bmgr enabled` and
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
First the check (Szept 1091): make a diagnostics report in Whisper, `rig PullDiag`,
and read its line "Scheduled: ... next HH:MM (in N min)". N must be no more than
the sync interval (2 hours: 120). If it is more, a clock test has moved the
schedule: don't arm, write the line and the time it names on the item, and end.
Never run Block Q between this check and the night.
`rig NetNormal` and `rig MeteredOff` first. Phone on USB, Whisper not on
screen. Then `rig OnBattery` (AC and USB powered false),
`rig ArmWatch idle-71a05cc <now + 8 h, as HH:MM> 30` and
`rig WatchStatus idle-71a05cc`: active, and the log's first line names
71a05cc. Leave the phone still.

## Block M - read the idle night (after it has ended)
`rig WatchStatus idle-71a05cc`: inactive with a stop line (if still running:
`rig StopWatch idle-71a05cc`). Then `rig OnCharger`, `rig OpenApp`, wait
10 s, `rig PullDiag`. Sync history is in sync_log.xml (docs/ADB_TESTING.md).
M1. Did deep Doze happen (deep IDLE for most readings after the first hour)?
M2. The night's automatic syncs: start, length, "from server" and its
brackets. None stuck "running"; "from server" under 2 minutes each.
M3. Over the night at least one has more than 0 new.
M4. No crash or ANR (crash buffer, dropbox, n-logcat).
M5. The Account page before anything else syncs: "Last synced" is the night's
last sync, and today's counts are not 0 if it moved any (973).
M6. `rig DozeState`: powered line true again. `rig PhoneNormal`.

## Block Q - sources that stopped working (1051; about 20 min)
Only after Block M. It moves the phone's clock, so end with Q5 in any case.
A source the server has nothing new from is asked by the phone itself; three
failures, at least six hours apart, put it on the list.

Q1. Note the date, and that the list is what it is now: "Feeds that stopped
working" (the menu of Data sources), and
`SELECT id, title, consecutiveFailures FROM Feeds WHERE consecutiveFailures > 0`
On 247a8ce it ended with Huffington Post at 4 (listed), Coolsmartphone and IT
Security Guru at 2. "Sync now", and the query again. (The sync's log line about
quiet sources isn't in a preview: go by the counts and by Sync history.)

Q2. `adb shell settings put global auto_time 0`, then set the clock seven hours
on: `adb shell date <MMDDhhmm>` (needs `adb root`). "Sync now", wait until it
is over, the query again. At most ten quiet sources are asked in a sync, those
not asked longest first. Expect: the failing ones that were asked have one
more, counted once.

Q3. "Sync now" up to three times more at the same clock, until Coolsmartphone
and IT Security Guru have been asked. Don't move the clock further: at 14 hours
ahead living sites fail on their certificates, which is the clock's doing.

Q4. Open "Feeds that stopped working". Expect: each source with 3 or more is
there; `rig Shot q4`. Open two of them, if there are two: the reason fits what
`adb shell curl -sI <address>` or a browser says. Say of each whether its site
really fails; one whose site answers with a feed that has articles must not be
listed. Coolsmartphone's site answers only now and then: either is right.

Q5. `adb shell settings put global auto_time 1`, 30 s, `adb shell date`: the
right time again. "Sync now": ok.

## Block W - a fresh start (about 45 min; it wipes Whisper)
By hand, by a home-server session with the owner's yes to the wipe; only after
Blocks M and B, and only on the test phone (ANDROID_SERIAL is set).

W1. Settings › Your data › "Backup and Restore": "Choose where backups go" if
no folder is chosen (one in Download), then "Back up now". Expect: "Backed up:
your sources, settings and saved articles". Note the number of sources and
saved articles, and three settings that aren't as Whisper comes (layout,
theme, a pinned source): set them first if none is.

W2. `adb shell pm clear com.nyancatlabs.whisper.dev`, `rig OpenApp`. Expect:
the welcome screens. `rig Shot w2`.

W3. `adb shell mkdir -p /sdcard/Download/empty-71a05cc`, then "Restore from a
backup" on the welcome screens (the page after "Get started"), with that empty folder first. Expect: "No
backup was found in that folder", and the welcome doesn't go on as if it were
done (1003). Then the right folder. Expect: the sources, saved articles and
settings of W1, with the favourite on the same source (994).

W4. Go on to the feed. Expect: articles arrive by themselves within a minute
or so, without a pull (1003). `rig Shot w4`.

W5. Settings › Your data › Account: sign in with `rig TestServer`,
`rig TestUser`, `rig TestApiPass`, then "Sync now". Expect: ok, no article
marked read that wasn't, and as many sources as in W1, on the server too
(1063: aa7cf7e had Huffington Post twice).

W6. `rig LauncherPage`, `rig Shot w6`. Expect: Whisper's page. If it isn't
there, say so: "Display over other apps" may be off after the wipe.
`rig PhoneNormal`.

## Report
On each job's item and on the build card: PASS / FAIL per step with the
evidence (text read, screenshot names), "needs owner" steps listed, and
results.md attached.
