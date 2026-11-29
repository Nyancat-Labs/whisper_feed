"""Whisper in F-Droid's public, anonymised download metrics.

F-Droid publishes weekly per-server reports at https://fdroid.gitlab.io/metrics/
(see https://f-droid.org/2021/03/01/fdroid-metrics-and-clean-insights.html).
Only paths with at least 100 hits on a server in a week are listed, so small
weeks show nothing. Hits are requests, not people: updates, retries and
mirrors all count. http01 stopped reporting in 2024.

Usage: python3 -I fdroid_metrics.py [weeks]   (default 8 most recent)
"""
import json
import sys
import urllib.request

BASE = "https://fdroid.gitlab.io/metrics/"
SERVERS = ["http02.fdroid.net", "http03.fdroid.net", "http04.fdroid.net"]
PACKAGE = "com.nyancatlabs.whisper"


def get(url):
    try:
        with urllib.request.urlopen(url, timeout=60) as r:
            return json.load(r)
    except Exception:
        return None


def main():
    count = int(sys.argv[1]) if len(sys.argv) > 1 else 8
    weeks = sorted({w for s in SERVERS for w in (get(BASE + s + "/index.json") or [])[:count]})
    print("week        APK downloads (>=100/server)     page views (screenshot, max/server)")
    for w in weeks:
        apks, views = {}, 0
        for s in SERVERS:
            d = get(f"{BASE}{s}/{w}")
            if not d:
                continue
            for path, v in d.get("paths", {}).items():
                if f"{PACKAGE}_" in path and path.endswith(".apk"):
                    name = path.rsplit("_", 1)[1]
                    apks[name] = apks.get(name, 0) + v["hits"]
                if f"{PACKAGE}/" in path and "Screenshots" in path:
                    views = max(views, v["hits"])
        print(f"{w[:10]}  {sum(apks.values()):5}  {apks or '-'}  {views or '-'}")


if __name__ == "__main__":
    main()
