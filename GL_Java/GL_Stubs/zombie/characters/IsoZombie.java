package zombie.characters;

public final class IsoZombie extends zombie.iso.IsoMovingObject {
    public int bloodSplatAmount;
    public float timeSinceSeenFlesh;
    public int lastTargetSeenX;
    public int lastTargetSeenY;
    public int lastTargetSeenZ;

    public zombie.core.skinnedmodel.visual.HumanVisual getHumanVisual() {
        return null;
    }

    public zombie.core.skinnedmodel.visual.ItemVisuals getItemVisuals() {
        return null;
    }

    public void clearAttachedItems() {
    }

    public zombie.iso.IsoMovingObject getTarget() {
        return null;
    }

    public void setDoDeathSound(boolean sound) {
    }

    public boolean isRemoteZombie() {
        return false;
    }

    public boolean isSkeleton() {
        return false;
    }

    public boolean getVariableBoolean(String key) {
        return false;
    }

    public float getForwardDirectionX() {
        return 0.0f;
    }

    public float getForwardDirectionY() {
        return 0.0f;
    }

    public void setForwardDirection(float x, float y) {
    }

    public void resetModel() {
    }
}
