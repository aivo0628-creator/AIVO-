#!/usr/bin/env python3
"""Regression tests for Phase 01 traceability path and identity validation."""
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

SCRIPT = Path(__file__).resolve().parents[1] / "validate_phase_manifest.py"
IDS = ["source-intake-inspection", "modular-architecture", "android-kotlin-compose", "gradle-sdk-java",
       "platform-boundaries", "layer-separation", "secure-module-communication",
       "version-control-documentation", "supported-builds", "gradle-wrapper-repair"]

class TraceabilityValidatorTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        (self.root / "docs").mkdir()
        (self.root / "specifications/phases/Phase_01").mkdir(parents=True)
        rows = "".join(f"| {n:02d} | placeholder |\n" for n in range(1, 63))
        (self.root / "docs/PHASE_ARCHIVE_MANIFEST.md").write_text(rows)
        (self.root / "docs/PHASE_STATUS.md").write_text(rows)
        readme_lines = ["PHASE 1 --- PROJECT FOUNDATION AND ARCHITECTURE", "", *[f"- {item}" for item in ["Inspect and consolidate the uploaded AIVO project.","Establish a modular, maintainable architecture.","Configure Android with Kotlin and Jetpack Compose.","Configure Gradle, SDK versions, dependencies, and Java 17 compatibility.","Organize Android (app/), Windows/Desktop (desktop/), Web (web/ or the selected web application structure), Backend (backend/), and shared components.","Separate application logic, platform integrations, storage, and AI services.","Establish secure communication between modules.","Configure version control and project documentation.","Ensure supported builds can run in Android Studio and the selected CI environment.","Detect missing Gradle wrapper files or build configuration and repair them."]]]
        (self.root / "specifications/phases/Phase_01/README.md").write_text("\n".join(readme_lines), encoding="utf-8")
        (self.root / "specifications/phases/Phase_01/phase_config.json").write_text(json.dumps({
            "phase": 1, "title": "PROJECT FOUNDATION AND ARCHITECTURE",
            "project": "AIVO", "status": "Partially Completed"
        }))
        for name in IDS:
            (self.root / name).mkdir()
        self.matrix = {"phase": 1, "source": "specifications/phases/Phase_01/README.md",
                       "acceptance": [
                           {"id": name, "criterion": requirement, "source_requirement": requirement, "status": "partial", "evidence": [name]}
                           for name, requirement in zip(IDS, ["Inspect and consolidate the uploaded AIVO project.","Establish a modular, maintainable architecture.","Configure Android with Kotlin and Jetpack Compose.","Configure Gradle, SDK versions, dependencies, and Java 17 compatibility.","Organize Android (app/), Windows/Desktop (desktop/), Web (web/ or the selected web application structure), Backend (backend/), and shared components.","Separate application logic, platform integrations, storage, and AI services.","Establish secure communication between modules.","Configure version control and project documentation.","Ensure supported builds can run in Android Studio and the selected CI environment.","Detect missing Gradle wrapper files or build configuration and repair them."])
                       ]}
        self.write_matrix()

    def tearDown(self):
        self.temp.cleanup()

    def write_matrix(self):
        (self.root / "docs/PHASE_01_TRACEABILITY.json").write_text(json.dumps(self.matrix), encoding="utf-8")

    def run_validator(self):
        env = dict(os.environ, AIVO_REPO_ROOT=str(self.root))
        return subprocess.run([sys.executable, str(SCRIPT)], env=env, text=True, capture_output=True)

    def test_valid_traceability_passes(self):
        result = self.run_validator()
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("10 criteria", result.stdout)

    def test_displayed_criterion_cannot_drift_from_authoritative_requirement(self):
        self.matrix["acceptance"][0]["criterion"] = "   "
        self.write_matrix()
        result = self.run_validator()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("non-empty display text", result.stderr)

    def test_nonempty_display_criterion_cannot_drift_from_authoritative_requirement(self):
        self.matrix["acceptance"][0]["criterion"] = "A different but non-empty criterion."
        self.write_matrix()
        result = self.run_validator()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("exactly match its authoritative README requirement", result.stderr)

    def test_parent_traversal_is_rejected(self):
        self.matrix["acceptance"][0]["evidence"] = ["../outside"]
        self.write_matrix()
        result = self.run_validator()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("Unsafe evidence path", result.stderr)

    def test_absolute_path_is_rejected(self):
        self.matrix["acceptance"][0]["evidence"] = [str(self.root / "docs")]
        self.write_matrix()
        result = self.run_validator()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("Unsafe evidence path", result.stderr)

    def test_symlink_escape_is_rejected(self):
        outside = Path(self.temp.name).parent / (self.root.name + "-outside")
        outside.mkdir(exist_ok=True)
        try:
            (self.root / "escape").symlink_to(outside, target_is_directory=True)
            self.matrix["acceptance"][0]["evidence"] = ["escape"]
            self.write_matrix()
            result = self.run_validator()
            self.assertNotEqual(result.returncode, 0)
            self.assertIn("escapes repository", result.stderr)
        finally:
            outside.rmdir()

    def test_missing_phase_config_is_rejected(self):
        (self.root / "specifications/phases/Phase_01/phase_config.json").unlink()
        result = self.run_validator()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("Missing authoritative Phase 01 phase_config.json", result.stderr)

    def test_phase_config_identity_mismatch_is_rejected(self):
        config_path = self.root / "specifications/phases/Phase_01/phase_config.json"
        config = json.loads(config_path.read_text())
        config["phase"] = 2
        config_path.write_text(json.dumps(config))
        result = self.run_validator()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("phase=1", result.stderr)

    def test_phase_config_title_must_match_authoritative_readme(self):
        config_path = self.root / "specifications/phases/Phase_01/phase_config.json"
        config = json.loads(config_path.read_text())
        config["title"] = "UNRELATED TITLE"
        config_path.write_text(json.dumps(config))
        result = self.run_validator()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("does not match the authoritative README heading", result.stderr)

    def test_missing_source_requirement_mapping_is_rejected(self):
        self.matrix["acceptance"][3]["source_requirement"] = "unrelated requirement"
        self.write_matrix()
        result = self.run_validator()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("map every authoritative README requirement", result.stderr)

    def test_new_authoritative_requirement_cannot_be_left_unmapped(self):
        source = self.root / "specifications/phases/Phase_01/README.md"
        source.write_text(source.read_text(encoding="utf-8") + "\n- Add another foundation requirement.\n", encoding="utf-8")
        result = self.run_validator()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("map every authoritative README requirement", result.stderr)

    def test_duplicate_acceptance_id_is_rejected(self):
        self.matrix["acceptance"][-1]["id"] = IDS[0]
        self.write_matrix()
        result = self.run_validator()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("duplicated", result.stderr)

if __name__ == "__main__":
    unittest.main()
