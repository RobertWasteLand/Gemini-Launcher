use std::ffi::OsString;
use std::path::Path;

pub const GL_Linux_Webview: [&str; 2] = ["WEBKIT_DISABLE_DMABUF_RENDERER", "WEBKIT_DISABLE_COMPOSITING_MODE"];
const GL_Linux_Package: [&str; 5] = ["APPDIR", "APPIMAGE", "ARGV0", "OWD", "GTK_THEME"];
const GL_Linux_Game_Path: &str = "projectzomboid/ProjectZomboid64";
const GL_Linux_Log_Mark: &str = "[Logg";
const GL_Linux_Log_On: &str = "[Logged On";

pub fn GL_Linux_Env(vars: impl Iterator<Item = (OsString, OsString)>, package: &str) -> Vec<(OsString, Option<OsString>)> {
    if package.is_empty() {
        return Vec::new();
    }
    vars.filter_map(|(name, value)| {
        if GL_Linux_Package.iter().chain(&GL_Linux_Webview).any(|known| name == *known) {
            return Some((name, None));
        }
        let text = value.to_str()?;
        if !text.contains(package) {
            return None;
        }
        let kept: Vec<&str> = text
            .split(':')
            .filter(|part| !part.is_empty() && !Path::new(part).starts_with(package))
            .collect();
        Some((name, (!kept.is_empty()).then(|| kept.join(":").into())))
    })
    .collect()
}

pub fn GL_Linux_Signed(log: &str) -> bool {
    log.rfind(GL_Linux_Log_Mark).is_none_or(|at| log[at..].starts_with(GL_Linux_Log_On))
}

pub fn GL_Linux_Game(exe: &Path) -> bool {
    exe.ends_with(GL_Linux_Game_Path)
}
