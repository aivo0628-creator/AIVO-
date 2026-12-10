# Phase 33 — Navigation and Location Services

## Implemented

- Shared `AivoCoordinates` rejects non-finite and out-of-range latitude/longitude values.
- Shared location grants distinguish manual coordinates from foreground device location. Device access is denied while the app is backgrounded or the grant is disabled.
- Shared route requests validate IDs, locale tags, and distinct endpoints.
- Android navigation card offers a session-only location toggle, manual origin/destination coordinates, and an explicit user action to read the last-known foreground location after runtime permission.
- Turning location off clears the in-memory origin coordinates. The card does not persist or upload coordinates.
- Directions are handed to an installed map application through an Android navigation intent; AIVO does not claim to provide its own routing engine.

## Verification

- Shared navigation contract tests cover coordinate bounds, foreground-only device access, manual-location permission separation, and route request validation.
- The Android CI workflow now uses an API 35 Google APIs emulator image, aligned with the app's target SDK, instead of API 30. The previous API 30 run built and packaged APK/AAB successfully but instrumentation failed because Gradle reported the emulator as `Unknown API Level`.

## Remaining acceptance work

- Confirm the API 35 emulator instrumentation job succeeds.
- Verify runtime permission, location-off behavior, and map-app handoff on physical Android devices.
- Add a first-party map/routing provider only after its API, terms, credentials, and privacy review are configured.
- Add equivalent navigation UI and acceptance tests for web and Windows.
- Add actual route rendering/turn-by-turn features; current handoff delegates directions to an installed map app.
