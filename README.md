<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/brand/07_production/lockup_horizontal_notag_dark.png">
  <img src="docs/brand/07_production/lockup_horizontal_notag_light.png" alt="Whisper" width="420">
</picture>

**Curate. Read. Breathe.**

An RSS reader that tells you why it put an article where it did — and lets you
disagree.

[![Licence: GPL v3](https://img.shields.io/badge/licence-GPL--3.0-blue)](LICENSE)
![Version 1.0.7](https://img.shields.io/badge/version-1.0.7-informational)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-brightgreen)
![Tests](https://img.shields.io/badge/tests-1441%20passing-success)
![No trackers](https://img.shields.io/badge/trackers-none-success)

<a href="https://play.google.com/store/apps/details?id=com.nyancatlabs.whisper"><img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" alt="Get it on Google Play" height="80"></a>
<a href="https://f-droid.org/packages/com.nyancatlabs.whisper/"><img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" alt="Get it on F-Droid" height="80"></a>
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/Nyancat-Labs/whisper_feed"><img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="80"></a>

<a href="https://ko-fi.com/nyancatlabs"><img src="https://img.shields.io/badge/Ko--fi-Buy%20me%20a%20coffee-FF5E5B?style=for-the-badge&logo=kofi&logoColor=white" alt="Support Whisper on Ko-fi" height="36"></a>
<a href="https://github.com/sponsors/Nyancat-Labs"><img src="https://img.shields.io/badge/GitHub%20Sponsors-Nyancat%20Labs-EA4AAA?style=for-the-badge&logo=githubsponsors&logoColor=white" alt="Sponsor Nyancat Labs on GitHub" height="36"></a>

</div>

---

Whisper is a reader for the feeds you chose. It needs no account, keeps
everything on your phone, and works fully offline.

What makes it different from the other good readers is the ordering. Most are
chronological, which is honest but flat; the rest use an algorithm that will
not tell you what it is doing. Whisper's feed gives more room to some articles
than others — and every one of those decisions can be inspected per article,
disagreed with per source, and reset. Chronological order is still there, and
is still the default.

If you run **Lawnchair**, it can also live on your launcher's Discover page.
That is a bonus rather than the point — see
[On your launcher's home screen](#on-your-launchers-home-screen-optional).

## Status

**Version 1.0.7, released 29 November 2026**, on Google Play, F-Droid and
GitHub.

**What's new in 1.0.7:**
- **Open articles with: In-app** — a browser tab inside Whisper, beside Reader
  and Browser, for all sources or one at a time
- **One category at a time** — the category buttons work like tabs
- **Leave one source out** of full-article downloads, even when every feed
  gets them
- **On Lawnchair**, closing an article returns to Whisper's feed, and the feed
  and the launcher page keep the same place
- Fixes for "Fade" resetting to "Keep", Back to top in Mosaic, "[IMG]"
  summaries and the feed jumping after Settings

Every release is in [`CHANGELOG.md`](CHANGELOG.md).

The app has been through a full security, correctness and performance
audit — see [`docs/AUDIT_2026-09.md`](docs/AUDIT_2026-09.md) — and is in
daily use on phones and a tablet.

Two things are worth knowing:

- **Sync is supported with FreshRSS only.** It has run two way against a live
  FreshRSS server, now with 128 feeds, since September 2026, on more than one
  device at once. Miniflux and the other Google Reader services speak the
  same protocol and may work, but are not tested or supported.
- **Testing is mostly off the phone.** 1441 unit tests cover the logic, many
  under Robolectric (every database upgrade from version 3, the download
  queue, the account store, scrolling and navigation), with Roborazzi
  picture tests for parts of the interface. There are no instrumentation
  tests: every on-device check is done by hand on real phones before each
  release, and start-up is measured on one with Macrobenchmark.

[`ROADMAP.md`](ROADMAP.md) has the position section by section, including what
was deliberately left undone and why.

## Screenshots

<div align="center">

| | |
|---|---|
| <img src="docs/screenshots/01-calm.png" width="300" alt="Your news, calmly: the feed with the weather and sunset glance row, category chips and cards"> | <img src="docs/screenshots/02-discover.png" width="300" alt="Swipe-right news, your feed: Whisper on Lawnchair's left-most home screen"> |
| <img src="docs/screenshots/03-sizes.png" width="300" alt="Big stories get more room: a large card between smaller ones"> | <img src="docs/screenshots/04-layouts.png" width="300" alt="Four layouts to choose from: the Mosaic layout"> |
| <img src="docs/screenshots/05-list.png" width="300" alt="The whole list at a glance: the compact List layout"> | <img src="docs/screenshots/06-reader.png" width="300" alt="Read without the clutter: a full article in the reader"> |
| <img src="docs/screenshots/07-catch-up.png" width="300" alt="Catch up in one tap: the filter sheet with mark-as-read choices by age"> | <img src="docs/screenshots/08-dark.png" width="300" alt="Easy on the eyes at night: the feed in dark mode"> |

On a tablet:

<img src="docs/screenshots/09-tablet-columns.png" width="620" alt="Made for the big screen: three columns of headlines on a tablet">

<img src="docs/screenshots/10-tablet-side-by-side.png" width="620" alt="Your feed stays in view: an article open with the feed beside it">

</div>

The third image is the one to look at. Some stories get more room than
others, and Whisper will tell you why for any card: ⋮ → *Why is this here?*
Settings → *What Whisper has learned* lists, for every source, the articles
actually read from it, the effect that has, and a way to undo any of it.
Nothing there is inferred and none of it leaves the phone.

## Download

- **Google Play:** [Whisper: RSS Reader](https://play.google.com/store/apps/details?id=com.nyancatlabs.whisper).
- **F-Droid:** [Whisper](https://f-droid.org/packages/com.nyancatlabs.whisper/).
- **GitHub:** the signed APK is on the
  [Releases page](https://github.com/Nyancat-Labs/whisper_feed/releases).

**Staying up to date from GitHub.** Turn on **About → Updates → Check GitHub
for new versions** and Whisper tells you, once a day, when a new release is
out (nothing about you is sent; GitHub sees your IP address, as with any
download). Or let [Obtainium](https://github.com/ImranR98/Obtainium) do it:
add `https://github.com/Nyancat-Labs/whisper_feed` as an app, and it tells you
when a new release is out and installs it.

**Pick one source and stay with it.** Each one signs Whisper with a different
key: Google Play with Google's, F-Droid with its own, and GitHub (and so
Obtainium) with ours. Android only installs an update signed with the same key
as the copy on your phone, so moving between them means uninstalling first.
Make a copy in Settings → Backup and Restore before you do, and restore it
afterwards: your subscriptions, settings and saved articles all come across
(saved articles from 1.0.6).

Test builds are handed out privately and are signed with the repository's
public test key, so they are not upgradeable to a real release and are not
for distribution.

## What it does

**Sources you control**
- Add a feed by address, or paste a *website* and Whisper finds the feed — it
  knows how to dig the feed address out of a YouTube channel page
- Import OPML, or point it at your **browser's bookmarks** and it works out
  which of those sites publish feeds, grouped by site, probed at the origin
- A starter list you can take or leave, and remove entirely
- A **feed library** that ships with the app, so browsing it tells nobody what
  you are looking for: 39 topics — including Rugby, Formula 1 & Motorsport,
  Golf, Forex and Crypto — and 50 countries. A collection opens with nothing
  ticked; tick what you want, or select all. Every address in the newest
  collections was fetched and checked before it went in
- **Your order for categories**: hold a category on the sources screen and
  drag it; the chips in the feed and on the launcher panel follow
- Multi-select for bulk work: categories, enable, disable, delete, clear
  articles, and find feeds you have added twice under different names
- Broken feeds are surfaced rather than left looking quiet, and Whisper will
  go and look for the feed's new address

**Reading**
- Four layouts — Cards, Magazine, List, Mosaic
- Each article's category, source and age on one line under the headline
- Category buttons that work like tabs: one category at a time, or All
- Article size earned rather than positional: recency, your own reading habits
  and whether several sources are covering one story
- **Today**, **Yesterday** and the days before as headings, with the time of
  the last update beside the first
- Search over headlines, sources and summaries, offline; tap a source's name
  to see only that source
- Mark read on scroll, with read articles dimmed or hidden as you prefer
- Mark as read from the filter sheet — everything, or only what is older than
  1, 24 or 48 hours — with Undo straight away
- Breaking stories: several sources on one story become one lead card, and it
  can stay at the top until you scroll past it; optionally, a notification
  when one breaks (a few a day at most)
- **Read later**: save an article and the whole of it, pictures included, is
  downloaded at once and kept, readable offline, until you remove it
- Pinning, and full article text fetched per-feed or globally (with any
  source left out), and kept for reading offline
- A reader and an in-app browser, matched to each other; articles open in
  the reader, a browser tab inside Whisper, or the browser app, for all
  sources or one at a time

**Phones and tablets**
- On a tablet the feed spreads into columns sized to the screen — two, three or
  four, depending on the layout and the width
- Open an article and it sits beside the feed rather than replacing it
- A lead story spans two columns at most, so it reads as a headline rather
  than a banner
- Tuned on an older tablet as well as a new phone: on slower devices photos
  are decoded two at a time, so scrolling stays smooth

**Personalisation you can see** — the part nothing else does
- Tap through to **why** an article was given the size it was: recency, how
  often you read that source, whether several sources are covering one story
- More like this / less like this, and a screen showing exactly what the app
  has learned, per source, with a reset that actually resets
- Chronological order is always available, and is the default

**The glance row**
- Weather and sunrise/sunset, optional and off by default
- **No location permission.** You type a place name, and the coordinates are
  rounded to about a kilometre before a forecast is requested

**Sync and backup**
- Two-way sync with your own **FreshRSS** server: subscriptions, read and
  unread, and saved articles. [Run your own FreshRSS](#sync-with-your-own-server-optional)
- After every sync, a summary of what it did — feeds on the server, reads sent
  and received — plus totals for the day, and any feed the server would not
  take, with the reason
- Hourly by default, with Wi-Fi-only and charging-only options; pull down or
  tap **Sync now** to go at once
- OPML and settings backup to a folder you choose, on a schedule
- Android backup, off by default and asked separately for cloud and for
  phone-to-phone transfer

**When something is wrong**
- Feeds that stop working are flagged, with their last five fetches and the
  error from each
- A notification only when sync is actually stuck, not for every hiccup
- **About → Report a problem** sends a report by email or saves it to
  Downloads, to read or share. It holds counts and settings, never what you
  searched for or the addresses you typed

## On your launcher's home screen (optional)

Whisper can occupy **Lawnchair's left-most page** — the slot the Pixel Launcher
reserves for Google Discover.

```
Home screen → swipe right → Whisper
```

It is a genuine native launcher overlay, **not** a home-screen widget, and it
is the same app: the panel and the app window are deliberately identical, with
the same layouts, cards and gestures. They keep one place between them:
scroll either and the other opens where you were, and Back from an article
opened on the panel lands on Whisper's feed at that article.

**You do not need this.** Most people installing a reader want a reader, and
Whisper is one whether or not a launcher ever asks it for a page. The setup
lives on its own screen in Settings and is written as an offer rather than a
step you have missed.

Lawnchair has listed Whisper as a feed provider since October 2026. It works
with Lawnchair and, very probably, its forks — they inherit the same
`FeedBridge`, though nobody has tested one. The Pixel Launcher cannot do this
and never will: it is hardwired to Google's own app, with no public API and no
setting. [`ROADMAP.md`](ROADMAP.md) has the launcher-by-launcher position under
*Replacing Discover: what is actually possible*.

See [Getting Lawnchair to use it](#getting-lawnchair-to-use-it) below for the
four-step setup.

## Sync with your own server (optional)

Whisper needs no account. To keep subscriptions and reading in step across
devices, run a small FreshRSS server and sign in to it under
**Settings → Account**.

```
Docker + an https address → FreshRSS → Whisper: Settings → Account
```

[`docs/SYNC_SERVER_FRESHRSS.md`](docs/SYNC_SERVER_FRESHRSS.md) is the whole
setup with Docker Compose. It includes the one setting that
stops sites turning your server away, and what to do if some feeds show as
**On this phone only**.

## Principles

- Material 3 throughout, with Material You dynamic colour and light/dark/system
- **Local-first.** Room is the source of truth, it works fully offline, and it
  needs no account
- **You own your sources.** Add, remove, edit, categorise, mute, import, export
- **Transparent personalisation**, inspectable and resettable, never a
  mandatory opaque algorithm
- OPML-compatible, never Feedly-dependent
- **No adverts, no sponsored stories, no analytics, no telemetry.** Not as a
  default — there is no such code in the app at all

## Explicit non-goals

Whisper does not ingest, scrape or synchronise your actual Google Discover
stream. There is no supported public API for it, and the alternatives —
scraping the Google app, accessibility hacks, reverse-engineering private
endpoints — are brittle and inappropriate. The goal is to reproduce the
*quality of the experience* with sources you control.

## Building

Requires JDK 21 and an Android SDK with platform 37 and build-tools 36.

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

### Getting Lawnchair to use it

Lawnchair only accepts feed providers on a hardcoded package whitelist.
Whisper's addition was merged into Lawnchair's `16-dev` branch on 24 October
2026 ([#7399](https://github.com/LawnchairLauncher/lawnchair/pull/7399)), so
Lawnchair releases built after that need nothing more. On earlier versions,
unlock Lawnchair's debug menu and turn the check off:

1. Open the App Drawer, tap the search field, type `/lawnchairdebug`
2. Open Lawnchair Settings — a build icon appears in the overflow — and go to
   **Debug menu**
3. Enable **Ignore feed whitelist**
4. In **Home screen settings → Feed provider**, select **Whisper**

No root, LSPosed or Shizuku required. The mechanism is documented in
[`UPSTREAM_NOTES.md`](UPSTREAM_NOTES.md) §3, and the whitelist request that
Lawnchair accepted is in [`docs/LAWNCHAIR_WHITELIST.md`](docs/LAWNCHAIR_WHITELIST.md).

### Granting "Display over other apps"

Needed to open articles you tap from the launcher panel — the feed renders
without it, but taps do nothing. Whisper does not use it to draw anything;
holding it is what exempts the app from Android's background-activity-launch
restriction.

Whisper explains this on **Settings → Launcher** rather than demanding it on
launch. On a sideloaded build the toggle may be greyed out, because Android
restricts sensitive permissions for apps not installed from a store — unblock
it via **Settings → Apps → Whisper → ⋮ → Allow restricted settings**, then
grant it.

## Translations

Whisper is English only for now. French, Spanish, Italian, German, Polish and
Portuguese (Brazil and Portugal) are planned for **1.0.8**, then the project
opens to volunteers on [Hosted Weblate](https://hosted.weblate.org/projects/whisper/),
so native speakers can correct them and add more languages.

## Documentation

| | |
|---|---|
| [`ROADMAP.md`](ROADMAP.md) | Where every section stands, and what was left undone on purpose |
| [`docs/AUDIT_2026-09.md`](docs/AUDIT_2026-09.md) | The security, correctness and performance audit |
| [`UPSTREAM_NOTES.md`](UPSTREAM_NOTES.md) | How the launcher integration actually works |
| [`CHANGELOG.md`](CHANGELOG.md) | Release history |
| [`ATTRIBUTION.md`](ATTRIBUTION.md) | Upstream copyright and credits |
| [`docs/ICONS.md`](docs/ICONS.md) | Every icon and image, where it came from, and every place it is used (`scripts/icon-index.py` writes it) |
| [`docs/SYNC_SERVER_FRESHRSS.md`](docs/SYNC_SERVER_FRESHRSS.md) | Running your own FreshRSS server to sync with |
| [`docs/FRESHRSS_TEST_SERVER.md`](docs/FRESHRSS_TEST_SERVER.md) | Standing up a server to test sync against |
| [`docs/LAWNCHAIR_WHITELIST.md`](docs/LAWNCHAIR_WHITELIST.md) | The request to add Whisper to Lawnchair's feed list |
| [`PRIVACY.md`](PRIVACY.md) · [`DISCLAIMER.md`](DISCLAIMER.md) | What leaves your phone, and what Whisper is not |

## Privacy and terms

Whisper is published by **[Nyancat Labs](https://nyancatlabs.com)**, a company
registered in Ireland, which is the data controller — and holds none of your
data, because there is no server for it to arrive at.

- **[Privacy](PRIVACY.md)** — the complete list of what leaves your phone.
  Short version: no servers, no analytics, no accounts, and no location
  permission.
- **[Disclaimer](DISCLAIMER.md)** — Whisper is a reader, not a publisher. You
  choose the sources; nothing is hosted or redistributed here.

Anything at all: [hej@nyancatlabs.com](mailto:hej@nyancatlabs.com).

## Brand

Assets and the palette are in [`docs/brand/`](docs/brand/). The production
artwork the app ships is in
[`docs/brand/07_production/`](docs/brand/07_production/); the other directories
are concept-board crops kept for reference and show an earlier symbol.

## Licence and attribution

**GPL-3.0-or-later** — see [`LICENSE`](LICENSE). Published by
[Nyancat Labs](https://nyancatlabs.com); the licence is what governs your use
of it, and it is the same licence whoever publishes it.

Whisper is a fork of [Neo Feed](https://github.com/NeoApplications/Neo-Feed),
which is itself a fork of
[HomeFeeder](https://github.com/iTaysonLab/HomeFeeder), whose launcher-overlay
implementation it retains. See [`ATTRIBUTION.md`](ATTRIBUTION.md) for full
credits.

## Support

Whisper is free, carries no adverts and collects nothing, and that is not going
to change. If it has earned it, there is [Ko-fi](https://ko-fi.com/nyancatlabs)
for a one-off tip, or [GitHub Sponsors](https://github.com/sponsors/Nyancat-Labs) —
nothing in the app is withheld from anyone who ignores it.
