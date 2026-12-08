# AIVO API Contracts — Version 1 Foundation

## Public health and capability status

- `GET /health` and `GET /api/health`: public process-health response only.
- `GET /api/v1/status`: public, non-sensitive capability metadata. It must report unconfigured services honestly.

## Protected service endpoint

- `GET /api/v1/secure/status`: requires `Authorization: Bearer <service-token>`.
- Server token source: `AIVO_SERVICE_TOKEN`.
- The backend refuses to activate the protected route if the configured token is absent or shorter than 32 characters.
- Backend tests cover valid credentials, missing credentials, invalid credentials, weak configuration, and unsupported authorization schemes.
- Tokens must be high entropy and at least 32 characters.
- Comparison uses constant-time byte comparison after checking equal lengths.
- Missing server token configuration returns 503.
- Missing or invalid bearer credentials return 401.
- The response never echoes the bearer token.
- This is an internal service-to-service foundation, not user sign-in or OAuth.

## Transport policy

- Remote API endpoints must use HTTPS.
- HTTP is permitted only for loopback development when the caller explicitly opts in.
- Shared Kotlin clients must validate endpoints with `ApiEndpointPolicy` before creating a network client.
- Production deployments must terminate TLS and must not expose the service-token endpoint over clear-text remote HTTP.

## Not implemented yet

- User accounts, OAuth/OIDC, session issuance, refresh tokens, roles, and per-user scopes.
- Chat completion, provider routing, persistent conversation storage, and AI model integration.
- Rate limiting, request schema validation for user data, database, and audit event persistence.
- Canonical `AIVO_PROXY_URL` provider routing.

Do not describe these future capabilities as active until implemented and verified.


## Android public status client

- Android reads the optional base URL from Gradle property `AIVO_API_BASE_URL` or the build environment variable of the same name.
- The app validates the base URL through the shared `ApiEndpointPolicy` before opening a connection.
- Remote endpoints require HTTPS; loopback HTTP is allowed only in debug builds.
- The app makes a read-only GET to `/api/v1/status`, uses 5-second connect/read timeouts, disables redirects, and does not send service or user credentials.
- If no endpoint is configured, the UI explicitly reports that the backend is not configured.
- Android unit tests cover missing configuration and rejection of insecure URL forms.

This is a public capability-status integration, not authenticated user-data access or a production AI-provider connection.


## Web browser CORS

- Configure exact allowed origins with `AIVO_WEB_ORIGINS` as a comma-separated server environment value.
- CORS is emitted only for configured origins on public health and capability-status routes.
- The internal service-status route is never exposed through CORS.
- Credentials are not allowed cross-origin; web requests use `credentials: omit`.
- Production web builds accept only an HTTPS `AIVO_API_BASE_URL`.
