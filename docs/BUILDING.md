# Building Whisper

For people working on the code. The [README](../README.md) is for everyone else.

## Requirements

Requires JDK 21 and an Android SDK with platform 37.1 and build-tools 36.

```bash
echo "sdk.dir=/path/to/android-sdk" > local.properties
./gradlew assembleDebug
```

Three build types:

| Build | What it is |
|---|---|
| `assembleDebug` | Unminified, `com.nyancatlabs.whisper.dev`. Fast to build, and the one to debug with. |
| `assemblePreview` | **Release, made installable.** Fully minified and shrunk, signed with the repository's test key, and carrying the same `.dev` id as debug so it installs over one. What testers get. |
| `assembleRelease` | Minified and **unsigned**, on purpose. Signing is a local step with a key that never comes near this repository. |

The APK lands in `app/build/outputs/apk/<type>/`.

Helpers in `scripts/`:

| Script | What it does |
|---|---|
| `scripts/preview.sh` | Tests, picture tests and lint, then the signed preview, a check that it's signed with the release key, and a copy in `out/preview/` |
| `scripts/diag-summary.py <report> [earlier]` | What matters in a diagnostics report: failing and empty feeds, slow or stopped syncs, what changed since an earlier report |
| `scripts/icon-index.py` | Rewrites `docs/ICONS.md`, every icon and image and where each is used |
| `scripts/check_migrations.py` | Replays the database migrations and checks each lands on the exported schema |
| `scripts/real-feed-check.py` | Fetches real feeds and runs the app's reader over them, flagging anything that looks wrong |
| `scripts/icon-cyan.py` | A touch of cyan on the blue artwork: `mockup` writes comparison sheets to docs/design, `apply` recolours icons in place (Szept 578, for Expressive) |
| `scripts/library-check.py` | Checks every feed in the bundled library and reports dead, moved, empty or quiet ones, pack by pack (see `docs/FEED_LIBRARY.md`) |
| `scripts/test-rig-build.sh` | **Not in use (13 December 2026): all builds are made in the cloud session; the test rig installs release-signed previews attached to Szept.** On the always-on test rig only: pulls the branch, builds the preview signed with the repository's public test key, checks that key, and installs it on the test phone (`ANDROID_SERIAL` from a local device.env). Stops if it finds keystore.properties |
| `docs/adb/toolbox.sh`, `docs/adb/ui.py` | The test rig's ADB helpers (bash), same names as the PowerShell ones in `docs/ADB_TESTING.md` |
| `scripts/fdroid/` | F-Droid's own checks (source and APK scans) as F-Droid runs them, and Whisper's figures from F-Droid's public download metrics |

**Start-up profile.** `app/src/main/generated/baselineProfiles/` holds a
profile recorded on a real phone, which makes Whisper open about a fifth
faster. Re-record it before a big release, with a phone on USB:
`./gradlew :app:generateBaselineProfile`; measure with
`./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest`.

Picture tests (Roborazzi) keep reference images in `app/src/test/screenshots`:
`./gradlew verifyRoborazziDebug` fails when one changes;
`./gradlew recordRoborazziDebug` saves new ones after a change you meant.
Feeds that once broke Whisper are kept as samples in
`app/src/test/resources/feeds` (see its README).

`app/debug.keystore` is committed deliberately. It is the standard Android
debug key — `android` / `androiddebugkey`, the same credentials every SDK
install ships — so it grants nobody anything, and having it in the repository
is what makes a build here and a build on your machine interchangeable. It must
never sign a release.

## How it is tested

Mostly off the phone. Over 1,400 unit tests cover the logic, many under
Robolectric (every database upgrade from version 3, the download queue, the
account store, scrolling and navigation), with Roborazzi picture tests for
parts of the interface. There are no instrumentation tests: every on-device
check is done by hand on real phones before each release, and start-up is
measured on one with Macrobenchmark. The code went through a full security,
correctness and performance audit in September 2026:
[`AUDIT_2026-09.md`](AUDIT_2026-09.md).
