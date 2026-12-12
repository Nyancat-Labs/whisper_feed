# Device test plan: preview 5c963cb, the 1.0.8 candidate (ADB run)

For whichever rig runs it (docs/ADB_TESTING.md, "Test rigs"): `git pull`,
read the runbook (helpers and ground rules), then this file. Output to the
rig's `run/<date>-5c963cb` folder, never inside the repo.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
On the owner's phone, ask before deleting or switching off any of the
owner's sources, and never wipe.

**Database 34.** This build upgrades the database from 33 to 34 (the
FreshRSS merge). Installing over bd5f59b or 112631d keeps the data; nothing
older can be installed over it afterwards without uninstalling. On the test
phone, after 693: install over 5b5df7a (data kept), which also tests the
32/33 → 34 path.

## In this build since 112631d (everything in bd5f59b, plus the FreshRSS merge)
- Turning the phone no longer replays the splash (Szept 701).
- Feeds that are also on the sync server say so, and deleting one asks first
  (Szept 712, part 1). The account page says what syncs with FreshRSS and
  what doesn't (Szept 711).
- A feed fetch has a three-minute limit and stops when the run's eight
  minutes are up; a run Android stops says how long the phone slept
  (Szept 721).
- About → Contact: "Help translate Whisper", to Weblate, in all ten
  languages (Szept 570).
- FreshRSS (GitHub #33): new articles matched feed by feed, also on mobile
  data (722); articles the server read before the phone showed them stay out
  of the feed (710); the account page sentence rewritten (727). Already
  checked on the test phone with 8ca09fe (Szept 737).

## Before you start
- `adb devices` shows the phone. Note font scale, night mode, app locale,
  rotation and the feed's sort and filters, so Block D can put them back.
- Crash watch in its own window (errors.txt). `PhoneQuiet`. On the charger.

## Install 5c963cb
Before: note the counts in Diagnostics (articles, saved, pinned, sources).
`adb install -r` the APK (`-r` keeps the data). `OpenApp`; versionName ends
in **5c963cb**, else stop.

## Block A – the fixes in this build
A1. About → version ends in 5c963cb.

A1b. Upgrade to database 34. Diagnostics counts match the ones noted before
(articles may differ only by a sync's worth; saved, pinned and sources
exactly). The feed, Bookmarks and a saved article open. No crash in
errors.txt.

A2. Splash on rotation (701). On the feed, `Landscape`, wait 2 s, `Portrait`.
Screen record both turns. Expect: no splash frame in either; the feed keeps
its scroll position.

A3. Translate row (570). About → scroll to Contact. Expect: "Help translate
Whisper" with the pencil icon and its summary on two lines at most. Tap it:
the browser opens hosted.weblate.org/projects/whisper. Back to Whisper.
Repeat the screenshot (no tap) in pl, fr, de, uk and at 130% text; no label
ends in "…".

A4. Sync server notes (711, 712). Only if an account is signed in; else
"skipped: no account". Settings → account page: the sentence on what syncs
is there in full. Open a feed that is also on the server → its edit page:
the note says it is also on the sync server. Start deleting it and **cancel**
at the dialog. Expect: the dialog says it will be removed from the server
too. Nothing deleted.

A5. Feed time limit (721). Pull to refresh with the screen on; then
Settings → Diagnostics → Sync history. Expect: no feed's time over 180 s,
no run over 480 s. Note the slowest feed and its time.

A6. FreshRSS (only with an account; else "skipped: no account"). Pull to
refresh on Wi-Fi. Sync history line has "recent match read N items in K
feeds, M matched". Account page: the sentence says articles a server filter
marks read are kept out of the feed.

## Block B – a long sleep (only on the test phone)
B1. Run the runbook's "Overnight sync check" (screen locked, logcat to a
file), for at least 2 hours. Then unlock and open Sync history. Expect: any
run that was stopped ends "phone asleep for N min of it", and no run's
feeds step is over 480 s of awake time. Report the sync starts, the standby
bucket and the gaps, as the runbook says (the 6-hour frozen run of Szept
721 is the thing to catch).

## Block C – the usual measurements
Cold and warm start (5 each, median), and scrolling P50/P99 during a sync, as
in ADB_PLAN_112631d Block B. Compare with 112631d; flag warm start over
100 ms (Szept 188).

## Block D – put back
Rotation, font scale, locale, night mode, sort and filters as noted.

## Report
results.md in the run folder: each step Pass / Fail / Skipped with the
evidence file. One Szept item per bug (search first), as the runbook says.
