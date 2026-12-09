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

const payload = { query: "AIVO security architecture" };

test("research route truthfully reports missing provider configuration", async () => {
  await withServer(async (baseUrl) => {
    const response = await fetch(`${baseUrl}/api/v1/research`, {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify(payload)
    });
    assert.equal(response.status, 503);
    assert.deepEqual(await response.json(), { error: "research_runtime_not_configured" });
  });
});

test("research route forwards bearer authorization and bounded JSON to gateway", async () => {
  let received;
  const researchGateway = {
    research: async (input) => {
      received = input;
      return { status: 200, body: { query: payload.query, summary: "Verified summary.", sources: [], citations: [], uncertainty: "Not verified." } };
    }
  };
  await withServer(async (baseUrl) => {
    const response = await fetch(`${baseUrl}/api/v1/research`, {
      method: "POST",
      headers: { "content-type": "application/json", authorization: "Bearer user-token" },
      body: JSON.stringify(payload)
    });
    assert.equal(response.status, 200);
    assert.equal((await response.json()).summary, "Verified summary.");
    assert.equal(received.authorization, "Bearer user-token");
    assert.deepEqual(received.body, payload);
  }, { researchGateway });
});

test("research route enforces method, content type, body size, and protected CORS", async () => {
  await withServer(async (baseUrl) => {
    const wrongMethod = await fetch(`${baseUrl}/api/v1/research`);
    assert.equal(wrongMethod.status, 405);
    const wrongType = await fetch(`${baseUrl}/api/v1/research`, { method: "POST", body: JSON.stringify(payload) });
    assert.equal(wrongType.status, 415);
    const denied = await fetch(`${baseUrl}/api/v1/research`, {
      method: "OPTIONS",
      headers: { origin: "https://attacker.example", "access-control-request-method": "POST", "access-control-request-headers": "authorization,content-type" }
    });
    assert.equal(denied.status, 403);
    const allowed = await fetch(`${baseUrl}/api/v1/research`, {
      method: "OPTIONS",
      headers: { origin: "https://app.aivo.example", "access-control-request-method": "POST", "access-control-request-headers": "authorization,content-type" }
    });
    assert.equal(allowed.status, 204);
    assert.equal(allowed.headers.get("access-control-allow-methods"), "POST, OPTIONS");
    const oversized = await fetch(`${baseUrl}/api/v1/research`, {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify({ query: "x".repeat(9_000) })
    });
    assert.equal(oversized.status, 413);
  }, {
    webOrigins: "https://app.aivo.example",
    researchGateway: { research: async () => ({ status: 200, body: {} }) }
  });
});
