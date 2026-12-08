# Phase 03 — Account and Conversation Contracts

## Implemented foundation

- Added typed identity-provider definitions for Google, Apple, Email, GitHub, Microsoft, and local offline profiles.
- Added safe account-profile metadata and linked-identity contracts. Provider access/refresh tokens are explicitly excluded from profile models and must remain in OS-backed SecureStorage.
- Added explicit authentication outcomes and failure categories for cancellation, offline network, unavailable provider, invalid credentials, rejected tokens, link conflicts, and verification requirements.
- Added conversation summary, active/archive state, message-delivery state, bounded search-query, and conversation-history persistence interface contracts.
- Added unit tests for provider linking rules, offline-profile constraints, authentication result invariants, conversation metadata, bounded search limits, and status states.

## Security and implementation boundary

These are platform-neutral contracts and tests, not working OAuth integrations or a completed chat-history database. No provider login is claimed as operational. The backend must validate provider tokens and bind provider subjects to accounts; platform adapters must persist tokens only in Android Keystore / Windows Credential Manager or equivalent. Conversation-history adapters must encrypt private content at rest and enforce account ownership.

## Remaining

- Implement official Google Credential Manager, Apple, Email verification/reset, GitHub, and Microsoft authentication flows.
- Implement backend OIDC token validation, account linking/unlinking, sign-out, and deletion.
- Implement durable encrypted conversation storage, multi-session chat UI, message status, search, deletion, and export.
- Add integration tests for backend identity verification and account isolation.

**Status: PARTIALLY COMPLETED — contracts and unit tests only.**
