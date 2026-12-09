# Phase 27 — File Manager and Document Intelligence

## Implemented in this checkpoint

- Added platform-neutral Kotlin contracts for supported PDF, DOCX, TXT, Markdown, CSV and common image formats.
- Added bounded document metadata with account ownership, file size, import/modified timestamps, processing state, and optional SHA-256 content digest.
- Added bounded document search query and document-scoped summary citation contracts with page/excerpt validation.
- Added a metadata-only DocumentLibraryStore boundary. Platform implementations are required to scope every operation by account and protect metadata at rest; private extracted text must use a separate encrypted store.
- Added JVM tests for format detection, metadata size/hash validation, search bounds, and citation ownership.

## Remaining work

- Implement Android Storage Access Framework import using user-selected content URIs; never request broad storage permissions or scan unrelated files.
- Add encrypted Android metadata index and explicit per-document delete/export actions.
- Add bounded PDF/DOCX/TXT text extraction with size/page limits and safe handling of malformed or encrypted files.
- Add document summarization and search through authenticated backend routes with document-specific citations; never store extracted private text in plaintext or claim unsupported formats.
- Add Web/Windows file-manager interfaces and account-scoped encrypted storage.
- Verify import/export and privacy behavior on physical Android and Windows devices.

**Status: PARTIALLY COMPLETED.** Shared document contracts and regression tests are implemented. No file picker, extraction, encrypted metadata index, or client UI is claimed complete yet.
