#!/usr/bin/env python3
"""Validate AIVO's initial platform boundaries and privacy defaults."""

from pathlib import Path
import os
import re
import sys

ROOT = Path(os.environ.get("AIVO_REPO_ROOT", Path(__file__).resolve().parents[1])).resolve()
ERRORS: list[str] = []

REQUIRED = [
    "settings.gradle.kts",
    "build.gradle.kts",
    "gradlew",
    "gradlew.bat",
    "gradle/wrapper/gradle-wrapper.jar",
    "gradle/wrapper/gradle-wrapper.properties",
    "app/build.gradle.kts",
    "app/src/main/AndroidManifest.xml",
    "app/src/main/java/com/aivo/app/MainActivity.kt",
    "shared/build.gradle.kts",
    "shared/src/main/kotlin/com/aivo/shared/security/MicrophoneConsent.kt",
    "shared/src/main/kotlin/com/aivo/shared/chat/ChatContracts.kt",
    "backend/src/server.mjs",
    "web/index.html",
    "web/src/app.js",
    "desktop/Aivo.Desktop.csproj",
]

for relative in REQUIRED:
    if not (ROOT / relative).is_file():
        ERRORS.append(f"Missing required foundation file: {relative}")

settings = (ROOT / "settings.gradle.kts").read_text(encoding="utf-8")
if 'include(":app", ":shared")' not in settings:
    ERRORS.append("Gradle settings must include both :app and :shared.")

app_gradle = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
if 'implementation(project(":shared"))' not in app_gradle:
    ERRORS.append("Android app must depend on the shared contracts module.")

wrapper = ROOT / "gradle/wrapper/gradle-wrapper.properties"
if wrapper.exists():
    wrapper_text = wrapper.read_text(encoding="utf-8")
    if "gradle-8.11.1-bin.zip" not in wrapper_text:
        ERRORS.append("Gradle wrapper distribution must be pinned to Gradle 8.11.1.")

consent = ROOT / "shared/src/main/kotlin/com/aivo/shared/security/MicrophoneConsent.kt"
if consent.exists():
    consent_text = consent.read_text(encoding="utf-8")
    if "fun newSession(): MicrophoneConsent = MicrophoneConsent(MicrophoneState.OFF)" not in consent_text:
        ERRORS.append("Every new microphone-consent session must start OFF.")
    if "require(userInitiated)" not in consent_text:
        ERRORS.append("Microphone activation must require an explicit user action.")

activity = ROOT / "app/src/main/java/com/aivo/app/MainActivity.kt"
if activity.exists():
    activity_text = activity.read_text(encoding="utf-8")
    if "MicrophoneConsent.newSession()" not in activity_text or "MIC OFF" not in activity_text:
        ERRORS.append("Android app must visibly display the shared microphone OFF-by-default state.")

manifest = ROOT / "app/src/main/AndroidManifest.xml"
voice_doc = ROOT / "docs/PHASE_04_IMPLEMENTATION.md"
voice_ui = ROOT / "app/src/main/java/com/aivo/app/chat/EncryptedLocalChatCard.kt"
if manifest.exists():
    manifest_text = manifest.read_text(encoding="utf-8")
    if "android.permission.RECORD_AUDIO" in manifest_text:
        if not voice_doc.is_file() or not voice_ui.is_file():
            ERRORS.append("Microphone permission is allowed only when the explicit voice-phase implementation and documentation exist.")
        else:
            voice_text = voice_ui.read_text(encoding="utf-8")
            required_voice_guards = [
                "rememberLauncherForActivityResult",
                "microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)",
                "SpeechRecognizer.createSpeechRecognizer",
                "Lifecycle.Event.ON_STOP",
                'mutableStateOf("MIC OFF")',
                "isProcessingSpeech",
            ]
            for guard in required_voice_guards:
                if guard not in voice_text:
                    ERRORS.append(f"Explicit voice implementation is missing privacy guard: {guard}")
            if "FOREGROUND_SERVICE_MICROPHONE" in manifest_text or 'foregroundServiceType="microphone"' in manifest_text:
                ERRORS.append("A background microphone foreground service is not allowed in the explicit tap-to-speak phase.")
    elif voice_doc.is_file() and voice_ui.is_file():
        ERRORS.append("Phase 04 voice controls exist but RECORD_AUDIO permission is missing from the manifest.")

device_controls = ROOT / "app/src/main/java/com/aivo/app/device/AndroidDeviceControlsCard.kt"
if not device_controls.is_file():
    ERRORS.append("Phase 05 Android device controls card is missing.")
else:
    device_text = device_controls.read_text(encoding="utf-8")
    for control in [
        "Settings.ACTION_WIFI_SETTINGS",
        "Settings.ACTION_BLUETOOTH_SETTINGS",
        "Settings.ACTION_DISPLAY_SETTINGS",
        "getLaunchIntentForPackage",
        "BatteryManager.EXTRA_LEVEL",
        "StatFs",
    ]:
        if control not in device_text:
            ERRORS.append(f"Android device controls are missing permitted workflow: {control}")
