# ADB test runbook (for a Claude session on the owner's laptop)

Purpose: run the repetitive parts of a preview build's checklist over ADB, so
the owner only does the steps that need a person or a day. Written for a Claude
Code session running locally on a Windows 11 laptop (PowerShell), with the
phone on wireless debugging. It does not need this repo checked out.

## Per build
This runbook is permanent; each preview gets its own plan,
`docs/ADB_PLAN_<hash>.md`, written by the cloud session with the preview.
Start each run with `git pull`, then read this file and the newest plan.
Compare Block B's numbers with the previous plan's report where one exists.

## Test rigs
- **Test phone (main rig, from 9 December 2026):** a dedicated older phone on
  Android 15 (API 35, no Google Play services), on a Linux machine over USB,
  always connected, on charge, screen on, portrait. Full automation allowed:
  no need to ask before deletes on this phone. Wiping Whisper's data
  (`pm clear`, uninstall) is allowed here too (the owner, 9 December 2026),
  but each time with a new yes from the owner, given to the session that runs it,
  and by hand: the unattended rig refuses `adb uninstall` (30 December 2026). It is
  for fresh-install checks such as the welcome screens. Wipe only at the end
  of a run, after Block B and any upgrade checks, and only with
  ANDROID_SERIAL pinned to this phone; then restore the backup so the next
  run starts from real-looking data. Uses
  a bash version of the helpers below with the same names (plus `StartRun
  <hash>`, `Restart`, `FeedLog`/`FeedLogStop`): `docs/adb/toolbox.sh` and
  `docs/adb/ui.py`, copied next to the rig's test clone (toolbox.sh expects
  ui.py beside it; the phone's serial goes in a local `device.env`, never
  committed). It builds each preview
  itself with `scripts/test-rig-build.sh` (pull, build, check the signature,
  `adb install -r`), signed with the repository's public test key
  (app/debug.keystore). The release key never goes on this machine: the
  script stops if it finds keystore.properties. Signing-related checks (the
  exact APK the owner installs, upgrades over Play builds) stay with the
  owner's phone.
- **Laptop + the owner's own phone (fallback):** Windows 11, PowerShell, the
  helpers below as written. The owner's real data: the ground rules below
  apply in full.

Plans (`ADB_PLAN_<hash>.md`) from 50ecf09 on are written for either rig: they
name helpers and a run folder (`run/<date>-<hash>`, outside the repo), not
PowerShell or Windows paths. Each rig maps those to its own.
Measurements (Block B) are compared within one phone only: each rig keeps
its own baseline.

## Ground rules
- Touch Whisper only. If a notification or another app appears on screen,
  ignore it and don't record it. Switch Do Not Disturb and Stay awake on with
  `PhoneQuiet` (Toolbox) at the start, and back with `PhoneNormal` at the end.
- This is the owner's real phone and real data. Before any step that deletes,
  name the source you will act on and wait for the owner's OK.
- On the owner's phone: never uninstall Whisper or clear its data. That
  wipes the owner's own reading and the database the upgrade test depends
  on. (Only the test phone may be wiped; see Test rigs.)
- Record results as PASS / FAIL with the evidence (the text you read, the
  file name of a screenshot). Don't mark a step PASS from a screenshot you
  could not read clearly; read the screen text (step "Read the screen") instead.
- Report back on the Szept build-test item (comment with the results). Keep
  personal details out of anything that may end up in the public repo.
- One Szept item per bug, filed once (11 December 2026). This session files
  an item for each failure or side finding, with source "ADB run <date> on
  <hash> (<step>)". Before filing, search Szept (list_reminders, project
  Whisper, status all) for the bug's key words and the step; if an item
  already covers it, comment on that item instead. The repo session does the
  same search before filing anything from a run's results. (The 9 December
  run was filed twice, once from each side: 694/697 and 695/698.)
- Writing a plan (18 December 2026, from the a8c5f85 rig nights):
  - Preview builds strip `Log.d/v/i` (app/proguard-rules.pro), so a step
    can't take an info line ("Recent match", "Mapped") from logcat as
    evidence. Use Sync history, or a `Log.w` line. The info lines stay
    stripped: they carry feed addresses.
  - The headless rig session can't run `systemd-run` or `systemctl`. An
    overnight watch is `rig ArmWatch <name> <until HH:MM>` in the evening
    job and `rig StopWatch <name>` in the morning job (Szept 868; see
    RIG_WATCHER.md, "Night watches").
  - Before posting a `rig-run` job: `python3 -I docs/adb/plancheck.py
    docs/ADB_PLAN_<hash>.md [blocks]` must print 0 problems. It lists every
    command the rig would refuse, and any step that must outlive the run
    without saying `rig ArmWatch`.

