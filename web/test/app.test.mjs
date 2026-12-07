import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";

test("web shell advertises microphone OFF and does not request audio permission", async () => {
  const html = await readFile(new URL("../index.html", import.meta.url), "utf8");
  const script = await readFile(new URL("../src/app.js", import.meta.url), "utf8");
  assert.match(html, /data-copy="micOff">OFF</);
  assert.doesNotMatch(script, /getUserMedia|MediaRecorder|webkitSpeechRecognition/);
});

test("web shell supports Urdu RTL and Hindi", async () => {
  const script = await readFile(new URL("../src/app.js", import.meta.url), "utf8");
  assert.match(script, /ur:/);
  assert.match(script, /hi:/);
  assert.match(script, /selected === "ur" \? "rtl" : "ltr"/);
});
