import { createServer as createHttpServer } from "node:http";
import { pathToFileURL } from "node:url";
import { resolve } from "node:path";
import { hasValidBearerToken } from "./auth.mjs";

const json = (response, statusCode, payload) => {
  response.writeHead(statusCode, {
    "content-type": "application/json; charset=utf-8",
    "cache-control": "no-store",
    "x-content-type-options": "nosniff",
    "x-frame-options": "DENY",
    "referrer-policy": "no-referrer",
    "content-security-policy": "default-src 'none'; frame-ancestors 'none'"
  });
  response.end(JSON.stringify(payload));
};

export function createServer({
  serviceToken = process.env.AIVO_SERVICE_TOKEN,
  webOrigins = process.env.AIVO_WEB_ORIGINS ?? "",
  assistantGateway = null,
  imageGateway = null,
  researchGateway = null
} = {}) {
  const allowedOrigins = new Set(
    String(webOrigins).split(",").map((origin) => origin.trim()).filter(Boolean)
  );

  return createHttpServer(async (request, response) => {
    const origin = request.headers.origin;
    const isAssistantRoute = request.url === "/api/v1/assistant";
    const isResearchRoute = request.url === "/api/v1/research";
    const isImageRoute = request.url === "/api/v1/images/analyze";
    const isPublicApiRoute = request.url === "/health"
      || request.url === "/api/health"
      || request.url === "/api/v1/status";
    const isCorsRoute = isPublicApiRoute || isAssistantRoute || isResearchRoute || isImageRoute;

    if (request.method !== "OPTIONS" && origin && allowedOrigins.has(origin) && isCorsRoute) {
      response.setHeader("access-control-allow-origin", origin);
      response.setHeader("vary", "Origin");
    }

    if (request.method === "OPTIONS") {
      const requestedMethod = request.headers["access-control-request-method"];
      const requestedHeaders = String(request.headers["access-control-request-headers"] ?? "")
        .split(",").map((header) => header.trim().toLowerCase()).filter(Boolean);
      const isProtectedPost = isAssistantRoute || isResearchRoute || isImageRoute;
      const allowedHeaders = isProtectedPost
        ? new Set(["accept", "content-type", "authorization"])
        : new Set(["accept"]);
      const headersAllowed = requestedHeaders.every((header) => allowedHeaders.has(header));
      const expectedMethod = isProtectedPost ? "POST" : "GET";

      if (!origin || !allowedOrigins.has(origin) || !isCorsRoute
        || requestedMethod !== expectedMethod || !headersAllowed) {
        return json(response, 403, { error: "cors_preflight_not_allowed" });
      }
      response.writeHead(204, {
        "access-control-allow-origin": origin,
        "access-control-allow-methods": isProtectedPost ? "POST, OPTIONS" : "GET, OPTIONS",
        "access-control-allow-headers": isProtectedPost ? "Accept, Content-Type, Authorization" : "Accept",
        "access-control-max-age": "600",
        "vary": "Origin",
        "cache-control": "no-store"
      });
      return response.end();
    }

    if (isAssistantRoute) {
      if (request.method !== "POST") {
        response.setHeader("allow", "POST, OPTIONS");
        return json(response, 405, { error: "method_not_allowed" });
      }
      if (!assistantGateway || typeof assistantGateway.complete !== "function") {
        return json(response, 503, { error: "assistant_runtime_not_configured" });
      }
      if (request.headers["content-type"]?.split(";")[0]?.trim().toLowerCase() !== "application/json") {
        return json(response, 415, { error: "content_type_must_be_application_json" });
      }
      let body;
      try {
        body = await readJsonBody(request, 16 * 1024);
      } catch (error) {
        return json(response, error.code === "body_too_large" ? 413 : 400, {
          error: error.code === "body_too_large" ? "request_body_too_large" : "invalid_json"
        });
      }
      try {
        const result = await assistantGateway.complete({
          authorization: request.headers.authorization,
          body
        });
        return json(response, result.status, result.body);
      } catch {
        return json(response, 502, { error: "assistant_gateway_unavailable" });
      }
    }

    if (isImageRoute) {\n      if (request.method !== "POST") {\n        response.setHeader("allow", "POST, OPTIONS");\n        return json(response, 405, { error: "method_not_allowed" });\n      }\n      if (!imageGateway || typeof imageGateway.analyze !== "function") {\n        return json(response, 503, { error: "image_analysis_runtime_not_configured" });\n      }\n      if (request.headers["content-type"]?.split(";")[0]?.trim().toLowerCase() !== "application/json") {\n        return json(response, 415, { error: "content_type_must_be_application_json" });\n      }\n      let body;\n      try {\n        body = await readJsonBody(request, 7 * 1024 * 1024);\n      } catch (error) {\n        return json(response, error.code === "body_too_large" ? 413 : 400, {\n          error: error.code === "body_too_large" ? "request_body_too_large" : "invalid_json"\n        });\n      }\n      try {\n        const result = await imageGateway.analyze({\n          authorization: request.headers.authorization,\n          body\n        });\n        return json(response, result.status, result.body);\n      } catch {\n        return json(response, 502, { error: "image_analysis_gateway_unavailable" });\n      }\n    }\n\n    if (isResearchRoute) {
      if (request.method !== "POST") {
        response.setHeader("allow", "POST, OPTIONS");
        return json(response, 405, { error: "method_not_allowed" });
      }
      if (!researchGateway || typeof researchGateway.research !== "function") {
        return json(response, 503, { error: "research_runtime_not_configured" });
      }
      if (request.headers["content-type"]?.split(";")[0]?.trim().toLowerCase() !== "application/json") {
        return json(response, 415, { error: "content_type_must_be_application_json" });
      }
      let body;
      try {
        body = await readJsonBody(request, 8 * 1024);
      } catch (error) {
        return json(response, error.code === "body_too_large" ? 413 : 400, {
          error: error.code === "body_too_large" ? "request_body_too_large" : "invalid_json"
        });
      }
      try {
        const result = await researchGateway.research({
          authorization: request.headers.authorization,
          body
        });
        return json(response, result.status, result.body);
      } catch {
        return json(response, 502, { error: "research_gateway_unavailable" });
      }
    }

    if (request.method !== "GET") {
      response.setHeader("allow", "GET");
      return json(response, 405, { error: "method_not_allowed" });
    }

    if (request.url === "/health" || request.url === "/api/health") {
      return json(response, 200, {
        status: "ok",
        service: "aivo-backend",
        version: "0.1.0"
      });
    }

    if (request.url === "/api/v1/status") {
      return json(response, 200, {
        product: "AIVO",
        tagline: "One AI. Every Task.",
        apiVersion: "v1",
        capabilities: {
          assistantRuntime: "not_configured",
          researchRuntime: "not_configured",\n          imageAnalysisRuntime: "not_configured",
          authentication: "not_configured",
          microphone: "client_consent_required"
        }
      });
    }

    if (request.url === "/api/v1/secure/status") {
      if (typeof serviceToken !== "string" || serviceToken.length < 32) {
        return json(response, 503, { error: "service_auth_not_configured" });
      }
      if (!hasValidBearerToken(request, serviceToken)) {
        return json(response, 401, { error: "unauthorized" });
      }
      return json(response, 200, {
        authenticated: true,
        scope: "service-status",
        apiVersion: "v1"
      });
    }

    return json(response, 404, { error: "not_found" });
  });
}


async function readJsonBody(request, maxBytes) {
  const chunks = [];
  let total = 0;
  for await (const chunk of request) {
    total += chunk.length;
    if (total > maxBytes) {
      const error = new Error("Request body is too large.");
      error.code = "body_too_large";
      throw error;
    }
    chunks.push(chunk);
  }
  return JSON.parse(Buffer.concat(chunks).toString("utf8"));
}

const isDirectExecution = process.argv[1]
  && import.meta.url === pathToFileURL(resolve(process.argv[1])).href;

if (isDirectExecution) {
  const host = process.env.HOST ?? "127.0.0.1";
  const port = Number.parseInt(process.env.PORT ?? "8787", 10);
  if (!Number.isInteger(port) || port < 0 || port > 65535) {
    throw new Error("PORT must be an integer between 0 and 65535.");
  }
  createServer().listen(port, host, () => {
    process.stdout.write(`AIVO backend listening on http://${host}:${port}\n`);
  });
}
