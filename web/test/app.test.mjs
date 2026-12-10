import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";

test("web shell keeps microphone OFF and does not request audio permission", async () => {
  const html=await readFile(new URL("../index.html",import.meta.url),"utf8");
  const script=await readFile(new URL("../src/app.js",import.meta.url),"utf8");
  assert.match(html,/data-copy="micOff">OFF</);
  assert.doesNotMatch(script,/getUserMedia|MediaRecorder|webkitSpeechRecognition/);
});
test("web shell supports Urdu RTL and Hindi",async()=>{
  const script=await readFile(new URL("../src/app.js",import.meta.url),"utf8");
  assert.match(script,/ur:/);assert.match(script,/hi:/);assert.match(script,/selectedLanguage==="ur"\?"rtl":"ltr"/);
});
test("onboarding explains permissions, accounts, privacy and phone-to-PC pairing",async()=>{
  const html=await readFile(new URL("../index.html",import.meta.url),"utf8");
  for(const key of ["permissionBody","accountBody","privacyBody","pairBody"])assert.match(html,new RegExp(`data-copy="${key}"`));
});
test("persona preference and light/dark theme are explicit accessible controls",async()=>{
  const html=await readFile(new URL("../index.html",import.meta.url),"utf8");
  const script=await readFile(new URL("../src/app.js",import.meta.url),"utf8");
  assert.match(html,/data-persona="male"/);assert.match(html,/data-persona="female"/);assert.match(html,/id="theme-toggle"/);
  assert.match(script,/document.documentElement.dataset.theme/);assert.match(script,/setAttribute\("aria-pressed"/);
});
import { fetchAivoStatus, validateAivoApiBaseUrl } from "../src/api-client.js";
test("web API endpoint policy requires HTTPS except explicit loopback development",()=>{
  assert.equal(validateAivoApiBaseUrl("https://api.example.com"),"https://api.example.com");
  assert.equal(validateAivoApiBaseUrl("http://127.0.0.1:8787",{allowLoopbackHttp:true}),"http://127.0.0.1:8787");
  assert.throws(()=>validateAivoApiBaseUrl("http://api.example.com",{allowLoopbackHttp:true}));
  assert.throws(()=>validateAivoApiBaseUrl("http://127.0.0.1:8787"));
  assert.throws(()=>validateAivoApiBaseUrl("https://user:secret@api.example.com"));
  assert.throws(()=>validateAivoApiBaseUrl("https://api.example.com?token=secret"));
  assert.throws(()=>validateAivoApiBaseUrl("https://api.example.com/path"));
});
test("web API client requests only public status without credentials",async()=>{
  let requestUrl,requestOptions;
  const result=await fetchAivoStatus("https://api.example.com",{fetchImpl:async(url,options)=>{requestUrl=url;requestOptions=options;return{ok:true,json:async()=>({product:"AIVO",capabilities:{assistantRuntime:"not_configured",authentication:"not_configured"}})};}});
  assert.equal(requestUrl,"https://api.example.com/api/v1/status");assert.equal(requestOptions.method,"GET");
  assert.equal(requestOptions.credentials,"omit");assert.equal(requestOptions.redirect,"error");assert.equal(requestOptions.cache,"no-store");
  assert.deepEqual(requestOptions.headers,{Accept:"application/json"});assert.equal("Authorization"in requestOptions.headers,false);
  assert.equal(result.state,"connected");assert.equal(result.assistantRuntime,"not_configured");
});
test("web API client handles missing configuration and malformed status payload",async()=>{
  assert.deepEqual(await fetchAivoStatus(""),{state:"not_configured"});
  const result=await fetchAivoStatus("https://api.example.com",{fetchImpl:async()=>({ok:true,json:async()=>({product:"OTHER",capabilities:{}})})});
  assert.deepEqual(result,{state:"unavailable"});
});

import { AIVO_PREFERENCES_KEY, readAivoPreferences, writeAivoPreferences } from "../src/preferences.js";

test("onboarding preferences persist and restore persona and theme", () => {
  const values = new Map();
  const storage = {
    getItem: key => values.get(key) ?? null,
    setItem: (key, value) => values.set(key, value)
  };
  assert.equal(writeAivoPreferences({ persona: "female", theme: "light", textScale: 115 }, storage), true);
  assert.equal(values.has(AIVO_PREFERENCES_KEY), true);
  assert.deepEqual(readAivoPreferences(storage), { persona: "female", theme: "light", textScale: 115 });
});

test("onboarding preferences reject unknown values and recover from corrupt storage", () => {
  const values = new Map([[AIVO_PREFERENCES_KEY, "{invalid"]]);
  const storage = { getItem: key => values.get(key) ?? null, setItem: (key, value) => values.set(key, value) };
  assert.deepEqual(readAivoPreferences(storage), { persona: "male", theme: "dark", textScale: 100 });
  writeAivoPreferences({ persona: "admin", theme: "system", textScale: 999 }, storage);
  assert.deepEqual(readAivoPreferences(storage), { persona: "male", theme: "dark", textScale: 100 });
});

test("text scale accepts only supported values", () => {
  const values = new Map([[AIVO_PREFERENCES_KEY, JSON.stringify({ persona: "male", theme: "dark", textScale: 999 })]]);
  const storage = { getItem: key => values.get(key) ?? null, setItem: (key, value) => values.set(key, value) };
  assert.equal(readAivoPreferences(storage).textScale, 100);
  writeAivoPreferences({ textScale: 130 }, storage);
  assert.equal(readAivoPreferences(storage).textScale, 130);
});

test("onboarding preferences fail closed when storage is unavailable", () => {
  assert.deepEqual(readAivoPreferences(null), { persona: "male", theme: "dark", textScale: 100 });
  assert.equal(writeAivoPreferences({ persona: "female", theme: "light", textScale: 115 }, null), false);
});


test("web shell exposes a truthful encrypted local chat without fake AI replies", async () => {
  const html = await readFile(new URL("../index.html", import.meta.url), "utf8");
  const script = await readFile(new URL("../src/app.js", import.meta.url), "utf8");
  for (const id of ["chat-messages", "chat-input", "chat-add", "chat-save", "chat-load", "chat-new", "chat-delete"]) {
    assert.match(html, new RegExp('id="' + id + '"'));
  }
  assert.match(script, /WebEncryptedConversationHistoryStore/);
  assert.match(script, /No AI response service is connected/);
  assert.match(script, /localChatProfileIsPersistent/);
});


test("web accessibility provides a keyboard skip link and scalable text control", async () => {
  const html = await readFile(new URL("../index.html", import.meta.url), "utf8");
  const script = await readFile(new URL("../src/app.js", import.meta.url), "utf8");
  const css = await readFile(new URL("../styles.css", import.meta.url), "utf8");
  assert.match(html, /class="skip-link" href="#main-content"/);
  assert.match(html, /id="main-content"[^>]*tabindex="-1"/);
  assert.match(html, /id="text-size"/);
  for (const scale of ["100", "115", "130"]) assert.match(html, new RegExp('value="' + scale + '"'));
  assert.match(script, /document.documentElement.style.fontSize/);
  assert.match(script, /textScale/);
  assert.match(css, /:focus-visible/);
  assert.match(css, /prefers-reduced-motion/);
});
