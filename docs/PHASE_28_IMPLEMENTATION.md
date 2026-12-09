# Phase 28 — Image and Camera Intelligence

## Implemented in this checkpoint

- Added CameraX core, camera2, lifecycle, and view dependencies.
- Added an optional camera hardware feature declaration and the CAMERA runtime permission. The permission is requested only after the user taps **Enable camera**.
- Added an Android CameraX preview and explicit **Capture** action. CameraX is unbound when the screen leaves the foreground or the user turns the camera off.
- Added Android document-picker image selection with persistable read permission and local preview.
- Image intake accepts image MIME types only and enforces a 20 MiB limit. Preview decoding is downsampled to a maximum 1280-pixel dimension to reduce memory pressure.
- Captured photos are written only to the app's private cache. A clear action deletes the cached capture and releases selected-image URI access.
- No image bytes are uploaded by the Android UI. The UI truthfully reports that AI image understanding is unavailable until a multimodal AIVO provider is configured.
- Added a protected backend POST /api/v1/images/analyze gateway boundary: injected authentication is required; explicit consent is mandatory; MIME types are restricted to JPEG/PNG/WebP with binary-signature checks; canonical base64 payloads are capped at 5 MiB; prompts, per-user request rates, provider timeouts, and response size are bounded; provider details are not leaked; responses explicitly state stored=false. The route returns 503 when no provider is configured.
- Photo editing is identified as an AIVO Photo Studio responsibility; no external editor is launched.
- Backend/platform CI run 48319903177 passed: all 57 backend tests, Web tests/build, Windows WPF Release build, and Windows DPAPI runtime tests. Android CameraX build/test verification is tracked separately and must pass before this phase's Android code is considered CI-verified.

## Remaining work and blockers

- Connect a real multimodal provider adapter and production OIDC verifier after credentials are configured; the gateway boundary is implemented but no provider is active.
- Connect the Android/Web/Windows clients to the protected route only after an authenticated account, explicit per-image upload confirmation, and a configured provider are available.
- Build native AIVO Photo Studio editing operations; the current card is an image/camera intake foundation, not an editor.
- Add Android device verification for camera permission grant/denial/revocation, CameraX preview/capture, lifecycle shutdown, picker access, and low-memory images.
- Add Web and Windows image workflows and cross-platform Photo Studio integration.

**Status: PARTIALLY COMPLETED.** CameraX capture, explicit image selection, bounded local preview, and privacy controls are implemented. Multimodal AI, image analysis, editing, cross-platform workflows, and physical-device acceptance remain blocked or unverified.
