package GL_Java.GM_Races;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.visual.HumanVisual", methodName = "getSkinTexture")
public final class GM_Races_Skin_Patch {
    private GM_Races_Skin_Patch() {
    }

    @Patch.OnExit
    public static void GM_Exit(@Patch.This Object visual, @Patch.Return(readOnly = false) String skin) {
        skin = GM_Races.GM_Skeleton_Skin(visual, skin);
    }
}
