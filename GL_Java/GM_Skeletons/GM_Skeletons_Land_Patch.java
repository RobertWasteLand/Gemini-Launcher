package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoZombie", methodName = "handleLandingImpact")
public final class GM_Skeletons_Land_Patch {
    private GM_Skeletons_Land_Patch() {
    }

    @Patch.OnEnter
    public static void GM_Enter(@Patch.This Object zombie) {
        GM_Skeletons.GM_Land(zombie, false);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void GM_Exit(@Patch.This Object zombie) {
        GM_Skeletons.GM_Land(zombie, true);
    }
}
