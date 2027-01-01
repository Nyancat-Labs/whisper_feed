#!/usr/bin/env python3
"""Read a uiautomator dump. Used by toolbox.sh.
  ui.py texts <ui.xml>           every visible text / description, one per line
  ui.py find  <ui.xml> <text>    centre "x y" of the first node whose text or description matches
  ui.py labels <ui.xml> <dpi>    what can be tapped but says nothing to a screen reader, or is under 48 dp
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
    elif cmd == "labels":
        dpi = int(sys.argv[3])
        seen = 0
        for n in nodes(path):
            if n.get("clickable") != "true" and n.get("long-clickable") != "true":
                continue
            seen += 1
            said = [m.get(k) for m in n.iter("node") for k in ("content-desc", "text") if (m.get(k) or "").strip()]
            x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", n.get("bounds")))
            w, h = round((x2 - x1) * 160 / dpi), round((y2 - y1) * 160 / dpi)
            name = said[0][:50] if said else ""
            if not said:
                print(f"NO LABEL  {w}x{h} dp at {n.get('bounds')}")
            # Cut by the edge of the screen or a list, it only looks small: look again once scrolled.
            if w < 48 or h < 48:
                print(f"SMALL     {w}x{h} dp at {n.get('bounds')}  {name}")
        print(f"{seen} things to tap looked at")


if __name__ == "__main__":
    main()
