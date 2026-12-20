#[cfg(not(windows))]
use std::ffi::OsString;
use std::path::Path;
use std::process::{Child, Command, Stdio};
use std::time::SystemTime;

use sysinfo::{Process, ProcessRefreshKind, ProcessesToUpdate, System};
#[cfg(not(windows))]
use sysinfo::UpdateKind;

#[cfg(not(windows))]
use crate::GL_Linux::{GL_Linux_Env, GL_Linux_Game};
use crate::GL_ReShade::GL_ReShade_Env;
#[cfg(not(windows))]
use crate::GL_Steam::{GL_App_Id, GL_Game_Script};
use crate::GL_Steam::GL_Steam_Signed;
#[cfg(windows)]
use crate::GL_Steam::GL_Game_Exe;

fn GL_Process_Any(kind: ProcessRefreshKind, wanted: impl Fn(&Process) -> bool) -> bool {
    let mut sys = System::new();
    sys.refresh_processes_specifics(ProcessesToUpdate::All, true, kind);
    sys.processes().values().any(wanted)
}

fn GL_Process_Find(names: &[&str]) -> bool {
    GL_Process_Any(ProcessRefreshKind::nothing(), |p| {
        let name = p.name().to_string_lossy();
        names.iter().any(|n| name.eq_ignore_ascii_case(n))
    })
}

pub fn GL_Steam_Running() -> bool {
    GL_Process_Find(&["steam.exe", "steam"])
}

pub fn GL_Steam_Ready(started: Option<SystemTime>) -> bool {
    GL_Steam_Running() && GL_Steam_Signed(started)
}

#[cfg(windows)]
pub fn GL_Game_Running() -> bool {
    GL_Process_Find(&[GL_Game_Exe])
}

#[cfg(not(windows))]
pub fn GL_Game_Running() -> bool {
    let kind = ProcessRefreshKind::nothing().with_exe(UpdateKind::Always);
    GL_Process_Any(kind, |p| p.exe().is_some_and(GL_Linux_Game))
}

pub fn GL_Game_Args(jvm: &[String], game: &[String]) -> Vec<String> {
    let mut args = jvm.to_vec();
    args.push("--".to_owned());
    args.extend(game.iter().cloned());
    args
}

#[cfg(windows)]
pub fn GL_Process_Detach(cmd: &mut Command, priority: bool) {
    use std::os::windows::process::CommandExt;
    const GL_Flag_Detached: u32 = 0x0000_0008;
    const GL_Flag_Group: u32 = 0x0000_0200;
    const GL_Flag_Priority: u32 = 0x0000_8000;
    let flags = GL_Flag_Detached | GL_Flag_Group | if priority { GL_Flag_Priority } else { 0 };
    cmd.creation_flags(flags);
}

#[cfg(not(windows))]
pub fn GL_Process_Detach(cmd: &mut Command, _priority: bool) {
    use std::os::unix::process::CommandExt;
    cmd.process_group(0);
}

#[cfg(windows)]
pub fn GL_Process_Clean(_cmd: &mut Command) {}

#[cfg(not(windows))]
fn GL_Process_Env() -> Vec<(OsString, Option<OsString>)> {
    GL_Linux_Env(std::env::vars_os(), &std::env::var("APPDIR").unwrap_or_default())
}

#[cfg(not(windows))]
pub fn GL_Process_Clean(cmd: &mut Command) {
    for (name, value) in GL_Process_Env() {
        match value {
            Some(value) => cmd.env(name, value),
            None => cmd.env_remove(name),
        };
    }
}

#[cfg(windows)]
pub fn GL_Process_Reset() {}

#[cfg(not(windows))]
pub fn GL_Process_Reset() {
    for (name, value) in GL_Process_Env() {
        match value {
            Some(value) => std::env::set_var(name, value),
            None => std::env::remove_var(name),
        }
    }
}

pub fn GL_Process_Release(mut child: Child) {
    std::thread::spawn(move || child.wait());
}

pub fn GL_Link_Valid(url: &str) -> bool {
    url.strip_prefix("https://")
        .is_some_and(|rest| !rest.is_empty() && !rest.chars().any(|c| c.is_whitespace() || c.is_control() || c == '"'))
}

#[cfg(windows)]
pub fn GL_Link_Open(url: &str) -> std::io::Result<()> {
    Command::new("rundll32.exe")
        .args(["url.dll,FileProtocolHandler", url])
        .stdin(Stdio::null())
        .stdout(Stdio::null())
        .stderr(Stdio::null())
        .spawn()
        .map(drop)
}

#[cfg(not(windows))]
pub fn GL_Link_Open(url: &str) -> std::io::Result<()> {
    let mut cmd = Command::new("xdg-open");
    cmd.arg(url).stdin(Stdio::null()).stdout(Stdio::null()).stderr(Stdio::null());
    GL_Process_Clean(&mut cmd);
    cmd.spawn().map(GL_Process_Release)
}

#[cfg(windows)]
fn GL_Game_Command(dir: &Path) -> Command {
    let mut cmd = Command::new(dir.join(GL_Game_Exe));
    cmd.current_dir(dir);
    cmd
}

#[cfg(not(windows))]
fn GL_Game_Command(dir: &Path) -> Command {
    let home = dir.parent().unwrap_or(dir);
    let mut cmd = Command::new(home.join(GL_Game_Script));
    cmd.current_dir(home);
    GL_Process_Clean(&mut cmd);
    cmd.env("SteamAppId", GL_App_Id).env("SteamGameId", GL_App_Id);
    cmd
}

pub fn GL_Game_Spawn(dir: &Path, args: &[String], priority: bool, reshade: Option<&Path>, pzo: bool) -> std::io::Result<Child> {
    let mut cmd = GL_Game_Command(dir);
    cmd.args(args)
        .env_remove("_JAVA_OPTIONS")
        .stdin(Stdio::null())
        .stdout(Stdio::null())
        .stderr(Stdio::null());
    if let Some(base) = reshade {
        cmd.env(GL_ReShade_Env, base);
    }
    if pzo && cfg!(windows) {
        let old = std::env::var_os("PATH").unwrap_or_default();
        let paths = std::iter::once(dir.join("jre64").join("bin")).chain(std::env::split_paths(&old));
        if let Ok(path) = std::env::join_paths(paths) {
            cmd.env("PATH", path);
        }
    }
    GL_Process_Detach(&mut cmd, priority);
    cmd.spawn()
}
