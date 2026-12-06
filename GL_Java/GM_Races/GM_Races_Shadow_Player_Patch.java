package GL_Java.GM_Races;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.fboRenderChunk.FBORenderCell", methodName = "renderPlayer")
public final class GM_Races_Shadow_Player_Patch {
    private GM_Races_Shadow_Player_Patch() {
    }

    @Patch.OnEnter
    public static void GM_Enter(@Patch.Argument(1) Object player) {
        GM_Races.GM_Shadow_Start(player);
    }

    @Patch.OnExit
    public static void GM_Exit() {
        GM_Races.GM_Shadow_End();
    }
}
