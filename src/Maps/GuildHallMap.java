package Maps;

import java.util.ArrayList;

import GameObject.Door;
import GameObject.Frame;
import Builders.FrameBuilder;
import GameObject.SpriteSheet;
import Level.Camera;
import Level.EnhancedMapTile;
import Level.Map;
import Level.NPC;
import Scripts.BlacksmithBuildingScript;
import Scripts.DoorScript;
import Scripts.EnchantTableBuildingScript;
import Scripts.ShopBuildingScript;
import Shop.Blacksmith.Blacksmith;
import Shop.Merchant.Merchant;
import Tilesets.*;
import Utils.Point;

public class GuildHallMap extends Map {
    public GuildHallMap() {
        super("guild_hall_map.txt", new TavernTileset());
        this.playerStartPosition = new Point(0, 0);
    }

    // where the front door drops the player. These are methods (not fields) because
    // loadEnhancedMapTiles runs inside the Map constructor, before fields are set.
    protected String exitMap() {
        return "world1";
    }

    protected float exitX() {
        return 76 * 48 + 24;
    }

    protected float exitY() {
        return 80 * 48;
    }

    @Override
    public ArrayList<EnhancedMapTile> loadEnhancedMapTiles() {
        ArrayList<EnhancedMapTile> enhancedMapTiles = new ArrayList<>();
        Door hallDoor = new Door(getMapTile(9, 14).getX(), getMapTile(9, 14).getY(),
                exitMap(), exitX(), exitY(), 96, 48);
        hallDoor.setInteractScript(new DoorScript());
        enhancedMapTiles.add(hallDoor);
        return enhancedMapTiles;
    }

    // SHOP: the merchant's spot is the left side of the hall (the two weapon-rack rows at the top left). Stand next to one of
    // these tiles and press ENTER. {column, row}
    private static final int[][] MERCHANT_TILES = {{1, 1}, {2, 1}, {3, 1}, {1, 3}, {2, 3}, {3, 3}};

    // BLACKSMITH: the blacksmith's spot is the right side of the hall (the weapon-rack row at the right, tile id 39 like the
    // merchant's racks). Stand next to one of these tiles and press ENTER. {column, row}
    private static final int[][] BLACKSMITH_TILES = {{15, 8}, {16, 8}, {17, 8}};

    // ENCHANT TABLE: the enchanter's spot is the top wall right next to the merchant's racks (tile ids 38, 38 and 43, all solid).
    // Stand on the floor row below one of these tiles and press ENTER. {column, row}
    private static final int[][] ENCHANT_TILES = {{4, 1}, {5, 1}, {6, 1}};

    @Override
    public ArrayList<NPC> loadNPCs() {
        ArrayList<NPC> npcs = new ArrayList<>();

        // Merchant NPC (bottom sprite in Merchant.png) at tile (2, 2)
        NPC merchantNpc = createStaticNpc(201, getMapTile(2, 2).getLocation(), Merchant.getSpriteSheet());
        merchantNpc.setInteractScript(new ShopBuildingScript());
        npcs.add(merchantNpc);

        // Blacksmith NPC (top sprite in Merchant.png) at tile (16, 8)
        NPC blacksmithNpc = createStaticNpc(202, getMapTile(16, 8).getLocation(), Blacksmith.getSpriteSheet());
        blacksmithNpc.setInteractScript(new BlacksmithBuildingScript());
        npcs.add(blacksmithNpc);

        return npcs;
    }

    private static NPC createStaticNpc(int id, Point location, SpriteSheet sheet) {
        Frame frame = new FrameBuilder(sheet.getSprite(0, 0), 0)
                .withScale(3)
                .build();
        return new NPC(id, location.x, location.y, frame);
    }

    // TEXTBOXES: the engine's Textbox moves to the TOP of the screen whenever Camera.isAtBottomOfMap() is true (so it doesn't
    // cover the player), which put the greeting over the gold display down by the blacksmith's racks. The hall is the only
    // map that needs this, so it swaps in a camera that never reports the bottom: every textbox here draws at the bottom. Only
    // Textbox reads isAtBottomOfMap(), so nothing else changes.
    @Override
    public void setupMap() {
        super.setupMap();
        this.camera = new Camera(0, 0, tileset.getScaledSpriteWidth(), tileset.getScaledSpriteHeight(), this) {
            @Override
            public boolean isAtBottomOfMap() {
                return false;
            }
        };
    }

    @Override
    protected void loadScripts() {
        for (int[] tile : MERCHANT_TILES) {
            getMapTile(tile[0], tile[1]).setInteractScript(new ShopBuildingScript());
        }
        for (int[] tile : BLACKSMITH_TILES) {
            getMapTile(tile[0], tile[1]).setInteractScript(new BlacksmithBuildingScript());
        }
        for (int[] tile : ENCHANT_TILES) {
            getMapTile(tile[0], tile[1]).setInteractScript(new EnchantTableBuildingScript());
        }
    }

}
