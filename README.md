<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/brand/07_production/lockup_horizontal_notag_dark.png">
  <img src="docs/brand/07_production/lockup_horizontal_notag_light.png" alt="Whisper" width="420">
</picture>

**Curate. Read. Breathe.**

A private RSS newsreader that learns what you read and builds your feed around
you.

[![Licence: GPL v3](https://img.shields.io/badge/licence-GPL--3.0-blue)](LICENSE)
![Version 1.0.9](https://img.shields.io/badge/version-1.0.9-informational)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-brightgreen)
[![Tests](https://github.com/Nyancat-Labs/whisper_feed/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/Nyancat-Labs/whisper_feed/actions/workflows/android.yml)
![No trackers](https://img.shields.io/badge/trackers-none-success)

<a href="https://play.google.com/store/apps/details?id=com.nyancatlabs.whisper"><img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" alt="Get it on Google Play" height="80"></a>
<a href="https://f-droid.org/packages/com.nyancatlabs.whisper/"><img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" alt="Get it on F-Droid" height="80"></a>
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/Nyancat-Labs/whisper_feed"><img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="80"></a>

</div>

---

Whisper is a reader for the feeds you choose. No account, no trackers:
everything stays on your phone, and articles you save can be read offline.

What sets it apart is the ordering. Most readers are either strictly
chronological or run an algorithm they won't explain. Whisper is
chronological by default, but can give more room to stories from the sources
you actually read, or that several of your sources are covering, and every
card can tell you why it got the size it did. Disagree per source, and reset
it whenever you like.

## What's new

**Version 1.0.9, released 3 January 2027**, on Google Play, F-Droid and
GitHub.

**What's new in 1.0.9:**
- **Articles from your FreshRSS server**, filters and all; a switch on the
  Account page turns it off
- **A FreshRSS server on your home network** can use plain http
- **Hide read articles** without the page moving: they go when you leave
  Whisper or pull down to refresh
- **Share a site from your browser** to Whisper to add its feeds
- **Category buttons** work in Read later too
- **Adding a feed by its address** no longer spins for ever
- **Syncs** finish more often overnight
- **The reader** shows lists, tables and videos it used to leave out
- Android's own backup works once you switch it on, and many smaller fixes

Every release is in the [changelog](CHANGELOG.md).

## Screenshots

<div align="center">

| | |
|---|---|
| <img src="docs/screenshots/01-calm.png" width="300" alt="Your news, calmly: the feed with the weather and sunset glance row, category chips and cards"> | <img src="docs/screenshots/03-sizes.png" width="300" alt="Big stories get more room: a large card between smaller ones"> |
| <img src="docs/screenshots/04-layouts.png" width="300" alt="Four layouts to choose from: the Mosaic layout"> | <img src="docs/screenshots/06-reader.png" width="300" alt="Read without the clutter: a full article in the reader"> |
| <img src="docs/screenshots/02-discover.png" width="300" alt="Swipe-right news, your feed: Whisper on Lawnchair's left-most home screen"> | <img src="docs/screenshots/08-dark.png" width="300" alt="Easy on the eyes at night: the feed in dark mode"> |

<img src="docs/screenshots/10-tablet-side-by-side.png" width="620" alt="On a tablet: an article open with the feed beside it">

</div>

Why is one story bigger than another? Tap **⋮ → Why is this here?** on any
card. **Settings → What Whisper has learned** shows what it has learned for
every source, and undoes any of it. None of it leaves your phone.

## Highlights

- **Your sources:** add a feed or just a website, import OPML or your
  browser's bookmarks, or browse a built-in library of 39 topics and 50
  countries that works offline
- **Reading:** four layouts (Cards, Magazine, List, Mosaic), a clean reader
  that fetches the full article, or a browser tab inside Whisper
- **Offline:** save an article and the whole of it, pictures included, is
  kept to read later
- **Catch up fast:** search, mark as read by age, read articles dimmed or
  hidden, Today and Yesterday headings
- **Phones and tablets:** columns on a tablet, with the article beside the
  feed
- **Optional extras:** weather without location permission, breaking-news
  alerts, two-way sync with your own [FreshRSS](docs/SYNC_SERVER_FRESHRSS.md)
  server (subscriptions, articles, read and saved;
  [what syncs](docs/SYNC_SERVER_FRESHRSS.md#what-syncs-and-what-doesnt)),
  daily backups to a folder you choose
- **On Lawnchair**, Whisper can live on the swipe-right page instead of
  Google Discover ([how](docs/LAUNCHER.md))

The full list is in [docs/FEATURES.md](docs/FEATURES.md).

## Download

- **Google Play:** [Whisper: RSS Reader](https://play.google.com/store/apps/details?id=com.nyancatlabs.whisper)
- **F-Droid:** [Whisper](https://f-droid.org/packages/com.nyancatlabs.whisper/)
- **GitHub:** the signed APK on the [Releases page](https://github.com/Nyancat-Labs/whisper_feed/releases).
  To hear about new releases, turn on **About → Updates → Check GitHub for new
  versions**, or add `https://github.com/Nyancat-Labs/whisper_feed` to
  [Obtainium](https://github.com/ImranR98/Obtainium), which also installs them.

**Pick one source and stay with it.** Each one signs Whisper with a different
key, and Android only updates an app from the same source it came from. To
switch, back up in **Settings → Backup and Restore**, uninstall, install from
the new source and restore: your sources, settings and saved articles come
across.

## Privacy and terms

Whisper has no servers, no analytics and no tracking, and needs no account or
location permission. Nothing you do in it reaches us. **[Privacy](PRIVACY.md)**
lists everything that leaves your phone, and where it goes.

**About Google Play's "Data safety" section.** It says Whisper "may collect"
personal info. That is Play's wording for things that only go where you send
them: your FreshRSS sign-in goes to your own server, the place name you type
for the weather goes to Open-Meteo, and a problem report goes only if you
choose to email it. None of it reaches Nyancat Labs.

Whisper is a reader, not a publisher: you choose the sources, and nothing is
hosted or redistributed here ([Disclaimer](DISCLAIMER.md)). It is published by
[Nyancat Labs](https://nyancatlabs.com), Ireland. Anything at all:
[hej@nyancatlabs.com](mailto:hej@nyancatlabs.com).

## Translations

Whisper speaks English, French, German, Italian, Polish, Portuguese (Brazil
and Portugal), Russian, Spanish and Ukrainian. Most of these haven't yet been
read by a native speaker: correct them, or add a language, on
[Hosted Weblate](https://hosted.weblate.org/projects/whisper/)
(**About → Help translate Whisper**).

## More

| | |
|---|---|
| [What Whisper does](docs/FEATURES.md) | Every feature, the principles behind them, and what it will not do |
| [On your launcher](docs/LAUNCHER.md) | Whisper on Lawnchair's swipe-right page, and setting it up |
| [Sync with your own server](docs/SYNC_SERVER_FRESHRSS.md) | Running FreshRSS to keep devices in step |
| [Building Whisper](docs/BUILDING.md) | Building, testing and the helper scripts |
| [Changelog](CHANGELOG.md) · [Roadmap](ROADMAP.md) | What changed, and what is planned |
| [Privacy](PRIVACY.md) · [Disclaimer](DISCLAIMER.md) | What leaves your phone, and what Whisper is not |
| [Brand](docs/brand/) · [Attribution](ATTRIBUTION.md) | Artwork, and upstream credits |

## Licence

**GPL-3.0-or-later** - see [`LICENSE`](LICENSE). Whisper is a fork of
[Neo Feed](https://github.com/NeoApplications/Neo-Feed), itself a fork of
[HomeFeeder](https://github.com/iTaysonLab/HomeFeeder), whose launcher
integration it keeps. See [`ATTRIBUTION.md`](ATTRIBUTION.md).

Whisper is developed by Nyancat Labs with AI coding assistance; every change
is reviewed and tested before release.

## Support

Whisper is free, carries no adverts and collects nothing, and that won't
change. If it has earned it, there is Ko-fi or GitHub Sponsors. Nothing in the
app is held back from anyone who doesn't.

<a href="https://ko-fi.com/nyancatlabs"><img src="https://img.shields.io/badge/Ko--fi-Buy%20me%20a%20coffee-FF5E5B?style=for-the-badge&logo=kofi&logoColor=white" alt="Support Whisper on Ko-fi" height="36"></a>
<a href="https://github.com/sponsors/Nyancat-Labs"><img src="https://img.shields.io/badge/GitHub%20Sponsors-Nyancat%20Labs-EA4AAA?style=for-the-badge&logo=githubsponsors&logoColor=white" alt="Sponsor Nyancat Labs on GitHub" height="36"></a>
