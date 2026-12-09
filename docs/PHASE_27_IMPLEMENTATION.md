# Phase 27 — File Manager and Document Intelligence

## Implemented in this checkpoint

- Added platform-neutral Kotlin contracts for supported PDF, DOCX, TXT, Markdown, CSV and common image formats.
- Added bounded document metadata with account ownership, file size, import/modified timestamps, processing state, and optional SHA-256 content digest.
- Added bounded document search query and document-scoped summary citation contracts with page/excerpt validation.
- Added a metadata-only DocumentLibraryStore boundary. Platform implementations are required to scope every operation by account and protect metadata at rest; private extracted text must use a separate encrypted store.\n- Added an Android Keystore AES-GCM document metadata index with per-account isolation and a 1,000-item/2 MiB bound.\n- Added an Android Storage Access Framework file picker for explicit user-selected PDF/DOCX/TXT/Markdown/CSV/images; it requires persistable read access, caps each file at 100 MiB, and does not copy or upload file bytes.\n- Added encrypted metadata listing/search, explicit open, and remove-from-AIVO actions; rejected/failed imports release persisted URI permissions.\n- Added Android instrumentation tests for ciphertext-at-rest and cross-account isolation.
- Added JVM tests for format detection, metadata size/hash validation, search bounds, and citation ownership.

## Remaining work

- Verify SAF import/open/remove behavior and persistable URI permission handling on physical Android devices; never request broad storage permissions or scan unrelated files.
- Add encrypted Android metadata index and explicit per-document delete/export actions.
- Add bounded PDF/DOCX/TXT text extraction with size/page limits and safe handling of malformed or encrypted files.
- Add document summarization and search through authenticated backend routes with document-specific citations; never store extracted private text in plaintext or claim unsupported formats.
- Add Web/Windows file-manager interfaces and account-scoped encrypted storage.
- Verify import/export and privacy behavior on physical Android and Windows devices.

**Status: PARTIALLY COMPLETED.** Shared document contracts, Android SAF import and encrypted metadata index/UI are implemented and regression tests are added. Android SAF picker, encrypted metadata index and local Android metadata UI are implemented; PDF/DOCX/TXT extraction, content search/summarization, Web/Windows UI and physical-device acceptance remain.
