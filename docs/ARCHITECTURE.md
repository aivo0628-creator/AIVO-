# AIVO Architecture — Foundation

## Product boundaries
AIVO is a first-party product ecosystem with independently buildable modules:
- Android application
- Windows desktop agent
- Web application
- Backend/API and task orchestration
- Video Studio
- Photo Studio
- Developer Studio
- Agents Room

## Repository implementation
- `app/`: Android Kotlin and Jetpack Compose client foundation.
- `shared/`: platform-neutral Kotlin/JVM contracts, secure-storage ports, chat/locale models, microphone-consent policy, and endpoint validation.
- `backend/`: Node.js HTTP API foundation, protected service-status endpoint, and server-side AI-provider adapter boundary.
- `web/`: multilingual static web shell, HTTPS-only public status client, and reproducible configured build.
- `desktop/`: Windows WPF desktop shell.
- `specifications/phases/`: phase source metadata and implementation traceability.
- `.github/workflows/`: repository, Android, and platform-foundation CI.

## Cross-cutting requirements
- AIVO is independent; do not import or depend on JARVIS V3.
- Microphone defaults to OFF. Listening requires explicit user initiation and a visible state.
- OAuth and API credentials must be stored in platform secure storage; secrets never enter Git.
- Urdu, Hindi, English, and Urdu RTL are first-class localization requirements.
- Remote execution requires authenticated, scoped, auditable tasks and explicit approval for sensitive actions.
- User data deletion and destructive media operations require confirmation.

## Separation of application, platform, storage, and AI services
- Domain/chat/locale and security-policy contracts live in `shared/` without Android or server framework dependencies.
- OS-specific secure-storage implementations must implement the shared secure-storage port; Android now uses Android Keystore-backed AES-GCM encryption and Windows uses current-user DPAPI. No plaintext secret files are permitted.
- Android networking validates endpoints with the shared HTTPS policy before creating an HTTP client.
- Web networking validates HTTPS production origins and uses credential-free, redirect-rejecting requests; backend CORS is exact-origin allowlisted.
- AI-provider adapters run only in the backend and receive provider credentials from server-side secret configuration; browser and Android clients never receive provider credentials.
- The backend reports AI provider capability as not configured until a real provider is configured and exercised.

## Integration principles
- Define versioned API contracts before cross-platform integration.
- Keep platform-specific adapters behind shared interfaces.
- Every feature has a traceability entry linking requirement, implementation, tests, and evidence.
- Use honest states for unsupported, blocked, and unverified capabilities.
- No placeholder or inert UI may be reported as a working feature.

## Verification gate
A phase may be marked COMPLETED only after code review, relevant automated tests, platform build checks, and evidence are recorded. A specification file or successful ZIP extraction alone is not implementation evidence.
