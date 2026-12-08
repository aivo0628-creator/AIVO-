# AIVO Web Platform

## Implemented foundation
- Responsive static web shell with AIVO identity.
- English, Urdu (RTL), and Hindi language switching.
- Microphone is visibly OFF; the shell does not request browser audio permission or call audio capture APIs.
- Dependency-free build script creates `dist/`.
- Tests cover language metadata and the no-audio-permission baseline.

## Run locally
```sh
npm test
npm run build
```

No deployed web platform or connected assistant service is claimed yet. Keep browser UI separate from backend services and never expose provider secrets in client code.


## Backend status integration

The web shell reads the build-time `AIVO_API_BASE_URL` value and performs a read-only GET to `/api/v1/status`. Production builds reject non-HTTPS endpoint values. The browser client sends no credentials, disables redirects, uses no-store caching, and validates the returned AIVO capability payload.

Configure the build environment with `AIVO_API_BASE_URL=https://your-api.example` and configure the backend `AIVO_WEB_ORIGINS` with the exact deployed web origin. No wildcard CORS and no browser-side provider or service token are used. If the URL is not configured, the UI displays that state honestly.


## Encrypted browser conversation history foundation

- `WebEncryptedConversationHistoryStore` encrypts account-scoped conversation payloads with AES-256-GCM using non-extractable WebCrypto keys.
- `IndexedDbHistoryVault` stores CryptoKey objects and IV/ciphertext records in separate IndexedDB object stores; account identifiers are represented by SHA-256-derived keys.
- The adapter validates message metadata, account isolation, duplicate IDs, payload bounds, search, export, and deletion.
- Node tests exercise encryption-at-rest, account isolation, authentication-tag tampering, and validation.

The browser test suite and production build passed in CI run 48141123733. This is an origin/browser-profile local storage foundation, not cloud sync or a defense against same-origin script compromise (for example, XSS). The web shell now includes a multilingual local-chat panel for composing messages, saving encrypted history, restoring the latest conversation, and confirming deletion of a saved conversation; it does not fabricate AI replies. Authenticated multi-session AI chat, cross-device sync, and user authentication remain outstanding.
