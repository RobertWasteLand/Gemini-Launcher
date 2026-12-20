package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.FallDamage", methodName = "isMoreThanLightFall")
public final class GM_Skeletons_Fall_Patch {
    private GM_Skeletons_Fall_Patch() {
    }

    @Patch.OnEnter(skipOn = true)
    public static boolean GM_Enter() {
        return GM_Skeletons.GM_Lands();
    }
}
