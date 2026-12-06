package GL_Java.GM_Races;

import java.util.Arrays;

final class GM_Races_Rig {
    static final int GM_Flying = 0;
    static final int GM_Sitting = 1;
    static final int GM_Lying = 2;
    static final int GM_Seated = 3;
    static final float GM_Seat = 0.084f;
    static final float GM_Car_Seat = 0.072f;
    static final float GM_Back = 0.096f;
    static final float GM_Lying_Up = 0.45f;
    static final float GM_Low_Hips = 0.15f;
    static final float GM_Rise_Over = 0.6f;
    private static final String[] GM_Leg_Bones = {"Thigh", "Calf", "Foot"};

    final int n;
    final String[] names;
    final int[] parent;
    final float[] factor;
    final float[] axis;
    final int[] feet;
    final int[] propHand;
    final GM_Races_Race race;
    final int sex;
    final float stance;
    final float arms;
    final int[] limb;
    final boolean[] level;
    final int[] root = new int[4];
    final int[] base = new int[4];
    final int[] top = new int[4];
    final boolean taller;
    final float size;
    final int pelvis;
    final int neck;
    final int backPack;
    final float[] pivot = new float[3];
    final int[] legs;
    private final float[] spin = new float[36];
    private final boolean[] turned = new boolean[4];
    private final float[] target;
    private final float[] turn;
    private final boolean[] turning;
    private final float[] before;
    private final float[] aim = new float[9];
    private final float[] rel = new float[9];

    GM_Races_Rig(String[] names, int[] parent, float[] offsets, GM_Races_Race race, int sex) {
        this.n = names.length;
        this.names = names;
        this.parent = parent;
        this.race = race;
        this.sex = sex;
        this.factor = new float[n];
        this.axis = new float[n * 3];
        this.propHand = new int[n];
        int[] found = new int[4];
        int feetCount = 0;
        float[] bind = new float[n * 16];
        for (int b = 0; b < n; b++) {
            GM_Invert(offsets, b * 16, bind, b * 16);
        }
        for (int b = 0; b < n; b++) {
            propHand[b] = -1;
            String name = names[b];
            if (name == null) {
                factor[b] = 1;
                continue;
            }
            if (name.equals("Bip01_Prop1") || name.equals("Bip01_Prop2")) {
                propHand[b] = GM_Index(name.equals("Bip01_Prop1") ? "Bip01_R_Hand" : "Bip01_L_Hand");
            }
            if ((name.endsWith("_Foot") || name.endsWith("_Toe0")) && feetCount < 4) {
                found[feetCount++] = b;
            }
            factor[b] = race.GM_Factor(name);
            if (factor[b] == 1) {
                continue;
            }
            int child = GM_Index(GM_Races_Race.GM_Child(name));
            if (child < 0) {
                axis[b * 3] = 1;
                continue;
            }
            float cx = bind[child * 16 + 3];
            float cy = bind[child * 16 + 7];
            float cz = bind[child * 16 + 11];
            int o = b * 16;
            float lx = offsets[o] * cx + offsets[o + 1] * cy + offsets[o + 2] * cz + offsets[o + 3];
            float ly = offsets[o + 4] * cx + offsets[o + 5] * cy + offsets[o + 6] * cz + offsets[o + 7];
            float lz = offsets[o + 8] * cx + offsets[o + 9] * cy + offsets[o + 10] * cz + offsets[o + 11];
            float len = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
            if (len < 1e-6f) {
                factor[b] = 1;
                continue;
            }
            axis[b * 3] = lx / len;
            axis[b * 3 + 1] = ly / len;
            axis[b * 3 + 2] = lz / len;
        }
        this.feet = Arrays.copyOf(found, feetCount);
        this.stance = (float) Math.toRadians(race.stance);
        this.arms = (float) Math.toRadians(race.arms);
        String[] roots = {"Bip01_L_Thigh", "Bip01_R_Thigh", "Bip01_L_UpperArm", "Bip01_R_UpperArm"};
        for (int k = 0; k < 4; k++) {
            root[k] = GM_Index(roots[k]);
            base[k] = GM_Index(k < 2 ? "Bip01_Pelvis" : "Bip01_Spine1");
            top[k] = GM_Index(k < 2 ? "Bip01_Spine" : "Bip01_Neck");
        }
        this.limb = new int[n];
        this.level = new boolean[n];
        for (int b = 0; b < n; b++) {
            for (int up = b; up >= 0 && up < n && limb[b] == 0; up = parent[up] == up ? -1 : parent[up]) {
                for (int k = 0; k < 4; k++) {
                    if (up == root[k]) {
                        limb[b] = k + 1;
                    }
                }
            }
            level[b] = names[b] != null && (names[b].endsWith("_Foot") || names[b].endsWith("_Toe0"));
        }
        float[] standing = new float[n * 3];
        GM_Joints(bind, standing);
        this.taller = GM_Rise(bind, standing) < 0;
        this.size = race.size;
        this.pelvis = GM_Index("Bip01_Pelvis");
        this.neck = GM_Index("Bip01_Neck");
        this.backPack = GM_Index("Bip01_BackPack");
        this.turn = new float[n * 9];
        this.turning = new boolean[n];
        this.before = new float[n * 3];
        this.target = new float[GM_Leg_Bones.length * 2 * 9];
        this.legs = size != 1 && race.floats ? GM_Legs(bind, offsets) : new int[0];
    }

