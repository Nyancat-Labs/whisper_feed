# Device test plan: from the real 1.0.8 to the final 1.0.9 (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-update-108` folder, never inside the repo. Each step is one helper
call (`rig <Helper>`) or one adb command: no compound shell lines.

Everyone who has Whisper 1.0.8 gets 1.0.9 as an update, and its database goes from
34 to 35 on the way. Tests cover that, and previews have done it; the published
files have not.

Package: **`com.nyancatlabs.whisper`**, the release app, for this run only. The
preview beside it (`.dev`) is not touched. The release app here holds test data
only and is uninstalled once in this run, which the runbook allows on this phone.
It stays signed out: never sign it in. Test phone only (the OnePlus 6). Never
`monkey` with random events.

One job, about 20 min.

## Before you start
- `rig DozeState` shows a powered line true (else `rig OnCharger`, and say so).
- `rig DeviceCheck`, `rig PhoneQuiet`, `rig NetNormal`, `rig MeteredOff`.
- In the run folder: `rig FetchApk <this job's item> 1.0.8`, then the same with
  1.0.9. Compare both SHA-256 with the item's; stop if one differs.

## Block U - the update
U1. `adb uninstall com.nyancatlabs.whisper`, then `rig InstallOver` the 1.0.8 file.
Go through the welcome, add six sources from the feed library, with pictures, and
one by its address. Let it sync. Then change what an update must keep: save three
articles and open one of them, read four more, mute one source, give More or Less
to two articles, choose another layout, the dark theme and another sync interval.
Expect: About says 1.0.8. `rig Shot` the feed, Sources, Read later and Settings.

U2. `rig InstallOver` the 1.0.9 file: over it, nothing uninstalled. Open it.
Expect: no crash, no welcome; the card "New in Whisper 1.0.9" at the top of the
feed; About says 1.0.9. Everything from U1 as it was: seven sources, the muted one
still muted, three saved, the read ones read, layout, theme, interval. The same
four pictures again, compared with those of U1.

U3. Pull to refresh. Expect: it ends without an error and new or the same articles
show. Open two articles and one of the saved ones. Expect: whole, with pictures.

U4. Close Whisper from Recents, open it again. Expect: the feed, at once; the counts
as in U2.

## The end
`adb logcat -d -b crash` has nothing from Whisper. The release app stays on 1.0.9,
signed out. `rig PhoneNormal`.

## Report
On the job's item: PASS / FAIL per step with the evidence, anything that was lost or
changed by the update first, and results.md attached.
