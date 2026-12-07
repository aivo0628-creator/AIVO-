const copy = {
  en: { eyebrow: "YOUR AI WORKSPACE", description: "AIVO platform foundation is ready for connected services.", micLabel: "MICROPHONE", micOff: "OFF", notice: "Assistant services are not connected yet. No audio is being captured." },
  ur: { eyebrow: "آپ کا اے آئی ورک اسپیس", description: "AIVO پلیٹ فارم کی بنیاد منسلک سروسز کے لیے تیار ہے۔", micLabel: "مائیکروفون", micOff: "بند", notice: "اسسٹنٹ سروسز ابھی منسلک نہیں ہیں۔ کوئی آڈیو ریکارڈ نہیں ہو رہی۔" },
  hi: { eyebrow: "आपका AI वर्कस्पेस", description: "AIVO प्लेटफ़ॉर्म की बुनियाद कनेक्टेड सेवाओं के लिए तैयार है।", micLabel: "माइक्रोफ़ोन", micOff: "बंद", notice: "असिस्टेंट सेवाएँ अभी कनेक्ट नहीं हैं। कोई ऑडियो रिकॉर्ड नहीं हो रही है।" }
};

function setLanguage(language) {
  const selected = copy[language] ? language : "en";
  document.documentElement.lang = selected;
  document.documentElement.dir = selected === "ur" ? "rtl" : "ltr";
  document.querySelectorAll("[data-copy]").forEach((element) => {
    const key = element.dataset.copy;
    element.textContent = copy[selected][key];
  });
  document.querySelectorAll("[data-language]").forEach((button) => {
    button.setAttribute("aria-pressed", String(button.dataset.language === selected));
  });
}

document.querySelectorAll("[data-language]").forEach((button) => {
  button.addEventListener("click", () => setLanguage(button.dataset.language));
});
