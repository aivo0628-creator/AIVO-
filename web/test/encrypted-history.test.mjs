import test from "node:test";
import assert from "node:assert/strict";
import { webcrypto } from "node:crypto";
import { WebEncryptedConversationHistoryStore } from "../src/encrypted-history.js";

class MemoryVault {
  keys = new Map();
  records = new Map();
  async getKey(id) { return this.keys.get(id) ?? null; }
  async putKey(id, key) { this.keys.set(id, key); }
  async getRecord(id) { return this.records.get(id) ?? null; }
  async putRecord(id, value) { this.records.set(id, value); }
  async deleteRecord(id) { this.records.delete(id); this.keys.delete(id); }
}

const makeStore = vault => new WebEncryptedConversationHistoryStore({ vault, cryptoImpl: webcrypto });
const makeSummary = (id, messageCount = 1) => ({
  id, title: "Private title " + id, createdAtEpochMillis: 100,
  updatedAtEpochMillis: 200, status: "ACTIVE", messageCount
});
const makeMessage = id => ({
  id, role: "USER", content: "private message " + id,
  createdAtEpochMillis: 150, locale: "en", attachments: []
});

test("encrypts browser history at rest and isolates account data", async () => {
  const vault = new MemoryVault();
  const store = makeStore(vault);
  const accountA = "account-a-" + crypto.randomUUID();
  const accountB = "account-b-" + crypto.randomUUID();
  const conversationId = "conversation-" + crypto.randomUUID();
  const message = makeMessage(crypto.randomUUID());
  const summary = makeSummary(conversationId);

  await store.save(accountA, summary, [message]);

  assert.deepEqual(await store.list(accountA), [summary]);
  assert.deepEqual(await store.find(accountA, conversationId), [message]);
  assert.deepEqual(await store.list(accountB), []);
  assert.deepEqual(await store.find(accountB, conversationId), []);
  assert.equal((await store.search(accountA, message.content)).length, 1);
  assert.match(await store.export(accountA, conversationId), /private message/);

  assert.equal(vault.records.size, 1);
  assert.equal(vault.keys.size, 1);
  const record = [...vault.records.values()][0];
  const ciphertextText = new TextDecoder().decode(record.ciphertext);
  assert.equal(ciphertextText.includes(message.content), false);
  assert.equal(ciphertextText.includes(summary.title), false);
  assert.equal(vault.keys.values().next().value.extractable, false);
});

test("rejects inconsistent summary counts without overwriting saved history", async () => {
  const vault = new MemoryVault();
  const store = makeStore(vault);
  const account = "account-" + crypto.randomUUID();
  const id = "conversation-" + crypto.randomUUID();
  const summary = makeSummary(id);
  const message = makeMessage(crypto.randomUUID());

  await store.save(account, summary, [message]);
  await assert.rejects(
    store.save(account, { ...summary, messageCount: 2 }, [message]),
    /message count must match/
  );
  assert.deepEqual(await store.find(account, id), [message]);
});

test("detects ciphertext tampering and deletes the per-account key with final conversation", async () => {
  const vault = new MemoryVault();
  const store = makeStore(vault);
  const account = "account-" + crypto.randomUUID();
  const id = "conversation-" + crypto.randomUUID();
  await store.save(account, makeSummary(id), [makeMessage(crypto.randomUUID())]);

  const [recordKey, record] = [...vault.records.entries()][0];
  const altered = new Uint8Array(record.ciphertext);
  altered[0] ^= 0xff;
  await vault.putRecord(recordKey, { ...record, ciphertext: altered });
  await assert.rejects(store.list(account), /could not be authenticated/);

  // Restore the valid record through a fresh store and exercise full deletion.
  const cleanVault = new MemoryVault();
  const cleanStore = makeStore(cleanVault);
  await cleanStore.save(account, makeSummary(id), [makeMessage("delete-me")]);
  await cleanStore.delete(account, id);
  assert.equal(cleanVault.records.size, 0);
  assert.equal(cleanVault.keys.size, 0);
});

test("rejects invalid roles and unbounded search/list limits", async () => {
  const store = makeStore(new MemoryVault());
  const id = "conversation-" + crypto.randomUUID();
  await assert.rejects(
    store.save("account", makeSummary(id), [{ ...makeMessage("m"), role: "ROOT" }]),
    /Message role is invalid/
  );
  await assert.rejects(store.list("account", 201), /List limit/);
  await assert.rejects(store.search("account", "needle", 0), /Search limit/);
});
