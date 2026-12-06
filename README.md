# AIVO — One AI. Every Task.

AIVO is an independent, cross-platform personal AI operating system.

## Project scope
This repository tracks the authoritative 62-phase AIVO specification and its implementation across Android, Windows/Desktop, Web, backend, Video Studio, Photo Studio, Developer Studio, and Agents Room.

## Non-negotiable engineering rules
- Preserve existing work; inspect before changing.
- Do not use or depend on JARVIS V3.
- Microphone is OFF by default and may listen only after explicit user action.
- Never mark a feature complete without implementation and reproducible verification.
- Keep secrets and signing credentials out of source control.
- Report blocked and unverified work honestly.
- Fix errors at their cause; do not hide failures or disable tests.

## Source package
The original source bundle is named `AIVO_Phases_1_to_62_All_Zips.zip`. Its outer ZIP and all 62 nested phase ZIPs were integrity-checked locally. The archive's SHA-256 is recorded in `docs/PHASE_ARCHIVE_MANIFEST.json`.

## Project status
See [AIVO_PROGRESS_REPORT.md](AIVO_PROGRESS_REPORT.md) and [docs/PHASE_ARCHIVE_MANIFEST.json](docs/PHASE_ARCHIVE_MANIFEST.json).

## Development
Implementation proceeds in phase order. Each phase must be traced to source, tests, and evidence before being marked complete.
