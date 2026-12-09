const MAX_QUERY_LENGTH = 1_000;
const MAX_SOURCES = 8;
const MAX_SOURCE_TEXT = 4_000;
const MAX_SUMMARY_LENGTH = 8_000;

export function createAivoResearchGateway({
  authenticate,
  searchProvider,
  summarizer,
  timeoutMs = 12_000,
  maxRequestsPerMinute = 10,
  clock = Date.now
}) {
  if (typeof authenticate !== "function") throw new TypeError("An authentication verifier is required.");
  if (!searchProvider || typeof searchProvider.search !== "function") throw new TypeError("A configured web search provider is required.");
  if (!summarizer || typeof summarizer.summarize !== "function") throw new TypeError("A configured research summarizer is required.");
  if (!Number.isInteger(timeoutMs) || timeoutMs < 100 || timeoutMs > 120_000) throw new TypeError("timeoutMs is outside the supported range.");
  if (!Number.isInteger(maxRequestsPerMinute) || maxRequestsPerMinute < 1 || maxRequestsPerMinute > 120) throw new TypeError("maxRequestsPerMinute is outside the supported range.");

  const requestTimes = new Map();

  return Object.freeze({
    async research({ authorization, body }) {
      if (typeof authorization !== "string" || !authorization.trim()) {
        return { status: 401, body: { error: "unauthorized" } };
      }

      let principal;
      try {
        principal = await authenticate(authorization);
      } catch {
        return { status: 401, body: { error: "unauthorized" } };
      }
      if (!principal || typeof principal.userId !== "string" || !principal.userId.trim()) {
        return { status: 401, body: { error: "unauthorized" } };
      }

      const query = typeof body?.query === "string" ? body.query.trim() : "";
      if (!query || query.length > MAX_QUERY_LENGTH) {
        return { status: 400, body: { error: "invalid_research_query" } };
      }

      const now = clock();
      const recent = (requestTimes.get(principal.userId) ?? []).filter((timestamp) => now - timestamp < 60_000);
      if (recent.length >= maxRequestsPerMinute) {
        requestTimes.set(principal.userId, recent);
        return { status: 429, body: { error: "rate_limit_exceeded", retryAfterSeconds: 60 } };
      }
      recent.push(now);
      requestTimes.set(principal.userId, recent);
      if (requestTimes.size > 10_000) {
        for (const [userId, times] of requestTimes) {
          if (times.every((timestamp) => now - timestamp >= 60_000)) requestTimes.delete(userId);
        }
      }

      const controller = new AbortController();
      let timeout;
      try {
        const rawResults = await withTimeout(
          Promise.resolve().then(() => searchProvider.search({ query, userId: principal.userId, signal: controller.signal })),
          timeoutMs,
          controller
        );
        const sources = normalizeSources(rawResults);
        if (sources.length === 0) {
          return { status: 200, body: { query, summary: "No verifiable web sources were returned for this query.", sources: [], citations: [], uncertainty: "No source-backed summary is available." } };
        }

        const summaryResult = await withTimeout(
          Promise.resolve().then(() => summarizer.summarize({
            query,
            sources: sources.map(({ id, title, url, snippet }) => ({ id, title, url, snippet })),
            userId: principal.userId,
            signal: controller.signal
          })),
          timeoutMs,
          controller
        );
        if (!summaryResult || typeof summaryResult.summary !== "string"
          || !summaryResult.summary.trim() || summaryResult.summary.length > MAX_SUMMARY_LENGTH
          || !Array.isArray(summaryResult.citations)) {
          return { status: 502, body: { error: "research_summary_invalid" } };
        }

        const sourceIds = new Set(sources.map((source) => source.id));
        const citations = [...new Set(summaryResult.citations)];
        if (citations.some((id) => typeof id !== "string" || !sourceIds.has(id))) {
          return { status: 502, body: { error: "research_citation_not_in_source_set" } };
        }
        if (citations.length === 0) {
          return { status: 502, body: { error: "research_summary_requires_citations" } };
        }

        return {
          status: 200,
          body: {
            query,
            summary: summaryResult.summary.trim(),
            sources,
            citations,
            uncertainty: typeof summaryResult.uncertainty === "string" && summaryResult.uncertainty.trim()
              ? summaryResult.uncertainty.trim().slice(0, 1_000)
              : "Verify important claims against the linked original sources; search snippets may be incomplete or outdated."
          }
        };
      } catch (error) {
        return {
          status: error?.code === "provider_timeout" ? 504 : 502,
          body: { error: error?.code === "provider_timeout" ? "research_provider_timeout" : "research_provider_unavailable" }
        };
      } finally {
        if (timeout) clearTimeout(timeout);
      }
    }
  });
}

async function withTimeout(promise, timeoutMs, controller) {
  let timeout;
  try {
    return await Promise.race([
      promise,
      new Promise((_, reject) => {
        timeout = setTimeout(() => {
          controller.abort();
          const error = new Error("Research provider timed out.");
          error.code = "provider_timeout";
          reject(error);
        }, timeoutMs);
      })
    ]);
  } finally {
    if (timeout) clearTimeout(timeout);
  }
}

function normalizeSources(rawResults) {
  if (!Array.isArray(rawResults)) return [];
  const sources = [];
  const seen = new Set();
  for (const item of rawResults.slice(0, 30)) {
    if (!item || typeof item !== "object") continue;
    if (typeof item.title !== "string" || typeof item.url !== "string" || typeof item.snippet !== "string") continue;
    let parsed;
    try {
      parsed = new URL(item.url);
    } catch {
      continue;
    }
    if (parsed.protocol !== "https:" || parsed.username || parsed.password) continue;
    const url = parsed.toString();
    if (seen.has(url)) continue;
    seen.add(url);
    sources.push({
      id: "source-" + (sources.length + 1),
      title: item.title.trim().slice(0, 300),
      url,
      snippet: item.snippet.trim().slice(0, MAX_SOURCE_TEXT)
    });
    if (sources.length >= MAX_SOURCES) break;
  }
  return sources.filter((source) => source.title && source.snippet);
}
