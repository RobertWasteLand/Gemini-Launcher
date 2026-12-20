import { readFileSync, readdirSync, renameSync, writeFileSync } from "node:fs";
import { join } from "node:path";

const GL_Folder = "src-tauri/target/release/bundle/appimage";
const GL_File = "Gemini_Linux.AppImage";
const GL_Updater = "latest_linux.json";

const { GITHUB_REPOSITORY, GITHUB_SERVER_URL, GL_Tag, GL_Update_From } = process.env;

const built = readdirSync(GL_Folder).filter((name) => name.endsWith(".AppImage"));
if (built.length !== 1) {
  throw new Error(`${GL_Folder}: one AppImage expected, found ${built.length}`);
}
const source = join(GL_Folder, built[0]);
const signature = readFileSync(`${source}.sig`, "utf8");
renameSync(source, GL_File);

const update = {
  version: JSON.parse(readFileSync("src-tauri/tauri.conf.json", "utf8")).version,
  notes: `Update from: ${GL_Update_From}`,
  pub_date: new Date().toISOString(),
  platforms: {
    "linux-x86_64": {
      signature,
      url: `${GITHUB_SERVER_URL}/${GITHUB_REPOSITORY}/releases/download/${GL_Tag}/${GL_File}`,
    },
  },
};
writeFileSync(GL_Updater, `${JSON.stringify(update, null, 2)}\n`);
console.log(`${GL_File}, build ${update.version}`);
