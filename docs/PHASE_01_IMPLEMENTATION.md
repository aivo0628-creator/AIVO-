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
- Shared Kotlin/JVM module is included as `:shared`.
- `MicrophoneConsent` starts every new session in OFF state and requires an explicit user-action flag to transition to LISTENING.
- Shared-module unit tests cover default OFF, explicit activation, rejection of non-user-initiated activation, and turning the microphone off.
- Shared chat contracts define message roles, English/Urdu/Hindi locales, Urdu RTL metadata, attachment validation, message validation, and non-empty conversation requests; six JVM tests cover these rules.
- Android app depends on the shared module.
- Android CI runs JVM unit tests before assembling the debug APK.
- Android CI run `47876389952` succeeded, including tests, APK assembly, and artifact upload.
- Backend foundation provides GET health and status endpoints, rejects unsupported methods, and reports unconfigured assistant/auth capabilities honestly.
- Backend endpoint tests cover health, status, method rejection, and unknown routes.
- Web shell supports English, Urdu RTL, and Hindi; it displays microphone OFF and does not request browser audio access.
- Web tests cover locale support and the no-audio-permission baseline; a static build script produces `web/dist`.
- Windows WPF desktop shell and project file have been added; the shell visibly reports microphone OFF.
- Cross-platform CI workflow run \`47877061711\` passed backend tests, web tests/build, output verification, and Windows WPF Release compilation.

## Remaining acceptance criteria

- Define and test a permission-aware inter-module API boundary for future authenticated integrations.
- Expand backend/API integration tests and Android client integration tests.
- Reconcile all Phase 01 source acceptance criteria with evidence.
- Expand shared API/domain contracts and secure inter-module communication.
- Complete architecture tests and security review.
- Implement production application functionality and integrations for each platform.

Phase 01 remains PARTIALLY COMPLETED until all remaining criteria have verified evidence.
