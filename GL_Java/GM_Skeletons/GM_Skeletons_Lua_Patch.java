package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.Lua.LuaManager", methodName = "LoadDirBase", strictMatch = true)
public final class GM_Skeletons_Lua_Patch {
    private GM_Skeletons_Lua_Patch() {
    }

    @Patch.OnEnter
    public static void GM_Enter() {
        GM_Skeletons.GM_Lua_Load();
    }
}
