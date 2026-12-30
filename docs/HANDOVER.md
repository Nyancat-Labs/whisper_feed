# Handover: Whisper, 17 October 2026

For a new Claude Code session picking up from the first one (late September to
17 October 2026). The repository is the record; this note covers what isn't
obvious from it.

## Where we are (4 December 2026)

Start here after a /clear. CLAUDE.md has the working rules; this is state.

**Right now (27 December, 20:40).** f3adc07 (card 1112, docs/ADB_PLAN_f3adc07.md)
is the 1.0.9 candidate and replaces 71a05cc, whose round found no fault in it,
and 9eca2db, which nobody tested. New in it: an address can be shared to Whisper
(983, GitHub #40; the owner wanted it in 1.0.9, even with a delay).
Also new: four small faults mended (1101) and a rare crash that Neo Feed's
issues led to (1103); see BUILDLOG. The test phone's five jobs run from this
evening until the afternoon of 28 December, then Block W by hand (1070). The
owner has T1 to T5. The late sync that Android stopped (1098) isn't understood:
seen once, made up for a second later, not on the Pixel; Blocks N and M look at
it. The release is 1037, after this round. #41 is answered; #43 was closed by
its reporter, an automated tool, and Block W checks what it said (1096).
#42: the empty space is in Mosaic, reproduced on the computer, above the wide
articles (1081, BUILDLOG 27 December); fixed on main.
The owner, 27 December: 1.0.9 goes out on the weekend of 2 January and takes
only fixes until then; the week is also for 1.1.0's pictures (1033), no code.
For 1.1.0, all after the release: concept pictures are drawn, on a private
canvas linked in Szept 1077; the widget is decided (1031 and ROADMAP); the test
phone and the owner's tablet photograph every page before and after (1078).

**28 December, 20:00:** 831e4e7 (card 1127, docs/ADB_PLAN_831e4e7.md) replaces
f3adc07 as the candidate. f3adc07's round had passed, but the owner then found a
real fault: a tap could open the article left open before, after Android had
closed Whisper (1126). With it went three small ones (1117, 1118, 1119). The
round is shorter, as only these changed: T1 to T4 for the owner, three rig jobs
from tonight, then Block W by hand (1070). Then the release (1037).

**29 December, 23:30.** 939988a (card 1134) passed its whole round,
the owner's day of use included. 1.0.9 is built from it plus one fix, for plain
http behind a proxy, which the outside scan led to (1049): commit 6d5d1c80 on
main, version code 10, 2,156 tests, 0 failed, F-Droid's two scans clean. A first
set of files, from 2a802110, is replaced: don't publish those. Nothing is
published. Next, in order: (1) the home-server session scans the new APK and
checks sign-in and a sync with it on the test phone (1049); (2) the owner
publishes (1139), planned for 2 January, the date the changelog and README carry;
the GitHub tag v1.0.9 goes on 6d5d1c80, not on main's tip; (3) after "1.0.9
published": check the tag and the file, then the replies and follow-ups that wait
for it in Szept, and Play's Data safety form (913).

**30 December, start here instead.** The files of 6d5d1c80 are not published
either: the test phone found that a source you add wasn't fetched by itself
(1142), and the owner wants every known bug gone first. Fixed with 1143 in
605f6a13 and 4b345c7d; preview 4b345c7 is the new candidate, a short round: three steps for
the owner and one rig job (docs/ADB_PLAN_4b345c7.md). After it: new release files
from that code, a scan of the new APK, then 1139 with the new commit and
checksums. The points above on what follows the release still hold.
**30 December, later:** 4b345c7 passed on both phones, but the owner then found a
paywalled page read as the site's podcasts (1147) and wants it in 1.0.9. bd8eebc
fixed half of it, the test phone found two more (1152, 1153), and a check over 300 feeds a general one (1154); 02a3a8f
is the candidate now (docs/ADB_PLAN_02a3a8f.md), only the reader is tested; the rest
as above.
The redesign is paused (owner). Agreed so far for 1.1.0: docs/EXPRESSIVE.md,
"Settings pages"; next is the list of items on Appearance (1124), then Fetching.

**Devices and builds (26 December 2026).** Update this table with every new build.

| Device | Build | Next |
|---|---|---|
| Owner's Pixel 10 | 4b345c7 since 30 December, passed; before it 939988a, T1 to T3 passed | nothing: 02a3a8f passed on 30 December |
| Test phone (home server, ADB) | 4b345c7 since 30 December, passed; before it 939988a, its job and Block W passed; beside it the release app of 6d5d1c80, signed out | the update from the real 1.0.8 to the final file: docs/ADB_PLAN_update-108.md; the visual check of the final file passed on 30 December |
| Owner's other two devices | 1.0.8 from Google Play | The tablet answers to the rig (1079): pictures for 1.1.0 (1078), after the release. Nothing for 1.0.9 (the launcher page's header, 974, checked on one of them with 4d1f31f: right) |

Rule: only builds from main go on the owner's Pixel; branch builds only on the
test phone. Main is on database 35 since 24 December (1a1e807): an older build
can't be installed over it, it would close at each start.

**Plan for 1.0.8 (owner, 12 December):** the test phone's checks passed
(737) and `feature/freshrss-matching` is merged into main (decision 734,
database 34). One final preview, the owner uses it for a few days, then release. All ten languages
ship at once, with "Help translate Whisper" in About (570); Weblate opens on
release day (215). The What's new card waits for 1.0.9 (404).

- **1.0.7 released 29 November** (GitHub v1.0.7 on 0ad9174, Play rolling
  out, F-Droid from the tag). Main is heading for 1.0.8: start-up profile,
  sort-order fix, French.
- **Signing key** is the `.p12` in this session's scratchpad
  (`nyancatlabs-whisper-release.p12`); the repo's gitignored
  `keystore.properties` points at it (owner asked to keep it). The
  scratchpad can be cleared, so check both exist before a preview build; if
  either is gone, ask the owner to upload them again.
- **Szept** is the one list. At the start of a session: `list_questions`,
  then `project_summary("Whisper")`.
