# Device test plan: preview d702466, the 1.0.8 candidate (ADB run)

For whichever rig runs it (docs/ADB_TESTING.md, "Test rigs"): `git pull`,
read the runbook (helpers and ground rules), then this file. Output to the
rig's `run/<date>-d702466` folder, never inside the repo.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
On the owner's phone, ask before deleting or switching off any of the
owner's sources, and never wipe. Steps marked **test phone only** are
skipped on the owner's phone ("skipped: owner's phone").

**Database 34**, as f841866. It installs over f841866, 708f6ce or 7af124b
with the data kept. Replaces ADB_PLAN_f841866: f841866 plus the six fixes
below.

## In this build since f841866 (owner, 13 December: all six in 1.0.8)
- Statistics' per-source list counts only articles that reached the screen
  here; mark all read and server reads no longer inflate it (Szept 761).
- The launcher panel syncs on a cold start only when the feed is stale (the
  rule the app uses when opened); syncs cut short by a force-stop or by
  Android show as "interrupted: app stopped" from the next start, not
  "running" for good (762).
- Switch rows in Settings and in the source editor are one toggleable
  control: Android reports them checkable, with their state (763).
- Switching on "Notify me of breaking news" asks for the notification
  permission (Android 13+). While it's on and notifications are off, a card
  says "Notifications are off for Whisper" and opens Android's page (757).
- Small fixes (758): the source editor's On switch says articles go after a
  day; "Help translate" is shorter; the package name on About wraps at its
  dots; card summaries lose tab and space runs; Diagnostics counts sources
  kept out of All.
- A test fix only (770); nothing to check on the phone.

## Before you start
- `adb devices` shows the phone. Note font scale, night mode, app locale,
  rotation, the feed's sort and filters, and whether POST_NOTIFICATIONS is
  granted (`dumpsys package` → runtime permissions), so Block D can put
  them back.
- Crash watch in its own window (errors.txt). `PhoneQuiet`. On the charger.

## Install d702466
Before: note the counts in Diagnostics (articles, saved, pinned, sources).
`adb install -r` the APK. `OpenApp`; versionName ends in **d702466**, else
stop. Counts unchanged (articles may differ by a sync's worth).

## Block A – the fixes in this build
A1. About → version ends in d702466. Font scale 1.3: the package name
breaks only at dots (no "com.nyancatlabs.whispe" / "r.dev" split); the
"Help translate" line fits in two lines in en, de and uk. Font scale back.

A2. Diagnostics (Settings → Help → Report a problem → Export diagnostics).
Expect: a "Kept out of All:" line under Switched off, with a number that
matches the sources whose "Show in All" is off. In Sync history, no row
says "running" except a sync that is running at that moment.

A3. Panel sync on start (762). Note the newest "panel" row in Sync
history. Force-stop and start the app 5 times within 3 minutes (as
7af124b's Block C did), then export diagnostics. Expect: no new "panel"
row if the newest sync was less than 15 minutes (or the sync interval)
ago; at most one otherwise. Write down the rows added.

A4. Interrupted runs (762). Pull to refresh; while the sync runs (or the
"full text" run after it), force-stop. Start the app, export diagnostics.
Expect: that run says "interrupted: app stopped", with "-" for time.

A5. Statistics (761). Statistics → Your reading → by source. Expect: no
source's "seen" is larger than the total seen at the top. Screenshot it
and note the top three sources' numbers.

A6. Switches for screen readers (763). `uiautomator dump` of Settings →
Feed: the "Notify me of breaking news" row is `checkable="true"`, and
`checked` matches the switch. Tap it, dump again: `checked` flipped. Tap
back. The same for "Show in All" in a source's editor (do not save).
Expect: one node per row that is checkable, not a row plus a switch.

A7. Notification permission (757), **test phone only**. With breaking
alerts off: `pm revoke com.nyancatlabs.whisper.dev
android.permission.POST_NOTIFICATIONS` (the app restarts; that's
expected). Settings → Feed → switch "Notify me of breaking news" on.
Expect: Android's "Allow Whisper to send you notifications?" dialog. Tap
Don't allow. Expect: below the switch, a card "Notifications are off for
Whisper" with "Open notification settings". Tap it: Android's
notification page for Whisper opens. Allow notifications there, press
back. Expect: the card is gone. Switch alerts off, then on again: no
dialog this time (already allowed). Put the switch back as found.
On the owner's phone: just check that with alerts on and notifications
allowed, no card shows.

A8. Card summaries (758). Find a card that showed a wide gap at the start
of its summary in the 7af124b run (A9 note); the gap is gone. Screenshot.

## Block B – carried over
From ADB_PLAN_7af124b, the steps marked test phone only that the Pixel
skipped (A2 OPML, A5 backup, A7 CBS Sports, A8 muted category), on the test
phone only. And from ADB_PLAN_f841866, A2–A6 (sort by Source, hide with
the sort, search follows the chip, chip switch during a search and without
one, the panel) if that plan was not run on this phone.

## Block C – the usual measurements
Cold and warm start (5 each, median), scrolling P50/P99 during a sync, as
in ADB_PLAN_112631d Block B; memory idle and mid-sync as in
ADB_PLAN_7af124b Block C (same scroll pattern). Compare with f841866 or
7af124b on the same phone; flag warm start over 100 ms (Szept 188). The
cold starts double as A3's evidence: count the "panel" rows they add.

## Block D – put back
Rotation (`PhoneNormal` gives auto-rotate back), font scale, locale, night
mode, sort and filters, and the notification permission as noted.

## Report
results.md in the run folder: each step Pass / Fail / Skipped with the
evidence file. One Szept item per bug (search first), as the runbook says.
