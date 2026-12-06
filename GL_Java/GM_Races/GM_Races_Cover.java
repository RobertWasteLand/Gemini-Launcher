package GL_Java.GM_Races;

import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.model.SkinningData;

final class GM_Races_Cover {
    static final String GM_Head = "Bip01_Head";
    static final float GM_Extra_Least = 0.001f;
    static final float GM_Footprint = 0.025f;
    static final float GM_Head_Least = 0.5f;
    static final double GM_Share_Most = 0.5;
    static final double GM_Past = 0.0005;
    static final double GM_Through = 0.008;
    static final double GM_Flat = 1e-12;
    static final double GM_Ray_Flat = 1e-14;
    static final double GM_Grid = 1e5;
    static final ConcurrentHashMap<Object, GM_Worn> GM_Worn_On = new ConcurrentHashMap<>();
    private static final Map<Object, Map<String, Boolean>> GM_Verdicts = new IdentityHashMap<>();

    private GM_Races_Cover() {
    }

    static final class GM_Worn {
        Object[] items = new Object[8];
        volatile int count;
        volatile boolean open;
    }

    static final class GM_Extra {
        final Object body;
        final String key;
        final String name;
        final Object humanBones;
        final double[] corners;
        final double[] boxes;
        final double[] around;
        final double[] footprint;
        final double[] centre;
        final float[] skin;
        final int[] skinTris;

        GM_Extra(Object body, String key, String name, Object humanBones, double[] corners, double[] footprint, double[] centre, float[] skin, int[] skinTris) {
            this.body = body;
            this.key = key;
            this.name = name;
            this.humanBones = humanBones;
            this.corners = corners;
            this.footprint = footprint;
            this.centre = centre;
            this.skin = skin;
            this.skinTris = skinTris;
            int n = corners.length / 9;
            boxes = new double[n * 6];
            around = new double[] {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
            for (int t = 0; t < n; t++) {
                GM_Box(corners, t * 9, boxes, t * 6);
                for (int a = 0; a < 3; a++) {
                    around[a] = Math.min(around[a], boxes[t * 6 + a]);
                    around[3 + a] = Math.max(around[3 + a], boxes[t * 6 + 3 + a]);
                }
            }
        }
    }

    static void GM_Clear() {
        GM_Worn_On.clear();
    }

    static void GM_Palette(Object data) {
        if (GM_Worn_On.isEmpty()) {
            return;
        }
        AnimatedModel.AnimatedModelInstanceRenderData d = (AnimatedModel.AnimatedModelInstanceRenderData) data;
        if (d.parent == null) {
            GM_Worn worn = GM_Worn_On.get(data);
            if (worn != null) {
                worn.open = false;
                worn.count = 0;
            }
            return;
        }
        GM_Worn worn = GM_Worn_On.get(d.parent);
        ModelInstance mi = d.modelInstance;
        if (worn == null || !worn.open || mi == null || mi.getItemVisual() == null) {
            return;
        }
        int n = worn.count;
        if (n == worn.items.length) {
            worn.items = Arrays.copyOf(worn.items, n * 2);
        }
        worn.items[n] = data;
        worn.count = n + 1;
    }

    static void GM_Open(Object body) {
        GM_Worn_On.computeIfAbsent(body, k -> new GM_Worn()).open = true;
    }

    static boolean GM_Covered(GM_Extra extra, Object body) {
        if (extra.corners.length == 0) {
            return false;
        }
        GM_Worn worn = GM_Worn_On.get(body);
        if (worn == null || !worn.open) {
            return false;
        }
        int n = worn.count;
        Object[] items = worn.items;
        for (int i = 0; i < n && i < items.length; i++) {
            if (GM_Verdict(extra, items[i])) {
                return true;
            }
        }
        return false;
    }

    private static boolean GM_Verdict(GM_Extra extra, Object itemData) {
        AnimatedModel.AnimatedModelInstanceRenderData d = (AnimatedModel.AnimatedModelInstanceRenderData) itemData;
        ModelInstance mi = d.modelInstance;
        if (mi == null || mi.model == null || mi.model.mesh == null || mi.model.mesh.vb == null) {
            return false;
        }
        Object vb = mi.model.mesh.vb;
        Map<String, Boolean> byBody = GM_Verdicts.get(vb);
        Boolean known = byBody == null ? null : byBody.get(extra.key);
        if (known != null) {
            return known;
        }
        long start = System.nanoTime();
        double[] measured = null;
        String why = null;
        try {
            GM_Races_Copy.GM_Mesh m = GM_Races_Copy.GM_Read(vb);
            if (m == null) {
                return false;
            }
            double[] points = GM_Item_Points(extra, d, m);
            if (points == null) {
                why = "cannot be placed";
            } else {
                measured = GM_Measure(extra, points, m.elements);
            }
        } catch (Throwable t) {
            why = "failed (" + t + ")";
            GM_Races.GM_Note(extra.name, "the check of " + mi.model.name + " over the race's own parts failed (" + t + "), so they show through it");
        }
        boolean hides = GM_Hides(measured);
        if (byBody == null) {
            byBody = new HashMap<>();
            GM_Verdicts.put(vb, byBody);
        }
        byBody.put(extra.key, hides);
        if (GM_Races.GM_Dev) {
            String what = why != null ? why : measured == null ? "does not cross them" : String.format("crosses them, %.0f %% of the skin around them covered, up to %.1f mm off the head", measured[0] * 100, measured[1] * 1000);
            System.out.println("[GL_Java] GM_Races cover: " + mi.model.name + " on " + extra.name + " " + (hides ? "hides" : "shows") + " the race's own parts: " + what + " (" + String.format("%.2f", (System.nanoTime() - start) / 1e6) + " ms)");
        }
        return hides;
    }

