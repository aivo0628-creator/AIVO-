import test from "node:test";
import assert from "node:assert/strict";
import { createAivoResearchGateway } from "../src/providers/aivo-research-gateway.mjs";

const request = (query = "AIVO privacy architecture") => ({
  authorization: "Bearer research-user",
  body: { query }
});
const searchResults = [
  { title: "AIVO Security Overview", url: "https://docs.example.org/aivo", snippet: "AIVO uses explicit user consent." },
  { title: "AIVO Security Overview duplicate", url: "https://docs.example.org/aivo", snippet: "Duplicate result." },
  { title: "Unsafe HTTP source", url: "http://bad.example.org", snippet: "Must be rejected." },
  { title: "Untrusted credential URL", url: "https://user:pass@example.org/private", snippet: "Must be rejected." },
  { title: "Independent source", url: "https://research.example.org/aivo", snippet: "Independent source text." }
];

function makeGateway(overrides = {}) {
  return createAivoResearchGateway({
    authenticate: async (authorization) => authorization === "Bearer research-user" ? { userId: "user-1" } : null,
    searchProvider: { search: async () => searchResults },
    summarizer: { summarize: async () => ({ summary: "AIVO requires explicit consent.", citations: ["source-1"], uncertainty: "Check the original documentation." }) },
    ...overrides
  });
}

test("research gateway requires authentication, search, and summarization providers", () => {
  assert.throws(() => createAivoResearchGateway({ searchProvider: {}, summarizer: {} }), TypeError);
  assert.throws(() => createAivoResearchGateway({ authenticate: async () => ({ userId: "u" }), summarizer: {} }), TypeError);
  assert.throws(() => createAivoResearchGateway({ authenticate: async () => ({ userId: "u" }), searchProvider: {} }), TypeError);
});

test("research gateway authenticates before invoking external providers", async () => {
  let searches = 0;
  const gateway = makeGateway({
    authenticate: async () => null,
    searchProvider: { search: async () => { searches += 1; return searchResults; } }
  });
  const result = await gateway.research(request());
  assert.equal(result.status, 401);
  assert.equal(searches, 0);
});

test("research gateway rejects missing and oversized queries", async () => {
  const gateway = makeGateway();
  assert.equal((await gateway.research({ authorization: "Bearer research-user", body: {} })).status, 400);
  assert.equal((await gateway.research({ authorization: "Bearer research-user", body: { query: "x".repeat(1_001) } })).status, 400);
});

test("research gateway filters unsafe and duplicate sources and returns source-linked citations", async () => {
  let summarizerInput;
  const gateway = makeGateway({
    summarizer: { summarize: async (input) => {
      summarizerInput = input;
      return { summary: "AIVO uses explicit consent.", citations: ["source-1", "source-2"] };
    } }
  });
  const result = await gateway.research(request());
  assert.equal(result.status, 200);
  assert.equal(result.body.sources.length, 2);
  assert.deepEqual(result.body.citations, ["source-1", "source-2"]);
  assert.equal(summarizerInput.sources.length, 2);
  assert.ok(result.body.sources.every((source) => source.url.startsWith("https://")));
  assert.match(result.body.uncertainty, /Verify important claims/);
});

test("research gateway rejects citations that do not map to retrieved sources", async () => {
  const gateway = makeGateway({
    summarizer: { summarize: async () => ({ summary: "A fabricated claim.", citations: ["source-999"] }) }
  });
  const result = await gateway.research(request());
  assert.equal(result.status, 502);
  assert.equal(result.body.error, "research_citation_not_in_source_set");
});

test("research gateway requires citations and bounded summary output", async () => {
  const noCitations = makeGateway({ summarizer: { summarize: async () => ({ summary: "Claim without a citation.", citations: [] }) } });
  assert.equal((await noCitations.research(request())).body.error, "research_summary_requires_citations");
  const tooLong = makeGateway({ summarizer: { summarize: async () => ({ summary: "x".repeat(8_001), citations: ["source-1"] }) } });
  assert.equal((await tooLong.research(request())).body.error, "research_summary_invalid");
});

test("research gateway enforces per-user request limits", async () => {
  let now = 100_000;
  const gateway = makeGateway({ maxRequestsPerMinute: 1, clock: () => now });
  assert.equal((await gateway.research(request())).status, 200);
  assert.equal((await gateway.research(request())).status, 429);
  now += 60_001;
  assert.equal((await gateway.research(request())).status, 200);
});

test("research gateway times out providers and hides provider error details", async () => {
  const timeout = makeGateway({
    timeoutMs: 100,
    searchProvider: { search: async () => new Promise(() => {}) }
  });
  assert.equal((await timeout.research(request())).body.error, "research_provider_timeout");
  const failed = makeGateway({
    searchProvider: { search: async () => { throw new Error("private API key detail"); } }
  });
  const result = await failed.research(request());
  assert.equal(result.status, 502);
  assert.equal(JSON.stringify(result.body).includes("private API key"), false);
});

test("research gateway returns an honest empty-source result without fabricating a summary", async () => {
  const gateway = makeGateway({ searchProvider: { search: async () => [] } });
  const result = await gateway.research(request());
  assert.equal(result.status, 200);
  assert.equal(result.body.sources.length, 0);
  assert.equal(result.body.citations.length, 0);
  assert.match(result.body.summary, /No verifiable web sources/);
});
