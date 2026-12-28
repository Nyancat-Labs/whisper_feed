# Device test plan: a tour of Harmonic, beside Whisper (for 1.1.0's design)

One-off job for the rig watcher (docs/RIG_WATCHER.md), about 80 minutes, on the
test phone. Not part of the 1.0.9 round: it runs after job 5 of
docs/ADB_PLAN_831e4e7.md (then f3adc07) and before Block W. Read docs/ADB_TESTING.md first.
Each step is one helper call or one adb command.

What it is for: pictures to compare, not a test. Harmonic for Hacker News is an
open-source reader (com.simon.harmonichackernews, 3.2.13, the APK from its own
GitHub releases). Its repository has pictures of its main pages already; what is
missing are its welcome and the pages inside Settings, so H3 and H6 come first
if time is short. Whisper's pages are drawn on the computer, so Whisper needs
only what a computer can't show.

Rules for the whole job:
- Don't sign in anywhere, send, vote, post or submit anything. Any menu that
  needs an account: take the picture and go back.
- Take a picture, look at it, then name it. Take it again if a page was
  still loading.
- If time runs short, leave out H9, then H8, then Block K.

## Block H - Harmonic

H1. `rig WatchStatus idle-f3adc07`: it must not be running, else stop, change
nothing and say so. Note `adb shell cmd uimode night` and
`adb shell wm density`. `rig PhoneQuiet`, `rig Portrait`,
`adb shell cmd uimode night no`.

H2. If `adb shell pm path com.simon.harmonichackernews` prints a path, the app is
installed already: go to its start below. Else `rig FetchApk CARD Harmonic-3.2.13` with this job's own number for CARD: the
file is in the phone's Download folder, as it is too large for the card. If it
finds none, do Block K only and say so. Then `rig InstallOver` with the path it
prints. Start it with
`adb shell monkey -p com.simon.harmonichackernews -c android.intent.category.LAUNCHER 1`.

H3. The first start: `rig Shot h3-1` and on, one picture for each page of the
welcome, and one for each choice it offers there (card style, colours). Leave
every choice as it comes at the end.

H4. The story list: at the top, scrolled down, with its menu open, with the list
of story types open, a story's long-press menu, search empty and search with
results. `rig Shot h4-1` and on.

H5. A story: its page with comments at the top and scrolled, the row of actions,
a comment's long-press menu, the web page, reader mode if offered.
`rig Shot h5-1` and on.

H6. Settings: the first page from top to bottom, then every page it opens onto,
from top to bottom, and every choice dialog open once. `rig Shot h6-1` and on.
Write down for each picture the path to it, such as "Settings > Appearance >
Theme", and what each choice offers.

H7. Dark: `adb shell cmd uimode night yes`. The list, a story with comments and
the first page of Settings: `rig Shot h7-1` to `h7-3`. Then
`adb shell cmd uimode night no`.

H8. Landscape: `rig Landscape`. The same three: `rig Shot h8-1` to `h8-3`. Then
`rig Portrait`.

H9. As on an unfolded phone: `adb shell wm density 210`, start Harmonic again.
The same three, then with `rig Landscape` as on a tablet: `rig Shot h9-1` to
`h9-6`. Then `rig Portrait` and `adb shell wm density reset`.

## Block K - Whisper, only what a computer can't show

K1. `rig OpenApp`. The feed with real articles, at the top and one screen down,
light: `rig Shot k1-1` and `k1-2`. Change no setting of Whisper's.

K2. `rig LauncherPage`: `rig Shot k2`.

K3. `adb shell cmd uimode night yes`, then the feed and the launcher page:
`rig Shot k3-1` and `k3-2`.

## End
Put the night mode of H1 back, `adb shell wm density reset`, `rig Portrait`,
`rig PhoneNormal`. Harmonic stays installed, for a second look: say so.

## Report
On the job's own item, with every picture attached to it, and results.md with
one line for each picture: its name, the path to it, light or dark, and what
stands out. Say on 1112 that the phone is free for Block W.
Undo: `adb shell pm uninstall com.simon.harmonichackernews`, only when asked.
