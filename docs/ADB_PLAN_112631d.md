# Device test plan: preview 112631d (ADB run)

For whichever rig runs it (docs/ADB_TESTING.md, "Test rigs"): `git pull`,
read the runbook (helpers and ground rules), then this file. Helpers are
named, not spelt out; each rig has its own version (PowerShell on the
laptop, `docs/adb/toolbox.sh` on the test phone). Output to the rig's
`run/<date>-112631d` folder, never inside the repo.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
`pm clear` or uninstall only on the test phone, only in Block F. On the
owner's phone, ask before deleting or switching off any of the owner's
sources, and never wipe.

**Test phone:** run this after ADB_PLAN_50ecf09 (Szept 693), so Block B gets
a third column on the same phone. **Owner's phone:** compare with the
9 December run (50ecf09).

## In this build since 50ecf09
- Back in landscape closes the article instead of leaving the app (Szept 697).
- Muted sources and categories narrow the feed query, not the newest 500
  articles (Szept 698).
- Category chips and the source list shared, ready at once after Back (Szept 623).
- Welcome screens: restore from a backup survives a rotation (Szept 692; needs a
  fresh install, so not in this run).
- Diagnostics: article counts and Storage get 15 s instead of 4 s; saved
  articles counted, not loaded (Szept 699, part 2).

## Before you start
- `adb devices` shows the phone. Note font scale, night mode, app locale,
  rotation and the feed's sort and filters, so Block E can put them back.
- Crash watch in its own window (errors.txt), as in earlier runs.
- `PhoneQuiet` (Do Not Disturb and Stay awake on). The phone is on its charger.

## Install 112631d
Laptop: `FindApk 112631d`, then `adb install -r` it. Test phone: the APK in
the run folder, or `scripts/test-rig-build.sh` once the phone takes
test-signed builds (Szept 690). `-r` keeps the data.
Then `OpenApp`; versionName ends in **112631d**, else stop.

## Block A – the fixes in this build
A1. About → version ends in 112631d.

A2. Landscape Back (Szept 697). `Landscape`, open an article from the feed.
1. System Back. Expect: the article closes, the feed stays on screen, Whisper
   is still in front (`adb shell dumpsys window | grep mCurrentFocus`).
2. Open another article, use the app's own back arrow. Same expectation.
3. Sources page: open a source's details, Back. Expect: back on the list.
4. A second Back on the feed (no article open). Expect: now the app goes to the
   background, as Back does in portrait.
`Shot` after each. Then `Portrait`.

A3. Muted sources (Szept 698). Filter sheet: mute the busiest sources until
about 13 are left (on the owner's phone, ask the owner which; mutes are
undone in Block E). Pull to refresh, wait for the sync to end, scroll to the
bottom of All. Expect: the oldest card is days old, not hours (9 December:
three hours of articles). Record the oldest card's age and the number of
cards. Then mute one category instead of sources and check the same.

A4. Back from an article (Szept 623). `FeedLog`. Open an article, wait 3 s,
Back, `Shot` straight away, and again after 1 s. Five times, once during a
sync. `FeedLogStop`. Expect: the chip row is complete in the first shot (not
just "All"); feed loads after Back drop from 9 December's 3 in 5 s (one load
for the article being marked read is fine). Record loads per Back.

A5. Diagnostics during a sync (Szept 699, part 2). Pull to refresh; while
"Updating…" shows, export diagnostics and `PullDiag`. Expect: "== Counts =="
has Articles stored, Unread and Bookmarked; "== Storage ==" is there; no
"unavailable" line. Record how long the export took. Once more after the sync.

A6. Keep this source on (Szept 699, part 1, unchanged code: is it still
there?). Switch a small source off through its details page, Save. Then
"Keep this source on", Save once. Expect: one Save is enough, and the Sources
list shows it on within 2 s. Once with no sync, once during a sync. Record
how many Saves and how long. On the owner's phone, ask which source first.

A7. Pictures (Szept 563). Scroll the feed for a minute, export diagnostics,
copy "== Images ==". Record each reason and count and the failure rate
(9 December: 6 of 473, 4 null bitmaps, 2 × 404). Any "http 301" line should
now say why in brackets.

A8. Tech chip (9 December side finding). Tap the Tech chip, `Shot` at once
and after 1 s. Expect: no card from another category in the first shot.
Record if one shows.

## Block B – measurements
As in ADB_PLAN_50ecf09.md Block B, medians of 5, noting whether a sync ran.
Compare within this phone only.

| | 50ecf09 (this phone) | 112631d |
|---|---|---|
| Feed loads/s during sync, peak | | |
| Feed loads after Back (A4) | | |
| Cold start, median TotalTime | | |
| Warm start, median (Szept 188: 76 → 100 ms on the owner's phone) | | |
| PSS idle / during sync | | |
| Java heap idle | | |
| Janky frames scrolling during a sync, P99 | | |

Anything worse by more than 20% gets a line in the report. Warm start
matters most: if it is still slower than 5b5df7a, record `adb shell am start -W`
output for 10 runs so the cloud session can look into it.

## Block D – landscape sweep
Now that Back works in landscape: `Landscape`, then the feed, an article,
Sources, the feed library, Settings, Statistics and the launcher page in
English and one long language (German or Russian). Look for cut-off text,
overlapping panes and buttons out of reach. `Shot` each, `Portrait` at the end.

## Block F – fresh install (test phone only, last before Block E)
Skip on the owner's phone. Before: `adb shell getprop ro.serialno` matches
device.env, and a subscriptions backup is pulled to the run folder.
F1. `adb shell pm clear com.nyancatlabs.whisper.dev`, `OpenApp`. Expect: the
welcome screens.
F2. Restore from a backup on the welcome screens (Szept 692): start the
restore, and while the system folder picker is open, `Landscape`; pick the
backup; `Portrait`. Expect: Whisper comes back on the restore step and the
sources arrive (count them against the backup). 9 December: it came back on
the first welcome page and restored nothing.
F3. Same again without rotating, as the control.
F4. Starter feeds: wipe again, tick three starter feeds, rotate, continue.
Expect: the same three still ticked.
Leave the phone restored from the backup, as before the block.

## Block E – finish
- Undo every mute, restore language, text size, night mode, rotation, sort
  and filters; check every source is on that was on before.
- Report, one document, `results.md` in the run folder: Block A PASS/FAIL
  with evidence, the Block B table, Block D findings with screenshot names,
  errors seen, anything skipped and why.
- Post it on the Szept build-test item for 112631d if the connector works,
  else the owner sends results.md to the cloud session.
- `PhoneNormal`. On the owner's phone, remind the owner to switch Wireless
  debugging off.
