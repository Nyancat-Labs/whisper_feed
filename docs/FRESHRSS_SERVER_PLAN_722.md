# Server-side check for the new FreshRSS matching (Szept 722)

*For a Claude session on the owner's home server, where the FreshRSS test
server runs. It has no context on the Android app; this page is enough.
Background on the test server: [`FRESHRSS_TEST_SERVER.md`](FRESHRSS_TEST_SERVER.md).*

## Why

GitHub #33: a reader with about a hundred FreshRSS feeds and about 300 filters
that mark articles read saw none of that read state on new articles in
Whisper. Whisper fetches articles from the feeds itself and matches them to
the server's items by link. The old match read the server's whole reading
list oldest first, only on Wi-Fi, and never reached the newest articles. Many
of the server's feeds were ones Whisper can't fetch (plain http, scraped
pages), and their items filled the pages.

Branch `feature/freshrss-matching` adds a step that asks each feed with new,
unmatched articles for just its newest items:

    GET reader/api/0/stream/contents/feed/<id>?n=10..50&ot=<seconds>&output=json

That assumes three things about FreshRSS, which this check confirms:

1. Items come newest first without `r=o`.
2. `ot` filters on when **the server** fetched the item (the app reaches back
   to the publication date to allow for that). Confirmed on FreshRSS 1.31
   (11 December): `ot` means "fetched since, or read or starred since", so an
   older item whose state changed also comes back, after the new ones.
3. Every item has a link in `alternate[0].href`.

You don't change the app. Report what you find; a fix belongs in Whisper.

## Rules

- This repository is public. Anything you write back goes in `results-722.md`
  and holds counts and times only: no hostnames, addresses, user names, feed
  addresses, titles or links. The probe script already reports feeds as F1, F2…
- Credentials go in environment variables for the one shell, never in a file,
  a log, chat or Szept.
- Ask the owner before deleting anything on the server, restarting it, or
  changing another user's settings.

## Part 1: preflight (5 minutes)

1. Find the FreshRSS container and its version (`docker ps`, then the version
   in Settings → About, or `docker exec <container> cat /var/www/FreshRSS/constants.php | grep FRESHRSS_VERSION`).
   You should see a running container and a version number.
2. Use a FreshRSS user for the test phone only, never the one the owner's
   daily phone signs in as: part 2 adds a filter and broken feeds, and Whisper
   copies the server's feeds onto every phone signed in as that user. If there
   isn't one, ask the owner, then create `whisper-test` (Administration →
   Users in the web UI, or the CLI's `create-user.php`; check its `--help` for
   the flags in this version). The owner types its password and API password
   themselves. Then, logged in as that user: Settings → Authentication →
   "Allow API access" on, and Settings → Profile → API password set.
   You should see the user listed under Administration → Users.
3. Subscribe that user to 5–10 ordinary https feeds (news sites, blogs) so
   the phone has something to match. Tell the owner they're there.

## Part 2: set up #33's conditions on that user (15 minutes)

On the test user from part 1. Skip any of these that already exist.

1. **A read filter.** Pick a feed the phone also fetches, with several items a
   day. In its settings, under filter actions, add "mark as read" for
   `intitle:<a word common in its titles>`. Note the word for the report.
   You should see matching items in that feed turn read after the next refresh.
2. **Feeds Whisper can't fetch.** Add two or three feeds served over plain
   http only (check: `curl -sI https://…` fails, `curl -sI http://…` works),
   and, if the version supports it, one "HTML + XPath" scraped page. These fill
   the reading list the way they did for the #33 user.
3. Let the server refresh once (`CRON_MIN`, or Actualise in the web UI).

## Part 3: run the probe (5 minutes)

The script is `docs/freshrss/match_probe.py` on branch
`feature/freshrss-matching` (Python 3 standard library only). Run it on the
server so it reaches FreshRSS the way the phone does:

```sh
read -r  -p "FreshRSS API URL (ends greader.php): " FRESHRSS_URL
read -r  -p "User: " FRESHRSS_USER
read -rs -p "API password: " FRESHRSS_API_PASSWORD; echo
export FRESHRSS_URL FRESHRSS_USER FRESHRSS_API_PASSWORD
python3 match_probe.py > results-722.md
unset FRESHRSS_API_PASSWORD
```

You should see a table with one row per feed. Read its "What to read from
this" section and add a line under it for each point: pass or fail, with the
numbers.

## Part 4: watch the phone's sync (10 minutes, with the owner)

The owner installs the branch preview on the test phone and pulls down to sync.
Meanwhile, count what the server was asked (Apache logs to the container's
output; the auth token is a header, so it isn't in these lines):

```sh
docker logs --since 10m <container> 2>&1 | grep -c 'stream/contents/feed'
docker logs --since 10m <container> 2>&1 | grep -c 'reading-list'
docker logs --since 10m <container> 2>&1 | grep 'stream/contents' | awk '{print $9}' | sort | uniq -c
```

You should see one `stream/contents/feed` request per feed with new articles
(at most 40 on Wi-Fi), all status 200, before any `reading-list` request. On
mobile data you should see a few feed requests and no `reading-list` at all.

Add to `results-722.md`: the three counts, and the line from Whisper's sync
history that starts "recent match read" (in the sync log of the app's
"Export diagnostics" report, which the owner sends you).

## Part 5: the filter reaches the phone

After that sync, an article the filter marked read on the server should show as
read on the phone. Ask the owner to check one; note yes or no in the results.

## What to send back

`results-722.md`, to the owner, who saves it under `archive/files/` and
passes it to the Claude session working on the app. Anything that failed goes
in as one line each, with the numbers; the app side files the Szept items.
