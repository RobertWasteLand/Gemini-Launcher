package GL_Java.GL_Core;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.modding.ActiveMods", methodName = "renderUI")
public final class GL_Loading_Patch {
    private GL_Loading_Patch() {
    }

    @Patch.OnEnter
    public static void GL_Enter() {
        GL_Loading.GL_Draw();
    }
}
