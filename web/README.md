# AIVO Web Platform

## Implemented foundation
- Responsive static web shell with AIVO identity.
- English, Urdu (RTL), and Hindi language switching.
- Microphone is visibly OFF; the shell does not request browser audio permission or call audio capture APIs.
- Dependency-free build script creates `dist/`.
- Tests cover language metadata and the no-audio-permission baseline.

## Run locally
```sh
npm test
npm run build
```

No deployed web platform or connected assistant service is claimed yet. Keep browser UI separate from backend services and never expose provider secrets in client code.


## Backend status integration

The web shell reads the build-time `AIVO_API_BASE_URL` value and performs a read-only GET to `/api/v1/status`. Production builds reject non-HTTPS endpoint values. The browser client sends no credentials, disables redirects, uses no-store caching, and validates the returned AIVO capability payload.

Configure the build environment with `AIVO_API_BASE_URL=https://your-api.example` and configure the backend `AIVO_WEB_ORIGINS` with the exact deployed web origin. No wildcard CORS and no browser-side provider or service token are used. If the URL is not configured, the UI displays that state honestly.
