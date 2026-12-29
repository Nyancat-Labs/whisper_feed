# What Whisper does

The full list. The [README](../README.md) has the short version.

**Sources you control**
- Add a feed by address, or paste a *website* and Whisper finds the feed - it
  knows how to dig the feed address out of a YouTube channel page
- Import OPML, or point it at your **browser's bookmarks** and it works out
  which of those sites publish feeds, grouped by site, probed at the origin
- A starter list you can take or leave, and remove entirely
- A **feed library** that ships with the app, so browsing it tells nobody what
  you are looking for: 39 topics - including Rugby, Formula 1 & Motorsport,
  Golf, Forex and Crypto - and 50 countries. A collection opens with nothing
  ticked; tick what you want, or select all. Every address in the newest
  collections was fetched and checked before it went in
- **Your order for categories**: hold a category on the sources screen and
  drag it; the chips in the feed and on the launcher panel follow
- Multi-select for bulk work: categories, enable, disable, delete, clear
  articles, and find feeds you have added twice under different names
- Broken feeds are surfaced rather than left looking quiet, and Whisper will
  go and look for the feed's new address

**Reading**
- Four layouts - Cards, Magazine, List, Mosaic
- Each article's category, source and age on one line under the headline
- Category buttons that work like tabs: one category at a time, or All
- Article size earned rather than positional: recency, your own reading habits
  and whether several sources are covering one story
- **Today**, **Yesterday** and the days before as headings, with the time of
  the last update beside the first
- Search over headlines, sources and summaries, offline, within the selected
  category or across all of them; tap a source's name to see only that source
- Blocked words hide articles whose headline, summary or author contains one,
  as a whole word ("sport" doesn't catch "transport")
- Mark read on scroll, with read articles dimmed or hidden as you prefer
- Mark as read from the filter sheet - everything, or only what is older than
  1, 24 or 48 hours - with Undo straight away
- Breaking stories: several sources on one story become one lead card, and it
  can stay at the top until you scroll past it; optionally, a notification
  when one breaks (a few a day at most)
- **Read later**: save an article and the whole of it, pictures included, is
  downloaded at once and kept, readable offline, until you remove it
- Pinning, and full article text fetched per-feed or globally (with any
  source left out), and kept for reading offline
- Articles open in the reader, in a tab of your browser on top of Whisper, or
  in the browser app, for all sources or one at a time

**Phones and tablets**
- On a tablet the feed spreads into columns sized to the screen - two, three or
  four, depending on the layout and the width
- Open an article and it sits beside the feed rather than replacing it
- A lead story spans two columns at most, so it reads as a headline rather
  than a banner
- Tuned on an older tablet as well as a new phone: on slower devices photos
  are decoded two at a time, so scrolling stays smooth

**Personalisation you can see** - the part nothing else does
- Tap through to **why** an article was given the size it was: recency, how
  often you read that source, whether several sources are covering one story
- More like this / less like this, and a screen showing exactly what the app
  has learned, per source, with a reset that actually resets
- Chronological order is always available, and is the default

**The glance row**
- Weather and sunrise/sunset, optional and off by default
- **No location permission.** You type a place name, and the coordinates are
  rounded to about ten kilometres before a forecast is requested

**Sync and backup**
- Two-way sync with your own **FreshRSS** server: subscriptions, read and
  unread, and saved articles. [Run your own FreshRSS](SYNC_SERVER_FRESHRSS.md)
- With a sync server, articles come from it, so what its filters hide stays
  hidden. The phone fetches any feed the server doesn't carry, and all of them
  when the server can't be reached. A switch on the Account page turns it off
  ([what syncs](SYNC_SERVER_FRESHRSS.md#what-syncs-and-what-doesnt))
- After every sync, a summary of what it did - feeds on the server, reads sent
  and received - plus totals for the day, and any feed the server would not
  take, with the reason
- Hourly by default, with Wi-Fi-only and charging-only options; pull down or
  tap **Sync now** to go at once
- OPML and settings backup to a folder you choose, on a schedule, with a
  button to stop it
- Android backup, off by default and asked separately for Google's cloud
  (sources, settings and saved articles) and for phone-to-phone transfer
  (everything but the sign-in)

**When something is wrong**
- Feeds that stop working are flagged, with their last five fetches and the
  error from each
- A notification only when sync is actually stuck, not for every hiccup
- **About → Report a problem** sends a report by email or saves it to
  Downloads, to read or share. It holds counts and settings, never what you
  searched for or the addresses you typed

## Principles

- Material 3 throughout, with Material You dynamic colour and light/dark/system
- **Local-first.** Room is the source of truth: everything stays on your
  phone, articles you save can be read offline, and it needs no account
- **You own your sources.** Add, remove, edit, categorise, mute, import, export
- **Transparent personalisation**, inspectable and resettable, never a
  mandatory opaque algorithm
- OPML-compatible, never Feedly-dependent
- **No adverts, no sponsored stories, no analytics, no telemetry.** Not as a
  default - there is no such code in the app at all

## What Whisper will not do

Whisper does not ingest, scrape or synchronise your actual Google Discover
stream. There is no supported public API for it, and the alternatives -
scraping the Google app, accessibility hacks, reverse-engineering private
endpoints - are brittle and inappropriate. The goal is to reproduce the
*quality of the experience* with sources you control.
