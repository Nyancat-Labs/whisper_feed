# Device test plan: native heap profile across a pull (Szept 188)

A one-off rig job, not a build round. For the rig (docs/ADB_TESTING.md,
"Test rigs"): `git pull`, read the runbook, then this file. Output to the
rig's `run/<date>-heap-profile` folder, never inside the repo.

**Why.** Every recent build peaks at 650-870 MB PSS for a few seconds
during a full pull on the OnePlus (#801, #812), almost all of it native
heap, and the Java heap dump couldn't name it (bitmaps 47.6 MB of 579 MB
native; the dump may also have missed the spike itself). A heapprofd
profile records which native code held the memory, dumped every 2 s, so
the peak can be named and then fixed.

**Build.** Whatever preview is on the phone (961098f on Wednesday daytime,
after #813 and #819); write its versionName down. Don't install another.
Package `com.nyancatlabs.whisper.dev`. Test phone only.

## Before you start
- The #813 Doze night is undone (`dumpsys deviceidle` not forced,
  `dumpsys battery` not unplugged) and #819 has finished.
- `DeviceCheck`. Crash watch in its own window. `PhoneQuiet`. On the
  charger, on Wi-Fi, signed in to the test FreshRSS account.
- Can it be profiled? `adb shell getprop ro.build.type`. heapprofd can
  profile any app on a `userdebug` or `eng` build; on a `user` build only a
  profileable app (preview builds after a8c5f85). On a `user` build don't
  rely on `dumpsys package` (Android 15 doesn't list profileable, 6513aec
  A8): run Block H, and if heapprofd records nothing, stop and report "needs
  a profileable build".
- The summary script needs the `perfetto` Python package: in the run
  folder, `python3 -m venv pfv && pfv/bin/pip install perfetto` (only if
  the job's item says the owner agreed; it fetches trace_processor on
  first use). Undo: delete the run folder's `pfv`.

## Block H – the profile (about 15 min)
H1. As MemRound does: `Restart`, then wait 200 s so the feeds are due.

H2. Start the profile and the PSS sampling together:
```
adb shell "perfetto --txt -c - -o /data/misc/perfetto-traces/whisper-heap.pftrace" \
  < docs/adb/heapprofd.cfg > perfetto.log 2>&1 &
MemSample 240 mem.csv &   # 4 minutes, as in MemRound
sleep 5
```
H3. `PullRefresh`, then `ScrollFor 20`. Leave it until the sync has ended
(Sync history not "running") or the 4 minutes of the profile are up.
Stop MemSample.

H4. `adb pull /data/misc/perfetto-traces/whisper-heap.pftrace .` (if the
pull is refused, `adb shell cat /data/misc/perfetto-traces/whisper-heap.pftrace
> whisper-heap.pftrace`). Then:
```
pfv/bin/python -I docs/adb/heap_summary.py whisper-heap.pftrace > heap-summary.txt
MemPeak mem.csv
```
On the rig (no AVX2, so the package's trace_processor won't start; Szept
848): run Perfetto's android-arm64 trace_processor_shell, the same version
as the package, on the phone from /data/local/tmp with the trace loaded and
`--httpd --http-port 9001` (older builds: `server http --port 9001`),
`adb forward tcp:9001 tcp:9001`, then `heap_summary.py --addr
localhost:9001` instead of the file name, once per trace. As #833/#847 did.
Expect: "Trace health: no problems recorded" (if not, write down what it
says), a held total at each dump, a peak, the top stacks and a by-library
table. Both started together, so the profile's peak (seconds from its
first dump, about 2 s in) should fall within a few seconds of MemPeak's.
Compare the heap's peak with MemPeak's native figure (heapprofd samples, so
within a few percent; much lower means the spike isn't malloc: say so).

H5. Repeat H1-H4 once (heap-summary-2.txt), so one odd pull isn't taken
for the pattern.

`PhoneNormal`, then delete the trace on the phone:
`adb shell rm /data/misc/perfetto-traces/whisper-heap.pftrace`.

## Report
On the job's item and on #188: build, ro.build.type, both peaks (heapprofd
and MemPeak), and the top five stacks and the by-library table from each
summary, pasted as text (function and library names only: no addresses or
data). results.md and both summaries attached to the job's item. Keep the
.pftrace files in the run folder for a later look. No fixes; the app
session reads the stacks and fixes in code.
