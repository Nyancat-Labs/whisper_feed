# Device test plan: preview 50ecf09 (ADB run, 9 December 2026)

For the Claude session on the owner's laptop. `git pull`, then read
docs/ADB_TESTING.md (helpers and ground rules) and this file. Monday's plan,
docs/ADB_PLAN_5b5df7a.md, and its report (C:\whisper-test\run\2026-12-07-5b5df7a\results.md)
are the comparison.

Package: `com.nyancatlabs.whisper.dev`. Output to `C:\whisper-test\run\2026-12-09-50ecf09`,
never inside the repo. Never `monkey` with random events, `pm clear` or uninstall.

**The order matters.** Block 0 finishes the old build (5b5df7a) before
anything is installed: its 24-hour clean-up test needs the build it started on.

## Before you start
- `adb devices` shows the phone. Note font scale, night mode, app locale and
  rotation so Block E can put them back (as on Monday).
- Crash watch in its own window, as on Monday (errors.txt).
- `PhoneQuiet` (runbook Toolbox): Do Not Disturb and Stay awake on, the
  phone's own values noted for the end. The phone must be on its charger.

## Block 0 – finish preview 5b5df7a (Szept 625, T23–T25)
Check first: versionName ends in **5b5df7a**. If it already ends in 50ecf09,
skip Block 0 and say so in the report.

On Monday at about 20:45 Polygon.com was switched off (one saved article,
"Petit Planet", kept), and at 20:50 SlashGear was hidden through Hide source.
T22 at 20:54: Unread (sources on) 12881, storage unread 13117, gap 236.

- T23. Pull to refresh, wait until "Updating…" goes. Expect: Saved still has
  "Petit Planet"; no other Polygon.com or SlashGear article anywhere
  (search both names with `Texts` in the feed and in Saved).
- T24. Export diagnostics (PullDiag). Record the "Unread (sources on)" line,
  the storage line's unread total, and their gap. Expect: gap smaller than 236.
  Also record the Articles line, to compare with T25.
- T25. Sources → switch Polygon.com and SlashGear back on → pull to refresh.
  Expect: their articles return; "Petit Planet" still in Saved once (not twice).
- Post T23–T25 PASS/FAIL with the numbers as a comment on Szept 625.

## Install 50ecf09
`$apk = FindApk 50ecf09` (runbook Toolbox: looks in the run folder, the
laptop's Downloads and the phone's Download folder), then `adb install -r $apk`
(the `-r` keeps the data; it installs over 5b5df7a).
Then OpenApp and check versionName ends in **50ecf09** (else stop).

## Block A – the fixes in this build
Before A2, take a subscriptions backup: Sources → menu → "Export feeds to OPML"
(or note the newest automatic one, whisper-subscriptions.opml), and pull a copy:
it is how sources come back if anything goes wrong.

A1. About → version ends in 50ecf09.

A2. Deleting many sources at once (Szept 678). Ask the owner to name 21 small
sources. Select all 21 (long-press), Delete. Expect: no crash; the
"21 deleted" message with Undo. Tap Undo. Expect: all 21 back, once each
(count the Sources list before and after). Repeat with 5 and Undo.
Crash = FAIL; copy the AndroidRuntime lines from errors.txt.

A3. Saved articles kept when a source is re-added (Szept 679). Owner names one
small source.
1. Save one of its articles; note its title.
2. Delete the source (no Undo).
3. Add it back from the feed library.
Expect: the article is still in Saved, and the source is back in its old
category. Then repeat with a second source, re-adding it by OPML import of a
one-source file built from the backup (Sources → menu → "Import feeds from OPML"). FAIL if Saved loses the article, or
the diagnostics' saved count drops.

A4. Sort by Source (Szept 672). Feed menu → Sort → Source, ascending. List the
source names of the first 15 and last 15 cards. Expect: A–Z ignoring case,
by the name the card shows: The Register under T (not W), io9 between H and
J, gHacks under G. Put the sort back to Date.

A5. Feed during a sync (Szept 671). As Monday's B1: logcat FeedTrace/ReadGate to
feedtrace-sync.txt, pull to refresh, tap each chip one second apart, read the
cards' category labels. Then, still syncing, delete one small source (owner's
OK), re-add it from the library, `Shot` every second for 10 s.
Expect: feed loads per second well below Monday's 4.8 peak (one view model
now, about 3 a second at most); chips match their cards; the feed is never
empty (no ReadGate "0 articles"). Record the numbers either way.

A6. Pictures (Szept 563). After scrolling the feed for a minute, export
diagnostics and copy the "== Images ==" section. Expect: failures that were
"http 301" now say why, for example "http 301 (no Location)". Record each
reason and count, and the total failure rate (Monday: 12 of 289, 4.2%).

A7. Dismissed (Szept 569). On a feed card, menu → Not interested. Then Settings →
Your feed → "Dismissed" (between Blocked words and the weather). Expect: the
card listed there; Bring back returns it to the feed. Check the row's summary
in Italian and Russian too (`Texts`): translated, not cut off.

A8. Feed library (Szept 565). Pick two of the feeds replaced on 6 December (listed
in docs/FEED_LIBRARY.md), add them from the library, pull to refresh. Expect:
articles from both within the sync, no "stopped working" mark. Then ask the
owner before deleting the two again.

## Block B – measurements, compared with Monday
Same method as ADB_PLAN_5b5df7a.md B1–B5. Put Monday's numbers beside
tonight's in one table:

| | 5b5df7a (Mon 7 Dec) | 50ecf09 |
|---|---|---|
| Table changes/s during sync, peak | 54 | |
| Feed loads/s during sync, peak | 4.8 | |
| Back from an article: list rebuilt? | yes, every time | (Szept 623 not fixed yet: expect yes) |
| Cold start, median TotalTime | 139 ms | |
| Warm start | 76 ms | |
| PSS idle / during sync | 338 / 296 MB | |
| Java heap idle | 146 MB | |
| Janky frames, scrolling | 0.10% | |
| P99 frame time | 9 ms | |

The view model fix should lower feed loads and probably memory; anything
that got worse by more than 20% is worth a line in the report.

## Block D – the interface sweep (Szept 681), on 50ecf09
As in ADB_PLAN_5b5df7a.md Block D (D1 languages, D2 dark, D3 font 1.3,
D4 landscape). Since Monday a unit test renders the main screen parts in all
ten languages on every build, so tonight concentrate on whole pages it can't
reach: the Sources page, the feed library, Your reading, the article menu,
the launcher page, and Statistics. Keep the screenshots tidy (feed at the
top, no half-open dialogs): they go to Weblate reviewers.
Known, don't report again: Italian "notizie" is not on the main screen (the
checklist was wrong). Check instead: in Italian, the Statistics footnote now
says "vengono eliminati dopo una settimana" (Monday's "riordinati" was a
mistranslation, fixed in this build).

## Block E – finish
- Restore language, text size, night mode, rotation, sort order; check every
  source against the backup and that none is left deleted.
- Report, one document, `results.md` in the run folder:
  Block 0 (also posted on Szept 625), Block A PASS/FAIL with evidence, the Block B
  table, Block D FAILs with screenshot names and a count of screens checked,
  errors seen, anything skipped and why.
- Post it on the Szept build-test item for 50ecf09 (Szept 689) if the connector works,
  else the owner sends results.md to the cloud session.
- `PhoneNormal` (Do Not Disturb and Stay awake back as they were), then
  remind the owner to switch Wireless debugging off.
