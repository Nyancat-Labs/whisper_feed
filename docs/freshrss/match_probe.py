#!/usr/bin/env python3
"""
Asks a FreshRSS server what Whisper's sync asks it, and says what came back.

For Szept 722 (GitHub #33): Whisper matches new articles feed by feed, newest
first, from a start time (`ot`). This checks the server answers that the way
Whisper assumes, and measures what it costs. Standard library only.

Credentials come from the environment and are never printed:
    FRESHRSS_URL           e.g. https://rss.example.org/api/greader.php
    FRESHRSS_USER          the FreshRSS user the test phone signs in as
    FRESHRSS_API_PASSWORD  that user's API password (not the web one)

    python3 match_probe.py > results-722.md

The report names feeds F1, F2, ... and holds counts and times only: no
addresses, titles or links, so it can be pasted anywhere.
"""
import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

HOURS = 3600
WINDOW = 48 * HOURS          # RECENT_MATCH_WINDOW_MS in the app
PER_FEED = 20                # a typical ask; the app asks 10 to 50
READING_LIST_PAGE = 250      # MAP_PAGE_SIZE in the app
MAX_FEEDS = int(os.environ.get("PROBE_MAX_FEEDS", "100"))


def env(name):
    value = os.environ.get(name, "").strip()
    if not value:
        sys.exit(f"Set {name} first (see the top of this file).")
    return value


BASE = env("FRESHRSS_URL").rstrip("/")
USER = env("FRESHRSS_USER")
PASSWORD = env("FRESHRSS_API_PASSWORD")


def request(path, params=None, data=None, auth=None):
    url = f"{BASE}/{path}"
    if params:
        url += "?" + urllib.parse.urlencode(params)
    body = urllib.parse.urlencode(data).encode() if data is not None else None
    req = urllib.request.Request(url, data=body)
    req.add_header("User-Agent", "whisper-match-probe")
    if auth:
        req.add_header("Authorization", f"GoogleLogin auth={auth}")
    started = time.monotonic()
    try:
        with urllib.request.urlopen(req, timeout=60) as resp:
            raw = resp.read()
            status = resp.status
    except urllib.error.HTTPError as e:
        raw, status = e.read(), e.code
    return status, raw, int((time.monotonic() - started) * 1000)


def sign_in():
    status, raw, _ = request("accounts/ClientLogin", data={"Email": USER, "Passwd": PASSWORD})
    if status != 200:
        sys.exit(f"Sign-in failed: HTTP {status}. Check API access is on and the API password is used.")
    for line in raw.decode(errors="replace").splitlines():
        if line.startswith("Auth="):
            return line[5:]
    sys.exit("Sign-in answered without an Auth= line.")


def micros(item, key):
    try:
        return int(item.get(key, 0))
    except (TypeError, ValueError):
        return 0


def crawl_s(item):
    if item.get("crawlTimeMsec"):
        return micros(item, "crawlTimeMsec") // 1000
    return micros(item, "timestampUsec") // 1_000_000


def main():
    auth = sign_in()
    now = int(time.time())
    ot = now - WINDOW
    out = ["# Match probe (Szept 722)", "", f"Run at {time.strftime('%Y-%m-%d %H:%M %Z')}.", ""]

    status, raw, ms = request("reader/api/0/subscription/list", {"output": "json"}, auth=auth)
    subs = json.loads(raw).get("subscriptions", []) if status == 200 else []
    out += [f"Subscriptions: HTTP {status}, {len(subs)} feeds, {len(raw)} bytes, {ms} ms.", ""]

    out += [
        "## Per feed, newest first, from 48 h ago (what the app's new step asks)",
        "",
        "| Feed | HTTP | Items | Bytes | ms | Newest first | Fetched before ot | Published before ot | Without link |",
        "|---|---|---|---|---|---|---|---|---|",
    ]
    totals = {"items": 0, "bytes": 0, "ms": 0, "asked": 0, "empty": 0, "order_bad": 0, "crawl_old": 0, "pub_old": 0, "nolink": 0}
    for n, sub in enumerate(subs[:MAX_FEEDS], start=1):
        stream = sub.get("id", "")
        status, raw, ms = request(
            "reader/api/0/stream/contents/" + urllib.parse.quote(stream, safe=""),
            {"n": PER_FEED, "output": "json", "ot": ot}, auth=auth,
        )
        items = json.loads(raw).get("items", []) if status == 200 else []
        crawls = [crawl_s(i) for i in items]
        newest_first = all(a >= b for a, b in zip(crawls, crawls[1:]))
        crawl_old = sum(1 for c in crawls if c and c < ot)
        pub_old = sum(1 for i in items if 0 < int(i.get("published", 0) or 0) < ot)
        nolink = sum(1 for i in items if not any(a.get("href") for a in i.get("alternate", []) or []))
        totals["asked"] += 1
        totals["items"] += len(items)
        totals["bytes"] += len(raw)
        totals["ms"] += ms
        totals["empty"] += 0 if items else 1
        totals["order_bad"] += 0 if newest_first else 1
        totals["crawl_old"] += crawl_old
        totals["pub_old"] += pub_old
        totals["nolink"] += nolink
        out.append(
            f"| F{n} | {status} | {len(items)} | {len(raw)} | {ms} | {'yes' if newest_first else 'NO'} "
            f"| {crawl_old} | {pub_old} | {nolink} |"
        )
    per_item = totals["bytes"] // totals["items"] if totals["items"] else 0
    out += [
        "",
        f"Totals: {totals['asked']} feeds asked, {totals['empty']} with nothing in the window, "
        f"{totals['items']} items, {totals['bytes']} bytes (about {per_item} per item), {totals['ms']} ms.",
        f"Out of order: {totals['order_bad']} feeds. Items fetched by the server before ot: {totals['crawl_old']}. "
        f"Items published before ot: {totals['pub_old']}. Items without a link: {totals['nolink']}.",
        "",
    ]

    status, raw, ms = request(
        "reader/api/0/stream/contents/" + urllib.parse.quote("user/-/state/com.google/reading-list", safe=""),
        {"n": READING_LIST_PAGE, "output": "json", "ot": ot, "r": "o"}, auth=auth,
    )
    items = json.loads(raw).get("items", []) if status == 200 else []
    out += [
        "## Reading list, oldest first (what the full match asks)",
        "",
        f"One page: HTTP {status}, {len(items)} items, {len(raw)} bytes, {ms} ms, "
        f"continuation {'yes' if status == 200 and json.loads(raw).get('continuation') else 'no'}.",
        "",
        "## What to read from this",
        "",
        "- Newest first must be yes for every feed: the app asks for the newest N.",
        "- 'Fetched before ot' is usually 0. FreshRSS 1.31 also returns older items whose read or",
        "  starred state changed since ot; those sort last. 'Published before ot' above 0 shows",
        "  `ot` uses fetch time, not publication.",
        "- 'Without link' should be 0: the app matches by link.",
        "- Bytes per item times 100 is what the step costs on mobile data at most.",
    ]
    print("\n".join(out))


if __name__ == "__main__":
    main()
