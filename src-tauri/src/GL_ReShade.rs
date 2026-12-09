use std::collections::BTreeMap;
use std::fs;
use std::io;
use std::path::{Path, PathBuf};

use crate::GL_Buddy::{GL_File_Place, GL_File_Write, GL_Hash_File, GL_Key, GL_Place_Error, GL_Reason_Damaged};

pub const GL_ReShade_Folder: &str = "GL_ReShade";
pub const GL_ReShade_Env: &str = "RESHADE_BASE_PATH_OVERRIDE";
pub const GL_ReShade_Dll: &str = "ReShade64.dll";
pub const GL_ReShade_Dll_Sha: &str = "b2945c29e7095491a901746b400e58db9b1592ab092bacf2a888ce37f02d08da";
pub const GL_ReShade_Proxy: &str = "opengl32.dll";
pub const GL_ReShade_Main: &str = "Gemini_Main.ini";
pub const GL_ReShade_Player: &str = "Gemini_Player.ini";
pub const GL_ReShade_Ini: &str = "ReShade.ini";
const GL_ReShade_Ini_Text: &str = "[GENERAL]\r\nEffectSearchPaths=.\\Shaders\\**\r\nTextureSearchPaths=.\\Textures\\**\r\nPresetPath=.\\Gemini_Player.ini\r\n\r\n[OVERLAY]\r\nTutorialProgress=4\r\n";

pub const GL_Reason_ReShade_Foreign: &str = "your game folder already has its own opengl32.dll";

fn GL_ReShade_Files(dir: &Path, files: &mut Vec<PathBuf>) -> io::Result<()> {
    for entry in fs::read_dir(dir)? {
        let path = entry?.path();
        if path.is_dir() {
            GL_ReShade_Files(&path, files)?;
        } else {
            files.push(path);
        }
    }
    Ok(())
}

fn GL_ReShade_Error(e: io::Error) -> String {
    format!("couldn't set up its files ({e})")
}

pub fn GL_ReShade_Prepare(
    bundle: &Path,
    dll_sha: &str,
    game: &Path,
    base: &Path,
    installed: &mut BTreeMap<String, String>,
    save: impl FnOnce(&BTreeMap<String, String>) -> Result<(), String>,
) -> Result<(), String> {
    let source = bundle.join(GL_ReShade_Folder);
    let dll = source.join(GL_ReShade_Dll);
    if GL_Hash_File(&dll).ok().as_deref() != Some(dll_sha) {
        return Err(GL_Reason_Damaged.to_owned());
    }
    let target = game.join(GL_ReShade_Proxy);
    let key = GL_Key(&target);
    let place = match GL_Hash_File(&target) {
        Ok(hash) if hash == dll_sha => false,
        Ok(_) if !installed.contains_key(&key) => return Err(GL_Reason_ReShade_Foreign.to_owned()),
        Err(e) if e.kind() != io::ErrorKind::NotFound => return Err(GL_Place_Error(e)),
        _ => true,
    };

    let mut files = Vec::new();
    GL_ReShade_Files(&source, &mut files).map_err(|_| GL_Reason_Damaged.to_owned())?;
    for file in files.iter().filter(|file| **file != dll) {
        let Ok(rel) = file.strip_prefix(&source) else {
            continue;
        };
        let hash = GL_Hash_File(file).map_err(|_| GL_Reason_Damaged.to_owned())?;
        let copy = base.join(rel);
        if GL_Hash_File(&copy).ok().as_deref() != Some(hash.as_str()) {
            GL_File_Place(file, &copy).map_err(GL_ReShade_Error)?;
        }
    }
    let ini = base.join(GL_ReShade_Ini);
    if !ini.exists() {
        GL_File_Write(&ini, GL_ReShade_Ini_Text.as_bytes()).map_err(GL_ReShade_Error)?;
    }
    let player = base.join(GL_ReShade_Player);
    if !player.exists() {
        GL_File_Place(&base.join(GL_ReShade_Main), &player).map_err(GL_ReShade_Error)?;
    }

    if place {
        let mut record = installed.clone();
        record.insert(key, dll_sha.to_owned());
        save(&record)?;
        *installed = record;
        GL_File_Place(&dll, &target).map_err(GL_Place_Error)?;
    }
    Ok(())
}

pub fn GL_ReShade_Remove(game: &Path, installed: &mut BTreeMap<String, String>) {
    let target = game.join(GL_ReShade_Proxy);
    let key = GL_Key(&target);
    let Some(hash) = installed.get(&key) else {
        return;
    };
    if GL_Hash_File(&target).is_ok_and(|current| &current == hash) && fs::remove_file(&target).is_err() {
        return;
    }
    installed.remove(&key);
}
