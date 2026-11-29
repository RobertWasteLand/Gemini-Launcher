package zombie.core.skinnedmodel.model;

public final class Model {
    public final ModelMesh mesh = null;
    public Object tag;
    public String name;
    public boolean isStatic;

    public boolean isReady() {
        return false;
    }

    public static void boneToWorldCoords(zombie.characters.IsoGameCharacter character, int boneIndex, zombie.iso.Vector3 vec) {
    }

    public static void vectorToWorldCoords(zombie.characters.IsoGameCharacter character, zombie.iso.Vector3 vec) {
    }
}
