# Phase 05 — Android Phone Controls

## Implemented in this checkpoint

- Added a home-screen device card showing manufacturer/model, Android release/API level, battery percentage, and available/total internal storage.
- Added explicit shortcuts to Android's Wi-Fi, Bluetooth, and Display/Brightness settings screens. AIVO does not silently change protected radio or display settings; the user completes changes in Android's own UI.
- Added a short list of launchable apps discovered through the Android launcher intent query. Each app opens only after the user taps its button.
- Added the required launcher-intent package visibility query rather than requesting the broad QUERY_ALL_PACKAGES permission.
- No dangerous permission or special device-admin privilege is requested for these read-only information and settings-shortcut workflows. Android debug build, JVM tests, and instrumentation-test source compilation passed in GitHub Actions run 48144765495; emulator/device runtime execution was skipped.

## Remaining work

- Verify on physical Android devices across manufacturers and Android versions.
- Add user-confirmed workflows for any future sensitive operations; do not attempt restricted Wi-Fi/Bluetooth toggles or hidden settings writes.
- Add robust empty-state and unavailable-setting handling and automated UI tests.
- Expand app search/selection beyond the initial bounded list without requesting broad package visibility.
- Add supported brightness workflows only through documented Android APIs and user-granted access.

**Status: PARTIALLY COMPLETED.** Read-only device information, safe system-settings shortcuts, and explicit app launch are implemented; device verification and additional permitted workflows remain.
