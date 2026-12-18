# ADB plan: fast Doze check (any build, test phone, about an hour)

Added 18 December 2026 (owner: tests shouldn't wait for the night). Forces the
Doze states instead of waiting for them, so it can run straight after a
build is installed, at any time of day. It answers "does a scheduled sync start
and finish inside a Doze maintenance window?". The long idle run (Block N in a
build's plan, `rig ArmWatch`) still answers "how often does Android let it run?".
Background: docs/ADB_TESTING.md, "Fast Doze check".

Run in the build's run folder. Each step is one helper; nothing here outlives
the run. Forcing and undoing Doze are as proven on the rig's deep-Doze runs;
`DozeStep`, `SyncJobs` and `SyncJobRun` were tested with a stub adb only, so
this first real run also tests them: if one is refused or prints something unexpected, record
it and carry on with `rig DozeOff`.

## Block D – the forced Doze windows
- `rig DeviceCheck`. `rig PhoneQuiet`.
- D1. `rig DozeOn` (it turns the screen off itself). Expect `deep=IDLE` and both
  powered lines false. If a later step finds deep back at ACTIVE or INACTIVE,
  run `rig DozeOn` again and note it.
- D2. `rig SyncJobs`. Expect Whisper's WorkManager jobs listed; the sync is
  not ready while the phone is idle (Doze holding it back).
- D3. `rig DozeStep`, repeated until it says `deep=IDLE_MAINTENANCE` (a window
  is open). Note how many steps it took.
- D4. `rig SyncJobRun`, then poll Sync history every 30 s until the newest row
  isn't "running" (pull sync_log.xml, docs/ADB_TESTING.md "Writing a build's
  plan"). Expect: the row ends ok, or with its note ("left for next time"),
  never stuck; record its length and whether it says "foreground refused".
- D5. `rig DozeStep` until `deep=IDLE` again, then D3-D4 once more: a second window.
- D6. `rig DozeOff`, then `rig DozeState`: expect no longer IDLE, battery as
  before. Always run D6, even after a failure. `rig PhoneNormal`.

Report on the item: a table of the two windows (steps to open, sync length,
result, foreground refused or not) and any helper that didn't behave.
