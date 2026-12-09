# Phase 14 — Cleaner and Storage Optimizer

## Implemented in this checkpoint

- Added an Android storage analyzer that only scans a folder the user explicitly selects through the Storage Access Framework.
- Uses persisted read/write permission for the selected tree; it does not request broad storage permissions or scan unrelated folders.
- Reports selected-folder size, file count, device storage totals/free space, large files (100 MB+), and confirmed duplicate content using SHA-256 for same-size candidates.
- Bounds scans to 1,000 files and six directory levels; duplicate hashing is capped at 128 MB per file and 512 MB total to protect performance.
- Displays candidate reasons and lets the user select individual files.
- Deletion is never automatic: a separate confirmation dialog lists the number of selected files; only those selected files are attempted, and the original unselected files remain untouched.
- The app does not upload file names, contents, or scan results.

**CI evidence:** Android debug build, JVM tests, and APK artifact generation passed in GitHub Actions run `48239073395`; emulator/device instrumentation was skipped.

## Remaining work

- Run Android CI and verify SAF providers, permission grant/revoke, duplicate detection, read-only folders, and delete behavior on real devices.
- Add cancellation/progress for long scans, per-file deletion result details, and clearer handling of providers that do not support delete.
- Improve duplicate detection for large files and add a user-controlled scan budget.
- Add a reviewable cleanup history and localized Urdu/Hindi/English UI.

**Status: PARTIALLY COMPLETED.** Scoped folder analysis, bounded large-file/duplicate detection, storage reporting, and user-confirmed per-file deletion are implemented. Provider/device verification and additional UX remain.