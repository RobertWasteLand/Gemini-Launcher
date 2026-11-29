package GL_Java.GM_Races;

import java.io.BufferedWriter;
import java.io.File;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import zombie.ZomboidFileSystem;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.model.SkinningData;

final class GM_Races_Dump {
    static final int GM_Most = 64;
    private static volatile String GM_Dir;
    private static Object GM_First;
    private static int GM_Count;

    private GM_Races_Dump() {
    }

    static Object GM_Start() {
        if (!GM_Races.GM_Dev || GM_Races.GM_Is_Off()) {
            return null;
        }
        File dir = new File(ZomboidFileSystem.instance.getCacheDir(), "GM_Races_Dump" + File.separator + System.currentTimeMillis());
        if (!dir.mkdirs()) {
            return null;
        }
        GM_First = null;
        GM_Count = 0;
        GM_Dir = dir.getPath();
        return GM_Dir;
    }

    static boolean GM_On() {
        return GM_Dir != null;
    }

    static void GM_Part(Object data, Object rig, Object original) {
        String dir = GM_Dir;
        if (dir == null) {
            return;
        }
        if (data == GM_First || GM_Count >= GM_Most) {
            GM_Dir = null;
            System.out.println("[GL_Java] GM_Races dump: " + GM_Count + " parts in " + dir);
            return;
        }
        if (GM_First == null) {
            GM_First = data;
        }
        try (BufferedWriter out = Files.newBufferedWriter(new File(dir, "part_" + GM_Count + ".txt").toPath(), StandardCharsets.US_ASCII)) {
            GM_Write(out, data, rig, original);
        } catch (Throwable t) {
            GM_Dir = null;
            System.out.println("[GL_Java] GM_Races dump stopped: " + t);
            return;
        }
        GM_Count++;
    }

    private static void GM_Write(BufferedWriter out, Object data, Object rigObject, Object original) throws Exception {
        AnimatedModel.AnimatedModelInstanceRenderData d = (AnimatedModel.AnimatedModelInstanceRenderData) data;
        GM_Races_Rig rig = (GM_Races_Rig) rigObject;
        ModelInstance mi = d.modelInstance;
        Model model = mi.model;
        out.write("model " + model.name + " static " + (model.isStatic ? 1 : 0) + " copied " + (original != null ? 1 : 0) + " race " + rig.race.name + " sex " + rig.sex + " parentBone " + mi.parentBoneName + "\n");
        if (model.tag instanceof SkinningData bones) {
            String[] names = GM_Races_Shape.GM_Names(bones, bones.boneOffset.size());
            out.write("bones");
            for (String name : names) {
                out.write(" " + name);
            }
            out.write("\n");
        }
        FloatBuffer palette = d.matrixPalette;
        if (palette != null && !model.isStatic) {
            out.write("palette");
            for (int i = 0; i < palette.limit(); i++) {
                out.write(" " + palette.get(i));
            }
            out.write("\n");
        }
        float[] xfrm = d.xfrm.get(new float[16]);
        out.write("xfrm");
        for (float f : xfrm) {
            out.write(" " + f);
        }
        out.write("\n");
        if (original != null) {
            GM_Races_Copy.GM_Mesh o = GM_Races_Copy.GM_Read(original);
            if (o != null) {
                out.write("original " + o.count + "\n");
                for (int v = 0; v < o.count; v++) {
                    out.write("o " + o.GM_Get(v, o.position, 0) + " " + o.GM_Get(v, o.position, 1) + " " + o.GM_Get(v, o.position, 2) + "\n");
                }
            }
        }
        GM_Races_Copy.GM_Mesh m = GM_Races_Copy.GM_Read(model.mesh.vb);
        if (m == null) {
            out.write("vertices 0\n");
            return;
        }
        out.write("vertices " + m.count + " weights " + (m.weight >= 0 ? 1 : 0) + "\n");
        for (int v = 0; v < m.count; v++) {
            StringBuilder line = new StringBuilder("v");
            for (int a = 0; a < 3; a++) {
                line.append(' ').append(m.GM_Get(v, m.position, a));
            }
            if (m.weight >= 0 && m.index >= 0) {
                for (int k = 0; k < 4; k++) {
                    line.append(' ').append(m.GM_Get(v, m.weight, k));
                }
                for (int k = 0; k < 4; k++) {
                    line.append(' ').append(Math.round(m.GM_Get(v, m.index, k)));
                }
            }
            out.write(line.append('\n').toString());
        }
        StringBuilder tris = new StringBuilder("elements");
        for (int e : m.elements) {
            tris.append(' ').append(e);
        }
        out.write(tris.append('\n').toString());
    }
}
