package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.visual.HumanVisual", methodName = "getBeardModel")
public final class GM_Skeletons_Beard_Patch {
    private GM_Skeletons_Beard_Patch() {
    }

    @Patch.OnExit
    public static void GM_Exit(@Patch.This Object visual, @Patch.Return(readOnly = false) String beard) {
        beard = GM_Skeletons.GM_Is(visual) ? GM_Skeletons.GM_Beard : beard;
    }
}
