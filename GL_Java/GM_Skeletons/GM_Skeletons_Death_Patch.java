package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoZombie", methodName = "onKilled")
public final class GM_Skeletons_Death_Patch {
    private GM_Skeletons_Death_Patch() {
    }

    @Patch.OnEnter
    public static void GM_Enter(@Patch.This Object zombie, @Patch.Argument(value = 2, readOnly = false) boolean gory) {
        gory = !GM_Skeletons.GM_Dying(zombie) && gory;
    }
}
