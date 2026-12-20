package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoZombie", methodName = "DoZombieInventory")
public final class GM_Skeletons_Loot_Patch {
    private GM_Skeletons_Loot_Patch() {
    }

    @Patch.OnEnter(skipOn = true)
    public static boolean GM_Enter(@Patch.This Object zombie, @Patch.Argument(0) boolean corpse) {
        return !corpse && GM_Skeletons.GM_Is(zombie);
    }
}
