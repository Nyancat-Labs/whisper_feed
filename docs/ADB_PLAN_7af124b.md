# Device test plan: preview 7af124b, the 1.0.8 candidate (ADB run)

For whichever rig runs it (docs/ADB_TESTING.md, "Test rigs"): `git pull`,
read the runbook (helpers and ground rules), then this file. Output to the
rig's `run/<date>-7af124b` folder, never inside the repo. The toolbox
changed on 12 December: `OpenApp` uses `am start` and `Portrait` stays
locked; use the repo copy.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
On the owner's phone, ask before deleting or switching off any of the
owner's sources, and never wipe. Steps marked **test phone only** are
skipped on the owner's phone ("skipped: owner's phone").

**Database 34**, as 5c963cb. It installs over 5c963cb or bd5f59b with the
data kept. On the test phone it goes over 5c963cb after that build's plan
(docs/ADB_PLAN_5c963cb.md) has run.

## In this build since 5c963cb
- OPML import of a deleted source puts it back with its saved articles
  (Szept 742).
- Tapping a category chip no longer shows the previous list while the new
  one loads (745).
- Your reading at larger text: legends wrap whole keys, tile labels
  hyphenate; fr Data sources page title is "Sources de données" (746, 748).
- Backups are written one at a time; choosing a folder that already has a
  backup no longer leaves "(1)" files (747).
- "Hide source" on a card keeps the source out of All; it stays on and still
  shows under its categories and in search (748, owner's decision).

## Before you start
- `adb devices` shows the phone. Note font scale, night mode, app locale,
  rotation and the feed's sort and filters, so Block D can put them back.
- Crash watch in its own window (errors.txt). `PhoneQuiet`. On the charger.

## Install 7af124b
Before: note the counts in Diagnostics (articles, saved, pinned, sources).
`adb install -r` the APK. `OpenApp`; versionName ends in **7af124b**, else
stop. Counts unchanged (articles may differ by a sync's worth).

## Block A – the fixes in this build
A1. About → version ends in 7af124b.

A2. OPML re-add keeps saved (742). **Test phone only.** Pick a small source
with one saved article (save one if needed); note its id and title. Export
subscriptions (Sources → menu → Export OPML) to Download. Delete the source
(saved kept). Import it (Sources → menu → "Import feeds from OPML"). Expect:
Sources lists it once, under its old category; Bookmarks still has the saved
article, bookmarked; in the database it has its old id (`sqlite3` not
needed: Diagnostics' saved count is unchanged).

A3. Chip switch (745). On All, scrolled to the top. Screen record; tap a
category chip, wait 3 s, tap All, wait 3 s. Five times. Expect: never the
previous list under the new chip (at most a moment of empty feed below the
chips). Note the longest gap.

A4. Larger text (746). `FontScale 1.3`. Your reading (Settings → Your
reading) in en and de: screenshots of the tiles and both legends. Expect: no
word broken mid-word ("Meistge-lesen" with a hyphen is right; "Meistgeles/en"
is not); legend keys wrap whole ("Evening" on one line). Then fr at 1.0:
Settings → Sources → the list page title is "Sources de données". Back to
the noted font scale.

A5. Backup Replace (747). **Test phone only.** Settings → Backup → choose
the folder that already holds a backup → Replace. Then
`adb shell ls -l <folder>` (its path from the picker). Expect: the three
files and three `.previous` files, no file with "(1)". Then wait 10 min and
list again: unchanged (the scheduled backup skips within the hour).

A6. Hide source (748). On the owner's phone, ask which source to use; on
the test phone any small one. Card menu → Hide source. Expect: the snackbar
"<source> kept out of All" with Undo; the source's cards leave All; Sources
shows it still on; its category chip still shows its cards. Then source
editor: "Show in All" is off. Turn it back on (or Undo) and check its cards
return to All.

A7. CBS Sports (743). **Test phone only.** From the rig's shell, not the
phone: `curl -sS -A "Mozilla/5.0 (compatible; Whisper/1.0.7;
+https://github.com/Nyancat-Labs/whisper_feed)" -o cbs.xml -w "%{http_code}
%{content_type}\n" https://www.cbssports.com/rss/headlines/` and
`grep -c "<item>" cbs.xml`. Add CBS Sports from the library if it isn't
there, sync, and note its line in Sync history and its article count.
Report the status, type, item count and the first 300 bytes if it isn't
RSS.

A8. Muted category (744). **Test phone only.** Filter sheet: mute only
News. `FeedLog`, open All, wait for the list, `FeedLogStop`. Then filter
sheet → sort Chronological, scroll to the bottom. Expect: FeedTrace's
emission size is 500 (or all there is); the oldest card is older than the
newest-500-of-everything cut-off. Record both times. Unmute, sort back.

A9. From the test phone's 5c963cb run (Szept 753), read-only:
- At `FontScale 1.3`, About: does the header split the package name
  ("whisper.de / v")? Screenshot. Settings → About → "Help translate
  Whisper" in de and uk: how many lines is the summary (plan says 2)?
- `adb shell dumpsys package com.nyancatlabs.whisper.dev | grep POST_NOTIFICATIONS`:
  granted true/false, and whether "Notify me of
  breaking news" is on. Report only; don't change the permission.
- If Archaeology Magazine is among the sources, does its card snippet show
  a wide blank indent at the start? Screenshot.

## Block B – carried over from ADB_PLAN_5c963cb
Its A5 (feed time limit) and A6 (FreshRSS), if not already passed on this
phone with 5c963cb. On the test phone, its Block B (overnight locked) is
run on 5c963cb; here only if 5c963cb's was skipped.

## Block C – the usual measurements
Cold and warm start (5 each, median), scrolling P50/P99 during a sync, as
in ADB_PLAN_112631d Block B. Compare with 5c963cb on the same phone; flag
warm start over 100 ms (Szept 188).

Also memory, because the test phone saw more during a sync on 5c963cb (PSS
291 MB / Java heap 89 MB, against 207 / 52 on 112631d; Szept 753, 188):
`adb shell dumpsys meminfo com.nyancatlabs.whisper.dev` idle on the feed,
then again mid-sync while scrolling (pull to refresh, scroll steadily for
20 s, take it at about 15 s). Three of each; report TOTAL PSS and Java Heap,
and keep the scroll pattern the same each time.

## Block D – put back
Rotation (`PhoneNormal` gives auto-rotate back), font scale, locale, night
mode, sort and filters as noted.

## Report
results.md in the run folder: each step Pass / Fail / Skipped with the
evidence file. One Szept item per bug (search first), as the runbook says.
