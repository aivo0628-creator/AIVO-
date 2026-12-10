# Phase 38 — Accessibility and User Experience

## Implemented in this increment

- Added a keyboard-visible skip link to the main content and a focus target on the main landmark.
- Added clear focus-visible outlines for buttons, links, and select controls.
- Added a persisted browser text-size preference with three bounded options: 100%, 115%, and 130%.
- Localized the text-size label and choices for English, Urdu, and Hindi.
- Kept the existing reduced-motion preference respected; the decorative hover motion is only enabled when the operating system does not request reduced motion.
- Added web regression tests for keyboard navigation, focus treatment, and scalable text.

## Existing platform behavior

- Android Compose uses system font scaling and semantic Material controls; this increment does not override device accessibility settings.
- Windows WPF retains native keyboard focus/navigation behavior.

## Remaining acceptance work

- Complete text scaling controls and screen-reader labels across Android and Windows studios.
- Audit all Studio loading, error, empty, and progress states for consistent accessible announcements and recovery actions.
- Verify keyboard-only, TalkBack, NVDA/Windows Narrator, browser zoom, high-contrast, and reduced-motion behavior on real devices.
- Complete cross-platform visual and interaction acceptance.

Phase 38 remains partially completed until all platform and device acceptance criteria pass.
