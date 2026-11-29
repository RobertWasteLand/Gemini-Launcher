package GL_Java.GM_Races;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.IHumanVisual;

public final class GM_Races {
    static final boolean GM_Dev = Boolean.getBoolean("GL_Dev");
    static final String GM_Skin_Root = "GM_Races/";
    static final String[] GM_Skeleton_Skins = {"SkeletonBurned", "Skeleton", "SkeletonMuscle"};
    static final String[][] GM_Hooks = {
        {"zombie.Lua.LuaManager", "LoadDirBase", "0"},
        {"zombie.core.skinnedmodel.advancedanimation.AnimatedModel$AnimatedModelInstanceRenderData", "initMatrixPalette", "0"},
        {"zombie.core.skinnedmodel.model.ModelInstanceRenderData", "makeBoneTransform", "3"},
        {"zombie.core.skinnedmodel.model.Model", "DrawSolid", "2"},
        {"zombie.core.skinnedmodel.advancedanimation.AnimatedModel", "DrawCharSingular", "1"},
        {"zombie.core.skinnedmodel.visual.HumanVisual", "getSkinTexture", "0"},
    };
    static final String[][] GM_Fields = {
        {"zombie.core.skinnedmodel.visual.HumanVisual", "skinTextureName"},
        {"zombie.core.skinnedmodel.model.VertexBufferObject", "handle"},
        {"zombie.core.skinnedmodel.model.VertexBufferObject", "elements"},
        {"zombie.core.skinnedmodel.model.VertexBufferObject", "vertexFormat"},
    };
    static volatile GM_Races_Race[] GM_Now = new GM_Races_Race[0];
    private static final Map<String, GM_Races_Race> GM_Defined = new LinkedHashMap<>();
    private static final Set<String> GM_Noted = new HashSet<>();
    private static volatile boolean GM_Off_Now;
    private static boolean GM_Started;
    private static VarHandle GM_Skin_Name;
    static Field GM_Vbo_Handle;
    static Field GM_Vbo_Elements;
    static Field GM_Vbo_Format;

    private GM_Races() {
    }

    public static void GM_Lua_Load() {
        try {
            if (!GM_Started) {
                GM_Started = true;
                System.out.println("[GL_Java] GM_Races active");
                GM_Check();
                if (!GM_Off_Now) {
                    GM_Races_Copy.GM_Masks_Load();
                }
            }
            synchronized (GM_Defined) {
                GM_Defined.clear();
                GM_Now = new GM_Races_Race[0];
            }
            GM_Races_Shape.GM_Clear();
        } catch (Throwable t) {
            GM_Off("the Lua load failed (" + t + ")");
        }
    }

    private static void GM_Check() {
        for (String[] hook : GM_Hooks) {
            if (!GM_Has(hook[0], hook[1], Integer.parseInt(hook[2]))) {
                GM_Off(hook[0] + "." + hook[1] + " is missing");
                return;
            }
        }
        String why = GM_Bind();
        if (why != null) {
            GM_Off(why);
        }
    }

    static String GM_Bind() {
        Field[] found = new Field[GM_Fields.length];
        for (int i = 0; i < GM_Fields.length; i++) {
            try {
                found[i] = Class.forName(GM_Fields[i][0], false, GM_Races.class.getClassLoader()).getDeclaredField(GM_Fields[i][1]);
                found[i].setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                return GM_Fields[i][0] + "." + GM_Fields[i][1] + " is missing";
            }
        }
        try {
            GM_Skin_Name = MethodHandles.privateLookupIn(HumanVisual.class, MethodHandles.lookup()).unreflectVarHandle(found[0]);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return "the skin name cannot be read (" + e + ")";
        }
        GM_Vbo_Handle = found[1];
        GM_Vbo_Elements = found[2];
        GM_Vbo_Format = found[3];
        return null;
    }

