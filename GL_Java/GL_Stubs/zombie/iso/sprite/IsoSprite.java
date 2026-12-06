package zombie.iso.sprite;

public final class IsoSprite {
    public static zombie.tileDepth.TileSeamManager.Tiles seamFix2;
    public boolean solidfloor;
    public boolean canBeRemoved;
    public boolean attachedFloor;
    public boolean isBush;
    public boolean cutN;
    public boolean cutW;

    public String getName() {
        return null;
    }

    public void render(IsoSpriteInstance inst, zombie.iso.IsoObject obj, float x, float y, float z, zombie.iso.IsoDirections dir, float offsetX, float offsetY, zombie.core.textures.ColorInfo info2, boolean bDoRenderPrep) {
    }

    public void render(zombie.iso.IsoObject obj, float x, float y, float z, zombie.iso.IsoDirections dir, float offsetX, float offsetY, zombie.core.textures.ColorInfo info2, boolean bDoRenderPrep) {
    }
}