## Setup
Package of preview builds: `com.nyancatlabs.whisper.dev`. Store with `$P`.

```powershell
$P = "com.nyancatlabs.whisper.dev"
New-Item -ItemType Directory -Force C:\whisper-test\run | Out-Null
Set-Location C:\whisper-test\run
adb devices          # expect one device "device"; if none, pair first:
# Phone: Developer options > Wireless debugging > Pair device with pairing code
# adb pair <ip>:<pairing port>   (enter the 6-digit code)
# adb connect <ip>:<port shown on the Wireless debugging screen>
adb shell dumpsys package $P | Select-String versionName   # note the build hash
```

## Toolbox
```powershell
# Screenshot (look at it, keep it)
function Shot($name) { adb exec-out screencap -p > "$name.png" }

# Read the screen: every visible text, one per line
function Texts {
  adb shell uiautomator dump /sdcard/ui.xml | Out-Null
  adb pull /sdcard/ui.xml ui.xml | Out-Null
  ([xml](Get-Content ui.xml -Raw)).SelectNodes("//node") |
    ForEach-Object { $_.text; $_.'content-desc' } | Where-Object { $_ }
}

# Tap the first element whose text or description matches
function TapText($t) {
  adb shell uiautomator dump /sdcard/ui.xml | Out-Null
  adb pull /sdcard/ui.xml ui.xml | Out-Null
  $n = ([xml](Get-Content ui.xml -Raw)).SelectNodes("//node") |
    Where-Object { $_.text -eq $t -or $_.'content-desc' -eq $t } | Select-Object -First 1
  if (-not $n) { "NOT FOUND: $t"; return }
  $b = [regex]::Matches($n.bounds, '\d+') | ForEach-Object { [int]$_.Value }
  adb shell input tap ([int](($b[0]+$b[2])/2)) ([int](($b[1]+$b[3])/2))
}

# App language (Android 13+): pt-BR, it, uk, ru, pl, fr, es, pt-PT, de; "" = system
function Lang($tag) { adb shell cmd locale set-app-locales $P --locales $tag }

# Text size: 1.0 normal, 1.15 one step up
function FontScale($s) { adb shell settings put system font_scale $s }

# Open the app / go home / the launcher page (swipe right from home)
# am start, not monkey: monkey turns auto-rotate back on (12 December 2026).
function OpenApp { adb shell am start -n $P/com.saulhdev.feeder.MainActivity | Out-Null }
function Home { adb shell input keyevent KEYCODE_HOME }
# One Home can leave Whisper's page open (Szept 990); a swipe there puts a card away.
# The page's window is told by its owner, Whisper's uid: its title may be the launcher's (Szept 1014).
function OnPanel {
  $uid = [regex]::Match((adb shell pm list packages -U $P | Out-String), "package:$([regex]::Escape($P)) uid:(\d+)").Groups[1].Value
  $all = adb shell dumpsys window | Out-String
  $id = [regex]::Match($all, 'mCurrentFocus=Window\{([0-9a-f]+)').Groups[1].Value
  if (-not $uid -or -not $id) { return $false }
  $w = [regex]::Match($all, "(?s)Window #\d+ Window\{$id .*?(?=Window #\d+ Window\{|\z)").Value
  ($w -match "mOwnerUid=$uid\b") -and ($w -match ' ty=DRAWN_APPLICATION ')
}
function LauncherPage {
  Home; Start-Sleep 1
  if (OnPanel) { Home; Start-Sleep 1 }
  if (OnPanel) { "the page doesn't close with Home: no swipe"; return }
  adb shell input swipe 100 1200 900 1200 300
}

# The preview APK for a build, wherever the owner downloaded it from the
# Claude app: the run folder, the laptop's Downloads, or the phone's Download
# folder (pulled over ADB). Copies it into the run folder and returns its path.
function FindApk($hash) {
  $name = "Whisper_*-${hash}_preview.apk"
  foreach ($dir in "C:\whisper-test\run", "$env:USERPROFILE\Downloads") {
    $f = Get-ChildItem $dir -Filter $name -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($f) { Copy-Item $f.FullName C:\whisper-test\run -Force; return "C:\whisper-test\run\" + $f.Name }
  }
  $onPhone = (adb shell "ls /sdcard/Download/Whisper_*-${hash}_preview.apk 2>/dev/null" | Select-Object -First 1)
  if ($onPhone) { $onPhone = $onPhone.Trim(); adb pull $onPhone C:\whisper-test\run\ | Out-Null
                  return "C:\whisper-test\run\" + (Split-Path $onPhone -Leaf) }
  "NOT FOUND: ask the owner to tap download on the APK in the Claude app (phone or laptop)"
}
# Install over the old build, keeping the data:  adb install -r (FindApk <hash>)

# Landscape and back. `settings put system user_rotation` is ignored on
# newer Android (found 9 December 2026); `wm user-rotation` works.
# Both switch auto-rotate off and stay locked (Portrait used to free the
# rotation at once, so a phone on its side went back to landscape).
# PhoneNormal gives auto-rotate back.
function Landscape { adb shell settings put system accelerometer_rotation 0; adb shell wm user-rotation lock 1 }
function Portrait  { adb shell settings put system accelerometer_rotation 0; adb shell wm user-rotation lock 0 }

# Do Not Disturb and Stay awake for the run, and back afterwards.
# PhoneQuiet notes the phone's own values first; PhoneNormal puts them back.
function PhoneQuiet {
  $script:ZenBefore  = (adb shell settings get global zen_mode).Trim()
  $script:StayBefore = (adb shell settings get global stay_on_while_plugged_in).Trim()
  $script:RotBefore  = (adb shell settings get system accelerometer_rotation).Trim()
  adb shell cmd notification set_dnd priority      # DND on, priority only
  adb shell svc power stayon true                  # screen stays on while charging
  "zen_mode now: " + (adb shell settings get global zen_mode)   # expect 1
}
function PhoneNormal {
  if ($script:ZenBefore -eq "0") { adb shell cmd notification set_dnd off }
  adb shell settings put global stay_on_while_plugged_in $script:StayBefore
  adb shell wm user-rotation free
  if ($script:RotBefore) { adb shell settings put system accelerometer_rotation $script:RotBefore }
  "zen_mode: " + (adb shell settings get global zen_mode) + ", stay_on: " + (adb shell settings get global stay_on_while_plugged_in)
}
# If set_dnd is refused on this Android version, ask the owner to switch DND on by hand.

# Logs the feed writes while it loads (keep running during sync tests)
# adb logcat -c; adb logcat -s FeedTrace ReadGate > feedtrace.txt   (Ctrl+C to stop)
```

