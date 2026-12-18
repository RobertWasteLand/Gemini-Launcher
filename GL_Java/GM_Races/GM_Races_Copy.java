package GL_Java.GM_Races;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import zombie.ZomboidFileSystem;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.model.ModelInstanceRenderData;
import zombie.core.skinnedmodel.model.ModelMesh;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.model.VertexBufferObject;
import zombie.scripting.objects.ModelAttachment;

final class GM_Races_Copy {
    static final float GM_Smallest = 0.0005f;
    static final float GM_Fit_Most = 0.02f;
    static final float GM_Paired = 0.85f;
    static final float GM_Uv_Near = 0.01f;
    static final float GM_Weight_Least = 0.01f;
    static final int GM_Clear_Alpha = 128;
    static final int GM_Work = 27;
    static final float GM_Cell = 0.02f;
    static final float GM_Margin = 0.15f;
    static final int GM_Near = 8;
    static final float GM_Push_Most = 0.03f;
    static final float GM_Panel_Clear = 0.015f;
    static final float GM_Panel_Edge = 0.003f;
    static final float GM_Panel_On = 0.001f;
    static final float GM_Middle_Least = 0.001f;
    static final float GM_Tight = 0.01f;
    static final float GM_Middle_Most = 0.008f;
    static final int GM_Middle_Rounds = 3;
    static final float[] GM_Middle_Points = {1f / 3, 1f / 3, 1f / 3, 0.5f, 0.5f, 0, 0, 0.5f, 0.5f, 0.5f, 0, 0.5f, 0.6f, 0.2f, 0.2f, 0.2f, 0.6f, 0.2f, 0.2f, 0.2f, 0.6f};
    static final String[] GM_Skins = {"media/textures/Body/MaleBody01.png", "media/textures/Body/FemaleBody01.png"};
    static final Set<String> GM_Limbs = Set.of("Thigh", "Calf", "UpperArm", "Forearm");
    private static final Object GM_None = new Object();
    private static final Map<Object, Map<String, Object>> GM_Copies = new IdentityHashMap<>();
    private static volatile GM_Mask[] GM_Masks;
    private static Object GM_Swapped_Mesh;
    private static Object GM_Swapped_Vb;
    private static long GM_Built_Nanos;
    private static int GM_Built;

    private GM_Races_Copy() {
    }

    static final class GM_Mesh {
        VertexBufferObject.VertexFormat format;
        int[] elements;
        int count;
        int position;
        int normal;
        int weight;
        int index;
        int uv;
        ByteBuffer bytes;
        int stride;

        float GM_Get(int vertex, int element, int k) {
            return bytes.getFloat(vertex * stride + format.getElement(element).byteOffset + k * 4);
        }

        void GM_Set(int vertex, int element, int k, float value) {
            bytes.putFloat(vertex * stride + format.getElement(element).byteOffset + k * 4, value);
        }
    }

    static final class GM_Mask {
        final int width;
        final int height;
        final boolean[] clear;

        GM_Mask(int width, int height, boolean[] clear) {
            this.width = width;
            this.height = height;
            this.clear = clear;
        }
    }

    static final class GM_Surface {
        final float[] points;
        final int[] tris;
        final float[] spheres;
        final float orient;

        GM_Surface(float[] points, int[] candidates) {
            this.points = points;
            int[] kept = new int[candidates.length];
            float[] around = new float[candidates.length / 3 * 4];
            int count = 0;
            double volume = 0;
            for (int t = 0; t + 2 < candidates.length; t += 3) {
                int a = candidates[t] * 3;
                int b = candidates[t + 1] * 3;
                int c = candidates[t + 2] * 3;
                float ux = points[b] - points[a];
                float uy = points[b + 1] - points[a + 1];
                float uz = points[b + 2] - points[a + 2];
                float vx = points[c] - points[a];
                float vy = points[c + 1] - points[a + 1];
                float vz = points[c + 2] - points[a + 2];
                float nx = uy * vz - uz * vy;
                float ny = uz * vx - ux * vz;
                float nz = ux * vy - uy * vx;
                if (nx * nx + ny * ny + nz * nz < 1e-16f) {
                    continue;
                }
                volume += points[a] * (points[b + 1] * points[c + 2] - points[b + 2] * points[c + 1]) - points[a + 1] * (points[b] * points[c + 2] - points[b + 2] * points[c]) + points[a + 2] * (points[b] * points[c + 1] - points[b + 1] * points[c]);
                float cx = (points[a] + points[b] + points[c]) / 3;
                float cy = (points[a + 1] + points[b + 1] + points[c + 1]) / 3;
                float cz = (points[a + 2] + points[b + 2] + points[c + 2]) / 3;
                float reach = 0;
                for (int k = 0; k < 3; k++) {
                    int corner = candidates[t + k] * 3;
                    float dx = points[corner] - cx;
                    float dy = points[corner + 1] - cy;
                    float dz = points[corner + 2] - cz;
                    reach = Math.max(reach, (float) Math.sqrt(dx * dx + dy * dy + dz * dz));
                }
                kept[count * 3] = candidates[t];
                kept[count * 3 + 1] = candidates[t + 1];
                kept[count * 3 + 2] = candidates[t + 2];
                around[count * 4] = cx;
                around[count * 4 + 1] = cy;
                around[count * 4 + 2] = cz;
                around[count * 4 + 3] = reach * 1.0001f + 1e-6f;
                count++;
            }
            this.tris = Arrays.copyOf(kept, count * 3);
            this.spheres = Arrays.copyOf(around, count * 4);
            this.orient = volume >= 0 ? 1 : -1;
        }
    }

    static final class GM_Fit {
        Object body;
        final Object humanBones;
        final GM_Surface human;
        final GM_Surface dwarf;
        final int[] skinBones;
        final float[] spots;
        final float[] spotMoves;
        final float[] lo = new float[3];
        final int[] size = new int[3];
        final float[] grid;
        final boolean[] done;

        GM_Fit(Object humanBones, GM_Surface human, float[] moves, GM_Surface dwarf, int[] skinBones) {
            this.humanBones = humanBones;
            this.human = human;
            this.dwarf = dwarf;
            this.skinBones = skinBones;
            float[] points = human.points;
            boolean[] used = new boolean[points.length / 3];
            for (int i : human.tris) {
                used[i] = true;
            }
            Map<List<Integer>, Integer> found = new HashMap<>();
            float[] sum = new float[points.length * 2];
            int[] many = new int[points.length / 3];
            int count = 0;
            float[] hi = new float[3];
            Arrays.fill(lo, Float.MAX_VALUE);
            Arrays.fill(hi, -Float.MAX_VALUE);
            for (int i = 0; i < used.length; i++) {
                if (!used[i]) {
                    continue;
                }
                List<Integer> key = List.of(Float.floatToIntBits(points[i * 3]), Float.floatToIntBits(points[i * 3 + 1]), Float.floatToIntBits(points[i * 3 + 2]));
                Integer at = found.get(key);
                if (at == null) {
                    at = count++;
                    found.put(key, at);
                    for (int a = 0; a < 3; a++) {
                        sum[at * 6 + a] = points[i * 3 + a];
                        lo[a] = Math.min(lo[a], points[i * 3 + a]);
                        hi[a] = Math.max(hi[a], points[i * 3 + a]);
                    }
                }
                many[at]++;
                for (int a = 0; a < 3; a++) {
                    sum[at * 6 + 3 + a] += moves[i * 3 + a];
                }
            }
            this.spots = new float[count * 3];
            this.spotMoves = new float[count * 3];
            for (int k = 0; k < count; k++) {
                for (int a = 0; a < 3; a++) {
                    spots[k * 3 + a] = sum[k * 6 + a];
                    spotMoves[k * 3 + a] = sum[k * 6 + 3 + a] / many[k];
                }
            }
            int cells = 1;
            for (int a = 0; a < 3; a++) {
                if (count == 0) {
                    lo[a] = 0;
                    hi[a] = 0;
                }
                lo[a] -= GM_Margin;
                size[a] = (int) Math.ceil((hi[a] + GM_Margin - lo[a]) / GM_Cell) + 1;
                cells *= size[a];
            }
            this.grid = new float[cells * 3];
            this.done = new boolean[cells];
        }
    }

