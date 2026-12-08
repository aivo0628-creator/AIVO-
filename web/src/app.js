import { fetchAivoStatus } from "./api-client.js";
import { readAivoPreferences, writeAivoPreferences } from "./preferences.js";

const copy = {
  en: {
    eyebrow:"YOUR AI WORKSPACE",description:"AIVO platform foundation is ready for connected services.",micLabel:"MICROPHONE",micOff:"OFF",notice:"Assistant services are not connected yet. No audio is being captured.",backendChecking:"Checking AIVO backend…",backendNotConfigured:"Backend not configured.",backendConnected:"AIVO backend connected",backendUnavailable:"AIVO backend unavailable.",
    setupEyebrow:"GETTING STARTED",setupTitle:"Before you begin",setupIntro:"A short guide to AIVO permissions, privacy and device pairing.",permissionTitle:"Permissions",permissionBody:"AIVO asks for access only when a feature needs it. Microphone access stays OFF until you explicitly start it.",accountTitle:"Accounts",accountBody:"Sign-in providers will appear when account services are implemented. No account is connected in this build.",privacyTitle:"AI processing & privacy",privacyBody:"AI requests require a configured service. Do not enter secrets here; provider credentials belong on the secured backend.",pairTitle:"Phone-to-PC pairing",pairBody:"Device pairing is not available yet. Pairing will require an explicit, authenticated approval on both devices.",personaEyebrow:"ASSISTANT APPEARANCE",personaTitle:"Choose a persona preference",personaBody:"This saves a local display preference only. Realistic animated character artwork and lip-sync are not available yet.",malePersona:"Male",femalePersona:"Female",themeLight:"Light theme",themeDark:"Dark theme",personaMale:"Preference: Male",personaFemale:"Preference: Female"
  },
  ur: {
    eyebrow:"آپ کا اے آئی ورک اسپیس",description:"AIVO پلیٹ فارم کی بنیاد منسلک سروسز کے لیے تیار ہے۔",micLabel:"مائیکروفون",micOff:"بند",notice:"اسسٹنٹ سروسز ابھی منسلک نہیں ہیں۔ کوئی آڈیو ریکارڈ نہیں ہو رہی۔",backendChecking:"AIVO بیک اینڈ چیک ہو رہا ہے…",backendNotConfigured:"بیک اینڈ کنفیگر نہیں ہے۔",backendConnected:"AIVO بیک اینڈ منسلک ہے",backendUnavailable:"AIVO بیک اینڈ دستیاب نہیں۔",
    setupEyebrow:"شروعات",setupTitle:"شروع کرنے سے پہلے",setupIntro:"اجازتوں، رازداری اور ڈیوائس جوڑنے کے بارے میں مختصر رہنمائی۔",permissionTitle:"اجازتیں",permissionBody:"AIVO صرف ضرورت کے وقت اجازت مانگے گا۔ مائیکروفون آپ کی واضح اجازت تک بند رہے گا۔",accountTitle:"اکاؤنٹس",accountBody:"اکاؤنٹ سروس تیار ہونے پر سائن اِن کے طریقے دکھائے جائیں گے۔ اس بلڈ میں کوئی اکاؤنٹ منسلک نہیں۔",privacyTitle:"AI پراسیسنگ اور رازداری",privacyBody:"AI درخواست کے لیے کنفیگر شدہ سروس ضروری ہے۔ یہاں خفیہ معلومات نہ ڈالیں؛ اسناد محفوظ بیک اینڈ پر رہیں گی۔",pairTitle:"فون سے پی سی کنکشن",pairBody:"ڈیوائس پیئرنگ ابھی دستیاب نہیں۔ دونوں ڈیوائسز پر واضح اور تصدیق شدہ منظوری ضروری ہوگی۔",personaEyebrow:"اسسٹنٹ کی ظاہری شکل",personaTitle:"اسسٹنٹ کی پسند منتخب کریں",personaBody:"یہ صرف مقامی ڈسپلے کی پسند محفوظ کرتا ہے۔ حقیقت سے قریب متحرک کردار اور لپ سنک ابھی دستیاب نہیں۔",malePersona:"مرد",femalePersona:"خاتون",themeLight:"لائٹ تھیم",themeDark:"ڈارک تھیم",personaMale:"پسند: مرد",personaFemale:"پسند: خاتون"
  },
  hi: {
    eyebrow:"आपका AI वर्कस्पेस",description:"AIVO प्लेटफ़ॉर्म की बुनियाद कनेक्टेड सेवाओं के लिए तैयार है।",micLabel:"माइक्रोफ़ोन",micOff:"बंद",notice:"असिस्टेंट सेवाएँ अभी कनेक्ट नहीं हैं। कोई ऑडियो रिकॉर्ड नहीं हो रही है।",backendChecking:"AIVO बैकएंड जाँचा जा रहा है…",backendNotConfigured:"बैकएंड कॉन्फ़िगर नहीं है।",backendConnected:"AIVO बैकएंड जुड़ा हुआ है",backendUnavailable:"AIVO बैकएंड उपलब्ध नहीं है।",
    setupEyebrow:"शुरुआत करें",setupTitle:"शुरू करने से पहले",setupIntro:"अनुमतियों, गोपनीयता और डिवाइस पेयरिंग की संक्षिप्त जानकारी।",permissionTitle:"अनुमतियाँ",permissionBody:"AIVO केवल सुविधा की ज़रूरत पर अनुमति माँगेगा। आपकी स्पष्ट शुरुआत तक माइक्रोफ़ोन बंद रहेगा।",accountTitle:"अकाउंट",accountBody:"अकाउंट सेवाएँ लागू होने पर साइन-इन विकल्प दिखेंगे। इस बिल्ड में कोई अकाउंट जुड़ा नहीं है।",privacyTitle:"AI प्रोसेसिंग और गोपनीयता",privacyBody:"AI अनुरोध के लिए कॉन्फ़िगर सेवा चाहिए। यहाँ सीक्रेट न डालें; क्रेडेंशियल सुरक्षित बैकएंड पर रहेंगे।",pairTitle:"फ़ोन से PC पेयरिंग",pairBody:"डिवाइस पेयरिंग अभी उपलब्ध नहीं है। दोनों डिवाइस पर स्पष्ट, प्रमाणित अनुमति ज़रूरी होगी।",personaEyebrow:"असिस्टेंट का रूप",personaTitle:"पसंदीदा रूप चुनें",personaBody:"यह केवल स्थानीय डिस्प्ले पसंद सहेजता है। वास्तविक एनिमेटेड किरदार और लिप-सिंक अभी उपलब्ध नहीं हैं।",malePersona:"पुरुष",femalePersona:"महिला",themeLight:"लाइट थीम",themeDark:"डार्क थीम",personaMale:"पसंद: पुरुष",personaFemale:"पसंद: महिला"
  }
};

