package GL_Java.GM_Races;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.fboRenderChunk.FBORenderShadows", methodName = "addShadow")
public final class GM_Races_Shadow_Patch {
    private GM_Races_Shadow_Patch() {
    }

    @Patch.OnEnter
    public static void GM_Enter(@Patch.Argument(value = 0, readOnly = false) float x, @Patch.Argument(value = 1, readOnly = false) float y, @Patch.Argument(value = 4, readOnly = false) float w, @Patch.Argument(value = 5, readOnly = false) float fm, @Patch.Argument(value = 6, readOnly = false) float bm, @Patch.Argument(value = 11, readOnly = false) boolean animal) {
        float[] small = animal ? null : GM_Races.GM_Shadow_Fit(x, y, w, fm, bm);
        if (small != null) {
            x = small[0];
            y = small[1];
            w = small[2];
            fm = small[3];
            bm = small[4];
            animal = true;
        }
    }
}
