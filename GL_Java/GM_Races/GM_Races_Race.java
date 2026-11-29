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
    private static final Set<String> GM_Keys = Set.of("skin", "male", "female", "shape", "stance", "arms");
    private static final Set<String> GM_Sex_Keys = Set.of("body");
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

    final String name;
    String skin;
    final Map<String, Float> shape = new HashMap<>();
    float stance;
    float arms;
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
                if (!(s.rawget(bone) instanceof Double value) || value < GM_Lowest || value > GM_Highest) {
                    GM_Races.GM_Note(name, "shape." + bone + " should be a number from " + GM_Lowest + " to " + GM_Highest);
                    return null;
                }
                r.shape.put(bone, value.floatValue());
            }
        }
        Object stance = t.rawget("stance");
        if (stance != null) {
            if (!(stance instanceof Double degrees) || degrees < 0 || degrees > GM_Stance_Widest) {
                GM_Races.GM_Note(name, "stance should be a number of degrees from 0 to " + GM_Stance_Widest);
                return null;
            }
            r.stance = degrees.floatValue();
        }
        Object arms = t.rawget("arms");
        if (arms != null) {
            if (!(arms instanceof Double degrees) || degrees < 0 || degrees > GM_Arms_Widest) {
                GM_Races.GM_Note(name, "arms should be a number of degrees from 0 to " + GM_Arms_Widest);
                return null;
            }
            r.arms = degrees.floatValue();
        }
        String[] sexes = {"male", "female"};
        for (int sex = 0; sex < 2; sex++) {
            Object part = t.rawget(sexes[sex]);
            if (part == null) {
                continue;
            }
            if (!(part instanceof KahluaTable p)) {
                GM_Races.GM_Note(name, sexes[sex] + " should be a table");
                return null;
            }
            GM_Unknown(name + "." + sexes[sex], p, GM_Sex_Keys);
            if (!(p.rawget("body") instanceof String body) || body.isEmpty()) {
                GM_Races.GM_Note(name, sexes[sex] + ".body should be a mesh path");
                return null;
            }
            r.body[sex] = body;
            r.bodyKey[sex] = skin + "|" + sex + "|" + body;
        }
        r.GM_Bodies();
        return r;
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
