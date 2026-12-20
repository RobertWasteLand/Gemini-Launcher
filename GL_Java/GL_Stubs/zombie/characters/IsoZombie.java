package zombie.characters;

public final class IsoZombie extends zombie.iso.IsoMovingObject {
    public int bloodSplatAmount;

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

    public void resetModel() {
    }
}
