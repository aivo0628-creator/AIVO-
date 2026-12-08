import { cp, mkdir, readFile, rm, writeFile } from "node:fs/promises";

const apiBaseUrl = process.env.AIVO_API_BASE_URL ?? "";
if (apiBaseUrl && !/^https:\/\//i.test(apiBaseUrl)) {
  throw new Error("AIVO_API_BASE_URL must use HTTPS for production web builds.");
}

await rm("dist", { recursive: true, force: true });
await mkdir("dist/src", { recursive: true });
const html = await readFile("index.html", "utf8");
const escapedApiBaseUrl = apiBaseUrl
  .replaceAll("&", "&amp;")
  .replaceAll('"', "&quot;")
  .replaceAll("<", "&lt;");
await writeFile(
  "dist/index.html",
  html.replace("__AIVO_API_BASE_URL__", escapedApiBaseUrl),
  "utf8"
);
await cp("styles.css", "dist/styles.css");
await cp("src/app.js", "dist/src/app.js");
await cp("src/api-client.js", "dist/src/api-client.js");
process.stdout.write("AIVO web static build created in dist/.\n");
