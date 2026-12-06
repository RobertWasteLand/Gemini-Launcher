package GL_Java.GM_Races;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.advancedanimation.AnimatedModel", methodName = "calculateShadowParams")
public final class GM_Races_Shadow_Model_Patch {
    private GM_Races_Shadow_Model_Patch() {
    }

    @Patch.OnExit
    public static void GM_Exit(@Patch.Argument(0) Object shadow, @Patch.Argument(1) boolean ragdoll, @Patch.This Object model) {
        GM_Races.GM_Shadow_Corpse(model, shadow, ragdoll);
    }
}
