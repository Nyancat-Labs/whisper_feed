# Device test plan: a muted category and the 500-row window (Szept 826)

A one-off rig job, not a build round. For the rig (docs/ADB_TESTING.md,
"Test rigs"): `git pull`, read the runbook, then this file. Output to the
rig's `run/<date>-muted-window` folder, never inside the repo.

**Why.** #744 was closed on d702466 (with News muted, the bottom card about
12 h old against about 2 h unmuted). An hour later #790 on 3eae8ef saw the
opposite: All ended at 12:20 with News muted and 12:31 unmuted, while the
500 newest non-News articles reached back to 08:00. In the code the mute is
applied before the window (ArticleListViewModel's FeedScope.admits, tested
in MutedSourcesWindowTest), so either the mute that was set doesn't match
the category exactly, or the bottom card measured wasn't the oldest one:
even sorted by Date, the feed spreads runs from one source and may move a
card up to 6 h out of time order (ArticleListViewModel.spreadSources,
SPREAD_MAX_GAP_MS), so the last card isn't the window's edge. This run
tells the two apart.

**Build.** Whatever preview is on the phone (961098f on Wednesday daytime);
write its versionName down. Don't install another. Package
`com.nyancatlabs.whisper.dev`. Test phone only.

## Before you start
- `DeviceCheck`. Crash watch in its own window. `PhoneQuiet`. On Wi-Fi.
- Note the feed's sort and filters (Sort and filter sheet), "Read articles"
  setting and "Remove duplicates", so Block D can put them back.
- Don't sync during the run (no pull to refresh), so the counts hold still.

## Block W – the window (about 20 min)
W1. Sort and filter: Sorting order **Date**, **Newest first**; nothing
muted; "Show articles you have read" on. Settings: Read articles **Keep
them**. `FeedLog`, `Restart`, wait for the feed. Scroll to the very bottom
of All (`ScrollFor` until the last card stays put). Write down: the rows
FeedLog shows for the load (500 means the window filled), and the oldest
time among the last two screens of cards, not only the last card's (Shot
of each). `FeedLogStop`.

W2. Same, with only **News** muted in the sort and filter sheet. Then
Settings › Help › Report a problem › Export diagnostics and `PullDiag`:
copy the "Muted tags:" line exactly, quotes and spaces included. In Sources,
note the exact category name of two News sources (as the editor shows it).

W3. The database, as in #790: the number of non-News articles, and the time
of the 500th newest non-News article (by primarySortTime, hiddenAt = 0,
enabled sources). And the same for all articles (the 500th newest of
everything).

## What it means
Compare oldest times within a few hours: the spreading can move a card up
to 6 h.
- W2's oldest card about W3's 500th non-News time, and much older than W1's:
  the mute works; #790 measured the last card, not the oldest. Pass.
- W2's oldest card about W1's (the 500th of everything) while W2's "Muted
  tags" matches the category exactly: a real bug in the wiring. Fail, with
  the evidence.
- "Muted tags" differs from the category (case, a space, an old name):
  write down both; that's the bug.

## Block D – put back
Sort, filters (unmute News), Read articles and Remove duplicates as noted.
`PhoneNormal`.

## Report
On the job's item and on #826: W1-W3 numbers, the Muted tags line, which
case of "What it means" it is, Shots attached. No fixes.
