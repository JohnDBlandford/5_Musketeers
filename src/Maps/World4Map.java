package Maps;

import java.util.ArrayList;

import EnhancedMapTiles.Sign;
import GameObject.Door;
import GameObject.Portal;
import Level.EnhancedMapTile;
import Level.Map;
import Level.Trigger;
import Scripts.World1.*;
import Scripts.DoorScript;
import Scripts.PortalScript;
import Tilesets.World4Tileset;
import Utils.Point;

// World 4: a copy of World 1 (world4_map.txt is identical to world1_map.txt).
// Differences from World1Map:
//  - no NPCs (loadNPCs is not overridden, so Map's default empty list is used)
//  - World4Tileset makes the top center (the Dabbah's Hollow gate, tiles x 72-77, y 5-8) walkable
// Because the map name contains "world4", Balance/BattleWorld/ChestWorlds treat the whole map as World 4.
public class World4Map extends Map {
    public World4Map() {
        super("world4_map.txt", new World4Tileset());
        this.playerStartPosition = getMapTile(76, 87).getLocation(); // Brackenford plaza
    }

    @Override
    public ArrayList<Trigger> loadTriggers() {
        ArrayList<Trigger> triggers = new ArrayList<>();

        // INTRO MESSAGE SHOWS WHEN PRESS PLAY
        Point location = getMapTile(75, 87).getLocation();
        triggers.add(new Trigger(location.x, location.y, 3 * 48, 100, new IntroScript(), "sawIntro"));

        return triggers;
    }

    @Override
    public ArrayList<EnhancedMapTile> loadEnhancedMapTiles() {
        ArrayList<EnhancedMapTile> enhancedMapTiles = new ArrayList<>();

        // The portal is placed at the location of the tile at (55, 87)
        // and teleports to World 2
        Portal world2portal = new Portal(getMapTile(55, 87).getX(), getMapTile(55, 87).getY(),
                "world2_map", 3360, 2340, 48, 48);
        world2portal.setInteractScript(new PortalScript());
        enhancedMapTiles.add(world2portal);

        Door hallDoor = new Door(getMapTile(76, 79).getX(), getMapTile(76, 79).getY(),
                "guild_hall_map", 456, 600, 96, 48);
        hallDoor.setInteractScript(new DoorScript());
        enhancedMapTiles.add(hallDoor);

        // Signs with storys that are placed around the map, press enter to interact
        // with them
        // Intro
        Sign intro = new Sign(getMapTile(80, 88).getLocation(), "Sign.png", 32, 32, 1.3f);
        intro.setInteractScript(new IntroScript());
        enhancedMapTiles.add(intro);

        // Concord
        Sign concord = new Sign(getMapTile(70, 49).getLocation(), "Sign.png", 32, 32, 1.3f);
        concord.setInteractScript(new ConcordScript());
        enhancedMapTiles.add(concord);

        // Kept Grove
        Sign keptGrove = new Sign(getMapTile(22, 81).getLocation(), "Sign.png", 32, 32, 1.3f);
        keptGrove.setInteractScript(new KeptGroveScript());
        enhancedMapTiles.add(keptGrove);

        // Barren Fields
        Sign barrenFields = new Sign(getMapTile(78, 119).getLocation(), "Sign.png", 32, 32, 1.3f);
        barrenFields.setInteractScript(new BarrenFieldsScript());
        enhancedMapTiles.add(barrenFields);

        // Granary Cloister
        Sign granaryCloister = new Sign(getMapTile(124, 81).getLocation(), "Sign.png", 32, 32, 1.3f);
        granaryCloister.setInteractScript(new GranaryCloisterScript());
        enhancedMapTiles.add(granaryCloister);

        // Dry River
        Sign dryRiver = new Sign(getMapTile(133, 113).getLocation(), "Sign.png", 32, 32, 1.3f);
        dryRiver.setInteractScript(new DryRiverScript());
        enhancedMapTiles.add(dryRiver);

        // Barrows
        Sign barrows = new Sign(getMapTile(137, 32).getLocation(), "Sign.png", 32, 32, 1.3f);
        barrows.setInteractScript(new BarrowsScript());
        enhancedMapTiles.add(barrows);

        return enhancedMapTiles;
    }
}
