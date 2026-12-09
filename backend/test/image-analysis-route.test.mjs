import test from "node:test";
import assert from "node:assert/strict";
import { createServer } from "../src/server.mjs";

async function withServer(run, options = {}) {
  const server = createServer(options);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const address = server.address();
  try {
    await run(`http://127.0.0.1:${address.port}`);
  } finally {
    await new Promise((resolve, reject) => server.close((error) => error ? reject(error) : resolve()));
  }
}

const body = {
  consent: true,
  mimeType: "image/jpeg",
  imageBase64: Buffer.from([0xff, 0xd8, 0xff, 0xd9]).toString("base64"),
  prompt: "Describe this image."
};

test("image-analysis route truthfully reports missing multimodal configuration", async () => {
  await withServer(async (baseUrl) => {
    const response = await fetch(`${baseUrl}/api/v1/images/analyze`, {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify(body)
    });
    assert.equal(response.status, 503);
    assert.deepEqual(await response.json(), { error: "image_analysis_runtime_not_configured" });
  });
});

test("image-analysis route forwards authorization and image body to configured gateway", async () => {
  let received;
  const imageGateway = {
    analyze: async (input) => {
      received = input;
      return { status: 200, body: { description: "A small test image.", stored: false } };
    }
  };
  await withServer(async (baseUrl) => {
    const response = await fetch(`${baseUrl}/api/v1/images/analyze`, {
      method: "POST",
      headers: { "content-type": "application/json", authorization: "Bearer user-image-token" },
      body: JSON.stringify(body)
    });
    assert.equal(response.status, 200);
    assert.equal((await response.json()).stored, false);
    assert.equal(received.authorization, "Bearer user-image-token");
    assert.deepEqual(received.body, body);
  }, { imageGateway });
});

test("image-analysis route enforces method, content type, and protected CORS", async () => {
  await withServer(async (baseUrl) => {
    const wrongMethod = await fetch(`${baseUrl}/api/v1/images/analyze`);
    assert.equal(wrongMethod.status, 405);

    const wrongType = await fetch(`${baseUrl}/api/v1/images/analyze`, {
      method: "POST",
      body: JSON.stringify(body)
    });
    assert.equal(wrongType.status, 415);

    const preflight = await fetch(`${baseUrl}/api/v1/images/analyze`, {
      method: "OPTIONS",
      headers: {
        origin: "https://app.aivo.example",
        "access-control-request-method": "POST",
        "access-control-request-headers": "authorization,content-type"
      }
    });
    assert.equal(preflight.status, 204);
    assert.equal(preflight.headers.get("access-control-allow-methods"), "POST, OPTIONS");
  }, { webOrigins: "https://app.aivo.example", imageGateway: { analyze: async () => ({ status: 200, body: {} }) } });
});
