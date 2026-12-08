import { cp, mkdir, readFile, rm, writeFile } from "node:fs/promises";
import { validateAivoApiBaseUrl } from "../src/api-client.js";

const configuredApiBaseUrl = process.env.AIVO_API_BASE_URL ?? "";
const apiBaseUrl = configuredApiBaseUrl
  ? validateAivoApiBaseUrl(configuredApiBaseUrl, { allowLoopbackHttp: false })
  : "";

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
await cp("aivo-icon.svg", "dist/aivo-icon.svg");
await cp("src/app.js", "dist/src/app.js");
await cp("src/api-client.js", "dist/src/api-client.js");
process.stdout.write("AIVO web static build created in dist/.\n");
