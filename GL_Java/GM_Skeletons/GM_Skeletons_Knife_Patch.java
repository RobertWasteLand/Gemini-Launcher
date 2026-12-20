package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.CombatManager", methodName = "applyKnifeDeathEffect")
public final class GM_Skeletons_Knife_Patch {
    private GM_Skeletons_Knife_Patch() {
    }

    @Patch.OnEnter(skipOn = true)
    public static boolean GM_Enter(@Patch.Argument(1) Object zombie) {
        return GM_Skeletons.GM_Is(zombie);
    }
}