    private static double[] GM_Item_Points(GM_Extra extra, Object itemData, GM_Races_Copy.GM_Mesh m) {
        AnimatedModel.AnimatedModelInstanceRenderData d = (AnimatedModel.AnimatedModelInstanceRenderData) itemData;
        ModelInstance mi = d.modelInstance;
        float[] place = null;
        float[] toBody = null;
        if (mi.model.isStatic) {
            if (d.parent == null || d.parent.modelInstance == null) {
                return null;
            }
            place = GM_Races_Copy.GM_Place(d.parent.modelInstance, mi, extra.humanBones, null);
            if (place == null) {
                return null;
            }
        } else if (mi.model.tag instanceof SkinningData && m.weight >= 0 && m.index >= 0) {
            toBody = GM_Races_Copy.GM_To_Body(mi.model.tag, extra.humanBones);
        }
        double[] out = new double[m.count * 3];
        float[] p = new float[3];
        float[] weights = new float[4];
        int[] bones = new int[4];
        float[] work = new float[GM_Races_Copy.GM_Work];
        int nj = toBody == null ? 0 : toBody.length / 16;
        for (int v = 0; v < m.count; v++) {
            for (int a = 0; a < 3; a++) {
                p[a] = m.GM_Get(v, m.position, a);
                out[v * 3 + a] = p[a];
            }
            if (place != null) {
                for (int a = 0; a < 3; a++) {
                    out[v * 3 + a] = place[a * 4] * p[0] + place[a * 4 + 1] * p[1] + place[a * 4 + 2] * p[2] + place[a * 4 + 3];
                }
            } else if (toBody != null) {
                for (int k = 0; k < 4; k++) {
                    weights[k] = m.GM_Get(v, m.weight, k);
                    bones[k] = Math.round(m.GM_Get(v, m.index, k));
                }
                if (GM_Races_Copy.GM_Blend(toBody, nj, weights, bones, p, work)) {
                    for (int a = 0; a < 3; a++) {
                        out[v * 3 + a] = work[a];
                    }
                }
            }
        }
        return out;
    }

    static float[] GM_Head_Weights(GM_Races_Copy.GM_Mesh h, Object humanSkinning) {
        float[] head = new float[h.count];
        Integer bone = ((SkinningData) humanSkinning).boneIndices.get(GM_Head);
        if (bone == null || h.weight < 0 || h.index < 0) {
            return head;
        }
        for (int v = 0; v < h.count; v++) {
            for (int k = 0; k < 4; k++) {
                if (Math.round(h.GM_Get(v, h.index, k)) == bone) {
                    head[v] += h.GM_Get(v, h.weight, k);
                }
            }
        }
        return head;
    }

