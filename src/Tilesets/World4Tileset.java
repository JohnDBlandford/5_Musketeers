package Tilesets;

import Builders.MapTileBuilder;
import Level.TileType;
import java.util.ArrayList;

// World 4 uses the exact same art as World 1. The only difference: the Dabbah's Hollow gate block
// (IDs 229-252, the top center of the map at tiles x 72-77, y 5-8) is walkable here instead of NOT_PASSABLE.
public class World4Tileset extends World1Tileset {

    private static final int GATE_FIRST_ID = 229;
    private static final int GATE_LAST_ID = 252;

    @Override
    public ArrayList<MapTileBuilder> defineTiles() {
        ArrayList<MapTileBuilder> t = super.defineTiles();
        for (int id = GATE_FIRST_ID; id <= GATE_LAST_ID; id++) {
            t.get(id).withTileType(TileType.PASSABLE);
        }
        return t;
    }
}
