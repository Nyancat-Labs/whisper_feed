# Whisper ADB toolbox: bash version of the helpers in docs/ADB_TESTING.md (same names)
# Use: source <rig>/toolbox.sh, then StartRun <hash> before a test run.
# Rig layout: <rig>/toolbox.sh, <rig>/ui.py, <rig>/whisper_feed (test clone), <rig>/run/
# Optional <rig>/device.env (local, never committed): export ANDROID_SERIAL=<serial>
# pins the toolbox to the test phone, so no other phone on the same machine is touched.

WT="${WHISPER_RIG:-$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)}"
[ -f "$WT/device.env" ] && . "$WT/device.env"
P=com.nyancatlabs.whisper.dev           # preview builds
_ui() { python3 -I "$WT/ui.py" "$@"; }
_dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null && adb pull /sdcard/ui.xml ui.xml >/dev/null; }

# New run: newest plan from GitHub, a dated folder for this build, work from there
StartRun() {
  [ -z "$1" ] && { echo "usage: StartRun <build hash>"; return 1; }
  git -C "$WT/whisper_feed" pull -q --ff-only || return 1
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
LauncherPage() { Home; sleep 1; adb shell input swipe 100 1200 900 1200 300; }
Restart()   { adb shell am force-stop $P; OpenApp; }                      # after every language change

# Rotation, by command (added with the runbook's PowerShell versions)
# Both switch auto-rotate off and stay locked: Portrait used to free the
# rotation straight after locking it, so a phone lying on its side went back
# to landscape. PhoneNormal gives auto-rotate back.
Landscape() { adb shell settings put system accelerometer_rotation 0; adb shell wm user-rotation lock 1; }
Portrait()  { adb shell settings put system accelerometer_rotation 0; adb shell wm user-rotation lock 0; }

# Do Not Disturb and Stay awake for the run, and back afterwards.
# PhoneQuiet notes the phone's own values first; PhoneNormal puts them back.
PhoneQuiet() {
  _ZEN=$(adb shell settings get global zen_mode | tr -d '\r')
  _STAY=$(adb shell settings get global stay_on_while_plugged_in | tr -d '\r')
  _ROT=$(adb shell settings get system accelerometer_rotation | tr -d '\r')
  adb shell cmd notification set_dnd priority      # DND on, priority only
  adb shell svc power stayon true                  # screen stays on while charging
  echo "zen_mode now: $(adb shell settings get global zen_mode)"   # expect 1
}
PhoneNormal() {
  [ "$_ZEN" = "0" ] && adb shell cmd notification set_dnd off
  [ -n "$_STAY" ] && adb shell settings put global stay_on_while_plugged_in "$_STAY"
  adb shell wm user-rotation free
  [ -n "$_ROT" ] && adb shell settings put system accelerometer_rotation "$_ROT"
  echo "zen_mode: $(adb shell settings get global zen_mode), stay_on: $(adb shell settings get global stay_on_while_plugged_in)"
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
