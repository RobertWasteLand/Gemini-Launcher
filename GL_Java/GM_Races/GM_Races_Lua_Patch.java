package GL_Java.GM_Races;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.Lua.LuaManager", methodName = "LoadDirBase", strictMatch = true)
public final class GM_Races_Lua_Patch {
    private GM_Races_Lua_Patch() {
    }

    @Patch.OnEnter
    public static void GM_Enter() {
        GM_Races.GM_Lua_Load();
    }
}
