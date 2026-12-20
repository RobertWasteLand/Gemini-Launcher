import { createHash } from "node:crypto";
import { execFileSync } from "node:child_process";
import { copyFileSync, existsSync, mkdirSync, readdirSync, readFileSync, rmSync, statSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { inflateRawSync } from "node:zlib";

const GL_Root = dirname(dirname(fileURLToPath(import.meta.url)));
const GL_Source = join(GL_Root, "GL_Java");
const GL_Bundle = join(GL_Root, "src-tauri", "GL_Bundle");
const GL_Addons = join(GL_Bundle, "GL_Java");
const GL_Work = join(GL_Root, "src-tauri", "target", "GL_Java");
const GL_Media = "media";
const GL_Stubs = "GL_Stubs";
const GL_Release = "17";
const GL_License = "ZombieBuddy_LICENSE.txt";
const GL_Date = "2026-01-01T00:00:00Z";
const GL_Windows = process.platform === "win32";

const GL_Pinned = [
  {
    name: "ZombieBuddy.jar",
    url: "https://github.com/zed-0xff/ZombieBuddy/releases/download/v2.3.4/ZombieBuddy.jar",
    sha256: "eb79b9876332010733a8e0d7ce4fe0377846059a9e28859029e2a0fb449f6cf2",
  },
];

const GL_Pinned_Windows = [
  {
    name: "zbNative.dll",
    url: "https://github.com/zed-0xff/ZombieBuddy/releases/download/v2.3.3/zbNative.dll",
    sha256: "c2ae9335e717ee24b2f4a40d1a3bf77f1519762a72a0459e766a2bbafc077f6c",
  },
];

const GL_ReShade = "GL_ReShade";
const GL_ReShade_Bundle = join(GL_Bundle, GL_ReShade);
const GL_ReShade_Work = join(GL_Root, "src-tauri", "target", GL_ReShade);
const GL_ReShade_Preset = "Gemini_Main.ini";
const GL_ReShade_Slim = "https://raw.githubusercontent.com/crosire/reshade-shaders/fd0022170615ce0d8162d219bff07232fa6dd84f";
const GL_ReShade_Legacy = "https://raw.githubusercontent.com/crosire/reshade-shaders/bcb5ba54199f4455026dd8ba66dc1b74461d3152";
const GL_SweetFX = "https://raw.githubusercontent.com/CeeJayDK/SweetFX/93ddf39b357f5da534ed6d34ba4ec8cc7dcfa361";
const GL_FXShaders = "https://raw.githubusercontent.com/luluco250/FXShaders/76365e35c48e30170985ca371e67d8daf8eb9a98";
const GL_Prod80 = "https://raw.githubusercontent.com/prod80/prod80-ReShade-Repository/1c2ed5b093b03c558bfa6aea45c2087052e99554";

const GL_ReShade_Setup = {
  name: "ReShade_Setup_6.8.0.exe",
  url: "https://reshade.me/downloads/ReShade_Setup_6.8.0.exe",
  sha256: "207aea16205fbf952bc8fe1879966672454cf04002e7ad34237c7990a5b3c0b4",
};

const GL_ReShade_Dll = {
  name: "ReShade64.dll",
  sha256: "b2945c29e7095491a901746b400e58db9b1592ab092bacf2a888ce37f02d08da",
};

const GL_ReShade_Pinned = [
  {
    name: "Shaders/ReShade.fxh",
    url: `${GL_ReShade_Slim}/Shaders/ReShade.fxh`,
    sha256: "6dabfbbaf968c3871905d2ea17f96572ff7b1cec01310b5d0e5252b66b30174f",
  },
  {
    name: "Shaders/ReShadeUI.fxh",
    url: `${GL_ReShade_Slim}/Shaders/ReShadeUI.fxh`,
    sha256: "78adf672df47460297eb9fe6dd238d2aafa24510b52b84feb1a745dff70eb901",
  },
  {
    name: "Shaders/AdaptiveSharpen.fx",
    url: `${GL_ReShade_Legacy}/Shaders/AdaptiveSharpen.fx`,
    sha256: "fd492a91551b3f40045ce65ea04f86d1632832b8fd8ea077e73606ffec396808",
  },
  {
    name: "Shaders/CAS.fx",
    url: `${GL_SweetFX}/Shaders/SweetFX/CAS.fx`,
    sha256: "5cbf1468b75d0d221067bdc7bca658f531816c3b24e0eef8654d9d2a7d1a1c46",
  },
  {
    name: "Shaders/Curves.fx",
    url: `${GL_SweetFX}/Shaders/SweetFX/Curves.fx`,
    sha256: "8368029d2254856505abf7dd789342024465403da49434dd776c6d1af4079a98",
  },
  {
    name: "Shaders/LiftGammaGain.fx",
    url: `${GL_SweetFX}/Shaders/SweetFX/LiftGammaGain.fx`,
    sha256: "5a6b6c85d0e09ed4c507f3b5f1b3b2f4f0f1268e24bb0ec81edbd431e28566df",
  },
  {
    name: "Shaders/Vibrance.fx",
    url: `${GL_SweetFX}/Shaders/SweetFX/Vibrance.fx`,
    sha256: "b9189a28ca4a645a0e188f8396c81889d217e3c706e8900dfe6594d43e7c33eb",
  },
  {
    name: "Shaders/Vignette.fx",
    url: `${GL_SweetFX}/Shaders/SweetFX/Vignette.fx`,
    sha256: "a7358b592830fa74a0a50a842682c99db751e35666e49c229567daf9ea59afa2",
  },
  {
    name: "Shaders/SweetFX_LICENSE.txt",
    url: `${GL_SweetFX}/LICENSE`,
    sha256: "9b2e0b3ff53493f211e39390947716cd16ee559303dac0713ad4b12228dbce51",
  },
  {
    name: "Shaders/AdaptiveTonemapper.fx",
    url: `${GL_FXShaders}/Shaders/AdaptiveTonemapper.fx`,
    sha256: "198b6049a28bf34c17618933704ef4db47af4081c80c89f2c34218cccb58ed3d",
  },
  {
    name: "Shaders/ACES.fxh",
    url: `${GL_FXShaders}/Shaders/ACES.fxh`,
    sha256: "ce167f6a57a1b31414cd494672d4f4d923f8807713a5c64021951bae0b4f18f6",
  },
  {
    name: "Shaders/Unsharp.fx",
    url: `${GL_FXShaders}/Shaders/Unsharp.fx`,
    sha256: "022498b41f41b764c3847180d7ea809672c52e4d49046a51835a71427dcf1d39",
  },
  {
    name: "Shaders/FXShaders/Blending.fxh",
    url: `${GL_FXShaders}/Shaders/FXShaders/Blending.fxh`,
    sha256: "104a7d9e685171d7b36d8ecc1958ea785885cd7f50a143887c46091a91a36f4c",
  },
  {
    name: "Shaders/FXShaders/Common.fxh",
    url: `${GL_FXShaders}/Shaders/FXShaders/Common.fxh`,
    sha256: "7c2a8920fe9ed46c8db54a1a19fad372a0313ae552dc95487c11a27f7aba5f77",
  },
  {
    name: "Shaders/FXShaders/Convolution.fxh",
    url: `${GL_FXShaders}/Shaders/FXShaders/Convolution.fxh`,
    sha256: "86e31be024a51ba195bfb818f844ad323e2d410e9a8a5460f7daaa7bc1643f51",
  },
  {
    name: "Shaders/FXShaders/Math.fxh",
    url: `${GL_FXShaders}/Shaders/FXShaders/Math.fxh`,
    sha256: "163467f306363e63f7d8a4c4a04e40c5a4a5f82d0015f351d009123fd3b8310e",
  },
  {
    name: "Shaders/FXShaders_LICENSE.txt",
    url: `${GL_FXShaders}/LICENSE`,
    sha256: "715dfa2cf3ea38aff207a34ec79611f80bf9189e121f564e42cff4aeed8541c1",
  },
  {
    name: "Shaders/PD80_00_Base_Effects.fxh",
    url: `${GL_Prod80}/Shaders/PD80_00_Base_Effects.fxh`,
    sha256: "e27cafdf9d96a6c7194e3954d3e529f32d203e5e2150d895a920841936cd59c1",
  },
  {
    name: "Shaders/PD80_00_Color_Spaces.fxh",
    url: `${GL_Prod80}/Shaders/PD80_00_Color_Spaces.fxh`,
    sha256: "de57915bb9c3bb1afda523bc6e2f05f0173fa90a1084a5915d047d5d250803bb",
  },
  {
    name: "Shaders/PD80_00_Noise_Samplers.fxh",
    url: `${GL_Prod80}/Shaders/PD80_00_Noise_Samplers.fxh`,
    sha256: "5e91544a44e58d6a9f22434acfefd24f393a7e22cd902591267b0ef2b6b5fa4e",
  },
  {
    name: "Shaders/PD80_LUT_v2.fxh",
    url: `${GL_Prod80}/Shaders/PD80_LUT_v2.fxh`,
    sha256: "36fc86fb2037963105d3173a2c326c56ebc83058accf18df0456d4303a1396fb",
  },
  {
    name: "Shaders/PD80_02_Bloom.fx",
    url: `${GL_Prod80}/Shaders/PD80_02_Bloom.fx`,
    sha256: "c774326adecb7bfed5f38cde805aa59de36861b1f67073ce09bd224fdfee0a10",
  },
  {
    name: "Shaders/PD80_02_Bonus_LUT_pack.fx",
    url: `${GL_Prod80}/Shaders/PD80_02_Bonus_LUT_pack.fx`,
    sha256: "07db7313f1cfc35e1deb54b84f20a9e68d0c9a25443e94ea72b8baca81c7eec4",
  },
  {
    name: "Shaders/PD80_04_Color_Balance.fx",
    url: `${GL_Prod80}/Shaders/PD80_04_Color_Balance.fx`,
    sha256: "79af1590ad63d3b3cf0c1bc91e117d1d86501eb0e26d01d6428307276f903fe3",
  },
  {
    name: "Shaders/PD80_04_Selective_Color_v2.fx",
    url: `${GL_Prod80}/Shaders/PD80_04_Selective_Color_v2.fx`,
    sha256: "3430dc764457a9f615147bf216151b89bf9ea5b283fdbf8f5b89122981d998ff",
  },
  {
    name: "Shaders/prod80_LICENSE.txt",
    url: `${GL_Prod80}/LICENSE`,
    sha256: "a8e1a2bf58e93886f51cac62fefdcf4502efef2f6715884b70c61756e3534540",
  },
  {
    name: "Textures/pd80_bluenoise.png",
    url: `${GL_Prod80}/Textures/pd80_bluenoise.png`,
    sha256: "df6f9a6ed8eaaeaa5d082b00c01397205920e6d4b6c485808d1db2da7f083843",
  },
  {
    name: "Textures/pd80_bluenoise_rgba.png",
    url: `${GL_Prod80}/Textures/pd80_bluenoise_rgba.png`,
    sha256: "79ae20b533686c6c90031e4f63a3b73653a7d5ff12f4948ca9b448f6ba097c71",
  },
  {
    name: "Textures/pd80_gaussnoise.png",
    url: `${GL_Prod80}/Textures/pd80_gaussnoise.png`,
    sha256: "70f200a55be9f83829b26a1420470c53c595c959bdfff6e501dcdf433e4f6ebd",
  },
  {
    name: "Textures/pd80_example-lut.png",
    url: `${GL_Prod80}/Textures/pd80_example-lut.png`,
    sha256: "9370b346089a43027644d5fcc79d07bc8ad9c4f7687e7f07b9ad2877991bba76",
  },
  {
    name: "ReShade_LICENSE.txt",
    url: "https://raw.githubusercontent.com/crosire/reshade/v6.8.0/LICENSE.md",
    sha256: "237ded5b8344f820113efab1e65e91e1f159d9202c5b4856606a0590d3ffdab0",
  },
];

function GL_Hash_Get(bytes) {
  return createHash("sha256").update(bytes).digest("hex");
}

function GL_Tool_Path(name) {
  const home = process.env.JAVA_HOME;
  const exe = GL_Windows ? `${name}.exe` : name;
  if (home && existsSync(join(home, "bin", exe))) {
    return join(home, "bin", exe);
  }
  return name;
}

async function GL_Pinned_Fetch(file, folder = GL_Bundle) {
  const target = join(folder, file.name);
  if (existsSync(target) && GL_Hash_Get(readFileSync(target)) === file.sha256) {
    console.log(`${file.name}: cached`);
    return;
  }
  const response = await fetch(file.url, { redirect: "follow" });
  if (!response.ok) {
    throw new Error(`${file.name}: download failed with HTTP ${response.status}`);
  }
  const bytes = Buffer.from(await response.arrayBuffer());
  const hash = GL_Hash_Get(bytes);
  if (hash !== file.sha256) {
    throw new Error(`${file.name}: sha256 ${hash} does not match ${file.sha256}`);
  }
  mkdirSync(dirname(target), { recursive: true });
  writeFileSync(target, bytes);
  console.log(`${file.name}: downloaded and verified`);
}

function GL_ReShade_Extract(setup) {
  const end = setup.lastIndexOf(Buffer.from([0x50, 0x4b, 0x05, 0x06]));
  const offset = setup.readUInt32LE(end + 16);
  const start = end - setup.readUInt32LE(end + 12) - offset;
  let entry = start + offset;
  for (let left = setup.readUInt16LE(end + 10); left > 0; left -= 1) {
    const length = setup.readUInt16LE(entry + 28);
    if (setup.toString("latin1", entry + 46, entry + 46 + length) === GL_ReShade_Dll.name) {
      const local = start + setup.readUInt32LE(entry + 42);
      const data = local + 30 + setup.readUInt16LE(local + 26) + setup.readUInt16LE(local + 28);
      return inflateRawSync(setup.subarray(data, data + setup.readUInt32LE(entry + 20)));
    }
    entry += 46 + length + setup.readUInt16LE(entry + 30) + setup.readUInt16LE(entry + 32);
  }
  throw new Error(`${GL_ReShade_Dll.name} is missing from ${GL_ReShade_Setup.name}`);
}

async function GL_ReShade_Fetch() {
  const dll = join(GL_ReShade_Bundle, GL_ReShade_Dll.name);
  if (existsSync(dll) && GL_Hash_Get(readFileSync(dll)) === GL_ReShade_Dll.sha256) {
    console.log(`${GL_ReShade_Dll.name}: cached`);
  } else {
    await GL_Pinned_Fetch(GL_ReShade_Setup, GL_ReShade_Work);
    const bytes = GL_ReShade_Extract(readFileSync(join(GL_ReShade_Work, GL_ReShade_Setup.name)));
    const hash = GL_Hash_Get(bytes);
    if (hash !== GL_ReShade_Dll.sha256) {
      throw new Error(`${GL_ReShade_Dll.name}: sha256 ${hash} does not match ${GL_ReShade_Dll.sha256}`);
    }
    mkdirSync(GL_ReShade_Bundle, { recursive: true });
    writeFileSync(dll, bytes);
    console.log(`${GL_ReShade_Dll.name}: extracted and verified`);
  }
  for (const file of GL_ReShade_Pinned) {
    await GL_Pinned_Fetch(file, GL_ReShade_Bundle);
  }
  copyFileSync(join(GL_Root, GL_ReShade, GL_ReShade_Preset), join(GL_ReShade_Bundle, GL_ReShade_Preset));
}

function GL_Sources_List(dir) {
  const out = [];
  for (const entry of readdirSync(dir, { withFileTypes: true })) {
    const path = join(dir, entry.name);
    if (entry.isDirectory()) {
      out.push(...GL_Sources_List(path));
    } else if (entry.name.endsWith(".java")) {
      out.push(path);
    }
  }
  return out;
}

function GL_Java_Compile(name, classpath) {
  const sources = GL_Sources_List(join(GL_Source, name));
  if (!sources.length) {
    throw new Error(`${name}: no .java files`);
  }
  const classes = join(GL_Work, name);
  rmSync(classes, { recursive: true, force: true });
  mkdirSync(classes, { recursive: true });
  execFileSync(
    GL_Tool_Path("javac"),
    ["--release", GL_Release, "-encoding", "UTF-8", "-nowarn", "-cp", classpath, "-d", classes, ...sources],
    { stdio: "inherit" },
  );
  return classes;
}

function GL_Stubs_Build() {
  const classes = GL_Java_Compile(GL_Stubs, join(GL_Bundle, "ZombieBuddy.jar"));
  console.log(`${GL_Stubs}: compiled`);
  return classes;
}

function GL_Resources_Copy(name, classes) {
  const source = join(GL_Source, name);
  const target = join(classes, "GL_Java", name);
  for (const entry of readdirSync(source, { withFileTypes: true })) {
    if (entry.isFile() && !entry.name.endsWith(".java")) {
      copyFileSync(join(source, entry.name), join(target, entry.name));
    }
  }
}

function GL_Addon_Build(name, stubs) {
  const classpath = [join(GL_Bundle, "ZombieBuddy.jar"), stubs].join(GL_Windows ? ";" : ":");
  const classes = GL_Java_Compile(name, classpath);
  GL_Resources_Copy(name, classes);
  const jar = join(GL_Addons, `${name}.jar`);
  execFileSync(GL_Tool_Path("jar"), ["--create", "--date", GL_Date, "--file", jar, "-C", classes, "."], { stdio: "inherit" });
  console.log(`${name}.jar: built (${GL_Hash_Get(readFileSync(jar))})`);
}

function GL_Media_Copy(names) {
  rmSync(join(GL_Bundle, GL_Media), { recursive: true, force: true });
  let count = 0;
  for (const name of names) {
    const media = join(GL_Source, name, GL_Media);
    if (!existsSync(media)) {
      continue;
    }
    for (const kind of readdirSync(media, { withFileTypes: true })) {
      const source = join(media, kind.name, name);
      const inside = kind.isDirectory() ? readdirSync(join(media, kind.name)) : [];
      if (inside.length !== 1 || inside[0] !== name || !statSync(source).isDirectory()) {
        throw new Error(`${name}: ${GL_Media}/${kind.name} must hold one folder, named ${name}`);
      }
      const target = join(GL_Bundle, GL_Media, kind.name, name);
      mkdirSync(target, { recursive: true });
      for (const entry of readdirSync(source, { withFileTypes: true })) {
        if (!entry.isFile()) {
          throw new Error(`${name}: ${GL_Media}/${kind.name}/${name}/${entry.name} must be a file`);
        }
        copyFileSync(join(source, entry.name), join(target, entry.name));
        count += 1;
      }
    }
  }
  console.log(`${GL_Media}: ${count} files bundled`);
}

for (const file of GL_Windows ? [...GL_Pinned, ...GL_Pinned_Windows] : GL_Pinned) {
  await GL_Pinned_Fetch(file);
}
if (GL_Windows) {
  await GL_ReShade_Fetch();
}
copyFileSync(join(GL_Source, GL_License), join(GL_Bundle, GL_License));
rmSync(GL_Addons, { recursive: true, force: true });
mkdirSync(GL_Addons, { recursive: true });
const GL_Stub_Classes = GL_Stubs_Build();
const GL_Names = readdirSync(GL_Source, { withFileTypes: true })
  .filter((entry) => entry.isDirectory() && /^G[A-Z]_/.test(entry.name) && entry.name !== GL_Stubs)
  .map((entry) => entry.name)
  .sort();
for (const name of GL_Names) {
  GL_Addon_Build(name, GL_Stub_Classes);
}
GL_Media_Copy(GL_Names);
