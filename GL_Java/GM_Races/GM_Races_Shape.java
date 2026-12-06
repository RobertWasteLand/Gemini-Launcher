package GL_Java.GM_Races;

import java.nio.FloatBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.lwjgl.util.vector.Matrix4f;
import zombie.characters.IsoGameCharacter;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.visual.ItemVisual;

final class GM_Races_Shape {
    static final int GM_Most = 60;
    static final double GM_Ease = 0.25;
    static final ConcurrentHashMap<Object, GM_Races_Pose> GM_Poses = new ConcurrentHashMap<>();
    static final ConcurrentHashMap<Object, Object> GM_Shaped = new ConcurrentHashMap<>();
    private static final Object GM_Unshaped = new Object();
    private static final Map<Object, Map<GM_Races_Race, GM_Races_Rig>> GM_Rigs = new IdentityHashMap<>();
    private static final Map<Object, Map<Object, int[]>> GM_Maps = new IdentityHashMap<>();
    private static final Map<Object, float[]> GM_Offsets = new IdentityHashMap<>();
    private static final float[] GM_Model = new float[GM_Most * 16];
    private static final float[] GM_Product = new float[16];
    private static final float[] GM_Hinge = new float[16];
    private static final float[] GM_Flapped = new float[16];
    private static final ThreadLocal<float[]> GM_Column = ThreadLocal.withInitial(() -> new float[16]);

    private GM_Races_Shape() {
    }

    static void GM_Clear() {
        GM_Poses.clear();
        GM_Shaped.clear();
        GM_Rigs.clear();
        GM_Races_Cover.GM_Clear();
    }

    static final class GM_Races_Pose {
        final GM_Races_Rig rig;
        final float[][] drawn = new float[2][];
        final float[] q;
        final double phase;
        volatile int front;
        float u = 1;
        int rest;
        int owner;
        boolean live;
        double time;
        float flap;

        GM_Races_Pose(GM_Races_Rig rig, int seed) {
            this.rig = rig;
            this.drawn[0] = new float[rig.n * 16];
            this.drawn[1] = new float[rig.n * 16];
            this.q = new float[rig.n * 3];
            this.phase = (seed & 0xffff) * (2 * Math.PI / 65536);
        }
    }

    static void GM_Palette(Object data) {
        try {
            if (GM_Races.GM_Now.length == 0 || GM_Races.GM_Is_Off()) {
                return;
            }
            GM_Races_Cover.GM_Palette(data);
            AnimatedModel.AnimatedModelInstanceRenderData d = (AnimatedModel.AnimatedModelInstanceRenderData) data;
            ModelInstance mi = d.modelInstance;
            if (mi == null || mi.model == null || mi.model.isStatic || mi.animPlayer == null || d.matrixPalette == null || !mi.animPlayer.isReady()) {
                GM_Unshape(data);
                return;
            }
            AnimationPlayer player = mi.animPlayer;
            GM_Races_Race race = GM_Races.GM_Race_Of_Instance(mi);
            if (race == null) {
                if (mi.parent == null && !GM_Poses.isEmpty()) {
                    GM_Poses.remove(player);
                }
                GM_Unshape(data);
                return;
            }
            race.GM_Bodies();
            GM_Races_Rig rig = GM_Rig(player, race);
            GM_Races_Pose pose = GM_Poses.get(player);
            if (pose == null || pose.rig != rig || mi.parent == null) {
                pose = GM_Update(player, rig, pose, mi);
            }
            if (pose != null && GM_Write(d.matrixPalette, mi, player.getSkinningData(), pose)) {
                GM_Shaped.put(data, pose.rig);
                if (d.parent == null && !race.fit) {
                    GM_Races_Cover.GM_Open(data);
                }
            } else {
                GM_Unshape(data);
            }
        } catch (Throwable t) {
            GM_Races.GM_Off("the bone reshape failed (" + t + ")");
        }
    }

    private static void GM_Unshape(Object data) {
        if (!GM_Shaped.isEmpty()) {
            GM_Shaped.replace(data, GM_Unshaped);
        }
    }

    static GM_Races_Rig GM_Shape_Of(Object data) {
        return data != null && GM_Shaped.get(data) instanceof GM_Races_Rig rig ? rig : null;
    }

