#!/usr/bin/env python3
"""
Checks every feed in Whisper's bundled library (app/src/main/assets/library)
and reports, pack by pack, what a new reader picking it would get.

    python3 -I scripts/library-check.py [--quiet-days 90] [--workers 12] [--only PACK ...]

Writes out/library-check/report.md (by pack, problems first) and
out/library-check/results.json, and prints a summary. Changes nothing:
replacing a feed is done by hand, to the rules in docs/FEED_LIBRARY.md.

Each address is fetched as the app fetches feeds (its User-Agent and Accept),
following redirects, and sorted into:

  ok        a real feed, over https, with a post in the last --quiet-days days
  undated   a real feed with items but no dates to judge it by
  quiet     a real feed, but nothing new in --quiet-days days
  empty     a real feed with no items
  http      it ends on plain http, which the app refuses (no cleartext)
  moved     it answers with a web page, not a feed: the feed has moved or gone
  dead      404, 410, DNS, certificate or connection failure
  unknown   blocked from here (403, 429, 503, a bot wall, this machine's own
            network rules) or timed out: probably fine on a phone, never
            grounds for removal on its own

Only dead, moved, http and empty are reasons to replace a feed; quiet is a
reason to look.
"""
import argparse
import concurrent.futures
import email.utils
import gzip
import json
import re
import ssl
import sys
import time
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LIBRARY = ROOT / "app/src/main/assets/library"
OUT = ROOT / "out/library-check"

# As HttpIdentity.FEED_AGENT and FEED_ACCEPT, so sites see what the app sends.
AGENT = "Mozilla/5.0 (compatible; Whisper/library-check; +https://github.com/Nyancat-Labs/whisper_feed)"
ACCEPT = ("application/atom+xml,application/rss+xml,application/xml;q=0.9,"
          "application/feed+json,text/xml;q=0.8,*/*;q=0.5")
TIMEOUT = 25
MAX_BYTES = 48 * 1024 * 1024  # podcast feeds run to tens of megabytes
ORDER = ["dead", "moved", "http", "empty", "quiet", "unknown", "undated", "ok"]
REPLACE = {"dead", "moved", "http", "empty"}

# Pages that stand in for the feed while a site checks for robots.
BOT_WALL = ("just a moment", "attention required", "captcha", "access denied",
            "are you a robot", "cf-browser-verification", "enable javascript and cookies",
            "verify you are human", "request unsuccessful")

OUTLINE = re.compile(r"<outline\b[^>]*>", re.S)
ATTR = re.compile(r'(\w+)="([^"]*)"')
BARE_AMP = re.compile(r"&(?!(?:#\d+|#x[0-9a-fA-F]+|[A-Za-z][A-Za-z0-9]*);)")


def feeds_in(opml: Path):
    """(title, url) for every feed in an OPML pack, read leniently: some packs
    carry bare ampersands and stray quotes, which a strict parser rejects."""
    text = opml.read_text(encoding="utf-8", errors="replace")
    for tag in OUTLINE.findall(text):
        attrs = dict(ATTR.findall(tag))
        url = attrs.get("xmlUrl")
        if url:
            title = attrs.get("title") or attrs.get("text") or url
            yield title.replace("&amp;", "&"), url.replace("&amp;", "&")


def local(tag: str) -> str:
    return tag.rsplit("}", 1)[-1].lower()


def parse_date(s: str):
    s = (s or "").strip()
    if not s:
        return None
    try:
        d = email.utils.parsedate_to_datetime(s)
    except (TypeError, ValueError, IndexError):
        d = None
    if d is None:
        try:
            d = datetime.fromisoformat(s.replace("Z", "+00:00"))
        except ValueError:
            return None
    if d.tzinfo is None:
        d = d.replace(tzinfo=timezone.utc)
    return d


def read_feed(body: bytes):
    """(kind, item count, newest date) or None if this is not a feed."""
    head = body[:2048].lstrip().lower()
    if head.startswith(b"{"):
        try:
            doc = json.loads(body.decode("utf-8", "replace"))
        except ValueError:
            return None
        if "jsonfeed" not in str(doc.get("version", "")):
            return None
        items = doc.get("items") or []
        dates = [parse_date(i.get("date_published") or i.get("date_modified") or "") for i in items]
        return "json", len(items), max((d for d in dates if d), default=None)
    if b"<html" in head or b"<!doctype html" in head:
        return None
    text = body.decode("utf-8", "replace")
    try:
        root = ET.fromstring(BARE_AMP.sub("&amp;", text).encode("utf-8"))
    except ET.ParseError:
        # A feed this script cannot read is not a moved feed: the app's
        # parser (Rome) is more forgiving than ElementTree.
        if re.search(rb"<(rss|feed|rdf:RDF)\b", body[:4096]):
            return "unreadable", -1, None
        return None
    kind = local(root.tag)
    if kind not in ("rss", "feed", "rdf"):
        return None
    items = [e for e in root.iter() if local(e.tag) in ("item", "entry")]
    newest = None
    for item in items:
        for child in item:
            if local(child.tag) in ("pubdate", "published", "updated", "date"):
                d = parse_date(child.text or "")
                if d and (newest is None or d > newest):
                    newest = d
    return kind, len(items), newest


