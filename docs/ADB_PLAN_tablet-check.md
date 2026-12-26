# ADB plan: is the tablet connected, and can the rig control it?

One-off check for the rig watcher (docs/RIG_WATCHER.md), wanted for the
1.1.0 screen catalogue (Szept 1078). About five minutes. It is not part of
the 1.0.9 test round.

**The tablet is the owner's own device.** It runs the Google Play version of
Whisper with the owner's feeds. So: install nothing, remove nothing, change
no setting, don't open Whisper, and take no screenshots. Never put its serial
in a comment or in results.md: write "the tablet".

`ANDROID_SERIAL` in the rig's `device.env` stays pinned to the test phone.
Every command for the tablet names it with `-s`, where `<tablet>` below is
its serial from step 1. A command without `-s` goes to the test phone.

## Block T: the tablet

1. `adb devices -l`. Expect two lines ending in "device" state: the test
   phone and the tablet. If the tablet is missing, "unauthorized" or
   "offline", go to step 7 and report which it is.
2. `adb -s <tablet> get-state`: expect "device". Then
   `adb -s <tablet> shell getprop ro.product.model`,
   `adb -s <tablet> shell getprop ro.build.version.sdk`,
   `adb -s <tablet> shell wm size` and `adb -s <tablet> shell wm density`:
   note all four.
3. `adb -s <tablet> shell dumpsys package com.nyancatlabs.whisper | grep versionName`:
   note the version. Reading only.
4. `adb -s <tablet> shell input keyevent KEYCODE_WAKEUP`, then
   `adb -s <tablet> shell dumpsys window | grep -e mDreamingLockscreen -e isKeyguardShowing -e mCurrentFocus`.
   If the lock screen is showing, don't try to unlock it: skip steps 5 and 6
   and report "connected, but locked".
5. The control test: `adb -s <tablet> shell am start -a android.settings.SETTINGS`,
   then `adb -s <tablet> shell dumpsys window | grep mCurrentFocus`. Expect
   the Settings app in front. Touch nothing in it.
6. `adb -s <tablet> shell input keyevent KEYCODE_HOME`, then the focus line
   from step 5 again: expect the home screen in front. This shows that key
   presses reach it, not only app starts. Then
   `adb -s <tablet> shell input keyevent KEYCODE_SLEEP`.
7. The test phone must still be the default device: `rig DeviceCheck`.
   Expect its usual answer and the preview being tested, not the tablet's
   version. If it reports an error or the tablet, say so at the top of the
   report: it would affect the 1.0.9 jobs.

## Report

On the job's own item: connected yes or no, control yes or no, the four
readings and Whisper's version from steps 2 and 3, whether it was locked, and
whether step 7 passed. If the owner has to do something (allow USB debugging,
unlock it, plug it in), add a `mine` item saying exactly what.
Undo: nothing to undo.
