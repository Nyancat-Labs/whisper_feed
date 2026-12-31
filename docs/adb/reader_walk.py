#!/usr/bin/env python3
"""The reader walk (docs/ADB_PLAN_reader-walk.md): open many articles in the reader
on the test phone, and mark what looks wrong. Standard library only; it calls adb
(the phone is pinned by ANDROID_SERIAL) and, where it's there, ImageMagick's montage.

  reader_walk.py pick <db copy> <list.tsv> --seed 1 [-n 50] [--per-source 3]
                 [--skip old.tsv ...] [--first <part of an address>]
  reader_walk.py run <list.tsv> <out folder> [--screens 8]
  reader_walk.py report <out folder> [--eyes 5]

`run` can be stopped and started again: articles already in results.jsonl are left
out. Lists, results and pictures hold sources and addresses: they stay on the rig.

A screen dump says how much room a picture was given, not what was drawn in it (Szept
1166: 165 px of room, 94 drawn). So each picture is also measured on the screenshot.
"""
import argparse
import json
import os
import random
import re
import shutil
import sqlite3
import statistics
import struct
import subprocess
import sys
import time
import unicodedata
import xml.etree.ElementTree as ET
import zlib

P = "com.nyancatlabs.whisper.dev"
LINK = "nf-navigation://androidx.navigation/article_page/"
NEAR = 4            # this close to the background's colour counts as background
NARROW = 0.90       # of the column
SHORT = 300         # characters
# The loading pictures (drawable-nodpi/placeholder_article_*), as 6 x 3 mean colours:
#   convert <file> -alpha off -resize '6x3!' -depth 8 txt:-
WAVES = {"light": "F8FBFE F8FBFE F7FAFE F5F8FE F4F8FD F3F9FE E0EBF7 E6EBF6 E3E7F6 DAE2F6 D6E1F6 D4E3F8 EAEFF7 EBF0F8 EDF1F8 ECF0F7 EBEEF6 EAEDF6", "dark": "061430 061430 061431 061533 091936 0B1C37 182E56 12244D 122251 13285E 152D63 1B3668 0E1D41 0D1C3F 0D1C3D 0E1C3E 0E1C3F 0E1C41"}
CODE = re.compile(r"&(?:amp|lt|gt|quot|nbsp|apos|#x?[0-9a-fA-F]+);|</?(?:p|div|span|a|img|br|figure|script|style|iframe|li|ul)\b[^>\n]{0,200}>"
                  r"|\{\"|\"\}|\bfunction\s*\(|\[/?(?:caption|embed|gallery)\b|\bvar \w+ ?=")


def adb(*args, binary=False, timeout=60):
    out = subprocess.run(("adb",) + args, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, timeout=timeout).stdout
    return out if binary else out.decode("utf-8", "replace").replace("\r", "")


def plain(s):
    return re.sub(r"\s+", " ", unicodedata.normalize("NFKC", s)).strip()


# --- the screen ---

