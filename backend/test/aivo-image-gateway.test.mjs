import test from "node:test";
import assert from "node:assert/strict";
import { createAivoImageGateway } from "../src/providers/aivo-image-gateway.mjs";

const tinyImage = Buffer.from([0xff, 0xd8, 0xff, 0xd9]).toString("base64");
const request = (overrides = {}) => ({
  authorization: "Bearer test-user-token",
  body: {
    consent: true,
    mimeType: "image/jpeg",
    imageBase64: tinyImage,
    prompt: "Describe this test image.",
    ...overrides
  }
});

test("image gateway requires authentication and a configured multimodal provider", () => {
  assert.throws(() => createAivoImageGateway({ provider: { analyzeImage: async () => ({ description: "ok" }) } }), TypeError);
  assert.throws(() => createAivoImageGateway({ authenticate: async () => ({ userId: "u1" }) }), TypeError);
});

test("image gateway authenticates before decoding or invoking provider", async () => {
  let calls = 0;
  const gateway = createAivoImageGateway({
    authenticate: async () => null,
    provider: { analyzeImage: async () => { calls += 1; return { description: "unused" }; } }
  });
  const result = await gateway.analyze(request());
  assert.equal(result.status, 401);
  assert.equal(result.body.error, "unauthorized");
  assert.equal(calls, 0);
});

test("image gateway requires explicit consent, supported MIME, and canonical bounded base64", async () => {
  const gateway = createAivoImageGateway({
    authenticate: async () => ({ userId: "image-user" }),
    provider: { analyzeImage: async () => ({ description: "unused" }) }
  });
  const noConsent = await gateway.analyze(request({ consent: false }));
  assert.equal(noConsent.status, 400);
  assert.equal(noConsent.body.detail, "explicit_image_upload_consent_required");

  const wrongType = await gateway.analyze(request({ mimeType: "image/svg+xml" }));
  assert.equal(wrongType.body.detail, "unsupported_image_type");

  const malformed = await gateway.analyze(request({ imageBase64: "%%%=" }));
  assert.equal(malformed.body.detail, "invalid_image_payload");

  const mismatched = await gateway.analyze(request({
    mimeType: "image/png",
    imageBase64: tinyImage
  }));
  assert.equal(mismatched.body.detail, "image_content_type_mismatch");

  const tooLarge = await gateway.analyze(request({ imageBase64: Buffer.alloc(5 * 1024 * 1024 + 1).toString("base64") }));
  assert.equal(tooLarge.body.detail, "image_payload_out_of_bounds");
});

test("image gateway passes authenticated bounded bytes to provider and never claims storage", async () => {
  let providerInput;
  const gateway = createAivoImageGateway({
    authenticate: async () => ({ userId: "user-photo" }),
    provider: {
      providerId: "test-vision",
      analyzeImage: async (input) => { providerInput = input; return { description: "A test image." }; }
    }
  });
  const result = await gateway.analyze(request());
  assert.equal(result.status, 200);
  assert.equal(result.body.description, "A test image.");
  assert.equal(result.body.provider, "test-vision");
  assert.equal(result.body.stored, false);
  assert.equal(providerInput.userId, "user-photo");
  assert.equal(providerInput.mimeType, "image/jpeg");
  assert.deepEqual(providerInput.imageBytes, Buffer.from(tinyImage, "base64"));
  assert.equal(providerInput.prompt, "Describe this test image.");
});

test("image gateway enforces per-user limits and maps timeout/provider failures safely", async () => {
  let now = 1_000_000;
  const limited = createAivoImageGateway({
    authenticate: async () => ({ userId: "limited-user" }),
    provider: { analyzeImage: async () => ({ description: "ok" }) },
    maxRequestsPerMinute: 1,
    clock: () => now
  });
  assert.equal((await limited.analyze(request())).status, 200);
  assert.equal((await limited.analyze(request())).status, 429);
  now += 60_001;
  assert.equal((await limited.analyze(request())).status, 200);

  const timed = createAivoImageGateway({
    authenticate: async () => ({ userId: "timeout-user" }),
    provider: { analyzeImage: async () => new Promise(() => {}) },
    timeoutMs: 100
  });
  assert.equal((await timed.analyze(request())).body.error, "provider_timeout");

  const failed = createAivoImageGateway({
    authenticate: async () => ({ userId: "failed-user" }),
    provider: { analyzeImage: async () => { throw new Error("private provider credential"); } }
  });
  const failure = await failed.analyze(request());
  assert.equal(failure.status, 502);
  assert.equal(JSON.stringify(failure.body).includes("private provider"), false);
});


test("image gateway bounds tracked principals and recovers expired rate-limit entries", async () => {
  let now = 2_000_000;
  const gateway = createAivoImageGateway({
    authenticate: async (authorization) => ({ userId: authorization }),
    provider: { analyzeImage: async () => ({ description: "ok" }) },
    maxTrackedUsers: 1,
    clock: () => now
  });
  assert.equal((await gateway.analyze(request())).status, 200);
  const secondUser = await gateway.analyze({ ...request(), authorization: "second-user" });
  assert.equal(secondUser.status, 503);
  assert.equal(secondUser.body.error, "rate_limit_capacity_exceeded");
  now += 60_001;
  assert.equal((await gateway.analyze({ ...request(), authorization: "second-user" })).status, 200);
});
