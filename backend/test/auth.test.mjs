import test from "node:test";
import assert from "node:assert/strict";
import { hasValidBearerToken } from "../src/auth.mjs";

const TOKEN = "aivo-test-service-token-0123456789abcdef";

test("accepts an exact bearer token", () => {
  assert.equal(hasValidBearerToken({ headers: { authorization: `Bearer ${TOKEN}` } }, TOKEN), true);
});

test("rejects missing authorization", () => {
  assert.equal(hasValidBearerToken({ headers: {} }, TOKEN), false);
});

test("rejects a wrong token", () => {
  assert.equal(hasValidBearerToken({ headers: { authorization: "Bearer wrong-token" } }, TOKEN), false);
});

test("rejects a weak configured token", () => {
  assert.equal(hasValidBearerToken({ headers: { authorization: "Bearer short" } }, "short"), false);
});

test("rejects non-bearer authorization schemes", () => {
  assert.equal(hasValidBearerToken({ headers: { authorization: `Basic ${TOKEN}` } }, TOKEN), false);
});
