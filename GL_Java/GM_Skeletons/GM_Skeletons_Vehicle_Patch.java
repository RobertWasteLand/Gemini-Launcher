package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoZombie", methodName = "addBloodFromVehicleImpact")
public final class GM_Skeletons_Vehicle_Patch {
    private GM_Skeletons_Vehicle_Patch() {
    }

    @Patch.OnEnter(skipOn = true)
    public static boolean GM_Enter(@Patch.This Object zombie) {
        return GM_Skeletons.GM_Is(zombie);
    }
}
