#!/usr/bin/env python3
"""The app's built-in feed library as OPML files, for a reader walk over it.

  library_opml.py <out folder> [--skip <subscriptions.opml>] [--batches 3] [--seed 181]

Run it from the top of the repo. Each feed once, in random order, so every batch is a
fair sample; YouTube channels are left out (no article to read), and the feeds in the
--skip file. The same seed gives the same batches. Standard library only.
"""
import argparse
import glob
import os
import random
import re
import xml.etree.ElementTree as ET
from xml.sax.saxutils import quoteattr


def same(url):
    return re.sub(r"^https?://(www\.)?", "", url.strip().lower()).rstrip("/")


def feeds(path):
    return [(o.get("title") or o.get("text") or "", o.get("xmlUrl").strip())
            for o in ET.parse(path).iter("outline") if o.get("xmlUrl")]


def main():
    a = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    a.add_argument("out")
    a.add_argument("--skip")
    a.add_argument("--batches", type=int, default=3)
    a.add_argument("--seed", type=int, default=181)
    o = a.parse_args()
    library = {}
    for path in sorted(glob.glob("app/src/main/assets/library/**/*.opml", recursive=True)):
        for title, url in feeds(path):
            library.setdefault(same(url), (title, url))
    skip = {same(url) for _, url in feeds(o.skip)} if o.skip else set()
    use = [k for k in sorted(library) if k not in skip and "youtube.com" not in k]
    random.Random(o.seed).shuffle(use)
    os.makedirs(o.out, exist_ok=True)
    size = -(-len(use) // o.batches)
    for i in range(o.batches):
        part = use[i * size:(i + 1) * size]
        path = os.path.join(o.out, "library-batch-%d.opml" % (i + 1))
        with open(path, "w", encoding="utf-8") as f:
            f.write('<?xml version="1.0" encoding="UTF-8"?>\n<opml version="2.0"><head><title>Library test</title></head><body>\n')
            for k in part:
                title, url = library[k]
                f.write("<outline type=\"rss\" text=%s title=%s xmlUrl=%s/>\n" % (quoteattr(title), quoteattr(title), quoteattr(url)))
            f.write("</body></opml>\n")
        print("%s: %d feeds" % (path, len(part)))


if __name__ == "__main__":
    main()