Diagnostics report: in the app, Settings > Help > Report a problem > Export
diagnostics. Then pull the newest one:
```powershell
function PullDiag {
  $f = (adb shell "ls -t /sdcard/Download/whisper-diagnostics-*.txt" | Select-Object -First 1).Trim()
  adb pull $f . ; Split-Path $f -Leaf
}
# Useful lines: Select-String "^Articles stored:|^Unread \(sources on\)|^Bookmarked|unsaved" <file>
```

After every language change, force a fresh start so every screen picks it up:
`adb shell am force-stop $P; OpenApp`.

## How to check a language
For each language: `Lang <tag>`, restart the app, then visit the screens the
checklist names. On each screen run `Texts` and `Shot <lang>-<screen>`.
- FAIL if any expected word is missing, any English is left on a translated
  screen (product names like Whisper, RSS and source names are fine), or any
  label ends in "…".
- The checklist's "You should see" words are the expected texts; compare the
  `Texts` output to them exactly.
- Finish with `Lang ""` (back to the phone's language) and `FontScale 1.0`.

## The feed-loading checks (Szept 671)
Run `adb logcat -s FeedTrace ReadGate` to a file while you:
1. Pull to refresh; while "Updating…" shows, tap each category chip in turn
   and `Shot chip-<name>` about one second after each tap. FAIL if a card's
   category label (the capitals before the source name) doesn't match the chip.
2. Still syncing: Sources > delete one small source (owner names it), add it
   back from the library, return to the feed. `Shot` every second for 10 s.
   FAIL on an empty feed or "Nothing came back".
Attach the FeedTrace lines from that minute to the report: they show how many
times a second the feed reloaded.

## Fast Doze check (test phone; 18 December 2026, reworked 19 December)
Forces the Doze states instead of waiting for them, so a build's check doesn't
need a night. It answers "does a scheduled sync start and finish inside a Doze
maintenance window, and is the window long enough?"; the long idle run below
still answers "how often does Android let it run?". The steps are a plan the
rig can run: docs/ADB_PLAN_fast-doze.md, Block D.
- A periodic WorkManager sync can't be fired early: `cmd jobscheduler run -f`
  only re-registers it (Szept 870). So the check waits until the sync is due
  (`rig SyncDue`), forces Doze (`rig DozeOn`), opens a window (`rig DozeStep`)
  and times it (`rig DozeWindow`), and JobScheduler runs the sync by itself.
- On SDK 35 WorkManager's jobs are listed as `JOB androidx.work.systemjobscheduler:u0a…/<id>`;
  `rig SyncJobs` / `SyncDue` read both that and the older `JOB #u0a…/<id>` form
  (docs/adb/jobs.py).
- #870 measured a forced window at about a minute, against a sync of about
  90 s: the plan records both, and how a sync that outlasts its window ends.
- Always finish with `rig DozeOff`.
- **A night on battery without forcing anything** (owner, 23 December 2026):
  on the charger the phone never enters deep Doze (f85d4c7's night was ACTIVE
  throughout). `rig OnBattery` turns the screen off and runs `dumpsys battery
  unplug`: the phone stays on USB, so it doesn't run flat, but Android
  treats it as unplugged and enters Doze by itself, with no `force-idle`.
  Arm the night watch after it; `rig OnCharger` (battery reset) ends it, and
  `rig DozeOff` also resets the battery. Leave the phone still: movement
  wakes it out of deep Doze. First used in docs/ADB_PLAN_202252a.md.

## Overnight sync check (test phone, screen locked)
Does Android let Whisper's background sync run overnight, or postpone it
(Doze, app standby)? Answered from system logs over ADB, which work on a
locked phone: no unlocking, no owner in the morning.
- Evening: `PhoneNormal` (screen may sleep), note the time, then start a log:
  `adb logcat -v time -s WM-WorkerWrapper WM-SystemJobService FeedTrace > night.txt &`
  (the system ring buffer may roll over by morning; the file does not).
  FeedTrace lines appear only with Debugging on (Settings); WorkManager's
  own lines may be stripped from release-style builds, so the jobscheduler
  output below is the main evidence.
- Morning:
  - `adb shell dumpsys jobscheduler com.nyancatlabs.whisper.dev`: the job's
    last runs and, if it waited, why (idle, battery, network).
  - `adb shell am get-standby-bucket com.nyancatlabs.whisper.dev`: 10 active,
    20 working set, 30 frequent, 40 rare, 45 restricted. Rare or restricted
    explains long gaps.
  - `adb shell dumpsys deviceidle | grep -i state`: confirms the phone was in Doze.
  - Stop the log and list the sync starts in night.txt with their times.
- Expect: syncs at the interval set in Settings (default every hour; note
  what the phone has), bunched into Doze's maintenance windows, so gaps of
  a few hours in deep sleep are normal. None at all overnight means the sync
  is being postponed.
  Report the times, the bucket and the gaps.
- On USB power the phone barely enters deep sleep, so a quiet night here
  proves less than one on battery (Szept 793); report which it was.
- The in-app Diagnostics export needs the screen unlocked; it's an extra,
  not the evidence.

## Writing a build's plan (repo session)
Lessons from the 961098f run (Szept 792, 793), for every ADB_PLAN_<hash>.md:
- Quote what the app says, from the strings file or the code that builds the
  line, never from memory. 961098f's plan expected "match read nothing, all
  matched" (the app says "match read 0–1 items in 1 page") and a "Choose a
  folder" button (the app says "Choose where backups go"); both steps passed
  but read as failures.
- "Wait until the sync is done" means poll: read Sync history (or WorkManager)
  until no row says "running". A fixed wait isn't enough.
- Sync history can be read without unlocking the phone (preview build, rig
  phone with root): `adb root`, then `adb pull
  /data/data/com.nyancatlabs.whisper.dev/shared_prefs/sync_log.xml`.
- After a diagnostics export, opening the app comes back to the Report page:
  normal Android (the task resumes where it was left), not a bug. Start with
  `am start -S` (stops the app first) or press Home, then open the feed.
- A Pixel block run by the laptop session with the owner uses the trimmed
  order agreed on 14 December (Szept 771), not the full list.
- On USB power a phone barely enters deep sleep, so the rig's overnight
  check proves less than the owner's phone on battery; say so in the plan
  next to that step.
- Install line (from the build after a8c5f85, Szept 864): "`FetchApk <card>
  <hash>` in the run folder, then `InstallOver` the path it prints". The
  rig can't install from a card attachment any other way (#830 stopped there
  on 16 December).
- From the 6513aec run (Szept 883, 21 December): a link's text isn't the
  screen it opens. The What's new card's link says "All changes"; the screen
  it opens is titled "Changelog", with "Coming in the next release" on a
  preview. Quote the screen's own title string for "you should see".
- Whether a build can be profiled: on Android 15 `dumpsys package` doesn't
  list `profileable`, so grepping for it proves nothing (6513aec A8). Use
  `getprop ro.build.type` (`userdebug`: any app can be profiled, as on the
  OnePlus 6) or the profile itself: a heapprofd trace that records is the
  proof (#886).

## What stays with the owner
Steps that need a day, the real network, or a person's judgement: the
24-hour purge, notifications arriving, smoothness of scrolling, a day of
ordinary use. Leave those unticked and list them in the report.
