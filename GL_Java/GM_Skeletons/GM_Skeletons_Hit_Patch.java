package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoZombie", methodName = "Hit")
public final class GM_Skeletons_Hit_Patch {
    private GM_Skeletons_Hit_Patch() {
    }

    @Patch.OnEnter
    public static void GM_Enter(@Patch.This Object zombie) {
        GM_Skeletons.GM_Hit(zombie);
    }
}
