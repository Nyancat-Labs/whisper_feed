# Device test plan: preview a8c5f85, background syncs on the charger (ADB run)

For whichever rig runs it (docs/ADB_TESTING.md, "Test rigs"): `git pull`,
read the runbook (helpers and ground rules), then this file. Output to the
rig's `run/<date>-a8c5f85` folder, never inside the repo.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
Test phone only (the OnePlus 6, signed in to the test FreshRSS account).

**Database 34**, as 961098f. It installs over 961098f with the data kept.
The first 1.0.9 build: 1.0.8 (961098f) plus the About wording change (805)
and cheaper background syncs on the charger (Szept 808):
- the eight-minute line ends with the run's notes ("; foreground refused");
- matching new skips a feed asked in the last 30 min unless something new
  of it has arrived since;
- matching no longer reloads every matched article per page and per feed;
- a feed still downloading a minute after the background feeds' four-minute
  cut-off is left for next time ("N left for the next sync");
- full text waits while any sync runs, and tries again a minute or so later;
- the background full match reads up to 4 pages (was 2) and starts none
  after six minutes.

Two jobs, two Szept items: **the evening job** (install, Block A, arm
Block N) and **the morning job** (Block M). Baseline to compare with: the
961098f nights on USB, #796 and 15→16 Dec (#808 comments 1091 and 1095: 7
scheduled syncs, all ok, 82–106 s, 2 h 03 to 2 h 57 apart, none stuck; each
"foreground refused", full match stopped at 500 items / 2 pages). The
forced-Doze night #813 never ran (the rig rebooted and lost its timer); a
deep-Doze night on a8c5f85 follows #831 (#844).

## Before you start (evening)
- No forced Doze left on the phone: `adb shell dumpsys
  deviceidle` not forced, `dumpsys battery` not unplugged (else `dumpsys
  deviceidle unforce` and `dumpsys battery reset`, and say so).
- `DeviceCheck`. Crash watch in its own window (errors.txt). `PhoneQuiet`.
  On the charger (USB), as every night.

## Install a8c5f85
Before: note the counts in Diagnostics (articles, saved, pinned, sources).
`InstallOver` the APK from the build card. `OpenApp`; versionName ends in
**a8c5f85**, else stop. Counts unchanged (articles may differ by a sync's
worth). Sync is on its usual schedule; leave the settings as they are.

## Block A – the evening checks (about 30 min)
A1. About → version ends in a8c5f85. Contact us → under "Report a bug on
GitHub": "Public, no diagnostics. For a private report, use Report a
problem" (805).

A2. Logcat for the rest of the evening job: `adb logcat -c`, then
`adb logcat -v time -s GoogleReaderSync FeederFullText RssLocalSync
FeedSyncer WM-WorkerWrapper > a-logcat.txt` in the background.

A3. Matching new skips what it just asked (808 part 2). `PullRefresh`;
wait for the sync to end (Sync history row not "running"). Within 10
minutes, `PullRefresh` again. Expect in a-logcat.txt: two "Recent match:
N feeds waiting, asked M" lines, the second asking no more feeds than the
first, and fewer whenever nothing new arrived in between. Write both lines
down (counts only).

A4. Full text waits for the sync (808 part 5). After A3, `PullDiag`.
Expect: in Sync history, no "full text" row starts before the sync row
just before it has ended. In a-logcat.txt, a "Parsing full texts" line
during a sync is fine (the run checks, then waits); a "Fetched" or page
line from FeederFullText during a sync is a Fail.

A5. The history line (808 part 1). In the same diagnostics, every sync
line still ends with its notes; any "foreground" or "foreground refused"
note is written down. (The eight-minute line itself is Block N's.)

Stop the logcat, keep a-logcat.txt. `PhoneNormal` is not needed: leave
the phone quiet for the night.

## Block N – the night on the charger (arm before 23:00)
As the #813 watch, without forcing Doze and without unplugging: the phone
stays on USB and charging, screen off, Whisper not on screen, like a phone
on a bedside charger. From 23:00 to 07:30:
- `adb logcat -v time -s GoogleReaderSync FeederFullText RssLocalSync
  FeedSyncer WM-WorkerWrapper ActivityManager:W` to n-logcat.txt (the
  ActivityManager warnings catch "Background started FGS: Disallowed");
- every 30 min: `dumpsys deviceidle | grep -i state` and `dumpsys battery |
  grep -E "AC|USB|level"` into n-state.txt, one line each with the time.
Arm it with a timer that the morning job can find and stop (say where in
the evening job's report). Nothing else on the phone overnight.

## Block M – the morning check (from 07:30)
Stop the watch. `OpenApp`, wait 10 s, `PullDiag`. From Sync history and
n-logcat.txt, the night's automatic syncs (schedule and charger):

M1. No two "stopped: eight minutes up" lines back to back. Count the
eight-minute lines (961098f nights: most runs).

M2. Every eight-minute line ends "; foreground refused" or "; foreground"
(or "; queued").

M3. Retries ask fewer feeds: for each run that follows an eight-minute
line within an hour, its "Recent match … asked M" is lower than the run
before, unless new articles arrived (write both numbers).

M4. The full match catches up: at least one "Mapped … in N pages" line
without ", more next time" during the night; none of them over 4 pages.
"Last matched" in Diagnostics within the night.

M5. Feeds end on time: in Sync history, a background run's "feeds" step
under about 5 min; "left for the next sync" counts written down.

M6. No full-text page fetched while a FeedSyncer run is going (times from
n-logcat.txt: FeedSyncer start and end against FeederFullText fetches).

M7. No crash in errors.txt; nothing stuck "running" in Sync history.

Then `PhoneNormal`.

## Report
results.md in the run folder: each step Pass / Fail / Skipped with the
evidence file, and a short table of the night's runs (start, length,
outcome, notes, recent asked, full-match pages). Evening job: report A1-A5
and where Block N is armed, on the build card and the evening item. Morning
job: M1-M7 on the build card and the morning item, and one line on #808.
One Szept item per bug (search first), as the runbook says.