if manifest.exists():
    manifest_text = manifest.read_text(encoding="utf-8")
    if "android.permission.QUERY_ALL_PACKAGES" in manifest_text:
        ERRORS.append("Android app discovery must not request QUERY_ALL_PACKAGES.")
    if "android.permission.WRITE_SETTINGS" in manifest_text:
        ERRORS.append("Android display/system settings must remain under explicit OS settings UI.")

speech_output = ROOT / "app/src/main/java/com/aivo/app/voice/AivoSpeechOutput.kt"
notification_ui = ROOT / "app/src/main/java/com/aivo/app/notifications/NotificationAccessCard.kt"
if speech_output.is_file() and notification_ui.is_file():
    speech_text = speech_output.read_text(encoding="utf-8")
    notification_ui_text = notification_ui.read_text(encoding="utf-8")
    for guard in ["TextToSpeech(context.applicationContext)", "fun stop()", "fun close()", "pendingText = null"]:
        if guard not in speech_text:
            ERRORS.append(f"Speech output is missing explicit lifecycle/privacy guard: {guard}")
    for guard in ["speechOutput.speak(", "speechOutput.stop()", "Lifecycle.Event.ON_STOP"]:
        if guard not in notification_ui_text:
            ERRORS.append(f"Notification TTS must remain user-triggered and foreground-bound: {guard}")

notification_service = ROOT / "app/src/main/java/com/aivo/app/notifications/AivoNotificationListenerService.kt"
notification_repository = ROOT / "app/src/main/java/com/aivo/app/notifications/AivoNotificationRepository.kt"
if notification_service.is_file() and notification_repository.is_file():
    service_text = notification_service.read_text(encoding="utf-8")
    repository_text = notification_repository.read_text(encoding="utf-8")
    for guard in [
        "com.whatsapp",
        "com.whatsapp.w4b",
        "onNotificationPosted",
        "contentIntent",
    ]:
        if guard not in service_text:
            ERRORS.append(f"Notification listener is missing supported, user-triggered behavior: {guard}")
    if "takeLast(30)" not in repository_text:
        ERRORS.append("Notification memory retention must remain bounded to 30 entries.")
    if "SharedPreferences" in service_text or "secureStorage.write" in service_text:
        ERRORS.append("Messaging notification content must not be persisted by the initial listener.")
    if manifest.exists() and "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE" not in manifest.read_text(encoding="utf-8"):
        ERRORS.append("Notification listener must be protected by BIND_NOTIFICATION_LISTENER_SERVICE.")
if manifest.exists():
    for forbidden_permission in [
        "android.permission.READ_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.SEND_SMS",
        "android.permission.QUERY_ALL_PACKAGES",
    ]:
        if forbidden_permission in manifest.read_text(encoding="utf-8"):
            ERRORS.append(f"Unexpected broad or sensitive permission in manifest: {forbidden_permission}")

web_script = ROOT / "web/src/app.js"
if web_script.exists():
    web_text = web_script.read_text(encoding="utf-8")
    if re.search(r"getUserMedia|MediaRecorder|webkitSpeechRecognition", web_text):
        ERRORS.append("Web foundation must not capture audio before explicit voice controls are implemented.")

shared_root = ROOT / "shared/src/main"
for source in shared_root.rglob("*.kt") if shared_root.exists() else []:
    source_text = source.read_text(encoding="utf-8")
    if re.search(r"^import\s+(android\.|androidx\.|java\.awt\.|javax\.swing\.)", source_text, re.MULTILINE):
        ERRORS.append(f"Platform-specific import leaked into shared contracts: {source.relative_to(ROOT)}")

# Shared contracts must remain platform- and transport-neutral. Network/server
# adapters belong in their owning platform or backend module, never in shared.
shared_forbidden_import = re.compile(
    r"^import\s+(?:android\.|androidx\.|java\.awt\.|javax\.swing\.|"
    r"okhttp3\.|retrofit2\.|io\.ktor\.client\.|org\.springframework\.)",
    re.MULTILINE,
)
for source in shared_root.rglob("*.kt") if shared_root.exists() else []:
    source_text = source.read_text(encoding="utf-8")
    if shared_forbidden_import.search(source_text):
        ERRORS.append(f"Platform/network framework dependency leaked into shared contracts: {source.relative_to(ROOT)}")

# The shared module must be a plain Kotlin/JVM contract module. Keep Android,
# desktop UI, and transport implementations in their owning platform modules.
shared_build = ROOT / "shared/build.gradle.kts"
if not shared_build.is_file():
    ERRORS.append("Shared module Gradle configuration is missing.")