    private static GM_Races_Pose GM_Update(Object animationPlayer, GM_Races_Rig rig, GM_Races_Pose old, Object instance) {
        AnimationPlayer player = (AnimationPlayer) animationPlayer;
        if (rig == null || player.getModelTransformsCount() < rig.n) {
            return null;
        }
        GM_Races_Pose pose = old != null && old.rig == rig ? old : new GM_Races_Pose(rig, System.identityHashCode(player));
        for (int b = 0; b < rig.n; b++) {
            GM_Read(player.getModelTransformAt(b), GM_Model, b * 16);
        }
        int back = 1 - pose.front;
        GM_Races_Race race = rig.race;
        if (rig.size == 1 && race.wingLeft == null) {
            rig.GM_Pose(GM_Model, pose.q, pose.drawn[back]);
        } else {
            double now = System.nanoTime() * 1e-9;
            GM_Rest(pose, GM_Races.GM_Owner_Of(instance), rig.GM_Rest_Pose(GM_Model), now, pose != old);
            rig.GM_Pose(GM_Model, pose.q, pose.drawn[back], pose.u, race.height + GM_Motion(pose, race, now), pose.rest);
        }
        pose.front = back;
        if (pose != old) {
            GM_Poses.put(player, pose);
        }
        return pose;
    }

    static float GM_Motion(GM_Races_Pose pose, GM_Races_Race race, double now) {
        pose.flap = pose.u * race.flap * (float) Math.sin(2 * Math.PI * race.rate * now + pose.phase);
        return pose.live ? race.bob * (float) Math.sin(2 * Math.PI * now / race.period + pose.phase) : 0;
    }

    static void GM_Rest(GM_Races_Pose pose, Object who, int posed, double now, boolean fresh) {
        int rest = posed;
        pose.live = who instanceof IsoGameCharacter;
        if (who instanceof IsoGameCharacter c) {
            if (c.isSeatedInVehicle()) {
                rest = GM_Races_Rig.GM_Seated;
            } else if (c.isSittingOnFurniture() || c.isSitOnGround()) {
                rest = GM_Races_Rig.GM_Sitting;
            } else if (c.isOnBed() || c.isAsleep() || c.isOnFloor() || c.isKnockedDown() || c.isDead()) {
                rest = GM_Races_Rig.GM_Lying;
            } else {
                rest = GM_Races_Rig.GM_Flying;
            }
        }
        int id = System.identityHashCode(who);
        float aim = rest == GM_Races_Rig.GM_Flying ? 1 : 0;
        if (fresh || id != pose.owner) {
            pose.u = aim;
        } else {
            float step = (float) Math.max(0, (now - pose.time) / GM_Ease);
            pose.u = aim > pose.u ? Math.min(aim, pose.u + step) : Math.max(aim, pose.u - step);
        }
        if (rest != GM_Races_Rig.GM_Flying) {
            pose.rest = rest;
        }
        pose.owner = id;
        pose.time = now;
    }

    private static GM_Races_Rig GM_Rig(Object animationPlayer, GM_Races_Race race) {
        SkinningData sd = ((AnimationPlayer) animationPlayer).getSkinningData();
        if (sd == null) {
            return null;
        }
        Map<GM_Races_Race, GM_Races_Rig> byRace = GM_Rigs.get(sd);
        if (byRace == null) {
            byRace = new HashMap<>();
            GM_Rigs.put(sd, byRace);
        }
        GM_Races_Rig rig = byRace.get(race);
        if (rig == null) {
            int n = sd.boneOffset.size();
            if (n > GM_Most || sd.skeletonHierarchy.size() < n) {
                return null;
            }
            String[] names = GM_Names(sd, n);
            int[] parent = new int[n];
            for (int b = 0; b < n; b++) {
                parent[b] = sd.skeletonHierarchy.get(b);
            }
            ModelManager manager = ModelManager.instance;
            int sex = manager != null && manager.femaleModel != null && manager.femaleModel.tag == sd ? 1 : 0;
            rig = new GM_Races_Rig(names, parent, GM_Offsets_Of(sd), race, sex);
            byRace.put(race, rig);
        }
        return rig;
    }

    static String[] GM_Names(Object skinning, int n) {
        SkinningData sd = (SkinningData) skinning;
        String[] names = new String[n];
        for (Map.Entry<String, Integer> e : sd.boneIndices.entrySet()) {
            int i = e.getValue();
            if (i >= 0 && i < n) {
                names[i] = e.getKey();
            }
        }
        return names;
    }

    private static float[] GM_Offsets_Of(Object skinning) {
        float[] found = GM_Offsets.get(skinning);
        if (found == null) {
            found = GM_Offsets_Build(skinning);
            GM_Offsets.put(skinning, found);
        }
        return found;
    }

    static float[] GM_Offsets_Build(Object skinning) {
        List<Matrix4f> list = ((SkinningData) skinning).boneOffset;
        float[] found = new float[list.size() * 16];
        for (int i = 0; i < list.size(); i++) {
            Matrix4f m = list.get(i);
            if (m == null) {
                found[i * 16] = 1;
                found[i * 16 + 5] = 1;
                found[i * 16 + 10] = 1;
                found[i * 16 + 15] = 1;
            } else {
                GM_Read(m, found, i * 16);
            }
        }
        return found;
    }

