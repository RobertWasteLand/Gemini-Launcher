package GL_Java.GM_Particles;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import zombie.characters.IsoGameCharacter;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoMovingObject;
import zombie.iso.IsoObject;
import zombie.iso.Vector3;
import zombie.scripting.objects.ModelAttachment;

final class GM_Particles_Point {
    static final int GM_Feet = 0;
    static final int GM_Head = 1;
    static final int GM_Left = 2;
    static final int GM_Right = 3;
    static final int GM_Tip = 4;
    static final int GM_Object = 5;
    private static final String[] GM_Names = {"feet", "head", "left hand", "right hand", "tip"};
    private static final String[] GM_Bones = {null, "Bip01_Head", "Bip01_L_Hand", "Bip01_R_Hand", "Bip01_R_Hand"};
    private static final Vector3 GM_Pos = new Vector3();
    private static final Vector3 GM_Dir = new Vector3();
    private static final Vector3 GM_Live = new Vector3();
    private static final float[] GM_Drawn = new float[3];
    private static MethodHandle GM_Races_Drawn;
    private static boolean GM_Races_Looked;

    private GM_Particles_Point() {
    }

    static int GM_Point_Of(Object thing, Object name) {
        if (thing instanceof IsoGameCharacter) {
            if (name == null) {
                return GM_Feet;
            }
            for (int i = 0; i < GM_Names.length; i++) {
                if (GM_Names[i].equals(name)) {
                    return i;
                }
            }
            return -1;
        }
        return name == null && thing instanceof IsoObject && !(thing instanceof IsoMovingObject) ? GM_Object : -1;
    }

    static boolean GM_Find(Object thing, int point, Object item, float dx, float dy, float dz, float[] out) {
        if (point == GM_Object) {
            IsoObject object = (IsoObject) thing;
            IsoGridSquare square = object.getSquare();
            if (square == null || square.getChunk() == null || object.getObjectIndex() < 0) {
                return false;
            }
            out[0] = square.x + 0.5f + dx;
            out[1] = square.y + 0.5f + dy;
            out[2] = square.z + dz;
            out[3] = 0.0f;
            out[4] = 0.0f;
            return true;
        }
        IsoGameCharacter character = (IsoGameCharacter) thing;
        if (character.isDead() || character.getCurrentSquare() == null || point == GM_Tip && character.getPrimaryHandItem() != item) {
            return false;
        }
        out[3] = character.getForwardDirectionX();
        out[4] = character.getForwardDirectionY();
        boolean found = point != GM_Feet && (point == GM_Tip && GM_Muzzle(character, out) || GM_Bone(character, GM_Bones[point], out));
        if (!found) {
            out[0] = character.getX();
            out[1] = character.getY();
            out[2] = character.getZ() + (point == GM_Feet ? 0.0f : point == GM_Head ? 0.5f : 0.3f);
        }
        out[0] += dx;
        out[1] += dy;
        out[2] += dz;
        return true;
    }

    private static boolean GM_Bone(Object thing, String bone, float[] out) {
        IsoGameCharacter character = (IsoGameCharacter) thing;
        if (!character.hasAnimationPlayer()) {
            return false;
        }
        AnimationPlayer player = character.getAnimationPlayer();
        int index = player.isReady() ? player.getSkinningBoneIndex(bone, -1) : -1;
        if (index < 0) {
            return false;
        }
        if (GM_Drawn_At(player, index)) {
            GM_Pos.x = GM_Drawn[0];
            GM_Pos.y = GM_Drawn[1];
            GM_Pos.z = GM_Drawn[2];
            Model.vectorToWorldCoords(character, GM_Pos);
        } else {
            Model.boneToWorldCoords(character, index, GM_Pos);
        }
        out[0] = GM_Pos.x;
        out[1] = GM_Pos.y;
        out[2] = GM_Pos.z;
        return true;
    }

    private static boolean GM_Muzzle(Object thing, float[] out) {
        ModelInstance hand = ((IsoGameCharacter) thing).primaryHandModel;
        if (hand == null || hand.animPlayer == null || !hand.animPlayer.isReady()) {
            return false;
        }
        ModelAttachment muzzle = hand.getAttachmentById("muzzle");
        if (muzzle == null) {
            return false;
        }
        hand.getAttachmentWorldPosition(muzzle, GM_Pos, GM_Dir);
        IsoGameCharacter character = (IsoGameCharacter) thing;
        AnimationPlayer player = character.hasAnimationPlayer() ? character.getAnimationPlayer() : null;
        int prop = player != null && player.isReady() ? player.getSkinningBoneIndex("Bip01_Prop1", -1) : -1;
        if (prop >= 0 && GM_Drawn_At(player, prop)) {
            Model.boneToWorldCoords(character, prop, GM_Live);
            GM_Pos.x -= GM_Live.x;
            GM_Pos.y -= GM_Live.y;
            GM_Pos.z -= GM_Live.z;
            GM_Live.x = GM_Drawn[0];
            GM_Live.y = GM_Drawn[1];
            GM_Live.z = GM_Drawn[2];
            Model.vectorToWorldCoords(character, GM_Live);
            GM_Pos.x += GM_Live.x;
            GM_Pos.y += GM_Live.y;
            GM_Pos.z += GM_Live.z;
        }
        out[0] = GM_Pos.x;
        out[1] = GM_Pos.y;
        out[2] = GM_Pos.z;
        float length = (float) Math.hypot(GM_Dir.x, GM_Dir.y);
        if (length > 1.0e-4f) {
            out[3] = GM_Dir.x / length;
            out[4] = GM_Dir.y / length;
        }
        return true;
    }

    private static boolean GM_Drawn_At(Object player, int bone) {
        if (!GM_Races_Looked) {
            GM_Races_Looked = true;
            try {
                GM_Races_Drawn = MethodHandles.publicLookup().findStatic(Class.forName("GL_Java.GM_Races.GM_Races"), "GM_Drawn_Bone", MethodType.methodType(boolean.class, Object.class, int.class, float[].class));
            } catch (Throwable t) {
                GM_Races_Drawn = null;
            }
        }
        if (GM_Races_Drawn == null) {
            return false;
        }
        try {
            return (boolean) GM_Races_Drawn.invokeExact(player, bone, GM_Drawn);
        } catch (Throwable t) {
            return false;
        }
    }
}
