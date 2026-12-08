import test from "node:test";
import assert from "node:assert/strict";
import {
  createAiProviderAdapter,
  ProviderNotConfiguredError
} from "../src/providers/provider-contract.mjs";

test("provider adapter refuses missing or weak credentials", () => {
  assert.throws(
    () => createAiProviderAdapter({ providerId: "example", complete: async () => ({}) }),
    ProviderNotConfiguredError
  );
  assert.throws(
    () => createAiProviderAdapter({
      providerId: "example",
      complete: async () => ({}),
      credential: "short"
    }),
    ProviderNotConfiguredError
  );
});

test("provider adapter validates provider identifiers and completion function", () => {
  assert.throws(
    () => createAiProviderAdapter({
      providerId: "../provider",
      complete: async () => ({}),
      credential: "a-secure-test-credential"
    }),
    TypeError
  );
  assert.throws(
    () => createAiProviderAdapter({
      providerId: "example",
      credential: "a-secure-test-credential"
    }),
    TypeError
  );
});

test("provider adapter keeps credentials server-side and passes request to provider", async () => {
  let receivedCredential;
  const adapter = createAiProviderAdapter({
    providerId: "test-provider",
    credential: "a-secure-test-credential",
    complete: async (request, credential) => {
      receivedCredential = credential;
      return { text: request.prompt.toUpperCase() };
    }
  });
  const result = await adapter.complete({ prompt: "hello" });
  assert.deepEqual(result, { text: "HELLO" });
  assert.equal(receivedCredential, "a-secure-test-credential");
  assert.equal("credential" in adapter, false);
});

test("provider adapter rejects empty prompts", async () => {
  const adapter = createAiProviderAdapter({
    providerId: "test-provider",
    credential: "a-secure-test-credential",
    complete: async () => ({ text: "unused" })
  });
  await assert.rejects(() => adapter.complete({ prompt: " " }), TypeError);
});
