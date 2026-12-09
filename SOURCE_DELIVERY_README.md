# AIVO Source Delivery Package

This document describes how to build, test and package the current AIVO repository snapshot. The package is generated from the tracked Git commit; it does not include Git history, untracked local files, developer secrets, signing keystores, or compiled release artifacts.

## Repository layout

- app/: Android application (Kotlin/Jetpack Compose).
- shared/: platform-neutral contracts and tests.
- backend/: Node.js backend and AI gateway boundary.
- desktop/ and desktop.Tests/: Windows WPF companion and tests.
- web/: separate AIVO Web Platform development shell.
- website/: public marketing/documentation website (not the authenticated Web Platform).
- specifications/phases/: source phase specifications and normalized phase copies.
- docs/: architecture, security, phase implementation and delivery records.
- .github/workflows/: CI, Android build/release, website and source packaging workflows.

## Build prerequisites

- Android: JDK 17, Android SDK Platform 36 and Build Tools 36.0.0.
- Backend/Web: Node.js 22 or newer.
- Windows desktop: Windows 10/11, .NET 8 SDK and Windows Desktop targeting packs.

## Build and test

### Android

On macOS/Linux:
```bash
./gradlew --no-daemon test :app:assembleDebug :app:assembleRelease :app:bundleRelease
```

On Windows:
```powershell
.\gradlew.bat --no-daemon test :app:assembleDebug :app:assembleRelease :app:bundleRelease
```

Release outputs are unsigned unless all four environment variables are provided: AIVO_KEYSTORE_PATH, STORE_PASSWORD, KEY_ALIAS, and KEY_PASSWORD. Never commit keystores or passwords.

### Backend

```bash
cd backend
npm test
npm run check
```

### Web Platform

```bash
cd web
npm test
npm run build
```

### Windows desktop

Run from a Windows machine:
```powershell
dotnet test desktop.Tests/Aivo.Desktop.Tests.csproj -c Release
dotnet build desktop/Aivo.Desktop.csproj -c Release
```

## Automated verification

GitHub Actions runs Android JVM tests, debug/release APK/AAB builds, API 35 emulator instrumentation, backend/Web tests and Windows WPF/DPAPI checks. Some device-only features still require physical-device acceptance. Read the latest evidence in docs/PHASE_STATUS.md and AIVO_PROGRESS_REPORT.md.

## Known limitations

- Real production OIDC credentials and AI provider credentials are not configured.
- Android app lock, Health Connect, SAF cleaner, video preview, notifications, backup and foreground status require device-level validation.
- Current encrypted backup includes reminders and selected preferences only; it excludes chat history, video media/projects, accounts, health data and pairing secrets.
- Phone-to-PC pairing and live cross-device synchronization are not connected.
- Video timeline editing, rendering and export are not complete.
- Windows MSIX signing and store publishing are not configured.
- The public website is separate from the authenticated Web Platform. GitHub Pages deployment requires repository owner enablement.
- Phase 26 includes a protected source-grounded research API, Brave Search adapter and AI-provider summarizer; production runtime wiring needs server-side OIDC, Brave Search and AI-provider credentials.
- Phase 27 provides shared document metadata/search/citation contracts and an Android SAF-based file picker with encrypted metadata index and local metadata UI. PDF/DOCX/TXT extraction, content search/summarization and Web/Windows UIs remain pending.
- Do not describe unsigned CI artifacts as production releases.

## Source package integrity

The source packaging workflow creates AIVO_SOURCE.zip from a specific commit, writes a SHA-256 checksum, validates the ZIP and uploads the package as a GitHub Actions artifact. The workflow artifact is temporary and has a defined retention period; download and retain the package if you need a permanent copy.
