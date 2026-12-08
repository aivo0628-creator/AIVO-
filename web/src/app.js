import { fetchAivoStatus } from "./api-client.js";

const copy = {
  en: {
    eyebrow: "YOUR AI WORKSPACE",
    description: "AIVO platform foundation is ready for connected services.",
    micLabel: "MICROPHONE",
    micOff: "OFF",
    notice: "Assistant services are not connected yet. No audio is being captured.",
    backendChecking: "Checking AIVO backend…",
    backendNotConfigured: "Backend not configured.",
    backendConnected: "AIVO backend connected",
    backendUnavailable: "AIVO backend unavailable."
  },
  ur: {
    eyebrow: "آپ کا اے آئی ورک اسپیس",
    description: "AIVO پلیٹ فارم کی بنیاد منسلک سروسز کے لیے تیار ہے۔",
    micLabel: "مائیکروفون",
    micOff: "بند",
    notice: "اسسٹنٹ سروسز ابھی منسلک نہیں ہیں۔ کوئی آڈیو ریکارڈ نہیں ہو رہی۔",
    backendChecking: "AIVO بیک اینڈ چیک ہو رہا ہے…",
    backendNotConfigured: "بیک اینڈ کنفیگر نہیں ہے۔",
    backendConnected: "AIVO بیک اینڈ منسلک ہے",
    backendUnavailable: "AIVO بیک اینڈ دستیاب نہیں۔"
  },
  hi: {
    eyebrow: "आपका AI वर्कस्पेस",
    description: "AIVO प्लेटफ़ॉर्म की बुनियाद कनेक्टेड सेवाओं के लिए तैयार है।",
    micLabel: "माइक्रोफ़ोन",
    micOff: "बंद",
    notice: "असिस्टेंट सेवाएँ अभी कनेक्ट नहीं हैं। कोई ऑडियो रिकॉर्ड नहीं हो रही है।",
    backendChecking: "AIVO बैकएंड जाँचा जा रहा है…",
    backendNotConfigured: "बैकएंड कॉन्फ़िगर नहीं है।",
    backendConnected: "AIVO बैकएंड जुड़ा हुआ है",
    backendUnavailable: "AIVO बैकएंड उपलब्ध नहीं है।"
  }
};

let selectedLanguage = "en";
let backendState = { state: "not_configured" };

function renderBackendStatus() {
  const translations = copy[selectedLanguage];
  const element = document.querySelector("#backend-status");
  if (!element) return;

  if (backendState.state === "checking") {
    element.textContent = translations.backendChecking;
  } else if (backendState.state === "connected") {
    element.textContent = `${translations.backendConnected} · Assistant: ${backendState.assistantRuntime} · Auth: ${backendState.authentication}`;
  } else if (backendState.state === "not_configured") {
    element.textContent = translations.backendNotConfigured;
  } else {
    element.textContent = translations.backendUnavailable;
  }
}

function setLanguage(language) {
  selectedLanguage = copy[language] ? language : "en";
  document.documentElement.lang = selectedLanguage;
  document.documentElement.dir = selectedLanguage === "ur" ? "rtl" : "ltr";
  document.querySelectorAll("[data-copy]").forEach((element) => {
    const key = element.dataset.copy;
    element.textContent = copy[selectedLanguage][key];
  });
  document.querySelectorAll("[data-language]").forEach((button) => {
    button.setAttribute("aria-pressed", String(button.dataset.language === selectedLanguage));
  });
  renderBackendStatus();
}

async function refreshBackendStatus() {
  backendState = { state: "checking" };
  renderBackendStatus();

  const baseUrl = document.querySelector('meta[name="aivo-api-base-url"]')?.content ?? "";
  const localHost = ["localhost", "127.0.0.1", "::1"].includes(location.hostname);
  backendState = await fetchAivoStatus(baseUrl, { allowLoopbackHttp: localHost });
  renderBackendStatus();
}

document.querySelectorAll("[data-language]").forEach((button) => {
  button.addEventListener("click", () => setLanguage(button.dataset.language));
});

setLanguage("en");
refreshBackendStatus();
