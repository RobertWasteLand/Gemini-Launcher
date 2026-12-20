#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]
#![allow(non_snake_case, non_camel_case_types, non_upper_case_globals)]

mod GL_Addons;
mod GL_Buddy;
mod GL_Config;
mod GL_Features;
mod GL_Fixes;
mod GL_Launch;
#[cfg(any(not(windows), test))]
mod GL_Linux;
mod GL_Memory;
mod GL_Options;
mod GL_Patcher;
mod GL_Process;
mod GL_Pzo;
mod GL_ReShade;
mod GL_Steam;
mod GL_Update;
mod GL_Vdf;

#[cfg(test)]
mod GL_Tests;

use std::path::PathBuf;
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::{Arc, Mutex};
use std::time::{SystemTime, UNIX_EPOCH};

use serde::Serialize;
use tauri::{AppHandle, Manager};
use tauri_plugin_dialog::DialogExt;
use tauri_plugin_updater::Update;

use crate::GL_Config::GL_Settings;
use crate::GL_Options::GL_Option_Kind;

const GL_Cleanup_Flag: &str = "--GL_Cleanup";
static GL_Cfg_Lock: Mutex<()> = Mutex::new(());
const GL_Window_Main: &str = "GL_Main";
const GL_Text_Proton: &str = "Proton is on for Project Zomboid. Turn it off in Steam (Properties, Compatibility).";