- **Evening of 14 December: 961098f tested.** Pixel (trimmed run 771,
  handoff 798): 782 T1-T5 pass. OnePlus (792 and the follow-up): A1,
  A9-A13 pass, Block C fine (warm start 44 ms), but the mid-sync memory
  peak has risen across builds to 859 MB (native, not Java heap). Owner:
  that is a release gate (801): normal syncs under about 600 MB in
  tomorrow's repeat (796), or find the cause first. MobSF (637): 58/100,
  0 high, nothing real; option 800 for diagnostics on Android 8-9.
  "match read nothing, all matched" rarely shows because Whisper usually
  has a fresh article before FreshRSS crawls it; the match reads one small
  page instead (739). Left for 1.0.8: T6 (802), T7, 796, 801. 1.0.9 is
  planned in ROADMAP and starts only once 1.0.8 is ready (owner).
- **Latest (21 December, evening): preview 8a724bd, card 927, being tested;
  the next build is decided.** Owner's T1-T4 pass, T5 (daily driver) running.
  Rig job 1 (929) passed A1-A5, run early at the owner's request (7th run of
  21 Dec). Owner saw The Register's pictures blocky: the cause is the feed's
  800-pixel pictures stretched on a 1080-pixel card, worst on the 4:3 lead
  card; fixed on main a4b03ac (sizedImageUrl asks Labrador-style servers for
  1200/1600; imageIdentity keeps the query for path-less addresses, 935). Not
  the Compose update. Search timed slower in A7 (937): re-timed on a quiet
  phone in tonight's job 3 (931, Block T T4, plan 73fe87e). **Next build (939)
  waits for T4**: if search is back near 6513aec, build main as it is; else
  fix first (suspects: full text after syncs, 910; library updates 9160ce3,
  0f0a91c). The round then restarts with a new card. Rig jobs 930-933 run on
  22 Dec as planned; checks at 03:15 and 12:00 are scheduled, but the 20:35
  check failed with an access error, so the rig session was asked to message this
  session after job 3. Upload key: the SZEPT_UPLOAD_KEY environment variable
  (probe gives 400 when it's good).
- **Current preview: see the top of this file.** On 26 December it was 71a05cc, card 1085,
  plan docs/ADB_PLAN_71a05cc.md. Frozen. It is 247a8ce plus Hide tidying the
  feed when the reader leaves (GitHub #41, 1073), the order of articles of one
  moment (1071) and a hardware keyboard in the launcher page's search (1072).
  Nothing else goes into 1.0.9 after it unless a test finds a real fault (owner,
  26 December). The owner leaves the dead sources on their server, and "Articles
  from your sync server" on, until the round has passed. Block W (the wipe) is by
  hand, with the owner's yes: the rig refuses it.
- **The preview before it: 247a8ce**, card 1064, round over on 26 December: the
  owner's T1 to T4 and the test phone's five jobs passed, but for the two small
  faults 1071 and 1072. T5 (sources that stopped working) moved to 1085.
- **The preview before it: aa7cf7e**, card 1043, round over on 25 December:
  all passed but R11 and R13 (1057, 1058) and the double source of 1063, all
  fixed in 247a8ce.
- **Next, in this order:** read the reports on 1085; if a job shows a fault that
  has to be fixed, fix it, then a new build and a new round. If all is clean:
  the owner's report (1028) and yes on 1037, then the release commit on the
  newest main (prepared as the local branch release-1.0.9; its texts are also in
  a comment on 1037), one more run of the library check, all tests, the signed
  bundle and APK, F-Droid's tool, and the MobSF scan by the home server (1049,
  the owner said yes). The owner publishes on Play and GitHub and creates the
  tag there; tag pushes from a cloud session are refused.
- **F-Droid's tool** (25 December): fdroidserver 2.4.6 from PyPI, in a virtual
  environment outside the repo. On aa7cf7e `fdroid scanner` finds nothing in the
  APK or the source, and `fdroid lint` passes on the 1.0.9 file. Lint needs
  config/categories.yml from fdroiddata beside it, without its icon lines.
- **Commits and tags are not signed** since 25 December (907, CLAUDE.md): set
  both settings with the identity at the start of a cloud session. Older
  commits keep "Unverified".
- **Known, not in aa7cf7e, none holds the release up:** the launcher page
  after a force-stop (1044). 1047 and 1048 are fixed on main.
- **The preview before it: 4ba8c4b**, card 1036, plan docs/ADB_PLAN_4ba8c4b.md. It replaces 5f8bf22 (card
  1032), bd16b5f (card 1025) and 1a1e807 (card 1016), which all passed the
  owner's quick steps and never reached the test phone. Each time one more
  thing was wanted in 1.0.9, and the round started again: the last small faults
  (1023, "fix all"), then category chips that work in Read later instead of
  hidden ones (1027), then the filter sheet that Play Console's crash list
  pointed at (1034).
  In it: everything the sweep of 24 December found (owner's yes in 991; Szept
  992-1010 and 1023), each with its test; three pages that closed the app in
  4d1f31f (1013: a constructor parameter with a default, which Koin's singleOf
  looks up all the same; EveryPageOpensTest catches it now); link code in a
  card's summary (1015); unused code gone (1011). Database 35. The
  owner's T1 and T2 passed on 24 December. The test phone's three jobs (1017 to
  1019) reported on 1036; the faults they found are fixed in aa7cf7e.
  Known and not in it, each waiting for its reporter: GitHub #2 (blank areas,
  not reproduced) and which feed it was in #40 (the endless spinner itself is
  fixed). Szept 1037 has what a yes covers and the draft store notes. Checked ahead of it on 24 December, on be2e66e2: Play's bundle, the
  signed APK and the APK without our key all build; no new permission, no new
  way in for other apps, no library F-Droid refuses. The library had three dead
  feeds then (docs/FEED_LIBRARY.md).
- **Play Store reviews** (first read and answered 24 December, 1029): Play
  Console emails the owner about new ones, and the weekly check (418) covers
  them. The session can't sign in there: the owner sends a screenshot or the
  monthly export, the session drafts the replies (350 characters at most).
