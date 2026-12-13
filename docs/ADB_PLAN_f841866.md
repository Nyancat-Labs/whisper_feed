# Device test plan: preview f841866, the 1.0.8 candidate (ADB run)

For whichever rig runs it (docs/ADB_TESTING.md, "Test rigs"): `git pull`,
read the runbook (helpers and ground rules), then this file. Output to the
rig's `run/<date>-f841866` folder, never inside the repo.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
On the owner's phone, ask before deleting or switching off any of the
owner's sources, and never wipe. Steps marked **test phone only** are
skipped on the owner's phone ("skipped: owner's phone").

**Database 34**, as 7af124b. It installs over 708f6ce or 7af124b with the
data kept. Replaces ADB_PLAN_708f6ce (never run): 708f6ce plus one fix.

## In this build since 708f6ce
- During a search, switching chips no longer shows "Nothing matches" while
  the chip loads, and the no-results message keeps the chip row above it
  (owner's T4 note on Szept 768).

## In 708f6ce since 7af124b (owner's decision 767: all in 1.0.8)
- Sorted by Source or by Title, each source's newest 10 are added to the
  newest-500 window, so a quiet source is no longer missing from the A–Z
  list (Szept 765).
- A search under a category chip covers that chip only. With no results
  under a chip, "Search all categories" clears the chip. With no chip (All),
  search still covers every source, those kept out of All included (764).
- No empty-state message ("Nothing matches", "first fetch") while a chip's
  list is still being drawn, in the app and the launcher panel (759, 760).

## Before you start
- `adb devices` shows the phone. Note font scale, night mode, app locale,
  rotation and the feed's sort and filters, so Block D can put them back.
- Crash watch in its own window (errors.txt). `PhoneQuiet`. On the charger.

## Install f841866
Before: note the counts in Diagnostics (articles, saved, pinned, sources).
`adb install -r` the APK. `OpenApp`; versionName ends in **f841866**, else
stop. Counts unchanged (articles may differ by a sync's worth).

## Block A – the fixes in this build
A1. About → version ends in f841866.

A2. Sort by Source (765). Filter sheet → sort Source, A–Z. On All, step
slowly from the top (read the screen, don't fling) and list each source
name in order until past "C". Expect: Android Authority, AndroPlus and Ars
Technica are there (the 7af124b run had them missing), and every enabled
source in All whose name starts with A or B appears (compare with Sources).
Then the Misc chip: Archaeology Magazine is there. Note how long the list
takes to appear after choosing the sort (screen record), and one
`dumpsys meminfo` PSS with the sort on, scrolled to the middle.

A3. Hide source with the sort (748; T3 of Szept 768, passed by the owner). On the owner's
phone, ask which source to use (a small one). Card menu → Hide source.
Sort by Source, All: the source is not in the list; its category chip: it
is. Then turn "Show in All" back on (editor) and check it's back in All.
Sort back to Date / Newest first.

A4. Search follows the chip (764). Pick a word from a Misc article's title
(e.g. "arch" if Archaeology Magazine has one). With the Tech chip selected,
search it. Expect: the Misc article is not listed; if nothing matches, the
message has a "Search all categories" button; tap it: the chip row goes to
All and the Misc article is listed. Then on All, with a source kept out of
All (A3's, switched off again for this step, then back), search a word from
its title: it is found. Clear the search.

A4b. Chip switch during a search (768). Search "arch" (or A4's word).
Screen record; tap Misc, News, Tech, Cyber, All in turn, 3 s each, twice.
Expect: never "Nothing matches" under a chip that then shows results; under
a chip with no results, the message appears with the chip row still above
it, and tapping another chip works. Note the longest wait before a chip's
results appear (the search covers every article of that chip, so a delay
is expected; over 2 s is worth an item).

A5. Chip switch without and with a sync (759, 760). On All, at the top.
Screen record; tap a chip, wait 3 s, tap All, wait 3 s; five times. Then
pull to refresh and repeat during the sync. Expect: never "Nothing
matches" and never "first fetch", only a moment of empty feed below the
chips at most. Note the longest gap in each half.

A6. Launcher panel (759). **If the panel is set up on this phone.** Open the
panel, tap a chip and All a few times. Expect: no empty-state message
flash. Search there under a chip: as A4.

## Block B – carried over
From ADB_PLAN_7af124b, the steps marked test phone only that the Pixel
skipped (A2 OPML, A5 backup, A7 CBS Sports, A8 muted category), on the test
phone only.

## Block C – the usual measurements
Cold and warm start (5 each, median), scrolling P50/P99 during a sync, as
in ADB_PLAN_112631d Block B; memory idle and mid-sync as in
ADB_PLAN_7af124b Block C (same scroll pattern). Compare with 7af124b on the
same phone; flag warm start over 100 ms (Szept 188). Also cold start and
memory with the sort on Source, once each, since that view now holds up to
10 per source on top of the 500.

## Block D – put back
Rotation (`PhoneNormal` gives auto-rotate back), font scale, locale, night
mode, sort and filters as noted.

## Report
results.md in the run folder: each step Pass / Fail / Skipped with the
evidence file. One Szept item per bug (search first), as the runbook says.
