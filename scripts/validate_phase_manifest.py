#!/usr/bin/env python3
"""Validate AIVO phase metadata and Phase 01 acceptance traceability."""
from pathlib import Path
import json
import re
import sys

root = Path(__file__).resolve().parents[1]
manifest = (root / "docs/PHASE_ARCHIVE_MANIFEST.md").read_text(encoding="utf-8")
tracker = (root / "docs/PHASE_STATUS.md").read_text(encoding="utf-8")

manifest_phases = [int(x) for x in re.findall(r"^\\|\\s*(\\d{1,2})\\s*\\|", manifest, re.M)]
tracker_phases = [int(x) for x in re.findall(r"^\\|\\s*(\\d{1,2})\\s*\\|", tracker, re.M)]
expected = list(range(1, 63))
if manifest_phases != expected:
    print(f"Manifest phase sequence invalid: {len(manifest_phases)} rows", file=sys.stderr)
    sys.exit(1)
if tracker_phases != expected:
    print(f"Tracker phase sequence invalid: {len(tracker_phases)} rows", file=sys.stderr)
    sys.exit(1)

matrix_path = root / "docs/PHASE_01_TRACEABILITY.json"
matrix = json.loads(matrix_path.read_text(encoding="utf-8"))
if matrix.get("phase") != 1 or matrix.get("source") != "specifications/phases/Phase_01/README.md":
    raise SystemExit("Phase 01 traceability matrix has an invalid source reference.")
items = matrix.get("acceptance")
required_ids = {
    "modular-architecture",
    "android-kotlin-compose",
    "gradle-sdk-java",
    "platform-boundaries",
    "layer-separation",
    "secure-module-communication",
    "version-control-documentation",
    "supported-builds",
    "gradle-wrapper-repair",
}
if not isinstance(items, list) or {item.get("id") for item in items} != required_ids:
    raise SystemExit("Phase 01 acceptance criteria are missing, duplicated, or unexpected.")
for item in items:
    if item.get("status") not in {"verified", "partial", "blocked", "not-started"}:
        raise SystemExit(f"Invalid status for Phase 01 criterion {item.get('id')!r}.")
    evidence = item.get("evidence")
    if not isinstance(evidence, list) or not evidence:
        raise SystemExit(f"Missing evidence paths for Phase 01 criterion {item.get('id')!r}.")
    for relative_path in evidence:
        candidate = root / relative_path
        if not candidate.exists():
            raise SystemExit(
                f"Missing evidence for Phase 01 criterion {item.get('id')!r}: {relative_path}"
            )

print("AIVO metadata validation PASS: phases 01–62 present exactly once.")
print(f"Phase 01 traceability validation PASS: {len(items)} criteria have existing evidence paths.")
