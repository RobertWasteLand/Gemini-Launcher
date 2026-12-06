package zombie.core.skinnedmodel.model;

public class ModelInstance {
    public Model model;
    public zombie.core.skinnedmodel.animation.AnimationPlayer animPlayer;
    public zombie.characters.IsoGameCharacter character;
    public ModelInstance parent;
    public String parentBoneName;
    public String attachmentNameSelf;
    public String attachmentNameParent;
    public float scale = 1.0f;

    public Object getOwner() {
        return null;
    }

    public zombie.core.skinnedmodel.visual.ItemVisual getItemVisual() {
        return null;
    }

    public zombie.scripting.objects.ModelAttachment getAttachmentById(String id) {
        return null;
    }

    public void getAttachmentWorldPosition(zombie.scripting.objects.ModelAttachment attachment, zombie.iso.Vector3 worldPosition, zombie.iso.Vector3 worldDirectionUnnormalized) {
    }
}