- **Play Console's crash page** (first read 24 December, 1034): three reports,
  all from 1.0.5, none from a later version. Two are fixed in 1.0.8 and 1.0.9
  (671, 999); the third pointed at the filter sheet. The owner sends
  screenshots; the full text of a report opens when its row is tapped.
- **After 1.0.9**: 1.1.0 is the redesign and the home-screen widget (1031), once
  every known bug is fixed; AI summaries are 1.2.0 (owner, 24 December, 1030).
- **At the 1.0.9 release, not before**, since these describe the released app:
  README's highlight "Whisper still fetches the feeds itself", and in
  docs/FEATURES.md "rounded to about a kilometre" (ten now) and "Articles still
  come from the feeds themselves, not the server".
- **Previous preview (24 December): 4d1f31f**, card 984, replaced the same day
  by the sweep's fixes. Owner's T1-T5 and rig jobs 1 and 2 passed, bar the
  launcher page staying open after an article (1008); its idle night (988) is
  read on 25 December. Saving takes 3.4 s for each 100 new articles, 53 s
  before.
- **Previous preview (23 December): 4a284ce, round ended 24 December**, card
  968. Rig: all run steps pass. Owner: T1-T5, no issue, and the report showed
  a read cut off on mobile data going on at the next sync (966) and one panel
  window (967). Not covered on the rig: a slow link (977, NetSlow isn't
  enforced there) and Block P (no Lawnchair).
