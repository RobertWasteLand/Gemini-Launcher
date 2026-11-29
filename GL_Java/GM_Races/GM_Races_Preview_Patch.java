package GL_Java.GM_Races;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.advancedanimation.AnimatedModel", methodName = "DrawCharSingular")
public final class GM_Races_Preview_Patch {
    private GM_Races_Preview_Patch() {
    }

    @Patch.OnEnter
    public static void GM_Enter(@Patch.Argument(0) Object data) {
        GM_Races.GM_Draw_Start(data);
    }

    @Patch.OnExit
    public static void GM_Exit() {
        GM_Races.GM_Draw_End();
    }
}
