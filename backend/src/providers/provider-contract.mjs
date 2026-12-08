export class ProviderNotConfiguredError extends Error {
  constructor(providerId) {
    super(`AI provider "${providerId}" is not configured.`);
    this.name = "ProviderNotConfiguredError";
    this.code = "provider_not_configured";
    this.providerId = providerId;
  }
}

/**
 * Creates a server-side AI provider adapter. Provider credentials must be
 * injected by a server secret manager; never pass them to browser/mobile code.
 */
export function createAiProviderAdapter({ providerId, complete, credential }) {
  if (typeof providerId !== "string" || !/^[a-z0-9][a-z0-9._-]{0,63}$/.test(providerId)) {
    throw new TypeError("A valid providerId is required.");
  }
  if (typeof complete !== "function") {
    throw new TypeError("A provider completion function is required.");
  }
  if (typeof credential !== "string" || credential.length < 16) {
    throw new ProviderNotConfiguredError(providerId);
  }

  return Object.freeze({
    providerId,
    async complete(request) {
      if (!request || typeof request.prompt !== "string" || !request.prompt.trim()) {
        throw new TypeError("Provider request prompt must not be empty.");
      }
      return complete(request, credential);
    }
  });
}
