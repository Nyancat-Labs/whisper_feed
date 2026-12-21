#!/usr/bin/env python3
"""Tests for jobs.py (Szept 903): python3 -I docs/adb/test_jobs.py"""
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import jobs  # noqa: E402

PKG = "com.nyancatlabs.whisper.dev"

# Shape of `dumpsys jobscheduler <package>` on SDK 35: two live jobs, then the history section,
# whose entries don't start with JOB and whose last one has nothing unsatisfied.
DUMP = f"""\
JOB SCHEDULER STATE (dumpsys jobscheduler):
  Registered 2 jobs:
    JOB androidx.work.systemjobscheduler:u0a208/711: 5e6f7a @androidx.work.systemjobscheduler@{PKG}/androidx.work.impl.background.systemjob.SystemJobService
      PERIODIC: interval=+6h0m0s flex=+6h0m0s
      Run time: earliest=+5h57m0s, latest=none, original latest=none
      Required constraints: TIMING_DELAY BATTERY_NOT_LOW
      Satisfied constraints: BATTERY_NOT_LOW DEVICE_NOT_DOZING
      Unsatisfied constraints: TIMING_DELAY
      Ready: false
    JOB androidx.work.systemjobscheduler:u0a208/720: 1a2b3c @androidx.work.systemjobscheduler@{PKG}/androidx.work.impl.background.systemjob.SystemJobService
      PERIODIC: interval=+2h0m0s flex=+15m0s
      Run time: earliest=+26m3s123ms, latest=none, original latest=none
      Required constraints: TIMING_DELAY CONNECTIVITY
      Satisfied constraints: CONNECTIVITY DEVICE_NOT_DOZING
      Unsatisfied constraints: TIMING_DELAY
      Ready: false

  Recently completed jobs:
    -1h45m Finished 73d135c {{androidx.work.systemjobscheduler}} #u0a208/718 {PKG}/androidx.work.impl.background.systemjob.SystemJobService
      Run time: earliest=-1h50m0s, latest=none, original latest=none
      Required constraints: CONNECTIVITY
      Satisfied constraints: CONNECTIVITY DEVICE_NOT_DOZING
      Unsatisfied constraints:
      Ready: true
"""

DUE = DUMP.replace("""      Satisfied constraints: CONNECTIVITY DEVICE_NOT_DOZING
      Unsatisfied constraints: TIMING_DELAY
      Ready: false

""", """      Satisfied constraints: TIMING_DELAY CONNECTIVITY
      Unsatisfied constraints: DEVICE_NOT_DOZING
      Ready: false

""", 1)


class JobsTest(unittest.TestCase):
    def test_history_does_not_overwrite_live_job(self):
        parsed = jobs.parse(DUMP.splitlines(), PKG)
        self.assertEqual(sorted(parsed), ["711", "720"])
        self.assertEqual(jobs.waiting(parsed["720"]), ["TIMING_DELAY"])
        self.assertEqual(jobs.waiting(parsed["711"]), ["TIMING_DELAY"])
        self.assertIs(parsed["720"]["ready"], False)
        self.assertEqual(parsed["720"]["required"], ["TIMING_DELAY", "CONNECTIVITY"])

    def test_sync_job_not_due_while_timer_waits(self):
        sync = jobs.sync_job(jobs.parse(DUMP.splitlines(), PKG))
        self.assertEqual(sync["period"], "2h0m0s")
        self.assertEqual([c for c in jobs.waiting(sync) if c not in jobs.DOZE], ["TIMING_DELAY"])

    def test_sync_job_due_when_only_doze_waits(self):
        self.assertIn("2h0m0s", DUE)
        self.assertNotEqual(DUE, DUMP)
        sync = jobs.sync_job(jobs.parse(DUE.splitlines(), PKG))
        self.assertEqual([c for c in jobs.waiting(sync) if c not in jobs.DOZE], [])


class EarliestTest(unittest.TestCase):
    """Szept 915: the fast Doze plan forces Doze before the sync is due, so it needs the time."""

    def run_cli(self, *args, dump=DUMP):
        import io
        from contextlib import redirect_stdout
        old, out = sys.stdin, io.StringIO()
        sys.stdin = io.StringIO(dump)
        try:
            with redirect_stdout(out):
                code = jobs.main(["jobs.py", PKG, *args])
        finally:
            sys.stdin = old
        return code, out.getvalue().strip()

    def test_durations(self):
        self.assertEqual(jobs.duration_s("+1h54m44s"), 6884)
        self.assertEqual(jobs.duration_s("-3m2s"), -182)
        self.assertAlmostEqual(jobs.duration_s("+26m3s123ms"), 1563.123)

    def test_live_job_keeps_its_earliest_time(self):
        parsed = jobs.parse(DUMP.splitlines(), PKG)
        self.assertEqual(int(parsed["720"]["earliest_s"]), 1563)
        self.assertEqual(int(parsed["711"]["earliest_s"]), 21420)

    def test_minutes_and_due_line(self):
        self.assertEqual(self.run_cli("--minutes"), (0, "27"))
        self.assertEqual(self.run_cli("--due"),
                         (1, "sync job not due yet: waiting on TIMING_DELAY (earliest in 27 min)"))

    def test_minutes_past_due_is_zero(self):
        self.assertEqual(self.run_cli("--minutes", dump=DUMP.replace("+26m3s123ms", "-2m0s")), (0, "0"))

    def test_minutes_unknown_without_a_time(self):
        self.assertEqual(self.run_cli("--minutes", dump=DUMP.replace("earliest=+26m3s123ms", "earliest=none")),
                         (2, "unknown"))


if __name__ == "__main__":
    unittest.main()
