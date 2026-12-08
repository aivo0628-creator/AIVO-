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

## Security and implementation boundary

The Android adapter is committed and CI-checked, but device/emulator execution is still required before claiming runtime verification. This is not a completed OAuth integration or a complete cross-platform chat-history database. No provider login is claimed as operational. The backend must validate provider tokens and bind provider subjects to accounts; Windows and web persistence adapters remain outstanding.

## Remaining

- Implement official Google Credential Manager, Apple, Email verification/reset, GitHub, and Microsoft authentication flows.
- Implement backend OIDC token validation, account linking/unlinking, sign-out, and deletion.
- Verify the integrated Android chat journal and Keystore-backed persistence on a real device/emulator; add message editing, per-conversation history selection, and deletion controls.
- Integrate the Windows DPAPI store into a complete desktop chat UI; implement web encrypted conversation storage and multi-session chat UI, message status, search, deletion, and export.
- Add integration tests for backend identity verification and account isolation.

**Status: PARTIALLY COMPLETED — contracts, Android Keystore-backed encrypted persistence adapter, Android local-chat UI integration, and Windows DPAPI encrypted-history adapter with tests; provider flows, web/Windows chat UI integration, provider flows, and device runtime verification remain.**
