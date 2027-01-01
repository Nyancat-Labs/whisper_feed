# Device test plan: preview e2f13a5 (ADB run)

For the test rig (docs/ADB_TESTING.md). Read the runbook first, then this file. Output to
the rig's `run/<date>-e2f13a5` folder, never inside the repo. Test phone only.

It replaces 463f249. Changed since: what the last round found (docs/ADB_PLAN_last-round-109.md).
Install over 463f249, no wipe, nothing uninstalled. About 25 min, run by hand, signed out.

R1. Hash as on the card, installed over the last one. Expect: About ends in e2f13a5, the
sources and saved articles all there, no crash.

R2. Search with a word and results, `rig KillInBack`, open Whisper from the recent apps.
Expect: the word and its results. The same with a word in the search for a source (Data
sources). Before it, wait until no sync runs: with many sources one can last over 3 min.

R3. `rig FoldOpen`, the filter sheet: choose "Oldest first", switch one source off and
"Show read articles" over. `rig FoldClosed`, `rig FoldOpen`. Expect: all three still as
chosen, not yet applied. Leave without Apply: the feed is as before.

R4. A picture at the top of an article and one in its text, opened full screen;
`rig FoldClosed` and `rig FoldOpen` with each. Expect: the picture stays open. Close it:
the article, where it was. Open link, if there, still works.

R5. Blocked words: type a word without adding it, fold. Settings, Categories: rename one,
type, fold. Expect: what was typed is still there. Cancel both.

R6. Add BBC Arabic (`https://feeds.bbci.co.uk/arabic/rss.xml`), delete it again at the end.
BBC Urdu is in the library: if it is on the phone already, leave it there. Arabic cards in all
five layouts, and two articles top to end, one that opens with "Published" or "Author".
Expect: headlines and summaries start at the right edge, also one of a single short line;
full stops and closing quotation marks at the left end; no letter cut off. An English
paragraph stays at the left. Accepted: an Arabic paragraph whose first word is English goes
from left to right.

R7. Ten English cards in each layout and two English articles. Expect: as before, nothing
moved.

R8. `rig LabelCheck` on Data sources, a library topic, the reader's top and the feed in
List with pictures. Expect: no NO LABEL for the switches, the tick boxes, the top picture or
the source's icon. Tapping a source's icon and its name on a card still opens that source.
Known: Save on a card and the source's name in List with pictures are small.

The end: `rig FoldReset`, settings as noted at the start, `adb logcat -d -b crash` empty of
Whisper, `rig PhoneNormal`. Report on the card: PASS / FAIL / not tested per step, with shots
of each fault.
