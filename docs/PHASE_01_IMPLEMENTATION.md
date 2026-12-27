# Phase 01 — Foundation and Architecture

## Authoritative acceptance criteria

- Inspect and consolidate the uploaded AIVO project.
- Modular, maintainable AIVO architecture.
- Android Kotlin and Jetpack Compose setup.
- Gradle, SDK, dependencies, and Java 17 compatibility.
- Explicit Android, desktop, web, backend, and shared boundaries.
- Separation of application logic, platform integrations, storage, and AI services.
- Secure communication contracts between modules.
- Version control and project documentation.
- Supported builds run in Android Studio and the selected CI environment.
- Missing Gradle wrapper files/build configuration are detected and repaired.

## Implemented

- Independent Android Kotlin/Jetpack Compose application with Java/Kotlin JVM 17 alignment.
- Gradle wrapper scripts, wrapper JAR, and wrapper properties committed; Android CI runs the wrapper.
- Explicit `app/`, `shared/`, `backend/`, `web/`, and `desktop/` boundaries.
- Shared Kotlin/JVM contracts for chat messages, attachments, English/Urdu/Hindi locales, Urdu RTL, microphone consent, HTTPS endpoint policy, and secure-storage ports.
- Microphone sessions default OFF; Android displays MIC OFF and does not request microphone permission or start audio capture.
- Android public capability-status client reads optional `AIVO_API_BASE_URL`, validates remote HTTPS, disables redirects, applies 5-second timeouts, checks JSON content type, caps response size at 64 KiB, and sends no service/user credentials.
- Controlled HTTPS integration test passed in Android CI run `48110178712`; it verified successful AIVO JSON parsing and no Authorization header using an ephemeral test certificate/truststore.
- Web public capability-status client uses HTTPS-only production URLs, `credentials: omit`, no-store caching, and redirect rejection.
- Backend public health/status routes, protected service-status route with constant-time bearer validation, response security headers, exact-origin CORS allowlist, and server-side AI-provider adapter boundary.
- Android Keystore AES-256-GCM secure-storage adapter; encrypted payload only is stored in private SharedPreferences.
- Windows current-user DPAPI secure-storage adapter; ciphertext-only files, atomic writes, alias validation, and temporary-buffer clearing.
- Windows DPAPI round-trip/delete and alias-validation tests.
- Android status-client JVM tests cover configuration, URL policy, no Authorization header, response content type, and response-size limits.
- Android Keystore instrumentation test source covers encrypted write/read/delete and ciphertext-at-rest; standard Android CI compiles the instrumentation test source. Emulator execution is reserved for explicit workflow dispatch.
- Backend, web, Android, and Windows CI workflows; repository architecture/privacy validator; dependency inventory; security review; and phase tracker.
- Authoritative Phase 02 and Phase 03 README/config files extracted from the verified source archive and committed. Those phases remain NOT STARTED.

## Verified evidence

- Android CI run `48108085939`: SUCCESS; debug APK artifact ID `16190420586`, 9,063,014 bytes.
- Android CI run `48108300438`: SUCCESS; `./gradlew --no-daemon test :app:assembleDebug :app:compileDebugAndroidTestKotlin` passed, including instrumentation-test source compilation.
- Platform CI run `48107239619`: SUCCESS; backend tests, web tests/build/configured endpoint verification, Windows WPF Release build, and Windows DPAPI runtime tests passed.
- Repository metadata/architecture validation run `48108118546`: SUCCESS.
- Earlier Android loopback status-client integration run `48105296424`: SUCCESS.

## Remaining Phase 01 verification

1. Run the Android Keystore instrumentation test on an emulator/device through the explicit workflow-dispatch path.
2. Complete the line-by-line traceability check against the Phase 01 source README/config.
3. Generate a resolved dependency/SBOM report and complete the deeper automated security review.

OAuth providers, user account/session flows, production AI-provider credentials, chat persistence, and voice assistant operation belong to later phases and are not represented as completed Phase 01 work.

**Status: PARTIALLY COMPLETED.** Do not mark Phase 01 complete until the remaining verification above has evidence.