    static GM_Extra GM_Extra_Build(Object body, String key, String name, Object humanBones, float[] human, int[] humanTris, float[] head, float[] race, int[] raceTris) {
        int hn = human.length / 3;
        int rn = race.length / 3;
        boolean[] extra = new boolean[rn];
        double least = (double) GM_Extra_Least * GM_Extra_Least;
        for (int r = 0; r < rn; r++) {
            double best = Double.MAX_VALUE;
            for (int h = 0; h < hn && best > least; h++) {
                best = Math.min(best, GM_Square(race, r * 3, human, h * 3));
            }
            extra[r] = best > least;
        }
        int count = 0;
        for (int t = 0; t + 2 < raceTris.length; t += 3) {
            count += extra[raceTris[t]] || extra[raceTris[t + 1]] || extra[raceTris[t + 2]] ? 1 : 0;
        }
        double[] corners = new double[count * 9];
        int at = 0;
        for (int t = 0; t + 2 < raceTris.length; t += 3) {
            if (extra[raceTris[t]] || extra[raceTris[t + 1]] || extra[raceTris[t + 2]]) {
                for (int k = 0; k < 3; k++) {
                    for (int a = 0; a < 3; a++) {
                        corners[at++] = race[raceTris[t + k] * 3 + a];
                    }
                }
            }
        }
        Set<List<Long>> spots = new LinkedHashSet<>();
        Set<List<Long>> headSpots = new LinkedHashSet<>();
        for (int h = 0; h < hn; h++) {
            List<Long> spot = List.of(Math.round(human[h * 3] * GM_Grid), Math.round(human[h * 3 + 1] * GM_Grid), Math.round(human[h * 3 + 2] * GM_Grid));
            spots.add(spot);
            if (head[h] >= GM_Head_Least) {
                headSpots.add(spot);
            }
        }
        if (count == 0 || headSpots.isEmpty()) {
            return new GM_Extra(body, key, name, humanBones, new double[0], new double[0], new double[3], human, new int[0]);
        }
        double[] centre = new double[3];
        for (List<Long> spot : headSpots) {
            for (int a = 0; a < 3; a++) {
                centre[a] += spot.get(a) / GM_Grid / headSpots.size();
            }
        }
        double reach = (double) GM_Footprint * GM_Footprint;
        double[] found = new double[spots.size() * 3];
        int feet = 0;
        for (List<Long> spot : spots) {
            double x = spot.get(0) / GM_Grid;
            double y = spot.get(1) / GM_Grid;
            double z = spot.get(2) / GM_Grid;
            for (int r = 0; r < rn; r++) {
                if (!extra[r]) {
                    continue;
                }
                double dx = race[r * 3] - x;
                double dy = race[r * 3 + 1] - y;
                double dz = race[r * 3 + 2] - z;
                if (dx * dx + dy * dy + dz * dz < reach) {
                    found[feet * 3] = x;
                    found[feet * 3 + 1] = y;
                    found[feet * 3 + 2] = z;
                    feet++;
                    break;
                }
            }
        }
        int skinCount = 0;
        int[] skinTris = new int[humanTris.length];
        for (int t = 0; t + 2 < humanTris.length; t += 3) {
            if (head[humanTris[t]] > 0 || head[humanTris[t + 1]] > 0 || head[humanTris[t + 2]] > 0) {
                for (int k = 0; k < 3; k++) {
                    skinTris[skinCount++] = humanTris[t + k] * 3;
                }
            }
        }
        return new GM_Extra(body, key, name, humanBones, corners, Arrays.copyOf(found, feet * 3), centre, human, Arrays.copyOf(skinTris, skinCount));
    }

    static boolean GM_Hides(double[] measured) {
        return measured != null && (measured[0] > GM_Share_Most || measured[1] > GM_Through);
    }

    static double[] GM_Measure(GM_Extra extra, double[] points, int[] tris) {
        int en = extra.corners.length / 9;
        if (en == 0) {
            return null;
        }
        double[] item = new double[9];
        double[] box = new double[6];
        double[] hit = new double[3];
        float[] bary = new float[3];
        double off = -1;
        for (int t = 0; t + 2 < tris.length; t += 3) {
            for (int k = 0; k < 3; k++) {
                for (int a = 0; a < 3; a++) {
                    item[k * 3 + a] = points[tris[t + k] * 3 + a];
                }
            }
            GM_Box(item, 0, box, 0);
            if (!GM_Overlap(box, 0, extra.around, 0)) {
                continue;
            }
            for (int i = 0; i < en; i++) {
                if (!GM_Overlap(box, 0, extra.boxes, i * 6)) {
                    continue;
                }
                int o = i * 9;
                for (int k = 0; k < 3; k++) {
                    int next = (k + 1) % 3;
                    if (GM_Segment(extra.corners, o + k * 3, o + next * 3, item, 0, 3, 6, hit)) {
                        off = Math.max(off, GM_Skin_Distance(extra, hit, bary));
                    }
                    if (GM_Segment(item, k * 3, next * 3, extra.corners, o, o + 3, o + 6, hit)) {
                        off = Math.max(off, GM_Skin_Distance(extra, hit, bary));
                    }
                }
            }
        }
        if (off < 0) {
            return null;
        }
        int feet = extra.footprint.length / 3;
        int covered = 0;
        double[] dir = new double[3];
        for (int f = 0; f < feet; f++) {
            double r = 0;
            for (int a = 0; a < 3; a++) {
                dir[a] = extra.footprint[f * 3 + a] - extra.centre[a];
                r += dir[a] * dir[a];
            }
            r = Math.sqrt(r);
            if (r <= 0) {
                continue;
            }
            for (int a = 0; a < 3; a++) {
                dir[a] /= r;
            }
            double far = -1;
            for (int t = 0; t + 2 < tris.length; t += 3) {
                far = Math.max(far, GM_Ray(extra.centre, dir, points, tris[t] * 3, tris[t + 1] * 3, tris[t + 2] * 3));
            }
            if (far > r + GM_Past) {
                covered++;
            }
        }
        return new double[] {feet == 0 ? 0 : (double) covered / feet, off};
    }

