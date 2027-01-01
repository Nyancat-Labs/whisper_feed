# Whisper ADB toolbox: bash version of the helpers in docs/ADB_TESTING.md (same names)
# Use: source <rig>/toolbox.sh, then StartRun <hash> before a test run.
# Rig layout: <rig>/toolbox.sh, <rig>/ui.py, <rig>/whisper_feed (test clone), <rig>/run/
# Optional <rig>/device.env (local, never committed): export ANDROID_SERIAL=<serial>
# pins the toolbox to the test phone, so no other phone on the same machine is touched;
# export SZEPT_API=http://<host>:<port> lets FetchApk download a build card's APK.

_TB="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"    # this file's folder: docs/adb in the clone
WT="${WHISPER_RIG:-$_TB}"
[ -f "$WT/device.env" ] && . "$WT/device.env"
P=com.nyancatlabs.whisper.dev           # preview builds
_ui() { python3 -I "$WT/ui.py" "$@"; }
_dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null && adb pull /sdcard/ui.xml ui.xml >/dev/null; }

# New run: newest plan from GitHub, a dated folder for this build, work from there
StartRun() {
  [ -z "$1" ] && { echo "usage: StartRun <build hash>"; return 1; }
  # fetch + merge, not pull: pull failed on the rig with "Cannot fast-forward to multiple branches" (Szept 874)
  git -C "$WT/whisper_feed" fetch -q origin main || return 1
  git -C "$WT/whisper_feed" merge -q --ff-only origin/main || return 1
  local d="$WT/run/$(date +%F)-$1"; mkdir -p "$d" && cd "$d" || return 1
  echo "Run folder: $d"
  ls -t "$WT/whisper_feed/docs"/ADB_PLAN_*.md | head -1 | sed 's/^/Newest plan: /'
  adb shell dumpsys package $P | grep -m1 versionName
}

