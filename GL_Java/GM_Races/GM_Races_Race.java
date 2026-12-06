package GL_Java.GM_Races;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import se.krka.kahlua.vm.KahluaTable;
import se.krka.kahlua.vm.KahluaTableIterator;
import zombie.core.skinnedmodel.ModelManager;
import zombie.scripting.ScriptManager;
import zombie.scripting.objects.AnimationsMesh;

final class GM_Races_Race {
    private static final Set<String> GM_Keys = Set.of("skin", "male", "female", "shape", "stance", "arms", "fit", "size", "float", "wings");
    private static final Set<String> GM_Sex_Keys = Set.of("body");
    private static final Set<String> GM_Float_Keys = Set.of("height", "bob", "period", "hip", "knee", "toe");
    private static final Set<String> GM_Wing_Keys = Set.of("left", "right", "flap", "rate");
    static final String[] GM_Sexes = {"male", "female"};
    static final Map<String, String> GM_Children = Map.ofEntries(
        Map.entry("Pelvis", "Spine"),
        Map.entry("Spine", "Spine1"),
        Map.entry("Spine1", "Neck"),
        Map.entry("Neck", "Head"),
        Map.entry("Clavicle", "UpperArm"),
        Map.entry("UpperArm", "Forearm"),
        Map.entry("Forearm", "Hand"),
        Map.entry("Thigh", "Calf"),
        Map.entry("Calf", "Foot"),
        Map.entry("DressFront", "DressFront02"),
        Map.entry("DressFront02", "DressFrontNub"),
        Map.entry("DressBack", "DressBack02"),
        Map.entry("DressBack02", "DressBackNub"));
    static final float GM_Lowest = 0.5f;
    static final float GM_Highest = 1.5f;
    static final float GM_Stance_Widest = 15f;
    static final float GM_Arms_Widest = 20f;
    static final float GM_Smallest = 0.05f;
    static final float GM_Bob_Most = 0.05f;
    static final float GM_Period_Least = 0.5f;
    static final float GM_Period_Most = 10f;
    static final float GM_Bend_Most = 90f;
    static final float GM_Flap_Most = 60f;
    static final float GM_Rate_Most = 10f;

    final String name;
    String skin;
    final Map<String, Float> shape = new HashMap<>();
    float stance;
    float arms;
    boolean fit = true;
    float size = 1;
    boolean floats;
    float height;
    float bob;
    float period = 1;
    float hip;
    float knee;
    float toe;
    String wingLeft;
    String wingRight;
    float flap;
    float rate;
    final String[] body = new String[2];
    final String[] bodyKey = new String[2];
    final Object[] model = new Object[2];
    private boolean bodiesTried;

    private GM_Races_Race(String name) {
        this.name = name;
    }