    private static double GM_Skin_Distance(GM_Extra extra, double[] at, float[] bary) {
        float best = Float.MAX_VALUE;
        for (int t = 0; t + 2 < extra.skinTris.length; t += 3) {
            best = Math.min(best, GM_Races_Copy.GM_Closest(extra.skin, extra.skinTris[t], extra.skinTris[t + 1], extra.skinTris[t + 2], (float) at[0], (float) at[1], (float) at[2], bary, 0));
        }
        return Math.sqrt(best);
    }

    static boolean GM_Segment(double[] s, int p0, int p1, double[] tri, int a, int b, int c, double[] out) {
        double dx = s[p1] - s[p0];
        double dy = s[p1 + 1] - s[p0 + 1];
        double dz = s[p1 + 2] - s[p0 + 2];
        double e1x = tri[b] - tri[a];
        double e1y = tri[b + 1] - tri[a + 1];
        double e1z = tri[b + 2] - tri[a + 2];
        double e2x = tri[c] - tri[a];
        double e2y = tri[c + 1] - tri[a + 1];
        double e2z = tri[c + 2] - tri[a + 2];
        double px = dy * e2z - dz * e2y;
        double py = dz * e2x - dx * e2z;
        double pz = dx * e2y - dy * e2x;
        double det = e1x * px + e1y * py + e1z * pz;
        if (Math.abs(det) <= GM_Flat) {
            return false;
        }
        double inv = 1 / det;
        double sx = s[p0] - tri[a];
        double sy = s[p0 + 1] - tri[a + 1];
        double sz = s[p0 + 2] - tri[a + 2];
        double u = (sx * px + sy * py + sz * pz) * inv;
        double qx = sy * e1z - sz * e1y;
        double qy = sz * e1x - sx * e1z;
        double qz = sx * e1y - sy * e1x;
        double v = (dx * qx + dy * qy + dz * qz) * inv;
        double w = (e2x * qx + e2y * qy + e2z * qz) * inv;
        if (u < 0 || v < 0 || u + v > 1 || w < 0 || w > 1) {
            return false;
        }
        out[0] = s[p0] + dx * w;
        out[1] = s[p0 + 1] + dy * w;
        out[2] = s[p0 + 2] + dz * w;
        return true;
    }

    static double GM_Ray(double[] origin, double[] dir, double[] p, int a, int b, int c) {
        double e1x = p[b] - p[a];
        double e1y = p[b + 1] - p[a + 1];
        double e1z = p[b + 2] - p[a + 2];
        double e2x = p[c] - p[a];
        double e2y = p[c + 1] - p[a + 1];
        double e2z = p[c + 2] - p[a + 2];
        double px = dir[1] * e2z - dir[2] * e2y;
        double py = dir[2] * e2x - dir[0] * e2z;
        double pz = dir[0] * e2y - dir[1] * e2x;
        double det = e1x * px + e1y * py + e1z * pz;
        if (Math.abs(det) <= GM_Ray_Flat) {
            return -1;
        }
        double inv = 1 / det;
        double sx = origin[0] - p[a];
        double sy = origin[1] - p[a + 1];
        double sz = origin[2] - p[a + 2];
        double u = (sx * px + sy * py + sz * pz) * inv;
        double qx = sy * e1z - sz * e1y;
        double qy = sz * e1x - sx * e1z;
        double qz = sx * e1y - sy * e1x;
        double v = (dir[0] * qx + dir[1] * qy + dir[2] * qz) * inv;
        double t = (e2x * qx + e2y * qy + e2z * qz) * inv;
        return u >= 0 && v >= 0 && u + v <= 1 && t > 0 ? t : -1;
    }

    private static void GM_Box(double[] tri, int o, double[] box, int b) {
        for (int a = 0; a < 3; a++) {
            box[b + a] = Math.min(tri[o + a], Math.min(tri[o + 3 + a], tri[o + 6 + a]));
            box[b + 3 + a] = Math.max(tri[o + a], Math.max(tri[o + 3 + a], tri[o + 6 + a]));
        }
    }

    private static boolean GM_Overlap(double[] one, int o, double[] two, int t) {
        for (int a = 0; a < 3; a++) {
            if (one[o + 3 + a] < two[t + a] || one[o + a] > two[t + 3 + a]) {
                return false;
            }
        }
        return true;
    }

    private static double GM_Square(float[] p, int i, float[] q, int j) {
        double dx = p[i] - q[j];
        double dy = p[i + 1] - q[j + 1];
        double dz = p[i + 2] - q[j + 2];
        return dx * dx + dy * dy + dz * dz;
    }
}
