# AIVO Backend

## Implemented foundation
- Node.js 22+ HTTP server using only built-in modules.
- `GET /health` and `GET /api/health` health endpoints.
- `GET /api/v1/status` reports current capability configuration without pretending that assistant or authentication services are connected.
- `GET /api/v1/secure/status` is a protected service endpoint requiring a configured bearer token.
- Bearer-token comparison uses constant-time comparison after length validation.
- Missing service-token configuration returns 503; missing or invalid credentials return 401.
- Unsupported methods return 405; unknown routes return 404.
- Node test-runner coverage for health, status, protected-route authorization, method handling, and missing routes.

## Run locally
```sh
npm test
npm start
```

Set `AIVO_SERVICE_TOKEN` to a high-entropy secret of at least 32 characters before using protected service endpoints. Store it in a server-side secret manager or protected environment variable; never commit it. The server binds to `127.0.0.1` by default. Configure `HOST` and `PORT` through the environment when needed.

## Security boundary
The service bearer token is an internal service-to-service foundation, not user sign-in, OAuth, or account authentication. Expose remote endpoints only behind TLS. The shared client-side `ApiEndpointPolicy` rejects non-HTTPS remote endpoints and allows clear-text HTTP only for explicitly enabled loopback development.

The canonical `AIVO_PROXY_URL` contract is reserved for future proxy integration and is not yet wired to an AI provider.

## Next integration rules
- Add user identity, OAuth/OIDC, authorization scopes, and account lifecycle before exposing user data.
- Validate request schemas and enforce rate limits.
- Keep provider credentials server-side.
- Never report AI, auth, storage, or orchestration features as available until real providers and tests exist.


## Web browser access

Set `AIVO_WEB_ORIGINS` to a comma-separated allowlist of exact HTTPS origins, with no wildcard. The server adds CORS headers only for those origins and only on public health/capability-status routes. The internal `/api/v1/secure/status` route is excluded from CORS. Credentialed cross-origin requests are not enabled.

The public status endpoint can be read by Android and the web shell. Do not put `AIVO_SERVICE_TOKEN` in browser or mobile builds.
