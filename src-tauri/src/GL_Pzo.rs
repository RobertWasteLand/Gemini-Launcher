use std::collections::{BTreeMap, BTreeSet};
use std::fs;
use std::io::{self, Cursor, Read};
use std::path::{Component, Path, PathBuf};
use std::sync::atomic::Ordering;
use std::time::Duration;

use tauri::{AppHandle, Manager};
use zip::ZipArchive;

use crate::GL_Buddy::{GL_File_Place, GL_File_Write, GL_Hash_Bytes, GL_Key, GL_Place_Error};
use crate::GL_Config::{GL_Config_Dir, GL_Settings};
use crate::GL_Fixes::{GL_Fixes_Fetch, GL_Fixes_Foreign, GL_Fixes_Launch_Json, GL_Fixes_Save};
use crate::GL_Options::{GL_Option_Pzo, GL_Patch_On};
use crate::{GL_Settings_Snapshot, GL_State};

pub const GL_Pzo_Tag: &str = "b42.22.2-20261128-1554-52286a9f";
pub const GL_Pzo_Zip_Sha: &str = "78127e329d0015213c397ef604e4d87ecc16fca2519da90ebc71b3c493890f00";
pub const GL_Pzo_Jar_Sha: &str = "3c4a7c5f149d784758c6fb5f8fa85f3a21d572e38bc081400e89035f8120d287";
pub const GL_Pzo_Arg: &str = "-javaagent:pzopt/agent/pzopt-agent.jar";
pub const GL_Pzo_List: &str = "pzopt-files.txt";
pub const GL_Pzo_Props: &str = "pzopt.properties";
pub const GL_Pzo_Props_Text: &str = "enhancementsEnabled=false\r\nupdateCheck=false\r\nupdateFromWorkshop=false\r\ngcMode=stock\r\ngcHeap=game\r\naotCache=false\r\njitSteady=false\r\nfogPass=false\r\n";
pub const GL_Pzo_Backup: &str = "ProjectZomboid64.json.pzopt-backup";
const GL_Pzo_Asset: &str = "pzopt-3d39148846-classes.zip";
const GL_Pzo_Installed: &str = "pzopt-installed.txt";
const GL_Pzo_Agent: &str = "pzopt-agent";
const GL_Pzo_Lua: [&str; 2] = ["media/lua/client/pzopt", "media/lua/shared/pzopt"];
const GL_Pzo_Zip_File: &str = "GL_Pzo.zip";
pub const GL_Pzo_Timeout: Duration = Duration::from_secs(900);

pub const GL_Text_Pzo_Outdated: &str = "PZ Optimization is off until it's updated for this version of Project Zomboid.";
pub const GL_Text_Pzo_Waiting: &str = "PZ Optimization isn't downloaded yet, so it's off this time.";
pub const GL_Text_Pzo_Foreign: &str = "PZ Optimization runs from your own install of it, so the launcher leaves it alone.";
pub const GL_Text_Pzo_Fixes: &str = "Minidoracat Patcher is off while PZ Optimization is on.";
pub const GL_Text_Pzo_Fixes_Foreign: &str = "PZ Optimization is off because Minidoracat's own install is in your game.";
pub const GL_Reason_Pzo_Foreign: &str = "files from another copy of it are in your game folder";
pub const GL_Reason_Pzo_Old: &str = "its older version couldn't be removed from your game folder";

#[derive(Debug, PartialEq)]
pub enum GL_Pzo_Choice {
    Foreign,
    Fixes,
    Outdated,
    Waiting,
    Load,
}

pub fn GL_Pzo_Url() -> String {
    format!("https://github.com/xD3I/PZ_Optimization/releases/download/{GL_Pzo_Tag}/{GL_Pzo_Asset}")
}

pub fn GL_Pzo_Zip_Path() -> Option<PathBuf> {
    GL_Config_Dir().map(|dir| dir.join(GL_Pzo_Zip_File))
}

pub fn GL_Pzo_Zip_Read() -> Option<Vec<u8>> {
    let bytes = fs::read(GL_Pzo_Zip_Path()?).ok()?;
    (GL_Hash_Bytes(&bytes) == GL_Pzo_Zip_Sha).then_some(bytes)
}

pub fn GL_Pzo_On(settings: &GL_Settings) -> bool {
    GL_Patch_On(settings, GL_Option_Pzo)
}

pub fn GL_Pzo_Foreign(game: &Path) -> bool {
    game.join(GL_Pzo_Installed).exists()
        || fs::read_to_string(game.join(GL_Fixes_Launch_Json)).is_ok_and(|json| json.to_ascii_lowercase().contains(GL_Pzo_Agent))
}

pub fn GL_Pzo_Decide(foreign: bool, json: &str, jar_sha: Option<&str>, zip_ready: bool) -> GL_Pzo_Choice {
    if foreign {
        GL_Pzo_Choice::Foreign
    } else if GL_Fixes_Foreign(json) {
        GL_Pzo_Choice::Fixes
    } else if jar_sha != Some(GL_Pzo_Jar_Sha) {
        GL_Pzo_Choice::Outdated
    } else if !zip_ready {
        GL_Pzo_Choice::Waiting
    } else {
        GL_Pzo_Choice::Load
    }
}

