package GL_Java.GL_Core;

import java.lang.reflect.Field;

import me.zed_0xff.zombie_buddy.Watermark;
import zombie.core.Core;

public final class GL_Core {
    private static boolean GL_Shown;
    private static boolean GL_Watermark_Done;

    private GL_Core() {
    }

    public static synchronized void GL_Marker_Print() {
        if (GL_Shown) {
            return;
        }
        GL_Shown = true;
        System.out.println("[GL_Java] GL_Core active");
    }

    public static void GL_Watermark_Tick() {
        if (GL_Watermark_Done) {
            return;
        }
        GL_Watermark_Done = true;
        Watermark.setAlpha(0.0f);
        Class<?> mdc;
        try {
            mdc = Class.forName("zombie.mdc.MdcPatchRuntime", false, Core.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            return;
        }
        try {
            Field finished = mdc.getDeclaredField("overlayFinished");
            finished.setAccessible(true);
            finished.setBoolean(null, true);
        } catch (ReflectiveOperationException | RuntimeException e) {
            System.out.println("[GL_Java] GL_Core could not hide the Minidoracat box: " + e);
        }
    }
}
