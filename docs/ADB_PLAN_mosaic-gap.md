# Device test plan: empty space in Mosaic with Drudge Report (GitHub #42, Szept 1081)

One-off check for the rig watcher (docs/RIG_WATCHER.md), about 25 minutes, on
the test phone with the build it has (71a05cc). Not part of the 1.0.9 round.
It runs after job 7 of docs/ADB_PLAN_71a05cc.md and before Block W. Read
docs/ADB_TESTING.md first. Each step is one helper call or one adb command.

What we know: drawn on the computer with the real feed, Mosaic leaves an empty
space above some of the wide articles that go across both columns, up to about
140 dp, most often when Drudge Report is mixed with sources that have pictures.
A tile without a picture has no hole inside it. Wanted: the same on a phone.

## Block G - the gaps

G1. `rig WatchStatus idle2-71a05cc`: it must not be running, else stop, change
nothing and say so. `rig DeviceCheck`: the version ends in 71a05cc.
`rig PhoneQuiet`, `rig Portrait`, `rig OpenApp`. Note "Feed layout" (Settings ›
Appearance) and "Articles you have read" and the sorting (Settings › Reading).

G2. Add source page: `https://feeds.feedburner.com/DrudgeReportFeed`, press
"Search", add what it finds. If it is there already, say so and leave it in
place at the end. "Feed layout" on Mosaic, read articles kept, sorted by date.
"Sync now", and wait until Sync history shows it as over. Note how many
articles Drudge Report has.

G3. The feed with all sources, from the top. `rig Shot g3-1`, scroll about one
screen, `rig Shot g3-2`, and so on for 12 screens. Look at each picture. For
each wide article that goes across both columns, measure the empty space
straight above it in the shorter column, in dp (pixels x 160 / density).
Report how many wide articles there were, the space above each, and the three
pictures with the largest.

G4. Tap Drudge Report's name on a card, so that only its articles show. Six
screens as in G3, `g4-1` to `g4-6`. Expect: small spaces only, as few of its
articles have a picture. Say whether any tile has empty space inside it, or a
grey area where a picture should be. Leave the source's list with Back.

G5. Put back the layout, the read setting and the sorting from G1. Remove
Drudge Report, if G2 added it, then "Sync now". Expect: as many sources as
before G2. `rig PhoneNormal`.

## Report
On the job's own item and on Szept 1081: the numbers of G3 and G4, with the
three pictures attached if you can, else their names in the run folder. Say on
1085 that the phone is free for Block W.
Undo: G5.
