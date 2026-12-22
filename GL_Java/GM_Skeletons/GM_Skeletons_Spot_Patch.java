package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoZombie", methodName = "spotted")
public final class GM_Skeletons_Spot_Patch {
    private GM_Skeletons_Spot_Patch() {
    }

    @Patch.OnEnter(skipOn = true)
    public static boolean GM_Enter(@Patch.This Object zombie, @Patch.Argument(0) Object seen) {
        return GM_Skeletons.GM_Busy(zombie, seen);
    }

    @Patch.OnExit
    public static void GM_Exit(@Patch.This Object zombie, @Patch.Argument(0) Object seen, @Patch.Argument(1) boolean told) {
        GM_Skeletons.GM_Told(zombie, seen, told);
    }
}
