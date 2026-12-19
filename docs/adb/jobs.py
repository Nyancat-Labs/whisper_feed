#!/usr/bin/env python3
"""Whisper's scheduled jobs from `adb shell dumpsys jobscheduler <package>` (19 December 2026).

Reads the dump on stdin. Handles both forms of the job line:
  JOB #u0a208/583: 1a2b3c com.example/androidx.work...SystemJobService                 (older Android)
  JOB androidx.work.systemjobscheduler:u0a208/583: 1a2b3c @androidx.work.systemjobscheduler@com.example/...  (SDK 35, Szept 870)

  python3 -I docs/adb/jobs.py <package>          one line per job: id, namespace, ready, waiting on
  python3 -I docs/adb/jobs.py <package> --due    exit 0 if the sync job's time has come (it waits only on
                                                 Doze or nothing), 1 if not yet, 2 if there is no sync job
The sync job is the WorkManager job that needs a network and repeats within a day
(the 6-hour SyncWatchdog needs no network).
"""
import re
import sys

JOB = re.compile(r"^\s*JOB\s+(?:(?P<ns>[\w.]+):)?#?(?P<uid>u\d+a?\d*)/(?P<id>\d+):\s+\S+\s+@?(?:[\w.]+@)?(?P<pkg>[\w.]+)/(?P<svc>\S+)")
DOZE = {"DEVICE_NOT_DOZING", "DEV_NOT_DOZING", "IDLE"}


def parse(lines, package):
    jobs, cur = {}, None
    for line in lines:
        m = JOB.match(line)
        if m:
            cur = None
            if m.group("pkg") == package and m.group("id") not in jobs:
                cur = jobs[m.group("id")] = {"ns": m.group("ns") or "-", "svc": m.group("svc").rsplit(".", 1)[-1],
                                             "required": [], "unsatisfied": None, "satisfied": [], "ready": None,
                                             "period": None}
            continue
        if cur is None:
            continue
        s = line.strip()
        for key, field in (("Required constraints:", "required"), ("Satisfied constraints:", "satisfied"),
                           ("Unsatisfied constraints:", "unsatisfied")):
            if s.startswith(key):
                cur[field] = [w for w in s[len(key):].split() if re.fullmatch(r"[A-Z_]+", w)]
        if s.startswith("Ready:"):
            cur["ready"] = s.split()[1].lower() == "true"
        m = re.search(r"period=\+?(\S+?)[ ,]", s + " ")
        if s.startswith("PERIODIC") or "period=" in s:
            if m:
                cur["period"] = m.group(1)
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
    if "--due" in argv:
        j = sync_job(jobs)
        if not j:
            print("no sync job (CONNECTIVITY) for " + argv[1])
            return 2
        left = [c for c in waiting(j) if c not in DOZE]
        print("sync job due" if not left else "sync job not due yet: waiting on " + " ".join(left))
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
