# AIVO — One AI. Every Task.

AIVO is an independent, cross-platform personal AI operating system.

## Project scope
This repository tracks the authoritative 62-phase AIVO specification and implementation across Android, Windows/Desktop, Web, backend, Video Studio, Photo Studio, Developer Studio, and Agents Room.

## Non-negotiable engineering rules
- Preserve existing work; inspect before changing.
- Do not use or depend on JARVIS V3.
- Microphone is OFF by default and may listen only after explicit user action.
- Never mark a feature complete without implementation and reproducible verification.
- Keep secrets and signing credentials out of source control.
- Report blocked and unverified work honestly.
- Fix errors at their cause; do not hide failures or disable tests.

## Source package
The original source bundle is named `AIVO_Phases_1_to_62_All_Zips.zip`. Its outer ZIP and all 62 nested phase ZIPs were integrity-checked locally. The archive SHA-256 is recorded in [docs/PHASE_ARCHIVE_MANIFEST.md](docs/PHASE_ARCHIVE_MANIFEST.md). The binary ZIP bundle is not yet committed to this repository; the manifest is not a substitute for the source files.

## Current implementation
- Android: Kotlin/Jetpack Compose foundation; shared contracts integrated.
- Shared: platform-neutral microphone-consent, chat/locale, and HTTPS endpoint-policy contracts with JVM tests.
- Backend: protected service-status endpoint with bearer-token authentication.
- Backend: dependency-free Node.js health and capability-status API foundation.
- Web: static multilingual shell (English, Urdu RTL, Hindi) and build validation.
- Windows: WPF desktop shell with microphone visibly OFF.
- CI: Android/JVM tests, backend/web tests and build, and Windows desktop compilation.

These are foundations, not a claim that all product features are implemented.

## Project status
See [AIVO_PROGRESS_REPORT.md](AIVO_PROGRESS_REPORT.md), [docs/PHASE_STATUS.md](docs/PHASE_STATUS.md), and [docs/PHASE_ARCHIVE_MANIFEST.md](docs/PHASE_ARCHIVE_MANIFEST.md).

## Development
Implementation proceeds in phase order. Each phase must be traced to source, tests, and evidence before being marked complete.
