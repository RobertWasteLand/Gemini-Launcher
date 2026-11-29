package GL_Java.GM_Races;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.model.ModelInstanceRenderData", methodName = "makeBoneTransform")
public final class GM_Races_Bone_Patch {
    private GM_Races_Bone_Patch() {
    }

    @Patch.OnExit
    public static void GM_Exit(@Patch.Argument(0) Object player, @Patch.Argument(1) String bone, @Patch.Argument(2) Object transform) {
        GM_Races.GM_Bone(player, bone, transform);
    }
}
