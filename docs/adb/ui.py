#!/usr/bin/env python3
"""Read a uiautomator dump. Used by toolbox.sh.
  ui.py texts <ui.xml>           every visible text / description, one per line
  ui.py find  <ui.xml> <text>    centre "x y" of the first node whose text or description matches
"""
import re
import sys
import xml.etree.ElementTree as ET


def nodes(path):
    return ET.parse(path).getroot().iter("node")


def main():
    cmd, path = sys.argv[1], sys.argv[2]
    if cmd == "texts":
        for n in nodes(path):
            for k in ("text", "content-desc"):
                v = n.get(k)
                if v:
                    print(v)
    elif cmd == "find":
        want = sys.argv[3]
        for n in nodes(path):
            if n.get("text") == want or n.get("content-desc") == want:
                x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
                print((x1 + x2) // 2, (y1 + y2) // 2)
                return
        sys.exit(1)


if __name__ == "__main__":
    main()
