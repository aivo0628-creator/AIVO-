import test from "node:test";
import assert from "node:assert/strict";
import { createServer } from "../src/server.mjs";

async function withServer(run, options = {}) {
  const server = createServer(options);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const address = server.address();
  try {
    await run(`http://127.0.0.1:${address.port}`);
  } finally {
    await new Promise((resolve, reject) => server.close((error) => error ? reject(error) : resolve()));
  }
}

test("health endpoint returns service health", async () => {
  await withServer(async (baseUrl) => {
    const response = await fetch(`${baseUrl}/health`);
    assert.equal(response.status, 200);
    assert.deepEqual(await response.json(), {
      status: "ok",
      service: "aivo-backend",
      version: "0.1.0"
    });
  });
});

test("JSON responses include baseline security headers", async () => {
  await withServer(async (baseUrl) => {
    const response = await fetch(`${baseUrl}/api/v1/status`);
    assert.equal(response.headers.get("x-content-type-options"), "nosniff");
    assert.equal(response.headers.get("x-frame-options"), "DENY");
    assert.equal(response.headers.get("referrer-policy"), "no-referrer");
    assert.equal(response.headers.get("content-security-policy"), "default-src 'none'; frame-ancestors 'none'");
    assert.equal(response.headers.get("cache-control"), "no-store");
  });
});

test("status endpoint reports unconfigured capabilities honestly", async () => {
  await withServer(async (baseUrl) => {
    const response = await fetch(`${baseUrl}/api/v1/status`);
    const payload = await response.json();
    assert.equal(response.status, 200);
    assert.equal(payload.capabilities.assistantRuntime, "not_configured");
    assert.equal(payload.capabilities.authentication, "not_configured");
    assert.equal(payload.capabilities.microphone, "client_consent_required");
  });
});

test("unsupported methods are rejected", async () => {
  await withServer(async (baseUrl) => {
    const response = await fetch(`${baseUrl}/health`, { method: "POST" });
    assert.equal(response.status, 405);
    assert.equal(response.headers.get("allow"), "GET");
  });
});

test("unknown routes return 404", async () => {
  await withServer(async (baseUrl) => {
    const response = await fetch(`${baseUrl}/missing`);
    assert.equal(response.status, 404);
  });
});

const SERVICE_TOKEN = "aivo-test-service-token-0123456789abcdef";

test("protected status rejects requests without a bearer token", async () => {
  await withServer(async (baseUrl) => {
    const response = await fetch(`${baseUrl}/api/v1/secure/status`);
    assert.equal(response.status, 401);
  }, { serviceToken: SERVICE_TOKEN });
});

test("protected status accepts the configured bearer token", async () => {
  await withServer(async (baseUrl) => {
    const response = await fetch(`${baseUrl}/api/v1/secure/status`, {
      headers: { authorization: `Bearer ${SERVICE_TOKEN}` }
    });
    assert.equal(response.status, 200);
    assert.deepEqual(await response.json(), {
      authenticated: true,
      scope: "service-status",
      apiVersion: "v1"
    });
  }, { serviceToken: SERVICE_TOKEN });
});

test("protected status reports missing server credential as not configured", async () => {
  await withServer(async (baseUrl) => {
    const response = await fetch(`${baseUrl}/api/v1/secure/status`);
    assert.equal(response.status, 503);
  }, { serviceToken: null });
});
