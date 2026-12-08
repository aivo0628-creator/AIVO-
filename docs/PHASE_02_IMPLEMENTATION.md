# Phase 02 — Branding, Logo and Onboarding

## Authoritative acceptance criteria

- Establish consistent AIVO identity and launcher/product branding.
- Provide male/female assistant persona selection and realistic half-body character artwork with natural speaking lip-sync.
- Provide splash, welcome, and onboarding experiences.
- Explain permissions, accounts, AI processing, privacy, and Phone-to-PC pairing.
- Provide adaptive Android icons and Windows/Web icons.
- Provide light and dark themes.
- Keep interfaces responsive across mobile, tablet, and desktop.

## Implemented

- Responsive web onboarding explains permissions, account availability, AI processing/privacy, and authenticated Phone-to-PC pairing requirements.
- Web UI supports English, Urdu (RTL), and Hindi.
- Web persona (Male/Female) and theme (light/dark) preferences persist locally with validation and safe fallback when storage is corrupt or unavailable.
- Web favicon is branded AIVO artwork and is copied into the production static build.
- Android onboarding now supports English, Urdu (RTL), and Hindi; Male/Female persona preference; light/dark theme preference; and local persistence using app-private preferences.
- Android onboarding explains microphone privacy and clearly shows MIC OFF; this implementation does not request microphone permission or capture audio.
- Android onboarding truthfully identifies Phone-to-PC pairing and AI chat/provider services as unavailable in this foundation build.
- Android adaptive launcher icon and branded Android 12+ splash-screen theme are configured.
- Windows desktop foundation retains AIVO product name/tagline and visible microphone OFF state.

## Verification

- Web tests and production static build passed in GitHub Actions platform run 48136350873 / 48136328778 for the earlier web implementation.
- Repository validation passed for the latest changes before this phase record.
- Android CI run 48136986936: SUCCESS; JVM unit tests, debug APK assembly, and instrumentation-test source compilation passed. Emulator execution of the Android Keystore instrumentation test was skipped because this was a push-triggered run.
- Platform CI run 48137065187: SUCCESS; backend tests, web tests and production static build (including favicon copy), configured endpoint verification, Windows WPF Release build, and Windows DPAPI runtime tests passed.
- Repository validation run 48137109127: SUCCESS.

## Remaining

- Produce and integrate the approved realistic male/female half-body character artwork and natural lip-sync implementation.
- Add and verify a Windows application icon and complete cross-platform branding acceptance.
- Complete Android/Windows visual and accessibility checks on real supported devices.

**Status: PARTIALLY COMPLETED.** Do not mark Phase 02 complete until every remaining criterion has working implementation and committed verification evidence.