else:
    shared_build_text = shared_build.read_text(encoding="utf-8")
    if 'id("org.jetbrains.kotlin.jvm")' not in shared_build_text:
        ERRORS.append("Shared module must use the Kotlin/JVM plugin.")
    if re.search(r"""id\(["']com\.android\.library["']\)""", shared_build_text):
        ERRORS.append("Shared contracts must not apply the Android library plugin.")
    if re.search(
        r"""(?:implementation|api|compileOnly)\s*\(\s*["'](?:androidx\.|com\.android\.|okhttp3\.|retrofit2\.|io\.ktor\.|org\.springframework\.)""",
        shared_build_text,
    ):
        ERRORS.append("Shared contracts must not declare platform or network-framework dependencies.")

# Catch fully-qualified references as well as imports; an import-only scan can
# miss platform coupling written directly in a type or call expression.
shared_fqcn_forbidden = re.compile(
    r'''(?<![A-Za-z0-9_])(?:android\.(?:content|app|os|view)|androidx\.|java\.awt\.|javax\.swing\.|okhttp3\.|retrofit2\.|io\.ktor\.)'''
)
for source in shared_root.rglob("*.kt") if shared_root.exists() else []:
    source_text = source.read_text(encoding="utf-8")
    if shared_fqcn_forbidden.search(source_text):
        ERRORS.append(f"Fully-qualified platform/transport type leaked into shared contracts: {source.relative_to(ROOT)}")

# Provider credentials are server-side only. Detect accidental configuration
# references in shipped clients before they can become bundled secrets.
client_roots = [ROOT / "app", ROOT / "web", ROOT / "desktop", ROOT / "shared"]
provider_secret_names = re.compile(
    r"\b(?:OPENAI_API_KEY|ANTHROPIC_API_KEY|GOOGLE_API_KEY|GEMINI_API_KEY)\b"
)
for client_root in client_roots:
    if not client_root.exists():
        continue
    for source in client_root.rglob("*"):
        if not source.is_file() or source.suffix.lower() not in {
            ".kt", ".kts", ".java", ".js", ".mjs", ".json", ".cs", ".xaml", ".xml"
        }:
            continue
        try:
            content = source.read_text(encoding="utf-8")
        except UnicodeDecodeError:
            continue
        if provider_secret_names.search(content):
            ERRORS.append(
                f"Server-side provider credential reference leaked into client/shared module: {source.relative_to(ROOT)}"
            )

source_roots = [ROOT / "app", ROOT / "shared", ROOT / "backend", ROOT / "web", ROOT / "desktop"]
secret_patterns = [
    re.compile(r"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----"),
    re.compile(r"AKIA[0-9A-Z]{16}"),
    re.compile(r"gh[pousr]_[A-Za-z0-9]{20,}"),
    re.compile(r"xox[baprs]-[A-Za-z0-9-]{10,}"),
    re.compile(r"AIza[0-9A-Za-z_-]{35}"),
    re.compile(r"sk_live_[0-9A-Za-z]{16,}"),
]
for source_root in source_roots:
    if not source_root.exists():
        continue
    for source in source_root.rglob("*"):
        if not source.is_file() or source.suffix.lower() not in {".kt", ".kts", ".java", ".js", ".mjs", ".json", ".cs", ".xaml", ".xml", ".html", ".css"}:
            continue
        try:
            content = source.read_text(encoding="utf-8")
        except UnicodeDecodeError:
            continue
        for pattern in secret_patterns:
            if pattern.search(content):
                ERRORS.append(f"Possible private credential material found in source file: {source.relative_to(ROOT)}")


# Android and shared Kotlin bytecode must target the same supported Java 17
# baseline. Checking both Gradle files catches drift before a CI build.
if app_gradle:
    if "sourceCompatibility = JavaVersion.VERSION_17" not in app_gradle:
        ERRORS.append("Android Java source compatibility must target Java 17.")
    if "targetCompatibility = JavaVersion.VERSION_17" not in app_gradle:
        ERRORS.append("Android Java target compatibility must target Java 17.")
    if 'jvmTarget = "17"' not in app_gradle:
        ERRORS.append("Android Kotlin bytecode target must be Java 17.")

if shared_build.is_file():
    if not re.search(r"jvmToolchain\\s*\\(\\s*17\\s*\\)", shared_build_text):
        ERRORS.append("Shared Kotlin/JVM toolchain must target Java 17.")

if ERRORS:
    print("AIVO architecture validation FAILED:")
    for error in ERRORS:
        print(f"- {error}")
    sys.exit(1)

print("AIVO architecture validation PASSED.")
print("Verified: platform boundaries, Gradle wrapper, shared module, microphone OFF default, explicit permission-gated tap-to-speak, stop-on-background lifecycle guard, user-controlled device settings, least-privilege app discovery, optional notification access, in-memory notification retention, explicit foreground-bound TTS, and basic secret-material scan.")
