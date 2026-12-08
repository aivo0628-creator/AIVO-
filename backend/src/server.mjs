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

export function createServer({ serviceToken = process.env.AIVO_SERVICE_TOKEN } = {}) {
  return createHttpServer((request, response) => {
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
