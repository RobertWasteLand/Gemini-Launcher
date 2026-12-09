package GL_Java.GM_Skeletons;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Method;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.visual.HumanVisual;

public final class GM_Skeletons {
    static final String GM_Hair = "Bald";
    static final String[][] GM_Hooks = {
        {"zombie.Lua.LuaManager", "LoadDirBase", "0"},
        {"zombie.characters.IsoZombie", "setSkeleton", "1"},
    };
    private static volatile VarHandle GM_Flag;
    private static boolean GM_Started;

    private GM_Skeletons() {
    }

    public static void GM_Lua_Load() {
        if (GM_Started) {
            return;
        }
        GM_Started = true;
        System.out.println("[GL_Java] GM_Skeletons active");
        for (String[] hook : GM_Hooks) {
            if (!GM_Has(hook[0], hook[1], Integer.parseInt(hook[2]))) {
                GM_Off(hook[0] + "." + hook[1] + " is missing");
                return;
            }
        }
        try {
            GM_Flag = MethodHandles.privateLookupIn(IsoZombie.class, MethodHandles.lookup()).findVarHandle(IsoZombie.class, "isSkeleton", boolean.class);
        } catch (ReflectiveOperationException | RuntimeException e) {
            GM_Off("the skeleton flag cannot be set (" + e + ")");
        }
    }

    public static boolean GM_Set(Object zombie, boolean skeleton) {
        VarHandle flag = GM_Flag;
        if (flag == null || !skeleton || !(zombie instanceof IsoZombie z)) {
            return false;
        }
        try {
            if (!z.isSkeleton()) {
                flag.set(z, true);
                HumanVisual visual = z.getHumanVisual();
                visual.setHairModel(GM_Hair);
                visual.setBeardModel("");
                z.resetModel();
            }
            return true;
        } catch (Throwable t) {
            GM_Flag = null;
            GM_Off("the skeleton switch failed (" + t + ")");
            return false;
        }
    }

    private static boolean GM_Has(String name, String method, int count) {
        try {
            for (Method m : Class.forName(name, false, GM_Skeletons.class.getClassLoader()).getDeclaredMethods()) {
                if (m.getName().equals(method) && m.getParameterCount() == count) {
                    return true;
                }
            }
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
        return false;
    }

    private static void GM_Off(String why) {
        System.out.println("[GL_Java] GM_Skeletons off: " + why);
    }
}
