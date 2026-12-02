package Maps;

import java.util.ArrayList;

import GameObject.Portal;
import Level.EnhancedMapTile;
import Level.Map;
import Level.NPC;
import Scripts.PortalScript;
import Story.KeptPortalScript;
import Story.NPCArt.Look;
import Story.StoryNPC;
import Story.StoryState;
import Tilesets.World3Tileset;

// World 3: The Age of Watching (884-908 CE). You arrive in the middle of the Harvest Fair.
// STORY CHANGES (search for "STORY:"): the World 3 story characters and objects (loadNPCs, ids 301+), and the ash-gate in the
// Hatching Hollow (KeptPortalScript(3)), the way on to World 4: it wakes once the Watcher in the Ash has fallen.
// Each story NPC stands on the nearest walkable tile to the tile given below, so if one looks off, change its two numbers.
public class World3Map extends Map {
    public World3Map() {
        super("world3_map.txt", new World3Tileset());
        this.playerStartPosition = getMapTile(66, 66).getLocation(); // Harvest Fair
    }

    @Override
    public ArrayList<EnhancedMapTile> loadEnhancedMapTiles() {
        ArrayList<EnhancedMapTile> enhancedMapTiles = new ArrayList<>();

        // back to The Fracture in World 2 (lands just north of the ember grate)
        Portal portal = new Portal(getMapTile(78, 70).getX(), getMapTile(78, 70).getY(),
                "world2_map", 68 * 48, 106 * 48, 48, 48);
        portal.setInteractScript(new PortalScript());
        enhancedMapTiles.add(portal);

        // STORY: the ash-gate at the back of the Hatching Hollow leads on to World 4 (Brackenford square, burning).
        // Asleep until the Watcher in the Ash has fallen. If the tile is blocked on your map, move it to a walkable one nearby.
        Portal world4portal = new Portal(getMapTile(66, 104).getX(), getMapTile(66, 104).getY(),
                "world4_map", 76 * 48, 87 * 48, 48, 48);
        world4portal.setInteractScript(new KeptPortalScript(3));
        enhancedMapTiles.add(world4portal);

        return enhancedMapTiles;
    }

    // STORY: the World 3 story characters and objects (the story itself is in StoryDirector, WORLD 3).
    //   new StoryNPC(id, storyId, look, map, tileX, tileY, visibleWhen)
    @Override
    public ArrayList<NPC> loadNPCs() {
        ArrayList<NPC> storyNPCs = new ArrayList<>();
        // Harvest Fair (you arrive at tile 66, 66): Edda's bread stall starts the World 3 story
        storyNPCs.add(new StoryNPC(301, "w3_edda", Look.EDDA, this, 68, 64, null));
        storyNPCs.add(new StoryNPC(302, "w3_crier", Look.CRIER, this, 63, 68, null));
        // Fen's Pasture: Fen and the little beast (gone once the hunters come for him)
        storyNPCs.add(new StoryNPC(303, "w3_fen", Look.FEN, this, 25, 83, () -> !StoryState.started("w3_fen")));
        // Wedding Green
        storyNPCs.add(new StoryNPC(304, "w3_bride", Look.BRIDE, this, 25, 45, null));
        // War Road: the witch-hunters' camp
        storyNPCs.add(new StoryNPC(305, "w3_mattias", Look.MATTIAS, this, 103, 44, null));
        // Plague Village
        storyNPCs.add(new StoryNPC(306, "w3_agnes", Look.AGNES, this, 103, 85, null));
        // Fen's Village: the nailed gate (the village's spawn is outside it)
        storyNPCs.add(new StoryNPC(307, "w3_gate", Look.GATE, this, 66, 33, null));
        // Hatching Hollow: the Watcher in the Ash (until it falls)
        storyNPCs.add(new StoryNPC(308, "w3_watcher", Look.WATCHER, this, 66, 100, () -> !StoryState.done("w3_watcher")));
        return storyNPCs;
    }
}