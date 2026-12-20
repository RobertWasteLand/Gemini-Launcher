use serde::Serialize;

use crate::GL_Config::GL_Settings;
use crate::GL_Memory;

pub enum GL_Option_Kind {
    Toggle,
    Choice,
}

pub struct GL_Option {
    pub id: &'static str,
    pub label: &'static str,
    pub kind: GL_Option_Kind,
    pub default: &'static str,
    pub author: Option<&'static str>,
}

#[derive(Serialize)]
pub struct GL_Choice {
    pub value: String,
    pub label: String,
}

pub struct GL_Launch_Plan {
    pub jvm: Vec<String>,
    pub game: Vec<String>,
    pub priority: bool,
    pub memory: u64,
}

pub const GL_Option_Memory: &str = "GL_Memory";
pub const GL_Option_Priority: &str = "GL_Priority";
pub const GL_Option_Debug: &str = "GL_Debug";
pub const GL_Arg_Debug: &str = "-debug";
pub const GL_Option_Fewer: &str = "GM_Particles_Fewer";
pub const GL_Arg_Fewer: &str = "-DGM_Particles_Fewer=true";
pub const GL_Option_ReShade: &str = "GL_ReShade";
pub const GL_Option_Patches: &str = "GL_Patches";
pub const GL_Option_Fixes: &str = "GL_Fixes";
pub const GL_Option_Pzo: &str = "GL_Pzo";
pub const GL_Option_Patcher: &str = "GL_Patcher";
const GL_Value_Auto: &str = "auto";
pub const GL_Value_On: &str = "true";
pub const GL_Value_Off: &str = "false";

const GL_Options_Windows: [&str; 3] = [GL_Option_Priority, GL_Option_ReShade, GL_Option_Pzo];

pub const GL_Options: &[GL_Option] = &[
    GL_Option {
        id: GL_Option_Memory,
        label: "Game Memory",
        kind: GL_Option_Kind::Choice,
        default: GL_Value_Auto,
        author: None,
    },
    GL_Option {
        id: GL_Option_Priority,
        label: "Higher Priority",
        kind: GL_Option_Kind::Toggle,
        default: GL_Value_Off,
        author: None,
    },
    GL_Option {
        id: GL_Option_Debug,
        label: "Debug Mode",
        kind: GL_Option_Kind::Toggle,
        default: GL_Value_Off,
        author: None,
    },
    GL_Option {
        id: GL_Option_Fewer,
        label: "Fewer Particles",
        kind: GL_Option_Kind::Toggle,
        default: GL_Value_Off,
        author: None,
    },
    GL_Option {
        id: GL_Option_ReShade,
        label: "ReShade",
        kind: GL_Option_Kind::Toggle,
        default: GL_Value_On,
        author: Some("crosire"),
    },
    GL_Option {
        id: GL_Option_Patches,
        label: "Patches",
        kind: GL_Option_Kind::Toggle,
        default: GL_Value_On,
        author: None,
    },
    GL_Option {
        id: GL_Option_Fixes,
        label: "Minidoracat Patcher",
        kind: GL_Option_Kind::Toggle,
        default: GL_Value_On,
        author: Some("Minidoracat"),
    },
    GL_Option {
        id: GL_Option_Pzo,
        label: "PZ Optimization",
        kind: GL_Option_Kind::Toggle,
        default: GL_Value_Off,
        author: Some("xD3I"),
    },
    GL_Option {
        id: GL_Option_Patcher,
        label: "Robert Patcher",
        kind: GL_Option_Kind::Toggle,
        default: GL_Value_Off,
        author: Some("Robert"),
    },
];

pub fn GL_Option_Offered(id: &str, windows: bool) -> bool {
    windows || !GL_Options_Windows.contains(&id)
}

pub fn GL_Options_Here() -> impl Iterator<Item = &'static GL_Option> {
    GL_Options.iter().filter(|o| GL_Option_Offered(o.id, cfg!(windows)))
}

pub fn GL_Option_Find(id: &str) -> Option<&'static GL_Option> {
    GL_Options_Here().find(|o| o.id == id)
}

pub fn GL_Option_Choices(option: &GL_Option, total: u64) -> Vec<GL_Choice> {
    match option.id {
        GL_Option_Memory => {
            let mut out = vec![GL_Choice {
                value: GL_Value_Auto.to_owned(),
                label: format!("Auto ({} GB)", GL_Memory::GL_Memory_Auto(total)),
            }];
            out.extend(GL_Memory::GL_Memory_Choices(total).into_iter().map(|size| GL_Choice {
                value: size.to_string(),
                label: format!("{size} GB"),
            }));
            out
        }
        _ => Vec::new(),
    }
}

pub fn GL_Option_Valid(option: &GL_Option, value: &str, total: u64) -> bool {
    match option.kind {
        GL_Option_Kind::Toggle => value == GL_Value_On || value == GL_Value_Off,
        GL_Option_Kind::Choice => GL_Option_Choices(option, total).iter().any(|c| c.value == value),
    }
}

pub fn GL_Option_Value(settings: &GL_Settings, option: &GL_Option, total: u64) -> String {
    settings
        .options
        .get(option.id)
        .filter(|value| GL_Option_Valid(option, value, total))
        .cloned()
        .unwrap_or_else(|| option.default.to_owned())
}

pub fn GL_Option_On(settings: &GL_Settings, id: &str) -> bool {
    GL_Option_Find(id).is_some_and(|option| GL_Option_Value(settings, option, 0) == GL_Value_On)
}

pub fn GL_Patch_On(settings: &GL_Settings, id: &str) -> bool {
    GL_Option_On(settings, GL_Option_Patches) && GL_Option_On(settings, id)
}

pub fn GL_Launch_Build(settings: &GL_Settings, total: u64) -> GL_Launch_Plan {
    let memory_option = GL_Option_Find(GL_Option_Memory).expect("memory option");
    let memory = GL_Memory::GL_Memory_Resolve(&GL_Option_Value(settings, memory_option, total), total);
    let mut game = Vec::new();
    if GL_Option_On(settings, GL_Option_Debug) {
        game.push(GL_Arg_Debug.to_owned());
    }
    let mut jvm = vec![GL_Memory::GL_Memory_Arg(memory)];
    if GL_Option_On(settings, GL_Option_Fewer) {
        jvm.push(GL_Arg_Fewer.to_owned());
    }
    GL_Launch_Plan {
        jvm,
        game,
        priority: GL_Option_On(settings, GL_Option_Priority),
        memory,
    }
}

pub fn GL_Launch_Agents(pzo: Option<String>, fixes: Option<String>, buddy: Option<String>) -> Vec<String> {
    pzo.into_iter().chain(fixes).chain(buddy).collect()
}