let selectedLanguage="en";
let backendState={state:"not_configured"};
const savedPreferences=readAivoPreferences();
let selectedPersona=savedPreferences.persona;
let lightTheme=savedPreferences.theme==="light";

function renderBackendStatus(){
  const t=copy[selectedLanguage], element=document.querySelector("#backend-status");
  if(!element)return;
  if(backendState.state==="checking")element.textContent=t.backendChecking;
  else if(backendState.state==="connected")element.textContent=`${t.backendConnected} · Assistant: ${backendState.assistantRuntime} · Auth: ${backendState.authentication}`;
  else if(backendState.state==="not_configured")element.textContent=t.backendNotConfigured;
  else element.textContent=t.backendUnavailable;
}
function renderPreferences(){
  const t=copy[selectedLanguage];
  document.documentElement.dataset.theme=lightTheme?"light":"dark";
  document.querySelector("#persona-status").textContent=selectedPersona==="male"?t.personaMale:t.personaFemale;
  document.querySelectorAll("[data-persona]").forEach(b=>b.setAttribute("aria-pressed",String(b.dataset.persona===selectedPersona)));
  const themeButton=document.querySelector("#theme-toggle");
  themeButton.textContent=lightTheme?t.themeDark:t.themeLight;
  themeButton.setAttribute("aria-pressed",String(lightTheme));
}
function setLanguage(language){
  selectedLanguage=copy[language]?language:"en";
  document.documentElement.lang=selectedLanguage;
  document.documentElement.dir=selectedLanguage==="ur"?"rtl":"ltr";
  document.querySelectorAll("[data-copy]").forEach(element=>{const key=element.dataset.copy;if(copy[selectedLanguage][key])element.textContent=copy[selectedLanguage][key];});
  document.querySelectorAll("[data-language]").forEach(button=>button.setAttribute("aria-pressed",String(button.dataset.language===selectedLanguage)));
  renderBackendStatus();renderPreferences();
}
async function refreshBackendStatus(){
  backendState={state:"checking"};renderBackendStatus();
  const baseUrl=document.querySelector('meta[name="aivo-api-base-url"]')?.content??"";
  const localHost=["localhost","127.0.0.1","::1"].includes(location.hostname);
  backendState=await fetchAivoStatus(baseUrl,{allowLoopbackHttp:localHost});renderBackendStatus();
}
document.querySelectorAll("[data-language]").forEach(button=>button.addEventListener("click",()=>setLanguage(button.dataset.language)));
document.querySelectorAll("[data-persona]").forEach(button=>button.addEventListener("click",()=>{selectedPersona=button.dataset.persona;renderPreferences();}));
document.querySelector("#theme-toggle").addEventListener("click",()=>{lightTheme=!lightTheme;writeAivoPreferences({persona:selectedPersona,theme:lightTheme?"light":"dark"});renderPreferences();});
setLanguage("en");refreshBackendStatus();