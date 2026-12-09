# Phase 20 — Performance and Stability

## Implemented in this checkpoint

- Moved encrypted reminder-store reads/writes off the Android main thread; reminder loading, edits, and creation now use IO dispatchers while AlarmManager operations remain explicit.
- Moved video project-store reads/writes and media metadata extraction off the main thread.
- Moved encrypted security audit-log reads to IO and made audit-event recording asynchronous.
- Existing encrypted conversation history, Health Connect reads, weather requests, backup KDF/file I/O, and storage scanning already use background dispatchers.
- Added bounded work limits: notification history 30 entries, reminders 500, video projects 100, cleaner scans 1,000 files/six levels with bounded duplicate hashing, audit log 500 events, sync payload 64,000 characters, backup payload 50 MB.
- Added lifecycle cleanup for speech recognition and video preview; the background task service is user-started and non-sticky.
- Network operations have explicit timeouts/response bounds and truthful offline/provider-unavailable states.

**CI evidence:** Android debug build, JVM tests, and APK artifact generation passed in GitHub Actions run `48240826620`; artifact `aivo-android-debug` ID `16254249306` (12,384,098 bytes). Emulator/device profiling was skipped.

## Remaining work

- Run CI after the latest IO-thread changes and add regression coverage for cancellation, concurrent saves, and process recreation.
- Profile cold start, frame rendering, memory, battery, and large-media preview on low/mid/high-end physical Android devices.
- Add crash/resource diagnostics with privacy-preserving, opt-in reporting; no crash telemetry provider is configured.
- Profile Windows WPF and Web startup/render/network performance.
- Run accessibility and lifecycle tests across Android versions, screen rotation, process death, and low-storage conditions.

**Status: PARTIALLY COMPLETED.** Main-thread disk/media operations were moved to IO, bounded resource limits and lifecycle cleanup are in place. Full device profiling, crash diagnostics, and Windows/Web performance verification remain.