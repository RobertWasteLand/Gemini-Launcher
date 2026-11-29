package zombie.core.skinnedmodel.model;

public final class ModelInstanceRenderData extends zombie.core.skinnedmodel.advancedanimation.AnimatedModel.AnimatedModelInstanceRenderData {
    public static boolean invertAttachmentSelfTransform;

    public static org.joml.Matrix4f makeAttachmentTransform(zombie.scripting.objects.ModelAttachment attachment, org.joml.Matrix4f attachmentXfrm) {
        return attachmentXfrm;
    }

    public static org.joml.Matrix4f postMultiplyMeshTransform(org.joml.Matrix4f transform, ModelMesh mesh) {
        return transform;
    }
}
