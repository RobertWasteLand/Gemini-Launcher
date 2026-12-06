package zombie.iso;

public final class IsoGridSquare {
    public int x;
    public int y;
    public int z;

    public static void setBlendFunc() {
    }

    public IsoGridSquare getAdjacentSquare(IsoDirections dir) {
        return null;
    }

    public IsoWaterGeometry getWater() {
        return null;
    }

    public boolean has(zombie.iso.SpriteDetails.IsoFlagType flag) {
        return false;
    }

    public boolean isOutside() {
        return false;
    }

    public IsoObject getFloor() {
        return null;
    }

    public java.util.List<IsoObject> getObjects() {
        return null;
    }

    public zombie.core.textures.ColorInfo getLightInfo(int playerIndex) {
        return null;
    }

    public IsoChunk getChunk() {
        return null;
    }
}
