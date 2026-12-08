# Phase 01 — Foundation and Architecture

## Source acceptance criteria

- Modular, maintainable AIVO architecture.
- Android Kotlin and Jetpack Compose setup.
- Gradle, SDK, dependencies, and Java 17 compatibility.
- Explicit Android, desktop, web, backend, and shared boundaries.
- Separation of application logic, platform integrations, storage, and AI services.
- Secure communication between modules.
- Version control and project documentation.
- CI build support and Gradle wrapper validation.

## Current evidence

- Android application scaffold is present in `app/`.
- Android Gradle configuration explicitly aligns Java and Kotlin bytecode targets to Java 17.
- Gradle wrapper scripts, JAR, and properties are committed; Android CI uses the wrapper.
- Shared Kotlin/JVM module is included as `:shared`.
- `MicrophoneConsent` starts every new session in OFF state and requires an explicit user-action flag to transition to LISTENING.
- Android main screen reads the shared consent state and visibly displays `MIC OFF`; it does not request or activate audio capture.
- Android CI run `47881081477` passed with the microphone OFF UI integration and uploaded artifact `16086439783`.
- Shared chat contracts define message roles, English/Urdu/Hindi locales, Urdu RTL metadata, attachment validation, message validation, and non-empty conversation requests.
- `ApiEndpointPolicy` requires HTTPS for remote service endpoints and allows HTTP only for explicitly enabled loopback development; credentials, query strings, fragments, and unsupported schemes are rejected.
- Added platform-neutral `SecureStorage` interface and validated secret aliases, with JVM tests.
- Implemented Android secure storage using Android Keystore AES-256-GCM; encrypted values only are persisted in private SharedPreferences.
- Added Android instrumentation test for encrypted write/read/delete and ciphertext-at-rest verification; emulator CI is being enabled.
- Implemented Windows current-user DPAPI secret storage with validated aliases, ciphertext-only files, atomic writes, and temporary-buffer clearing; Windows CI compile verification is being run.
- Added server-side AI-provider adapter contract that requires server-side credentials and rejects missing credentials or invalid requests; no provider is marked configured.
- API endpoint policy JVM tests passed in Android CI run `47879859780`.
- Android CI run `47879066541` succeeded using the committed Gradle wrapper; debug APK artifact ID `16087450038` was uploaded.
- Repository CI run `47879380920` passed phase-manifest and architecture/privacy boundary validators.
- Latest architecture/privacy validator run `47881121883` also passed.
- Backend foundation provides GET health and status endpoints, rejects unsupported methods, and reports unconfigured assistant/auth capabilities honestly.
- Protected service-status endpoint requires a server-side bearer token of at least 32 characters; token comparison is constant-time and missing/invalid credentials are rejected.
- Backend tests cover health, status, method rejection, unknown routes, and protected-route authentication.
- Web shell supports English, Urdu RTL, and Hindi; it displays microphone OFF and does not request browser audio access.
- Web tests cover locale support and the no-audio-permission baseline; a static build script produces `web/dist`.
- Windows WPF desktop shell and project file have been added; the shell visibly reports microphone OFF.
- Platform Foundation workflow run `47877061711` passed backend tests, web tests/build, output verification, and Windows WPF Release compilation.
- Latest Platform Foundation run `47880578098` succeeded: 12 backend tests, 2 web tests, static web build, and Windows WPF Release compilation.

## Remaining acceptance criteria

- Integrate the protected service boundary with a real client using HTTPS and server-side secret storage.
- Design user identity, OAuth/OIDC, and per-user authorization before adding user-data endpoints.
- Expand backend/API integration tests and Android client integration tests.
- Complete architecture/security review with resolved dependency inventory and deeper automated security scanning.
- Reconcile all Phase 01 source acceptance criteria with evidence.

Phase 01 remains PARTIALLY COMPLETED until all remaining criteria have verified evidence.
