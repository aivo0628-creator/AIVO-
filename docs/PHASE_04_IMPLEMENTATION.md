# Phase 04 — Voice Assistant and On-Demand Hey AIVO Control

## Implemented in this checkpoint

- Android declares RECORD_AUDIO but does not request it during app startup or onboarding.
- The permission request is initiated only when the user taps the visible microphone control in the local chat panel.
- The microphone control starts in MIC OFF state. After explicit permission grant and another tap, Android SpeechRecognizer is started for the selected locale: Urdu (ur-PK), Hindi (hi-IN), or English (en-US).
- The UI visibly changes to LISTENING while speech capture is active. The user can tap again to stop capture; the UI then reports MIC OFF while speech results are processed.
- Speech recognition is cancelled and the recognizer destroyed when the Android lifecycle enters ON_STOP or the composable is disposed. No background microphone service, wake-word listener, or passive listening loop is installed.
- Recognized text is inserted into the message draft for user review. It is not automatically sent, and no sensitive operation is triggered by recognition.
- Added a device TextToSpeech controller for explicit notification announcements in Urdu, Hindi, or English; speech starts only when the user taps Announce and stops on app ON_STOP/disposal.
- The manifest declares the system speech-recognition service visibility query. It does not declare a microphone foreground service.

## Important boundaries

- This is explicit, on-demand speech-to-text input through the device's Android speech-recognition service. It is not an AIVO-hosted speech model, and availability/offline behavior depends on the device's configured recognition provider.
- No always-on “Hey AIVO” wake-word detection is implemented.
- General AI assistant-response TTS, voice selection/persistence, and continuous conversation playback are not implemented; the current TTS is limited to explicit notification announcement taps.
- No lock-screen notification control showing MIC OFF/LISTENING is implemented yet. The activity stops capture on ON_STOP; lock-screen notification UX remains outstanding.
- Android debug build, JVM tests, and instrumentation-test source compilation passed in GitHub Actions run 48144231529; the integrated multilingual notification TTS path also passed in run 48146798770. Emulator/device instrumentation execution was skipped. The app has not been verified on a physical Android device with microphone permission and Urdu/Hindi/English recognition; CI compilation is not proof of microphone runtime behavior.

## Remaining work

- Add a lock-screen-visible privacy/status notification with explicit user controls and no background capture.
- Implement opt-in wake-word activation only after a separate user setting and explicit OS-compliant design; default must remain OFF.
- Expand TTS from notification announcements to reviewed AIVO assistant responses, with voice selection and playback controls.
- Connect recognized commands to authenticated AIVO actions only after backend identity and authorization are implemented.
- Add device/emulator tests for permission denial/grant, stop-on-background/lock, speech errors, and all three locales.

**Status: PARTIALLY COMPLETED.** Explicit tap-to-speak and lifecycle shutdown are implemented; lock-screen status, wake word, full assistant-response TTS, AIVO command execution, and real-device verification remain.
