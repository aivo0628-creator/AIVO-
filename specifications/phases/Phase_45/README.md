PHASE 45 --- PHONE-TO-PC REMOTE AIVO, LIVE LOCK-SCREEN STREAMING &
REMOTE APP DEVELOPMENT

-   Pair Android and Windows devices using secure QR-based pairing and
    mutual cryptographic verification.
-   Use encrypted communication (TLS 1.3 + signed command payloads).
-   Create a remote control and live task monitor dashboard on mobile,
    paired with real-time Android lock-screen progress notifications.
-   Mobile-Triggered PC App Development & Live Updates:
    -   When the user commands AIVO from mobile (e.g., "PC par ye app
        develop karo"), the mobile app dispatches the signed task to the
        paired Windows PC AIVO instance.
    -   The Windows PC starts building/coding the application in its
        isolated workspace and streams live step-by-step progress,
        percentages, logs, and completion alerts directly to the mobile
        UI and Android lock screen.
-   Support approved remote commands and permitted application
    launching.
-   Support reconnect and clean disconnect.
-   Allow pairing revocation from either device.
-   Maintain tamper-resistant action logs.
-   Require approval for sensitive commands.
-   Restrict execution to approved workspaces.
-   Never provide unrestricted remote shell access by default.