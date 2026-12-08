# Phase 03 — Account and Conversation Contracts

## Implemented foundation

- Added typed identity-provider definitions for Google, Apple, Email, GitHub, Microsoft, and local offline profiles.
- Added safe account-profile metadata and linked-identity contracts. Provider access/refresh tokens are excluded from profile models and must remain in OS-backed SecureStorage.
- Added explicit authentication outcomes and failure categories for cancellation, offline network, unavailable provider, invalid credentials, rejected tokens, link conflicts, and verification requirements.
- Added conversation summary, active/archive state, message-delivery state, bounded search-query, and conversation-history persistence interface contracts.
- Added unit tests for provider linking rules, offline-profile constraints, authentication result invariants, conversation metadata, bounded search limits, and status states.
- Added an Android conversation-history adapter that encrypts the complete per-account history payload with AES-256-GCM using Android Keystore-backed keys. Titles, message text, attachments, and timestamps remain inside ciphertext; preference keys use a truncated SHA-256 account digest. The adapter rejects mismatched summary/message counts, avoids silent conversation eviction, and caps each account's serialized encrypted payload at 10 MiB.
- Added Android instrumentation coverage for persistence, account isolation, search/export/delete behavior, and absence of plaintext chat content in the preferences payload.
- Added an Android Compose local-chat journal UI wired to the encrypted store: users can compose messages, save a conversation, and restore the latest saved conversation. A random local-offline profile ID is generated and persisted per app installation to avoid putting all local history under a hard-coded shared account. The UI renders only the latest 50 messages at once to bound layout work. It clearly states that AI inference is not connected and does not fabricate assistant replies.
- Added a Windows DPAPI-backed conversation-history store with per-account hashed aliases, encrypted serialized payloads, account isolation, bounded storage, validation, search, export, and deletion; Windows tests cover ciphertext-at-rest, account isolation, and summary consistency.
- Integrated the Windows DPAPI store into the WPF shell with a local-chat journal for composing messages, encrypted saving, and restoring the latest conversation. It clearly discloses that AI inference is not connected.
- Added a browser WebCrypto AES-256-GCM history adapter with non-extractable keys in IndexedDB, separate ciphertext records, hashed account keys, validation, bounded payloads, search/export/delete, and Node tests for encryption-at-rest, account isolation, and tamper detection.
- Integrated the browser encrypted-history adapter into the multilingual web shell with a local-chat panel for composing messages, encrypted save, restoring the latest saved conversation, and confirmed deletion. The UI clearly discloses that AI inference is not connected.

## Security and implementation boundary

Android, Windows, and browser encrypted-history adapters are committed. Android debug build, JVM tests, and instrumentation-test source compilation passed in GitHub Actions run 48140674932; emulator/device instrumentation execution was skipped. Windows desktop build, DPAPI runtime tests, and WPF local-chat shell build passed in run 48141853539. Browser WebCrypto tests and web production build passed in run 48141690870. The latest confirmed-deletion UI changes are being revalidated by CI. Real Android device/emulator instrumentation execution remains required. Browser encryption protects data at rest within the origin profile but does not defend against same-origin script compromise. This is not a completed OAuth integration or a cloud-synced chat-history system. No provider login is claimed as operational. The backend must validate provider tokens and bind provider subjects to accounts.

## Remaining

- Implement official Google Credential Manager, Apple, Email verification/reset, GitHub, and Microsoft authentication flows.
- Implement backend OIDC token validation, account linking/unlinking, sign-out, and deletion.
- Verify the integrated Android chat journal and Keystore-backed persistence on a real device/emulator; add message editing and per-conversation history selection. Confirmed deletion controls are now wired to the Android, Windows, and browser encrypted stores.
- Add conversation selection to the Windows chat UI and add richer message-status controls across platforms. Add authenticated multi-session AI chat and cross-device sync after identity and backend services are implemented.
- Add integration tests for backend identity verification and account isolation.

**Status: PARTIALLY COMPLETED — shared account/chat contracts, Android Keystore, Windows DPAPI and browser WebCrypto encrypted-history stores, and basic local chat UIs with save/load/delete are implemented with CI evidence. Provider authentication, AI inference, authenticated multi-session chat, cross-device sync, richer history controls, and real-device verification remain.**
