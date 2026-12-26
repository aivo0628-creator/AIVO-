#!/usr/bin/env python3
"""Validate AIVO phase metadata and Phase 01 acceptance traceability."""
from pathlib import Path, PurePosixPath
import json
import os
import re

root = Path(os.environ.get("AIVO_REPO_ROOT", Path(__file__).resolve().parents[1])).resolve()
manifest = (root / "docs/PHASE_ARCHIVE_MANIFEST.md").read_text(encoding="utf-8")
tracker = (root / "docs/PHASE_STATUS.md").read_text(encoding="utf-8")

manifest_phases = [int(x) for x in re.findall(r"^\|\s*(\d{1,2})\s*\|", manifest, re.M)]
tracker_phases = [int(x) for x in re.findall(r"^\|\s*(\d{1,2})\s*\|", tracker, re.M)]
expected = list(range(1, 63))
if manifest_phases != expected:
    raise SystemExit(f"Manifest phase sequence invalid: expected 62 ordered rows, found {len(manifest_phases)}.")
if tracker_phases != expected:
    raise SystemExit(f"Tracker phase sequence invalid: expected 62 ordered rows, found {len(tracker_phases)}.")

matrix_path = root / "docs/PHASE_01_TRACEABILITY.json"
matrix = json.loads(matrix_path.read_text(encoding="utf-8"))
if matrix.get("phase") != 1 or matrix.get("source") != "specifications/phases/Phase_01/README.md":
    raise SystemExit("Phase 01 traceability matrix has an invalid source reference.")
items = matrix.get("acceptance")
required_ids = {
    "modular-architecture", "android-kotlin-compose", "gradle-sdk-java",
    "platform-boundaries", "layer-separation", "secure-module-communication",
    "version-control-documentation", "supported-builds", "gradle-wrapper-repair",
}
if not isinstance(items, list) or any(not isinstance(item, dict) for item in items):
    raise SystemExit("Phase 01 acceptance criteria must be a list of objects.")
ids = [item.get("id") for item in items]
if len(ids) != len(set(ids)) or set(ids) != required_ids:
    raise SystemExit("Phase 01 acceptance criteria are missing, duplicated, or unexpected.")
for item in items:
    criterion = item.get("id")
    if item.get("status") not in {"verified", "partial", "blocked", "not-started"}:
        raise SystemExit(f"Invalid status for Phase 01 criterion {criterion!r}.")
    evidence = item.get("evidence")
    if not isinstance(evidence, list) or not evidence:
        raise SystemExit(f"Missing evidence paths for Phase 01 criterion {criterion!r}.")
    for relative_path in evidence:
        if not isinstance(relative_path, str) or not relative_path.strip():
            raise SystemExit(f"Invalid evidence path for Phase 01 criterion {criterion!r}.")
        logical = PurePosixPath(relative_path)
        if logical.is_absolute() or ".." in logical.parts or "\\" in relative_path:
            raise SystemExit(f"Unsafe evidence path for Phase 01 criterion {criterion!r}: {relative_path!r}")
        candidate = (root / Path(*logical.parts)).resolve()
        try:
            candidate.relative_to(root)
        except ValueError:
            raise SystemExit(f"Evidence path escapes repository for Phase 01 criterion {criterion!r}: {relative_path!r}")
        if not candidate.exists():
            raise SystemExit(f"Missing evidence for Phase 01 criterion {criterion!r}: {relative_path}")

print("AIVO metadata validation PASS: phases 01–62 present exactly once.")
print(f"Phase 01 traceability validation PASS: {len(items)} criteria have safe, existing evidence paths.")
