package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.CombatManager", methodName = "attackCollisionCheck")
public final class GM_Skeletons_Swing_Patch {
    private GM_Skeletons_Swing_Patch() {
    }

    @Patch.OnEnter
    public static void GM_Enter() {
        GM_Skeletons.GM_Swing(true);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void GM_Exit() {
        GM_Skeletons.GM_Swing(false);
    }
}