def check(url: str, quiet_days: int):
    if not url.lower().startswith(("http://", "https://")):
        return {"status": "dead", "why": "not a web address"}
    req = urllib.request.Request(url, headers={"User-Agent": AGENT, "Accept": ACCEPT})
    try:
        with urllib.request.urlopen(req, timeout=TIMEOUT, context=ssl.create_default_context()) as r:
            final = r.geturl()
            body = r.read(MAX_BYTES)
            # Some servers compress whether asked or not; the app's OkHttp
            # undoes that by itself, so this does too.
            if body[:2] == b"\x1f\x8b":
                try:
                    body = gzip.decompress(body)
                except (OSError, EOFError):
                    pass
    except urllib.error.HTTPError as e:
        if e.code in (404, 410):
            return {"status": "dead", "why": f"HTTP {e.code}"}
        return {"status": "unknown", "why": f"HTTP {e.code}"}
    except (urllib.error.URLError, TimeoutError, ConnectionError, OSError) as e:
        why = str(getattr(e, "reason", e))
        low = why.lower()
        if any(w in low for w in ("tunnel connection failed", "timed out", "403", "reset by peer")):
            return {"status": "unknown", "why": why[:80]}
        return {"status": "dead", "why": why[:80]}
    if final.lower().startswith("http://"):
        return {"status": "http", "why": f"ends on {final[:80]}", "final": final}
    feed = read_feed(body)
    if feed is None:
        page = body[:20000].decode("utf-8", "replace").lower()
        if any(w in page for w in BOT_WALL):
            return {"status": "unknown", "why": "a bot check, not the feed", "final": final}
        return {"status": "moved", "why": "answered with a web page, not a feed", "final": final}
    kind, count, newest = feed
    if count < 0:
        return {"status": "unknown", "why": "looks like a feed this script cannot parse", "final": final}
    out = {"kind": kind, "items": count, "final": final}
    if count == 0:
        return {**out, "status": "empty", "why": "a feed with no items"}
    if newest is None:
        return {**out, "status": "undated", "why": f"{count} items, no dates"}
    age = (datetime.now(timezone.utc) - newest).days
    out["newest"] = newest.date().isoformat()
    if age > quiet_days:
        return {**out, "status": "quiet", "why": f"newest post {age} days ago"}
    return {**out, "status": "ok", "why": f"newest post {max(age, 0)} days ago"}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--quiet-days", type=int, default=90)
    ap.add_argument("--workers", type=int, default=12)
    ap.add_argument("--only", nargs="*", help="pack names, e.g. apple ireland")
    args = ap.parse_args()

    packs = sorted(LIBRARY.glob("*.opml"))
    if args.only:
        packs = [p for p in packs if p.stem in args.only]
    jobs = [(p.stem, title, url) for p in packs for title, url in feeds_in(p)]
    unique = sorted({url for _, _, url in jobs})
    print(f"{len(packs)} packs, {len(jobs)} entries, {len(unique)} addresses", file=sys.stderr)

    started = time.time()
    results = {}
    with concurrent.futures.ThreadPoolExecutor(args.workers) as pool:
        futures = {pool.submit(check, url, args.quiet_days): url for url in unique}
        for n, f in enumerate(concurrent.futures.as_completed(futures), 1):
            results[futures[f]] = f.result()
            if n % 100 == 0:
                print(f"  {n}/{len(unique)}", file=sys.stderr)

    OUT.mkdir(parents=True, exist_ok=True)
    rows = [{"pack": pack, "title": title, "url": url, **results[url]} for pack, title, url in jobs]
    (OUT / "results.json").write_text(json.dumps(rows, indent=1, ensure_ascii=False))

    totals = {s: sum(1 for u in unique if results[u]["status"] == s) for s in ORDER}
    lines = [f"# Feed library check, {datetime.now().date().isoformat()}", "",
             f"{len(unique)} addresses in {len(packs)} packs, quiet after {args.quiet_days} days, "
             f"{time.time() - started:.0f} s.", "",
             "| " + " | ".join(ORDER) + " |", "|" + "---|" * len(ORDER),
             "| " + " | ".join(str(totals[s]) for s in ORDER) + " |", "",
             "Replace: dead, moved, http, empty. Look at: quiet. Unknown is this machine, not the feed.", ""]
    for pack in sorted({r["pack"] for r in rows}):
        mine = [r for r in rows if r["pack"] == pack and r["status"] != "ok"]
        if not mine:
            continue
        n = sum(1 for r in rows if r["pack"] == pack)
        lines.append(f"## {pack} ({len(mine)} of {n} not ok)")
        for r in sorted(mine, key=lambda r: ORDER.index(r["status"])):
            lines.append(f"- **{r['status']}** {r['title']}: {r['why']}  \n  {r['url']}")
        lines.append("")
    (OUT / "report.md").write_text("\n".join(lines))

    print(" ".join(f"{s} {totals[s]}" for s in ORDER))
    print(f"to replace: {sum(totals[s] for s in REPLACE)}; report: {OUT / 'report.md'}")


if __name__ == "__main__":
    main()
