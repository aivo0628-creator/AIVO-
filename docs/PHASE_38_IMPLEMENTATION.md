# Phase 38 — Accessibility and User Experience

## Implemented in this increment

- Added a keyboard-visible skip link to the main content and a focus target on the main landmark.
- Added clear focus-visible outlines for buttons, links, and select controls.
- Added a persisted browser text-size preference with three bounded options: 100%, 115%, and 130%.
- Localized the text-size label and choices for English, Urdu, and Hindi.
- Kept the existing reduced-motion preference respected; the decorative hover motion is only enabled when the operating system does not request reduced motion.
- Added web regression tests for keyboard navigation, focus treatment, and scalable text.
- Added Android in-app text scaling at 100%, 115%, and 130%, localized in English, Urdu, and Hindi. The scale multiplies Android system font scale instead of overriding the user device accessibility setting; invalid persisted values fall back to 100%.
- Added JVM tests for accepted scale values and fallback behavior.

## Existing platform behavior

- Android Compose uses semantic Material controls and now layers the optional AIVO text scale on top of the system font scale.
- Windows WPF retains native keyboard focus/navigation behavior.

## Remaining acceptance work

- Complete Windows in-app text scaling and screen-reader labels across all studios.
- Audit all Studio loading, error, empty, and progress states for consistent accessible announcements and recovery actions.
- Verify keyboard-only, TalkBack, NVDA/Windows Narrator, browser zoom, high-contrast, and reduced-motion behavior on real devices.
- Complete cross-platform visual and interaction acceptance.

Phase 38 remains partially completed until all platform and device acceptance criteria pass.
