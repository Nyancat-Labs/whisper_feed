# Device test plan: the final 1.0.9 file, seen on a phone (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-final-1.0.9` folder, never inside the repo. Each step is one helper
call (`rig <Helper>`) or one adb command: no compound shell lines.

This run is about the store file itself. Its app code is preview 8cd0f68's, which
passed; only previews have been on a phone so far. The question is: does the file
that is published install over an older one, and does every screen look right?

Package: **`com.nyancatlabs.whisper`**, the release app, for this run only. The
preview beside it (`.dev`) is not touched. The helpers use the preview's name by
default: point them at the release app first, and put that back at the end. Never
`monkey` with random events. Test phone only (the OnePlus 6). Never clear its data
and never uninstall it. It is signed out of its sync account and stays so: never sign
it in.

One job, about 35 min.

## Before you start
- `rig DozeState` shows a powered line true (else `rig OnCharger`, and say so).
- `rig DeviceCheck`, `rig PhoneQuiet`, `rig NetNormal`, `rig MeteredOff`.
- Note the release app's sources, saved articles, layout, theme and language.

## Install
Fetch the APK from this job's own card and compare its SHA-256 with the card's.
Install it over the release app (`adb install -r`). Expect: no error; it opens; About
says 1.0.9; sources, saved articles, layout and theme as noted. If the app has no
sources, add three from the feed library, with pictures.

## Block V - how it looks
A fault is: text cut off or on top of other text, a button half off the screen, an
empty space where something belongs, text hard to read on its background, a picture
stretched, a word left in English in another language. Look at every screenshot
before you call it a pass; name the file with each fault.

V1. Light theme, `rig Shot` each: the feed in every layout the layout menu offers;
an article in the reader, top and middle; Sources; Add source; the feed library;
search with a result; Read later; Settings and each page under it; About.

V2. Dark theme: the feed in two layouts, the reader, Sources, Settings, Add source.

V3. German, then Ukrainian (`rig Lang`): the feed, the reader, Sources, Settings and
its Sync and Account pages. German has the longest words. Then the language as noted.

V4. Font size 1.3 (`rig FontScale`): the same screens as V3, in English. Then 1.0.

V5. Turned to landscape: the feed and the reader; back to portrait. Expect: the same
part of the feed and of the article as before.

V6. An article opened from the feed, back, and the launcher page if it is set up:
no flash of another article, no empty page.

## The end
Layout, theme, language, font size and rotation as noted; sources you added deleted;
the helpers back on the preview's package. `adb logcat -d -b crash` has nothing from
Whisper. `rig PhoneNormal`.

## Report
On the job's item: PASS / FAIL per step, each fault with its screenshot, whether it
is new or was there in preview 8cd0f68 (look at the same screen there), and
results.md attached.
