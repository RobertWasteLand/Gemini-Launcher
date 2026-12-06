package GL_Java.GM_Races;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.fboRenderChunk.FBORenderCell", methodName = "renderMovingObject")
public final class GM_Races_Shadow_Object_Patch {
    private GM_Races_Shadow_Object_Patch() {
    }

    @Patch.OnEnter
    public static void GM_Enter(@Patch.Argument(0) Object object) {
        GM_Races.GM_Shadow_Start(object);
    }

    @Patch.OnExit
    public static void GM_Exit() {
        GM_Races.GM_Shadow_End();
    }
}
