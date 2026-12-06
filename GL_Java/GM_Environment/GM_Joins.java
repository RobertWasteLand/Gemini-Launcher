package GL_Java.GM_Environment;

import zombie.core.textures.ColorInfo;
import zombie.iso.IsoDirections;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoObject;
import zombie.iso.IsoWaterGeometry;
import zombie.iso.sprite.IsoSprite;
import zombie.tileDepth.TileSeamManager;

final class GM_Joins {
    private static final float GM_Side = 4.0f;
    private static final float GM_Down = 2.0f;

    private GM_Joins() {
    }

    static void GM_Draw(IsoObject floor, Object color) {
        IsoGridSquare square = floor.getSquare();
        if (!GM_Bank(square)) {
            return;
        }
        try {
            if (GM_Bank(square.getAdjacentSquare(IsoDirections.S))) {
                IsoSprite.seamFix2 = TileSeamManager.Tiles.FloorSouth;
                GM_Strip(floor, square, GM_Side, color);
            }
            if (GM_Bank(square.getAdjacentSquare(IsoDirections.E))) {
                IsoSprite.seamFix2 = TileSeamManager.Tiles.FloorEast;
                GM_Strip(floor, square, -GM_Side, color);
            }
        } finally {
            floor.sx = 0.0f;
            IsoSprite.seamFix2 = null;
        }
    }

    private static boolean GM_Bank(IsoGridSquare square) {
        IsoWaterGeometry water = square == null || square.getChunk() == null ? null : square.getWater();
        return water != null && water.isbShore();
    }

    private static void GM_Strip(IsoObject floor, IsoGridSquare square, float side, Object color) {
        floor.sx = 0.0f;
        floor.getSprite().render(floor, square.x, square.y, square.z, floor.getForwardIsoDirection(), floor.offsetX + side,
            floor.offsetY + floor.getRenderYOffset() * 2.0f - GM_Down, (ColorInfo) color, !floor.isBlink());
    }
}
