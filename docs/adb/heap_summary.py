#!/usr/bin/env python3
# This file is part of Whisper. GPL-3.0-or-later; see LICENSE.
"""
Summarises a heapprofd trace (Perfetto) of Whisper: how much native memory
was held at the moment it peaked, and which code held it.

    python3 -I heap_summary.py whisper-heap.pftrace > heap-summary.txt

Needs the `perfetto` Python package (pip install perfetto), which fetches
its trace_processor on first use. On a machine whose CPU can't run that
trace_processor (no AVX2, as the rig: Szept 848), run Perfetto's
android-arm64 trace_processor_shell on the phone instead (same version as
the package): push it to /data/local/tmp, start it with the trace loaded,
`trace_processor_shell --httpd --http-port 9001 <trace>` (older builds:
`server http --port 9001`), then `adb forward tcp:9001 tcp:9001` and

    python3 -I heap_summary.py --addr localhost:9001 > heap-summary.txt

Szept 188: the mid-sync peaks of 650-870
MB are native memory that a Java heap dump can't name.

Prints, for each heap in the trace:
- the held total at each dump (a dump every few seconds), and the peak;
- the 20 call stacks holding the most at the peak, leaf first;
- the same total by library: the first frame of each stack that isn't the
  allocator itself.
Only function and library names are printed: no addresses, no data.
"""
import os
import sys
from collections import defaultdict

from perfetto.trace_processor import TraceProcessor

# Frames in these libraries are the allocator, not the caller that asked.
ALLOCATOR_LIBS = ("libc.so", "libc++.so", "libc++_shared.so", "libheapprofd_client", "linker64", "libdl.so")
MB = 1024 * 1024
TOP_STACKS = 20
FRAMES_SHOWN = 15


def lib_of(mapping_name):
    return os.path.basename(mapping_name or "") or "?"


def is_allocator(lib):
    return any(lib.startswith(a) for a in ALLOCATOR_LIBS)


def main(path=None, addr=None):
    tp = TraceProcessor(addr=addr) if addr else TraceProcessor(trace=path)
    try:
        allocs = list(tp.query(
            "SELECT ts, heap_name, callsite_id, size FROM heap_profile_allocation ORDER BY ts"
        ))
        if not allocs:
            print("No heap profile in this trace: was the app profileable, and running when it started?")
            return 1
        callsites = {r.id: (r.parent_id, r.frame_id) for r in tp.query(
            "SELECT id, parent_id, frame_id FROM stack_profile_callsite")}
        frames = {r.id: (r.name or "?", lib_of(r.mname)) for r in tp.query(
            "SELECT f.id, f.name, m.name AS mname FROM stack_profile_frame f "
            "LEFT JOIN stack_profile_mapping m ON f.mapping = m.id")}
        start = allocs[0].ts
        # Anything that makes the numbers incomplete: dropped packets, a
        # full buffer, stacks that could not be read.
        problems = list(tp.query(
            "SELECT name, value FROM stats WHERE value > 0 AND severity != 'info' AND ("
            "name LIKE 'heapprofd%' OR name LIKE 'stackprofile_invalid%')"
        ))
        print("Trace health: " + (", ".join(f"{p.name} {p.value}" for p in problems) or "no problems recorded"))
        print()

        by_heap = defaultdict(list)
        for a in allocs:
            by_heap[a.heap_name].append(a)

        for heap, rows in by_heap.items():
            # Held at each dump: every allocation and free up to it.
            change_at = defaultdict(int)
            for r in rows:
                change_at[r.ts] += r.size
            held_at = []
            total = 0
            for ts in sorted(change_at):
                total += change_at[ts]
                held_at.append((ts, total))
            peak_ts, peak = max(held_at, key=lambda x: x[1])
            print(f"== Heap {heap}")
            print("Held at each dump (s from the first dump: MB):")
            print("  " + ", ".join(f"{(ts - start) / 1e9:.0f}s: {v / MB:.0f}" for ts, v in held_at))
            print(f"Peak: {peak / MB:.1f} MB at {(peak_ts - start) / 1e9:.1f} s")

            held = defaultdict(int)
            for r in rows:
                if r.ts <= peak_ts:
                    held[r.callsite_id] += r.size

            def stack(cs):
                out = []
                while cs is not None and cs in callsites:
                    parent, frame = callsites[cs]
                    out.append(frames.get(frame, ("?", "?")))
                    cs = parent
                return out  # leaf first

            print(f"\nTop {TOP_STACKS} stacks held at the peak (leaf first):")
            by_lib = defaultdict(int)
            ranked = sorted(((v, cs) for cs, v in held.items() if v > 0), reverse=True)
            for v, cs in ranked:
                frames_of = stack(cs)
                caller = next((lib for _, lib in frames_of if not is_allocator(lib)), "?")
                by_lib[caller] += v
            for v, cs in ranked[:TOP_STACKS]:
                print(f"\n  {v / MB:.1f} MB")
                for name, lib in stack(cs)[:FRAMES_SHOWN]:
                    print(f"    {name}  [{lib}]")

            print("\nBy library (first frame that isn't the allocator):")
            for lib, v in sorted(by_lib.items(), key=lambda x: -x[1])[:15]:
                print(f"  {v / MB:8.1f} MB  {lib}")
            print()
        return 0
    finally:
        tp.close()


if __name__ == "__main__":
    args = sys.argv[1:]
    if len(args) == 2 and args[0] == "--addr":
        sys.exit(main(addr=args[1]))
    if len(args) != 1 or args[0].startswith("-"):
        print(__doc__)
        sys.exit(2)
    sys.exit(main(args[0]))
