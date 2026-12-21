# Device test plan: preview 6513aec, the 1.0.9 features (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-6513aec` folder, never inside the repo. Each step is one helper
call (`rig <Helper>`) or one adb command: no compound shell lines.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
Test phone only (the OnePlus 6, signed in to the test FreshRSS account).
No quiet hours: jobs run whenever they're due (owner, 18 December 2026).

**What's new since a8c5f85** (Szept 835): articles from the sync server by
default (837), feeds only the server can fetch (716), What's new as the feed's
first story (404, 836), feeds removed on the server can be removed here (417),
plain http for a FreshRSS server at home (641), full text stepping aside when a
sync starts mid-run (852), the reader's address line only for another site
(856), one regex Matcher for article text (848, the mid-sync memory peak), and
small fixes (696, 777, 788, 563). Installs over a8c5f85 with the data kept.

Baseline: the a8c5f85 charger night (#863: syncs 66-78 s, none at the
eight-minute line) and the deep-Doze day run (#819: 2 syncs in deep idle,
92-93 s).

Jobs, in this order, one Szept `rig-run` item each:
1. Install, Block A (about 60 min).
2. Block S, the sync server (about 45 min).
3. Fast Doze: docs/ADB_PLAN_fast-doze.md Block D, about 2 h after job 2's sync.
4. Heap profile: docs/ADB_PLAN_heap-profile.md, Block H twice (Szept 849).
5. Block N, arm the long idle run (8 h, any time of day).
6. Block M, read it, after the watch has ended.
Block O (a real overnight forced-Doze night, #813) only if the owner asks.
Added 21 December: Block P, memory on a pull the phone fetches itself (#849).

## Before you start
- No forced Doze left on the phone: `rig DozeState` shows deep not IDLE and a
  powered line true (else `rig DozeOff`, and say so).
- `rig DeviceCheck`. `rig PhoneQuiet`. On the charger (USB).

## Install 6513aec
Before: note the counts in Diagnostics (articles, saved, pinned, sources).
`rig FetchApk <card> 6513aec`, then `rig InstallOver <the path it printed>`.
`rig OpenApp`. Version ends in **6513aec**, else stop. Counts unchanged
(articles may differ by a sync's worth).

## Block A – the app (about 45 min)
A1. About: the version ends in 6513aec.

A2. What's new (404, 836). The feed's first story is a card titled "New in
Whisper 1.0.9" or similar ("New in Whisper %1$s"), with "UPDATES · Whisper"
above it. Its lines include "With a sync server, articles now come from it,
filters and all. You can change this on the Account page." `rig Shot a2-cards`.
Then switch the layout (Settings, the feed's layout) to Magazine, Mosaic, List
and List with pictures in turn, a `rig Shot` of each: the card is the first
story in each, in that layout's shape (in Mosaic a wide tile), nothing cut off.
Back to Cards. Then tap the card: the changelog opens ("All changes"); Back:
the card is gone. `rig Restart`: it stays gone. (The × button is the owner's
step on the Pixel, since the card shows once per install.)

A3. Reader address line (856). Open an article from a source whose articles
are all on its own site (a news site): no address under the headline. Open a
Hacker News or Google News story: the linked site's address shows under the
headline. A `rig Shot` of each.

A4. Source Save during a sync (696 item 5). `rig PullRefresh`; while Sync
history shows "running", open any source's settings, flick "Keep this source
on" off and Save once. After the sync, open the source again: the change
stuck first time. Put it back and Save.

A5. German at font 1.3 (788). `rig Lang de`, `rig FontScale 1.3`, `rig
Restart`. About: the "Help translate" row (German) stays on 2 lines.
`rig Shot a5-de`. Then `rig Lang ""`, `rig FontScale 1.0`, `rig Restart`.

A6. Diagnostics, images (563). Export diagnostics and `rig PullDiag`. Under
Images, failed pictures that did arrive say "(served as …)": write down the
formats.

A7. Full-text line (777). In the same diagnostics' Sync history, a full-text
row that held articles back reads "N more waiting (older than 2 days are
fetched when opened)". If no row held any back, say so (not a fail).

A8. Profileable (188): `adb shell dumpsys package com.nyancatlabs.whisper.dev
| grep -i profileable` shows the app as profileable.

A9. Search timing (786, measure only). Search "arch" on All, then on News and
on Misc: time to the first results for each (`rig Shot` when they appear).

`rig PhoneNormal` is not needed between jobs: leave the phone quiet.

## Block S – the sync server (about 45 min; the test FreshRSS account)
S1. Account page: "Articles from your sync server" is on (the default, kept
when installing over a8c5f85). `rig Shot s1`.

S2. `rig PullRefresh`; wait until Sync history's newest row isn't "running".
`rig PullDiag`. Expect its line to include "articles from the server: N feeds
with new, M new". Open two of the new articles: no doubles of either in their
source's list.

S3. Feeds the phone can't fetch (716). Account page: switch "Articles from
your sync server" off. `rig PullRefresh`, wait as in S2, `rig PullDiag`.
Expect "from the server N feeds the phone couldn't fetch, M new", and articles
in the feeds that fail on the phone (Paul Graham's essays, the Hacker News
XPath feed). Feeds that stopped working: those feeds say their articles come
from the sync server. Open one of their articles: it opens, and after the next
sync it shows as read on the server (Sync history or the server's unread
count). A feed that fetches fine here has no doubles.

S4. Switch "Articles from your sync server" back on. One more sync: no doubles
from switching (the article count of a feed with new articles doesn't jump).

S5. Needs owner (mark it, don't guess): (a) feeds removed on the server (417):
the owner deletes one test feed on the test server's web page; then sync,
"Remove them here…", sync again, and it isn't re-added on either side.
(b) Stopping the test server: the next sync still fetches the feeds on the
phone (837).

## Block P – memory on a pull the phone fetches itself (about 40 min; Szept 849, added 21 December)
Job 4 (#886) measured the default sync: with "Articles from your sync server"
on, the pulls fetched no feeds on the phone (peaks 304 and 277 MB PSS). The
old 650-870 MB peaks came from pulls where the phone parsed every feed, the
path 848 fixed. This block measures that path.

P1. Account page: switch "Articles from your sync server" off, as in S3.
`rig Shot p1`.

P2. docs/ADB_PLAN_heap-profile.md Block H, H1-H5 (the profile twice), on the
build already installed (don't install another), with the switch off. Name
the traces `whisper-heap-p-1.pftrace` and `-2`. Each pull is a pull to
refresh, so it fetches every feed here: Sync history's row for it should
show the feeds fetched (not "nothing due") and no "articles from the server"
line. Expect MemPeak under about 600 MB PSS (the 801 gate); 961098f peaked
at 740-751 MB on this path.

P3. The heap summaries: only if Perfetto's android-arm64
trace_processor_shell is already in the run folder with its checked
SHA-256 (as #908 did). Download nothing. If it isn't there, mark "needs
owner: heap summary" and keep the traces; MemPeak alone still answers P2.

P4. Switch "Articles from your sync server" back on. `rig PullRefresh`, wait
until Sync history's newest row isn't "running", `rig PullDiag`: its line
says "articles from the server: …" again. `rig PhoneNormal`.

Report on the job's item, on #882 (as R4b) and on #849: both MemPeaks (PSS and
native), the heapprofd peaks and libicu_jni's share if P3 ran, and each
pull's Sync history line.

## Block N – the long idle run (arm; 8 hours, any time of day)
On USB, screen off, Whisper not on screen, as a phone on a charger. `rig
PhoneQuiet` if not already. Then:
- `rig ArmWatch idle-6513aec <now + 8 h, as HH:MM> 30`
- `rig WatchStatus idle-6513aec`: active, and the log's first line names
  1.0.8-6513aec (or 1.0.9-6513aec).
Nothing else on the phone until Block M.

## Block M – read the idle run (after it has ended)
`rig WatchStatus idle-6513aec`: inactive with a stop line (if still running:
`rig StopWatch idle-6513aec`). `rig OpenApp`, wait 10 s, `rig PullDiag`. From
Sync history and n-logcat.txt, the run's automatic syncs:
- M1. Each ended ok or with its note; none stuck "running"; no eight-minute
  line, or if one, it ends with its notes.
- M2. Their lengths and gaps against the a8c5f85 charger night (66-78 s).
- M3. Each sync's line says "articles from the server: …" (837 is on).
- M4. Full text ran only after a sync had ended, never inside one (852:
  a8c5f85 leaked one at 16:14:57 on #819).
- M5. No crash or ANR in errors.txt.
`rig PhoneNormal`.

## Block O – optional: a real overnight forced-Doze night (#813)
Only when the owner asks on #813. As the #819 day run, overnight: a pre-installed
timer on the rig, armed by the home-server session. Not a gate for this build.

## Report
On each job's item and on the build card: PASS / FAIL per step with the
evidence (text read, screenshot names), "needs owner" steps listed, and
results.md attached.
