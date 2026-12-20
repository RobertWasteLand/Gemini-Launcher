package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.CombatManager", methodName = "splash")
public final class GM_Skeletons_Splash_Patch {
    private GM_Skeletons_Splash_Patch() {
    }

    @Patch.OnEnter(skipOn = true)
    public static boolean GM_Enter(@Patch.Argument(0) Object target) {
        return GM_Skeletons.GM_Is(target);
    }
}
