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

Run in the build's run folder, at least 2 hours after the last scheduled sync
(the sync interval on the test phone; Sync history shows the last one). Each
step is one helper; nothing here outlives the run.

## Block D – a sync inside forced Doze windows
- `rig DeviceCheck`. `rig PhoneQuiet`. `rig SyncJobs`: note the sync job (the one
  that needs CONNECTIVITY) and what it waits on.
- D1. `rig SyncDue`, every 5 minutes, until it says "sync job due" (up to 2
  hours; if it never does, record what it waits on and skip to D6).
- D2. `rig DozeOn`. Expect `deep=IDLE` and both powered lines false.
  `rig SyncJobs`: the sync now waits on Doze only. If a later step finds deep
  back at ACTIVE or INACTIVE, run `rig DozeOn` again and note it.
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
