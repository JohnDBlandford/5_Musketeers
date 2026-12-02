package Maps;

import java.util.ArrayList;

import EnhancedMapTiles.Sign;
import GameObject.Door;
import GameObject.Portal;
import Level.EnhancedMapTile;
import Level.NPC;
import Story.NPCArt.Look;
import Story.StoryDirector;
import Story.StoryNPC;
import Story.StoryState;
import Level.Map;
import Level.Trigger;
import Scripts.World1.*;
import Scripts.DoorScript;
import Scripts.PortalScript;
import Tilesets.World4Tileset;
import Utils.Point;

// World 4: a copy of World 1 (world4_map.txt is identical to world1_map.txt).
// Differences from World1Map:
//  - STORY: the World 4 story characters and objects (loadNPCs)
//  - World4Tileset makes the top center (the Dabbah's Hollow gate, tiles x 72-77, y 5-8) walkable
// Because the map name contains "world4", Balance/BattleWorld/ChestWorlds treat the whole map as World 4.
public class World4Map extends Map {
    public World4Map() {
        super("world4_map.txt", new World4Tileset());
        this.playerStartPosition = getMapTile(76, 87).getLocation(); // Brackenford plaza
    }

    // STORY: the World 4 story characters and objects (the story itself is in StoryDirector, WORLD 4)
    //   new StoryNPC(id, storyId, look, map, tileX, tileY, visibleWhen)
    @Override
    public ArrayList<NPC> loadNPCs() {
        ArrayList<NPC> storyNPCs = new ArrayList<>();
        // Brackenford square: Elsa of the Kept starts THE LAST ROAD
        storyNPCs.add(new StoryNPC(401, "w4_elsa", Look.ELSA, this, 78, 86, null));
        // the three camps (each leaves for the Hollow's gate if its faction trusts you most)
        storyNPCs.add(new StoryNPC(402, "w4_vale", Look.VALE, this, 70, 51, () -> !StoryDirector.w4AtGate(StoryState.CONCORD)));
        storyNPCs.add(new StoryNPC(403, "w4_ansel", Look.ANSEL, this, 124, 83, () -> !StoryDirector.w4AtGate(StoryState.CHORUS)));
        storyNPCs.add(new StoryNPC(404, "w4_maud", Look.MAUD, this, 22, 83, () -> !StoryDirector.w4AtGate(StoryState.KEPT)));
        // the altar in the Dry River
        storyNPCs.add(new StoryNPC(405, "w4_altar", Look.STONE, this, 133, 115, null));
        // the Kept's three hidden stones (WHAT FEN SAW): Barren Fields, Barrows, Granary Cloister
        storyNPCs.add(new StoryNPC(406, "w4_stone1", Look.CACHE, this, 78, 121, () -> StoryDirector.w4StoneShows(1)));
        storyNPCs.add(new StoryNPC(407, "w4_stone2", Look.CACHE, this, 137, 34, () -> StoryDirector.w4StoneShows(2)));
        storyNPCs.add(new StoryNPC(408, "w4_stone3", Look.CACHE, this, 126, 79, () -> StoryDirector.w4StoneShows(3)));
        // the Hollow's gate: the leader of the faction that trusts you most (THE CONVERGENCE)
        storyNPCs.add(new StoryNPC(409, "w4_gate", Look.VALE, this, 74, 10, () -> StoryDirector.w4AtGate(StoryState.CONCORD)));
        storyNPCs.add(new StoryNPC(410, "w4_gate", Look.ANSEL, this, 75, 10, () -> StoryDirector.w4AtGate(StoryState.CHORUS)));
        storyNPCs.add(new StoryNPC(411, "w4_gate", Look.MAUD, this, 76, 10, () -> StoryDirector.w4AtGate(StoryState.KEPT)));
        return storyNPCs;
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