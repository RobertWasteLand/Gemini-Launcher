import { appendFileSync, readFileSync, writeFileSync } from "node:fs";

const GL_Config = "src-tauri/tauri.conf.json";
const GL_Page = "src/GL_Main.js";

const config = JSON.parse(readFileSync(GL_Config, "utf8"));
const [major, minor] = config.version.split(".");
config.version = `${major}.${minor}.${process.env.GITHUB_RUN_NUMBER}`;

const shown = /GL_Version_Display = "V([^"]+)"/.exec(readFileSync(GL_Page, "utf8"));
if (!shown) {
  throw new Error(`${GL_Page}: GL_Version_Display not found`);
}

writeFileSync(GL_Config, `${JSON.stringify(config, null, 2)}\n`);
appendFileSync(process.env.GITHUB_OUTPUT, `GL_Title=Gemini ${shown[1]}\nGL_Tag=v${config.version}\n`);
console.log(`Gemini ${shown[1]}, build ${config.version}`);