    private static boolean GM_Write(FloatBuffer palette, Object instance, Object playerSkinning, GM_Races_Pose pose) {
        ModelInstance mi = (ModelInstance) instance;
        if (!(mi.model.tag instanceof SkinningData mesh)) {
            return false;
        }
        Map<Object, int[]> maps = GM_Maps.get(playerSkinning);
        if (maps == null) {
            maps = new IdentityHashMap<>();
            GM_Maps.put(playerSkinning, maps);
        }
        int[] map = maps.get(mesh);
        if (map == null) {
            map = GM_Map(playerSkinning, mesh);
            maps.put(mesh, map);
        }
        float[] offsets = GM_Offsets_Of(mesh);
        float[] drawn = pose.drawn[pose.front];
        int limit = palette.limit();
        int wing = GM_Wing_Of(mi, pose.rig);
        for (int j = 0; j < map.length; j++) {
            int b = map[j];
            if (b < 0 || b >= pose.rig.n || (j + 1) * 16 > limit) {
                continue;
            }
            GM_Races_Rig.GM_Multiply(drawn, b * 16, offsets, j * 16, GM_Product, 0);
            float[] put = GM_Product;
            if (wing != 0 && b == pose.rig.backPack) {
                GM_Races_Rig.GM_Hinge(wing * pose.flap, offsets, j * 16, GM_Hinge);
                GM_Races_Rig.GM_Multiply(GM_Product, 0, GM_Hinge, 0, GM_Flapped, 0);
                put = GM_Flapped;
            }
            for (int i = 0; i < 16; i++) {
                palette.put(j * 16 + i, put[i]);
            }
        }
        return true;
    }

    static int GM_Wing_Of(Object instance, GM_Races_Rig rig) {
        GM_Races_Race race = rig.race;
        if (race.wingLeft == null || rig.backPack < 0) {
            return 0;
        }
        ItemVisual visual = ((ModelInstance) instance).getItemVisual();
        String type = visual == null ? null : visual.getItemType();
        return race.wingLeft.equals(type) ? 1 : race.wingRight.equals(type) ? -1 : 0;
    }

    private static int[] GM_Map(Object playerSkinning, Object meshSkinning) {
        SkinningData player = (SkinningData) playerSkinning;
        SkinningData mesh = (SkinningData) meshSkinning;
        int[] map = new int[mesh.boneOffset.size()];
        Arrays.fill(map, -1);
        for (Map.Entry<String, Integer> e : mesh.boneIndices.entrySet()) {
            Integer b = player.boneIndices.get(e.getKey());
            int j = e.getValue();
            if (b != null && j >= 0 && j < map.length) {
                map[j] = b;
            }
        }
        return map;
    }

    static void GM_Read(Object matrix, float[] out, int o) {
        Matrix4f m = (Matrix4f) matrix;
        out[o] = m.m00;
        out[o + 1] = m.m01;
        out[o + 2] = m.m02;
        out[o + 3] = m.m03;
        out[o + 4] = m.m10;
        out[o + 5] = m.m11;
        out[o + 6] = m.m12;
        out[o + 7] = m.m13;
        out[o + 8] = m.m20;
        out[o + 9] = m.m21;
        out[o + 10] = m.m22;
        out[o + 11] = m.m23;
        out[o + 12] = m.m30;
        out[o + 13] = m.m31;
        out[o + 14] = m.m32;
        out[o + 15] = m.m33;
    }

    static boolean GM_Drawn(Object player, int bone, float[] out) {
        GM_Races_Pose pose = player == null || GM_Poses.isEmpty() ? null : GM_Poses.get(player);
        if (pose == null || bone < 0 || bone >= pose.rig.n || out == null || out.length < 3) {
            return false;
        }
        float[] drawn = pose.drawn[pose.front];
        out[0] = drawn[bone * 16 + 3];
        out[1] = drawn[bone * 16 + 7];
        out[2] = drawn[bone * 16 + 11];
        return true;
    }

    static void GM_Bone(Object player, String bone, Object transform) {
        try {
            if (GM_Poses.isEmpty() || player == null || bone == null || transform == null || GM_Races.GM_Is_Off()) {
                return;
            }
            GM_Races_Pose pose = GM_Poses.get(player);
            if (pose == null) {
                return;
            }
            int b = ((AnimationPlayer) player).getSkinningBoneIndex(bone, -1);
            if (b < 0 || b >= pose.rig.n) {
                return;
            }
            float[] column = GM_Column.get();
            GM_Races_Rig.GM_Still(pose.drawn[pose.front], b, column);
            ((org.joml.Matrix4f) transform).set(column);
        } catch (Throwable t) {
            GM_Races.GM_Off("the item placement failed (" + t + ")");
        }
    }
}
