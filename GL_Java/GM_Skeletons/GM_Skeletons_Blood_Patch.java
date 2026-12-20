package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characterTextures.BloodClothingType", methodName = "addBlood")
public final class GM_Skeletons_Blood_Patch {
    private GM_Skeletons_Blood_Patch() {
    }

    @Patch.OnEnter(skipOn = true)
    public static boolean GM_Enter(@Patch.Argument(1) float intensity, @Patch.Argument(2) Object visual) {
        return GM_Skeletons.GM_Bones() || GM_Skeletons.GM_Is(visual);
    }
}
