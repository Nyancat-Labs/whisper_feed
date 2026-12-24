# Play Console: Data safety and data deletion (Szept 879)

Draft, 20 December 2026, from the source, checked the same day against
Google's help page "Provide information for Google Play's Data safety
section" (Play Console Help, answer 10787469), including its FAQ.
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
| Feed, article and image requests (IP, user agent) | the sites the reader added; a YouTube video's preview picture from img.youtube.com | the reader's subscriptions |
| Username and password, then a sign-in token | the reader's own sync server, over HTTPS (plain http only to a home-network address, from 1.0.9) | the reader, Account page |
| A typed place name, then coordinates rounded to ~1 km (from 1.0.9 ~10 km, Szept 892) | Open-Meteo, only with the glance row on | the reader, off by default |
| Diagnostics report | wherever the reader sends it from Android's share sheet | the reader, each time |
| Update check (GitHub copies only, not the Play build) | api.github.com | the reader, off by default |

No analytics, crash-reporting, advertising or tracking library; no server of
our own; no device IDs.

## What Google's rules say (20 December 2026)

- **"Collect" means transmitting data off the device**, to anyone, not only
  to the developer. Out of scope: data only processed on the device, and
  end-to-end encrypted data. There is no exemption for a server the reader
  runs (the Drive/Dropbox exemption needs the app never to access the data,
  and Whisper syncs it).
- **Ephemeral**: data sent off the device only to serve a request in real time
  is still entered on the form, but not shown on the listing. Google's own
  example is a weather app sending location to fetch the weather.
- **Location**: approximate means an area of 3 km² or more; anything smaller
  is precise. Up to 1.0.8 Whisper rounds to two decimals (about 1.1 × 0.7 km),
  which is **precise**. From 1.0.9 it rounds to one decimal (about 11 × 7 km,
  Szept 892), which is **approximate**.
- **Sharing** excludes transfers the reader starts and expects ("user-initiated
  action"), such as sending diagnostics through the share sheet.
- **IP addresses** need declaring only if used, for example to work out
  location. Whisper doesn't.
- **Deletion**: no set mechanism. An in-app feature, a contact form or an
  email address all count. Answering Yes gives the listing the deletion badge.

## What the form held on 20 December 2026 (export)

Collects or shares: Yes. Encrypted in transit: Yes. Account creation: none in
the app; users sign in with accounts made outside it ("Accounts on the
user's own self-hosted FreshRSS or Miniflux server"). Data types: User IDs
(collected, optional, app functionality), Approximate location (collected,
ephemeral, optional, app functionality) and **App interactions** (collected,
ephemeral, optional, app functionality: the read and saved marks sent to the
sync server, which this draft first missed; keep it). Deletion question:
**unanswered**, which is what puts "no information about data deletion" on
the listing. Changes imported on 20 December (CSV, 7 answers): deletion Yes with the URL
below, and Precise location added beside Approximate (the typed place is
city-level; the coordinates sent are ~1 km), with the same answers:
collected, ephemeral, optional, app functionality. Untick Precise once 1.0.9
(one decimal) is on every track. App interactions changed to **not**
ephemeral (the sync server keeps read and saved marks), so the listing shows
"App activity". Sent for review the same evening.

## Suggested answers

**Does the app collect or share any of the required user data types?** Yes:

- *Personal info → User IDs* (the sync-server username): collected, not
  shared, optional (only with a sync server). Purpose: App functionality
  (and Account management). Not ephemeral: it's kept on the phone and the
  server keeps its own account. This is the "Personal info" already on the
  listing, and it is right.
- *Location → Precise location* while 1.0.8 is on Play (the glance row's
  place, sent to Open-Meteo rounded to about 1 km); **Approximate location**
  once 1.0.9 has replaced it on every track (one decimal, Szept 892).
  Collected, not shared (the reader turns the row on and types the place: a
  user-initiated action), optional, **processed ephemerally: Yes** (sent only
  to fetch the forecast). Purpose: App functionality. Because it is
  ephemeral, it doesn't show on the listing.
- Not declared: feed, article and image requests (the open web, and the
  reader's own subscriptions); IP addresses (not used); diagnostics (sent by
  the reader through another app: user-initiated, not collected by Whisper);
  the backup files (written to a folder the reader picks, Whisper's own data
  on the reader's storage); the GitHub update check (not in the Play build).

"No data collected" is **not** a defensible answer: the username leaves the
phone.

**Is all collected data encrypted in transit?** Yes for the Play build today
(1.0.8 refuses plain http; Open-Meteo is https). 1.0.9 allows plain http to a
home-network sync server, so the username and password can cross the home
network unencrypted: answer **No** once 1.0.9 is on Play (the form covers
every version Play distributes).

**Do you provide a way for users to request that their data is deleted?**
**Yes.** Delete data URL: https://github.com/Nyancat-Labs/whisper_feed/blob/main/PRIVACY.md#your-rights . On the phone: sign out on the Account page (removes the username and
token), the glance row off, clear storage or uninstall. Anything else: the
email address in PRIVACY.md. The sync server's own account is deleted on that
server, by whoever runs it.

**Delete-account URL**: Google's account-deletion rule is for apps that let
people create an account; Whisper signs in to an existing server and has no
sign-up. If the form asks anyway, use PRIVACY.md's "Your rights" section.
(Not on the page checked; **check** in Play Console.)

## Before 1.0.9 reaches Play

PRIVACY.md updated 21 December 2026 (Szept 891): reviewed for 1.0.9, with
plain http to a home-network sync server (641), articles from the sync server
by default (837, 716) and the coarser weather rounding (892), each marked
"from 1.0.9". Re-checked the answers above against it: articles from the
sync server add no data type (the phone downloads them; what it sends, the
sign-in, read and saved marks, was already declared under User IDs and App
interactions). Two changes in Play Console once 1.0.9 is on Play, as above:
"Encrypted in transit" to **No**, and untick Precise location.
