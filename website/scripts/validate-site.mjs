import fs from "node:fs";
import path from "node:path";

const root = path.resolve("website");
const pages = ["index.html", "features.html", "privacy.html", "downloads.html", "404.html"];
const failures = [];

for (const page of pages) {
  const file = path.join(root, page);
  if (!fs.existsSync(file)) {
    failures.push(`Missing page: ${page}`);
    continue;
  }
  const html = fs.readFileSync(file, "utf8");
  if (!html.includes("<title>") || !html.includes("AIVO")) failures.push(`Invalid page title/content: ${page}`);
  for (const match of html.matchAll(/(?:href|src)="\.\/([^"]+)"/g)) {
    const target = match[1].split("#")[0].split("?")[0];
    if (target && !fs.existsSync(path.join(root, target))) failures.push(`Broken local link in ${page}: ${target}`);
  }
}
const privacy = fs.readFileSync(path.join(root, "privacy.html"), "utf8");
if (!privacy.includes("MIC OFF by default")) failures.push("Privacy page must state the microphone default.");
const downloads = fs.readFileSync(path.join(root, "downloads.html"), "utf8");
if (!downloads.includes("not a signed, production-ready public")) failures.push("Downloads page must state release availability accurately.");

if (failures.length) {
  for (const failure of failures) process.stderr.write(failure + "\n");
  process.exit(1);
}
process.stdout.write(`AIVO website validation passed (${pages.length} pages).\n`);
