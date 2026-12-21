#!/usr/bin/env python3
"""Whisper's scheduled jobs from `adb shell dumpsys jobscheduler <package>` (19 December 2026).

Reads the dump on stdin. Handles both forms of the job line:
  JOB #u0a208/583: 1a2b3c com.example/androidx.work...SystemJobService                 (older Android)
  JOB androidx.work.systemjobscheduler:u0a208/583: 1a2b3c @androidx.work.systemjobscheduler@com.example/...  (SDK 35, Szept 870)

  python3 -I docs/adb/jobs.py <package>          one line per job: id, namespace, ready, waiting on
  python3 -I docs/adb/jobs.py <package> --due    exit 0 if the sync job's time has come (it waits only on
                                                 Doze or nothing), 1 if not yet, 2 if there is no sync job;
                                                 when not yet, says in how many minutes
  python3 -I docs/adb/jobs.py <package> --minutes   whole minutes until the sync job's earliest run time
                                                 (0 if past), exit 0; exit 2 if unknown (Szept 915)
The sync job is the WorkManager job that needs a network and repeats within a day
(the 6-hour SyncWatchdog needs no network).
"""
import re
import sys

JOB = re.compile(r"^\s*JOB\s+(?:(?P<ns>[\w.]+):)?#?(?P<uid>u\d+a?\d*)/(?P<id>\d+):\s+\S+\s+@?(?:[\w.]+@)?(?P<pkg>[\w.]+)/(?P<svc>\S+)")
DOZE = {"DEVICE_NOT_DOZING", "DEV_NOT_DOZING", "IDLE"}
EARLIEST = re.compile(r"earliest=([+-]?[0-9][0-9hdms]*)")
PART = re.compile(r"(\d+)(ms|d|h|m|s)")


def duration_s(text):
    """Android's dump durations, "+1h54m44s123ms" or "-3m2s", in seconds."""
    sign = -1 if text.startswith("-") else 1
    unit = {"d": 86400, "h": 3600, "m": 60, "s": 1, "ms": 0.001}
    return sign * sum(int(n) * unit[u] for n, u in PART.findall(text))


def parse(lines, package):
    """A job's details are the lines indented deeper than its JOB line. A line at the JOB line's indent
    or less (a section header such as "Recently completed jobs:", or a history entry) ends the job, so
    a later section can't overwrite the live job's constraints (Szept 903). Each field is also taken
    only once per job."""
    jobs, cur, indent = {}, None, 0
    for line in lines:
        m = JOB.match(line)
        if m:
            cur = None
            if m.group("pkg") == package and m.group("id") not in jobs:
                cur = jobs[m.group("id")] = {"ns": m.group("ns") or "-", "svc": m.group("svc").rsplit(".", 1)[-1],
                                             "required": None, "unsatisfied": None, "satisfied": None,
                                             "ready": None, "period": None, "earliest_s": None}
                indent = len(line) - len(line.lstrip())
            continue
        if cur is None or not line.strip():
            continue
        if len(line) - len(line.lstrip()) <= indent:
            cur = None
            continue
        s = line.strip()
        for key, field in (("Required constraints:", "required"), ("Satisfied constraints:", "satisfied"),
                           ("Unsatisfied constraints:", "unsatisfied")):
            if s.startswith(key) and cur[field] is None:
                cur[field] = [w for w in s[len(key):].split() if re.fullmatch(r"[A-Z_]+", w)]
        e = EARLIEST.search(s)
        if e and cur["earliest_s"] is None:
            cur["earliest_s"] = duration_s(e.group(1))
        if s.startswith("Ready:") and cur["ready"] is None:
            cur["ready"] = s.split()[1].lower() == "true"
        m = re.search(r"(?:period|interval)=\+?(\S+?)[ ,]", s + " ")
        if (s.startswith("PERIODIC") or "period=" in s) and m and cur["period"] is None:
            cur["period"] = m.group(1)
    for j in jobs.values():
        j["required"] = j["required"] or []
        j["satisfied"] = j["satisfied"] or []
    return jobs


def waiting(job):
    if job["unsatisfied"] is not None:
        return job["unsatisfied"]
    return [c for c in job["required"] if c not in job["satisfied"]]


def sync_job(jobs):
    net = [j for j in jobs.values() if "CONNECTIVITY" in j["required"]]
    return net[0] if net else None


def main(argv):
    if len(argv) < 2:
        print(__doc__.strip().splitlines()[0])
        return 2
    jobs = parse(sys.stdin.read().splitlines(), argv[1])
    if "--minutes" in argv:
        j = sync_job(jobs)
        if not j or j["earliest_s"] is None:
            print("unknown")
            return 2
        # Rounded up (Szept 920): "3" means due within 3 minutes, so a wait of
        # that many minutes never ends before the sync is due.
        print(max(0, -int(-j["earliest_s"] // 60)))
        return 0
    if "--due" in argv:
        j = sync_job(jobs)
        if not j:
            print("no sync job (CONNECTIVITY) for " + argv[1])
            return 2
        left = [c for c in waiting(j) if c not in DOZE]
        when = ""
        if left and j["earliest_s"] is not None and j["earliest_s"] > 0:
            when = f" (earliest in {-int(-j['earliest_s'] // 60)} min)"
        print("sync job due" if not left else "sync job not due yet: waiting on " + " ".join(left) + when)
        return 0 if not left else 1
    if not jobs:
        print("no scheduled jobs for " + argv[1])
        return 1
    for jid, j in sorted(jobs.items(), key=lambda kv: int(kv[0])):
        print(f"{jid} {j['ns']} {j['svc']} ready={j['ready']} needs={' '.join(j['required']) or '-'} "
              f"waiting={' '.join(waiting(j)) or '-'}" + (f" period={j['period']}" if j["period"] else ""))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
