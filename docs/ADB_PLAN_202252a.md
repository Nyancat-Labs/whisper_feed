# Device test plan: preview 202252a, the sixth 1.0.9 preview (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-202252a` folder, never inside the repo. Each step is one helper
call (`rig <Helper>`) or one adb command: no compound shell lines.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
Test phone only (the OnePlus 6, signed in to the test FreshRSS account).
No quiet hours: jobs run whenever they're due (owner, 18 December 2026).
Build card: Szept 958.

**What's new since f85d4c7** (wording only, no logic):
- Account page (Szept 953): the line under the server names no longer says
  articles are fetched from the feeds themselves; the limits paragraph says
  feeds the phone can't fetch still come from the server "with Articles from
  your sync server off".
- Backup page: "Apart from a sync account you add yourself, this is the only
  part of the app that can send your data anywhere."
- The long dash is a plain hyphen in English texts and the "no value"
  placeholder in every language.

**New in this round: a night on battery, as far as Android knows** (owner,
23 December 2026). Every idle night so far ran on the charger, where the
phone never enters deep Doze (f85d4c7's night: ACTIVE all night). This one
uses `rig OnBattery`: `dumpsys battery unplug`, so the phone stays on USB
(no flat battery) but Android treats it as unplugged and lets Doze happen
by itself. Doze is not forced (no `force-idle`, unlike `rig DozeOn`), so the
night shows what a phone left on a table does. `rig OnCharger` (battery
reset) ends it; `rig DozeOff` also resets the battery.

Baseline: f85d4c7's charger night (Szept 950): background syncs 75 / 12 /
12 s, from server 70 / 7.1 / 7.1 s, no "rest next time".

Jobs, in this order, one Szept `rig-run` item each:
1. Install, Block A, Block C (the changelog), Block S (about 60 min).
2. Block N, arm the idle night on battery (8 h, any time of day).
3. Block M, read it, after the watch has ended.

## Before you start
- No forced Doze left on the phone: `rig DozeState` shows deep not IDLE and a
  powered line true (else `rig DozeOff`, and say so).
- `rig DeviceCheck`. `rig PhoneQuiet`. On the charger (USB).

## Install 202252a
Before: note the counts in Diagnostics (articles, saved, pinned, sources).
`rig FetchApk 958 202252a` in the run folder, then `rig InstallOver`
the path it prints. `rig OpenApp`. Version ends in **202252a**, else stop.
Counts unchanged (articles may differ by a sync's worth).

## Block A - the app (about 10 min)
A1. About: the version ends in 202252a. `rig Shot a1`.

A2. Account page (953). `rig Shot a2`, scrolled to show the text under the
server names and the paragraph after the switch. Expect: "Works with
FreshRSS, Miniflux, Inoreader and BazQux." with nothing after it, and the
paragraph has "With Articles from your sync server off, feeds the server can
fetch but this phone can't ... still come from it". No "fetched from the
feeds themselves" anywhere on the page.

A3. Backup page. `rig Shot a3`. Expect: "Apart from a sync account you add
yourself" in the first paragraph, and no long dash in it.

A4. Quick look: Cards on All, `rig ScrollFor 5`, `rig Shot a4`. As on
f85d4c7; no crash. A setting with no value shows "-", not a long dash.

## Block C - the 1.0.9 changelog on the phone (about 30 min)
The owner asked (23 December 2026) for each entry under "Unreleased" in
CHANGELOG.md to be checked on this build before the release candidate. One
step per entry; where the rig can't check one, say why rather than skip it
silently. Put every setting you change back as it was.
C1. Read and skipped look different. Settings: "Articles you have read" to
  "Grey out". Open an article, go back: its headline is grey, its picture is
  not faded. Skipping is learned, not a menu: turn on "Fade sources you
  skip", `rig Shot c1`: a skipped source's cards fade whole. Put both
  settings back.
C2. List views: the source line. Layout "List": tap the empty part of the
  source line, right of the name: the article opens. Back; tap the source's
  name: the source opens. `rig Shot c2`. Same in "List with pictures". Put the
  layout back.
C3. Weather place rounded to about ten kilometres: not checkable on the
  phone without intercepting the request; covered by unit tests. Write "not
  on device".
C4. Overnight syncs do less each run, so they finish: Block M answers this
  (M2).
C5. Plain http for a home server. The sign-in form shows only when signed
  out: Sign out, then address `http://192.168.1.5` (a home range; the
  192.0.2.x documentation range is not one, and goes to https): the red
  warning "This server uses plain http ..." shows. Address
  `http://example.org`: corrected to https, no red warning. `rig Shot c5`.
  Sign back in with `rig TestServer`, `rig TestUser`, `rig TestApiPass`
  (they type the test account from the rig's local env file, never
  printed) and check it syncs.
C6. Removed on the server. Account page: if "Removed on the server: N"
  shows, open "Remove them here…": a list with a tick box each, and "Remove
  (N)" only after ticking. `rig Shot c6`, then cancel. If the section
  isn't there, say so: it needs a feed removed on the test server, which
  this job doesn't do.
C7. Feeds the phone can't fetch come from the server: passed as S4 on
  f85d4c7 with the same code. Read the newest Sync history lines from S1 for
  "feeds the phone couldn't fetch"; if none shows, write "carried over from
  f85d4c7".
C8. Articles come from the sync server: S1 below (its line says "articles
  from the server: ...").
C9. Save during a sync. `rig PullRefresh`, and while Sync history's newest
  row is "running": open a source, switch "Keep this source on" off, Save.
  When the sync has ended, open the source again: the switch is still off.
  Switch it back on and Save.
C10. The release's news as the first story: it shows once per version code,
  and every 1.0.9 preview is build 9, so it was likely put away on an earlier
  preview. Look at the top of All: an "Updates · Whisper" story or none.
  Either way note it; none is not a fail here.

## Block S - one quick sync check (about 10 min)
S1. One `rig PullRefresh`; wait until Sync history's newest row isn't
"running" (poll, don't wait a fixed time). Expect: ok, "from server" a few
seconds, no "rest next time" (as on f85d4c7).

## Block N - the idle night on battery (arm; 8 hours, any time of day)
Phone on USB, Whisper not on screen. Then:
- `rig OnBattery`: screen off, battery unplugged as far as Android knows.
  Expect its DozeState line: AC powered false, USB powered false, deep not
  IDLE yet (Doze comes by itself, usually within an hour of a still phone).
- `rig ArmWatch idle-202252a <now + 8 h, as HH:MM> 30`
- `rig WatchStatus idle-202252a`: active, and the log's first line names
  202252a.
Nothing else on the phone until Block M. Don't touch or move it: movement
wakes it out of deep Doze.

## Block M - read the idle night (after it has ended)
`rig WatchStatus idle-202252a`: inactive with a stop line (if still running:
`rig StopWatch idle-202252a`). Then `rig OnCharger` (battery back to real),
`rig OpenApp`, wait 10 s, `rig PullDiag`. From Sync history, n-state.txt and
n-logcat.txt:
- M1. Doze happened: n-state.txt shows "USB powered: false" all night and
  deep IDLE for most readings after the first hour. If deep never reached
  IDLE, say so: the rest is then a charger-like night.
- M2. The night's automatic syncs: when each started, its length, its "from
  server" seconds. Expect: fewer than on the charger (Doze holds them to
  maintenance windows), each ended ok or with its note, none stuck
  "running", no eight-minute line, "from server" under 2 minutes each time.
- M3. Over the night at least one sync says "articles from the server: ..."
  with more than 0 new. If none ran at all for over 4 hours, that is a
  finding: note the longest gap.
- M4. Full text ran only after a sync had ended (or was held by Doze: say
  which).
- M5. No crash or ANR (crash buffer, dropbox, n-logcat).
- M6. `rig DozeState`: powered line true again after OnCharger.
`rig PhoneNormal`.

## Report
On each job's item and on the build card: PASS / FAIL per step with the
evidence (text read, screenshot names), "needs owner" steps listed, and
results.md attached.
