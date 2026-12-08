const LOOPBACK_HOSTS = new Set(["localhost", "127.0.0.1", "::1"]);

export function validateAivoApiBaseUrl(value, { allowLoopbackHttp = false } = {}) {
  if (typeof value !== "string" || value.trim() === "") return null;

  let url;
  try {
    url = new URL(value.trim());
  } catch {
    throw new TypeError("AIVO API base URL must be a valid absolute URL.");
  }

  if (url.username || url.password || url.search || url.hash) {
    throw new TypeError("AIVO API base URL must not contain credentials, query parameters, or fragments.");
  }
  if (url.pathname !== "/") {
    throw new TypeError("AIVO API base URL must be an origin without a path.");
  }
  if (url.protocol !== "https:") {
    const loopbackHttp = url.protocol === "http:"
      && allowLoopbackHttp
      && LOOPBACK_HOSTS.has(url.hostname.toLowerCase());
    if (!loopbackHttp) {
      throw new TypeError("Remote AIVO API endpoints must use HTTPS.");
    }
  }

  return url.origin;
}

export async function fetchAivoStatus(
  baseUrl,
  { allowLoopbackHttp = false, fetchImpl = globalThis.fetch, timeoutMs = 5000 } = {}
) {
  if (typeof baseUrl !== "string" || baseUrl.trim() === "") {
    return { state: "not_configured" };
  }

  try {
    const origin = validateAivoApiBaseUrl(baseUrl, { allowLoopbackHttp });
    const response = await fetchImpl(`${origin}/api/v1/status`, {
      method: "GET",
      headers: { Accept: "application/json" },
      credentials: "omit",
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(timeoutMs)
    });

    if (!response.ok) {
      return { state: "unavailable", httpStatus: response.status };
    }

    const payload = await response.json();
    if (payload?.product !== "AIVO" || !payload.capabilities) {
      return { state: "unavailable" };
    }

    return {
      state: "connected",
      assistantRuntime: String(payload.capabilities.assistantRuntime ?? "unknown"),
      authentication: String(payload.capabilities.authentication ?? "unknown")
    };
  } catch {
    return { state: "unavailable" };
  }
}
