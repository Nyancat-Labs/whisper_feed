# Device test plan: preview fbd2d02, the fourth 1.0.9 preview (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-fbd2d02` folder, never inside the repo. Each step is one helper
call (`rig <Helper>`) or one adb command: no compound shell lines.

Package: `com.nyancatlabs.whisper.dev`. Never `monkey` with random events.
Test phone only (the OnePlus 6, signed in to the test FreshRSS account).
No quiet hours: jobs run whenever they're due (owner, 18 December 2026).
Build card: Szept 942.

**What's new since 8a724bd** (one app change, a4b03ac): pictures from servers
that take a width in the address (an `imageId` and a `width` parameter, as
The Register's `image.theregister.com/?imageId=N&width=800`) are asked for
at 1200 pixels (1600 on a wider window) on full-width cards, the lead card,
mosaic tiles and the article page's picture; thumbnails keep the feed's
address; a stray `&amp;` in a stored address is read as `&` (Szept 934).
Picture identity in the reader keeps the query for addresses with no path,
so two Register pictures are no longer "the same picture" (Szept 935).
Installs over 8a724bd with the data kept.

**Carried over from 8a724bd** (no code they test changed): Block S S1-S4,
Block T, and the idle run (Blocks N and M). Not repeated. S5 and S6 stay
interactive with the owner (they move to this build).

Baseline: 8a724bd on this phone, rig job 1 (Szept 929): The Register card
"In sometimes-you-just-want-a-toaster… Windows Search" (imageId 1680907) was
blocky as the 4:3 lead (1080×810) and smooth-but-soft as a 16:9 card.

Jobs: one Szept `rig-run` item.
1. Install, Block A (about 40 min).

## Before you start
- No forced Doze left on the phone: `rig DozeState` shows deep not IDLE and a
  powered line true (else `rig DozeOff`, and say so).
- `rig DeviceCheck`. `rig PhoneQuiet`. On the charger (USB).
- The 8a724bd idle run is over: `rig WatchStatus idle-8a724bd` inactive.
  If it is still active, stop: Block M of 8a724bd hasn't read it yet.

## Install fbd2d02
Before: note the counts in Diagnostics (articles, saved, pinned, sources).
Still on 8a724bd: in Cards on the Tech chip, find the newest The Register
card with a picture (`rig ScrollFor 10` as needed) and `rig Shot pic-8a724bd`.
If a Register card is the lead (the tall first card), shoot that too:
`rig Shot lead-8a724bd`.
`rig FetchApk 942 fbd2d02` in the run folder, then `rig InstallOver` the
path it prints. `rig OpenApp`. Version ends in **fbd2d02**, else stop. Counts
unchanged (articles may differ by a sync's worth).

## Block A – the app (about 40 min)
A1. About: the version ends in fbd2d02.

A2. Register pictures sharp (934). The same card as before the install:
`rig Shot pic-fbd2d02`. Scroll it off screen and back (`rig ScrollFor 3`,
then back up), `rig Shot pic-fbd2d02-back`. Expect: smooth edges, no stair
steps, in both; compare with pic-8a724bd. If a Register card is the lead,
`rig Shot lead-fbd2d02`: sharp, not stretched.

A3. The stored address is unchanged (934). Pull the database (as in
8a724bd's S2) and run on the copy
`sqlite3 <copy> "SELECT imageUrl FROM Article WHERE link LIKE '%theregister.com%' ORDER BY pubDate DESC LIMIT 3"`
and write the lines down. Expect: still `width=800`: the app changes the
width when it asks, not what it stores.

A4. Other sources unchanged. In Cards on All, scroll through about 20 cards
(`rig ScrollFor 5` a few times, `rig Shot a4-1`, `rig Shot a4-2`). Expect:
pictures as on 8a724bd, none missing where they showed before.

A5. Reader (935). Open a Register article with a picture (tap its card).
`rig Shot a5-top`, then scroll the article (`rig ScrollFor 3`),
`rig Shot a5-body`. Expect: the lead picture once at the top and sharp; a
picture further down in the article (if it has one) stays in place and is not
dropped or shown again at the top. Back.

A6. Diagnostics, images. Export diagnostics and `rig PullDiag`. Under
Images: failures against 8a724bd's A5 ("4 requested, none failed"); write
down any failure from image.theregister.com with its HTTP code.

A7. Quick health. `rig PullRefresh`; wait until Sync history's newest row
isn't "running" (poll, don't wait a fixed time). Write the line down. No
crash lines (crash buffer). `rig PhoneNormal`.

## Report
On the job's item and on the build card (942): PASS / FAIL per step with the
evidence (text read, screenshot names), "needs owner" steps listed, and
results.md attached. Also on Szept 934 (A2, A3, A6) with the shots.
