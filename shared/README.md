# AIVO Shared Contracts

Platform-neutral Kotlin/JVM domain models and security contracts. This module must not import Android, Windows, browser, or server-only APIs.

## Implemented contracts
- `security/MicrophoneConsent`: every new session starts OFF; activation requires an explicit user-action signal; turning OFF is always available.
- `security/ApiEndpointPolicy`: remote service base URLs require HTTPS; clear-text HTTP is permitted only for explicitly enabled loopback development; embedded credentials, query strings, fragments, and unsupported schemes are rejected.
- `chat/ChatContracts`: message roles, English/Urdu/Hindi locale metadata, Urdu right-to-left direction, attachment descriptors, message validation, and conversation request validation.

## Verification
JVM unit tests cover microphone-consent transitions, API endpoint security policy, locale direction, attachment validation, message validation, and non-empty requests.

## Extension rules
- Keep platform-specific storage, microphone APIs, networking, and UI outside this module.
- Network adapters must call `ApiEndpointPolicy` before configuring service endpoints.
- Do not put secrets or provider credentials in shared models.
- Add tests for every validation rule and compatibility change.