pub struct GL_State {
    settings_path: PathBuf,
    settings: Mutex<GL_Settings>,
    memory_total: u64,
    pub busy: AtomicBool,
    pub updating: AtomicBool,
    pub update_text: Mutex<Option<String>>,
    pub update_offer: Mutex<Option<Update>>,
    pub fixes_busy: AtomicBool,
    pub pzo_busy: AtomicBool,
    child_running: Arc<AtomicBool>,
    bundle_dir: Option<PathBuf>,
    buddy_config: Option<PathBuf>,
    addons_skip: AtomicBool,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct GL_Option_View {
    id: &'static str,
    label: &'static str,
    kind: &'static str,
    value: String,
    choices: Vec<GL_Options::GL_Choice>,
    author: Option<&'static str>,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct GL_Addon_View {
    id: &'static str,
    label: &'static str,
    enabled: bool,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct GL_Feature_View {
    id: &'static str,
    name: &'static str,
    group: &'static str,
    kind: &'static str,
    min: i64,
    max: i64,
    value: i64,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct GL_Status {
    steam_found: bool,
    game_dir: Option<String>,
    game_note: Option<&'static str>,
    game_running: bool,
    busy: bool,
    updating: bool,
    update_text: Option<String>,
    update_from: Option<&'static str>,
    options: Vec<GL_Option_View>,
    addons: Vec<GL_Addon_View>,
    features: Vec<GL_Feature_View>,
    features_on: bool,
}

fn GL_Game_Dir(s: &GL_Settings) -> Option<PathBuf> {
    if let Some(dir) = &s.game_dir {
        if GL_Steam::GL_Game_Check(dir) {
            return Some(dir.clone());
        }
    }
    GL_Steam::GL_Steam_Find().and_then(|d| GL_Steam::GL_Game_Find(&d))
}

fn GL_Settings_Snapshot(state: &GL_State) -> GL_Settings {
    state.settings.lock().map(|s| s.clone()).unwrap_or_default()
}

fn GL_Status_Build(app: &AppHandle) -> GL_Status {
    let state = app.state::<GL_State>();
    let s = GL_Settings_Snapshot(&state);
    let total = state.memory_total;
    let steam = GL_Steam::GL_Steam_Find();
    let game = GL_Game_Dir(&s);
    let proton = game.is_none() && steam.as_deref().is_some_and(GL_Steam::GL_Game_Proton);
    GL_Status {
        steam_found: steam.is_some(),
        game_dir: game.map(|p| p.display().to_string()),
        game_note: proton.then_some(GL_Text_Proton),
        game_running: state.child_running.load(Ordering::SeqCst) || GL_Process::GL_Game_Running(),
        busy: state.busy.load(Ordering::SeqCst),
        updating: state.updating.load(Ordering::SeqCst),
        update_text: state.update_text.lock().ok().and_then(|t| t.clone()),
        update_from: GL_Update::GL_Update_Offer_From(app),
        options: GL_Options::GL_Options_Here()
            .map(|o| GL_Option_View {
                id: o.id,
                label: o.label,
                kind: match o.kind {
                    GL_Option_Kind::Toggle => "toggle",
                    GL_Option_Kind::Choice => "choice",
                },
                value: GL_Options::GL_Option_Value(&s, o, total),
                choices: GL_Options::GL_Option_Choices(o, total),
                author: o.author,
            })
            .collect(),
        addons: GL_Addons::GL_Addons_Sorted()
            .into_iter()
            .filter(|a| !a.required)
            .map(|a| GL_Addon_View {
                id: a.id,
                label: a.label,
                enabled: GL_Addons::GL_Addon_Enabled(&s, a),
            })
            .collect(),
        features: GL_Features::GL_Features()
            .iter()
            .map(|f| GL_Feature_View {
                id: &f.id,
                name: &f.name,
                group: &f.group,
                kind: f.GL_Kind_Name(),
                min: f.min,
                max: f.max,
                value: GL_Features::GL_Feature_Value(&s, f),
            })
            .collect(),
        features_on: GL_Addons::GL_Addon_Find(GL_Features::GL_Features_Addon)
            .map(|a| GL_Addons::GL_Addon_Enabled(&s, a))
            .unwrap_or(false),
    }
}

fn GL_Settings_Change(app: &AppHandle, f: impl FnOnce(&mut GL_Settings)) -> Result<(), String> {
    let state = app.state::<GL_State>();
    let mut s = state.settings.lock().map_err(|e| e.to_string())?;
    f(&mut s);
    s.GL_Save(&state.settings_path)
}

pub fn GL_Cfg_Update(app: &AppHandle) -> Result<(), String> {
    let _guard = GL_Cfg_Lock.lock().map_err(|e| e.to_string())?;
    let state = app.state::<GL_State>();
    let s = GL_Settings_Snapshot(&state);
    let Some(dir) = GL_Game_Dir(&s) else {
        return Ok(());
    };
    let generation = SystemTime::now().duration_since(UNIX_EPOCH).map(|d| d.as_millis()).unwrap_or(0);
    let Some((key, hash)) = GL_Features::GL_Cfg_Write(&dir, &s, generation)? else {
        return Ok(());
    };
    GL_Settings_Change(app, |s| {
        s.installed.insert(key, hash);
    })
}

fn GL_Cfg_Changed(app: &AppHandle) -> Result<(), String> {
    GL_Cfg_Update(app).map_err(|e| format!("Saved, but the game's Environment file couldn't be updated: {e}"))
}

#[tauri::command]
async fn GL_Status_Get(app: AppHandle) -> Result<GL_Status, String> {
    Ok(GL_Status_Build(&app))
}

#[tauri::command]
async fn GL_Option_Set(app: AppHandle, id: String, value: String) -> Result<GL_Status, String> {
    let feature = GL_Features::GL_Feature_Find(&id);
    if let Some(feature) = feature {
        if !GL_Features::GL_Feature_Valid(feature, &value) {
            return Err(format!("{} can't be set to {value}.", feature.name));
        }
    } else if let Some(addon) = GL_Addons::GL_Addon_Find(&id) {
        if addon.required {
            return Err(format!("{} is required and can't be turned off.", addon.label));
        }
        if !GL_Addons::GL_Addon_Valid(&value) {
            return Err(format!("{} can't be set to {value}.", addon.label));
        }
    } else {
        let option = GL_Options::GL_Option_Find(&id).ok_or_else(|| format!("Unknown option: {id}"))?;
        let total = app.state::<GL_State>().memory_total;
        if !GL_Options::GL_Option_Valid(option, &value, total) {
            return Err(format!("{} can't be set to {value}.", option.label));
        }
    }
    let patches = [GL_Options::GL_Option_Fixes, GL_Options::GL_Option_Pzo, GL_Options::GL_Option_Patches].contains(&id.as_str())
        && value == GL_Options::GL_Value_On;
    GL_Settings_Change(&app, |s| {
        s.options.insert(id, value);
    })?;
    if feature.is_some() {
        GL_Cfg_Changed(&app)?;
    }
    if patches {
        GL_Fixes::GL_Fixes_Start(&app);
        GL_Pzo::GL_Pzo_Start(&app);
    }
    Ok(GL_Status_Build(&app))
}

#[tauri::command]
async fn GL_Update_Accept(app: AppHandle) -> Result<GL_Status, String> {
    GL_Update::GL_Update_Accept(&app);
    Ok(GL_Status_Build(&app))
}

#[tauri::command]
async fn GL_Update_Later(app: AppHandle) -> Result<GL_Status, String> {
    GL_Update::GL_Update_Later(&app);
    Ok(GL_Status_Build(&app))
}

#[tauri::command]
async fn GL_Preset_Set(app: AppHandle, preset: String) -> Result<GL_Status, String> {
    let vanilla = GL_Features::GL_Preset_Vanilla_Get(&preset)?;
    GL_Settings_Change(&app, |s| GL_Features::GL_Preset_Apply(s, vanilla))?;
    GL_Cfg_Changed(&app)?;
    Ok(GL_Status_Build(&app))
}

#[tauri::command]
async fn GL_Game_Locate(app: AppHandle) -> Result<GL_Status, String> {
    let picked = app
        .dialog()
        .file()
        .set_title("Select your Project Zomboid folder")
        .blocking_pick_folder();
    if let Some(picked) = picked {
        let picked = picked.into_path().map_err(|e| e.to_string())?;
        let dir = GL_Steam::GL_Game_Pick(&picked).ok_or_else(|| format!("{} isn't in that folder.", GL_Steam::GL_Game_Exe))?;
        GL_Settings_Change(&app, |s| s.game_dir = Some(dir))?;
    }
    Ok(GL_Status_Build(&app))
}

#[tauri::command]
async fn GL_Link_Open(url: String) -> Result<(), String> {
    if !GL_Process::GL_Link_Valid(&url) {
        return Err("That link can't be opened.".to_owned());
    }
    GL_Process::GL_Link_Open(&url).map_err(|e| format!("The link couldn't be opened ({e})."))
}

#[tauri::command]
async fn GL_Play(app: AppHandle) -> Result<GL_Status, String> {
    let worker = app.clone();
    tauri::async_runtime::spawn_blocking(move || {
        let state = worker.state::<GL_State>();
        if state.busy.swap(true, Ordering::SeqCst) {
            return Err("Already launching.".to_owned());
        }
        if state.updating.load(Ordering::SeqCst) {
            state.busy.store(false, Ordering::SeqCst);
            return Err("The launcher is updating. Play will be ready in a moment.".to_owned());
        }
        let result = GL_Launch::GL_Game_Launch(&worker);
        state.busy.store(false, Ordering::SeqCst);
        result
    })
    .await
    .map_err(|e| e.to_string())??;
    Ok(GL_Status_Build(&app))
}

fn GL_Cleanup_Run() {
    let Some(dir) = GL_Config::GL_Config_Dir() else {
        return;
    };
    let path = dir.join(GL_Config::GL_Settings_File);
    let mut s = GL_Settings::GL_Load(&path);
    if s.installed.is_empty() {
        return;
    }
    GL_Buddy::GL_Buddy_Clean(&mut s.installed);
    let _ = s.GL_Save(&path);
}

fn main() {
    if std::env::args().skip(1).any(|a| a == GL_Cleanup_Flag) {
        GL_Cleanup_Run();
        return;
    }
    #[cfg(not(windows))]
    for name in GL_Linux::GL_Linux_Webview {
        if std::env::var_os(name).is_none() {
            std::env::set_var(name, "1");
        }
    }
    tauri::Builder::default()
        .plugin(tauri_plugin_single_instance::init(|app, _, _| {
            if let Some(window) = app.get_webview_window(GL_Window_Main) {
                let _ = window.unminimize();
                let _ = window.set_focus();
            }
        }))
        .plugin(tauri_plugin_dialog::init())
        .plugin(tauri_plugin_updater::Builder::new().build())
        .setup(|app| {
            let config_dir = app.path().app_config_dir()?;
            let settings_path = config_dir.join(GL_Config::GL_Settings_File);
            let settings = GL_Settings::GL_Load(&settings_path);
            app.manage(GL_State {
                settings_path,
                settings: Mutex::new(settings),
                memory_total: GL_Memory::GL_Memory_Total(),
                busy: AtomicBool::new(false),
                updating: AtomicBool::new(false),
                update_text: Mutex::new(None),
                update_offer: Mutex::new(None),
                fixes_busy: AtomicBool::new(false),
                pzo_busy: AtomicBool::new(false),
                child_running: Arc::new(AtomicBool::new(false)),
                bundle_dir: app.path().resource_dir().ok().map(|d| d.join(GL_Buddy::GL_Bundle_Folder)),
                buddy_config: Some(config_dir.join(GL_Buddy::GL_Buddy_Config)),
                addons_skip: AtomicBool::new(false),
            });
            tauri::async_runtime::spawn(GL_Update::GL_Update_Run(app.handle().clone()));
            GL_Fixes::GL_Fixes_Start(app.handle());
            GL_Pzo::GL_Pzo_Start(app.handle());
            Ok(())
        })
        .invoke_handler(tauri::generate_handler![
            GL_Status_Get,
            GL_Option_Set,
            GL_Preset_Set,
            GL_Game_Locate,
            GL_Play,
            GL_Update_Accept,
            GL_Update_Later,
            GL_Link_Open
        ])
        .run(tauri::generate_context!())
        .expect("Gemini failed to start");
}
