# Phase 18 — Privacy and Security

## Implemented in this checkpoint

- Added an optional app lock that hides the AIVO workspace whenever the app leaves the foreground.
- Unlock uses AndroidX BiometricPrompt for strong biometrics or Android's system device-credential confirmation for PIN/pattern/password. AIVO never collects or stores the device PIN.
- App-lock activation is blocked unless the device has an enrolled strong biometric or secure screen credential, preventing accidental lockout.
- Sensitive chat history, reminder records, video project metadata, and the security audit log use the existing Android Keystore AES-GCM encrypted storage boundary.
- Added a bounded encrypted audit log that stores only predefined security event types and timestamps, not message content, credentials, or arbitrary event text.
- Added audit-log viewing for recent events and instrumented tests for encrypted persistence/plaintext absence.
- The cross-platform sync policy rejects wrong account/device scope, expired events, unsupported versions, and replay/out-of-order sequence numbers.
- The AI gateway requires an injected authentication verifier and keeps provider credentials server-side; production identity/provider configuration is still absent.

**CI evidence:** Android debug build, JVM tests, and APK artifact generation passed in GitHub Actions run `48240826620`; artifact `aivo-android-debug` ID `16254249306` (12,384,098 bytes). Emulator/device biometric instrumentation was skipped.

## Remaining work

- Run Android biometric/PIN and audit-log tests on supported physical devices; verify app lock across process death, task switching, screen lock, and credential revocation.
- Implement full permission management/revocation and account/device disconnect flows.
- Implement secure identity-provider session validation and token rotation once production OIDC configuration is supplied.
- Implement cryptographic sync-envelope signature verification and durable replay protection; current shared protocol policy validates scope/sequence but does not itself verify HMAC signatures.
- Implement account data export/deletion, audit retention controls, and security incident diagnostics.
- Review Android Keystore recovery/backup behavior and complete a formal security review before production release.

**Status: PARTIALLY COMPLETED.** Optional biometric/device-PIN app lock, Android Keystore encrypted stores, bounded encrypted audit log, and replay-scope policy are implemented. Physical-device verification, full account/permission lifecycle, cryptographic sync signing, and data export/deletion remain.