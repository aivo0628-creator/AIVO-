#!/usr/bin/env python3
"""Validate the AIVO 62-phase tracker and intake manifest."""
from pathlib import Path
import re
import sys

root = Path(__file__).resolve().parents[1]
manifest = (root / "docs/PHASE_ARCHIVE_MANIFEST.md").read_text(encoding="utf-8")
tracker = (root / "docs/PHASE_STATUS.md").read_text(encoding="utf-8")

manifest_phases = [int(x) for x in re.findall(r"^\|\s*(\d{1,2})\s*\|", manifest, re.M)]
tracker_phases = [int(x) for x in re.findall(r"^\|\s*(\d{1,2})\s*\|", tracker, re.M)]
expected = list(range(1, 63))
if manifest_phases != expected:
    print(f"Manifest phase sequence invalid: {len(manifest_phases)} rows", file=sys.stderr)
    sys.exit(1)
if tracker_phases != expected:
    print(f"Tracker phase sequence invalid: {len(tracker_phases)} rows", file=sys.stderr)
    sys.exit(1)
print("AIVO metadata validation PASS: phases 01–62 present exactly once.")
