export function createAivoAiGateway({
  authenticate,
  provider,
  timeoutMs = 15_000,
  maxRequestsPerMinute = 30,
  clock = Date.now
}) {
  if (typeof authenticate !== "function") throw new TypeError("An authentication verifier is required.");
  if (!provider || typeof provider.complete !== "function") throw new TypeError("A configured AI provider is required.");
  if (!Number.isInteger(timeoutMs) || timeoutMs < 100 || timeoutMs > 120_000) throw new TypeError("timeoutMs is outside the supported range.");
  if (!Number.isInteger(maxRequestsPerMinute) || maxRequestsPerMinute < 1 || maxRequestsPerMinute > 600) {
    throw new TypeError("maxRequestsPerMinute is outside the supported range.");
  }

  const requestTimes = new Map();

  return Object.freeze({
    async complete({ authorization, body }) {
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

      const validated = validateRequest(body);
      if (!validated.ok) return { status: 400, body: { error: "invalid_assistant_request", detail: validated.error } };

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

      const prompt = validated.messages
        .map((message) => `${message.role.toUpperCase()}: ${message.content}`)
        .join("\n\n");
      const controller = new AbortController();
      let timeout;
      try {
        const result = await Promise.race([
          Promise.resolve().then(() => provider.complete({
            prompt,
            conversationId: validated.conversationId,
            userId: principal.userId,
            signal: controller.signal
          })),
          new Promise((_, reject) => {
            timeout = setTimeout(() => {
              controller.abort();
              const error = new Error("AI provider timed out.");
              error.code = "provider_timeout";
              reject(error);
            }, timeoutMs);
          })
        ]);
        if (!result || typeof result.text !== "string" || !result.text.trim() || result.text.length > 20_000) {
          return { status: 502, body: { error: "provider_invalid_response" } };
        }
        return {
          status: 200,
          body: {
            conversationId: validated.conversationId,
            provider: provider.providerId ?? "configured",
            message: { role: "assistant", content: result.text }
          }
        };
      } catch (error) {
        return {
          status: error?.code === "provider_timeout" ? 504 : 502,
          body: { error: error?.code === "provider_timeout" ? "provider_timeout" : "provider_unavailable" }
        };
      } finally {
        if (timeout) clearTimeout(timeout);
      }
    }
  });
}

function validateRequest(body) {
  if (!body || typeof body !== "object" || Array.isArray(body)) return { ok: false, error: "body_must_be_object" };
  const conversationId = body.conversationId ?? null;
  if (conversationId !== null && (typeof conversationId !== "string" || conversationId.length > 128)) {
    return { ok: false, error: "invalid_conversation_id" };
  }
  if (!Array.isArray(body.messages) || body.messages.length < 1 || body.messages.length > 20) {
    return { ok: false, error: "messages_must_contain_1_to_20_items" };
  }
  let totalLength = 0;
  let hasUserMessage = false;
  const messages = [];
  for (const message of body.messages) {
    if (!message || typeof message !== "object" || !["user", "assistant"].includes(message.role)) {
      return { ok: false, error: "unsupported_message_role" };
    }
    if (typeof message.content !== "string" || !message.content.trim() || message.content.length > 4_000) {
      return { ok: false, error: "invalid_message_content" };
    }
    totalLength += message.content.length;
    if (totalLength > 12_000) return { ok: false, error: "conversation_context_too_large" };
    if (message.role === "user") hasUserMessage = true;
    messages.push({ role: message.role, content: message.content });
  }
  if (!hasUserMessage) return { ok: false, error: "user_message_required" };
  return { ok: true, conversationId, messages };
}
