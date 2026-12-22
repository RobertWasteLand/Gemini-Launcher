package GL_Java.GM_Skeletons;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Method;
import zombie.ZomboidFileSystem;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.iso.IsoMovingObject;
import zombie.network.GameClient;

public final class GM_Skeletons {
    static final String GM_Pack_Mod = "GM_Skeletons";
    static final String GM_Hair = "Bald";
    static final String GM_Beard = "";
    static final String GM_Guard = "GM_Army_Guard";
    static final long GM_Report_Ms = 200L;
    static final String[][] GM_Hooks = {
        {"zombie.characters.IsoZombie", "setSkeleton", "1"},
        {"zombie.characters.IsoZombie", "DoZombieInventory", "1"},
        {"zombie.characters.IsoZombie", "onKilled", "3"},
        {"zombie.characters.IsoZombie", "Hit", "6"},
        {"zombie.characters.IsoZombie", "updateVocalProperties", "0"},
        {"zombie.characters.IsoZombie", "RespondToSound", "0"},
        {"zombie.characters.IsoZombie", "shouldDoFenceLunge", "0"},
        {"zombie.characters.IsoZombie", "setBecomeCrawler", "1"},
        {"zombie.characters.IsoZombie", "updateSearchForCorpse", "0"},
        {"zombie.characters.IsoZombie", "addBloodFromVehicleImpact", "1"},
        {"zombie.characters.IsoZombie", "handleLandingImpact", "1"},
        {"zombie.characters.FallDamage", "isMoreThanLightFall", "0"},
        {"zombie.characters.IsoZombie", "spotted", "2"},
        {"zombie.characters.AttachedItems.AttachedWeaponDefinitions", "addRandomAttachedWeapon", "1"},
        {"zombie.characterTextures.BloodClothingType", "addBlood", "5"},
        {"zombie.CombatManager", "attackCollisionCheck", "4"},
        {"zombie.CombatManager", "splash", "3"},
        {"zombie.CombatManager", "applyKnifeDeathEffect", "2"},
        {"zombie.inventory.types.HandWeapon", "setBloodLevel", "1"},
        {"zombie.core.skinnedmodel.visual.HumanVisual", "getHairModel", "0"},
        {"zombie.core.skinnedmodel.visual.HumanVisual", "getBeardModel", "0"},
        {"zombie.ai.states.PathFindState", "execute", "1"},
        {"zombie.ai.states.WalkTowardNetworkState", "execute", "1"},
        {"zombie.network.packets.character.ZombieSynchronizationPacket", "parse", "2"},
    };
    private static volatile VarHandle GM_Flag;
    private static volatile boolean GM_On;
    private static boolean GM_Started;
    private static boolean GM_In_Swing;
    private static boolean GM_On_Bones;
    private static boolean GM_Landing;
    private static IsoZombie GM_Facing;
    private static float GM_Facing_X;
    private static float GM_Facing_Y;

    private GM_Skeletons() {
    }

    public static void GM_Lua_Load() {
        if (!GM_Started) {
            GM_Started = true;
            GM_Prepare();
        }
        boolean on = GM_Wanted();
        if (on && !GM_On) {
            System.out.println("[GL_Java] GM_Skeletons active");
        }
        GM_On = on;
    }

    private static boolean GM_Wanted() {
        try {
            return GM_Flag != null && ZomboidFileSystem.instance.getModIDs().contains(GM_Pack_Mod);
        } catch (RuntimeException | LinkageError e) {
            GM_Flag = null;
            GM_Off("the mods of the world cannot be read (" + e + ")");
            return false;
        }
    }

    private static void GM_Prepare() {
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
        if (!GM_On || flag == null || !skeleton || !(zombie instanceof IsoZombie z)) {
            return false;
        }
        try {
            if (!z.isSkeleton()) {
                flag.set(z, true);
                z.bloodSplatAmount = 0;
                z.clearAttachedItems();
                z.getHumanVisual().removeBlood();
                for (ItemVisual item : z.getItemVisuals()) {
                    item.removeBlood();
                }
                z.resetModel();
            }
            return true;
        } catch (Throwable t) {
            GM_Flag = null;
            GM_On = false;
            GM_Off("the skeleton switch failed (" + t + ")");
            return false;
        }
    }

    public static boolean GM_Is(Object body) {
        return GM_On && (body instanceof IsoZombie z && z.isSkeleton() || body instanceof HumanVisual v && v.isSkeleton());
    }

    public static boolean GM_Busy(Object zombie, Object seen) {
        if (!GM_Is(zombie)) {
            return false;
        }
        IsoZombie z = (IsoZombie) zombie;
        return z.getTarget() != null && z.getTarget() != seen && !(GameClient.client && z.isRemoteZombie());
    }

    public static void GM_Told(Object zombie, Object seen, boolean told) {
        if (!told || seen == null || !GM_Is(zombie)) {
            return;
        }
        IsoZombie z = (IsoZombie) zombie;
        IsoMovingObject target = z.getTarget();
        if (target == seen && !(GameClient.client && z.isRemoteZombie())) {
            z.timeSinceSeenFlesh = 0.0f;
            z.lastTargetSeenX = (int) Math.floor(target.getX());
            z.lastTargetSeenY = (int) Math.floor(target.getY());
            z.lastTargetSeenZ = (int) Math.floor(target.getZ());
        }
    }

    public static boolean GM_Dying(Object zombie) {
        if (!GM_Is(zombie)) {
            return false;
        }
        ((IsoZombie) zombie).setDoDeathSound(false);
        return true;
    }

    public static void GM_Swing(boolean on) {
        GM_In_Swing = on;
        GM_On_Bones = false;
    }

    public static void GM_Hit(Object zombie) {
        GM_On_Bones = GM_In_Swing && GM_Is(zombie);
    }

    public static boolean GM_Bones() {
        return GM_On_Bones;
    }

    public static void GM_Land(Object zombie, boolean done) {
        GM_Landing = !done && GM_Is(zombie);
    }

    public static boolean GM_Lands() {
        return GM_Landing;
    }

    public static void GM_Step(Object body) {
        GM_Facing = GM_Is(body) && ((IsoZombie) body).getVariableBoolean(GM_Guard) ? (IsoZombie) body : null;
        if (GM_Facing != null) {
            GM_Facing_X = GM_Facing.getForwardDirectionX();
            GM_Facing_Y = GM_Facing.getForwardDirectionY();
        }
    }

    public static void GM_Stepped() {
        if (GM_Facing != null && (GM_Facing_X != 0.0f || GM_Facing_Y != 0.0f)) {
            GM_Facing.setForwardDirection(GM_Facing_X, GM_Facing_Y);
        }
        GM_Facing = null;
    }

    public static void GM_Report() {
        if (GM_On) {
            GameClient.instance.sendZombieTimer.setUpdatePeriod(GM_Report_Ms);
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
