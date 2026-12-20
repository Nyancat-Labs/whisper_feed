# Play Console: Data safety and data deletion (Szept 879)

Draft, 20 December 2026, from the source (not from Play's help pages, which
weren't reachable from the session: check the points marked **Check**).
Where it goes: Play Console → Whisper → Policy → App content → Data safety.
Nothing here needs an app change or a store-description change.

## Why the listing says what it says

- **"Collects 1 type of data: Personal info"** is not worked out by Google
  from the app. It is what the Data safety form says, filled in at launch.
  Whisper has no sign-up: the only "account" is the reader's own FreshRSS (or
  other Google Reader–compatible) server, and the username and password go to
  that server, never to Nyancat Labs.
- **"The developer hasn't provided information about data deletion"** shows
  because the form's deletion answer is "No" or empty. A text in the store
  description doesn't change it; only the form does.

## What actually leaves the phone (from the source and PRIVACY.md)

| What | Where it goes | Who started it |
|---|---|---|
| Feed, article and image requests (IP, user agent) | the sites the reader added | the reader's subscriptions |
| Username and password, then a sign-in token | the reader's own sync server, over HTTPS (plain http only to a home-network address, from 1.0.9) | the reader, Account page |
| A typed place name, then coordinates rounded to ~1 km | Open-Meteo, only with the glance row on | the reader, off by default |
| Diagnostics report | wherever the reader sends it from Android's share sheet | the reader, each time |
| Update check (GitHub copies only, not the Play build) | api.github.com | the reader, off by default |

No analytics, crash-reporting, advertising or tracking library; no server of
our own; no device IDs.

## Suggested answers

**Does the app collect or share any of the required user data types?**

Two honest ways to answer; the owner chooses:

- **A. Strict (recommended).** Yes, with two optional types:
  - *Location → Approximate location*: collected, not shared, optional (glance
    row), processed ephemerally: **Check** that the ephemeral box fits, since
    Open-Meteo's own logs are outside our control. Purpose: App functionality.
  - *Personal info → User IDs* (the sync-server username): collected, not
    shared, optional (sync server). Purpose: App functionality. Keep this only
    if Google counts a server the reader runs as collection (**Check**: the
    help page's definition of "collection" and its exemptions). If it doesn't,
    drop it and only Approximate location remains.
- **B. Minimal.** No data collected: nothing reaches the developer, the sync
  server is the reader's own, and Open-Meteo is a request the reader turns on.
  Cleaner listing, but weaker if Google reviews it, because the Open-Meteo
  request does go to a third party.

Diagnostics shared through the share sheet are the reader's own action in
another app, so they aren't collection by Whisper (**Check**).

**Is all collected data encrypted in transit?** Yes for Open-Meteo and for
any public sync server. From 1.0.9 a sync server on the home network may use
plain http. **Check**: if the form counts that, answer No once 1.0.9 is out,
or keep Yes with the reasoning that the traffic never leaves the home network.
Decide before 1.0.9 goes to Play.

**Do you provide a way for users to request that their data is deleted?**
Yes. Nothing is held by Nyancat Labs. On the phone: remove a source (its
articles go), clear storage, or uninstall. Sync-server data is deleted on
that server. Requests and questions: the contact address in PRIVACY.md.

**Delete-account URL**: only required for apps that let users create an
account; Whisper doesn't (**Check** the form doesn't insist). If it asks for
a page anyway, use PRIVACY.md's "Your rights" section.

## Before 1.0.9 reaches Play

PRIVACY.md still says plain http is refused outright and was last reviewed for
1.0.6. 1.0.9 allows http to a home-network sync server (641) and reads
articles from the sync server by default (837). Update it, and the Data safety
answers above if they change, before the 1.0.9 release.
