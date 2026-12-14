# Device test plan: preview a72730b, the 1.0.8 candidate (ADB run)

For whichever rig runs it (docs/ADB_TESTING.md, "Test rigs"): `git pull`,
read the runbook (helpers and ground rules), then this file. Output to the
rig's `run/<date>-a72730b` folder, never inside the repo.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
On the owner's phone, ask before deleting or switching off any of the
owner's sources, and never wipe. Steps marked **test phone only** are
skipped on the owner's phone ("skipped: owner's phone").

**Database 34**, as d702466. It installs over d702466, 5c963cb, f841866,
708f6ce, 7af124b or 3eae8ef with the data kept. Replaces ADB_PLAN_3eae8ef
as the 1.0.8 candidate (owner, 14 December): 3eae8ef plus a Stop button for
automatic backups (787), a feed-history line for dropped items (743) and
whole-word blocked words (789). A rig that already ran ADB_PLAN_d702466 on
d702466 need not redo Blocks B and C; A1 and the new A9-A13 run on a72730b.

## New since 3eae8ef (owner, 14 December: both in 1.0.8)
- Backup page: "Stop automatic backups", shown whenever a folder is set. It
  cancels the daily backup, forgets the folder, gives up access to it and
  clears the "Backups have stopped" warning; backups already written stay
  in the folder (787).
- Feed history (Export diagnostics, per source) says what was dropped
  before storing: "new 0 · 36 blocked" for blocked words, "· N too old"
  for the sync range. CBS Sports' "new 0" was the blocked word "sport",
  which every cbssports.com link holds (743).
- Blocked words match whole words (with a plural or possessive) in the
  title, summary and author only; links and full text no longer count.
  "sport" takes "Sports" and "sport's", not "transport" or "passport".
  Every feed is read once more after the update (789).

## In 3eae8ef since d702466 (owner, 14 December: both in 1.0.8)
- The full FreshRSS match is skipped when nothing here is waiting for it:
  after the feed-by-feed match it used to read the server's whole list on
  every Wi-Fi sync (2,000 items, 3 MB) and match nothing. Sync history then
  says "match read nothing, all matched" (739).
- At the bottom of the feed, a card held back to break up one source's run
  is no longer put days down the list: never after a card more than 6 hours
  away from it (748).

## In d702466 since f841866 (owner, 13 December: all six in 1.0.8)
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

## Install a72730b
Before: note the counts in Diagnostics (articles, saved, pinned, sources).
`adb install -r` the APK. `OpenApp`; versionName ends in **a72730b**, else
stop. Counts unchanged (articles may differ by a sync's worth).

## Block A – the fixes in this build
A1. About → version ends in a72730b. Font scale 1.3: the package name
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

A9. FreshRSS match (739). Needs a FreshRSS account signed in; on the
test phone sign in to the FreshRSS test server first (docs/FRESHRSS_TEST_SERVER.md)
and note that in results.md. On Wi-Fi, pull to refresh twice, a few
minutes apart, then export diagnostics. Expect in Sync history, on the
account part of each sync: "recent match read …" as before, and "match
read nothing, all matched" on most Wi-Fi syncs; when it does read pages,
some are matched. Fail: two Wi-Fi syncs in a row with "match read 2000
items … 0 matched … more next time". Then read state still arrives:
mark one unread article read in FreshRSS's web page (test server; on the
owner's phone ask first), sync, and it shows as read in Whisper.

A10. Card order at the bottom (748). Sort Newest. Choose a narrow view
with days of articles (a quiet category chip, or on the test phone mute
all but a few sources as in 7af124b's A8). Scroll to the bottom and read
the last 30 cards' ages (uiautomator dump). Expect: going down, no card
is more than 6 hours newer than the card above it (no "3d" below "6d").
Put sort and filters back.

A11. Stop automatic backups (787), **test phone only** (it has a folder set,
Download/whisper-backup). List the folder first (`adb shell ls -l`). Backup
page: "Stop automatic backups" shows below "Back up now"; tap it. Expect: a
snackbar saying backups stopped and the old ones are still there; the page
says no folder is chosen and offers "Choose a folder"; `dumpsys jobscheduler`
(or WorkManager's diagnostics) no longer lists WhisperBackup; the folder's
files are all still there; Settings shows no "Backups have stopped" card.
Force-stop and start the app: still no folder, no backup written. Leave it
stopped (this also clears #783's leftover).
On the owner's phone: only check that the button shows when a folder is
set. Don't tap it unless the owner says so.

A12. Dropped items in the feed history (743). Settings → Blocked words:
note the list. **Test phone:** make sure "sport" is on it, add CBS Sports
from the library (Sports), pull to refresh, Export diagnostics. Expect the
CBS line "new N · M blocked": since 789 only items whose title, summary or
author says sport/sports are blocked, so some CBS articles now arrive (a
Manchester City appeal story, for instance) and M is the rest. Not a bare
"new 0". Then remove CBS Sports. **Owner's phone:** don't add sources;
look through the feed history in a fresh export for any "· N blocked" or
"· N too old" line and note one if present (none is not a fail).

A13. Whole-word blocked words (789). Note the list first. **Test phone:**
add the word "port" (if absent). After the next sync: no article whose
title says "port"/"ports" as a word is new, but an article whose title
holds "transport", "passport" or "sport" (not as "port") still arrives;
search the feed (uiautomator or the search box) for "transport" or
"passport" in titles synced after the install. Remove "port" afterwards.
Both phones: the first sync after the install reads every feed in full
once (Sync history: few "same", most "new"); note its duration and data
used. Not a fail unless it errors.

## Block O – the owner's build-test steps, owner's phone only
On the owner's Pixel these run on d702466 before the install (owner, 14
December; see the comment on Szept 771), then a72730b is installed and only
A1, A9-A13 run on it.
Run with the owner beside the phone; report each as #<item> T<n> pass or
fail on the build-test item, and the owner ticks it.
- 782 T1 (TalkBack): after A6, read the current
  `settings get secure enabled_accessibility_services` and
  `accessibility_enabled`. Turn TalkBack on (add
  `com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService`,
  `accessibility_enabled 1`). Settings → Feed, focus "Notify me of breaking
  news": the owner says what TalkBack announces (name, "switch", on/off);
  double tap; it announces the new state; put it back. The same on "Show in
  All" in a source's editor, leave without saving. Restore both settings.
- 782 T2: alerts on, notifications allowed: no "Notifications are off" card
  (A7's owner's-phone line). Don't revoke anything.
- 782 T3: A5, with its screenshot.
- 782 T6 can't finish tonight: the phone stays locked overnight as normal; the
  owner exports diagnostics the next day (or `adb pull` from Download/).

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
