# Device test plan: preview b89373d, the 1.0.9 candidate (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-b89373d` folder, never inside the repo. Each step is one helper
call (`rig <Helper>`) or one adb command: no compound shell lines.

Package: `com.nyancatlabs.whisper.dev`, never the release app beside it
(`com.nyancatlabs.whisper`), which stays as it is. Never `monkey` with random
events. Test phone only (the OnePlus 6). No quiet hours.

**What's new since 4b345c7**, which passed its whole round: one rule in how the
reader takes an article off its page (Szept 1147). When most of the text taken is
cards that link to the site's other articles, the page is read again without them.
(bd8eebc, in between, kept the feed's text instead, and an article whose feed has
no summary was a picture and nothing else.) Nothing else has changed, so only the reader is tested.

One job, one Szept `rig-run` item, about 20 min.

## Before you start
- `rig DozeState` shows a powered line true (else `rig OnCharger`, and say so).
- `rig DeviceCheck`, `rig PhoneQuiet`, `rig NetNormal`, `rig MeteredOff`.
- Note the counts in Diagnostics (articles, saved, pinned, sources).

## Install
`rig FetchApk <build card> b89373d` in the run folder, `rig InstallOver` the path
it prints, `rig OpenApp`. About ends in b89373d, else stop. Saved, pinned and
sources are unchanged. Let a sync that runs finish first.

## Block A - the reader (about 15 min)
A1. The fault. Add the source `https://www.independent.ie/rss` (its articles are
new to this phone; an article downloaded by an older build keeps its old text).
Open in the reader the newest five whose page has the subscriber's harp badge
beside the headline (tell from the page in the browser, or by its short text).
Expect: the picture, and the free paragraph the browser shows too; never a page
without text, never a list of podcasts or of other articles, and no text underlined
from end to end. At least one must be an article whose card in the feed has no
summary under its headline. `rig Shot a1-1` to `a1-5`. Then one without the badge. Expect:
the whole article.

A2. Whole articles still come. From ten other sources, of different sites, open the
newest article each. Expect: the whole article, as in the browser, not only its
summary. Name every one that shows only a summary, and whether its page in the
browser has more for a reader without an account. Include Hacker News links and one
article that is mainly a list of links, if there is one.

A3. Delete the source of A1, "Sync now". Expect: ok, and the count of sources is
as before.

## The end
`adb logcat -d -b crash` has nothing from Whisper. `rig PhoneNormal`.

## Report
On the job's item and on the build card: PASS / FAIL per step with the evidence
(text read, screenshot names), "needs owner" steps listed, and results.md attached.
