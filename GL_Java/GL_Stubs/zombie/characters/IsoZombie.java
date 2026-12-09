package zombie.characters;

public final class IsoZombie extends zombie.iso.IsoMovingObject {
    public zombie.core.skinnedmodel.visual.HumanVisual getHumanVisual() {
        return null;
    }

    public boolean isSkeleton() {
        return false;
    }

    public void resetModel() {
    }
}
