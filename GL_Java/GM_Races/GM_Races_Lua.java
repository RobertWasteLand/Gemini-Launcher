package GL_Java.GM_Races;

import se.krka.kahlua.integration.annotations.LuaMethod;

public final class GM_Races_Lua {
    public GM_Races_Lua() {
    }

    @LuaMethod(name = "GM_Race_Define", global = true)
    public Object GM_Race_Define(Object... args) {
        try {
            Object name = args != null && args.length > 0 ? args[0] : null;
            Object table = args != null && args.length > 1 ? args[1] : null;
            return GM_Races.GM_Define(name, table) ? Boolean.TRUE : null;
        } catch (Throwable t) {
            GM_Races.GM_Off("GM_Race_Define failed (" + t + ")");
            return null;
        }
    }

    @LuaMethod(name = "GM_Race_Dump", global = true)
    public Object GM_Race_Dump(Object... args) {
        try {
            return GM_Races_Dump.GM_Start();
        } catch (Throwable t) {
            return null;
        }
    }
}
