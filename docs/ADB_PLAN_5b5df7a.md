# Device test plan: preview 5b5df7a (ADB run, 7 December 2026)

For the Claude session on the owner's laptop. Read docs/ADB_TESTING.md first:
it has the helper functions (Texts, Shot, TapText, Lang, FontScale, OpenApp,
LauncherPage, PullDiag) and the ground rules. This file is the order of work.

Package: `com.nyancatlabs.whisper.dev`. All output goes to `C:\whisper-test\run`
(screenshots, ui.xml, logs, diagnostics), never inside the repo. Don't commit.

Work through the blocks in order, highest value first; stop wherever the owner
wants to stop and report what was done. Every block ends with the app back in
the phone's language, text size 1.0, light/dark as it was, portrait.

## Before you start
- `adb devices` shows the phone; versionName ends in 5b5df7a (else stop).
- Phone: Do Not Disturb on, charging, Developer options → Stay awake on.
- Note the current state so you can restore it:
  `adb shell settings get system font_scale`, `adb shell cmd uimode night`,
  `adb shell cmd locale get-app-locales com.nyancatlabs.whisper.dev`.
- Start a crash watch for the whole session, in its own window:
  `adb logcat -c; adb logcat *:E | Select-String "whisper|AndroidRuntime|ANR" > C:\whisper-test\run\errors.txt`
- Never run `adb shell monkey` with random events, `pm clear`, or uninstall:
  this is the owner's real data.

## Block A – the rest of checklist B (Szept 625)
The steps, with the exact words to expect, are in the brief the owner pasted
and on Szept 625: T2–T11, T13, T14 (languages and larger text), then T17
re-check, T18–T22 (sources). Ask before every delete, naming the source.
Leave T20/T21's sources switched off for tomorrow's T23–T24.

## Block B – measurements before the fixes (Szept 671, Szept 623, Szept 188)
These are baselines: no PASS/FAIL, just numbers, so the next preview can be
compared against them. Record each in a table in the report.

B1. Feed reloads during a sync (Szept 671).
```powershell
adb logcat -c
Start-Job { adb logcat -s FeedTrace ReadGate > C:\whisper-test\run\feedtrace-sync.txt }
```
Pull to refresh. While "Updating…" shows, tap each category chip in turn,
`Shot b1-chip-<name>` one second after each tap, and read with `Texts` which
category labels the cards carry. Then, still syncing, delete one small source
(owner's OK), re-add it from the feed library, return to the feed and `Shot`
every second for 10 s. Stop the job when "Updating…" goes.
Record: the FeedTrace "changes" and "loads" per second, the worst case; each
chip tap's mismatches; whether the feed was ever empty (ReadGate "0 articles").

B2. Coming back from an article (Szept 623).
With logcat on FeedTrace/ReadGate again, open an article from the feed, wait
5 s, press Back (`adb shell input keyevent KEYCODE_BACK`), and `Shot` at once,
then after 0.5 s, 1 s, 2 s. Five times, not syncing. Record how long until
cards show, and whether the list was rebuilt (FeedTrace loads right after Back).

B3. Start-up time (Szept 188).
```powershell
adb shell am force-stop com.nyancatlabs.whisper.dev
adb shell am start -W -n com.nyancatlabs.whisper.dev/com.saulhdev.feeder.MainActivity
```
Five times; record TotalTime each, and the median. If the activity name is
refused, find it with `adb shell cmd package resolve-activity --brief com.nyancatlabs.whisper.dev`.

B4. Memory (Szept 188). With the feed open and idle for 30 s:
`adb shell dumpsys meminfo com.nyancatlabs.whisper.dev` → record TOTAL PSS,
Java Heap, Native Heap, Graphics. Repeat once during a sync.

B5. Smoothness of scrolling (Szept 188).
```powershell
adb shell dumpsys gfxinfo com.nyancatlabs.whisper.dev reset
1..20 | % { adb shell input swipe 540 1800 540 600 250; Start-Sleep -Milliseconds 400 }
adb shell dumpsys gfxinfo com.nyancatlabs.whisper.dev
```
Record total frames, janky frames (%), and the 50th/90th/99th percentiles.
Do it twice: not syncing, and during a sync.

## Block C – reproduce known bugs (evidence for the fixes)
C1. Sort by Source (Szept 672). Feed menu → Sort → Source, ascending. `Texts` and
list the source names of the first 15 cards and the last 15 (scroll to the end).
Expected bug: "www.theregister.com …" filed under W, and lowercase names (for
example gHacks) after Z. Then set the sort back to Date.

C2. Pictures that fail (Szept 563). Export diagnostics, copy the "== Images =="
section into the report.

## Block D – wider interface sweep (one pass, screenshots kept for Weblate)
For each language: en, pl, fr, es, pt-PT, pt-BR, de, it, uk, ru (and any other
the app offers under Android Settings → Apps → Whisper → Language), visit and
`Shot <lang>-<screen>`: the feed, Settings, Reading, Appearance, Sources, the
feed library, Your reading, the article menu, the launcher page. Read each with
`Texts`. FAIL on: English left on a translated screen (names like Whisper and
source names are fine), any label ending in "…", text overlapping.
These screenshots also go to Weblate reviewers later (Szept 612), so keep
them tidy: feed scrolled to the top, no dialogs half-open.

D2. Dark mode: `adb shell cmd uimode night yes`, then en only: the same
screens. FAIL on unreadable text (dark on dark) or a white flash panel.
Restore the night mode noted at the start.

D3. Largest text: FontScale 1.3, en and de only: the feed, Settings, Reading,
the glance row, the launcher page. FAIL on clipped or overlapping text.
Restore FontScale to the value noted at the start.

D4. Landscape: `adb shell settings put system accelerometer_rotation 0;
adb shell settings put system user_rotation 1`, en: the feed, an article,
Settings. FAIL on anything cut off or unreachable. Restore with user_rotation 0
and accelerometer_rotation back to what it was.

## Block E – finish
- Restore language, text size, night mode, rotation; re-add any deleted
  source except T20/T21's (left off on purpose).
- Stop the crash watch; put any lines from errors.txt that mention Whisper
  (FATAL, ANR, AndroidRuntime) in the report.
- Report, one document:
  - Block A: PASS/FAIL per step with the text read as evidence.
  - Block B: the numbers table.
  - Block C: the lists and the Images section.
  - Block D: FAILs only, each with its screenshot name; a count of screens checked.
  - Errors seen; anything skipped and why; what is left for the owner
    (T12 notifications, T23–T26 tomorrow).
- Post it on Szept 625 if the Szept connector works, else save it as
  C:\whisper-test\run\results.md for the owner to send to the cloud session.
- Remind the owner: Do Not Disturb and Stay awake back off; Wireless debugging off.
