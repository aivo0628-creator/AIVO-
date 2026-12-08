# AIVO Desktop Platform

## Implemented foundation
- Independent Windows WPF project targeting .NET 8.
- AIVO-branded desktop shell with visible microphone OFF state.
- Windows CI compiles the project in Release configuration.
- `DpapiSecretStore` protects secret bytes using Windows current-user DPAPI and stores only ciphertext under the user's LocalApplicationData AIVO directory.
- `DpapiConversationHistoryStore` stores per-account conversation summaries and messages as DPAPI-protected payloads, with account-derived aliases, account isolation, bounded payloads, validation, search, export, and deletion.
- The WPF shell now includes a local chat journal UI connected to the DPAPI store for composing, saving, restoring the latest conversation, and confirming deletion of a saved conversation; it explicitly states that AI inference is not connected.
- Windows tests cover encrypted-at-rest persistence, account isolation, search/export/delete, and rejection of inconsistent summary/message counts.
- Message roles and locale tags follow the shared AIVO contracts.
- Secret aliases are validated and temporary ciphertext files are atomically moved into place; temporary buffers are cleared.

## Verification
The project build and DPAPI runtime tests are checked by the `AIVO Platform Foundation` GitHub Actions workflow. Windows desktop build and DPAPI tests, including encrypted conversation-history persistence and account isolation, passed in CI run 48141853539, including the WPF shell build and DPAPI runtime tests. Actual user-device acceptance, conversation selection controls and integration with authenticated AI services remain outstanding. A successful build does not mean the complete desktop agent, OS integrations, or background lifecycle is implemented.

## Next integration rules
- Use Windows Credential Manager/DPAPI for secrets.
- Keep microphone OFF until explicit user action.
- Add conversation selection controls and verify the WPF chat journal on a real Windows user session.
- Implement and test OS integrations behind explicit permission and consent boundaries.
