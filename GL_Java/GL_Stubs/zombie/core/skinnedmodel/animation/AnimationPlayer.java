package zombie.core.skinnedmodel.animation;

public final class AnimationPlayer {
    public boolean isReady() {
        return false;
    }

    public int getSkinningBoneIndex(String boneName, int defaultVal) {
        return defaultVal;
    }

    public zombie.core.skinnedmodel.model.SkinningData getSkinningData() {
        return null;
    }

    public int getModelTransformsCount() {
        return 0;
    }

    public org.lwjgl.util.vector.Matrix4f getModelTransformAt(int idx) {
        return null;
    }
}
