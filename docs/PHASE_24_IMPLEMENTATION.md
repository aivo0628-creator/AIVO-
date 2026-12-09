# Phase 24 — AIVO Website and Web Foundation

## Implemented in this checkpoint

- Created a separate static public website under `website/`; it does not reuse or masquerade as the authenticated AIVO Web Platform under `web/`.
- Added Home, Features, Privacy, Downloads, and 404 pages with responsive dark navy/cyan styling and accessible navigation.
- Website feature descriptions are aligned to verified Android development functionality and clearly identify incomplete AI, identity, Windows, PC pairing, video editing/export, and Web Platform capabilities.
- Privacy page documents microphone-off default, Health Connect read-only steps access, in-memory notification capture, encrypted local storage, selected-folder cleaner behavior, and the limited backup scope.
- Downloads page links to the official GitHub Actions and Releases pages; it clearly states that no signed production release is available and warns against installing unsigned CI artifacts.
- Added a Node-based local link/content validator and a GitHub Pages workflow that validates and deploys the `website/` directory separately.
- The deployment workflow attempts to enable GitHub Pages through the Pages configuration action; live deployment still depends on repository permissions and successful workflow execution.

## Remaining work

- Verify the website validator and first GitHub Pages deployment workflow; record the live URL only after GitHub reports a successful deployment.
- Add a custom domain only after the owner supplies/configures one; none is assumed.
- Keep website claims synchronized with `docs/PHASE_STATUS.md` as features change.
- Continue the authenticated AIVO Web Platform separately in Phase 61; the marketing site is not a substitute for that product.

**Status: PARTIALLY COMPLETED.** Public static site, honest feature/privacy/download pages, validation, and Pages deployment workflow are committed. First deployment/live URL verification remains.