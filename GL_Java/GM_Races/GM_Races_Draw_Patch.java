package GL_Java.GM_Races;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.model.Model", methodName = "DrawSolid")
public final class GM_Races_Draw_Patch {
    private GM_Races_Draw_Patch() {
    }

    @Patch.OnEnter
    public static void GM_Enter(@Patch.Argument(1) Object data) {
        GM_Races.GM_Draw_Start(data);
    }

    @Patch.OnExit
    public static void GM_Exit() {
        GM_Races.GM_Draw_End();
    }
}
