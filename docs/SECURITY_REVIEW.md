# AIVO Initial Security and Privacy Review

**Review date:** 2026-12-07  
**Scope:** Phase 01 foundation only; this is not a production security certification.

## Verified controls

- Android manifest does not request `RECORD_AUDIO` in the foundation build.
- Android app displays `MIC OFF` from the shared consent state; no audio capture API is enabled.
- Shared `MicrophoneConsent` creates every new session in OFF state.
- Shared microphone activation requires an explicit user-action signal.
- Web foundation does not call `getUserMedia`, `MediaRecorder`, or browser speech-recognition APIs.
- Shared Kotlin/JVM module has no Android, AndroidX, AWT, or Swing imports.
- Shared `ApiEndpointPolicy` requires HTTPS for remote endpoints and permits HTTP only for explicitly enabled loopback development.
- API endpoint policy rejects embedded credentials, query strings, fragments, and unsupported schemes.
- Repository ignores common local environment and signing-key file patterns.
- Backend exposes public read-only health/capability status and a separate protected service-status route.
- Protected route requires a high-entropy server-side bearer token of at least 32 characters; comparison uses constant-time byte comparison and never echoes the token.
- User accounts, OAuth/OIDC, per-user authorization, and user-data APIs remain unimplemented.
- Platform Foundation run `47880578098` passed 12 backend tests, including protected service-route behavior, plus web tests/build and Windows WPF compilation.
- A basic source scan checks tracked implementation files for private-key blocks and common AWS access-key patterns.
- Android CI uses the committed Gradle wrapper and read-only repository permissions.

## Limitations

- OAuth/OIDC, account sessions, token validation, authorization, secure vault, database, remote execution, and audit logging are not implemented.
- Backend health/status endpoints are not an authenticated production API.
- The source scan is a baseline guard, not a substitute for a dedicated secret scanner, SAST, dependency review, or penetration test.
- Android secure-storage adapter is implemented with Android Keystore AES-256-GCM; encrypted payloads are stored in private SharedPreferences. Emulator instrumentation test source compiles successfully in Android CI run `48108300438`; device execution remains a separate manual workflow.
- Windows secure-storage adapter is implemented with current-user DPAPI and ciphertext-only files under LocalApplicationData; compile verification and runtime round-trip test remain distinct.
- Server-side AI provider adapter contract is present; no real provider credentials or inference integration is configured.
- Web client sends no credentials and uses an exact-origin CORS allowlist; internal service-status route is excluded.
- Android and web status clients call only public capability metadata and never include the internal service token.
- Controlled HTTPS integration test passed in Android CI run `48110178712`, with an ephemeral test CA and no Authorization header.
- Android response parser uses Gson, enforces JSON content type, and limits the response body to 64 KiB.
- No physical-device microphone or lock-screen tests have been performed.

## Verification

- Architecture/privacy validator passed in runs `47879380920` and `47881121883`.
- Android MIC OFF UI and shared contract passed Android CI run `47881081477`.
- API endpoint policy tests are part of the Android shared-module JVM test suite; await the latest Android CI result before recording their pass.


## Android backend status request

The Android app sends only a public, read-only GET request to the configured capability-status endpoint. Android JVM tests verify the loopback development request path and confirm no Authorization header is sent. The URL is validated by the shared HTTPS policy; redirects are disabled; connect/read timeouts are bounded; no bearer token, provider credential, or user token is embedded or transmitted. This endpoint does not return user data.
