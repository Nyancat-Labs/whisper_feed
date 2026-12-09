#!/usr/bin/env bash
# Build a preview on the test rig and install it on the test phone
# (Szept 690, 9 December 2026). For an always-on Linux machine with the test
# phone on USB; see docs/ADB_TESTING.md, "Test rigs".
#
#   scripts/test-rig-build.sh [branch]      (default: the branch checked out)
#
# Signed with the repository's test key (app/debug.keystore, the standard
# public Android debug key), never the release key: this machine must not
# have keystore.properties, and the script stops if it finds one. A
# test-signed build does not install over a release-signed one, so the phone
# is switched to test-signed builds once, with a wipe and a restore.
#
# It does not run the tests: the cloud session runs the full suite before it
# pushes. It builds, checks the signature, installs over the last build
# keeping the data, and prints the version for the run's first step.
#
# Needs: a JDK 21, the Android SDK (ANDROID_HOME, default /opt/android-sdk),
# adb, and the phone's serial in ANDROID_SERIAL (adb reads it), for example
# from a device.env beside the run folder, outside the repository.
set -euo pipefail
cd "$(dirname "$0")/.."

export ANDROID_HOME="${ANDROID_HOME:-/opt/android-sdk}"
[ -f "${DEVICE_ENV:-../device.env}" ] && . "${DEVICE_ENV:-../device.env}"
: "${ANDROID_SERIAL:?set ANDROID_SERIAL (the test phone) or put it in ../device.env}"
export ANDROID_SERIAL

if [ -f keystore.properties ]; then
  echo "keystore.properties found: this machine must never hold the release key. Stopping." >&2
  exit 1
fi

branch="${1:-$(git rev-parse --abbrev-ref HEAD)}"
git fetch -q origin "$branch"
git checkout -q "$branch"
git reset -q --hard "origin/$branch"   # a test clone: nothing local to keep
hash=$(git rev-parse --short=7 HEAD)

echo "== Building $hash (test-signed)"
./gradlew -q :app:assemblePreview
apk=$(ls app/build/outputs/apk/preview/*-"$hash"_preview.apk)

# The APK must carry the repository's test key and nothing else.
apksigner=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)/apksigner
want=$(keytool -list -v -keystore app/debug.keystore -storepass android -alias androiddebugkey 2>/dev/null \
  | sed -n 's/.*SHA256: //p' | tr -d ':' | tr 'A-F' 'a-f')
if ! "$apksigner" verify --print-certs "$apk" 2>/dev/null | grep -q "SHA-256 digest: $want"; then
  echo "Not signed with the test key: not installing." >&2
  exit 1
fi

echo "== Installing on $ANDROID_SERIAL (data kept)"
if ! adb install -r "$apk"; then
  echo "Install refused. If it says the signatures don't match, the phone still has a" >&2
  echo "release-signed build: switch it once (back up, uninstall, install, restore)." >&2
  exit 1
fi
adb shell dumpsys package com.nyancatlabs.whisper.dev | grep -m1 versionName
echo "== Ready: run docs/ADB_PLAN_$hash.md if it exists, else the newest plan."
