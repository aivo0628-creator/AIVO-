# Phase 36 — Windows Desktop AI Assistant

## Implemented in this increment

- Added a Windows desktop capability boundary exposing local machine name, OS description, OS/process architecture, and .NET runtime.
- Added an explicit application allowlist for Notepad, Calculator, and Explorer. Unknown executable names and arbitrary command strings are rejected; no shell interpreter is invoked.
- Added WPF controls to display system information, launch only allowlisted applications, and select a file through the Windows file picker. File selection displays metadata only; it does not read, modify, upload, or delete file contents.
- Kept microphone capture OFF. Voice interaction is marked unavailable until separately permissioned on-demand capture is implemented.
- Added Windows tests for the application allowlist, rejection of arbitrary executables, and system snapshot fields.

## Remaining acceptance work

Authenticated mobile-to-PC pairing and task dispatch, local execution-agent lifecycle, approved task execution with per-action consent, live progress streaming, richer secure desktop controls, on-demand voice capture, file operations beyond metadata-only selection, and real Windows-device acceptance remain.

## Security boundaries

- No arbitrary shell or PowerShell execution.
- No background microphone capture.
- No automatic file reads, writes, deletion, or upload.
- Application launch is limited to a fixed allowlist and requires a user click.
- System information remains local to the desktop UI.

Phase 36 is partially implemented, not complete. Full acceptance requires the remaining cross-device and device-level criteria.
