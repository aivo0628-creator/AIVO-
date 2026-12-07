# AIVO Backend

## Implemented foundation
- Node.js 22+ HTTP server using only built-in modules.
- `GET /health` and `GET /api/health` health endpoints.
- `GET /api/v1/status` reports current capability configuration without pretending that assistant or authentication services are connected.
- Unsupported methods return 405; unknown routes return 404.
- Node test-runner coverage for health, status, method handling, and missing routes.

## Run locally
```sh
npm test
npm start
```

The server binds to `127.0.0.1` by default. Configure `HOST` and `PORT` through the environment when needed. No provider secrets or external AI credentials are required by this foundation.

## Next integration rules
- Add authentication and authorization before exposing user data or remote actions.
- Validate request schemas and enforce rate limits.
- Keep provider credentials server-side.
- Use the canonical `AIVO_PROXY_URL` contract when proxy integration is implemented.
- Do not report AI, auth, storage, or orchestration features as available until real providers and tests exist.
