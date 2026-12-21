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
      Required constraints: TIMING_DELAY BATTERY_NOT_LOW
      Satisfied constraints: BATTERY_NOT_LOW DEVICE_NOT_DOZING
      Unsatisfied constraints: TIMING_DELAY
      Ready: false
    JOB androidx.work.systemjobscheduler:u0a208/720: 1a2b3c @androidx.work.systemjobscheduler@{PKG}/androidx.work.impl.background.systemjob.SystemJobService
      PERIODIC: interval=+2h0m0s flex=+15m0s
      Required constraints: TIMING_DELAY CONNECTIVITY
      Satisfied constraints: CONNECTIVITY DEVICE_NOT_DOZING
      Unsatisfied constraints: TIMING_DELAY
      Ready: false

  Recently completed jobs:
    -1h45m Finished 73d135c {{androidx.work.systemjobscheduler}} #u0a208/718 {PKG}/androidx.work.impl.background.systemjob.SystemJobService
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


if __name__ == "__main__":
    unittest.main()
