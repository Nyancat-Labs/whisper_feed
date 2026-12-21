# ADB plan: fast Doze check (any build, test phone)

Added 18 December 2026 (owner: tests shouldn't wait for the night); reworked 19
December after its first run (Szept 870). It forces the Doze states instead of
waiting for them, so a build's check doesn't need a night. It answers "does a
scheduled sync start and finish inside a Doze maintenance window, and is the
window long enough?". The long idle run (`rig ArmWatch`) still answers "how
often does Android let it run?". Background: docs/ADB_TESTING.md, "Fast Doze
check".

What #870 found: a periodic WorkManager sync can't be fired early (`cmd
jobscheduler run -f` only re-registers it), so this check waits until the sync
is due and lets JobScheduler run it inside a window by itself. A forced window
lasted about a minute; a sync takes about 90 s: measure both.

Run in the build's run folder. Post the job for about 2 hours after the last
sync (the test phone's sync interval), so the sync is due or nearly due when it
starts. Each
step is one helper; nothing here outlives the run.

## Block D – a sync inside forced Doze windows
- `rig DeviceCheck`. `rig PhoneQuiet`. `rig SyncJobs`: note the sync job (the one
  that needs CONNECTIVITY) and what it waits on.
- D1. `rig SyncDue`: it says in how many minutes the sync is due. If more than
  45 (a rig run has 90), record it, skip to D6 and say on the item when it
  will be, so the job can be re-posted. If it says "sync job due" already,
  the awake phone has just run it or is about to: record that, skip to D6
  and say when the next one is due.
- D2. `rig SyncDozeAhead 3`, again each time it exits 1 ("call again"), until it
  exits 0. It forces Doze 3 minutes before the sync is due, then waits until
  it is due (21 December, Szept 915: on an awake phone the sync runs the
  second it falls due, so waiting for "due" and then forcing Doze never
  catches it). Expect `deep=IDLE`, both powered lines false, and its last
  line "sync job due". Then `rig SyncJobs`: TIMING_DELAY is met and the sync
  waits only on CONNECTIVITY (Doze cuts the network, so on SDK 35 it shows
  as that rather than a Doze constraint; Szept 920). If a
  later step finds deep back at ACTIVE or INACTIVE, run `rig DozeOn` again
  and note it. If the sync ran before Doze held it, record its start time
  and go to D6.
- D3. `rig DozeStep` until it says `deep=IDLE_MAINTENANCE`, then at once
  `rig DozeWindow`: it prints when the window closed and how long it lasted.
- D4. Pull Sync history (docs/ADB_TESTING.md "Writing a build's plan"). Record
  the newest scheduled row: start time against the window's, length, result,
  and whether it says "foreground refused" or "phone asleep". Expect the sync
  to start inside the window. If it was still running when the window closed,
  say how it ended: finished in the next window, stopped with its note, or
  stuck "running" (a failure).
- D5. If the sync didn't finish: `rig DozeStep` to the next window and
  `rig DozeWindow` again (up to 3 windows), then D4 again.
- D6. `rig DozeOff`, then `rig DozeState`: expect no longer IDLE, battery as
  before. Always run D6, even after a failure. `rig PhoneNormal`.

Report on the item: a table of the windows (opened, length) and the sync
(start, length, result, foreground refused or not, windows needed), and any
helper that didn't behave.
