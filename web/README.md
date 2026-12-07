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