class Look:
    """One screenshot, unpacked."""

    def __init__(self):
        raw = adb("exec-out", "screencap", binary=True)
        self.w, self.h = struct.unpack("<2I", raw[:8])
        self.px = raw[len(raw) - self.w * self.h * 4:]
        if len(self.px) != self.w * self.h * 4 or self.w == 0:
            raise RuntimeError("no screenshot")

    def at(self, x, y):
        o = (y * self.w + x) * 4
        return self.px[o:o + 3]

    def row(self, y, x1, x2):
        return self.px[(y * self.w + x1) * 4:(y * self.w + x2) * 4]

    def png(self, path):
        def chunk(kind, data):
            return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
        rows = b"".join(b"\0" + self.row(y, 0, self.w) for y in range(self.h))
        with open(path, "wb") as f:
            f.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">2I5B", self.w, self.h, 8, 6, 0, 0, 0))
                    + chunk(b"IDAT", zlib.compress(rows, 1)) + chunk(b"IEND", b""))

    def background(self, top, bottom, x=20):
        seen = [self.at(x, y) for y in range(top + 5, bottom - 5, 7)]
        return max(set(seen), key=seen.count)

    def drawn(self, box, bg):
        """The part of box that isn't background, as x1, y1, x2, y2; None if all of it is."""
        x1, y1, x2, y2 = box
        empty = (bg + b"\xff") * (x2 - x1)

        def other(x, y):
            c = self.at(x, y)
            return any(abs(c[i] - bg[i]) > NEAR for i in range(3))
        left, right, first, last = x2, x1, None, None
        for y in range(y1, y2, 2):
            if self.row(y, x1, x2) == empty:
                continue
            a = next((x for x in range(x1, x2) if other(x, y)), None)
            if a is None:
                continue
            b = next(x for x in range(x2 - 1, x1 - 1, -1) if other(x, y))
            left, right = min(left, a), max(right, b + 1)
            first, last = y if first is None else first, y + 1
        return None if first is None else (left, first, right, last)

    def is_waves(self, box):
        """The loading picture, whole, in this box?"""
        x1, y1, x2, y2 = box
        if x2 - x1 < 120 or y2 - y1 < 60:
            return False
        cells = []
        for r in range(3):
            for c in range(6):
                cx, cy = x1 + (x2 - x1) * c // 6, y1 + (y2 - y1) * r // 3
                w, h = (x2 - x1) // 6, (y2 - y1) // 3
                dots = [self.at(cx + w * i // 6, cy + h * j // 6) for i in range(6) for j in range(6)]
                cells.append([sum(d[k] for d in dots) / 36 for k in range(3)])
        for name in WAVES:
            want = [[int(h[i:i + 2], 16) for i in (0, 2, 4)] for h in WAVES[name].split()]
            off = [abs(a - b) for u, v in zip(cells, want) for a, b in zip(u, v)]
            if sum(off) / len(off) < 6 and max(off) < 30:
                return True
        return False

    def empty_runs(self, top, bottom, bg):
        """Bands of nothing but background, (y1, y2), over the whole width."""
        runs, start = [], None
        empty = (bg + b"\xff") * (self.w - 20)
        for y in range(top, bottom + 1):
            if y < bottom and self.row(y, 0, self.w - 20) == empty:
                start = y if start is None else start
            elif start is not None:
                runs.append((start, y))
                start = None
        return runs


def bounds(node):
    return tuple(map(int, re.findall(r"-?\d+", node.get("bounds"))))


class Dump:
    """What the reader's list says is on screen: texts and pictures, top to bottom."""

    def __init__(self, title=""):
        self.ok, self.loading, self.items, self.view, self.scrolls = False, False, [], None, False
        for _ in range(3):
            # A folder of its own is not needed: the file is overwritten each time. If
            # the dump fails (a moving picture never lets the screen rest) the old
            # file must not be read again, so it's removed first.
            text = adb("shell", "rm -f /sdcard/walk.xml; uiautomator dump /sdcard/walk.xml >/dev/null 2>&1; cat /sdcard/walk.xml 2>/dev/null")
            try:
                root = ET.fromstring(text[text.index("<"):])
                break
            except (ValueError, ET.ParseError):
                time.sleep(1)
        else:
            return
        self.package = next((n.get("package") for n in root.iter("node")), "")
        lists = [n for n in root.iter("node") if n.get("scrollable") == "true" and n.get("package") == P]
        if lists:
            page = max(lists, key=lambda n: (bounds(n)[3] - bounds(n)[1]) * (bounds(n)[2] - bounds(n)[0]))
            self.scrolls = True
        else:       # an article that fits on the screen: nothing scrolls, so what holds the headline
            page = next((n for n in root.iter("node") if any(plain(c.get("text", "")) == title for c in n)), None)
            if not title or page is None:
                return
        self.ok, self.view = True, bounds(page)
        self.loading = any(n.get("class", "").endswith("ProgressBar") for n in page.iter("node"))
        self._read(page)

    def _clip(self, b):
        v = self.view
        return max(b[0], v[0]), max(b[1], v[1]), min(b[2], v[2]), min(b[3], v[3])

    def _read(self, node):
        for n in node:
            b = bounds(n)
            words = [t for t in n.iter("node") if t.get("text")]
            if n.get("clickable") == "true" and not words:
                named = next((t for t in n.iter("node") if t is not n and t.get("content-desc")), None)
                self.items.append({"kind": "picture", "alt": named.get("content-desc") if named is not None else "",
                                   "box": self._clip(b), "cut": b[1] < self.view[1] or b[3] >= self.view[3],
                                   "place": self._clip(bounds(named)) if named is not None else None})
            elif n.get("text"):
                self.items.append({"kind": "text", "text": n.get("text"), "box": b})
            else:
                self._read(n)

    def pictures(self):
        return [i for i in self.items if i["kind"] == "picture" and i["box"][3] - i["box"][1] > 8]

    def texts(self):
        return [i for i in self.items if i["kind"] == "text"]

    def key(self):
        return [(i["kind"], i.get("text", i.get("alt")), i["box"]) for i in self.items]


# --- one article ---

def wait_until(t):
    time.sleep(max(0, t - time.time()))


def measure(look, dump, column):
    bg = look.background(dump.view[1], dump.view[3])
    out = []
    for p in dump.pictures():
        box = p["box"]
        d = look.drawn(box, bg)
        out.append({"alt": p["alt"][:80], "box": box, "cut": p["cut"], "place": p["place"], "drawn": d,
                    "waves": (look.is_waves(p["place"] or box) or d is not None and look.is_waves(d)) and not p["cut"],
                    "wide": 0 if d is None else round((d[2] - d[0]) / column, 2)})
    return out, bg


def join(seen, new):
    """Texts of the next screen after the ones before it, the overlap counted once."""
    for n in range(min(len(seen), len(new)), 0, -1):
        if seen[-n:] == new[:n]:
            return seen + new[n:]
    return seen + new


def walk(art, out, screens):
    r = {**art, "marks": [], "notes": [], "pictures": []}

    def mark(kind, what, screen=None):
        m = {"kind": kind, "what": what, "screen": screen}
        if m not in r["marks"]:
            r["marks"].append(m)
    folder = os.path.join(out, "%03d" % art["n"])
    os.makedirs(folder, exist_ok=True)
    since = adb("shell", "date '+%m-%d %H:%M:%S.000'").strip()
    pid = adb("shell", "pidof", P).strip()
    t0 = time.time()
    adb("shell", "am start -n %s/com.saulhdev.feeder.MainActivity -a android.intent.action.VIEW -d '%s%s'" % (P, LINK, art["uuid"]))
    title = plain(art["title"])
    here = False
    while time.time() - t0 < 30:
        d = Dump(title)
        here = d.ok and any(plain(t["text"]) == title for t in d.texts())
        if here and not d.loading:
            break
    r["opened_s"] = round(time.time() - t0, 1)
    if not here:
        Look().png(os.path.join(folder, "s1.png"))
        mark("not-opened", "the headline isn't on screen after 30 s", 1)
        d = None
    elif d.loading:
        mark("slow", "still loading after 30 s", 1)
    texts, last, shown, blank, ended = [], None, None, 0, False
    for s in range(1, screens + 1):
        if d is None:
            break
        if s > 1:
            v = d.view
            adb("shell", "input swipe %d %d %d %d 1200" % (60, v[3] - 150, 60, v[1] + 330))
            time.sleep(0.8)
        t1 = time.time()
        a, d = Look(), Dump(title)
        if not d.ok:
            a.png(os.path.join(folder, "s%d.png" % s))
            mark("no-dump", "the screen can't be read (something moves, or another page)", s)
            break
        # The end: the swipe moved nothing. Told by the picture of the page, not the dump:
        # in the middle of a long text one block fills the screen, and two dumps are alike.
        page = a.px[d.view[1] * a.w * 4:d.view[3] * a.w * 4]
        if d.key() == last and page == shown:
            ended = True
            break
        words = d.texts()
        column = max((t["box"][2] - t["box"][0] for t in words), default=0)
        column = max(column, *(p["box"][2] - p["box"][0] for p in d.pictures()), 1) if d.pictures() else max(column, 1)
        column = min(column, r.get("column", column)) if r.get("column") and column > r["column"] else column
        r["column"] = max(r.get("column", 0), column) if s > 1 or not d.pictures() else column
        look = a
        if d.pictures():
            first, _ = measure(a, d, column)
            wait_until(t1 + 5)
            look, d2 = Look(), Dump(title)
            d = d2 if d2.ok else d
            now, bg = measure(look, d, column)
            if any(p["waves"] for p in now):
                wait_until(t1 + 15)
                look, d2 = Look(), Dump(title)
                d = d2 if d2.ok else d
                now, bg = measure(look, d, column)
            if len(first) == len(now):
                for p, q in zip(first, now):
                    if p["waves"] or p["cut"] or q["cut"] or not p["drawn"] or not q["drawn"]:
                        continue
                    if any(abs((p["drawn"][i + 2] - p["drawn"][i]) - (q["drawn"][i + 2] - q["drawn"][i])) > 6 for i in (0, 1)):
                        mark("changes", "a picture changes size: %s, then %s" % (p["drawn"], q["drawn"]), s)
            for p in now:
                lead = p["box"][2] - p["box"][0] == look.w
                high = p["box"][3] - p["box"][1]
                r["pictures"].append({**p, "screen": s})
                if p["waves"]:
                    mark("waves", "the loading picture is still there after 15 s", s)
                elif p["drawn"] is None:
                    if high > 60:
                        mark("empty-picture", "nothing drawn in a picture's room, %d px high" % high, s)
                elif lead or p["cut"] and high < 150:
                    pass
                else:
                    wide = p["drawn"][2] - p["drawn"][0]
                    room = p["place"][2] - p["place"][0] if p["place"] else None
                    if room and wide < NARROW * room:
                        mark("squeezed", "%d px drawn in %d px of room" % (wide, room), s)
                    elif wide < NARROW * column:
                        mark("small", "%d of %d px wide" % (wide, column), s)
        look.png(os.path.join(folder, "s%d.png" % s))
        last, shown = d.key(), look.px[d.view[1] * look.w * 4:d.view[3] * look.w * 4]
        bg = look.background(d.view[1], d.view[3])
        # Empty bands. One that starts at the top goes on from the screen before.
        for y1, y2 in look.empty_runs(d.view[1], d.view[3], bg):
            size = y2 - y1 + (blank if y1 <= d.view[1] + 2 else 0)
            if y2 < d.view[3] - 2 and size > look.h / 3:
                mark("gap", "about %d px of nothing" % size, s)
        tail = [e for e in look.empty_runs(d.view[1], d.view[3], bg) if e[1] >= d.view[3] - 2]
        overlap = 480
        blank = max(0, tail[0][1] - tail[0][0] - overlap) if tail else 0
        # Text over text or picture, and outside the column.
        boxes = [(i["box"], i["kind"]) for i in d.items]
        for i, (b, kind) in enumerate(boxes):
            if kind == "text" and (b[0] < 0 or b[2] > look.w):
                mark("outside", "text from %d to %d" % (b[0], b[2]), s)
            for c, other in boxes[i + 1:]:
                if "text" in (kind, other) and min(b[2], c[2]) - max(b[0], c[0]) > 4 and min(b[3], c[3]) - max(b[1], c[1]) > 4:
                    mark("over", "%s over %s at %s" % (kind, other, c), s)
        texts = join(texts, [t["text"] for t in d.texts()])
        if not d.scrolls:
            ended = True
            break
    r["screens"], r["ended"] = len([f for f in os.listdir(folder) if f.startswith("s") and f.endswith(".png")]), ended
    paragraphs = [plain(q) for t in texts for q in t.split("\n") if plain(q)]
    if title in paragraphs:
        paragraphs.remove(title)
    r["chars"] = sum(len(q) for q in paragraphs if len(q) > 25)
    for q in sorted(set(paragraphs)):
        if len(q) > 40 and paragraphs.count(q) > 1:
            mark("twice", q[:90])
    for q in sorted(set(paragraphs)):           # "Read Article" under each of a row of teasers
        if 4 <= len(q) <= 40 and re.search(r"[^\W\d_]{3}", q) and paragraphs.count(q) >= 3:
            mark("repeated", "%d times: %s" % (paragraphs.count(q), q))
    if title in paragraphs:
        mark("headline-again", title[:90])
    for q in paragraphs:
        m = re.search(r"([^\W_][^\n]{7,80}?)\s?\1", q)       # "29 Dec 202629 Dec 2026"
        if m and len(set(m.group(1))) > 3:
            mark("doubled", m.group(0)[:90])
    for t in texts:
        for m in CODE.finditer(t):
            mark("code", t[max(0, m.start() - 20):m.end() + 20].replace("\n", " "))
            break
    crash = [x for x in adb("logcat", "-b", "crash", "-d", "-T", since).splitlines() if P in x]
    anr = [x for x in adb("logcat", "-b", "events", "-d", "-T", since).splitlines() if "am_anr" in x and P in x]
    if crash or anr:
        mark("crash", (crash or anr)[0][:160])
    elif pid and adb("shell", "pidof", P).strip() != pid:
        mark("stopped", "the app's process is another one than before")
    # Why there is only the feed's own text: said when the page was fetched, which can be
    # before the walk, so nothing here doesn't mean the page was taken.
    log = adb("logcat", "-d", "-T", since, "-s", "FeederFullText")
    r["log"] = sorted(set(re.findall(r"(?:Keeping the feed's text|Failed to get fulltext): .{0,160}", log)))
    adb("shell", "input", "keyevent", "KEYCODE_BACK")
    with open(os.path.join(folder, "text.txt"), "w", encoding="utf-8") as f:
        f.write("\n\n".join(texts))
    if shutil.which("montage"):
        shots = [os.path.join(folder, "s%d.png" % s) for s in range(1, screens + 1)]
        shots = [f for f in shots if os.path.exists(f)]
        for i in range(0, len(shots), 4):
            subprocess.run(["montage", *shots[i:i + 4], "-tile", "4x1", "-geometry", "432x+6+0", "-quality", "85",
                            os.path.join(folder, "sheet%d.jpg" % (i // 4 + 1))], check=False)
    r["took_s"] = round(time.time() - t0, 1)
    return r


# --- the commands ---

def read_list(path):
    with open(path, encoding="utf-8") as f:
        rows = [x.rstrip("\n").split("\t") for x in f if x.strip() and not x.startswith("#")]
    return [dict(n=int(a), uuid=b, source=c, link=e, title=g) for a, b, c, e, g in rows]


def pick(o):
    db = sqlite3.connect("file:%s?mode=ro" % os.path.abspath(o.db), uri=True)
    skip = {a["link"] for f in o.skip for a in read_list(f)}
    by = {}
    for uuid, feed, link, title in db.execute(
            "select a.uuid, a.feedId, a.link, a.plainTitle from Article a join Feeds f on f.id = a.feedId "
            "where a.link like 'http%' and a.plainTitle <> '' order by a.link, a.uuid"):
        if link not in skip:
            by.setdefault(feed, []).append((uuid, feed, link, title))
    rnd = random.Random(o.seed)
    chosen, links = [], set()

    def take(row):
        if row[2] not in links and len(chosen) < o.n:
            links.add(row[2])
            chosen.append(row)
    if o.first:
        for row in [r for f in sorted(by) for r in by[f] if o.first in r[2]][:1]:
            take(row)
    for f in sorted(by):
        rnd.shuffle(by[f])
    for turn in range(o.per_source):
        order = sorted(by)
        rnd.shuffle(order)
        for f in order:
            if turn < len(by[f]):
                take(by[f][turn])
    with open(o.list, "w", encoding="utf-8") as out:
        out.write("# seed %s, %d articles, %d sources. Stays on the rig.\n" % (o.seed, len(chosen), len({c[1] for c in chosen})))
        for n, (uuid, feed, link, title) in enumerate(chosen, 1):
            out.write("\t".join((str(n), uuid, str(feed), link, plain(title))) + "\n")
    print("%d articles of %d sources in %s" % (len(chosen), len({c[1] for c in chosen}), o.list))


def results(folder):
    path = os.path.join(folder, "results.jsonl")
    if not os.path.exists(path):
        return []
    with open(path, encoding="utf-8") as f:
        return [json.loads(x) for x in f]


def run(o):
    os.makedirs(o.out, exist_ok=True)
    done = {r["uuid"] for r in results(o.out)}
    # A picture still in the app's memory is drawn without its arrival, and the faults
    # of the arrival don't show (Szept 1166): start with none in memory.
    adb("shell", "am", "force-stop", P)
    for art in read_list(o.list):
        if art["uuid"] in done:
            continue
        try:
            r = walk(art, o.out, o.screens)
        except (RuntimeError, subprocess.TimeoutExpired, OSError) as e:
            print("stopped at %d: %s" % (art["n"], e))      # phone gone: start again later, nothing is lost
            return 1
        with open(os.path.join(o.out, "results.jsonl"), "a", encoding="utf-8") as f:
            f.write(json.dumps(r, ensure_ascii=False) + "\n")
        print("%3d  %5.1f s  %d screens  %s" % (art["n"], r["took_s"], r["screens"], ", ".join(sorted({m["kind"] for m in r["marks"]})) or "-"), flush=True)
    return 0


def report(o):
    rs = results(o.out)
    if not rs:
        print("nothing walked yet")
        return 1
    for r in rs:
        others = [x["chars"] for x in rs if x["source"] == r["source"] and x is not r]
        opened = not any(m["kind"] == "not-opened" for m in r["marks"])
        if opened and r["chars"] < SHORT and (not others or max(others) >= SHORT):
            r["marks"].append({"kind": "short", "what": "%d characters; others of the source: %s" % (r["chars"], others or "none walked") + "".join("; " + x for x in r.get("log", [])), "screen": None})
    marked = [r for r in rs if r["marks"]]
    clean = [r for r in rs if not r["marks"]]
    eyes = random.Random(len(rs)).sample(clean, (len(clean) + o.eyes - 1) // o.eyes)
    kinds = {}
    for r in marked:
        for k in {m["kind"] for m in r["marks"]}:
            kinds.setdefault(k, []).append(r)
    print("%d articles, %d sources, %d marked; %.0f s each (median), %d not read to the end" % (
        len(rs), len({r["source"] for r in rs}), len(marked), statistics.median(r["took_s"] for r in rs),
        sum(not r["ended"] for r in rs)))
    for k in sorted(kinds, key=lambda k: -len(kinds[k])):
        print("  %-15s %3d articles, %d sources: %s" % (k, len(kinds[k]), len({r["source"] for r in kinds[k]}), " ".join(str(r["n"]) for r in kinds[k])))
    print("\nMarked:")
    for r in marked:
        print("%3d  source %s  %s" % (r["n"], r["source"], r["link"]))
        for m in r["marks"]:
            print("       %s%s: %s" % (m["kind"], " (screen %d)" % m["screen"] if m["screen"] else "", m["what"]))
    print("\nTo look at besides (one in %d of the rest): %s" % (o.eyes, " ".join(str(r["n"]) for r in sorted(eyes, key=lambda r: r["n"]))))
    return 0


def main():
    a = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    s = a.add_subparsers(dest="cmd", required=True)
    p = s.add_parser("pick")
    p.add_argument("db")
    p.add_argument("list")
    p.add_argument("--seed", type=int, required=True)
    p.add_argument("-n", type=int, default=50)
    p.add_argument("--per-source", type=int, default=3)
    p.add_argument("--skip", nargs="*", default=[])
    p.add_argument("--first", default="")
    p = s.add_parser("run")
    p.add_argument("list")
    p.add_argument("out")
    p.add_argument("--screens", type=int, default=8)
    p = s.add_parser("report")
    p.add_argument("out")
    p.add_argument("--eyes", type=int, default=5)
    o = a.parse_args()
    sys.exit({"pick": pick, "run": run, "report": report}[o.cmd](o) or 0)


if __name__ == "__main__":
    main()