    static GM_Races_Race GM_Read(String name, Object table) {
        if (!(table instanceof KahluaTable t)) {
            GM_Races.GM_Note(name, "the definition should be a table");
            return null;
        }
        GM_Races_Race r = new GM_Races_Race(name);
        GM_Unknown(name, t, GM_Keys);
        if (!(t.rawget("skin") instanceof String skin) || !skin.startsWith(GM_Races.GM_Skin_Root) || skin.length() <= GM_Races.GM_Skin_Root.length()) {
            GM_Races.GM_Note(name, "skin should be text starting with \"" + GM_Races.GM_Skin_Root + "\"");
            return null;
        }
        r.skin = skin;
        Object shape = t.rawget("shape");
        if (shape != null) {
            if (!(shape instanceof KahluaTable s)) {
                GM_Races.GM_Note(name, "shape should be a table");
                return null;
            }
            KahluaTableIterator it = s.iterator();
            while (it.advance()) {
                Object key = it.getKey();
                if (!(key instanceof String bone) || !GM_Children.containsKey(bone)) {
                    GM_Races.GM_Note(name, "shape has an unknown bone \"" + key + "\"");
                    return null;
                }
                if (!(s.rawget(bone) instanceof Double value) || !(value >= GM_Lowest && value <= GM_Highest)) {
                    GM_Races.GM_Note(name, "shape." + bone + " should be a number from " + GM_Lowest + " to " + GM_Highest);
                    return null;
                }
                r.shape.put(bone, value.floatValue());
            }
        }
        Float stance = GM_Number(name, "stance", t.rawget("stance"), 0, GM_Stance_Widest, 0);
        Float arms = GM_Number(name, "arms", t.rawget("arms"), 0, GM_Arms_Widest, 0);
        if (stance == null || arms == null) {
            return null;
        }
        r.stance = stance;
        r.arms = arms;
        Object fit = t.rawget("fit");
        if (fit != null) {
            if (!(fit instanceof Boolean fits)) {
                GM_Races.GM_Note(name, "fit should be true or false");
                return null;
            }
            r.fit = fits;
        }
        Float size = GM_Number(name, "size", t.rawget("size"), GM_Smallest, 1, 1);
        if (size == null) {
            return null;
        }
        r.size = size;
        Object hover = t.rawget("float");
        if (hover != null) {
            if (!(hover instanceof KahluaTable f)) {
                GM_Races.GM_Note(name, "float should be a table");
                return null;
            }
            GM_Unknown(name + ".float", f, GM_Float_Keys);
            Float height = GM_Number(name, "float.height", f.rawget("height"), 0, 1, 0);
            Float bob = GM_Number(name, "float.bob", f.rawget("bob"), 0, GM_Bob_Most, 0);
            Float period = GM_Number(name, "float.period", f.rawget("period"), GM_Period_Least, GM_Period_Most, 1);
            Float hip = GM_Number(name, "float.hip", f.rawget("hip"), 0, GM_Bend_Most, 0);
            Float knee = GM_Number(name, "float.knee", f.rawget("knee"), 0, GM_Bend_Most, 0);
            Float toe = GM_Number(name, "float.toe", f.rawget("toe"), 0, GM_Bend_Most, 0);
            if (height == null || bob == null || period == null || hip == null || knee == null || toe == null) {
                return null;
            }
            r.floats = true;
            r.height = height;
            r.bob = bob;
            r.period = period;
            r.hip = (float) Math.toRadians(hip);
            r.knee = (float) Math.toRadians(knee);
            r.toe = (float) Math.toRadians(toe);
        }
        Object wings = t.rawget("wings");
        if (wings != null) {
            if (!(wings instanceof KahluaTable w)) {
                GM_Races.GM_Note(name, "wings should be a table");
                return null;
            }
            GM_Unknown(name + ".wings", w, GM_Wing_Keys);
            if (!(w.rawget("left") instanceof String left) || !GM_Item_Type(left) || !(w.rawget("right") instanceof String right) || !GM_Item_Type(right) || left.equals(right)) {
                GM_Races.GM_Note(name, "wings.left and wings.right should be two different item types such as \"Module.Item\"");
                return null;
            }
            Float flap = GM_Number(name, "wings.flap", w.rawget("flap"), 0, GM_Flap_Most, 0);
            Float rate = GM_Number(name, "wings.rate", w.rawget("rate"), 0, GM_Rate_Most, 0);
            if (flap == null || rate == null) {
                return null;
            }
            r.wingLeft = left;
            r.wingRight = right;
            r.flap = (float) Math.toRadians(flap);
            r.rate = rate;
        }
        for (int sex = 0; sex < 2; sex++) {
            Object part = t.rawget(GM_Sexes[sex]);
            if (part == null) {
                continue;
            }
            if (!(part instanceof KahluaTable p)) {
                GM_Races.GM_Note(name, GM_Sexes[sex] + " should be a table");
                return null;
            }
            GM_Unknown(name + "." + GM_Sexes[sex], p, GM_Sex_Keys);
            if (!(p.rawget("body") instanceof String body) || body.isEmpty()) {
                GM_Races.GM_Note(name, GM_Sexes[sex] + ".body should be a mesh path");
                return null;
            }
            r.body[sex] = body;
            r.bodyKey[sex] = skin + "|" + sex + "|" + body + "|" + r.fit;
        }
        r.GM_Bodies();
        return r;
    }

    private static Float GM_Number(String name, String key, Object value, float low, float high, float fallback) {
        if (value == null) {
            return fallback;
        }
        float number = value instanceof Double d ? d.floatValue() : Float.NaN;
        if (!(number >= low && number <= high)) {
            GM_Races.GM_Note(name, key + " should be a number from " + low + " to " + high);
            return null;
        }
        return number;
    }

    private static boolean GM_Item_Type(String type) {
        int dot = type.indexOf('.');
        return dot > 0 && dot < type.length() - 1;
    }

    private static void GM_Unknown(String name, Object table, Set<String> keys) {
        KahluaTableIterator it = ((KahluaTable) table).iterator();
        while (it.advance()) {
            if (!(it.getKey() instanceof String key) || !keys.contains(key)) {
                GM_Races.GM_Note(name, "unknown setting \"" + it.getKey() + "\"");
            }
        }
    }

    void GM_Bodies() {
        if (bodiesTried || ModelManager.instance == null || !ModelManager.instance.isCreated()) {
            return;
        }
        bodiesTried = true;
        for (int sex = 0; sex < 2; sex++) {
            if (body[sex] == null) {
                continue;
            }
            AnimationsMesh human = ScriptManager.instance.getAnimationsMesh("Human");
            if (human == null || human.modelMesh == null) {
                GM_Races.GM_Note(name, "the game's human skeleton is missing");
                return;
            }
            model[sex] = ModelManager.instance.loadModel(body[sex], null, human.modelMesh, "basicEffect");
            if (model[sex] == null) {
                GM_Races.GM_Note(name, "the body " + body[sex] + " did not load");
            }
        }
    }

    float GM_Factor(String bone) {
        Float f = shape.get(GM_Short(bone));
        return f == null ? 1.0f : f;
    }

    static String GM_Short(String bone) {
        if (bone == null || !bone.startsWith("Bip01_")) {
            return "";
        }
        String rest = bone.substring(6);
        return rest.startsWith("L_") || rest.startsWith("R_") ? rest.substring(2) : rest;
    }

    static String GM_Child(String bone) {
        String child = GM_Children.get(GM_Short(bone));
        if (child == null) {
            return null;
        }
        String rest = bone.substring(6);
        return "Bip01_" + (rest.startsWith("L_") || rest.startsWith("R_") ? rest.substring(0, 2) : "") + child;
    }
}
