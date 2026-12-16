const MAX_IMAGE_BYTES = 5 * 1024 * 1024;
const ALLOWED_IMAGE_TYPES = new Set(["image/jpeg", "image/png", "image/webp"]);

export function createAivoImageGateway({
  authenticate,
  provider,
  timeoutMs = 20_000,
  maxRequestsPerMinute = 10,
  maxTrackedUsers = 10_000,
  clock = Date.now
}) {
  if (typeof authenticate !== "function") throw new TypeError("An authentication verifier is required.");
  if (!provider || typeof provider.analyzeImage !== "function") throw new TypeError("A configured image-analysis provider is required.");
  if (!Number.isInteger(timeoutMs) || timeoutMs < 100 || timeoutMs > 120_000) throw new TypeError("timeoutMs is outside the supported range.");
  if (!Number.isInteger(maxRequestsPerMinute) || maxRequestsPerMinute < 1 || maxRequestsPerMinute > 120) {
    throw new TypeError("maxRequestsPerMinute is outside the supported range.");
  }
  if (!Number.isInteger(maxTrackedUsers) || maxTrackedUsers < 1 || maxTrackedUsers > 100_000) {
    throw new TypeError("maxTrackedUsers is outside the supported range.");
  }

  const requestTimes = new Map();

  return Object.freeze({
    async analyze({ authorization, body }) {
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

      const validated = validateImageRequest(body);
      if (!validated.ok) {
        return { status: 400, body: { error: "invalid_image_request", detail: validated.error } };
      }

      const now = clock();
      const recent = (requestTimes.get(principal.userId) ?? []).filter((timestamp) => now - timestamp < 60_000);
      if (recent.length >= maxRequestsPerMinute) {
        requestTimes.set(principal.userId, recent);
        return { status: 429, body: { error: "rate_limit_exceeded", retryAfterSeconds: 60 } };
      }
      if (!requestTimes.has(principal.userId) && requestTimes.size >= maxTrackedUsers) {
        for (const [userId, timestamps] of requestTimes) {
          const active = timestamps.filter((timestamp) => now - timestamp < 60_000);
          if (active.length === 0) requestTimes.delete(userId);
          else requestTimes.set(userId, active);
        }
        if (requestTimes.size >= maxTrackedUsers) {
          return { status: 503, body: { error: "rate_limit_capacity_exceeded" } };
        }
      }
      recent.push(now);
      requestTimes.set(principal.userId, recent);

      const controller = new AbortController();
      let timeout;
      try {
        const result = await Promise.race([
          Promise.resolve().then(() => provider.analyzeImage({
            userId: principal.userId,
            mimeType: validated.mimeType,
            imageBytes: validated.imageBytes,
            prompt: validated.prompt,
            signal: controller.signal
          })),
          new Promise((_, reject) => {
            timeout = setTimeout(() => {
              controller.abort();
              const error = new Error("Image provider timed out.");
              error.code = "provider_timeout";
              reject(error);
            }, timeoutMs);
          })
        ]);
        if (!result || typeof result.description !== "string"
          || !result.description.trim() || result.description.length > 10_000) {
          return { status: 502, body: { error: "provider_invalid_response" } };
        }
        return {
          status: 200,
          body: {
            provider: provider.providerId ?? "configured",
            description: result.description,
            stored: false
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

function validateImageRequest(body) {
  if (!body || typeof body !== "object" || Array.isArray(body)) return { ok: false, error: "body_must_be_object" };
  if (body.consent !== true) return { ok: false, error: "explicit_image_upload_consent_required" };
  const mimeType = body.mimeType;
  if (typeof mimeType !== "string" || !ALLOWED_IMAGE_TYPES.has(mimeType.toLowerCase())) {
    return { ok: false, error: "unsupported_image_type" };
  }
  if (typeof body.imageBase64 !== "string" || body.imageBase64.length < 4
    || body.imageBase64.length > Math.ceil(MAX_IMAGE_BYTES / 3) * 4
    || !isCanonicalBase64(body.imageBase64)) {
    return { ok: false, error: "invalid_image_payload" };
  }
  const imageBytes = Buffer.from(body.imageBase64, "base64");
  if (imageBytes.length < 1 || imageBytes.length > MAX_IMAGE_BYTES
    || imageBytes.toString("base64") !== body.imageBase64) {
    return { ok: false, error: "image_payload_out_of_bounds" };
  }
  if (!hasExpectedImageSignature(imageBytes, mimeType.toLowerCase())) {
    return { ok: false, error: "image_content_type_mismatch" };
  }
  const prompt = body.prompt ?? "Describe the image.";
  if (typeof prompt !== "string" || !prompt.trim() || prompt.length > 2_000) {
    return { ok: false, error: "invalid_image_prompt" };
  }
  return { ok: true, mimeType: mimeType.toLowerCase(), imageBytes, prompt: prompt.trim() };
}

function isCanonicalBase64(value) {
  if (value.length < 4 || value.length % 4 !== 0) return false;
  const padding = value.endsWith("==") ? 2 : value.endsWith("=") ? 1 : 0;
  const contentLength = value.length - padding;
  for (let index = 0; index < contentLength; index += 1) {
    const code = value.charCodeAt(index);
    const valid = (code >= 65 && code <= 90)
      || (code >= 97 && code <= 122)
      || (code >= 48 && code <= 57)
      || code === 43
      || code === 47;
    if (!valid) return false;
  }
  for (let index = contentLength; index < value.length; index += 1) {
    if (value.charCodeAt(index) !== 61) return false;
  }
  return true;
}

function hasExpectedImageSignature(bytes, mimeType) {
  if (mimeType === "image/jpeg") {
    return bytes.length >= 3 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff;
  }
  if (mimeType === "image/png") {
    return bytes.length >= 8
      && bytes[0] === 0x89 && bytes[1] === 0x50 && bytes[2] === 0x4e && bytes[3] === 0x47
      && bytes[4] === 0x0d && bytes[5] === 0x0a && bytes[6] === 0x1a && bytes[7] === 0x0a;
  }
  if (mimeType === "image/webp") {
    return bytes.length >= 12
      && bytes.toString("ascii", 0, 4) === "RIFF"
      && bytes.toString("ascii", 8, 12) === "WEBP";
  }
  return false;
}
