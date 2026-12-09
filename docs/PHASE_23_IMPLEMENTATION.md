# Phase 23 — Android Build and Release

## Implemented in this checkpoint

- Added versionCode/versionName overrides through Gradle properties or environment variables, with safe defaults.
- Added an optimized release build type using R8 minification, resource shrinking, and explicit Gson model keep rules.
- Added conditional release signing from environment-only keystore path/password/alias variables; no signing credentials are stored in source control.
- Updated Android CI to build debug APK, release APK, and release AAB, and upload all three as separate artifacts.
- When all four signing inputs are configured, CI decodes the keystore into a permission-restricted temporary file and verifies APK/AAB signatures. If they are absent, CI explicitly reports that release artifacts are unsigned.
- No store publishing, public release, or signing key creation is performed automatically.

## Remaining work

- Verify the first R8 release APK/AAB build and signature-verification branch in CI.
- Configure an authorized production keystore and versioning policy before signed release; no release signing secrets are currently confirmed.
- Test install/update behavior, app links, permissions, minification, and backup/restore on physical devices.
- Complete privacy, accessibility, security, and store policy reviews before distribution.
- Generate Play Store screenshots/listing and publish only with explicit owner approval.

**Status: PARTIALLY COMPLETED.** Automated debug/release APK/AAB build and optional signing verification are configured. Signed production artifacts and store publishing remain blocked until authorized signing credentials and approval are provided.