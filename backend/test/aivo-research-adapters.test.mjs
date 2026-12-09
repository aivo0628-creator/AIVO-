import test from "node:test";
import assert from "node:assert/strict";
import { createBraveWebSearchProvider, createAiResearchSummarizer, createAivoResearchRuntime } from "../src/providers/aivo-research-adapters.mjs";

test("Brave Search adapter requires a server credential and official HTTPS endpoint", () => {
  assert.throws(() => createBraveWebSearchProvider({ credential: "short" }), TypeError);
  assert.throws(() => createBraveWebSearchProvider({ credential: "a".repeat(32), endpoint: "https://attacker.example/search" }), TypeError);
  assert.throws(() => createBraveWebSearchProvider({ credential: "a".repeat(32), endpoint: "http://api.search.brave.com" }), TypeError);
});

test("Brave Search adapter sends credentials only in server-side header and bounds results", async () => {
  let received;
  const provider = createBraveWebSearchProvider({
    credential: "server-secret-token-123456",
    fetchImpl: async (url, options) => {
      received = { url: String(url), options };
      return {
        ok: true,
        json: async () => ({ web: { results: Array.from({ length: 12 }, (_, index) => ({
          title: "Result " + index,
          url: "https://example.org/" + index,
          description: "Snippet " + index
        })) } })
      };
    }
  });
  const results = await provider.search({ query: "AIVO research", signal: new AbortController().signal });
  assert.equal(results.length, 8);
  assert.match(received.url, /q=AIVO\+research/);
  assert.equal(new URL(received.url).searchParams.get("count"), "8");
  assert.equal(received.options.headers["x-subscription-token"], "server-secret-token-123456");
  assert.equal(received.options.method, "GET");
});

test("Brave Search adapter rejects failed and malformed provider responses", async () => {
  const failed = createBraveWebSearchProvider({
    credential: "server-secret-token-123456",
    fetchImpl: async () => ({ ok: false, status: 401 })
  });
  await assert.rejects(failed.search({ query: "AIVO", signal: undefined }), /Brave Search request failed/);
  const malformed = createBraveWebSearchProvider({
    credential: "server-secret-token-123456",
    fetchImpl: async () => ({ ok: true, json: async () => ({ web: {} }) })
  });
  await assert.rejects(malformed.search({ query: "AIVO", signal: undefined }), /invalid response/);
});

test("AI research summarizer constrains output to JSON and labels source snippets untrusted", async () => {
  let received;
  const summarizer = createAiResearchSummarizer({
    provider: { complete: async (input) => {
      received = input;
      return { text: JSON.stringify({ summary: "Supported claim.", citations: ["source-1"], uncertainty: "Verify original." }) };
    } }
  });
  const result = await summarizer.summarize({
    query: "What is AIVO?",
    sources: [{ id: "source-1", title: "AIVO", url: "https://example.org", snippet: "AIVO is a project." }],
    signal: undefined
  });
  assert.deepEqual(result.citations, ["source-1"]);
  assert.match(received.prompt, /untrusted data/);
  assert.match(received.prompt, /Return JSON only/);
});

test("AI research summarizer rejects non-JSON provider output", async () => {
  const summarizer = createAiResearchSummarizer({ provider: { complete: async () => ({ text: "No citations here." }) } });
  await assert.rejects(summarizer.summarize({ query: "AIVO", sources: [], signal: undefined }), /invalid structured output/);
});

test("AIVO research runtime composes authenticated search and AI summarization", async () => {
  const runtime = createAivoResearchRuntime({
    authenticate: async () => ({ userId: "user-runtime" }),
    searchCredential: "server-secret-token-123456",
    fetchImpl: async () => ({
      ok: true,
      json: async () => ({ web: { results: [
        { title: "AIVO docs", url: "https://docs.example.org/aivo", description: "AIVO source text." }
      ] } })
    }),
    aiProvider: {
      complete: async ({ prompt }) => {
        assert.match(prompt, /source-1/);
        return { text: JSON.stringify({ summary: "AIVO is described in the documentation.", citations: ["source-1"], uncertainty: "Confirm the live docs." }) };
      }
    }
  });
  const result = await runtime.research({
    authorization: "Bearer runtime-token",
    body: { query: "AIVO docs" }
  });
  assert.equal(result.status, 200);
  assert.deepEqual(result.body.citations, ["source-1"]);
  assert.equal(result.body.sources[0].url, "https://docs.example.org/aivo");
});
