# Device test plan: preview 8a724bd, the third 1.0.9 preview (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-8a724bd` folder, never inside the repo. Each step is one helper
call (`rig <Helper>`) or one adb command: no compound shell lines.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
Test phone only (the OnePlus 6, signed in to the test FreshRSS account).
No quiet hours: jobs run whenever they're due (owner, 18 December 2026).
Build card: Szept 927.

**What's new since 6513aec** (Szept 898): server articles no longer double
ones already here (896), weather place to one decimal (892), List rows open
the source only from what is drawn (904), read = grey headline and skipped
source = faded card (832) with a grey source mark (906), full text after
background syncs whose articles came from the server (910), sign-in fixes
(914), SVG pictures count as no picture (919), "partial" when the server is
down but the phone fetched the feeds (916), and library updates (Compose BOM
2026.12.00, core-ktx 1.20.0, Kotlin 2.5.0, rome 2.1.2, simple-storage
3.1.0). Installs over 6513aec with the data kept.

Baseline: 6513aec on this phone (Szept 882): R2 S2's doubles (62 pairs over
two syncs), the charger night (#888: syncs 11-70 s, full text never ran
after a background sync), S3's switch-off pull (74 s) and Block P's profiled
ones (6-8 min).

Jobs, in this order, one Szept `rig-run` item each:
1. Install, Block A (about 45 min).
2. Block S, the sync server (about 45 min; S5 and S6 interactive).
3. Block T, an unprofiled pull with the switch off (about 20 min; #926).
4. Block N, arm the long idle run (8 h, any time of day).
5. Block M, read it, after the watch has ended.

## Before you start
- No forced Doze left on the phone: `rig DozeState` shows deep not IDLE and a
  powered line true (else `rig DozeOff`, and say so).
- `rig DeviceCheck`. `rig PhoneQuiet`. On the charger (USB).

## Install 8a724bd
Before: note the counts in Diagnostics (articles, saved, pinned, sources).
Before installing, pull the database and keep the doubles count for S2: the
query in S2, run on the pulled copy (as 6513aec's db-s5a).
Blurry pictures (Szept 934, owner on the Pixel, 21 December): still on
6513aec, run on the pulled copy
`sqlite3 <copy> "SELECT title, imageUrl FROM Article WHERE link LIKE '%theregister.com%' ORDER BY pubDate DESC LIMIT 5"`
and keep the result. In Cards on the Tech chip, scroll to a The Register card
with a picture (`rig ScrollFor 10` as needed) and `rig Shot pic-6513aec`.
`rig FetchApk 927 8a724bd` in the run folder, then `rig InstallOver` the path
it prints. After A1, the same card again: `rig Shot pic-8a724bd`. Look at
both: is the 8a724bd picture blockier (decoded small and stretched) than the
6513aec one? Then scroll that card off screen and back (`rig ScrollFor 3`, then
back up) and `rig Shot pic-8a724bd-back`; `rig Restart`, find it again and
`rig Shot pic-8a724bd-restart`. Sharp after either means a small decode was
reused from the cache; blocky every time means it is decoded small each time.
Report the shots and the imageUrl lines on #934. `rig OpenApp`. Version ends in **8a724bd**, else stop. Counts
unchanged (articles may differ by a sync's worth).

## Block A – the app (about 45 min)
A1. About: the version ends in 8a724bd.

A2. Read and skipped (832, 906). Settings: "Articles you have read" set to
"Fade them"; "Fade sources you skip" on. In Cards, find a read article and
an article from a skipped source (What Whisper has learned lists the skipped
ones). `rig Shot a2-cards`. Expect: the read card's headline grey, its
picture not faded; the skipped source's card faded, with its round source
mark grey (a grey disc with a white letter, or the icon in grey). Repeat in
List and in List with pictures (`rig Shot a2-list`, `rig Shot a2-listpics`).
Put both settings back as they were.

A3. Cards: the source still opens from just beside its name (904 kept the
wider target in Cards). Tap a few pixels right of a card's source name: the
source's page opens. Back.

A4. Weather (892). If the glance row is on: weather and sunset still show.
`rig Shot a4`. If it's off, say so (not a fail). The request itself is
covered by a unit test (one decimal).

A5. Diagnostics, images (919). Export diagnostics and `rig PullDiag`. Under
Images: no failure "(served as svg+xml)" (6513aec had 2). Write down any
other failures with their formats.

A6. Feeds parse as before (rome 2.1.2). `rig PullRefresh`; wait until Sync
history's newest row isn't "running" (poll, don't wait a fixed time). Its
line has no more "failed" feeds than 6513aec's last rows (write both down).

A7. Search timing (786, measure only). Search "arch" on All, News and Misc:
time to the first results for each, against 6513aec's A9.

## Block S – the sync server (about 45 min; the test FreshRSS account)
S1. Account page: "Articles from your sync server" is on (the default).
`rig Shot s1`.

S2. No new doubles (896). `rig PullRefresh`, wait as in A6, then a second
one. Pull the database and run on the copy:
`sqlite3 <copy> "SELECT feedId, remoteId, COUNT(*) FROM Article WHERE remoteId IS NOT NULL GROUP BY 1,2 HAVING COUNT(*)>1"`
Expect: no pair that wasn't in the count taken before installing (old
doubles stay until they age out). Each new pair is a fail: list feed and
titles.

S3. Full text after a sync from the server (910). In Sync history, after
S2's syncs: a full-text row ("ok (N fetched" or "N more waiting …") after
the sync's row. If none appears within 5 minutes, say so.

S4. Feeds the phone can't fetch (716) still come from the server: switch
"Articles from your sync server" off, one `rig PullRefresh`, wait, `rig
PullDiag`: the line has "from the server N feeds the phone couldn't fetch".
Switch it back on.

S5. Server down (916), interactive, as #897: stop the test FreshRSS once.
`rig PullRefresh`, wait. Expect Sync history: "partial (server not reached:
…, feeds fetched here, N feeds …)", not "failed". Account page: the server
message, and under it "Your feeds were still fetched on this phone. Read
state and saves go to the server at the next sync that reaches it."
`rig Shot s5`. Start the server; the next sync is a plain "ok".

S6. Sign-in (914), interactive, as #911, last: Account page, Sign out, then
Change: the password field is empty (on 6513aec it kept the old one). Sign
in again with the https address: it signs in. Then `rig PhoneNormal`.

## Block T – an unprofiled pull with the switch off, then search on a quiet phone (about 30 min; #926, #937)
Block P's pulls on 6513aec took 6-8 minutes with the profiler running,
against 74 s for S3's plain pull. This times one without the profiler.

T1. Account page: switch "Articles from your sync server" off.
T2. No profiler or MemSample this time. `rig PullRefresh`; wait until Sync
history's newest row isn't "running". Record its line and length (feeds N s).
T3. Switch it back on, `rig PullRefresh`, wait, record the line.
Expect T2 well under the eight-minute line, near S3's 74 s; if it's over
3 minutes, say so on #926.
T4. Search again on a quiet phone (Szept 937). After T3, wait until
`rig SyncJobs` shows no Whisper job running and 2 more minutes have passed
(full text after a sync, 910, writes to the database search reads). Then
search "arch" on All, News and Misc, 3 times each, and record the time to the
first results. Against A7 (All 4.0-4.5 s, News 6.5-7.0, Misc 2.5-3.3) and
6513aec's A9 (3.7-4.1, 4.5-4.9, 0.9-1.0): back near 6513aec means A7 was
measured during that work; still slow means the build itself. Report on #937.

## Block N – the long idle run (arm; 8 hours, any time of day)
On USB, screen off, Whisper not on screen, as a phone on a charger. `rig
PhoneQuiet` if not already. Then:
- `rig ArmWatch idle-8a724bd <now + 8 h, as HH:MM> 30`
- `rig WatchStatus idle-8a724bd`: active, and the log's first line names
  8a724bd.
Nothing else on the phone until Block M. On USB the phone hardly enters deep
Doze, so this is a charger night, not a battery one.

## Block M – read the idle run (after it has ended)
`rig WatchStatus idle-8a724bd`: inactive with a stop line (if still running:
`rig StopWatch idle-8a724bd`). `rig OpenApp`, wait 10 s, `rig PullDiag`. From
Sync history and n-logcat.txt, the run's automatic syncs:
- M1. Each ended ok or with its note; none stuck "running"; no eight-minute
  line.
- M2. Their lengths and gaps against 6513aec's night (11-70 s).
- M3. Each sync's line says "articles from the server: …".
- M4. Full text ran after background syncs (910: none did on 6513aec), and
  only after a sync had ended, never inside one (852).
- M5. No crash or ANR (crash buffer, dropbox, n-logcat).
`rig PhoneNormal`.

## Report
On each job's item and on the build card (927): PASS / FAIL per step with
the evidence (text read, screenshot names), "needs owner" steps listed, and
results.md attached.