pub fn GL_Pzo_Place(
    game: &Path,
    zip: &[u8],
    installed: &mut BTreeMap<String, String>,
    save: impl FnOnce(&BTreeMap<String, String>) -> Result<(), String>,
) -> Result<(), String> {
    let mut archive = ZipArchive::new(Cursor::new(zip)).map_err(|e| format!("the download isn't a zip ({e})"))?;
    let mut files = vec![(PathBuf::from(GL_Pzo_Props), GL_Pzo_Props_Text.as_bytes().to_vec())];
    for index in 0..archive.len() {
        let mut entry = archive.by_index(index).map_err(|e| format!("the download couldn't be read ({e})"))?;
        if entry.is_dir() {
            continue;
        }
        let rel = entry
            .enclosed_name()
            .ok_or_else(|| format!("the download has a file outside the game folder ({})", entry.name()))?;
        let mut bytes = Vec::new();
        entry
            .read_to_end(&mut bytes)
            .map_err(|e| format!("{} in the download couldn't be read ({e})", rel.display()))?;
        files.push((rel, bytes));
    }
    let list = files
        .iter()
        .find(|(rel, _)| rel == Path::new(GL_Pzo_List))
        .map(|(_, bytes)| GL_Hash_Bytes(bytes))
        .ok_or_else(|| format!("the download has no {GL_Pzo_List}"))?;

    let list_path = game.join(GL_Pzo_List);
    let key = GL_Key(&list_path);
    if installed.get(&key).is_some_and(|hash| *hash != list) {
        GL_Pzo_Remove(game, installed);
        if installed.contains_key(&key) {
            return Err(GL_Reason_Pzo_Old.to_owned());
        }
    }
    let owned = installed.contains_key(&key);
    let mut writes = Vec::new();
    for (rel, bytes) in files {
        let target = game.join(rel);
        match fs::read(&target) {
            Ok(current) if current == bytes => {}
            Ok(_) if !owned => return Err(GL_Reason_Pzo_Foreign.to_owned()),
            Err(e) if e.kind() != io::ErrorKind::NotFound => return Err(GL_Place_Error(e)),
            _ => writes.push((target, bytes)),
        }
    }
    writes.sort_by_key(|(target, _)| *target != list_path);

    let mut record = installed.clone();
    record.insert(key, list);
    save(&record)?;
    *installed = record;
    for (target, bytes) in writes {
        if let Some(parent) = target.parent() {
            fs::create_dir_all(parent).map_err(GL_Place_Error)?;
        }
        GL_File_Write(&target, &bytes).map_err(GL_Place_Error)?;
    }
    Ok(())
}

pub fn GL_Pzo_Lua_Clear(game: &Path) {
    for lua in GL_Pzo_Lua {
        let _ = fs::remove_dir_all(game.join(lua));
    }
}

pub fn GL_Pzo_Restore(game: &Path) {
    let backup = game.join(GL_Pzo_Backup);
    if backup.exists() && GL_File_Place(&backup, &game.join(GL_Fixes_Launch_Json)).is_ok() {
        let _ = fs::remove_file(&backup);
    }
}

pub fn GL_Pzo_Remove(game: &Path, installed: &mut BTreeMap<String, String>) {
    let list = game.join(GL_Pzo_List);
    let key = GL_Key(&list);
    let Some(hash) = installed.get(&key) else {
        return;
    };
    let props = game.join(GL_Pzo_Props);
    if fs::read(&props).is_ok_and(|bytes| bytes == GL_Pzo_Props_Text.as_bytes()) && fs::remove_file(&props).is_err() {
        return;
    }
    let text = fs::read_to_string(&list).ok().filter(|text| GL_Hash_Bytes(text.as_bytes()) == *hash);
    if let Some(text) = text.filter(|_| !GL_Pzo_Foreign(game)) {
        let mut folders = BTreeSet::new();
        let mut kept = false;
        for rel in text.lines().filter(|rel| !rel.is_empty() && *rel != GL_Pzo_List).map(Path::new) {
            if !rel.components().all(|part| matches!(part, Component::Normal(_))) {
                continue;
            }
            let path = game.join(rel);
            kept |= fs::remove_file(&path).is_err_and(|e| e.kind() != io::ErrorKind::NotFound);
            folders.extend(path.ancestors().skip(1).take_while(|dir| *dir != game).map(Path::to_path_buf));
        }
        if kept || fs::remove_file(&list).is_err() {
            return;
        }
        for folder in folders.iter().rev() {
            let _ = fs::remove_dir(folder);
        }
    }
    installed.remove(&key);
}

pub fn GL_Pzo_Start(app: &AppHandle) {
    let state = app.state::<GL_State>();
    if !GL_Pzo_On(&GL_Settings_Snapshot(&state)) || state.pzo_busy.swap(true, Ordering::SeqCst) {
        return;
    }
    let app = app.clone();
    tauri::async_runtime::spawn(async move {
        if GL_Pzo_Zip_Read().is_none() {
            if let Ok(bytes) = GL_Fixes_Fetch(&GL_Pzo_Url(), GL_Pzo_Timeout).await {
                if GL_Hash_Bytes(&bytes) == GL_Pzo_Zip_Sha {
                    let _ = GL_Fixes_Save(GL_Pzo_Zip_Path(), &bytes);
                }
            }
        }
        app.state::<GL_State>().pzo_busy.store(false, Ordering::SeqCst);
    });
}
