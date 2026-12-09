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

const body = { messages: [{ role: "user", content: "Hello" }] };

test("assistant route truthfully reports missing gateway configuration", async () => {
  await withServer(async (baseUrl) => {
    const response = await fetch(`${baseUrl}/api/v1/assistant`, {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify(body)
    });
    assert.equal(response.status, 503);
    assert.deepEqual(await response.json(), { error: "assistant_runtime_not_configured" });
  });
});

test("assistant route forwards authorization and validated JSON to configured gateway", async () => {
  let received;
  const assistantGateway = {
    complete: async (input) => {
      received = input;
      return { status: 200, body: { message: { role: "assistant", content: "AIVO test response" } } };
    }
  };
  await withServer(async (baseUrl) => {
    const response = await fetch(`${baseUrl}/api/v1/assistant`, {
      method: "POST",
      headers: { "content-type": "application/json", authorization: "Bearer user-token" },
      body: JSON.stringify(body)
    });
    assert.equal(response.status, 200);
    assert.equal((await response.json()).message.content, "AIVO test response");
    assert.equal(received.authorization, "Bearer user-token");
    assert.deepEqual(received.body, body);
  }, { assistantGateway });
});

test("assistant route enforces JSON content type, body size, and CORS allowlist", async () => {
  await withServer(async (baseUrl) => {
    const wrongType = await fetch(`${baseUrl}/api/v1/assistant`, {
      method: "POST",
      body: JSON.stringify(body)
    });
    assert.equal(wrongType.status, 415);

    const denied = await fetch(`${baseUrl}/api/v1/assistant`, {
      method: "OPTIONS",
      headers: {
        origin: "https://attacker.example",
        "access-control-request-method": "POST",
        "access-control-request-headers": "authorization,content-type"
      }
    });
    assert.equal(denied.status, 403);

    const allowed = await fetch(`${baseUrl}/api/v1/assistant`, {
      method: "OPTIONS",
      headers: {
        origin: "https://app.aivo.example",
        "access-control-request-method": "POST",
        "access-control-request-headers": "authorization,content-type"
      }
    });
    assert.equal(allowed.status, 204);
    assert.equal(allowed.headers.get("access-control-allow-methods"), "POST, OPTIONS");

    const oversized = await fetch(`${baseUrl}/api/v1/assistant`, {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify({ messages: [{ role: "user", content: "x".repeat(17_000) }] })
    });
    assert.equal(oversized.status, 413);
  }, {
    webOrigins: "https://app.aivo.example",
    assistantGateway: { complete: async () => ({ status: 200, body: {} }) }
  });
});
