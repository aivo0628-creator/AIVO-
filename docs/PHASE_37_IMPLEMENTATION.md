# Phase 37 — Developer API and Plugin Framework

## Implemented in this increment

- Added provider-neutral plugin descriptor and account-scoped installation contracts.
- Plugin endpoints must use HTTPS and cannot embed credentials, query strings, or fragments.
- Integrations are disabled by default. Enabling requires explicit, unexpired user consent bound to the account, plugin, and exact granted scopes.
- OAuth/API-key credentials are represented only by a validated secure-storage alias; token/key bytes are excluded from plugin metadata contracts.
- Added action risk classification. Read-only actions require enabled integration and granted scopes; external side effects additionally require per-action user confirmation.
- Added account-scoped registry interface and JVM tests for endpoint validation, consent expiry/account isolation, secure credential references, default-disabled state, action confirmation, and path traversal rejection.

## Remaining acceptance work

Platform-specific Android Keystore, Windows Credential Manager/DPAPI, and Web Crypto vault adapters for plugin credentials; persistent encrypted registry implementations; OAuth 2.0 Authorization Code with PKCE and API-key setup flows; signed/verified plugin catalog; integration management UI; provider adapters and end-to-end service tests remain.

AIVO Video Studio, Photo Studio, and Developer Studio remain first-party capabilities and must not depend on external editor plugins.

**Status: PARTIALLY COMPLETED.** Contracts and security policy are implemented; no external plugin is activated by this change.
