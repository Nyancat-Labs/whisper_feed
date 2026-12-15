# ADB plan: memory comparison, d702466 vs 961098f (Szept 814, for #801)

One-off measurement on the OnePlus 6, written to run unattended through the
rig watcher (docs/RIG_WATCHER.md): one toolbox helper per command, through
the `rig` wrapper.

**The question:** 961098f's mid-sync peaks on 15 December were 688, 548 and
750 MB on small pulls. Is that a regression, or did denser sampling (about
four a second) catch spikes the earlier hand-sampled runs missed? Measure
both builds the same way on the same day.

APKs: d702466 on Szept #772, 961098f on #782 (release-signed, same database,
so installing either over the other keeps the data).

## Steps

Every helper runs with the run folder as its working directory (the `rig`
wrapper's job, with `--add-dir`), so the CSVs land there.

1. `rig StartRun memory-compare`, then `rig DeviceCheck`: expect 961098f.
2. **Heap dump first, only if #812 is answered Yes**, while 961098f is
   installed: see #812 and its comment 1026. If it needs root and the phone
   refuses, say so on #812 and carry on. Never swap in a debug build.
3. `rig InstallOver <d702466 apk>`, then `rig DeviceCheck`: expect d702466.
   `rig OpenApp` and let the first sync (a full re-read of every feed) finish.
   Don't measure it. Wait until Settings → Sync history shows it ended.
4. Three rounds on d702466: `rig MemRound d702466-1 240`, then `-2`, then
   `-3`. Each one restarts the app, waits 200 s, pulls to refresh, scrolls
   for 20 s and samples memory for 240 s. That's longer than the 120 s used
   on the morning of 15 December, because round 2 then outlasted the window.
   After each round, note from Sync history the new articles and MB of that
   pull.
5. `rig InstallOver <961098f apk>`, `rig DeviceCheck`: expect 961098f. Let its
   re-read finish, unmeasured, as in step 3.
6. Three rounds on 961098f: `rig MemRound 961098f-1 240`, `-2`, `-3`, noting
   the same.
7. Leave the phone on 961098f, the app closed.

## Report

On #801, and on #814 when it's closed, with results.md and the six CSVs
attached:

| Build | Round | New articles | MB | Peak | Native | Graphics | Java |
|---|---|---|---|---|---|---|---|

**Verdict:** regression if d702466 stays under about 450 MB and 961098f goes
over 600 MB. No regression if both builds are alike. Anything else: give
both sets and say so; the app session decides.

## Undo

`rig InstallOver <961098f apk>` if the run stopped on d702466. Nothing else
changes on the phone.
