package GL_Java.GM_Environment;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.iso.IsoObject;

@Patch(className = "zombie.iso.fboRenderChunk.FBORenderCell", methodName = "renderSeamFix2_Floor")
public final class GM_Joins_Patch {
    private GM_Joins_Patch() {
    }

    @Patch.OnEnter
    public static void GM_Enter(@Patch.Argument(0) IsoObject object, @Patch.Argument(4) Object color) {
        GM_Environment.GM_Bank_Joins(object, color);
    }
}