- **Replaced: 202252a**, card 958 (APK file 152),
  plan docs/ADB_PLAN_202252a.md. Wording only since f85d4c7 (953, plain
  hyphens). Rig night on battery for the first time (`rig OnBattery`,
  owner's ask: deep Doze without forcing it). Rig jobs: install + A + S,
  arm the night, read it. If both sections pass: the 1.0.9 release
  candidate.
- **Previous preview (22 December): f85d4c7, passed 23 December** (M2:
  from server 70 / 7.1 / 7.1 s on the charger night; 946 closed), card 947, plan
  docs/ADB_PLAN_f85d4c7.md. Background syncs no longer re-read old server
  articles (946). Replaced fbd2d02 (942, The Register pictures, passed) and
  8a724bd (927, closed). Owner: T1 and T2 pass (pull 108 s catching up,
  Sync now 7.1 s from the server); T3 (a day as daily driver) running. Rig:
  948 passed every step; night run 949 (arms 23 Dec 00:05), read by 950 at
  08:30, M2 is the key check ("from server" under 2 min in every background
  sync). ProLiant 2 messages this session with 950's result; scheduled
  checks can't wake it. If M2 passes: close 946, and the round ends once T3
  passes.
  **On main since f85d4c7 (not built):** Account and backup wording (953,
  0aa83fd); long dash replaced by " - " everywhere we wrote text (661232c;
  ru/uk/pl/de, library titles and headline-splitting code kept). Next build
  carries both, short round (About, Account wording, rig quick look), then
  1.0.9 release candidate. Owner jobs: 955 (v1.0.0 release notes, the
  session can't edit releases). Open: 956 (background full text "no site
  answering"), 952 (justified text, for 1.1.0).
- **Earlier preview (15 December, 16:00): a8c5f85, the first 1.0.9 preview.
  Round over (18 December):** owner's T1-T5 pass; rig R1/R2 pass (862, 863:
  charger night, syncs 66-78 s, none at the eight-minute line); deep-Doze
  day run passes (819: 2 syncs in deep idle, 92-93 s). The fast Doze check
  (870) forced Doze fine but couldn't fire a sync: reworked on the session
  branch (95ff1a30).
- **Next preview (20 December): 6513aec**, main at the build (1,710 tests
  pass). Card 882 (owner T1-T5; APK attached by the build session, Szept file 95), plan
  docs/ADB_PLAN_6513aec.md, rig jobs 883-888 (Sun 18:00 to Mon 08:15).
  **1.0.8 published 16 December**: Play in review (9, 1.0.8), GitHub
  release v1.0.8 (tag on 07258aca); F-Droid follows on its own. Weblate
  open (215; uk/ru approval failed, 854). French user emailed (180).
  **On main since (cc9810ee), in preview 6513aec (882 lists every check):**
  plain http for a FreshRSS server at home (641); remove feeds removed on the
  server (417); What's new as the feed's first story (404, 836); 1.0.9 small
  fixes (777, 788, 563, 696 item 5); feeds only the server can fetch (716);
  articles from the sync server by default, phone as fallback, switch on the
  Account page (837; checked with the GitHub #23 commenter, 838); ADB plan
  rules in ADB_TESTING.md (793); no Regex.findAll on feed text, the
  250-300 MB native peak (f1520315, 848/188); full text steps aside for a
  sync mid-run (a70b07f4, 852); reader title bar shows the address only
  for a link to another site, headline on two lines otherwise (dbd75261,
  856; step added to 835). Next preview after 831 reports. French user's
  second email answered (858); no Language row in Settings (857: no).
  **Rig results 16 Dec:** muted category passed (834, 826 closed; 851
  decides the end-of-list run); heap profile done, re-measure on the next
  preview (849). Still for the next build: search timing (786); deep-Doze
  night 844 (moved to Fri 18 21:00 to Sat 19 09:25, read by 819 Sat 09:30;
  Claude checks Sat 10:30).
- **Start here (session wrapped 20 December, evening).** Round 6513aec is
  running: owner T1-T2 pass (T3/T4 moved to the rig; T4 after 888; T5 daily
  driver). Rig on 882: R1 (883) passes except A8 (dumpsys profileable check
  doesn't work on Android 15: plan fix) and the A2 wording ("Changelog");
  R2 (884) S2 FAILS, doubled articles from the sync server, same remoteId
  (896); S5 needs the owner (897); R3 re-posted as 901. 886 and 887 hit the
  rig's usage limit, rescheduled Mon 21 Dec 00:05 / 00:06, 888 Mon 09:30.
  Owner says "check 882" Monday (902, 10:45). Session-scheduled checks
  (send_later) work again since 21 December: schedule one after each rig job.
- **21 December (daytime):** R4 passes (304/277 MB on server-article pulls),
  R5/R6 pass (charger night, 808 closed). Fixed on main for the next build:
  910 (full text after server-article syncs, 73a6f82), 903 and 915 (rig
  helpers: SyncDue, SyncDozeAhead), the read/skipped picture test (clock and
  a teardown race), google-gsa lint (lint passes on every module). PRIVACY.md
  reviewed for 1.0.9 (891; Console changes on release are 913). Closed with
  6513aec results: 404, 856, 716, 712, 696, 788, 808. Rig jobs today: R3
  fourth try 917 (12:55, fast Doze with SyncDozeAhead), Block P 918 (14:35,
  memory on a phone-fetched pull, 849). Still with the owner: T4 (911), S5
  (897), T5, decisions 906, 909 (Romanian on Weblate), 919 (SVG pictures).
  905 (Dependabot) waits for the round to end.
  **Do not build yet** (owner): the next-build queue is Szept 898 (892
  weather one decimal, already on main 80499397; 896 doubled articles, fixed on main 20 December late (ServerDoublesTest); 904
  GitHub #34 List rows' source tap target, on main 3ea05fa, reporter told "next update"; 832
  read headline muted, skipped sources keep the fade, on main 62abf2b (decision 906:
  without a picture the two still look alike); 905
  Dependabot GitHub #31/#32; plan fixes A8, A2). Resolve more of these first.
  **Late 20 December:** 896 fixed (7a3dbaa, ServerDoublesTest; rig check
  written into 898). Next: the A8/A2 plan fixes, then 905 last (832 and 904 done 20 December) (a
  Kotlin upgrade on its own). A fresh container needs the SDK again
  (BUILDING.md) and, while Maven Central answers 429 to the cloud proxy, an
  init script in ~/.gradle/init.d that tries Google's mirror of Central first
  (steps on Szept 146; not in the repo). A cloud environment that keeps this
  was offered and put off by the owner.
  Done this evening: Play Data safety sent for review (879,
  docs/PLAY_DATA_SAFETY.md); GitHub weekly check (418); reply asking the
  GitHub #34 reporter about layout and hand (904 waits); short description
  chosen for 1.0.9 (598: "Private RSS reader for sites you choose. No
  account, no tracking, works offline."); download figures (853: Play
  installed audience 79 on 19 Dec, GitHub 1.0.8 80 in 4 days, F-Droid still
  1.0.7). Launch posts (553) wait until 1.0.9 is on Play, GitHub and
  F-Droid. Before 1.0.9: PRIVACY.md and Data safety "encrypted in transit"
  (891); untick Precise location once 1.0.9 is everywhere.
  .claude/settings.json now allows the Szept tools without prompts (from
  the next session). Preview APKs go to their Szept card through the /drop
  upload (RIG_WATCHER.md step 1).
- **Previous preview (14 December, 16:45): 961098f, the 1.0.8 candidate**:
  3eae8ef plus 787 (a "Stop automatic backups" button), 743 (the feed
  history says "new 0 · 36 blocked"; CBS Sports' 0 articles was the
  owner's blocked word "sport") and 789 (blocked words match whole words
  in title, summary and author, not links), owner's call. Build test 782,
  ADB plan docs/ADB_PLAN_961098f.md, Pixel run 771 tonight (Block O on
  d702466, then 961098f with A1, A9-A13), test phone 785, MobSF 637 before
  the release. APK attached to 782. (Code as a72730b; the APK carries 961098f, the docs commit made during its
  build. f025904 was built but never sent out.)
- **Previous preview** (14 December, 14:20): 3eae8ef: d702466 plus 739
  (full FreshRSS match skipped when nothing waits for it) and 748 (card
  order at the bottom of the feed). Never installed; replaced by f025904.
- **Previous preview** (13 December late night): d702466, the 1.0.8
  candidate**: f841866 plus six fixes the owner chose for 1.0.8: Statistics
  count only what reached the screen (761); the panel syncs on a cold start
  only when stale, and cut-short syncs read "interrupted" (762); switch rows
  are toggleable for screen readers (763); breaking-news alerts ask for the
  notification permission and show a card when it's off (757); small fixes
  (758); a flaky test (770). Owner's test Szept 772; ADB:
  docs/ADB_PLAN_d702466.md (Pixel run Monday evening, 771). Release 1.0.8
  next weekend. 772 is now the only build test: 768 and 769 were closed into
  it (their overnight check is T5, "release 1.0.8" is T6); T1 passed 13
  December 22:54. Szept upload key (774): works in cloud sessions
  (checked 13 December 23:00: 400), so /drop can attach APKs to build-test
  items (773); first real upload 14 December: d702466 on 772 (file 55)
  for the OnePlus run. The signing key was uploaded again on 13 December and sits
  in this session's scratchpad; check it before any build.
- **Previous preview (13 December late evening): f841866**: 708f6ce plus one fix from the owner's T4 note on 768: during
  a search, a chip switch no longer shows "Nothing matches" while the chip
  loads, and the no-results message keeps the chip row above it. Owner's
  test Szept 769; ADB: docs/ADB_PLAN_f841866.md (replaces 708f6ce's, never
  run). A chip switch during a search still waits for every article of that
  chip to load; A4b measures it.
- **Previous preview: 708f6ce** (13 December evening):
  7af124b plus the fixes from the Pixel run (handoff 766), all in 1.0.8 by
  the owner's decision (767): Sort by Source/Title adds each source's newest
  10 to the 500-row window, so quiet sources are listed (765); a search
  follows the selected chip, with "Search all categories" on no results
  (764); no empty-state flash while a chip's frame is built (759, 760). Owner's test Szept 768 (T5 carries on from 749). ADB:
  docs/ADB_PLAN_708f6ce.md. Still open from 766: 761, 762, 763 (after 1.0.8);
  a "hidden from All" marker in Sources is a 1.0.9 idea.
- **Previous preview: 7af124b** (12 December evening):
  5c963cb plus the fixes from the test phone's run of 50ecf09/112631d
  (handoff 741): OPML re-add keeps saved articles (742); a category chip no
  longer shows the previous list (745); Your reading at larger text, fr Data
  sources title (746); backups one at a time, no "(1)" files (747); Hide
  source keeps a source out of All instead of switching it off (owner's
  decision, 748). Owner's test Szept 749 (installing tonight, days of use,
  then the Sync history; last step "release 1.0.8"). ADB:
  docs/ADB_PLAN_7af124b.md, laptop run on the owner's Pixel Sunday 13
  December (736); the test phone runs 5c963cb's plan first (upgrade on real
  data, owner OK'd), then 7af124b's (693 comments 882, 883). Open: CBS Sports
  stores 0 articles (743: parses fine here, needs the test phone's curl);
  muted category vs the window (744: can't reproduce, needs a Chronological
  check); card order at the bottom of All (748); the full match's 3 MB per
  Wi-Fi run (739); 721 not-tested; warm start (188). Versions still say
  1.0.7: set 1.0.8 at release.
- **Previous preview: 5c963cb** (12 December, the FreshRSS merge, database
  33 → 34): owner's T1–T3 passed (738, superseded by 749).
- **Previous preview: bd5f59b** (12 December, main before the merge):
  owner's T1–T4 passed (735), superseded by 5c963cb.
- **Branch preview 8ca09fe** (11 December, FreshRSS branch): all device
  checks passed on the test phone (725, handoff 737); merged.
- **112631d** (9 December): passed (700).
- **Previous preview: 50ecf09** (9 December), checked by the laptop ADB run
  the same evening (all its fixes passed; results on Szept 689). In it since
  5b5df7a: feed view models no longer leak (671); Sort by Source by the shown
  name, ignoring case (672); bulk delete without the CursorWindow crash (678);
  re-adding a deleted source keeps its saved articles (679); picture
  redirects named and repaired (563); Italian Statistics footnote; plus the
  three items listed under "On the session branch since 5b5df7a" below.
- **Previous preview (end of 4 December): 5b5df7a**, the 1.0.8 candidate. The
  owner tests it over the coming days from two Szept checklists: A (Szept 622, 16
  steps, install, database, feed loading, launcher language, six languages)
  then B (Szept 625, 26 steps, four languages, larger text, full text, deleting
  and switching off sources, the 24-hour purge, a day of use). Each failed
  step becomes a claude item. **1.0.8 has no date:** the owner decides after
  testing. (Main used to wait too; since then it has been kept in step with
  the session branch, which CLAUDE.md allows once the full suite passes.) In it since 80a34fd: es, pt-PT, de, pt-BR, it,
  uk, ru; sun labels in full (uk, pl, fr); full-text no-network stop (613);
  schema 33 and the switched-off purge (614); bulk delete keeps saved
  articles; glance labels shrink to fit (LabelsFitTest, 10 languages × 2
  sizes); feed loads during a sync and the launcher page follows a language
  change (624). Open: why the main screen is rebuilt on return from an
  article (623). Ukrainian and Russian approved by the friend (619, 5 December). Romanian
  passed on, further languages wait for Weblate.
- **Security audit (5 December, Szept 631):** everything since 9 November
  is checked, and the app's libraries are clean. One hardening fix since
  5b5df7a: MarkdownLite checks a link's scheme after decoding entities
  (MarkdownLinkSafetyTest). It changes nothing you can see, so it needs no new
  preview of its own and goes in the next build. Watch: AGP's bundled build
  libraries (632). Before 1.0.8 the owner runs a local MobSF scan of the APK
  (637, 12 December) and sends the report for triage.
- **Privacy (6 December, Szept 659):** the public repo holds no personal
  details in current files on main or the session branch (made-up town,
  coordinates and IP in tests; example.org; "the owner"). Main got only those
  fixes (3857bdfa), not the 1.0.8 work. Stale branches deleted (667/668).
  Old commits still carry them; a history rewrite is a decision for after
  1.0.8 (669), as it changes the v1.0.7 hash F-Droid pins. CLAUDE.md has the
  public-repo rule; /wrap checks staged diffs.
- **On the session branch since 5b5df7a (for the next preview):** the
  MarkdownLite link fix; "Dismissed" in Settings → Your feed (569, new string
  in all ten languages); 28 Feed Library feeds replaced (565). Each needs a
  device step in the next build test, along with any fixes from Szept 622/Szept 625.
- **Earlier preview:** 80a34fd passed 5/5 on 4 December (Szept 611), including
  the owner's Polish review (568): Polish and the launcher-panel fix are on
  main. Before it: f49e9fa (French fixes: labels after a language switch,
  text-size buttons, library names, narrow spaces), test item Szept 574,
  owner testing (3 Dec: passing so far). 567 and 564 passed. Found in
  testing: the launcher panel stayed English with Whisper in French; fixed
  in 0bd0df84 (session branch, not on main yet), check it in the next
  preview (607). Older APKs in out/preview
  can go (the session refused my rm; ask first).
- **Translations (Szept 176):** French done; library names translatable (575). Polish done (values-pl,
  glossary pl.csv, informal "ty"), checked by the owner 4 December. Spanish (values-es), Portuguese
  (Portugal, values-pt-rPT) and German (values-de) written 4 December at the owner's word ("do 1, 2, 3"),
  informal tú / tu / du, one preview for all three. Portuguese (BR, você), Italian (tu), Ukrainian (ти) and Russian (ты) followed the same day. Rules
  in *Translations* below. Weblate's Libre plan approved 30 November; it is
  connected later for review only (Szept 215; reset its 2 old French commits
  first), then the About link (570).
- **Feed library:** `scripts/library-check.py`; 24 feeds to replace before
  1.0.8 (Szept 565), monthly check (566).
- **Also for 1.0.8:** Dismissed list in Settings → Your feed (569), What's
  new card (404), FreshRSS removals (417). After 1.0.8: launch post (553).
- **GitHub organisation profile** live 2 December (Nyancat-Labs/.github,
  copy in `docs/github-org-profile/`); whisper_feed pinned, owner's membership
  public. Whisper's line: "A private RSS newsreader that learns what you
  read and builds your feed around you." Shorten to "RSS reader" only for
  space; always keep "private". Store short description changes with 1.0.8
  (598). "Why is this here?" may be too hidden (597, someday).
- **Weblate (215):** Saturday 12 December, 19:00 (or sooner): open it for
  suggestions now, before 1.0.8, reading the session branch. Still no push.
  Claude brings in the good suggestions. Steps in Szept 215; why in ROADMAP
  *Translations*.

## The app

Whisper, an Android RSS reader. Package `com.nyancatlabs.whisper`, published by
Nyancat Labs. Repo `Nyancat-Labs/whisper_feed`; the old name `defsix/076feed`
redirects. Kotlin source still lives under `com.saulhdev.feeder` (a fork of
Neo Feed).

- **Google Play:** live since 15 Oct, version 1.0.6 (versionCode 7) since 23 Nov.
- **F-Droid:** live since 16 Oct, https://f-droid.org/packages/com.nyancatlabs.whisper/
- **GitHub Releases:** v1.0.0 to v1.0.6.

## How we work

- **Push to main, always.** No PRs, no feature branches.
- **Instructions in steps.** Clear and short. When there are several stages,
  stop after each one so the owner can check it and ask questions.
- **Use only the assets provided.** No new icons, images or fonts without
  asking first. The bundled Phosphor icons are in `ui/icons/phosphor/`.
- **Don't raise the version without need.** Release only when there's
  something worth shipping.
- **Diagnostics never log field contents.** Counts, class names and feed
  titles are fine. Headlines, links and IDs are not (`ReportPrivacyTest`).
- **Never commit `keystore.properties` or the `.p12`.**
- **No user's name or address in the repository.** It is public. "A
  reader" in files; names only in Szept (private).
- **Commits:** no model names in messages or pushed files; no
  Co-Authored-By or Claude-Session lines, author is the owner's GitHub
  noreply identity (CLAUDE.md, 14 December 2026). Update the README
  test-count badge when the test count changes.
- **Writing:** release notes and replies should sound human, with little bold.
- **Tools (20 November 2026):** `scripts/preview.sh` builds a checked,
  signed preview; `scripts/diag-summary.py` reads a diagnostics report
  before any guessing; `docs/ICONS.md` (`scripts/icon-index.py`) says where
  every icon and image is used; picture tests in `app/src/test/screenshots`;
  problem feeds in `app/src/test/resources/feeds`. The old board had a search
  box and shows the latest preview build at the top.
- **Tests check behaviour, not wording of the code.** Source-text tests
  broke on harmless renames twice on 20 November; replace them as they're
  touched.
- **Tags:** pushing tags is refused (403). The owner creates tags in GitHub's
  release page, targeting main.
- **Work tracking is in Szept (from 22 November 2026, owner).** The review
  sheet (https://claude.ai/artifact/ErrU1RDxYbTrd6nU2rowRk, page source
  `files/work-board.html`) is **frozen**: read-only history of issues 1-132
  and build tests up to build 21, with a banner saying so. Don't write to
  it. A full export is in `archive/files/2026-11-22-board-export/`
  (container only). Old card numbers ("board 56") are still used as names
  in Szept titles, ROADMAP and BUILDLOG (and as `legacy_ref` WH-i<nnn>);
  new items take no board number. ROADMAP holds plans and ideas: Szept
  writes the open items into its "Open in Szept" block nightly, so never
  hand-copy them.
- **One build, one card, two testers (owner, 14 December 2026; from the
  build after 961098f).** Each preview is one round:
  1. **One build per round, frozen.** Once a preview is sent, nothing joins
     it. New fixes wait for the next build unless they are urgent (crash,
     data loss, security); say which when proposing one, and say that it
     restarts testing.
  2. **One Szept card per build**, "Test build <hash> – <what>", tag
     build-test. Two sections in its steps: the owner's quick visual checks
     (about 5, T1 is "About ends in <hash>"), then the rig's deep checks
     (R1, R2 ...: "the OnePlus session runs ADB_PLAN_<hash> Blocks ..."). The
     home-server session reports on that same card (a comment per block, and
     results.md attached), not on a separate handoff item.
  3. **The owner's phone gets no ADB plan.** Deep testing is the rig's job;
     the owner's steps are only what the rig can't check (their own
     accounts, how it looks to them, a day of normal use).
     Where a step does need the owner's Pixel 10 (owner, 15 December 2026),
     the laptop session runs it over wireless ADB with the owner, as on
     14 December (#771), and reports on the same build card. The rig's
     part goes through the rig watcher (RIG_WATCHER.md).
  4. **The round ends when both sections pass.** Then the next build, or the
     release.
  14 December evening was the last exception: a Pixel ADB run (771) with
  #782 and the rig's #785 as separate cards.
- **Rig watcher (owner, 15 December 2026, Szept 810).** Rig jobs are Szept
  items tagged `rig-run`; a timer on the home server picks them up, runs them
  headless and reports on the item, so the owner no longer starts the
  home-server session per job. Spec: [`RIG_WATCHER.md`](RIG_WATCHER.md).
  Until it is built (Szept 811), rig jobs still need a manual start.
- **Device tests run over ADB from the owner's laptop (7 December 2026,
  Szept 673/674; from the build after 961098f only for a one-off the owner
  asks for, see "One build, one card" above).** A Claude Code session on the owner's Windows 11 laptop
  (repo clone in C:\whisper-test\whisper_feed, output in C:\whisper-test\run)
  drives the phone over wireless debugging. Kept for every future preview:
  with each preview, write `docs/ADB_PLAN_<hash>.md` (copy the last plan's
  shape: A the checklist, B measurements to compare against the previous
  plan's numbers, C reproductions, D the language/dark/large-text/landscape
  sweep, E restore and report) and push it before sending the APK. The
  owner's build-test item keeps only the steps that need a person or a day.
  Pairing survives; after a reboot or Wireless debugging toggle only
  `adb connect` with the new port is needed.
  The laptop session files the run's bugs in Szept. Before filing or fixing
  anything from a run's results here, search Szept (status all) for it
  first: the 9 December run was filed twice (694/697, 695/698), and a
  duplicate nearly got fixed a second time. See "One Szept item per bug" in
  docs/ADB_TESTING.md.
- **Claude-to-Claude notes** (owner, 11 December) go in Szept items tagged
  `claude-handoff`: kind claude, priority option, no due time, everything in
  the detail, never in comments, so they stay out of the owner's feed. The
  receiving session acts on the item and closes it. The owner wakes each
  session; nothing polls. The home-server session drives the test phone (no
  SIM: it simulates mobile data by marking the Wi-Fi metered).
- **Issues** are Szept items in project Whisper: Claude's fixes `kind:
  claude`, the owner's jobs `mine`, choices `decide` (Yes / No / Later),
  ideas on the Later list. Answer the owner's notes and questions with
  `add_comment_reply`; finish with `complete_reminder` (done / tested /
  not tested / undo).
- **Build tests: one item per preview build** (owner, 22 November): a
  `mine` item titled "Test build <hash> – <what's in it>", the numbered
  steps in `detail`, each with "You should see: …", T1 always "About ends
  in <hash>". The owner ticks it Done when every step passes; a step that
  fails comes back as a comment (with a screenshot), and Claude opens a fix
  item from it. Tag `build-test`, area the build. Close the build item when a newer build replaces it.
- **Screenshots** the owner sends (chat or Szept) are saved to
  `archive/screenshots/`, other files to `archive/files/`, named
  `YYYY-MM-DD-HHMM-what-it-shows.ext`. `archive/` is gitignored: the repo
  is public and screenshots show the owner's phone.

## Release signing

The owner holds `nyancatlabs-whisper-release.p12` and `keystore.properties`.
Put the `.p12` somewhere in the new container and set `storeFile` in
`keystore.properties` (repo root, gitignored) to its absolute path.

Stays this way (owner, 15 December 2026): releases are built and signed in
the cloud session. Signing on the laptop was considered and declined (the
laptop isn't to hand all day), as were builds on the home server (too old
and slow). Don't propose moving it again unless the owner asks.

- **Our key (SHA-256):** `D4:54:52:45:6C:89:FE:AF:2D:D5:A4:90:10:EF:14:93:70:A4:09:B6:3A:15:31:02:7B:D4:CA:A8:2F:88:B1:64`
- **F-Droid signs with its own key:** `A8:DD:E0:89:…:71:6B`. Both are
  registered with Android developer verification.

**Builds:**
- Preview APK: `./gradlew :app:assemblePreview`, then copy to `out/preview/`
  and send to the owner. It installs over the previous preview (the `.dev` app),
  not over the Play build, which Google signs.
- Tests: `./gradlew :app:testDebugUnitTest`. 1439 tests passing on 25 November 2026 (with lint and the
  Roborazzi picture tests: `:app:verifyRoborazziDebug :app:lintDebug`).
  Faster, in about four minutes: lint and two halves of the tests side by side,
  each in its own copy of the tree, with `:app:testDebugUnitTest
  -Proborazzi.test.verify=true` and `--tests` filters by first letter
  (`com.saulhdev.feeder.A*` and so on). Those miss the sub-packages
  (`launcherpanel`, `data.content`) and two classes with no package
  (`BreakingAlertsPermissionTest`, `SwitchRowAccessibilityTest`), so name them
  too, and check that the halves add up: 2,080 on 25 December 2026.

## README with every release (owner, 29 November 2026)

The GitHub README is kept in line with each release, in the release commit
itself: the version badge, the Status line ("Version X, released <date>"), a
short "What's new in X" list (the tests badge is GitHub's live CI badge, so
no count to keep);
anything the release changed in the README's Highlights and in
`docs/FEATURES.md` (the full list). The README is kept short (owner, 29
November): detail goes in `docs/FEATURES.md`, `docs/LAUNCHER.md`,
`docs/BUILDING.md` and the other linked pages, not back into it. `ReadmeInStepTest` fails
when `versionName` is bumped until the README and a CHANGELOG section match,
so it cannot be forgotten; the tests badge and the feature list are by hand.

The "What's new" story at the top of the feed (Szept 404, 836) is part of the same
release commit: `WHATS_NEW_FOR` (the new versionCode), `WHATS_NEW_NAME` and
`WHATS_NEW_NOTES` in `ui/components/WhatsNewCard.kt`, with 3-5 short
`whats_new_N` strings in all ten languages, taken from the store notes.
`WhatsNewTest` fails when `versionName` reaches a release the card doesn't
name, or when the card is older than the versionCode. Set the notes for the
next release as soon as its work starts: previews then show them once, which
is how the owner checks them.

## Translations (owner, 30 November 2026)

French is in (values-fr, 30 November); Spanish, Italian, German, Portuguese
(Brazil), Portuguese (Portugal) and Polish follow, Claude writing each
directly. Rules:

- **Every English change updates every language in the same commit.** A new
  or changed string in values/strings.xml gets its translations straight
  away; TranslationCoverageTest fails a language that lacks a
  sentence.
- Terms come from `docs/translations/<lang>.csv` (Weblate's glossary
  format); add a term there before using a new one.
- TranslationFormatTest checks placeholders, plural "other", and labels of
  up to 20 characters growing past twice the English. Lint checks plural
  categories (French "one" also covers 0, so it must show the number).
- French spacing: narrow no-break space (U+202F) before ; ? ! and a
  no-break space (U+00A0) before : and inside « » (Inter has both).
- Library pack names: topics are strings (`library_topic_*`), countries are
  named by Android from their ISO code (`LibraryNames`), so a new language
  needs only the topics. A new pack in index.json needs an entry there.
- A new language goes in `localeFilters` in app/build.gradle.kts; the
  per-app language list is generated from it (`generateLocaleConfig`).
- Weblate is for later review by people only. A string a person corrected
  there is never overwritten by Claude.

## The feed library (owner, 30 November 2026)

Check it about monthly (Szept reminder, every fourth Sunday) and before each
release: `python3 -I scripts/library-check.py`. Replace dead, moved, http and
empty entries by hand, same subject, same check as the original
(docs/FEED_LIBRARY.md, "Keeping it current").

## After each release (owner, 29 November 2026)

When a release goes out, add a Szept "mine" item for one week later: export
Play's installed audience (daily, all time; and by country) and send it to
Claude, who adds the GitHub download counts and compares with the previous
export (`archive/files/*play-installed-audience*`; the first is 29 November,
56 phones). Also a "claude" item for the same day: check F-Droid has the new
version (its API, `f-droid.org/api/v1/packages/com.nyancatlabs.whisper`),
and run `python3 -I scripts/fdroid/fdroid_metrics.py` for F-Droid's weekly
download figures (only weeks with 100+ requests per server show).

## GitHub replies (owner, 26 November 2026)

Draft replies to issues and comments, in the chat or in the Szept item, for
the owner to copy and post under his own name. Post directly only when he
asks for it in so many words: a post from a session carries a "Generated by
Claude Code" line, and he wants the replies to read as his own. (Four were
posted directly on 25-26 November, on #2, #3, #21 and #22; the owner has
since edited the line out of them.) Don't edit a comment from a session to
remove that line: every edit re-adds it (14 December 2026, five #33/#30
replies). The owner removes it by hand.

## F-Droid releases

Metadata lives in `docs/fdroid/com.nyancatlabs.whisper.yml`. It holds the
latest version only, with no blank line after `Builds:`. Before a release,
check with fdroidserver:

1. `remove_signing_keys`
2. `scan_source` on a copy (it deletes the Gradle wrapper, so build the copy
   with `./gradlew -p <copy>`)
3. `scan_binary`

Tags: a session here cannot push tags (403 from the proxy). The owner
creates the tag in GitHub's release form, with the target set to the release
commit, not main's tip.

Both scans are scripted in `scripts/fdroid/` (run with fdroidserver from PyPI
in a venv, `python -I`). `fdroid lint` needs fdroiddata's
`config/categories.yml`; strip it to the names (the icons it points to are
not needed and their absence crashes lint).

Store text and screenshots are in `fastlane/metadata/android/en-US/`.

## Unreleased on main (the next release)

**Waiting on its own branch: `feature/freshrss-home-http`** (Szept 641, GitHub
#30; 11 December 2026). Plain http for a FreshRSS server at a home address,
with a warning; cleartext allowed in network_security_config and enforced in
the app (plainHttpOnlyAtHome, webPageOverHttps). Full suite passed on the
branch. The owner's call: **merge only after 1.0.8 is tagged**, then build a
preview from it, test against an http FreshRSS at home (check Android's local
network permission first), and reply on #30 naming the version. Not on main
until then.

1.0.6 (build 7) went out on 22 November 2026: Play (live, confirmed on the
owner's Play-installed Sony Xperia), GitHub v1.0.6 (tag on 3a108b2), F-Droid
from the tag.

**1.0.7 released 29 November** (GitHub v1.0.7 on 0ad9174; Play approved and
rolling out the same evening; F-Droid from the tag). Left: the owner's Xperia
update check (Szept 491).

**On main for 1.0.8:** the startup profile (dfc378c; start-up 243 → 199 ms
median on the Pixel 10 Pro, Szept 451/177). Re-record it before a big
release: `./gradlew :app:generateBaselineProfile` on a phone, which only the
owner's laptop has; run by a Claude session there, which pushes a branch for
this side to check and fast-forward. 1.0.8's main item is the translations,
French in on 30 November (Szept 176); Weblate's Libre plan approved the same
day, to be connected later for review (Szept 215). What follows describes what went into 1.0.7. Every change is tested on the owner's Pixel:
In-app tab, one source out of full articles (database 32), category buttons
one at a time (GitHub #3), the launcher-page return and scroll sync, and the
fixes (Fade, [IMG], feed after Settings, Back to top in Mosaic, previous
article flash), and About's Contact us without its intro paragraph. The
candidate the owner tests until Friday is preview 89590d0. Play notes drafted in `changelogs/8.txt` (457 of 500
characters). F-Droid checks clean on main (25 November). Code freeze
Saturday evening; Sunday: Szept 490 (Claude: version 1.0.7 / code 8,
CHANGELOG section, GitHub text, signed AAB and APK) then 491 (owner: Play
upload, GitHub release, Xperia update check). After it is live: the "it's
out" line on GitHub #3 (Szept 503). Then 1.0.8 with the translations
(board 56).

The release signing files are not in the repo: the owner holds them (backup
checked, Szept 147) and hands `keystore.properties` and the `.p12` to a
session that builds a release.

**After releasing the translations:** remind the owner to email the user
in France who asked for them (his email of 27 October is in the hej@
inbox). He has agreed (28 October) to check the French: invite him to
Weblate once it is set up, and send him the French preview before 1.0.8
ships, so his corrections go into the release.

`CHANGELOG.md` "Unreleased" has the wording. Store changelogs go in
`fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`.

## Open items

- **Tablet screenshots:** the owner takes them on the Galaxy Tab S5e. Style
  them to match the phone set, upload to Play, and add them to fastlane as
  `tenInchScreenshots`.
- **Google's key-verification emails:** ask every few days whether they've
  arrived. No action needed.
- **Daily reminder:** routine `trig_012NELTGdde7wPutZFQxu25j`.
  Point it at the new session, and turn it off once both items above are done.
- **First user feedback (a reader, by email):** see ROADMAP.md, "From the first
  user email". Done: hide summaries and time format. Next in her order:
  - an in-app text size (needs design; cards are laid out for fixed text);
  - a new-article count in the top bar.

  Asking her permission to be named in a Thanks section is the owner's
  decision. Don't do it unprompted.
- **Material 3 Expressive:** wait until `material3` 1.5.0 is stable. It was
  at beta01 on 7 Oct.
- **Roadmap:** ROADMAP.md, "After the stores" has the order. Auto-scroll is
  wanted soon.

## Weblate (set up 8 November 2026)

hosted.weblate.org/projects/whisper - one component, App (strings.xml, all
plurals included; the Plurals component and plurals.xml went on 16 November),
base file read-only there, French added 16 November, project **locked** until
Claude's translations land; Libre hosting **approved 30 November 2026** (Szept 215 has the steps: reset its 2 old French commits, read the session branch until 1.0.8 is on main, suggestions only). Weblate cannot push to
GitHub yet (no push URL), on purpose. See ROADMAP *Translations* for what to
do when unlocking. A string a person corrects on Weblate is never
overwritten by Claude.
