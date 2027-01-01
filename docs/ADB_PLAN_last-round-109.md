# Device test plan: the last round before 1.0.9 (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read the
runbook (helpers and ground rules) first, then this file. Output to the rig's
`run/<date>-last-round` folder, never inside the repo.

Package: `com.nyancatlabs.whisper.dev`, the preview named on the job, already on the
phone. Never the release app beside it. Nothing is installed, wiped or uninstalled.
Never `monkey` with random events. Test phone only (the OnePlus 6).

**Why.** The owner asked on 1 January 2027 which tests were missing. These had never been
done on a phone: coming back after Android has closed the app, a folding or split screen,
articles written from right to left, and what a screen reader has to say on each page.

One job, about 70 min. If time runs short, the order below is the order of importance.
A block that can't be done is reported as "not tested", with the reason.

## Before you start
- `rig DozeState` shows a powered line true (else `rig OnCharger`, and say so).
- `rig DeviceCheck`, `rig PhoneQuiet`, `rig NetNormal`, `rig MeteredOff`, `rig Portrait`.
- Note: layout, theme, language, font size, `adb shell wm size`, `adb shell wm density`.
- `adb logcat -b crash -c`.

## Block K - Android closes Whisper in the background
Each step: bring Whisper to the state named, `rig Shot`, `rig KillInBack` (must say
"gone"), then open Whisper from the recent apps (KEYCODE_APP_SWITCH, tap its card) and
`rig Shot` again. "NOT killed" means something still holds the app: say what
`dumpsys activity processes` gives as the reason, and try once more after a minute.

K1. The feed, scrolled about ten cards down. Expect: the same cards, within one card.
K2. An article in the reader, scrolled half-way. Expect: the same article, the same place.
Then Back: the feed, where it was.
K3. Search open with a word and results. Expect: the word and its results.
K4. A category chip chosen. Expect: the chip still chosen and its articles.
K5. Add source, an address typed but not added. Expect: the page and the address.
K6. Edit source, the name changed but not saved. Expect: the changed name, not yet saved.
Leave without saving.
K7. Settings, two pages deep. Expect: the same page; Back goes up one page at a time.

## Block F - a folding phone, imitated
`rig FoldClosed`, `rig FoldOpen`, `rig FoldWide` change the size of the screen while
Whisper is open, as folding does. Shots before and after each change.

F1. FoldClosed, feed scrolled down. FoldOpen. Expect: the same part of the feed, laid out
for the wider screen. FoldClosed again: the same part still.
F2. FoldClosed, an article open, half-way down. FoldOpen. Expect: the same article at the
same place, the feed beside it or the article alone, nothing cut off. Close it again.
F3. FoldOpen, open an article from the feed, then FoldClosed. Expect: that article fills
the screen; Back gives the feed.
F4. FoldOpen: Sources, Edit source (a name changed, not saved), Settings, Add source, the
feed library, the filter sheet, a picture opened full screen. FoldClosed and FoldOpen on
each. Expect: the same page with what was typed or chosen; nothing cut off.
F5. FoldWide: the feed, an article, Settings. Expect: nothing cut off or stretched.
F6. FoldOpen: the launcher page, if the launcher still works at this size. Expect: the
page fills its space. If the launcher itself breaks, say so and leave it.
`rig FoldReset`. Expect: size and density as noted at the start.

## Block S - split screen
Recent apps, Whisper's icon, "Split screen", with the Settings app as the other half. If
this Android has no such entry, report "not tested".

S1. The feed and an article in half a screen. Expect: both usable, no crash, nothing on
top of other text.
S2. Drag the divider to about a third, then two thirds. Expect: the same article, the same
place.
S3. Whisper to the full screen again. Expect: as S2.

## Block R - from right to left
Add two feeds by address, and note them as added by this job:
`https://feeds.bbci.co.uk/urdu/rss.xml` and `https://feeds.bbci.co.uk/arabic/rss.xml`.

R1. Two articles of each in the reader, top to end. Expect: text and headline start at the
right edge, full stops at the left end of a line, pictures and captions in place, lists
with their dot on the right. Letters joined, no empty boxes.
R2. Their cards in two layouts of the feed. Expect: headlines from right to left, source
and age readable, nothing on top of other text.
R3. An article with an English name or number inside an Arabic line. Expect: the number
and the name read the right way round.
Delete the two feeds afterwards, only those this job added: BBC Urdu is in the library as
well, and may be on the phone already.

## Block A - words for a screen reader
No screen reader is needed. `rig LabelCheck` lists what can be tapped but has no words to
read out ("NO LABEL") or is under 48 dp ("SMALL"). Run it on: the feed in two layouts, a
card's menu, the reader at the top and the end, the filter sheet, search, Sources, Edit
source, Add source, the feed library, Read later, every Settings page, About.
For each line, look at a shot and say what it is. A "SMALL" at the edge of the screen or
of a list is only cut off: scroll and look again before you report it.
Listening to the whole app with TalkBack is not part of this job.

## The end
`rig FoldReset` once more, layout, theme, language, font size and rotation as noted, the two
feeds gone. `adb logcat -d -b crash`: nothing from Whisper. `rig PhoneNormal`.

## Report
On the job's item: PASS / FAIL / not tested per step, each fault with its shot and how to
repeat it, and results.md attached. A crash or lost text the user typed is urgent; the rest
is sorted by the app session.