    static void GM_Masks_Load() {
        GM_Mask[] masks = new GM_Mask[2];
        for (int sex = 0; sex < 2; sex++) {
            try {
                String found = ZomboidFileSystem.instance.getString(GM_Skins[sex]);
                masks[sex] = GM_Mask_From(new File(found == null ? GM_Skins[sex] : found));
            } catch (Throwable t) {
                masks[sex] = null;
            }
            if (masks[sex] == null) {
                GM_Races.GM_Note("the game's skins", GM_Skins[sex] + " did not load, so the body's hidden parts also shape clothing");
            }
        }
        GM_Masks = masks;
    }

    static GM_Mask GM_Mask_From(File file) throws IOException {
        if (!file.isFile()) {
            return null;
        }
        BufferedImage image = ImageIO.read(file);
        if (image == null) {
            return null;
        }
        int w = image.getWidth();
        int h = image.getHeight();
        boolean[] clear = new boolean[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                clear[y * w + x] = image.getRGB(x, y) >>> 24 >= GM_Clear_Alpha;
            }
        }
        return new GM_Mask(w, h, clear);
    }

    static void GM_Draw_Start(Object data) {
        GM_Put_Back();
        try {
            if (GM_Races.GM_Now.length == 0 || GM_Races.GM_Is_Off() || GM_Races_Shape.GM_Shaped.isEmpty()) {
                return;
            }
            AnimatedModel.AnimatedModelInstanceRenderData d = (AnimatedModel.AnimatedModelInstanceRenderData) data;
            ModelInstance mi = d.modelInstance;
            if (mi == null || mi.model == null || mi.model.mesh == null || mi.model.mesh.vb == null) {
                return;
            }
            Model model = mi.model;
            GM_Races_Rig rig = GM_Races_Shape.GM_Shape_Of(model.isStatic ? d.parent : data);
            if (rig == null) {
                return;
            }
            ModelManager manager = ModelManager.instance;
            Object copy;
            if (model == manager.maleModel || model == manager.femaleModel) {
                Object body = GM_Body_Of(rig.race, model == manager.femaleModel ? 1 : 0);
                copy = body instanceof GM_Fit fit ? fit.body : body instanceof GM_Races_Cover.GM_Extra extra && !GM_Races_Cover.GM_Covered(extra, data) ? extra.body : null;
            } else if (!rig.race.fit) {
                copy = null;
            } else if (model.isStatic) {
                copy = GM_Limb(rig.race, rig.sex, data);
            } else {
                copy = GM_Cloth(rig.race, rig.sex, model);
            }
            if (copy instanceof VertexBufferObject vb) {
                ModelMesh mesh = model.mesh;
                GM_Swapped_Mesh = mesh;
                GM_Swapped_Vb = mesh.vb;
                mesh.vb = vb;
            }
        } catch (Throwable t) {
            GM_Put_Back();
            GM_Races.GM_Off("the race mesh failed (" + t + ")");
        }
    }

    static void GM_Put_Back() {
        if (GM_Swapped_Mesh != null) {
            ((ModelMesh) GM_Swapped_Mesh).vb = (VertexBufferObject) GM_Swapped_Vb;
            GM_Swapped_Mesh = null;
            GM_Swapped_Vb = null;
        }
    }

    private static Object GM_Cached(Object key, String which) {
        Map<String, Object> byRace = GM_Copies.get(key);
        return byRace == null ? null : byRace.get(which);
    }

    private static void GM_Keep(Object key, String which, Object copy) {
        Map<String, Object> byRace = GM_Copies.get(key);
        if (byRace == null) {
            byRace = new HashMap<>();
            GM_Copies.put(key, byRace);
        }
        byRace.put(which, copy);
    }

    private static GM_Fit GM_Fit_Of(GM_Races_Race race, int sex) {
        return GM_Body_Of(race, sex) instanceof GM_Fit fit ? fit : null;
    }

    private static Object GM_Body_Of(GM_Races_Race race, int sex) {
        String which = race.bodyKey[sex];
        ModelManager manager = ModelManager.instance;
        Model human = sex == 1 ? manager.femaleModel : manager.maleModel;
        if (which == null || !(race.model[sex] instanceof Model dwarf) || human == null || human.mesh == null || human.mesh.vb == null || !(human.tag instanceof SkinningData)) {
            return null;
        }
        Object cached = GM_Cached(human.mesh.vb, which);
        if (cached != null) {
            return cached == GM_None ? null : cached;
        }
        if (!dwarf.isReady() || dwarf.mesh == null || dwarf.mesh.vb == null || !(dwarf.tag instanceof SkinningData)) {
            return null;
        }
        long start = System.nanoTime();
        Object built;
        try {
            built = GM_Body_Build(race, sex, human, dwarf);
        } catch (Throwable t) {
            GM_Races.GM_Note(race.name, "the " + GM_Races_Race.GM_Sexes[sex] + " body " + race.body[sex] + " failed (" + t + "), so it draws with the human body");
            built = null;
        }
        GM_Keep(human.mesh.vb, which, built == null ? GM_None : built);
        GM_Count(start, race.name + " body", built);
        return built;
    }

    private static Object GM_Body_Build(GM_Races_Race race, int sex, Object humanModel, Object dwarfModel) throws ReflectiveOperationException {
        Model human = (Model) humanModel;
        Model dwarf = (Model) dwarfModel;
        SkinningData humanBones = (SkinningData) human.tag;
        SkinningData dwarfBones = (SkinningData) dwarf.tag;
        String body = "the " + GM_Races_Race.GM_Sexes[sex] + " body " + race.body[sex];
        GM_Mesh h = GM_Read(human.mesh.vb);
        GM_Mesh d = GM_Read(dwarf.mesh.vb);
        if (h == null || d == null || h.uv < 0 || d.uv < 0 || d.index < 0 || d.weight < 0) {
            GM_Races.GM_Note(race.name, body + " cannot be read back, so it draws with the human body");
            return null;
        }
        int weightless = GM_Weightless(GM_Points(d, d.weight, 4));
        if (weightless > 0) {
            GM_Races.GM_Note(race.name, body + " has " + weightless + " points without bone weights, so it draws with the human body");
            return null;
        }
        float[] hp = GM_Points(h, h.position, 3);
        float[] dp = GM_Points(d, d.position, 3);
        float[] hu = GM_Points(h, h.uv, 2);
        float[] du = GM_Points(d, d.uv, 2);
        int[] pair = null;
        boolean flip = false;
        int best = 0;
        for (int f = 0; f < 2 && pair == null; f++) {
            int[] tried = GM_Pair(hu, du, f == 1);
            int found = 0;
            for (int k : tried) {
                found += k >= 0 ? 1 : 0;
            }
            best = Math.max(best, found);
            if (found >= GM_Paired * h.count) {
                pair = tried;
                flip = f == 1;
            }
        }
        if (pair == null) {
            GM_Races.GM_Note(race.name, body + " pairs only " + best + " of the game body's " + h.count + " points by UV, so it draws with the human body");
            return null;
        }
        float[] fit = GM_Fit_Axes(hp, dp, pair, !race.fit);
        if (fit[12] > GM_Fit_Most) {
            GM_Races.GM_Note(race.name, body + " does not line up with the game's body, so it draws with the human body");
            return null;
        }
        String[] dwarfNames = GM_Races_Shape.GM_Names(dwarfBones, dwarfBones.boneOffset.size());
        for (int v = 0; v < d.count; v++) {
            float x = d.GM_Get(v, d.position, 0);
            float y = d.GM_Get(v, d.position, 1);
            float z = d.GM_Get(v, d.position, 2);
            d.GM_Set(v, d.position, 0, fit[0] * x + fit[1] * y + fit[2] * z + fit[9]);
            d.GM_Set(v, d.position, 1, fit[3] * x + fit[4] * y + fit[5] * z + fit[10]);
            d.GM_Set(v, d.position, 2, fit[6] * x + fit[7] * y + fit[8] * z + fit[11]);
            if (d.normal >= 0) {
                x = d.GM_Get(v, d.normal, 0);
                y = d.GM_Get(v, d.normal, 1);
                z = d.GM_Get(v, d.normal, 2);
                d.GM_Set(v, d.normal, 0, fit[0] * x + fit[1] * y + fit[2] * z);
                d.GM_Set(v, d.normal, 1, fit[3] * x + fit[4] * y + fit[5] * z);
                d.GM_Set(v, d.normal, 2, fit[6] * x + fit[7] * y + fit[8] * z);
            }
            if (flip) {
                d.GM_Set(v, d.uv, 1, 1 - d.GM_Get(v, d.uv, 1));
            }
            for (int k = 0; k < 4; k++) {
                int bone = Math.round(d.GM_Get(v, d.index, k));
                float weight = d.GM_Get(v, d.weight, k);
                String name = bone >= 0 && bone < dwarfNames.length ? dwarfNames[bone] : null;
                Integer to = name == null ? null : humanBones.boneIndices.get(name);
                if (to == null) {
                    if (weight > 0) {
                        GM_Races.GM_Note(race.name, body + " is weighted to a bone the game's skeleton lacks (" + name + "), so it draws with the human body");
                        return null;
                    }
                    to = 0;
                }
                d.GM_Set(v, d.index, k, to);
            }
        }
        int[] elements = d.elements.clone();
        if (fit[13] < 0) {
            for (int t = 0; t + 2 < elements.length; t += 3) {
                int keep = elements[t + 1];
                elements[t + 1] = elements[t + 2];
                elements[t + 2] = keep;
            }
        }
        if (!race.fit) {
            return GM_Races_Cover.GM_Extra_Build(GM_Upload(d, elements), race.bodyKey[sex], race.name + " " + GM_Races_Race.GM_Sexes[sex], humanBones, hp, h.elements, GM_Races_Cover.GM_Head_Weights(h, humanBones), GM_Points(d, d.position, 3), elements);
        }
        float[] moved = new float[pair.length * 3];
        for (int i = 0; i < pair.length; i++) {
            if (pair[i] >= 0) {
                for (int a = 0; a < 3; a++) {
                    moved[i * 3 + a] = d.GM_Get(pair[i], d.position, a);
                }
            }
        }
        float[] moves = GM_Moves(hp, moved, pair);
        GM_Mask[] masks = GM_Masks;
        GM_Mask mask = masks == null ? null : masks[sex];
        int[] seen = GM_Visible(hu, h.elements, mask);
        int[] dwarfSeen = GM_Visible(GM_Points(d, d.uv, 2), elements, mask);
        if (seen == null || dwarfSeen == null) {
            GM_Races.GM_Note(race.name, "the bodies' hidden parts were not found in the game's skin, so they also shape clothing");
            seen = h.elements;
            dwarfSeen = elements;
        }
        GM_Fit made = new GM_Fit(humanBones, new GM_Surface(hp, seen), moves, new GM_Surface(GM_Points(d, d.position, 3), dwarfSeen), GM_Skin_Bones(d));
        GM_Panel(d, made, hu, h.elements, seen, elements, dwarfSeen);
        made.body = GM_Upload(d, elements);
        return made;
    }

    private static int[] GM_Skin_Bones(GM_Mesh d) {
        int[] bones = new int[d.count];
        for (int v = 0; v < d.count; v++) {
            int top = 0;
            for (int k = 1; k < 4; k++) {
                if (d.GM_Get(v, d.weight, k) > d.GM_Get(v, d.weight, top)) {
                    top = k;
                }
            }
            bones[v] = Math.round(d.GM_Get(v, d.index, top));
        }
        return bones;
    }

    private static void GM_Panel(GM_Mesh d, GM_Fit fit, float[] humanUv, int[] humanElements, int[] humanSeen, int[] elements, int[] seen) {
        GM_Surface human = fit.human;
        boolean[] done = new boolean[humanUv.length / 2];
        for (int i : humanSeen) {
            done[i] = true;
        }
        float[] side = new float[9];
        int[] panel = new int[done.length];
        float[] offset = new float[done.length];
        int count = 0;
        for (int i : humanElements) {
            if (done[i]) {
                continue;
            }
            done[i] = true;
            panel[count] = i;
            offset[count] = GM_Side(human, human.points[i * 3], human.points[i * 3 + 1], human.points[i * 3 + 2], side, 0);
            count++;
        }
        boolean[] keep = new boolean[d.count];
        for (int i : seen) {
            keep[i] = true;
        }
        for (int i : elements) {
            if (keep[i]) {
                continue;
            }
            keep[i] = true;
            float u = d.GM_Get(i, d.uv, 0);
            float v = d.GM_Get(i, d.uv, 1);
            float nearest = GM_Uv_Near * GM_Uv_Near;
            float on = Float.NaN;
            int partner = -1;
            for (int k = 0; k < count; k++) {
                float du = humanUv[panel[k] * 2] - u;
                float dv = humanUv[panel[k] * 2 + 1] - v;
                if (du * du + dv * dv < nearest) {
                    nearest = du * du + dv * dv;
                    on = offset[k];
                    partner = panel[k];
                }
            }
            float x = d.GM_Get(i, d.position, 0);
            float y = d.GM_Get(i, d.position, 1);
            float z = d.GM_Get(i, d.position, 2);
            if (on < GM_Panel_Edge) {
                x = human.points[partner * 3];
                y = human.points[partner * 3 + 1];
                z = human.points[partner * 3 + 2];
                GM_Field(fit, x, y, z, side, 0);
                x += side[0];
                y += side[1];
                z += side[2];
            }
            float c = GM_Side(fit.dwarf, x, y, z, side, 0);
            float want = GM_Panel_Want(on, c);
            if (want != c) {
                GM_Lift(x, y, z, c, want, side, 0);
                x = side[0];
                y = side[1];
                z = side[2];
            }
            d.GM_Set(i, d.position, 0, x);
            d.GM_Set(i, d.position, 1, y);
            d.GM_Set(i, d.position, 2, z);
        }
    }

    static int GM_Weightless(float[] weights) {
        int count = 0;
        for (int v = 0; v + 3 < weights.length; v += 4) {
            if (weights[v] + weights[v + 1] + weights[v + 2] + weights[v + 3] < GM_Weight_Least) {
                count++;
            }
        }
        return count;
    }

    static float GM_Panel_Want(float human, float now) {
        if (human < GM_Panel_Edge) {
            return GM_Panel_On;
        }
        return Math.max(now, Float.isNaN(human) ? GM_Panel_Clear : Math.min(GM_Panel_Clear, human));
    }

    static float[] GM_Moves(float[] human, float[] moved, int[] pair) {
        int n = pair.length;
        float[] moves = new float[n * 3];
        for (int i = 0; i < n; i++) {
            if (pair[i] >= 0) {
                for (int a = 0; a < 3; a++) {
                    moves[i * 3 + a] = moved[i * 3 + a] - human[i * 3 + a];
                }
            }
        }
        int[] near = new int[4];
        float[] far = new float[4];
        for (int i = 0; i < n; i++) {
            if (pair[i] >= 0) {
                continue;
            }
            int found = 0;
            for (int j = 0; j < n; j++) {
                if (pair[j] < 0) {
                    continue;
                }
                float dx = human[j * 3] - human[i * 3];
                float dy = human[j * 3 + 1] - human[i * 3 + 1];
                float dz = human[j * 3 + 2] - human[i * 3 + 2];
                float d = dx * dx + dy * dy + dz * dz;
                int at;
                if (found < 4) {
                    at = found++;
                } else if (d < far[3]) {
                    at = 3;
                } else {
                    continue;
                }
                while (at > 0 && far[at - 1] > d) {
                    far[at] = far[at - 1];
                    near[at] = near[at - 1];
                    at--;
                }
                far[at] = d;
                near[at] = j;
            }
            for (int k = 0; k < found; k++) {
                for (int a = 0; a < 3; a++) {
                    moves[i * 3 + a] += moves[near[k] * 3 + a] / found;
                }
            }
        }
        return moves;
    }

    static int[] GM_Visible(float[] uv, int[] elements, GM_Mask mask) {
        if (mask == null) {
            return null;
        }
        for (int f = 0; f < 2; f++) {
            boolean[] hidden = GM_Hidden(uv, elements, mask, f == 1);
            if (GM_Apart(elements, hidden, uv.length / 2)) {
                int[] seen = new int[elements.length];
                int count = 0;
                for (int t = 0; t < hidden.length; t++) {
                    if (!hidden[t]) {
                        seen[count++] = elements[t * 3];
                        seen[count++] = elements[t * 3 + 1];
                        seen[count++] = elements[t * 3 + 2];
                    }
                }
                return Arrays.copyOf(seen, count);
            }
        }
        return null;
    }

    static boolean[] GM_Hidden(float[] uv, int[] elements, GM_Mask mask, boolean flip) {
        boolean[] hidden = new boolean[elements.length / 3];
        for (int t = 0; t < hidden.length; t++) {
            int a = elements[t * 3] * 2;
            int b = elements[t * 3 + 1] * 2;
            int c = elements[t * 3 + 2] * 2;
            float u = (uv[a] + uv[b] + uv[c]) / 3;
            float v = (uv[a + 1] + uv[b + 1] + uv[c + 1]) / 3;
            if (flip) {
                v = 1 - v;
            }
            int x = Math.max(0, Math.min(mask.width - 1, (int) (u * mask.width)));
            int y = Math.max(0, Math.min(mask.height - 1, (int) (v * mask.height)));
            hidden[t] = !mask.clear[y * mask.width + x];
        }
        return hidden;
    }

    static boolean GM_Apart(int[] elements, boolean[] hidden, int count) {
        byte[] seen = new byte[count];
        boolean any = false;
        for (int t = 0; t < hidden.length; t++) {
            any |= hidden[t];
            for (int k = 0; k < 3; k++) {
                seen[elements[t * 3 + k]] |= (byte) (hidden[t] ? 2 : 1);
            }
        }
        if (!any) {
            return false;
        }
        for (byte s : seen) {
            if (s == 3) {
                return false;
            }
        }
        return true;
    }

    private static Object GM_Cloth(GM_Races_Race race, int sex, Object itemModel) throws ReflectiveOperationException {
        Model item = (Model) itemModel;
        String which = race.bodyKey[sex];
        if (which == null || !(item.tag instanceof SkinningData itemBones)) {
            return null;
        }
        Object cached = GM_Cached(item.mesh.vb, which);
        if (cached != null) {
            return cached;
        }
        GM_Fit fit = GM_Fit_Of(race, sex);
        if (fit == null) {
            return null;
        }
        long start = System.nanoTime();
        Object copy = GM_Cloth_Build(item.mesh.vb, itemBones, fit);
        GM_Keep(item.mesh.vb, which, copy == null ? GM_None : copy);
        GM_Count(start, race.name + " clothing", copy);
        return copy;
    }

    private static Object GM_Cloth_Build(Object itemVb, Object itemSkinning, GM_Fit fit) throws ReflectiveOperationException {
        SkinningData itemBones = (SkinningData) itemSkinning;
        SkinningData humanBones = (SkinningData) fit.humanBones;
        GM_Mesh m = GM_Read(itemVb);
        if (m == null || m.index < 0 || m.weight < 0) {
            return null;
        }
        float[] toBody = GM_To_Body(itemBones, humanBones);
        int nj = toBody.length / 16;
        String[] itemNames = GM_Races_Shape.GM_Names(itemBones, nj);
        float[] point = new float[3];
        float[] weights = new float[4];
        int[] bones = new int[4];
        float[] work = new float[GM_Work];
        float[] before = new float[m.count * 3];
        float[] after = new float[m.count * 3];
        float[] linear = new float[m.count * 9];
        boolean[] fitted = new boolean[m.count];
        int[] own = new int[m.count];
        float largest = 0;
        for (int v = 0; v < m.count; v++) {
            for (int k = 0; k < 4; k++) {
                weights[k] = m.GM_Get(v, m.weight, k);
                bones[k] = Math.round(m.GM_Get(v, m.index, k));
            }
            for (int a = 0; a < 3; a++) {
                point[a] = m.GM_Get(v, m.position, a);
            }
            float moved = GM_Cloth_Move(toBody, nj, weights, bones, fit, point, work);
            if (moved < 0) {
                continue;
            }
            fitted[v] = true;
            largest = Math.max(largest, moved);
            int top = 0;
            for (int k = 1; k < 4; k++) {
                if (weights[k] > weights[top]) {
                    top = k;
                }
            }
            Integer follows = bones[top] < 0 || bones[top] >= nj || itemNames[bones[top]] == null ? null : humanBones.boneIndices.get(itemNames[bones[top]]);
            own[v] = follows == null ? -1 : follows;
            for (int a = 0; a < 3; a++) {
                m.GM_Set(v, m.position, a, point[a]);
                before[v * 3 + a] = work[a];
                after[v * 3 + a] = work[a] + work[12 + a];
            }
            System.arraycopy(work, 3, linear, v * 9, 9);
        }
        float[] push = GM_Middles(fit, m.elements, before, after, fitted, own);
        for (int v = 0; push != null && v < m.count; v++) {
            float px = push[v * 3];
            float py = push[v * 3 + 1];
            float pz = push[v * 3 + 2];
            if ((px != 0 || py != 0 || pz != 0) && GM_Solve(linear, v * 9, px, py, pz, work, 0)) {
                largest = Math.max(largest, (float) Math.sqrt(px * px + py * py + pz * pz));
                for (int a = 0; a < 3; a++) {
                    m.GM_Set(v, m.position, a, m.GM_Get(v, m.position, a) + work[a]);
                }
            }
        }
        if (largest < GM_Smallest) {
            return null;
        }
        return GM_Upload(m, m.elements.clone());
    }

    static float[] GM_Middles(GM_Fit fit, int[] tris, float[] before, float[] after, boolean[] fitted, int[] own) {
        int n = fitted.length;
        float[] side = new float[9];
        float[] offsets = new float[n];
        int count = 0;
        for (int v = 0; v < n; v++) {
            if (fitted[v]) {
                offsets[count++] = GM_Side(fit.human, before[v * 3], before[v * 3 + 1], before[v * 3 + 2], side, 0);
            }
        }
        if (count == 0) {
            return null;
        }
        Arrays.sort(offsets, 0, count);
        if (offsets[count / 2] > GM_Tight) {
            return null;
        }
        float[] push = new float[n * 3];
        float[] spent = new float[n];
        float[] clear = new float[n];
        int[] bone = new int[n];
        float[] need = new float[n];
        float[] at = new float[6];
        boolean moved = false;
        for (int round = 0; round < GM_Middle_Rounds; round++) {
            for (int v = 0; v < n; v++) {
                if (fitted[v]) {
                    clear[v] = GM_Side(fit.dwarf, after[v * 3], after[v * 3 + 1], after[v * 3 + 2], side, 0);
                    bone[v] = fit.skinBones[(int) side[6]];
                }
            }
            Arrays.fill(need, 0);
            boolean any = false;
            for (int t = 0; t + 2 < tris.length; t += 3) {
                int a = tris[t];
                int b = tris[t + 1];
                int c = tris[t + 2];
                if (!fitted[a] || !fitted[b] || !fitted[c] || clear[a] < 0 || clear[b] < 0 || clear[c] < 0 || bone[a] != bone[b] || bone[b] != bone[c] || own[a] != bone[a] || own[b] != bone[b] || own[c] != bone[c]) {
                    continue;
                }
                for (int k = 0; k < GM_Middle_Points.length; k += 3) {
                    for (int e = 0; e < 3; e++) {
                        at[e] = GM_Middle_Points[k] * before[a * 3 + e] + GM_Middle_Points[k + 1] * before[b * 3 + e] + GM_Middle_Points[k + 2] * before[c * 3 + e];
                        at[3 + e] = GM_Middle_Points[k] * after[a * 3 + e] + GM_Middle_Points[k + 1] * after[b * 3 + e] + GM_Middle_Points[k + 2] * after[c * 3 + e];
                    }
                    float c0 = GM_Side(fit.human, at[0], at[1], at[2], side, 0);
                    if (!(c0 > GM_Middle_Least) || c0 > GM_Tight) {
                        continue;
                    }
                    float gap = c0 - GM_Side(fit.dwarf, at[3], at[4], at[5], side, 0);
                    if (gap <= GM_Smallest || gap > GM_Middle_Most) {
                        continue;
                    }
                    need[a] = Math.max(need[a], gap);
                    need[b] = Math.max(need[b], gap);
                    need[c] = Math.max(need[c], gap);
                    any = true;
                }
            }
            if (!any) {
                break;
            }
            for (int v = 0; v < n; v++) {
                float d = Math.min(need[v], GM_Middle_Most - spent[v]);
                if (d <= 0) {
                    continue;
                }
                float x = after[v * 3];
                float y = after[v * 3 + 1];
                float z = after[v * 3 + 2];
                float now = GM_Side(fit.dwarf, x, y, z, side, 0);
                GM_Lift(x, y, z, now, now + d, side, 0);
                for (int a = 0; a < 3; a++) {
                    push[v * 3 + a] += side[a] - after[v * 3 + a];
                    after[v * 3 + a] = side[a];
                }
                spent[v] += d;
                moved = true;
            }
        }
        return moved ? push : null;
    }

    static float GM_Cloth_Move(float[] toBody, int nj, float[] weights, int[] bones, GM_Fit fit, float[] point, float[] work) {
        if (!GM_Blend(toBody, nj, weights, bones, point, work)) {
            return -1;
        }
        return GM_Shift(work[0], work[1], work[2], fit, point, work);
    }

    static boolean GM_Blend(float[] toBody, int nj, float[] weights, int[] bones, float[] point, float[] work) {
        float x = point[0];
        float y = point[1];
        float z = point[2];
        Arrays.fill(work, 0, 12, 0);
        float total = 0;
        for (int k = 0; k < 4; k++) {
            float w = weights[k];
            int j = bones[k];
            if (w <= 0 || j < 0 || j >= nj) {
                continue;
            }
            int o = j * 16;
            work[0] += w * (toBody[o] * x + toBody[o + 1] * y + toBody[o + 2] * z + toBody[o + 3]);
            work[1] += w * (toBody[o + 4] * x + toBody[o + 5] * y + toBody[o + 6] * z + toBody[o + 7]);
            work[2] += w * (toBody[o + 8] * x + toBody[o + 9] * y + toBody[o + 10] * z + toBody[o + 11]);
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 3; c++) {
                    work[3 + r * 3 + c] += w * toBody[o + r * 4 + c];
                }
            }
            total += w;
        }
        if (total <= 0) {
            return false;
        }
        for (int a = 0; a < 12; a++) {
            work[a] /= total;
        }
        return true;
    }

    static float GM_Shift(float x, float y, float z, GM_Fit fit, float[] point, float[] work) {
        GM_Fit_Move(fit, x, y, z, work, 12, work, 18);
        if (!GM_Solve(work, 3, work[12], work[13], work[14], work, 15)) {
            return -1;
        }
        point[0] += work[15];
        point[1] += work[16];
        point[2] += work[17];
        return (float) Math.sqrt(work[12] * work[12] + work[13] * work[13] + work[14] * work[14]);
    }

    private static Object GM_Limb(GM_Races_Race race, int sex, Object data) throws ReflectiveOperationException {
        AnimatedModel.AnimatedModelInstanceRenderData d = (AnimatedModel.AnimatedModelInstanceRenderData) data;
        Model item = d.modelInstance.model;
        String which = race.bodyKey[sex];
        if (which == null || d.parent.modelInstance == null) {
            return null;
        }
        Object cached = GM_Cached(item.mesh.vb, which);
        if (cached != null) {
            return cached;
        }
        GM_Fit fit = GM_Fit_Of(race, sex);
        if (fit == null) {
            return null;
        }
        long start = System.nanoTime();
        float[] place = GM_Place(d.parent.modelInstance, d.modelInstance, fit.humanBones, GM_Limbs);
        Object copy = place == null ? null : GM_Limb_Build(item.mesh.vb, place, fit);
        GM_Keep(item.mesh.vb, which, copy == null ? GM_None : copy);
        if (place != null) {
            GM_Count(start, race.name + " limb item", copy);
        }
        return copy;
    }

    static float[] GM_Place(Object parentInstance, Object itemInstance, Object humanSkinning, Set<String> only) {
        ModelInstance parent = (ModelInstance) parentInstance;
        ModelInstance mi = (ModelInstance) itemInstance;
        SkinningData bones = (SkinningData) humanSkinning;
        ModelAttachment onParent = parent.getAttachmentById(mi.attachmentNameParent);
        if (onParent == null && mi.parentBoneName != null) {
            onParent = parent.getAttachmentById(mi.parentBoneName);
        }
        String bone = onParent == null ? mi.parentBoneName : onParent.getBone();
        Integer b = bone == null ? null : bones.boneIndices.get(bone);
        if (b == null || only != null && !only.contains(GM_Races_Race.GM_Short(bone)) || b >= bones.boneOffset.size()) {
            return null;
        }
        Matrix4f local = new Matrix4f();
        Matrix4f step = new Matrix4f();
        if (onParent != null) {
            local.mul(ModelInstanceRenderData.makeAttachmentTransform(onParent, step));
        }
        ModelAttachment self = mi.getAttachmentById(mi.attachmentNameSelf);
        if (self == null && mi.parentBoneName != null) {
            self = mi.getAttachmentById(mi.parentBoneName);
        }
        if (self != null) {
            ModelInstanceRenderData.makeAttachmentTransform(self, step);
            if (ModelInstanceRenderData.invertAttachmentSelfTransform) {
                step.invert();
            }
            local.mul(step);
        }
        ModelInstanceRenderData.postMultiplyMeshTransform(local, mi.model.mesh);
        if (mi.scale != 1.0f) {
            local.scale(mi.scale);
        }
        float[] columns = local.get(new float[16]);
        float[] rows = new float[16];
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
                rows[r * 4 + c] = columns[c * 4 + r];
            }
        }
        float[] bind = new float[16];
        GM_Races_Rig.GM_Invert(GM_Races_Shape.GM_Offsets_Build(bones), b * 16, bind, 0);
        float[] place = new float[16];
        GM_Races_Rig.GM_Multiply(bind, 0, rows, 0, place, 0);
        return place;
    }

    private static Object GM_Limb_Build(Object itemVb, float[] place, GM_Fit fit) throws ReflectiveOperationException {
        GM_Mesh m = GM_Read(itemVb);
        if (m == null) {
            return null;
        }
        float[] point = new float[3];
        float[] work = new float[GM_Work];
        float largest = 0;
        for (int v = 0; v < m.count; v++) {
            largest = Math.max(largest, GM_Limb_Move(place, fit, m, v, point, work));
        }
        if (largest < GM_Smallest) {
            return null;
        }
        return GM_Upload(m, m.elements.clone());
    }

    private static float GM_Limb_Move(float[] place, GM_Fit fit, GM_Mesh m, int v, float[] point, float[] work) {
        for (int a = 0; a < 3; a++) {
            point[a] = m.GM_Get(v, m.position, a);
        }
        float x = place[0] * point[0] + place[1] * point[1] + place[2] * point[2] + place[3];
        float y = place[4] * point[0] + place[5] * point[1] + place[6] * point[2] + place[7];
        float z = place[8] * point[0] + place[9] * point[1] + place[10] * point[2] + place[11];
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                work[3 + r * 3 + c] = place[r * 4 + c];
            }
        }
        float moved = GM_Shift(x, y, z, fit, point, work);
        if (moved >= 0) {
            for (int a = 0; a < 3; a++) {
                m.GM_Set(v, m.position, a, point[a]);
            }
        }
        return moved;
    }

    static void GM_Fit_Move(GM_Fit fit, float x, float y, float z, float[] out, int o, float[] side, int s) {
        GM_Field(fit, x, y, z, out, o);
        float c0 = GM_Side(fit.human, x, y, z, side, s);
        if (!(c0 > 0)) {
            return;
        }
        float qx = x + out[o];
        float qy = y + out[o + 1];
        float qz = z + out[o + 2];
        float want = Math.min(c0, GM_Push_Most);
        float c1 = GM_Side(fit.dwarf, qx, qy, qz, side, s);
        if (c1 >= want) {
            return;
        }
        GM_Lift(qx, qy, qz, c1, want, side, s);
        out[o] = side[s] - x;
        out[o + 1] = side[s + 1] - y;
        out[o + 2] = side[s + 2] - z;
    }

    static void GM_Lift(float x, float y, float z, float now, float want, float[] side, int s) {
        float dx = x - side[s];
        float dy = y - side[s + 1];
        float dz = z - side[s + 2];
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len > 1e-6f) {
            float k = (now < 0 ? -1 : 1) / len;
            dx *= k;
            dy *= k;
            dz *= k;
        } else {
            dx = side[s + 3];
            dy = side[s + 4];
            dz = side[s + 5];
        }
        side[s] += dx * want;
        side[s + 1] += dy * want;
        side[s + 2] += dz * want;
    }

    static float GM_Side(GM_Surface surface, float x, float y, float z, float[] out, int o) {
        float[] p = surface.points;
        int[] tris = surface.tris;
        float[] s = surface.spheres;
        float best = Float.MAX_VALUE;
        float bestRoot = Float.MAX_VALUE;
        int at = -1;
        float bu = 0;
        float bv = 0;
        float bw = 0;
        for (int t = 0; t < tris.length / 3; t++) {
            float dx = x - s[t * 4];
            float dy = y - s[t * 4 + 1];
            float dz = z - s[t * 4 + 2];
            float reach = bestRoot + s[t * 4 + 3];
            if (at >= 0 && dx * dx + dy * dy + dz * dz > reach * reach) {
                continue;
            }
            float d = GM_Closest(p, tris[t * 3] * 3, tris[t * 3 + 1] * 3, tris[t * 3 + 2] * 3, x, y, z, out, o + 6);
            if (d < best) {
                best = d;
                bestRoot = (float) Math.sqrt(d);
                at = t;
                bu = out[o + 6];
                bv = out[o + 7];
                bw = out[o + 8];
            }
        }
        if (at < 0) {
            out[o] = x;
            out[o + 1] = y;
            out[o + 2] = z;
            out[o + 3] = 0;
            out[o + 4] = 0;
            out[o + 5] = 0;
            return Float.MAX_VALUE;
        }
        int ia = tris[at * 3] * 3;
        int ib = tris[at * 3 + 1] * 3;
        int ic = tris[at * 3 + 2] * 3;
        for (int a = 0; a < 3; a++) {
            out[o + a] = bu * p[ia + a] + bv * p[ib + a] + bw * p[ic + a];
        }
        float ux = p[ib] - p[ia];
        float uy = p[ib + 1] - p[ia + 1];
        float uz = p[ib + 2] - p[ia + 2];
        float vx = p[ic] - p[ia];
        float vy = p[ic + 1] - p[ia + 1];
        float vz = p[ic + 2] - p[ia + 2];
        float nx = uy * vz - uz * vy;
        float ny = uz * vx - ux * vz;
        float nz = ux * vy - uy * vx;
        float k = surface.orient / (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        out[o + 3] = nx * k;
        out[o + 4] = ny * k;
        out[o + 5] = nz * k;
        out[o + 6] = bu >= bv && bu >= bw ? tris[at * 3] : bv >= bw ? tris[at * 3 + 1] : tris[at * 3 + 2];
        float facing = (x - out[o]) * out[o + 3] + (y - out[o + 1]) * out[o + 4] + (z - out[o + 2]) * out[o + 5];
        return facing >= 0 ? bestRoot : -bestRoot;
    }

    static void GM_Field(GM_Fit fit, float x, float y, float z, float[] out, int o) {
        int nx = fit.size[0];
        int ny = fit.size[1];
        int nz = fit.size[2];
        float fx = Math.max(0, Math.min(nx - 1.001f, (x - fit.lo[0]) / GM_Cell));
        float fy = Math.max(0, Math.min(ny - 1.001f, (y - fit.lo[1]) / GM_Cell));
        float fz = Math.max(0, Math.min(nz - 1.001f, (z - fit.lo[2]) / GM_Cell));
        int ix = (int) fx;
        int iy = (int) fy;
        int iz = (int) fz;
        float tx = fx - ix;
        float ty = fy - iy;
        float tz = fz - iz;
        out[o] = 0;
        out[o + 1] = 0;
        out[o + 2] = 0;
        for (int dz = 0; dz < 2; dz++) {
            float wz = dz == 0 ? 1 - tz : tz;
            for (int dy = 0; dy < 2; dy++) {
                float wy = dy == 0 ? 1 - ty : ty;
                for (int dx = 0; dx < 2; dx++) {
                    float w = (dx == 0 ? 1 - tx : tx) * wy * wz;
                    int at = ((iz + dz) * ny + iy + dy) * nx + ix + dx;
                    if (!fit.done[at]) {
                        GM_Node(fit, at);
                    }
                    out[o] += w * fit.grid[at * 3];
                    out[o + 1] += w * fit.grid[at * 3 + 1];
                    out[o + 2] += w * fit.grid[at * 3 + 2];
                }
            }
        }
    }

    private static void GM_Node(GM_Fit fit, int at) {
        int nx = fit.size[0];
        int ny = fit.size[1];
        float x = fit.lo[0] + at % nx * GM_Cell;
        float y = fit.lo[1] + at / nx % ny * GM_Cell;
        float z = fit.lo[2] + at / (nx * ny) * GM_Cell;
        float[] p = fit.spots;
        int[] near = new int[GM_Near];
        float[] far = new float[GM_Near];
        int found = 0;
        for (int i = 0; i < p.length / 3; i++) {
            float dx = p[i * 3] - x;
            float dy = p[i * 3 + 1] - y;
            float dz = p[i * 3 + 2] - z;
            float d = dx * dx + dy * dy + dz * dz;
            int k;
            if (found < GM_Near) {
                k = found++;
            } else if (d < far[GM_Near - 1]) {
                k = GM_Near - 1;
            } else {
                continue;
            }
            while (k > 0 && far[k - 1] > d) {
                far[k] = far[k - 1];
                near[k] = near[k - 1];
                k--;
            }
            far[k] = d;
            near[k] = i;
        }
        float total = 0;
        float mx = 0;
        float my = 0;
        float mz = 0;
        for (int k = 0; k < found; k++) {
            float root = (float) Math.sqrt(far[k]) + 1e-3f;
            float w = 1 / (root * root);
            mx += w * fit.spotMoves[near[k] * 3];
            my += w * fit.spotMoves[near[k] * 3 + 1];
            mz += w * fit.spotMoves[near[k] * 3 + 2];
            total += w;
        }
        if (total > 0) {
            fit.grid[at * 3] = mx / total;
            fit.grid[at * 3 + 1] = my / total;
            fit.grid[at * 3 + 2] = mz / total;
        }
        fit.done[at] = true;
    }

    static float GM_Closest(float[] p, int ia, int ib, int ic, float x, float y, float z, float[] bary, int o) {
        float abx = p[ib] - p[ia];
        float aby = p[ib + 1] - p[ia + 1];
        float abz = p[ib + 2] - p[ia + 2];
        float acx = p[ic] - p[ia];
        float acy = p[ic + 1] - p[ia + 1];
        float acz = p[ic + 2] - p[ia + 2];
        float apx = x - p[ia];
        float apy = y - p[ia + 1];
        float apz = z - p[ia + 2];
        float d1 = abx * apx + aby * apy + abz * apz;
        float d2 = acx * apx + acy * apy + acz * apz;
        float u;
        float v;
        float w;
        float bpx = x - p[ib];
        float bpy = y - p[ib + 1];
        float bpz = z - p[ib + 2];
        float d3 = abx * bpx + aby * bpy + abz * bpz;
        float d4 = acx * bpx + acy * bpy + acz * bpz;
        float cpx = x - p[ic];
        float cpy = y - p[ic + 1];
        float cpz = z - p[ic + 2];
        float d5 = abx * cpx + aby * cpy + abz * cpz;
        float d6 = acx * cpx + acy * cpy + acz * cpz;
        float vc = d1 * d4 - d3 * d2;
        float vb = d5 * d2 - d1 * d6;
        float va = d3 * d6 - d5 * d4;
        if (d1 <= 0 && d2 <= 0) {
            u = 1;
            v = 0;
            w = 0;
        } else if (d3 >= 0 && d4 <= d3) {
            u = 0;
            v = 1;
            w = 0;
        } else if (vc <= 0 && d1 >= 0 && d3 <= 0) {
            v = d1 / (d1 - d3);
            u = 1 - v;
            w = 0;
        } else if (d6 >= 0 && d5 <= d6) {
            u = 0;
            v = 0;
            w = 1;
        } else if (vb <= 0 && d2 >= 0 && d6 <= 0) {
            w = d2 / (d2 - d6);
            u = 1 - w;
            v = 0;
        } else if (va <= 0 && d4 - d3 >= 0 && d5 - d6 >= 0) {
            w = (d4 - d3) / (d4 - d3 + d5 - d6);
            u = 0;
            v = 1 - w;
        } else {
            float scale = 1 / (va + vb + vc);
            v = vb * scale;
            w = vc * scale;
            u = 1 - v - w;
        }
        bary[o] = u;
        bary[o + 1] = v;
        bary[o + 2] = w;
        float qx = u * p[ia] + v * p[ib] + w * p[ic] - x;
        float qy = u * p[ia + 1] + v * p[ib + 1] + w * p[ic + 1] - y;
        float qz = u * p[ia + 2] + v * p[ib + 2] + w * p[ic + 2] - z;
        return qx * qx + qy * qy + qz * qz;
    }

    static boolean GM_Solve(float[] m, int at, float x, float y, float z, float[] out, int o) {
        float a0 = m[at];
        float a1 = m[at + 1];
        float a2 = m[at + 2];
        float a3 = m[at + 3];
        float a4 = m[at + 4];
        float a5 = m[at + 5];
        float a6 = m[at + 6];
        float a7 = m[at + 7];
        float a8 = m[at + 8];
        float det = a0 * (a4 * a8 - a5 * a7) - a1 * (a3 * a8 - a5 * a6) + a2 * (a3 * a7 - a4 * a6);
        if (Math.abs(det) < 1e-6f) {
            return false;
        }
        float i = 1 / det;
        out[o] = ((a4 * a8 - a5 * a7) * x - (a1 * a8 - a2 * a7) * y + (a1 * a5 - a2 * a4) * z) * i;
        out[o + 1] = (-(a3 * a8 - a5 * a6) * x + (a0 * a8 - a2 * a6) * y - (a0 * a5 - a2 * a3) * z) * i;
        out[o + 2] = ((a3 * a7 - a4 * a6) * x - (a0 * a7 - a1 * a6) * y + (a0 * a4 - a1 * a3) * z) * i;
        return true;
    }

    static float[][] GM_All_Axes() {
        float[][] all = new float[48][];
        int at = 0;
        int[][] orders = {{0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}};
        for (int[] order : orders) {
            for (int signs = 0; signs < 8; signs++) {
                float[] m = new float[9];
                for (int r = 0; r < 3; r++) {
                    m[r * 3 + order[r]] = (signs >> r & 1) == 0 ? 1 : -1;
                }
                all[at++] = m;
            }
        }
        return all;
    }

    static float[] GM_Fit_Axes(float[] h, float[] d, int[] pair, boolean middle) {
        float[] best = null;
        int count = 0;
        for (int k : pair) {
            count += k >= 0 ? 1 : 0;
        }
        float[] moves = new float[count];
        float[] apart = new float[count * 3];
        float[] shift = new float[3];
        for (float[] m : GM_All_Axes()) {
            GM_Fit_Offset(h, d, pair, m, middle, apart, shift);
            float sx = shift[0];
            float sy = shift[1];
            float sz = shift[2];
            int at = 0;
            for (int i = 0; i < pair.length; i++) {
                int k = pair[i];
                if (k < 0) {
                    continue;
                }
                float dx = h[i * 3] - (m[0] * d[k * 3] + m[1] * d[k * 3 + 1] + m[2] * d[k * 3 + 2] + sx);
                float dy = h[i * 3 + 1] - (m[3] * d[k * 3] + m[4] * d[k * 3 + 1] + m[5] * d[k * 3 + 2] + sy);
                float dz = h[i * 3 + 2] - (m[6] * d[k * 3] + m[7] * d[k * 3 + 1] + m[8] * d[k * 3 + 2] + sz);
                moves[at++] = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            }
            Arrays.sort(moves);
            float median = moves[count / 2];
            if (best == null || median < best[12]) {
                float det = m[0] * (m[4] * m[8] - m[5] * m[7]) - m[1] * (m[3] * m[8] - m[5] * m[6]) + m[2] * (m[3] * m[7] - m[4] * m[6]);
                best = new float[] {m[0], m[1], m[2], m[3], m[4], m[5], m[6], m[7], m[8], sx, sy, sz, median, det};
            }
        }
        return best;
    }

    static void GM_Fit_Offset(float[] h, float[] d, int[] pair, float[] m, boolean middle, float[] apart, float[] shift) {
        int count = apart.length / 3;
        float sx = 0;
        float sy = 0;
        float sz = 0;
        int at = 0;
        for (int i = 0; i < pair.length; i++) {
            int k = pair[i];
            if (k < 0) {
                continue;
            }
            float dx = h[i * 3] - (m[0] * d[k * 3] + m[1] * d[k * 3 + 1] + m[2] * d[k * 3 + 2]);
            float dy = h[i * 3 + 1] - (m[3] * d[k * 3] + m[4] * d[k * 3 + 1] + m[5] * d[k * 3 + 2]);
            float dz = h[i * 3 + 2] - (m[6] * d[k * 3] + m[7] * d[k * 3 + 1] + m[8] * d[k * 3 + 2]);
            sx += dx;
            sy += dy;
            sz += dz;
            apart[at] = dx;
            apart[count + at] = dy;
            apart[count * 2 + at] = dz;
            at++;
        }
        if (!middle) {
            shift[0] = sx / count;
            shift[1] = sy / count;
            shift[2] = sz / count;
            return;
        }
        for (int a = 0; a < 3; a++) {
            Arrays.sort(apart, a * count, (a + 1) * count);
            shift[a] = apart[a * count + count / 2];
        }
    }

    static int[] GM_Pair(float[] humanUv, float[] dwarfUv, boolean flip) {
        int[] pair = new int[humanUv.length / 2];
        for (int i = 0; i < pair.length; i++) {
            float u = humanUv[i * 2];
            float v = humanUv[i * 2 + 1];
            float nearest = GM_Uv_Near * GM_Uv_Near;
            pair[i] = -1;
            for (int k = 0; k + 1 < dwarfUv.length; k += 2) {
                float du = dwarfUv[k] - u;
                float dv = (flip ? 1 - dwarfUv[k + 1] : dwarfUv[k + 1]) - v;
                float d = du * du + dv * dv;
                if (d < nearest) {
                    nearest = d;
                    pair[i] = k / 2;
                }
            }
        }
        return pair;
    }

    static float[] GM_Points(GM_Mesh m, int element, int size) {
        float[] out = new float[m.count * size];
        for (int v = 0; v < m.count; v++) {
            for (int a = 0; a < size; a++) {
                out[v * size + a] = m.GM_Get(v, element, a);
            }
        }
        return out;
    }

    static float[] GM_To_Body(Object itemSkinning, Object humanSkinning) {
        SkinningData itemBones = (SkinningData) itemSkinning;
        SkinningData humanBones = (SkinningData) humanSkinning;
        float[] itemOff = GM_Races_Shape.GM_Offsets_Build(itemBones);
        return GM_To_Body(itemOff, GM_Races_Shape.GM_Names(itemBones, itemOff.length / 16), humanBones.boneIndices, GM_Races_Shape.GM_Offsets_Build(humanBones));
    }

    static float[] GM_To_Body(float[] itemOff, String[] itemNames, Map<String, Integer> humanIndices, float[] humanOff) {
        int nj = itemOff.length / 16;
        float[] toBody = new float[nj * 16];
        float[] bind = new float[16];
        for (int j = 0; j < nj; j++) {
            Integer b = itemNames[j] == null ? null : humanIndices.get(itemNames[j]);
            if (b == null || b * 16 + 16 > humanOff.length || GM_Unframed(humanOff, b * 16)) {
                toBody[j * 16] = 1;
                toBody[j * 16 + 5] = 1;
                toBody[j * 16 + 10] = 1;
                toBody[j * 16 + 15] = 1;
                continue;
            }
            GM_Races_Rig.GM_Invert(humanOff, b * 16, bind, 0);
            GM_Races_Rig.GM_Multiply(bind, 0, itemOff, j * 16, toBody, j * 16);
        }
        return toBody;
    }

    static boolean GM_Unframed(float[] offsets, int o) {
        for (int k = 0; k < 16; k++) {
            if (offsets[o + k] != (k % 5 == 0 ? 1 : 0)) {
                return false;
            }
        }
        return true;
    }

    static GM_Mesh GM_Read(Object vb) throws ReflectiveOperationException {
        Object handle = GM_Races.GM_Vbo_Handle.get(vb);
        int[] elements = (int[]) GM_Races.GM_Vbo_Elements.get(vb);
        Object format = GM_Races.GM_Vbo_Format.get(vb);
        if (!(handle instanceof VertexBufferObject.Vbo vbo) || elements == null || elements.length == 0 || !(format instanceof VertexBufferObject.VertexFormat f)) {
            return null;
        }
        GM_Mesh m = new GM_Mesh();
        m.format = f;
        m.elements = elements;
        int most = 0;
        for (int e : elements) {
            most = Math.max(most, e);
        }
        m.count = most + 1;
        m.stride = f.getStride();
        m.position = f.indexOf(VertexBufferObject.VertexType.VertexArray);
        m.normal = f.indexOf(VertexBufferObject.VertexType.NormalArray);
        m.weight = f.indexOf(VertexBufferObject.VertexType.BlendWeightArray);
        m.index = f.indexOf(VertexBufferObject.VertexType.BlendIndexArray);
        m.uv = f.indexOf(VertexBufferObject.VertexType.TextureCoordArray);
        if (m.position < 0 || vbo.vboId <= 0) {
            return null;
        }
        m.bytes = ByteBuffer.allocateDirect(m.count * m.stride).order(ByteOrder.nativeOrder());
        int before = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo.vboId);
        GL15.glGetBufferSubData(GL15.GL_ARRAY_BUFFER, 0L, m.bytes);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, before);
        return m;
    }

    private static Object GM_Upload(GM_Mesh m, int[] elements) {
        VertexBufferObject.VertexArray array = new VertexBufferObject.VertexArray(m.format, m.count);
        ByteBuffer target = array.buffer;
        m.bytes.position(0);
        target.position(0);
        target.put(m.bytes);
        target.position(0);
        int arrays = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        int indices = GL11.glGetInteger(GL15.GL_ELEMENT_ARRAY_BUFFER_BINDING);
        VertexBufferObject copy = new VertexBufferObject(array, elements, false);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, arrays);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, indices);
        return copy;
    }

    private static void GM_Count(long start, String what, Object copy) {
        long spent = System.nanoTime() - start;
        GM_Built++;
        GM_Built_Nanos += spent;
        if (GM_Races.GM_Dev) {
            System.out.println("[GL_Java] GM_Races copy: " + what + " " + (copy == null ? "not needed or refused" : "built") + " in " + String.format("%.2f", spent / 1e6) + " ms (" + GM_Built + " so far, " + String.format("%.1f", GM_Built_Nanos / 1e6) + " ms in all)");
        }
    }
}
