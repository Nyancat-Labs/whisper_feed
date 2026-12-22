# Device test plan: preview f85d4c7, the fifth 1.0.9 preview (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-f85d4c7` folder, never inside the repo. Each step is one helper
call (`rig <Helper>`) or one adb command: no compound shell lines.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
Test phone only (the OnePlus 6, signed in to the test FreshRSS account).
No quiet hours: jobs run whenever they're due (owner, 18 December 2026).
Build card: Szept 947.

**What's new since fbd2d02** (one app change, Szept 946): reading articles
from the sync server (1) leaves out items the server took in before the
read's start (FreshRSS, asked oldest first, also sent older ones: 72 of 200
on 22 December, back to 11 December); (2) leaves an article already stored
exactly as the server has it alone, row and text files; (3) checks its time
limit after each feed, not only after each page of 200, and reads a page
stopped partway again next time. Installs over fbd2d02 with the data kept.

**Carried over from fbd2d02 and 8a724bd** (no code they test changed): Block
A of fbd2d02 (pictures), Blocks T, S5 and S6. Re-run here because the fix is
in the server read: S1-S4 and the idle night.

Baseline: 8a724bd's charger night (Szept 933): three background syncs of 399,
346 and 284 s, "from server" 270 / 310 / 248 s, "0 new … rest next time" each
time. 6513aec's night: 11-70 s. Foreground pulls on fbd2d02: 25-74 s.

Jobs, in this order, one Szept `rig-run` item each:
1. Install, Block A, Block S (about 60 min).
2. Block N, arm the idle run (8 h, any time of day).
3. Block M, read it, after the watch has ended.

## Before you start
- No forced Doze left on the phone: `rig DozeState` shows deep not IDLE and a
  powered line true (else `rig DozeOff`, and say so).
- `rig DeviceCheck`. `rig PhoneQuiet`. On the charger (USB).
- Write down the last three background ("scheduled") rows of Sync history on
  fbd2d02, with their "from server" seconds, for comparison.

## Install f85d4c7
Before: note the counts in Diagnostics (articles, saved, pinned, sources).
Pull the database and keep the doubles count for S2 (the query in S2).
`rig FetchApk 947 f85d4c7` in the run folder, then `rig InstallOver` the
path it prints. `rig OpenApp`. Version ends in **f85d4c7**, else stop. Counts
unchanged (articles may differ by a sync's worth).

## Block A – the app (about 10 min)
A1. About: the version ends in f85d4c7.

A2. Quick look: Cards on All, `rig ScrollFor 5`, `rig Shot a2`. Pictures and
headlines as on fbd2d02; no crash.

## Block S – the sync server (about 45 min; the test FreshRSS account)
S1. Account page: "Articles from your sync server" is on (the default).
`rig Shot s1`.

S2. Two pulls, timed (946). `rig PullRefresh`; wait until Sync history's
newest row isn't "running" (poll, don't wait a fixed time); then a second
one. Write both lines down with their "from server" seconds. Expect: the
second pull's "from server" a few seconds at most, and no "rest next time".
Then pull the database and run on the copy:
`sqlite3 <copy> "SELECT feedId, remoteId, COUNT(*) FROM Article WHERE remoteId IS NOT NULL GROUP BY 1,2 HAVING COUNT(*)>1"`
Expect: no pair that wasn't in the count taken before installing.

S3. Full text after a sync from the server (910). In Sync history, after
S2's syncs: a full-text row ("ok (N fetched" or "N more waiting …") after
the sync's row. If none appears within 5 minutes, say so.

S4. Feeds the phone can't fetch (716) still come from the server: switch
"Articles from your sync server" off, one `rig PullRefresh`, wait, `rig
PullDiag`: the line has "from the server N feeds the phone couldn't fetch".
Switch it back on, then one more `rig PullRefresh` and wait: its line has
"articles from the server: …" (the read picks up again after being off).

S5. Read the cursor (946), as root: `server_read_since` in
shared_prefs/greader_state.xml, as a local time. Expect: within the last few
minutes (S4's last pull finished the read).

## Block N – the long idle run (arm; 8 hours, any time of day)
On USB, screen off, Whisper not on screen, as a phone on a charger. `rig
PhoneQuiet` if not already. Then:
- `rig ArmWatch idle-f85d4c7 <now + 8 h, as HH:MM> 30`
- `rig WatchStatus idle-f85d4c7`: active, and the log's first line names
  f85d4c7.
Nothing else on the phone until Block M.

## Block M – read the idle run (after it has ended)
`rig WatchStatus idle-f85d4c7`: inactive with a stop line (if still running:
`rig StopWatch idle-f85d4c7`). `rig OpenApp`, wait 10 s, `rig PullDiag`. From
Sync history and n-logcat.txt, the run's automatic syncs:
- M1. Each ended ok or with its note; none stuck "running"; no eight-minute
  line.
- M2 (the point of this build, 946). Each sync's length and its "from server"
  seconds, against 8a724bd's night (399 / 346 / 284 s; from server 270 / 310
  / 248 s) and 6513aec's (11-70 s). Expect: "from server" under 2 minutes in
  every sync (its limit), and "rest next time" only when the line also has
  new articles. A sync of several minutes with "0 new … rest next time" is a
  fail.
- M3. Each sync's line says "articles from the server: …", and over the
  night some say more than 0 new.
- M4. Full text ran after background syncs, and only after a sync had ended.
- M5. No crash or ANR (crash buffer, dropbox, n-logcat).
- M6. `server_read_since` as in S5: later than the night's last sync start.
`rig PhoneNormal`.

## Report
On each job's item and on the build card (947): PASS / FAIL per step with
the evidence (text read, screenshot names), "needs owner" steps listed, and
results.md attached. M2's numbers also on Szept 946.
