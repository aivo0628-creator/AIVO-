PHASE 4 --- VOICE ASSISTANT AND ON-DEMAND HEY AIVO CONTROL

-   Implement voice input and speech recognition.
-   Implement text-to-speech.
-   Create the Hey AIVO command activation system with strict
    user-controlled activation (never always-on passive listening by
    default).
-   Ensure the microphone remains completely OFF until the user
    explicitly initiates a command (via tap/push-to-talk or explicit
    user-triggered activation), and never listens silently when the
    device is locked or idle.
-   Support Urdu, Hindi, and English.
-   Add voice commands for AIVO features.
-   Request microphone permissions correctly.
-   Display visible microphone and listening status ("MIC OFF" /
    "LISTENING") on both unlocked UI and lock-screen notification
    controls.
-   Allow users to review recognized commands before sensitive
    operations.
-   Follow Android background microphone and foreground-service
    restrictions.
-   Never bypass operating-system microphone rules.