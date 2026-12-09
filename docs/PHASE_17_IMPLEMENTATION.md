# Phase 17 — Settings and Personalization

## Implemented in this checkpoint

- Added a settings dashboard alongside existing persisted language (English/Urdu/Hindi), persona (Male/Female), and light/dark theme controls.
- Added persisted toggles for reminder notifications, messaging notification capture, and lock-screen task status.
- Reminder notifications now honor the saved reminder preference; the notification listener stops retaining messaging notifications when disabled.
- Turning off lock-screen status prevents the foreground status service from starting and stops it if it is already active.
- The settings dashboard clearly reports which account providers, PC pairing, realistic avatar artwork, and lip-sync functions remain unavailable.
- Microphone remains OFF by default; no wake-word/background listening control is exposed.

**CI evidence:** Android debug build, JVM tests, and APK artifact generation passed in GitHub Actions run `48239640561`; artifact `aivo-android-debug` ID `16253337660` (11,411,087 bytes). Emulator/device instrumentation was skipped.

## Remaining work

- Add secure account connection/disconnection UI after real identity providers are configured.
- Add device pairing management after authenticated phone-to-PC pairing exists.
- Add detailed voice settings after on-demand capture is implemented; wake-word listening must remain opt-in and off by default.
- Add avatar appearance controls and lip-sync after real assets and rendering are implemented.
- Review settings protection and export/import, then run accessibility and Urdu RTL tests on devices.

**Status: PARTIALLY COMPLETED.** Language/theme/persona settings and functional notification/lock-screen preferences are implemented. Account management, PC pairing, detailed voice settings, and realistic avatar controls remain blocked or incomplete.