# Phase 28 — Image and Camera Intelligence

## Implemented in this checkpoint

- Added CameraX core, camera2, lifecycle, and view dependencies.
- Added an optional camera hardware feature declaration and the CAMERA runtime permission. The permission is requested only after the user taps **Enable camera**.
- Added an Android CameraX preview and explicit **Capture** action. CameraX is unbound when the screen leaves the foreground or the user turns the camera off.
- Added Android document-picker image selection with persistable read permission and local preview.
- Image intake accepts image MIME types only and enforces a 20 MiB limit. Preview decoding is downsampled to a maximum 1280-pixel dimension to reduce memory pressure.
- Captured photos are written only to the app's private cache. A clear action deletes the cached capture and releases selected-image URI access.
- No image bytes are uploaded or copied to a remote service. The UI truthfully reports that AI image understanding is unavailable until a multimodal AIVO provider is configured.
- Photo editing is identified as an AIVO Photo Studio responsibility; no external editor is launched.

## Remaining work and blockers

- Implement a secure authenticated multimodal AIVO AI gateway and provider integration after production identity and AI-provider credentials are configured.
- Add image understanding, analysis, and description results with strict upload consent, bounded image payloads, retention controls, and clear user-visible upload state.
- Build native AIVO Photo Studio editing operations; the current card is an image/camera intake foundation, not an editor.
- Add Android device verification for camera permission grant/denial/revocation, CameraX preview/capture, lifecycle shutdown, picker access, and low-memory images.
- Add Web and Windows image workflows and cross-platform Photo Studio integration.

**Status: PARTIALLY COMPLETED.** CameraX capture, explicit image selection, bounded local preview, and privacy controls are implemented. Multimodal AI, image analysis, editing, cross-platform workflows, and physical-device acceptance remain blocked or unverified.
