# Device test plan: preview 4b345c7, the 1.0.9 candidate again (ADB run)

For the test rig (docs/ADB_TESTING.md, "Test rigs"; docs/RIG_WATCHER.md). Read
the runbook (helpers and ground rules), then this file. Output to the rig's
`run/<date>-4b345c7` folder, never inside the repo. Each step is one helper
call (`rig <Helper>`) or one adb command: no compound shell lines.

Package: `com.nyancatlabs.whisper.dev`, never the release app beside it
(`com.nyancatlabs.whisper`), which stays as it is. Never `monkey` with random
events. Test phone only (the OnePlus 6, signed in to the test FreshRSS account).
No quiet hours.

**What's new since 939988a**, which passed its whole round: a source you add is
fetched at once (Szept 1142); on the Account page a new server address can be
typed after signing out (1143); plain http behind a proxy (1049, scanned
already); and 1.0.9's version, texts and five library feeds. Only the first two
are tested here, with what they touch. Nothing in the feed itself has changed.

One job, one Szept `rig-run` item, about 40 min. If time runs short, leave out
A5, then A3's second pack.

**A source's id and its articles:** pull the database anew for each check:
`adb root`, then `adb pull /data/data/com.nyancatlabs.whisper.dev/databases/NeoFeed .`
and the same for NeoFeed-wal and NeoFeed-shm beside it. For `sqlite3 NeoFeed`:
`SELECT f.id, f.title, f.url, count(a.uuid) FROM Feeds f LEFT JOIN Article a ON
a.feedId = f.id GROUP BY f.id ORDER BY f.id DESC LIMIT 10;`
**A sync is over** when no row of Sync history says "running": poll, don't wait a
fixed time.

## Before you start
- `rig DozeState` shows a powered line true (else `rig OnCharger`, and say so).
- `rig DeviceCheck`, `rig PhoneQuiet`, `rig NetNormal`, `rig MeteredOff`.
- Note the counts in Diagnostics (articles, saved, pinned, sources).

## Install
`rig FetchApk <build card> 4b345c7` in the run folder, `rig InstallOver` the path
it prints, `rig OpenApp`. About ends in 4b345c7, else stop. Saved, pinned and
sources are unchanged. Let a sync that runs finish first.

## Block A - a source you add (about 25 min)
Don't pull to refresh and don't tap "Sync now" in this block unless a step says
so. For every source added, write down the time of the tap and the time its
articles are in the database. Choose sources that aren't followed yet, with
articles of the last few days, and write down their names: they go again in A6.

A1. By address. Sources, add a source, type a feed's own address, Search, tap the
result, Done. Expect: within a minute a line "source change" in Sync history that
ends well, and the source's articles, without a pull. `rig Shot a1`.

A2. On mobile data. "Sync on Wifi Only" on (note how it was), `rig MeteredOn`
(expect "metered: true"), and A1 again with another source. Expect: the same. Leave
the page with Back at once after the tap on the result, instead of Done: it is
still fetched. Then `rig MeteredOff` and the switch as it was.

A3. From the feed library: open a collection, tick three feeds, add them. Expect:
one line "source change" in Sync history, not three, that takes in the account
(sign-in, subscriptions); all three have articles once it is over. Then a pack
with only one feed ticked. Expect: one short line, and its articles.

A4. Nothing twice. "Sync now" on the Account page. Expect: ok. Then in the
database: no address twice in Feeds, and for the sources of A1 to A3
`SELECT feedId, link, count(*) FROM Article WHERE link IS NOT NULL GROUP BY
feedId, link HAVING count(*) > 1;` gives none of them. The new sources are on the
server too.

A5. A source already followed: search its address. Expect: it says it is added
already, and nothing new in Sync history.

A6. Delete the sources of A1 to A3, "Sync now". Expect: ok; they are gone on the
phone and the server, and the count of sources is as before. Then add A1's source
once more. Expect: fetched at once again. Delete it, "Sync now".

## Block B - the Account page after Sign out (about 10 min)
B1. Open Settings › Your data › Account while signed in, then "Sign out" and stay
on the page. Expect: "Step 1 of 2" with an empty address field. Type the server's
address one letter at a time (`adb shell input text h`, and so on; at least the
first eight, then the rest in one go). Expect: "Step 1 of 2" stays until "Next" is
tapped, and the field holds what was typed. `rig Shot b1`.

B2. "Next", then the username and password (`rig TestUser`, `rig TestApiPass`;
`adb shell input keyevent 61` (Tab) before the password), sign in, let the sync end.
Expect: ok, as many sources as before, none twice.

B3. On step 2 before signing in (or after another Sign out): "Change", clear the
field, type an address again. Expect: the same as B1. End signed in.

## The end
`adb logcat -d -b crash` has nothing from Whisper. `rig PhoneNormal`,
`rig NetNormal`, `rig MeteredOff`; the settings as noted.

## Report
On the job's item and on the build card: PASS / FAIL per step with the evidence
(text read, times, screenshot names), "needs owner" steps listed, and results.md
attached.
