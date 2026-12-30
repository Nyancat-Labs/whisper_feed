# Device test plan: preview 02a3a8f, the 1.0.9 candidate (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-02a3a8f` folder, never inside the repo. Each step is one helper
call (`rig <Helper>`) or one adb command: no compound shell lines.

Package: `com.nyancatlabs.whisper.dev`, never the release app beside it
(`com.nyancatlabs.whisper`), which stays as it is. Never `monkey` with random
events. Test phone only (the OnePlus 6). No quiet hours.

**What's new since 4b345c7**, which passed its whole round, is in how the reader
takes an article off its page:
- text that stands in the page's cards for other articles (podcasts) is not the
  article, with its link or without; the page is read again without the cards
  (Szept 1147, 1152);
- when a feed sends a picture and no summary, the text of a page that calls itself
  an article is taken, picture or not; a comic's page stays out (Szept 1153);
- the text taken from a page is compared with the page's own title and description
  and the feed's summary; when it is about something else, the part the page marks
  as its article is taken, or the feed's own text stays (Szept 1154, any site);
- new since 47d03c4, whose run passed but for this: an article that its page carries
  twice is stored once (Szept 1158), and a page Whisper turned down leaves a line in
  the log ("Keeping the feed's text: ..."), as a site's refusal already did (1156).
bd8eebc and 47d03c4, in between, had only a part of this. Nothing else has changed, so only
the reader is tested.

One job, one Szept `rig-run` item, about 15 min.

## Before you start
- `rig DozeState` shows a powered line true (else `rig OnCharger`, and say so).
- `rig DeviceCheck`, `rig PhoneQuiet`, `rig NetNormal`, `rig MeteredOff`.
- Note the counts in Diagnostics (articles, saved, pinned, sources).

## Install
`rig FetchApk <build card> 02a3a8f` in the run folder, `rig InstallOver` the path
it prints, `rig OpenApp`. About ends in 02a3a8f, else stop. Saved, pinned and
sources are unchanged. Let a sync that runs finish first.

## Block A - the reader (about 12 min)
Short, as 47d03c4 passed the rest. Use articles without a stored full text.

A1. Add Finance Magnates and open its newest three articles. Expect: each article
once, from its first paragraph to its last, compared with the browser. Globes
(https://en.globes.co.il), the newest one: the article, not the menu. Delete both.

A2. The Irish Independent: two free and two for subscribers, as in the last run.
Expect: as in the last run.

A3. The newest article of eight other sources, of different sites, long ones among
them. Expect: whole, and nothing missing from the middle that the browser has.
Quartz may show a part only: known, Szept 1157, no need to report it again.

A4. The log has a "Keeping the feed's text" line for a page that was turned down, if
one was. Copy its text into the report: counts only, no address may be in it.

## The end
`adb logcat -d -b crash` has nothing from Whisper. `rig PhoneNormal`.

## Report
On the job's item and on the build card: PASS / FAIL per step with the evidence
(text read, screenshot names), "needs owner" steps listed, and results.md attached.
