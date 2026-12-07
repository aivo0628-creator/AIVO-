# Phase 01 — Foundation and Architecture

## Source acceptance criteria

- Modular, maintainable AIVO architecture.
- Android Kotlin and Jetpack Compose setup.
- Gradle, SDK, dependencies, and Java 17 compatibility.
- Explicit Android, desktop, web, backend, and shared boundaries.
- Separation of application logic, platform integrations, storage, and AI services.
- Secure module communication.
- Version control and project documentation.
- CI build support and Gradle wrapper validation.

## Current evidence

- Android application scaffold is present in `app/`.
- Android Gradle configuration explicitly aligns Java and Kotlin bytecode targets to Java 17.
- Platform boundary READMEs exist under `android/`, `desktop/`, `web/`, `backend/`, and `shared/`.
- Shared Kotlin/JVM module is included as `:shared`.
- `MicrophoneConsent` starts every new session in OFF state and requires an explicit user-action flag to transition to LISTENING.
- Shared-module unit tests cover default OFF, explicit activation, rejection of non-user-initiated activation, and turning the microphone off.
- Android app depends on the shared module.
- Android GitHub Actions workflow runs JVM unit tests before assembling the debug APK.
- Earlier Android CI debug APK build succeeded; the new shared-module CI run is pending verification.

## Remaining acceptance criteria

- Add and verify the Gradle wrapper files.
- Verify the new shared contract tests and Android build in GitHub Actions.
- Expand shared API/domain contracts and secure inter-module communication.
- Implement actual desktop, web, and backend build scaffolds.
- Complete architecture tests and security review.

Phase 01 remains PARTIALLY COMPLETED until the remaining criteria have verified evidence.
