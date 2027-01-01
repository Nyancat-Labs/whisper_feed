# Device test plan: preview 863d160 (ADB run)

For the test rig (docs/ADB_TESTING.md). Read the runbook first, then this file. Output to
the rig's `run/<date>-863d160` folder, never inside the repo. Test phone only.

It replaces a4fbda7. Changed since: only the search boxes and their keyboard. Install over
a4fbda7, no wipe, nothing uninstalled. About 15 min, run by hand, signed out. Whether the
keyboard is up: `adb shell dumpsys input_method | grep mInputShown`, and a shot.

R1. Hash as on the card, installed over the last one. Expect: About ends in 863d160, the
sources and saved articles all there, no crash.

R2. The magnifier on the feed. Expect: the box with the keyboard up at once. Type a word
letter by letter, with the results changing below. Expect: every letter in its place, the
keyboard stays up while results arrive.

R3. Drag the results a little. Expect: the keyboard goes and the word stays. Scroll on, up
and down: it stays away. Tap the box: it is back, the cursor where tapped.

R4. Keyboard away, then `rig FoldOpen`, `rig FoldClosed`, and a turn both ways. Expect: the
keyboard stays away each time. Tap the box and type a letter: it goes where the cursor is.

R5. Keyboard up, mid-word, then the same folds and turns. Expect: the keyboard is still up or
comes back by itself, and a letter typed next goes at the end of the word.

R6. Open an article from the results, go back. Expect: no keyboard. The cursor, if shown, is
behind the word. Then `rig KillInBack` and open Whisper again: the word and its results are
there; note whether the keyboard comes up.

R7. The launcher page, if the phone's launcher shows it: R2, R3 and a word typed with
`adb shell input text`. Expect: the same, letters in order.

R8. Data sources: tap its search box, type, drag the list. Expect: the keyboard goes, the
text stays; a tap brings it back. Coming back from a source: no keyboard.

R9. The search box's X empties it and the arrow closes the search; the feed is as before.

The end: `rig FoldReset`, settings as noted at the start, `adb logcat -d -b crash` empty of
Whisper, `rig PhoneNormal`. Report on the card: PASS / FAIL / not tested per step, with shots
of each fault.
