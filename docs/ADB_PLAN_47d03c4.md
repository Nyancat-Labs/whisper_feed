# Device test plan: preview 47d03c4, the 1.0.9 candidate (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-47d03c4` folder, never inside the repo. Each step is one helper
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
- a refusal by the site is in the log (an error line); a page Whisper itself turned
  down leaves no line in this build, as R8 strips Log.i.
bd8eebc, in between, had only a part of this. Nothing else has changed, so only
the reader is tested.

One job, one Szept `rig-run` item, about 25 min.

## Before you start
- `rig DozeState` shows a powered line true (else `rig OnCharger`, and say so).
- `rig DeviceCheck`, `rig PhoneQuiet`, `rig NetNormal`, `rig MeteredOff`.
- Note the counts in Diagnostics (articles, saved, pinned, sources).

## Install
`rig FetchApk <build card> 47d03c4` in the run folder, `rig InstallOver` the path
it prints, `rig OpenApp`. About ends in 47d03c4, else stop. Saved, pinned and
sources are unchanged. Let a sync that runs finish first.

## Block A - the reader (about 20 min)
A1. The Irish Independent is a source on this phone already; if not, add
`https://www.independent.ie/rss`. An article with a stored full text keeps it, so
use only articles without one, or that arrived after installing: "Sync now", then
five that are free and five for subscribers (`<premium>true</premium>` in the
feed). At least three of each must have no summary under their headline.
Expect: free, the whole article; for subscribers, the free paragraph the browser
shows too. Never a page without text, never a podcast's text, with links or
without. For any page without text, note the FeederFullText line in the log: a
refusal by the site (403) is not a fault of this build. `rig Shot` each.

A2. Whole articles still come. Add Globes (https://en.globes.co.il, from the feed
library) and Finance Magnates: the newest article of each must be the article, not
a menu or a list of interviews. Then delete both. From ten other sources, of different sites, open the
newest article each. Expect: the whole article, as in the browser, not only its
summary. Name every one that shows only a summary, and whether its page in the
browser has more for a reader without an account. Include Hacker News links and one
article that is mainly a list of links, if there is one.

A3. Comics keep their picture: if the feed library has xkcd, add it, open its newest
two entries. Expect: the comic, not the site's footer. Then delete the source.
Expect: the count of sources is as before.

## The end
`adb logcat -d -b crash` has nothing from Whisper. `rig PhoneNormal`.

## Report
On the job's item and on the build card: PASS / FAIL per step with the evidence
(text read, screenshot names), "needs owner" steps listed, and results.md attached.
