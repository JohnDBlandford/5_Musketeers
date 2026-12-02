package Maps;

import java.util.ArrayList;

import EnhancedMapTiles.Sign;
import GameObject.Door;
import GameObject.Portal;
import Level.EnhancedMapTile;
import Level.Map;
import Level.NPC;
import Scripts.DoorScript;
import Scripts.PortalScript;
import Scripts.World2.*;
import Story.KeptPortalScript;
import Story.NPCArt.Look;
import Story.StoryNPC;
import Story.StoryState;
import Tilesets.World2Tileset;
import Utils.Point;

// STORY CHANGES (search for "STORY:"): the World 2 story characters and objects (loadNPCs, ids 201+), and the ember grate in
// The Fracture is now a story portal (KeptPortalScript(2)): it wakes once the Baron has fallen.
// Each story NPC stands on the nearest walkable tile to the tile given below, so if one looks off, change its two numbers.
public class World2Map extends Map {
    public World2Map() {
        super("world2_map.txt", new World2Tileset());
        this.playerStartPosition = new Point(70 * 48, 48 * 48);
    }

    @Override
    public ArrayList<EnhancedMapTile> loadEnhancedMapTiles() {
        ArrayList<EnhancedMapTile> enhancedMapTiles = new ArrayList<>();

        Portal portal = new Portal(getMapTile(75, 40).getX(), getMapTile(75, 40).getY(),
                "world1", 3888, 4320, 48, 48);
        portal.setInteractScript(new PortalScript());
        enhancedMapTiles.add(portal);

        // the ember grate in the middle of The Fracture leads on to World 3 (the Harvest Fair)
        // STORY: was PortalScript; asleep until the Baron of the Cleared Wood has fallen (THE CLEARED WOOD)
        Portal world3portal = new Portal(getMapTile(68, 109).getX(), getMapTile(68, 109).getY(),
                "world3_map", 66 * 48, 66 * 48, 48, 48);
        world3portal.setInteractScript(new KeptPortalScript(2));
        enhancedMapTiles.add(world3portal);

        // red tavern on the top-left of the Eldermere plaza; the trigger sits on the step in front of its double door
        Door hallDoor = new Door(getMapTile(64, 36).getX(), getMapTile(64, 36).getY(),
                "guild_hall_map_world2", 456, 600, 96, 48);
        hallDoor.setInteractScript(new DoorScript());
        enhancedMapTiles.add(hallDoor);

        //Signs with storys that are placed around the map, press enter to interact with them
        //Eldermere
        Sign eldermere = new Sign(getMapTile(70, 47).getLocation(), "Sign.png",32, 32,1.3f);
        eldermere.setInteractScript(new EldermereScript());
        enhancedMapTiles.add(eldermere);

        //Old Wood & Kept Circle
        Sign oldWoodKeptCircle = new Sign(getMapTile(26, 43).getLocation(), "Sign.png",32, 32,1.3f);
        oldWoodKeptCircle.setInteractScript(new OldWoodKeptCircleScript());
        enhancedMapTiles.add(oldWoodKeptCircle);

        //Woodcutters' Clearing
        Sign woodcuttersClearing = new Sign(getMapTile(43, 43).getLocation(), "Sign.png",32, 32,1.3f);
        woodcuttersClearing.setInteractScript(new WoodcuttersClearingScript());
        enhancedMapTiles.add(woodcuttersClearing);

        //Minster & Scriptorium
        Sign minsterAndScriptorium = new Sign(getMapTile(84, 41).getLocation(), "Sign.png",32, 32,1.3f);
        minsterAndScriptorium.setInteractScript(new MinsterAndScriptoriumScript());
        enhancedMapTiles.add(minsterAndScriptorium);

        //Baron’s Hold
        Sign baronsHold = new Sign(getMapTile(100, 28).getLocation(), "Sign.png",32, 32,1.3f);
        baronsHold.setInteractScript(new BaronsHoldScript());
        enhancedMapTiles.add(baronsHold);

        //Marsh & Drainage
        Sign marshDrainage = new Sign(getMapTile(70, 62).getLocation(), "Sign.png",32, 32,1.3f);
        marshDrainage.setInteractScript(new MarshDrainageScript());
        enhancedMapTiles.add(marshDrainage);

        //The Fracture
        Sign theFracture = new Sign(getMapTile(70, 96).getLocation(), "Sign.png",32, 32,1.3f);
        theFracture.setInteractScript(new TheFractureScript());
        enhancedMapTiles.add(theFracture);

        return enhancedMapTiles;
    }

    // STORY: the World 2 story characters and objects (the story itself is in StoryDirector, WORLD 2).
    //   new StoryNPC(id, storyId, look, map, tileX, tileY, visibleWhen)
    @Override
    public ArrayList<NPC> loadNPCs() {
        ArrayList<NPC> storyNPCs = new ArrayList<>();
        // Elderemere plaza (you arrive at about tile 70, 48): the reeve starts the World 2 story
        storyNPCs.add(new StoryNPC(201, "w2_reeve", Look.REEVE, this, 72, 47, null));
        storyNPCs.add(new StoryNPC(202, "w2_elspeth", Look.ELSPETH, this, 67, 50, null));
        storyNPCs.add(new StoryNPC(203, "w2_hob", Look.HOB, this, 75, 51, null));
        // Woodcutters' Clearing
        storyNPCs.add(new StoryNPC(204, "w2_garth", Look.GARTH, this, 50, 41, null));
        // Old Wood & Kept Circle (the standing stones)
        storyNPCs.add(new StoryNPC(205, "w2_rowan", Look.ROWAN, this, 20, 42, null));
        // Minster & Scriptorium
        storyNPCs.add(new StoryNPC(206, "w2_osric", Look.OSRIC, this, 97, 49, null));
        // Marsh & Drainage
        storyNPCs.add(new StoryNPC(207, "w2_bryn", Look.BRYN, this, 86, 70, null));
        storyNPCs.add(new StoryNPC(208, "w2_sluice", Look.SLUICE, this, 90, 72, null));
        // Baron's Hold (until he falls)
        storyNPCs.add(new StoryNPC(209, "w2_baron", Look.BARON, this, 103, 24, () -> !StoryState.done("w2_baron")));
        return storyNPCs;
    }
}