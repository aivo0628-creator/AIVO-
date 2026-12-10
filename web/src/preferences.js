export const AIVO_PREFERENCES_KEY = "aivo.preferences.v1";

const defaults = Object.freeze({ persona: "male", theme: "dark", textScale: 100 });

function safeStorage() {
  try {
    return globalThis.localStorage;
  } catch {
    return null;
  }
}

export function readAivoPreferences(storage = safeStorage()) {
  if (!storage) return { ...defaults };
  try {
    const value = JSON.parse(storage.getItem(AIVO_PREFERENCES_KEY) ?? "null");
    return {
      persona: value?.persona === "female" ? "female" : "male",
      theme: value?.theme === "light" ? "light" : "dark",
      textScale: [100, 115, 130].includes(Number(value?.textScale)) ? Number(value.textScale) : 100
    };
  } catch {
    return { ...defaults };
  }
}

export function writeAivoPreferences(preferences, storage = safeStorage()) {
  if (!storage) return false;
  const safeValue = {
    persona: preferences?.persona === "female" ? "female" : "male",
    theme: preferences?.theme === "light" ? "light" : "dark",
    textScale: [100, 115, 130].includes(Number(preferences?.textScale)) ? Number(preferences.textScale) : 100
  };
  try {
    storage.setItem(AIVO_PREFERENCES_KEY, JSON.stringify(safeValue));
    return true;
  } catch {
    return false;
  }
}
