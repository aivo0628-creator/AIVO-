#!/usr/bin/env python3
"""Regression tests for Phase 01 architecture and privacy boundary validation."""
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

SCRIPT = Path(__file__).resolve().parents[1] / "validate_architecture.py"

class ArchitectureValidatorTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        files = [
            "settings.gradle.kts", "build.gradle.kts", "gradlew", "gradlew.bat",
            "gradle/wrapper/gradle-wrapper.jar", "gradle/wrapper/gradle-wrapper.properties",
            "app/build.gradle.kts", "app/src/main/AndroidManifest.xml",
            "app/src/main/java/com/aivo/app/MainActivity.kt", "shared/build.gradle.kts",
            "shared/src/main/kotlin/com/aivo/shared/security/MicrophoneConsent.kt",
            "shared/src/main/kotlin/com/aivo/shared/chat/ChatContracts.kt",
            "backend/src/server.mjs", "web/index.html", "web/src/app.js",
            "desktop/Aivo.Desktop.csproj",
            "app/src/main/java/com/aivo/app/device/AndroidDeviceControlsCard.kt",
        ]
        for relative in files:
            path = self.root / relative
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text("", encoding="utf-8")
        (self.root / "settings.gradle.kts").write_text('include(":app", ":shared")', encoding="utf-8")
        (self.root / "app/build.gradle.kts").write_text('implementation(project(":shared"))\nsourceCompatibility = JavaVersion.VERSION_17\ntargetCompatibility = JavaVersion.VERSION_17\njvmTarget = "17"', encoding="utf-8")
        (self.root / "gradle/wrapper/gradle-wrapper.properties").write_text(
            "distributionUrl=https\\://services.gradle.org/distributions/gradle-8.11.1-bin.zip", encoding="utf-8")
        (self.root / "shared/build.gradle.kts").write_text('plugins { id("org.jetbrains.kotlin.jvm") }\nkotlin { jvmToolchain(17) }', encoding="utf-8")
        (self.root / "shared/src/main/kotlin/com/aivo/shared/security/MicrophoneConsent.kt").write_text(
            "fun newSession(): MicrophoneConsent = MicrophoneConsent(MicrophoneState.OFF)\nrequire(userInitiated)",
            encoding="utf-8")
        (self.root / "app/src/main/java/com/aivo/app/MainActivity.kt").write_text(
            'MicrophoneConsent.newSession()\nText("MIC OFF")', encoding="utf-8")
        (self.root / "app/src/main/java/com/aivo/app/device/AndroidDeviceControlsCard.kt").write_text(
            "Settings.ACTION_WIFI_SETTINGS Settings.ACTION_BLUETOOTH_SETTINGS "
            "Settings.ACTION_DISPLAY_SETTINGS getLaunchIntentForPackage BatteryManager.EXTRA_LEVEL StatFs",
            encoding="utf-8")
        (self.root / "web/src/app.js").write_text("export const ready = true;", encoding="utf-8")

    def tearDown(self):
        self.temp.cleanup()

    def run_validator(self):
        env = dict(os.environ, AIVO_REPO_ROOT=str(self.root))
        return subprocess.run([sys.executable, str(SCRIPT)], env=env, text=True, capture_output=True)

    def test_minimal_separated_platform_structure_passes(self):
        result = self.run_validator()
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("architecture validation PASSED", result.stdout)

    def test_platform_framework_import_in_shared_contracts_is_rejected(self):
        shared = self.root / "shared/src/main/kotlin/com/aivo/shared/chat/ChatContracts.kt"
        shared.write_text("import androidx.compose.runtime.Composable", encoding="utf-8")
        result = self.run_validator()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("Platform-specific import leaked into shared contracts", result.stdout)

    def test_provider_secret_identifier_in_client_module_is_rejected(self):
        client = self.root / "web/src/app.js"
        client.write_text('const keyName = "OPENAI_API_KEY";', encoding="utf-8")
        result = self.run_validator()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("provider credential reference leaked", result.stdout)


    def test_android_java_target_mismatch_is_rejected(self):
        app = self.root / "app/build.gradle.kts"
        app.write_text(
            'implementation(project(":shared"))\\n'
            'sourceCompatibility = JavaVersion.VERSION_17\\n'
            'targetCompatibility = JavaVersion.VERSION_11\\n'
            'jvmTarget = "17"',
            encoding="utf-8")
        result = self.run_validator()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("Android Java target compatibility must target Java 17", result.stdout)

    def test_shared_kotlin_toolchain_mismatch_is_rejected(self):
        shared = self.root / "shared/build.gradle.kts"
        shared.write_text('plugins { id("org.jetbrains.kotlin.jvm") }\\nkotlin { jvmToolchain(11) }', encoding="utf-8")
        result = self.run_validator()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("Shared Kotlin/JVM toolchain must target Java 17", result.stdout)

if __name__ == "__main__":
    unittest.main()
