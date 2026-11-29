package GL_Java.GM_Races;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.advancedanimation.AnimatedModel$AnimatedModelInstanceRenderData", methodName = "initMatrixPalette")
public final class GM_Races_Palette_Patch {
    private GM_Races_Palette_Patch() {
    }

    @Patch.OnExit
    public static void GM_Exit(@Patch.This Object self) {
        GM_Races.GM_Palette(self);
    }
}
