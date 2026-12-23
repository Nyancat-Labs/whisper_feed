# Device test plan: preview 4a284ce, the seventh 1.0.9 preview (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-4a284ce` folder, never inside the repo. Each step is one helper
call (`rig <Helper>`) or one adb command: no compound shell lines.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
Test phone only (the OnePlus 6, signed in to the test FreshRSS account).
No quiet hours. Build card: Szept 968.

**What's new since 202252a:**
- Reading from the sync server (Szept 966): a read cut off partway goes on
  from there at the next sync; pages of 50 on metered networks (200 on
  Wi-Fi); a dropped page is asked once more. Sync history shows items, pages,
  size, "downloading", "slowest page" and "saving".
- Launcher panel (Szept 967): one window at most. A connection that ends
  closes its window; a new panel closes any left open.
- Settings › Your data › Backup and Restore: "apart from a sync account, the
  only part of Whisper that can send your data anywhere" (Szept 962).

**Why the rig missed 966:** every run so far was on fast Wi-Fi. Block S
makes the Wi-Fi metered and slow (`rig MeteredOn`, `rig NetSlow`), as the
owner's mobile connection is at times. These helpers are new: if one has no
effect, say so and go on; don't work round it.

Jobs, in this order, one Szept `rig-run` item each:
1. Install, Block A, Block S, Block P (about 75 min).
2. Block N, arm the idle night on battery (8 h).
3. Block M, read it, after the watch has ended.

## Before you start
- 202252a's night (Szept 961) has been read. No forced Doze left: `rig
  DozeState` shows a powered line true (else `rig DozeOff`, and say so).
- `rig DeviceCheck`. `rig PhoneQuiet`. On the charger (USB).

## Install 4a284ce
Before: note the counts in Diagnostics (articles, saved, pinned, sources).
`rig FetchApk 968 4a284ce` in the run folder, then `rig InstallOver` the
path it prints. `rig OpenApp`. Version ends in **4a284ce**, else stop. Counts
unchanged (articles may differ by a sync's worth).

## Block A - quick look (about 5 min)
A1. About: the version ends in 4a284ce. `rig Shot a1`.
A2. Settings › Your data: the Backup and Restore line has "apart from a sync
account". `rig Shot a2`.
A3. Cards on All, `rig ScrollFor 5`: no crash.

## Block S - the server read, fast, then slow and cut off (about 40 min)
In every S step read the newest Sync history row in full and write down its
"from server" seconds and the part in brackets (items, pages, size,
downloading, slowest page, saving).
S1. Normal Wi-Fi: `rig PullRefresh`, wait until the newest row isn't
"running". Expect: ok, no "rest next time", the brackets filled in.
S2. `rig MeteredOn`. Expect "metered: true". Check that Settings allows syncs
on mobile data (Sync on Wi-Fi only: off), noting its value to put back.
Leave the phone for 60 min or more since S1's sync if few articles are new:
the read starts an hour back, so there is always something to read.
S3. `rig NetSlow 5`, then `rig PullRefresh`. Expect: a slow read, pages of 50
or fewer items. It either finishes or stops at about 3 minutes with "rest
next time". Whisper stays usable (open an article, go back).
S4. Only if S3 said "rest next time": `rig PullRefresh` again, still slow.
Expect: it goes on, so its items are not the same ones again. Evidence: over
S3, S4 and one more pull if needed, the read finishes, or each run has more
than 0 pages and the total of items keeps going.
S5. The connection drops: `rig PullRefresh`, after 5 s `adb shell svc wifi
disable`, after 20 s `adb shell svc wifi enable`. ADB is on USB, so it
stays. Expect: no crash; the row ends with its note, not stuck "running".
S6. `rig NetNormal`, `rig MeteredOff`, `rig PullRefresh`. Expect: ok, finishes,
no "rest next time". Article count not lower than before S3 by more than
the rows' "aged out". Put Sync on Wi-Fi only back.
Always end with `rig NetNormal` and `rig MeteredOff`, also when a step fails.

## Block P - one panel window (about 15 min)
Needs a home app on the phone that shows Whisper's page left of the home
screen (Lawnchair with Whisper as its feed). `rig LauncherPage`, `rig Shot p1`.
If it isn't Whisper's page: write "needs owner: Lawnchair with Whisper as feed
on the test phone", skip P2-P4 and go on. Don't install a launcher.
P1. `rig PanelWindows`. Expect 1.
P2. Ten times: `rig OpenApp`, `rig Home`, `rig LauncherPage`, `rig Home`. Then
`rig PanelWindows`. Expect 1 (the owner's phone had 9 on 202252a).
P3. `adb shell am force-stop <the launcher's package>`, `rig Home`, `rig
LauncherPage`, `rig PanelWindows`; three times. Expect 1 each time, and the
page still opens.
P4. From the page, open an article, Back: Whisper's feed, no crash. Then `rig
Home`, `rig LauncherPage`: the page opens and scrolls.
P5. `rig PullDiag`: copy every log line with `LauncherPanel` into results.md.

## Block N - the idle night on battery (arm; 8 hours, any time of day)
`rig NetNormal` and `rig MeteredOff` first. Phone on USB, Whisper not on
screen. Then `rig OnBattery` (AC and USB powered false), `rig ArmWatch
idle-4a284ce <now + 8 h, as HH:MM> 30`, `rig WatchStatus idle-4a284ce`:
active, and the log's first line names 4a284ce. Leave the phone still.

## Block M - read the idle night (after it has ended)
`rig WatchStatus idle-4a284ce`: inactive with a stop line (if still running:
`rig StopWatch idle-4a284ce`). Then `rig OnCharger`, `rig OpenApp`, wait
10 s, `rig PullDiag`. From Sync history, n-state.txt and n-logcat.txt:
- M1. Did deep Doze happen (deep IDLE for most readings after the first hour)?
- M2. The night's automatic syncs: start, length, "from server" and its
  brackets. None stuck "running"; "from server" under 2 minutes each. If one
  says "rest next time", the next one goes on from there.
- M3. Over the night at least one has more than 0 new.
- M4. No crash or ANR (crash buffer, dropbox, n-logcat).
- M5. `rig DozeState`: powered line true again after OnCharger.
`rig PhoneNormal`.

## Report
On each job's item and on the build card: PASS / FAIL per step with the
evidence (text read, screenshot names), "needs owner" steps listed, and
results.md attached.
