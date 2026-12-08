/**
 * IndexedDB vault for WebEncryptedConversationHistoryStore.
 * AES-GCM CryptoKey objects are stored as non-extractable structured-clone values;
 * conversation records contain only IV and ciphertext.
 */
export class IndexedDbHistoryVault {
  constructor({ indexedDBImpl = globalThis.indexedDB, databaseName = "aivo-secure-history" } = {}) {
    if (!indexedDBImpl || typeof indexedDBImpl.open !== "function") {
      throw new TypeError("IndexedDB is required for persistent encrypted conversation history.");
    }
    this.indexedDB = indexedDBImpl;
    this.databaseName = databaseName;
    this.databasePromise = null;
  }

  async getKey(id) {
    return this.#request("keys", "readonly", store => store.get(id));
  }

  async putKey(id, key) {
    return this.#request("keys", "readwrite", store => store.add(key, id));
  }

  async getRecord(id) {
    return this.#request("records", "readonly", store => store.get(id));
  }

  async putRecord(id, record) {
    return this.#request("records", "readwrite", store => store.put(record, id));
  }

  async deleteRecord(id) {
    const database = await this.#open();
    await new Promise((resolve, reject) => {
      const transaction = database.transaction(["keys", "records"], "readwrite");
      transaction.objectStore("records").delete(id);
      transaction.objectStore("keys").delete(id);
      transaction.oncomplete = () => resolve();
      transaction.onerror = () => reject(transaction.error ?? new Error("IndexedDB delete failed."));
      transaction.onabort = () => reject(transaction.error ?? new Error("IndexedDB delete was aborted."));
    });
  }

  async #request(storeName, mode, createRequest) {
    const database = await this.#open();
    return new Promise((resolve, reject) => {
      const transaction = database.transaction(storeName, mode);
      const request = createRequest(transaction.objectStore(storeName));
      let result;
      request.onsuccess = () => { result = request.result; };
      request.onerror = () => reject(request.error ?? new Error("IndexedDB request failed."));
      transaction.oncomplete = () => resolve(result);
      transaction.onerror = () => reject(transaction.error ?? new Error("IndexedDB transaction failed."));
      transaction.onabort = () => reject(transaction.error ?? new Error("IndexedDB transaction was aborted."));
    });
  }

  #open() {
    if (!this.databasePromise) {
      this.databasePromise = new Promise((resolve, reject) => {
        const request = this.indexedDB.open(this.databaseName, 1);
        request.onupgradeneeded = () => {
          const database = request.result;
          if (!database.objectStoreNames.contains("keys")) database.createObjectStore("keys");
          if (!database.objectStoreNames.contains("records")) database.createObjectStore("records");
        };
        request.onsuccess = () => resolve(request.result);
        request.onerror = () => reject(request.error ?? new Error("Unable to open encrypted-history database."));
        request.onblocked = () => reject(new Error("Encrypted-history database upgrade is blocked by another tab."));
      });
    }
    return this.databasePromise;
  }
}
