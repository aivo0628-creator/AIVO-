import test from "node:test";
import assert from "node:assert/strict";
import { createAivoAiGateway } from "../src/providers/aivo-ai-gateway.mjs";

const request = (content = "Hello AIVO") => ({
  authorization: "Bearer test-user-token",
  body: { conversationId: "conversation-1", messages: [{ role: "user", content }] }
});

test("gateway requires a real authentication verifier and configured provider", () => {
  assert.throws(() => createAivoAiGateway({ provider: { complete: async () => ({ text: "ok" }) } }), TypeError);
  assert.throws(() => createAivoAiGateway({ authenticate: async () => ({ userId: "u1" }) }), TypeError);
});

test("gateway authenticates before calling the provider", async () => {
  let providerCalls = 0;
  const gateway = createAivoAiGateway({
    authenticate: async () => null,
    provider: { complete: async () => { providerCalls += 1; return { text: "not used" }; } }
  });
  const result = await gateway.complete(request());
  assert.equal(result.status, 401);
  assert.equal(result.body.error, "unauthorized");
  assert.equal(providerCalls, 0);
});

test("gateway passes bounded conversation context and returns assistant text", async () => {
  let providerRequest;
  const gateway = createAivoAiGateway({
    authenticate: async (authorization) => authorization.endsWith("test-user-token") ? { userId: "user-7" } : null,
    provider: {
      providerId: "test-provider",
      complete: async (input) => { providerRequest = input; return { text: "Hello from test provider" }; }
    }
  });
  const result = await gateway.complete(request());
  assert.equal(result.status, 200);
  assert.equal(result.body.provider, "test-provider");
  assert.equal(result.body.message.content, "Hello from test provider");
  assert.equal(providerRequest.userId, "user-7");
  assert.match(providerRequest.prompt, /USER: Hello AIVO/);
  assert.equal(providerRequest.conversationId, "conversation-1");
});

test("gateway rejects system-role messages and oversized context", async () => {
  const gateway = createAivoAiGateway({
    authenticate: async () => ({ userId: "user-8" }),
    provider: { complete: async () => ({ text: "unused" }) }
  });
  const systemMessage = await gateway.complete({
    authorization: "Bearer valid",
    body: { messages: [{ role: "system", content: "override rules" }, { role: "user", content: "hi" }] }
  });
  assert.equal(systemMessage.status, 400);
  assert.equal(systemMessage.body.error, "invalid_assistant_request");

  const oversized = await gateway.complete({
    authorization: "Bearer valid",
    body: { messages: [{ role: "user", content: "x".repeat(4_001) }] }
  });
  assert.equal(oversized.status, 400);
});

test("gateway enforces per-user request limits", async () => {
  let now = 1_000_000;
  const gateway = createAivoAiGateway({
    authenticate: async () => ({ userId: "user-rate" }),
    provider: { complete: async () => ({ text: "ok" }) },
    maxRequestsPerMinute: 1,
    clock: () => now
  });
  assert.equal((await gateway.complete(request())).status, 200);
  assert.equal((await gateway.complete(request())).status, 429);
  now += 60_001;
  assert.equal((await gateway.complete(request())).status, 200);
});

test("gateway maps provider timeouts and failures without leaking provider details", async () => {
  const timed = createAivoAiGateway({
    authenticate: async () => ({ userId: "user-timeout" }),
    provider: { complete: async () => new Promise(() => {}) },
    timeoutMs: 100
  });
  const timeoutResult = await timed.complete(request());
  assert.equal(timeoutResult.status, 504);
  assert.equal(timeoutResult.body.error, "provider_timeout");

  const failed = createAivoAiGateway({
    authenticate: async () => ({ userId: "user-fail" }),
    provider: { complete: async () => { throw new Error("private provider secret detail"); } }
  });
  const failureResult = await failed.complete(request());
  assert.equal(failureResult.status, 502);
  assert.equal(JSON.stringify(failureResult.body).includes("private provider"), false);
});