    private static boolean GM_Has(String name, String method, int count) {
        try {
            for (Method m : Class.forName(name, false, GM_Races.class.getClassLoader()).getDeclaredMethods()) {
                if (m.getName().equals(method) && m.getParameterCount() == count) {
                    return true;
                }
            }
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
        return false;
    }

    static boolean GM_Define(Object name, Object table) {
        if (GM_Off_Now) {
            return false;
        }
        if (!(name instanceof String text) || text.isEmpty()) {
            GM_Note("GM_Race_Define", "the name should be text");
            return false;
        }
        GM_Races_Race race = GM_Races_Race.GM_Read(text, table);
        if (race == null) {
            return false;
        }
        synchronized (GM_Defined) {
            GM_Defined.put(text, race);
            GM_Now = GM_Defined.values().toArray(new GM_Races_Race[0]);
        }
        GM_Races_Shape.GM_Clear();
        return true;
    }

    static GM_Races_Race GM_Race_Of_Instance(Object instance) {
        if (GM_Now.length == 0 || GM_Off_Now || !(instance instanceof ModelInstance m)) {
            return null;
        }
        Object who = m.character;
        if (who == null) {
            ModelInstance root = m;
            while (root.parent != null) {
                root = root.parent;
            }
            who = root.character != null ? root.character : root.getOwner();
        }
        return who instanceof IHumanVisual h ? GM_Race_Of(h.getHumanVisual()) : null;
    }

    static GM_Races_Race GM_Race_Of(Object visual) {
        GM_Races_Race[] races = GM_Now;
        if (races.length == 0 || GM_Off_Now || !(visual instanceof HumanVisual v)) {
            return null;
        }
        String skin = (String) GM_Skin_Name.get(v);
        if (skin == null || !skin.startsWith(GM_Skin_Root)) {
            return null;
        }
        for (GM_Races_Race race : races) {
            if (skin.startsWith(race.skin)) {
                return v.isSkeleton() ? null : race;
            }
        }
        return null;
    }

    public static String GM_Skeleton_Skin(Object visual, String skin) {
        try {
            if (skin == null || !skin.startsWith(GM_Skin_Root) || GM_Off_Now || !(visual instanceof HumanVisual v) || !v.isSkeleton()) {
                return skin;
            }
            return GM_Skeleton_Skins[Math.max(0, Math.min(GM_Skeleton_Skins.length - 1, v.getSkinTextureIndex()))];
        } catch (Throwable t) {
            GM_Off("the skeleton skin failed (" + t + ")");
            return skin;
        }
    }

    public static boolean GM_Drawn_Bone(Object player, int bone, float[] out) {
        try {
            return !GM_Off_Now && GM_Races_Shape.GM_Drawn(player, bone, out);
        } catch (Throwable t) {
            return false;
        }
    }

    public static void GM_Palette(Object data) {
        GM_Races_Shape.GM_Palette(data);
    }

    public static void GM_Bone(Object player, String bone, Object transform) {
        GM_Races_Shape.GM_Bone(player, bone, transform);
    }

    public static void GM_Draw_Start(Object data) {
        GM_Races_Copy.GM_Draw_Start(data);
    }

    public static void GM_Draw_End() {
        GM_Races_Copy.GM_Put_Back();
    }

    static void GM_Off(String why) {
        if (GM_Off_Now) {
            return;
        }
        GM_Off_Now = true;
        GM_Races_Shape.GM_Poses.clear();
        GM_Races_Shape.GM_Shaped.clear();
        System.out.println("[GL_Java] GM_Races off: " + why);
    }

    static boolean GM_Is_Off() {
        return GM_Off_Now;
    }

    static void GM_Note(String name, String problem) {
        synchronized (GM_Noted) {
            if (!GM_Noted.add(name + "\n" + problem)) {
                return;
            }
        }
        System.out.println("[GL_Java] GM_Races: " + name + ": " + problem);
    }
}