Shot()  { adb exec-out screencap -p > "$1.png" && echo "$1.png"; }    # screenshot (look at it, keep it)
Texts() { _dump && _ui texts ui.xml; }                                  # every visible text, one per line
TapText() {                                                             # tap first element whose text/description matches
  _dump || return 1
  local xy; xy=$(_ui find ui.xml "$1") || { echo "NOT FOUND: $1"; return 1; }
  adb shell input tap $xy
}
Lang()      { adb shell cmd locale set-app-locales $P --locales "$1"; }   # pt-BR it uk ru pl fr es pt-PT de; "" = system
FontScale() { adb shell settings put system font_scale "$1"; }            # 1.0 normal, 1.15 one step up
# am start, not monkey: monkey turns auto-rotate back on (OnePlus 6 rig, 12 December 2026).
OpenApp()   { adb shell am start -n $P/com.saulhdev.feeder.MainActivity >/dev/null 2>&1; }
Home()      { adb shell input keyevent KEYCODE_HOME; }
# Whisper's windows on the launcher: one line each, " (in front)" after the one that
# has the focus. Told by their owner (Whisper's uid) and their type, which nothing
# else of Whisper has, never by the title: that is the launcher's own when the
# launcher was already on screen as it asked for the page (Szept 1014).
_panels() {
  local u; u=$(adb shell pm list packages -U $P | tr -d '\r' | sed -n "s/^package:$P uid:\([0-9]*\).*/\1/p")
  [ -n "$u" ] || { echo "$P isn't installed" >&2; return 1; }
  adb shell dumpsys window | tr -d '\r' | awk -v u="$u" '
    match($0, /mCurrentFocus=Window\{[0-9a-f]+/) { f = substr($0, RSTART + 21, RLENGTH - 21) }
    /^ *Window #[0-9]+ Window\{/ { w = $3; sub(/.*\{/, "", w); if (!(w in line)) { line[w] = $0; ids[++n] = w }; next }
    match($0, /mOwnerUid=[0-9]+/) { if (w != "") owner[w] = substr($0, RSTART + 10, RLENGTH - 10) }
    / ty=(DRAWN_APPLICATION|4) / { if (w != "") panel[w] = 1 }
    END { for (i = 1; i <= n; i++) if (owner[ids[i]] == u && panel[ids[i]]) print line[ids[i]] (ids[i] == f ? " (in front)" : "") }'
}
# Is Whisper's launcher page open and in front?
_onpanel() { _panels | grep -q '(in front)$'; }
# To the launcher, then swipe its page in. One Home can leave the page open (seen
# after an article opened from it, Szept 990); a swipe there puts a card away.
LauncherPage() {
  Home; sleep 1
  if _onpanel; then echo "the page was still open: Home once more"; Home; sleep 1; fi
  if _onpanel; then echo "the page doesn't close with Home: no swipe"; return 1; fi
  adb shell input swipe 100 1200 900 1200 300
}
Restart()   { adb shell am force-stop $P; OpenApp; }                      # after every language change

# Rotation, by command (added with the runbook's PowerShell versions)
# Both switch auto-rotate off and stay locked: Portrait used to free the
# rotation straight after locking it, so a phone lying on its side went back
# to landscape. PhoneNormal gives auto-rotate back.
Landscape() { adb shell settings put system accelerometer_rotation 0; adb shell wm user-rotation lock 1; }
Portrait()  { adb shell settings put system accelerometer_rotation 0; adb shell wm user-rotation lock 0; }

# A folding phone, imitated by another screen size (1 January 2027). A change of size
# is what folding does to an app: Android builds the screen anew. The hinge itself and
# the half-open postures can't be imitated. Always end with FoldReset.
FoldClosed() { adb shell wm size 1080x2424; adb shell wm density 420; }   # outer screen, 411 dp wide
FoldOpen()   { adb shell wm size 2076x2152; adb shell wm density 390; }   # inner screen, nearly square, 852 dp wide
FoldWide()   { adb shell wm size 2208x1840; adb shell wm density 420; }   # inner screen, 4:3, 841 dp wide
FoldReset()  { adb shell wm size reset; adb shell wm density reset; adb shell wm size; adb shell wm density; }

# Android closing the app in the background to free memory: the task and its saved state
# stay, unlike with force-stop. Says whether the process really went. Not by way of Home:
# a launcher in front holds Whisper's page, and Android then never closes it. Android's
# Settings goes in front instead, and a running sync is waited for (3 minutes at most).
KillInBack() {
  local a b i; a=$(adb shell pidof $P | tr -d '\r')
  adb shell am start -a android.settings.SETTINGS >/dev/null 2>&1; sleep 5
  for i in $(seq 18); do
    adb shell dumpsys activity services $P | grep -q 'ServiceRecord.*SystemForegroundService' || break
    [ "$i" = 1 ] && echo "a sync is running: waiting"
    sleep 10
  done
  adb shell am kill $P; sleep 2; b=$(adb shell pidof $P | tr -d '\r')
  [ -n "$a" ] && [ "$a" != "$b" ] && echo "gone (was $a, now ${b:-none})" || { echo "NOT killed (was ${a:-none}, now ${b:-none})"; return 1; }
}
# Everything on the screen that can be tapped: has it words for a screen reader, is it 48 dp?
LabelCheck() {
  local d; d=$(adb shell wm density | tr -d '\r' | tail -1 | grep -o '[0-9]*$')
  _dump && _ui labels ui.xml "$d"
}

# Do Not Disturb and Stay awake for the run, and back afterwards.
# PhoneQuiet notes the phone's own values first, in phone-before.env in the run
# folder (each rig call is a new shell, so shell variables were lost: Szept 870);
# PhoneNormal puts them back. A second PhoneQuiet keeps the first values.
PhoneQuiet() {
  if [ ! -s phone-before.env ]; then
    printf '_ZEN=%s\n_STAY=%s\n_ROT=%s\n' \
      "$(adb shell settings get global zen_mode | tr -d '\r')" \
      "$(adb shell settings get global stay_on_while_plugged_in | tr -d '\r')" \
      "$(adb shell settings get system accelerometer_rotation | tr -d '\r')" > phone-before.env
  fi
  cat phone-before.env | paste -sd' ' | sed 's/^/before: /'
  adb shell cmd notification set_dnd priority      # DND on, priority only
  adb shell svc power stayon true                  # screen stays on while charging
  echo "zen_mode now: $(adb shell settings get global zen_mode)"   # expect 1
}
PhoneNormal() {
  local _ZEN _STAY _ROT
  [ -s phone-before.env ] && . ./phone-before.env || echo "no phone-before.env here: rotation freed, the rest left as it is"
  [ "$_ZEN" = "0" ] && adb shell cmd notification set_dnd off
  [ -n "$_STAY" ] && adb shell settings put global stay_on_while_plugged_in "$_STAY"
  adb shell wm user-rotation free
  [ -n "$_ROT" ] && adb shell settings put system accelerometer_rotation "$_ROT"
  echo "zen_mode: $(adb shell settings get global zen_mode), stay_on: $(adb shell settings get global stay_on_while_plugged_in)"
  [ -s phone-before.env ] && mv -f phone-before.env phone-before.done
}

# Newest diagnostics report (Settings > Help > Report a problem > Export diagnostics)
PullDiag() {
  local f; f=$(adb shell 'ls -t /sdcard/Download/whisper-diagnostics-*.txt' | head -1 | tr -d '\r')
  [ -z "$f" ] && { echo "no diagnostics file"; return 1; }
  adb pull "$f" . >/dev/null && basename "$f"
}
# Useful lines: grep -E '^Articles stored:|^Unread \(sources on\)|^Bookmarked|unsaved' <file>

# Feed logs while loading: FeedLog (starts in background), FeedLogStop
FeedLog()     { adb logcat -c; adb logcat -s FeedTrace ReadGate > feedtrace.txt & _FL=$!; echo "logging to feedtrace.txt"; }
FeedLogStop() { [ -n "$_FL" ] && kill $_FL && unset _FL; }

# --- For unattended runs (rig watcher, docs/RIG_WATCHER.md): one helper per call ---

# Device check: adb state, Android SDK level, installed Whisper version
DeviceCheck() {
  echo "adb: $(adb get-state 2>&1)"
  echo "sdk: $(adb shell getprop ro.build.version.sdk | tr -d '\r')"
  adb shell dumpsys package $P | grep -m1 versionName | sed 's/^ *//'
}

# Install an APK over what is there, data kept; -d allows an older build back
InstallOver() { [ -f "$1" ] || { echo "no file: $1"; return 1; }; adb install -r -d "$1"; }

# FetchApk <card> [hash]: get the build card's APK into the current (run) folder and print its path (17 Dec 2026, Szept 859).
# Order: an APK already here -> the card's file on Szept (GET /api/reminders/<card>/files, then /api/files/<id>) -> the phone's /sdcard/Download.
# Szept's local address comes from SZEPT_API in device.env (never in the repo); without it the Szept step is skipped.
# Every copy must start with "PK" (a real zip), so a "Not Found" page is never taken for an APK. Then: rig InstallOver <path>.
_isapk() { [ -s "$1" ] && [ "$(head -c2 "$1")" = "PK" ]; }
FetchApk() {
  local card="$1" hash="${2:-}" f name id size url S="${SZEPT_API:-}"
  [ -n "$card" ] || { echo "usage: FetchApk <card> [hash]"; return 2; }
  for f in ./*${hash}*.apk; do _isapk "$f" && { echo "already here: $f"; return 0; }; done
  if [ -z "$S" ]; then echo "SZEPT_API not set in device.env: skipping Szept"; else
  read -r id size name < <(curl -s "$S/api/reminders/$card/files" | python3 -I -c '
import json,sys,os
h=sys.argv[1]
try: fs=json.load(sys.stdin)
except Exception: fs=[]
fs=[f for f in fs if isinstance(f,dict) and str(f.get("name","")).lower().endswith(".apk") and h in f.get("name","")]
if fs: f=fs[-1]; print(f["id"], f["size"], os.path.basename(f["name"]).replace(" ","_"))' "$hash")
  if [ -n "$id" ]; then
    curl -s -o "./$name.part" "$S/api/files/$id"
    if _isapk "./$name.part" && [ "$(stat -c %s "./$name.part")" = "$size" ]; then mv -f "./$name.part" "./$name"; echo "from Szept #$card (file $id): ./$name"; return 0; fi
    echo "Szept file $id on #$card did not download cleanly (left ./$name.part)"
  else
    echo "no .apk${hash:+ with $hash} on Szept #$card"
  fi
  fi
  f=$(adb shell "ls /sdcard/Download/*${hash}*.apk 2>/dev/null" | tr -d '\r' | tail -1)
  if [ -n "$f" ]; then adb pull "$f" . >/dev/null && _isapk "./$(basename "$f")" && { echo "from the phone: ./$(basename "$f")"; return 0; }; fi
  echo "no APK found: attach it to #$card or copy it into $(pwd)"; return 1
}

_size() { adb shell wm size | tail -1 | sed 's/.*: //;s/\r//'; }
# Pull to refresh on the feed, and scroll it for N seconds
PullRefresh() { local w h; IFS=x read w h <<<"$(_size)"; adb shell input swipe $((w/2)) $((h*25/100)) $((w/2)) $((h*70/100)) 400; }
ScrollFor() {
  local w h end=$((SECONDS+${1:-20})); IFS=x read w h <<<"$(_size)"
  while [ $SECONDS -lt $end ]; do adb shell input swipe $((w/2)) $((h*75/100)) $((w/2)) $((h*30/100)) 250; done
}

# Memory every ~0.25 s for N seconds into a CSV: seconds,total,native,graphics,java (MB)
MemSample() {
  local secs=${1:-120} out=${2:-mem.csv} t0=$SECONDS
  echo "s,total_mb,native_mb,graphics_mb,java_mb" > "$out"
  while [ $((SECONDS-t0)) -lt "$secs" ]; do
    adb shell dumpsys meminfo $P | tr -d '\r' | awk -v s=$((SECONDS-t0)) '
      /^ *Java Heap:/ {j=$3} /^ *Native Heap:/ {n=$3} /^ *Graphics:/ {g=$2}
      /^ *TOTAL PSS:/ {t=$3} /^ *TOTAL:/ && !t {t=$2}
      END { if (t) printf "%d,%d,%d,%d,%d\n", s, t/1024, n/1024, g/1024, j/1024 }' >> "$out"
    sleep 0.25
  done
}
# The highest total in a MemSample file, with its row
MemPeak() { sort -t, -k2 -n "${1:-mem.csv}" | tail -1 | awk -F, '{print "peak "$2" MB (native "$3", graphics "$4", java "$5") at "$1" s"}'; }

# One memory round as in #801: restart, settle, pull, scroll 20 s while sampling
MemRound() {
  local name=${1:-round} secs=${2:-240}
  Restart; sleep 200
  MemSample "$secs" "$name.csv" & local pid=$!
  sleep 1; PullRefresh; sleep 3; ScrollFor 20
  wait $pid; MemPeak "$name.csv"
}

# --- Night watches without systemd-run (18 December 2026, Szept 868) ---
# The headless rig session may not run systemd-run or systemctl, so a watch that
# must outlive it runs under a user unit installed once on the rig (template in
# docs/RIG_WATCHER.md, "Night watches"). These helpers only switch that unit on
# and off; nothing else can be started this way.
#   rig ArmWatch <name> <until HH:MM> [every_min]   from the run folder: records it, starts the unit
#   rig WatchStatus <name>                          running or not, and the log's last lines
#   rig StopWatch <name>                            stops it early (it also ends itself at <until>)
# The unit runs NightWatch <name>: logcat (WATCH_TAGS) to n-logcat.txt and, every
# <every_min> minutes, deviceidle and battery into n-state.txt, in the recorded run folder.
_WD="$WT/watch"                                 # beside device.env
_wname() { [[ "$1" =~ ^[a-z0-9-]{1,40}$ ]] || { echo "watch name: lower-case letters, digits and - only"; return 2; }; }
ArmWatch() {
  local name="$1" until="$2" every="${3:-30}"
  [ -n "$name" ] && [ -n "$until" ] || { echo "usage: ArmWatch <name> <until HH:MM> [every_min]"; return 2; }
  _wname "$name" || return 2
  [[ "$until" =~ ^([01][0-9]|2[0-3]):[0-5][0-9]$ ]] || { echo "until: HH:MM, e.g. 07:30"; return 2; }
  [[ "$every" =~ ^[0-9]{1,3}$ ]] && [ "$every" -ge 1 ] || { echo "every_min: a whole number of minutes"; return 2; }
  mkdir -p "$_WD" || return 1
  printf 'RUN_DIR=%q\nUNTIL=%q\nEVERY=%q\n' "$(pwd)" "$until" "$every" > "$_WD/$name.env"
  systemctl --user start "whisper-watch@$name.service" || { echo "could not start whisper-watch@$name (template installed? see RIG_WATCHER.md)"; return 1; }
  sleep 2; WatchStatus "$name"
}
WatchStatus() {
  _wname "$1" || return 2
  echo "whisper-watch@$1: $(systemctl --user is-active "whisper-watch@$1.service")"
  local d; d=$( . "$_WD/$1.env" 2>/dev/null && echo "$RUN_DIR")
  [ -n "$d" ] && { echo "run folder: $d"; tail -3 "$d/watch.log" 2>/dev/null; }
}
StopWatch() {
  _wname "$1" || return 2
  systemctl --user stop "whisper-watch@$1.service"; WatchStatus "$1"
}
NightWatch() {                                   # run by the unit, not by hand
  _wname "$1" || return 2
  local RUN_DIR UNTIL EVERY end
  . "$_WD/$1.env" || return 1
  cd "$RUN_DIR" || return 1
  end=$(date -d "$UNTIL" +%s); [ "$end" -le "$(date +%s)" ] && end=$(date -d "tomorrow $UNTIL" +%s)
  echo "$(date '+%F %T') start $1 until $(date -d "@$end" '+%F %T'), $(adb shell dumpsys package $P | grep -m1 versionName | tr -d ' \r')" >> watch.log
  adb logcat -v time -s ${WATCH_TAGS:-GoogleReaderSync FeederFullText RssLocalSync FeedSyncer WM-WorkerWrapper ActivityManager:W} >> n-logcat.txt 2>&1 & _WLC=$!
  trap 'kill $_WLC 2>/dev/null; echo "$(date "+%F %T") stop" >> watch.log' EXIT
  while [ "$(date +%s)" -lt "$end" ]; do
    echo "$(date '+%F %T') $(adb shell dumpsys deviceidle | grep -m1 -i 'mState' | tr -d '\r' | sed 's/^ *//') | $(adb shell dumpsys battery | grep -E 'AC powered|USB powered|level' | tr -d '\r' | sed 's/^ *//' | paste -sd' ')" >> n-state.txt
    local left=$(( end - $(date +%s) )); [ "$left" -gt 0 ] || break
    sleep $(( left < EVERY*60 ? left : EVERY*60 ))
  done
}

# --- Fast forced-Doze check (18 December 2026; reworked 19 December after Szept 870) ---
# Answers "does a scheduled sync start and finish inside a Doze maintenance window?"
# by forcing the Doze states. A periodic WorkManager sync can't be fired early
# (cmd jobscheduler run -f only re-registers it, #870), so the check starts once
# the sync is due (SyncDue) and lets JobScheduler run it in a window by itself.
#   rig DozeOn          screen off, on battery (as far as Android knows), deep idle
#   rig DozeStep        next Doze state; from IDLE it opens a maintenance window
#   rig DozeWindow      waits while a window is open (polls every 5 s, up to 15 min); prints how long it lasted
#   rig DozeState       deep and light idle, standby bucket, power, one line
#   rig DozeOff         back to normal: unforce, battery reset (always end with this)
#   rig SyncJobs        Whisper's scheduled jobs: id, namespace, what each waits on (docs/adb/jobs.py)
#   rig SyncDue         exit 0 when the sync's time has come (it waits only on Doze), else 1; says when
#   rig SyncDozeAhead [lead_min]   forces Doze once the sync is due within lead_min (default 3) minutes,
#                       so it falls due while Doze holds it (Szept 915: an awake phone runs it the
#                       second it's due), then waits until it is due and prints SyncDue. Up to about
#                       9 min a call: exit 0 Doze on and sync due, 1 call again, 2 due time unknown
DozeState() {
  echo "deep=$(adb shell dumpsys deviceidle get deep | tr -d '\r') light=$(adb shell dumpsys deviceidle get light | tr -d '\r') bucket=$(adb shell am get-standby-bucket $P | tr -d '\r') $(adb shell dumpsys battery | grep -E 'AC powered|USB powered' | tr -d '\r' | sed 's/^ *//' | paste -sd' ')"
}
# As proven on the OnePlus 6 (LineageOS, SDK 35) by the deep-Doze runs: screen off,
# unplug, force-idle with no argument. Deep Doze can drop back to ACTIVE by itself;
# DozeOn again puts it back.
DozeOn()   { adb shell input keyevent KEYCODE_SLEEP; sleep 5; adb shell dumpsys battery unplug; adb shell dumpsys deviceidle force-idle | tr -d '\r'; DozeState; }
DozeStep() { adb shell dumpsys deviceidle step deep | tr -d '\r'; DozeState; }
# A night on battery without forcing anything (owner, 23 December 2026): the
# phone stays on USB, so it doesn't run flat, but Android treats it as unplugged
# and enters Doze by itself, as a phone left on a table. No force-idle, unlike
# DozeOn. OnCharger (or DozeOff) puts the battery back to real.
#   rig OnBattery       screen off, battery unplugged as far as Android knows
#   rig OnCharger       battery reset: the real charger state again
OnBattery() { adb shell input keyevent KEYCODE_SLEEP; sleep 5; adb shell dumpsys battery unplug; DozeState; }
OnCharger() { adb shell dumpsys battery reset; DozeState; }
# Poor mobile reception, imitated on Wi-Fi (Szept 966; the rig's phone has no SIM).
#   rig MeteredOn       Android treats the current Wi-Fi as mobile data (metered)
#   rig MeteredOff      back to automatic
#   rig NetSlow <kB/s>  caps downloads at that speed for the whole phone (Android 13+)
#   rig NetNormal       no cap (always end with this and MeteredOff)
# The network's name is never printed: reports go on cards every chat can read.
_ssid() { adb shell cmd wifi status | tr -d '\r' | sed -n 's/.*connected to "\(.*\)".*/\1/p' | head -1; }
_metered() {
  local s; s=$(_ssid); [ -n "$s" ] || { echo "not on Wi-Fi"; return 1; }
  adb shell "cmd netpolicy set metered-network '$s' $1" >/dev/null
  echo "metered: $(adb shell cmd netpolicy list wifi-networks | tr -d '\r' | grep -F "$s" | sed 's/.*;//' | head -1)"
}
MeteredOn()  { _metered true; }
MeteredOff() { _metered undefined; }
NetSlow()    {
  [ -n "$1" ] || { echo "usage: NetSlow <kB per second>"; return 1; }
  adb shell settings put global ingress_rate_limit_bytes_per_second $(( $1 * 1000 ))
  echo "download cap: $(adb shell settings get global ingress_rate_limit_bytes_per_second | tr -d '\r') bytes/s"
}
NetNormal()  { adb shell settings put global ingress_rate_limit_bytes_per_second -1; echo "download cap: $(adb shell settings get global ingress_rate_limit_bytes_per_second | tr -d '\r')"; }
# How many launcher-page windows Whisper holds (Szept 967): 0 or 1 is right, more is the leak.
PanelWindows() { local w; w=$(_panels) || return 1; [ -n "$w" ] && echo "$w"; echo "panel windows: $(printf '%s' "$w" | grep -c .)"; }
DozeOff()  { adb shell dumpsys deviceidle unforce | tr -d '\r'; adb shell dumpsys battery reset; DozeState; }
DozeWindow() {
  local t0=$SECONDS st
  st=$(adb shell dumpsys deviceidle get deep | tr -d '\r')
  [ "$st" = "IDLE_MAINTENANCE" ] || { echo "no window open (deep=$st)"; return 1; }
  echo "$(date +%T) window open"
  while [ $((SECONDS-t0)) -lt 900 ]; do
    sleep 5; st=$(adb shell dumpsys deviceidle get deep | tr -d '\r')
    [ "$st" = "IDLE_MAINTENANCE" ] || { echo "$(date +%T) window closed after $((SECONDS-t0)) s (deep=$st)"; return 0; }
  done
  echo "$(date +%T) window still open after 900 s"
}
SyncJobs() { adb shell dumpsys jobscheduler $P | tr -d '\r' | python3 -I "$_TB/jobs.py" $P; }
SyncDue()  { adb shell dumpsys jobscheduler $P | tr -d '\r' | python3 -I "$_TB/jobs.py" $P --due; }
SyncMinutes() { adb shell dumpsys jobscheduler $P | tr -d '\r' | python3 -I "$_TB/jobs.py" $P --minutes; }
SyncDozeAhead() {
  local lead=${1:-3} m w
  m=$(SyncMinutes) || { echo "$(date +%T) sync due time unknown"; return 2; }
  if [ "$m" -gt "$lead" ]; then
    w=$(( (m - lead) * 60 )); [ "$w" -gt 300 ] && w=300
    echo "$(date +%T) sync due in $m min: waiting $(( w / 60 )) min"
    sleep "$w"
    m=$(SyncMinutes) || { echo "$(date +%T) sync due time unknown"; return 2; }
  fi
  if [ "$m" -gt "$lead" ]; then echo "$(date +%T) sync due in $m min: call SyncDozeAhead again"; return 1; fi
  echo "$(date +%T) sync due in $m min: forcing Doze now"
  DozeOn
  sleep $(( m * 60 + 30 ))
  # Up to 2 minutes more if the scheduler hasn't marked it due yet (Szept 920).
  local i
  for i in 1 2 3 4; do
    SyncDue >/dev/null && break
    sleep 30
  done
  SyncDue
  return 0
}
