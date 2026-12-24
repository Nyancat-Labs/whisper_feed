# Device test plan: the 1.0.9 release candidate (draft, ADB run)

**Draft, 24 December 2026.** Written before the build exists. When it is
built: rename this file to ADB_PLAN_<hash>.md, put the hash and the card's
number in place of `<hash>` and `<card>`, and add anything 4a284ce's round or
the owner's report shows.

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-<hash>` folder, never inside the repo. Each step is one helper
call (`rig <Helper>`) or one adb command: no compound shell lines.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
Test phone only (the OnePlus 6, signed in to the test FreshRSS account).
No quiet hours. Build card: Szept `<card>`.

**What's new since 4a284ce:**
- Add a feed by address: the search always ends (GitHub #40, Szept 981).
- Search asks the database (786); long runs of one source at the feed's end
  are spread (851).
- The launcher's "close the page" is obeyed (972); a panel article closes to
  the feed (957); the panel's header clears the status bar (974).
- Full text tries again when no site answers (956).
- Account page follows background syncs (973); saving server articles in
  fewer writes, with the clean-up's share in the history (978).

Jobs, in this order, one Szept `rig-run` item each:
1. Install, Blocks A, F and S (about 75 min).
2. Block P (about 25 min; needs Lawnchair, Szept 976).
3. Block N, arm the idle night on battery (8 h).
4. Block M, read it, after the watch has ended.

## Before you start
- 4a284ce's night (Szept 971) has been read. `rig DozeState` shows a powered
  line true (else `rig DozeOff`, and say so).
- `rig DeviceCheck`. `rig PhoneQuiet`. On the charger (USB).

## Install
Before: note the counts in Diagnostics (articles, saved, pinned, sources).
`rig FetchApk <card> <hash>` in the run folder, then `rig InstallOver` the
path it prints. `rig OpenApp`. About ends in `<hash>`, else stop. Counts
unchanged (articles may differ by a sync's worth).

## Block A - add a feed, Account page (about 20 min)
On the Add source screen, type the address, then the "Find ... to add" row.
A1. A feed: `https://hnrss.org/frontpage` (or any feed not yet added). Expect:
the feed within a few seconds, and no spinner after it. Don't add it.
A2. A site without a feed: `https://example.com`. Expect: the spinner ends
within 90 s with a "no feed" message. Write down the seconds.
A3. The same address again, and while it spins turn the phone: `adb shell
settings put system accelerometer_rotation 0`, then `adb shell settings put
system user_rotation 1`. Expect: it goes on searching and still ends in a
message, as in A2. Then `adb shell settings put system user_rotation 0`.
A4. As A3, but Android closes the screen: `adb shell settings put global
always_finish_activities 1`, start the search, `rig Home`, then Whisper from
Recents. Expect: as A3. Then `adb shell settings put global
always_finish_activities 0`, also when the step fails.
A5. Account page: note "Last synced", go Home, wait for the next scheduled
sync (or leave this for Block M's morning), open the page again. Expect: the
new sync's time, and today's counts moved.
A6. Cards on All, `rig ScrollFor 5`: no crash.

## Block F - search and the end of the feed (about 20 min)
F1. As on 8a724bd (Szept 786): "arch" in the search box, tap All, then News,
then Misc, screenshots on the phone about 0.5 s apart. Seconds from tap to
first results, each three times. Before: All 4.0-4.5 s, News 6.5-7.0 s, Misc
2.5-3.3 s. Expect: clearly less. Give FeedTrace's row counts as well.
F2. Search on All for a word in many headlines ("the"), then add letters one
at a time. Expect: never "Nothing matches" while results are still coming,
and results for the whole word at the end.
F3. A word with no match ("qzxjv"). Expect: "Nothing matches", once.
F4. Clear the search. Expect: the normal feed again, no gap or crash.
F5. Straight after a full-text run ends (Sync history), F1's search on News
once. Expect: no stall (Szept 941: 12-32 s, seen once).
F6. Scroll All to its very end. Expect: no block of more than about three
cards of one source while other sources' cards are beside it. `rig Shot f6`.

## Block S - the server read (about 20 min)
S1. `rig PullRefresh` as the first read after the install; copy the brackets
in full, with the split of "saving" (looking up, database, files, deleting). Compare with 4a284ce's S1: saving 80 s for 394 items, 151 new. Give
seconds of saving per 100 new articles.
S2. Again after 60 min or more. The same figures. On 4a284ce saving took 24 to
203 ms an item; expect it well under 20 ms, and steady (Szept 978).
S3. A slow connection (966), only if Szept 977 has given the rig a way that
works: as S3 and S4 in ADB_PLAN_4a284ce.md. Else "not tested".
S4. Joining Wi-Fi (956): `adb shell svc wifi disable`, 60 s, `adb shell svc
wifi enable`, then watch Sync history for 10 minutes. Expect: a full-text run
that says "no site answering" is followed by another within a few minutes.
If none says it, write "didn't happen": not a fail.

## Block P - the launcher page (about 25 min)
Needs Lawnchair as home app with this preview as its feed (Szept 976).
`rig LauncherPage`, `rig Shot p1`. If it isn't Whisper's page: "needs owner",
and stop the block. Don't install a launcher.
P1. `rig PanelWindows`. Expect 1.
P2. Ten times: `rig OpenApp`, `rig Home`, `rig LauncherPage`, `rig Home`. Then
`rig PanelWindows`. Expect 1.
P3. `adb shell am force-stop <the launcher's package>`, `rig Home`, `rig
LauncherPage`, `rig PanelWindows`; three times. Expect 1 each time.
P4. Closing (972): on the page, press Home. Expect: the home screen, the page
shut, and it opens again with a swipe. Five times, no page stuck half open.
Then the same with Back, and with the screen off and on again.
P5. `adb logcat -d`, lines with `UNKNOWN_TRANSACTION`. Expect: none with
code 6.
P6. Settings left open (957): `rig OpenApp`, open Settings, `rig Home`, `rig
LauncherPage`, open an article in a browser tab, go back out of it to
Whisper. Expect: the feed, not Settings. Again with "open articles in
Whisper": also the feed.
P7. The header (974): the logo sits below the clock. This phone has a notch,
so a pass here doesn't prove the fix; the owner checks a phone without one.
P8. `rig PullDiag`: every log line with `LauncherPanel` into results.md.

## Block N - the idle night on battery (arm; 8 hours, any time of day)
As in ADB_PLAN_4a284ce.md, with the watch named `idle-<hash>`.

## Block M - read the idle night (after it has ended)
As M1-M5 in ADB_PLAN_4a284ce.md, with `idle-<hash>`, and:
- Read Sync history from sync_log.xml over adb root: PullDiag only pulls an
  export that exists, it doesn't make one.
- M6. Before anything else syncs, the Account page: "Last synced" is the
  night's last sync, and today's counts are not 0 if it moved any (973).
`rig PhoneNormal`.

## Report
On each job's item and on the build card: PASS / FAIL per step with the
evidence (text read, screenshot names), "needs owner" steps listed, and
results.md attached.
