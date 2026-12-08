const MAX_CONVERSATIONS = 500;
const MAX_MESSAGES_PER_CONVERSATION = 10_000;
const MAX_ACCOUNT_PAYLOAD_BYTES = 10 * 1024 * 1024;
const encoder = new TextEncoder();
const decoder = new TextDecoder("utf-8", { fatal: true });

/**
 * Browser conversation history protected with a non-extractable AES-GCM key.
 * The vault adapter must persist CryptoKey values with IndexedDB structured clone
 * and ciphertext records in a separate object store.
 */
export class WebEncryptedConversationHistoryStore {
  constructor({ vault, cryptoImpl = globalThis.crypto } = {}) {
    if (!vault || typeof vault.getKey !== "function" || typeof vault.putKey !== "function"
      || typeof vault.getRecord !== "function" || typeof vault.putRecord !== "function"
      || typeof vault.deleteRecord !== "function") {
      throw new TypeError("A persistent encrypted-history vault adapter is required.");
    }
    if (!cryptoImpl?.subtle || typeof cryptoImpl.getRandomValues !== "function") {
      throw new TypeError("WebCrypto AES-GCM support is required.");
    }
    this.vault = vault;
    this.crypto = cryptoImpl;
  }

  async list(accountId, limit = 50) {
    if (!Number.isInteger(limit) || limit < 1 || limit > 200) throw new RangeError("List limit must be between 1 and 200.");
    return (await this.#read(accountId)).conversations
      .sort((a, b) => b.summary.updatedAtEpochMillis - a.summary.updatedAtEpochMillis)
      .slice(0, limit)
      .map(item => item.summary);
  }

  async find(accountId, conversationId) {
    validateId(conversationId, "conversationId");
    const record = (await this.#read(accountId)).conversations.find(item => item.summary.id === conversationId);
    return record?.messages ?? [];
  }

  async search(accountId, query, limit = 50) {
    if (!Number.isInteger(limit) || limit < 1 || limit > 200) throw new RangeError("Search limit must be between 1 and 200.");
    const needle = String(query ?? "").trim().toLocaleLowerCase();
    if (!needle) return [];
    return (await this.#read(accountId)).conversations
      .filter(item => item.summary.title.toLocaleLowerCase().includes(needle)
        || item.messages.some(message => message.content.toLocaleLowerCase().includes(needle)))
      .sort((a, b) => b.summary.updatedAtEpochMillis - a.summary.updatedAtEpochMillis)
      .slice(0, limit)
      .map(item => item.summary);
  }

  async save(accountId, summary, messages) {
    validateId(accountId, "accountId");
    validateSummary(summary);
    if (!Array.isArray(messages) || messages.length > MAX_MESSAGES_PER_CONVERSATION) {
      throw new RangeError("Conversation exceeds the local history message limit.");
    }
    if (summary.messageCount !== messages.length) {
      throw new TypeError("Summary message count must match stored messages.");
    }
    const ids = new Set();
    for (const message of messages) {
      validateMessage(message);
      if (ids.has(message.id)) throw new TypeError("Message IDs must be unique within a conversation.");
      ids.add(message.id);
    }

    const history = await this.#read(accountId);
    const exists = history.conversations.some(item => item.summary.id === summary.id);
    if (!exists && history.conversations.length >= MAX_CONVERSATIONS) {
      throw new RangeError("Account has reached the local conversation limit; delete a conversation before adding another.");
    }
    history.conversations = history.conversations
      .filter(item => item.summary.id !== summary.id)
      .concat([{ summary, messages: [...messages] }])
      .sort((a, b) => b.summary.updatedAtEpochMillis - a.summary.updatedAtEpochMillis);
    await this.#write(accountId, history);
  }

  async delete(accountId, conversationId) {
    validateId(conversationId, "conversationId");
    const history = await this.#read(accountId);
    const remaining = history.conversations.filter(item => item.summary.id !== conversationId);
    if (remaining.length !== history.conversations.length) {
      if (remaining.length === 0) await this.vault.deleteRecord(await this.#recordKey(accountId));
      else {
        history.conversations = remaining;
        await this.#write(accountId, history);
      }
    }
  }

  async export(accountId, conversationId) {
    validateId(conversationId, "conversationId");
    const record = (await this.#read(accountId)).conversations.find(item => item.summary.id === conversationId);
    if (!record) throw new Error("Conversation was not found for this account.");
    return JSON.stringify(record);
  }

  async #recordKey(accountId) {
    validateId(accountId, "accountId");
    const digest = new Uint8Array(await this.crypto.subtle.digest("SHA-256", encoder.encode(accountId)));
    return "aivo-history-" + [...digest.slice(0, 16)].map(byte => byte.toString(16).padStart(2, "0")).join("");
  }

  async #getOrCreateKey(recordKey) {
    let key = await this.vault.getKey(recordKey);
    if (key) return key;
    key = await this.crypto.subtle.generateKey({ name: "AES-GCM", length: 256 }, false, ["encrypt", "decrypt"]);
    try {
      await this.vault.putKey(recordKey, key);
      return key;
    } catch (error) {
      const concurrentKey = await this.vault.getKey(recordKey);
      if (concurrentKey) return concurrentKey;
      throw error;
    }
  }

  async #read(accountId) {
    const recordKey = await this.#recordKey(accountId);
    const stored = await this.vault.getRecord(recordKey);
    if (!stored) return { conversations: [] };
    try {
      const key = await this.vault.getKey(recordKey);
      if (!key) throw new Error("Encrypted-history key is missing.");
      const plaintext = await this.crypto.subtle.decrypt(
        { name: "AES-GCM", iv: stored.iv },
        key,
        stored.ciphertext
      );
      try {
        const history = JSON.parse(decoder.decode(plaintext));
        if (!history || !Array.isArray(history.conversations)) throw new TypeError("Invalid encrypted history structure.");
        return history;
      } finally {
        new Uint8Array(plaintext).fill(0);
      }
    } catch (error) {
      throw new Error("Encrypted conversation history could not be authenticated or decoded.", { cause: error });
    }
  }

  async #write(accountId, history) {
    const recordKey = await this.#recordKey(accountId);
    const plaintext = encoder.encode(JSON.stringify(history));
    try {
      if (plaintext.byteLength > MAX_ACCOUNT_PAYLOAD_BYTES) {
        throw new RangeError("Account history exceeds the encrypted local storage size limit.");
      }
      const iv = this.crypto.getRandomValues(new Uint8Array(12));
      const key = await this.#getOrCreateKey(recordKey);
      const ciphertext = await this.crypto.subtle.encrypt({ name: "AES-GCM", iv }, key, plaintext);
      await this.vault.putRecord(recordKey, { iv, ciphertext });
    } finally {
      plaintext.fill(0);
    }
    plaintext.fill(0);
  }
}

function validateId(value, name) {
  if (typeof value !== "string" || !value.trim() || value.length > 256) {
    throw new TypeError(name + " must contain between 1 and 256 characters.");
  }
}

function validateSummary(summary) {
  if (!summary || typeof summary !== "object") throw new TypeError("Conversation summary is required.");
  validateId(summary.id, "summary.id");
  if (typeof summary.title !== "string" || !summary.title.trim()) throw new TypeError("Conversation title is required.");
  if (!Number.isSafeInteger(summary.createdAtEpochMillis) || summary.createdAtEpochMillis < 0
    || !Number.isSafeInteger(summary.updatedAtEpochMillis)
    || summary.updatedAtEpochMillis < summary.createdAtEpochMillis
    || !Number.isInteger(summary.messageCount) || summary.messageCount < 0) {
    throw new TypeError("Conversation summary metadata is invalid.");
  }
}

function validateMessage(message) {
  if (!message || typeof message !== "object") throw new TypeError("Message is required.");
  validateId(message.id, "message.id");
  if (typeof message.content !== "string" || !message.content.trim()) throw new TypeError("Message content is required.");
  if (!Number.isSafeInteger(message.createdAtEpochMillis) || message.createdAtEpochMillis < 0) {
    throw new TypeError("Message timestamp is invalid.");
  }
  if (typeof message.role !== "string" || !["USER", "ASSISTANT", "SYSTEM"].includes(message.role)) {
    throw new TypeError("Message role is invalid.");
  }
  if (typeof message.locale !== "string" || !["en", "ur", "hi"].includes(message.locale)) {
    throw new TypeError("Message locale is invalid.");
  }
}
