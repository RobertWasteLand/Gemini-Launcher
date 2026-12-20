package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.AttachedItems.AttachedWeaponDefinitions", methodName = "addRandomAttachedWeapon")
public final class GM_Skeletons_Stuck_Patch {
    private GM_Skeletons_Stuck_Patch() {
    }

    @Patch.OnEnter(skipOn = true)
    public static boolean GM_Enter(@Patch.Argument(0) Object zombie) {
        return GM_Skeletons.GM_Is(zombie);
    }
}