    private int[] GM_Legs(float[] bind, float[] offsets) {
        int[] found = new int[GM_Leg_Bones.length * 2];
        for (int side = 0; side < 2; side++) {
            for (int c = 0; c < GM_Leg_Bones.length; c++) {
                found[side * GM_Leg_Bones.length + c] = GM_Index("Bip01_" + (side == 0 ? "L_" : "R_") + GM_Leg_Bones[c]);
            }
        }
        int toe = GM_Index("Bip01_L_Toe0");
        for (int b : found) {
            if (b < 0) {
                return new int[0];
            }
        }
        if (pelvis < 0 || toe < 0) {
            return new int[0];
        }
        int lt = found[0];
        int lc = found[1];
        int lf = found[2];
        int rt = found[GM_Leg_Bones.length];
        float lx = bind[rt * 16 + 3] - bind[lt * 16 + 3];
        float ly = bind[rt * 16 + 7] - bind[lt * 16 + 7];
        float lz = bind[rt * 16 + 11] - bind[lt * 16 + 11];
        float ll = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
        float fx = bind[toe * 16 + 3] - bind[lf * 16 + 3];
        float fz = bind[toe * 16 + 11] - bind[lf * 16 + 11];
        float vx = bind[lc * 16 + 3] - bind[lt * 16 + 3];
        float vy = bind[lc * 16 + 7] - bind[lt * 16 + 7];
        float vz = bind[lc * 16 + 11] - bind[lt * 16 + 11];
        if (ll < 1e-6f) {
            return new int[0];
        }
        lx /= ll;
        ly /= ll;
        lz /= ll;
        float forward = (ly * vz - lz * vy) * fx + (lx * vy - ly * vx) * fz;
        if (forward < 0) {
            lx = -lx;
            ly = -ly;
            lz = -lz;
        }
        float[] angles = {race.hip, race.hip - race.knee, race.hip - race.knee - race.toe};
        float[] swing = new float[9];
        float[] swung = new float[9];
        int po = pelvis * 16;
        for (int k = 0; k < found.length; k++) {
            int o = found[k] * 16;
            GM_Axis(lx, ly, lz, angles[k % GM_Leg_Bones.length], swing, 0);
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 3; c++) {
                    swung[r * 3 + c] = swing[r * 3] * bind[o + c] + swing[r * 3 + 1] * bind[o + 4 + c] + swing[r * 3 + 2] * bind[o + 8 + c];
                }
            }
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 3; c++) {
                    target[k * 9 + r * 3 + c] = offsets[po + r * 4] * swung[c] + offsets[po + r * 4 + 1] * swung[3 + c] + offsets[po + r * 4 + 2] * swung[6 + c];
                }
            }
        }
        return found;
    }

    static void GM_Axis(float x, float y, float z, double angle, float[] out, int o) {
        float sin = (float) Math.sin(angle);
        float cos = (float) Math.cos(angle);
        float t = 1 - cos;
        out[o] = cos + t * x * x;
        out[o + 1] = t * x * y - sin * z;
        out[o + 2] = t * x * z + sin * y;
        out[o + 3] = t * x * y + sin * z;
        out[o + 4] = cos + t * y * y;
        out[o + 5] = t * y * z - sin * x;
        out[o + 6] = t * x * z - sin * y;
        out[o + 7] = t * y * z + sin * x;
        out[o + 8] = cos + t * z * z;
    }

    static void GM_Part(float[] r, float u, float[] out, int o) {
        if (u >= 1) {
            System.arraycopy(r, 0, out, o, 9);
            return;
        }
        double w;
        double x;
        double y;
        double z;
        float trace = r[0] + r[4] + r[8];
        if (trace > 0) {
            double s = Math.sqrt(trace + 1) * 2;
            w = 0.25 * s;
            x = (r[7] - r[5]) / s;
            y = (r[2] - r[6]) / s;
            z = (r[3] - r[1]) / s;
        } else if (r[0] > r[4] && r[0] > r[8]) {
            double s = Math.sqrt(1 + r[0] - r[4] - r[8]) * 2;
            w = (r[7] - r[5]) / s;
            x = 0.25 * s;
            y = (r[1] + r[3]) / s;
            z = (r[2] + r[6]) / s;
        } else if (r[4] > r[8]) {
            double s = Math.sqrt(1 + r[4] - r[0] - r[8]) * 2;
            w = (r[2] - r[6]) / s;
            x = (r[1] + r[3]) / s;
            y = 0.25 * s;
            z = (r[5] + r[7]) / s;
        } else {
            double s = Math.sqrt(1 + r[8] - r[0] - r[4]) * 2;
            w = (r[3] - r[1]) / s;
            x = (r[2] + r[6]) / s;
            y = (r[5] + r[7]) / s;
            z = 0.25 * s;
        }
        if (w < 0) {
            w = -w;
            x = -x;
            y = -y;
            z = -z;
        }
        double len = Math.sqrt(x * x + y * y + z * z);
        if (len < 1e-9) {
            GM_Axis(1, 0, 0, 0, out, o);
            return;
        }
        GM_Axis((float) (x / len), (float) (y / len), (float) (z / len), 2 * Math.atan2(len, w) * u, out, o);
    }

    int GM_Rest_Pose(float[] model) {
        if (pelvis < 0 || neck < 0) {
            return GM_Flying;
        }
        float tx = model[neck * 16 + 3] - model[pelvis * 16 + 3];
        float ty = model[neck * 16 + 7] - model[pelvis * 16 + 7];
        float tz = model[neck * 16 + 11] - model[pelvis * 16 + 11];
        float len = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (len > 1e-6f && ty < GM_Lying_Up * len) {
            return GM_Lying;
        }
        return model[pelvis * 16 + 7] < GM_Low_Hips ? GM_Sitting : GM_Flying;
    }

    static void GM_Hinge(float angle, float[] offset, int o, float[] out) {
        float tx = offset[o + 3];
        float ty = offset[o + 7];
        float tz = offset[o + 11];
        float hx = -(offset[o] * tx + offset[o + 4] * ty + offset[o + 8] * tz);
        float hz = -(offset[o + 2] * tx + offset[o + 6] * ty + offset[o + 10] * tz);
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);
        Arrays.fill(out, 0);
        out[0] = cos;
        out[2] = sin;
        out[3] = hx - cos * hx - sin * hz;
        out[5] = 1;
        out[8] = -sin;
        out[10] = cos;
        out[11] = hz + sin * hx - cos * hz;
        out[15] = 1;
    }

    private float GM_Rise(float[] model, float[] q) {
        float before = Float.MAX_VALUE;
        float after = Float.MAX_VALUE;
        for (int f : feet) {
            before = Math.min(before, model[f * 16 + 7]);
            after = Math.min(after, q[f * 3 + 1]);
        }
        return feet.length == 0 ? 0 : after - before;
    }

    private boolean GM_Spin(float[] model) {
        boolean any = false;
        for (int k = 0; k < 4; k++) {
            float angle = k < 2 ? stance : arms;
            turned[k] = angle != 0 && root[k] >= 0 && base[k] >= 0 && top[k] >= 0 && GM_Turn(model, k, angle);
            any |= turned[k];
        }
        return any;
    }

    private boolean GM_Turn(float[] model, int k, float angle) {
        int bo = base[k] * 16;
        float ux = model[top[k] * 16 + 3] - model[bo + 3];
        float uy = model[top[k] * 16 + 7] - model[bo + 7];
        float uz = model[top[k] * 16 + 11] - model[bo + 11];
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        if (ul < 1e-6f) {
            return false;
        }
        ux /= ul;
        uy /= ul;
        uz /= ul;
        int ro = root[k] * 16;
        float lx = model[ro + 3] - model[bo + 3];
        float ly = model[ro + 7] - model[bo + 7];
        float lz = model[ro + 11] - model[bo + 11];
        float along = lx * ux + ly * uy + lz * uz;
        lx -= along * ux;
        ly -= along * uy;
        lz -= along * uz;
        float ax = ly * uz - lz * uy;
        float ay = lz * ux - lx * uz;
        float az = lx * uy - ly * ux;
        float al = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        if (al < 1e-6f) {
            return false;
        }
        GM_Axis(ax / al, ay / al, az / al, angle, spin, k * 9);
        return true;
    }

    int GM_Index(String name) {
        if (name == null) {
            return -1;
        }
        for (int i = 0; i < n; i++) {
            if (name.equals(names[i])) {
                return i;
            }
        }
        return -1;
    }

    private boolean GM_Turns(int b) {
        return b >= 0 && limb[b] != 0 && turned[limb[b] - 1] && !level[b];
    }

    float GM_Pose(float[] model, float[] q, float[] drawn) {
        return GM_Pose(model, q, drawn, 1, race.height, GM_Flying);
    }

    float GM_Pose(float[] model, float[] q, float[] drawn, float u, float hover, int rest) {
        boolean spread = GM_Joints(model, q);
        if (size == 1) {
            float rise = GM_Rise(model, q);
            float drop = taller ? Math.min(0, rise) : Math.max(0, rise);
            GM_Place(model, q, drawn, drop, spread, false);
            return drop;
        }
        boolean dangled = u > 0 && legs.length > 0;
        if (dangled) {
            GM_Dangle(model, q, u);
        }
        int h = pelvis >= 0 ? pelvis : 0;
        float hy = q[h * 3 + 1];
        float fly = hover + Math.max(0, hy - GM_Rise_Over);
        float sit = rest == GM_Seated ? hy - GM_Car_Seat : Math.max(0, hy - (rest == GM_Lying ? GM_Back : GM_Seat));
        pivot[0] = q[h * 3];
        pivot[1] = u * fly + (1 - u) * sit;
        pivot[2] = q[h * 3 + 2];
        GM_Place(model, q, drawn, 0, spread, dangled);
        return 0;
    }

    private void GM_Dangle(float[] model, float[] q, float u) {
        System.arraycopy(q, 0, before, 0, n * 3);
        Arrays.fill(turning, false);
        int po = pelvis * 16;
        for (int k = 0; k < legs.length; k++) {
            int o = legs[k] * 16;
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 3; c++) {
                    aim[r * 3 + c] = model[po + r * 4] * target[k * 9 + c] + model[po + r * 4 + 1] * target[k * 9 + 3 + c] + model[po + r * 4 + 2] * target[k * 9 + 6 + c];
                }
            }
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 3; c++) {
                    rel[r * 3 + c] = aim[r * 3] * model[o + c * 4] + aim[r * 3 + 1] * model[o + c * 4 + 1] + aim[r * 3 + 2] * model[o + c * 4 + 2];
                }
            }
            GM_Part(rel, u, turn, legs[k] * 9);
            turning[legs[k]] = true;
        }
        for (int b = 0; b < n; b++) {
            int p = parent[b];
            if (p < 0 || p >= b || !turning[p]) {
                continue;
            }
            if (!turning[b]) {
                System.arraycopy(turn, p * 9, turn, b * 9, 9);
                turning[b] = true;
            }
            float dx = before[b * 3] - before[p * 3];
            float dy = before[b * 3 + 1] - before[p * 3 + 1];
            float dz = before[b * 3 + 2] - before[p * 3 + 2];
            int t = p * 9;
            q[b * 3] = q[p * 3] + turn[t] * dx + turn[t + 1] * dy + turn[t + 2] * dz;
            q[b * 3 + 1] = q[p * 3 + 1] + turn[t + 3] * dx + turn[t + 4] * dy + turn[t + 5] * dz;
            q[b * 3 + 2] = q[p * 3 + 2] + turn[t + 6] * dx + turn[t + 7] * dy + turn[t + 8] * dz;
        }
    }

    private boolean GM_Joints(float[] model, float[] q) {
        boolean spread = GM_Spin(model);
        for (int b = 0; b < n; b++) {
            int o = b * 16;
            float px = model[o + 3];
            float py = model[o + 7];
            float pz = model[o + 11];
            int hand = propHand[b];
            int p = parent[b];
            if (hand >= 0 && hand < b) {
                float hx = px - model[hand * 16 + 3];
                float hy = py - model[hand * 16 + 7];
                float hz = pz - model[hand * 16 + 11];
                if (spread && GM_Turns(hand)) {
                    int k = (limb[hand] - 1) * 9;
                    float sx = spin[k] * hx + spin[k + 1] * hy + spin[k + 2] * hz;
                    float sy = spin[k + 3] * hx + spin[k + 4] * hy + spin[k + 5] * hz;
                    float sz = spin[k + 6] * hx + spin[k + 7] * hy + spin[k + 8] * hz;
                    hx = sx;
                    hy = sy;
                    hz = sz;
                }
                q[b * 3] = q[hand * 3] + hx;
                q[b * 3 + 1] = q[hand * 3 + 1] + hy;
                q[b * 3 + 2] = q[hand * 3 + 2] + hz;
            } else if (p < 0 || p >= b) {
                q[b * 3] = px;
                q[b * 3 + 1] = py;
                q[b * 3 + 2] = pz;
            } else {
                int po = p * 16;
                float dx = px - model[po + 3];
                float dy = py - model[po + 7];
                float dz = pz - model[po + 11];
                float s = factor[p];
                if (s != 1) {
                    float ax = axis[p * 3];
                    float ay = axis[p * 3 + 1];
                    float az = axis[p * 3 + 2];
                    float wx = model[po] * ax + model[po + 1] * ay + model[po + 2] * az;
                    float wy = model[po + 4] * ax + model[po + 5] * ay + model[po + 6] * az;
                    float wz = model[po + 8] * ax + model[po + 9] * ay + model[po + 10] * az;
                    float len = (float) Math.sqrt(wx * wx + wy * wy + wz * wz);
                    if (len > 1e-6f) {
                        wx /= len;
                        wy /= len;
                        wz /= len;
                        float along = (s - 1) * (dx * wx + dy * wy + dz * wz);
                        dx += along * wx;
                        dy += along * wy;
                        dz += along * wz;
                    }
                }
                if (spread && GM_Turns(p)) {
                    int k = (limb[p] - 1) * 9;
                    float sx = spin[k] * dx + spin[k + 1] * dy + spin[k + 2] * dz;
                    float sy = spin[k + 3] * dx + spin[k + 4] * dy + spin[k + 5] * dz;
                    float sz = spin[k + 6] * dx + spin[k + 7] * dy + spin[k + 8] * dz;
                    dx = sx;
                    dy = sy;
                    dz = sz;
                }
                q[b * 3] = q[p * 3] + dx;
                q[b * 3 + 1] = q[p * 3 + 1] + dy;
                q[b * 3 + 2] = q[p * 3 + 2] + dz;
            }
        }
        return spread;
    }

    private void GM_Place(float[] model, float[] q, float[] drawn, float drop, boolean spread, boolean dangled) {
        for (int b = 0; b < n; b++) {
            int o = b * 16;
            System.arraycopy(model, o, drawn, o, 16);
            float s = factor[b];
            if (s != 1) {
                float ax = axis[b * 3];
                float ay = axis[b * 3 + 1];
                float az = axis[b * 3 + 2];
                for (int r = 0; r < 3; r++) {
                    float ra = (model[o + r * 4] * ax + model[o + r * 4 + 1] * ay + model[o + r * 4 + 2] * az) * (s - 1);
                    drawn[o + r * 4] += ra * ax;
                    drawn[o + r * 4 + 1] += ra * ay;
                    drawn[o + r * 4 + 2] += ra * az;
                }
            }
            if (spread && GM_Turns(b)) {
                int k = (limb[b] - 1) * 9;
                for (int c = 0; c < 3; c++) {
                    float m0 = drawn[o + c];
                    float m1 = drawn[o + 4 + c];
                    float m2 = drawn[o + 8 + c];
                    drawn[o + c] = spin[k] * m0 + spin[k + 1] * m1 + spin[k + 2] * m2;
                    drawn[o + 4 + c] = spin[k + 3] * m0 + spin[k + 4] * m1 + spin[k + 5] * m2;
                    drawn[o + 8 + c] = spin[k + 6] * m0 + spin[k + 7] * m1 + spin[k + 8] * m2;
                }
            }
            if (dangled && turning[b]) {
                int t = b * 9;
                for (int c = 0; c < 3; c++) {
                    float m0 = drawn[o + c];
                    float m1 = drawn[o + 4 + c];
                    float m2 = drawn[o + 8 + c];
                    drawn[o + c] = turn[t] * m0 + turn[t + 1] * m1 + turn[t + 2] * m2;
                    drawn[o + 4 + c] = turn[t + 3] * m0 + turn[t + 4] * m1 + turn[t + 5] * m2;
                    drawn[o + 8 + c] = turn[t + 6] * m0 + turn[t + 7] * m1 + turn[t + 8] * m2;
                }
            }
            if (size != 1) {
                for (int r = 0; r < 3; r++) {
                    drawn[o + r * 4] *= size;
                    drawn[o + r * 4 + 1] *= size;
                    drawn[o + r * 4 + 2] *= size;
                }
                drawn[o + 3] = pivot[0] + size * (q[b * 3] - pivot[0]);
                drawn[o + 7] = pivot[1] + size * (q[b * 3 + 1] - pivot[1]);
                drawn[o + 11] = pivot[2] + size * (q[b * 3 + 2] - pivot[2]);
            } else {
                drawn[o + 3] = q[b * 3];
                drawn[o + 7] = q[b * 3 + 1] - drop;
                drawn[o + 11] = q[b * 3 + 2];
            }
        }
    }

    static void GM_Still(float[] drawn, int b, float[] column) {
        int o = b * 16;
        for (int r = 0; r < 4; r++) {
            column[r] = drawn[o + r * 4];
            column[4 + r] = drawn[o + r * 4 + 1];
            column[8 + r] = drawn[o + r * 4 + 2];
            column[12 + r] = drawn[o + r * 4 + 3];
        }
    }

    static void GM_Multiply(float[] a, int ao, float[] b, int bo, float[] out, int oo) {
        for (int r = 0; r < 4; r++) {
            float a0 = a[ao + r * 4];
            float a1 = a[ao + r * 4 + 1];
            float a2 = a[ao + r * 4 + 2];
            float a3 = a[ao + r * 4 + 3];
            for (int c = 0; c < 4; c++) {
                out[oo + r * 4 + c] = a0 * b[bo + c] + a1 * b[bo + 4 + c] + a2 * b[bo + 8 + c] + a3 * b[bo + 12 + c];
            }
        }
    }

    static void GM_Invert(float[] m, int mo, float[] out, int oo) {
        double[] a = new double[16];
        for (int i = 0; i < 16; i++) {
            a[i] = m[mo + i];
        }
        double[] inv = new double[16];
        inv[0] = a[5] * a[10] * a[15] - a[5] * a[11] * a[14] - a[9] * a[6] * a[15] + a[9] * a[7] * a[14] + a[13] * a[6] * a[11] - a[13] * a[7] * a[10];
        inv[4] = -a[4] * a[10] * a[15] + a[4] * a[11] * a[14] + a[8] * a[6] * a[15] - a[8] * a[7] * a[14] - a[12] * a[6] * a[11] + a[12] * a[7] * a[10];
        inv[8] = a[4] * a[9] * a[15] - a[4] * a[11] * a[13] - a[8] * a[5] * a[15] + a[8] * a[7] * a[13] + a[12] * a[5] * a[11] - a[12] * a[7] * a[9];
        inv[12] = -a[4] * a[9] * a[14] + a[4] * a[10] * a[13] + a[8] * a[5] * a[14] - a[8] * a[6] * a[13] - a[12] * a[5] * a[10] + a[12] * a[6] * a[9];
        inv[1] = -a[1] * a[10] * a[15] + a[1] * a[11] * a[14] + a[9] * a[2] * a[15] - a[9] * a[3] * a[14] - a[13] * a[2] * a[11] + a[13] * a[3] * a[10];
        inv[5] = a[0] * a[10] * a[15] - a[0] * a[11] * a[14] - a[8] * a[2] * a[15] + a[8] * a[3] * a[14] + a[12] * a[2] * a[11] - a[12] * a[3] * a[10];
        inv[9] = -a[0] * a[9] * a[15] + a[0] * a[11] * a[13] + a[8] * a[1] * a[15] - a[8] * a[3] * a[13] - a[12] * a[1] * a[11] + a[12] * a[3] * a[9];
        inv[13] = a[0] * a[9] * a[14] - a[0] * a[10] * a[13] - a[8] * a[1] * a[14] + a[8] * a[2] * a[13] + a[12] * a[1] * a[10] - a[12] * a[2] * a[9];
        inv[2] = a[1] * a[6] * a[15] - a[1] * a[7] * a[14] - a[5] * a[2] * a[15] + a[5] * a[3] * a[14] + a[13] * a[2] * a[7] - a[13] * a[3] * a[6];
        inv[6] = -a[0] * a[6] * a[15] + a[0] * a[7] * a[14] + a[4] * a[2] * a[15] - a[4] * a[3] * a[14] - a[12] * a[2] * a[7] + a[12] * a[3] * a[6];
        inv[10] = a[0] * a[5] * a[15] - a[0] * a[7] * a[13] - a[4] * a[1] * a[15] + a[4] * a[3] * a[13] + a[12] * a[1] * a[7] - a[12] * a[3] * a[5];
        inv[14] = -a[0] * a[5] * a[14] + a[0] * a[6] * a[13] + a[4] * a[1] * a[14] - a[4] * a[2] * a[13] - a[12] * a[1] * a[6] + a[12] * a[2] * a[5];
        inv[3] = -a[1] * a[6] * a[11] + a[1] * a[7] * a[10] + a[5] * a[2] * a[11] - a[5] * a[3] * a[10] - a[9] * a[2] * a[7] + a[9] * a[3] * a[6];
        inv[7] = a[0] * a[6] * a[11] - a[0] * a[7] * a[10] - a[4] * a[2] * a[11] + a[4] * a[3] * a[10] + a[8] * a[2] * a[7] - a[8] * a[3] * a[6];
        inv[11] = -a[0] * a[5] * a[11] + a[0] * a[7] * a[9] + a[4] * a[1] * a[11] - a[4] * a[3] * a[9] - a[8] * a[1] * a[7] + a[8] * a[3] * a[5];
        inv[15] = a[0] * a[5] * a[10] - a[0] * a[6] * a[9] - a[4] * a[1] * a[10] + a[4] * a[2] * a[9] + a[8] * a[1] * a[6] - a[8] * a[2] * a[5];
        double det = a[0] * inv[0] + a[1] * inv[4] + a[2] * inv[8] + a[3] * inv[12];
        double scale = Math.abs(det) < 1e-12 ? 0 : 1.0 / det;
        for (int i = 0; i < 16; i++) {
            out[oo + i] = (float) (inv[i] * scale);
        }
    }
}
