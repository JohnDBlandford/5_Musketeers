package Story;

import java.util.ArrayList;
import java.util.List;

// STORY: one quest as the quest log shows it. The objectives are the quest's stages in order (stage 0 = the first);
// "%n" in an objective is replaced by its kill counter (see Quests.progress). What actually moves a quest forward lives in
// StoryDirector; this is only the text.
public final class Quest {
    public final String id, title, giver, place, summary, reward;
    public final int world;
    public final boolean main;
    public final int faction;          // StoryState.CONCORD / CHORUS / KEPT, or -1 for none
    public final String[] objectives;

    Quest(String id, int world, boolean main, int faction, String title, String giver, String place, String summary,
          String reward, String... objectives) {
        this.id = id;
        this.world = world;
        this.main = main;
        this.faction = faction;
        this.title = title;
        this.giver = giver;
        this.place = place;
        this.summary = summary;
        this.reward = reward;
        this.objectives = objectives;
    }

    // ---------------------------------------------------------------- World 1 (Worlds 2, 3 and 4 follow below)
    // Main quests run in order (each one starts when the one before it ends); side quests can be picked up at any time.
    private static final List<Quest> ALL = new ArrayList<>();

    static {
        // main
        add(new Quest("w1_ration", 1, true, -1, "THE LAST RATION", "WREN", "BRACKENFORD",
                "A girl in the square asked you to carry her family's ration to the widow Hester. Bread is worth more than coin now.",
                "RUSTED SHORTSWORD, 25 GOLD",
                "TAKE THE RATION TO THE WIDOW HESTER IN BRACKENFORD.",
                "RETURN TO WREN IN THE SQUARE."));
        add(new Quest("w1_salt", 1, true, -1, "SALT IN THE FURROWS", "IDA", "BARREN FIELDS",
                "Ida's husband Tomas went to the Barren Fields to dig for roots three days ago and never came back.",
                "WARPED BUCKLER, 40 GOLD",
                "SEARCH THE BARREN FIELDS SOUTH OF TOWN FOR TOMAS.",
                "DEFEAT STARVING WRETCHES IN THE BARREN FIELDS (%n/3).",
                "TELL IDA WHAT YOU FOUND."));
        add(new Quest("w1_seed", 1, true, CHORUSQ(), "SEED FOR THE LAST WINTER", "IDA", "GRANARY CLOISTER",
                "Wren has a fever and the town has no grain. The Hollow Chorus keeps seed grain in the cellars of the Granary Cloister.",
                "60 GOLD",
                "ASK THE HOLLOW CHORUS AT THE GRANARY CLOISTER FOR GRAIN.",
                "WAIT THROUGH THE CHORUS'S RITE, THEN SPEAK TO BROTHER ANSEL.",
                "BRING THE GRAIN TO WREN IN BRACKENFORD."));
        add(new Quest("w1_water", 1, true, -1, "WHERE THE WATER WENT", "HESTER", "DRY RIVER",
                "Wren drew the river in the dirt before she died. She said it did not dry up. It went down, into the ground.",
                "CRACKED HUNTING BOW, 50 GOLD",
                "FOLLOW THE DRY RIVER SOUTH-EAST OF TOWN.",
                "FIND WHAT CRACKED THE RIVERBED."));
        add(new Quest("w1_graves", 1, true, -1, "GRAVES THAT WALK", "THE MARK", "BARROWS",
                "Great claw marks lead away from the river, north, toward the old burial mounds where the Reckoners camp.",
                "SCAVENGER'S HIDE, 70 GOLD",
                "GO NORTH TO THE BARROWS.",
                "DRIVE OFF THE RECKONERS AT THE BARROWS (%n/3).",
                "SPEAK TO THE WOUNDED RECKONER.",
                "SEARCH THE OLDEST BURIAL MOUND."));
        add(new Quest("w1_warden", 1, true, -1, "THE FAMINE WARDEN", "HALE", "ASHWOOD",
                "The Reckoners serve a warden who takes the last of every harvest in Dabbah's name. He keeps his tithe in Ashwood.",
                "THE TABLET'S KEYSTONE, 120 GOLD",
                "FIND THE FAMINE WARDEN IN ASHWOOD, NORTH-WEST.",
                "FACE THE FAMINE WARDEN."));
        add(new Quest("w1_kept", 1, true, KEPTQ(), "THE KEPT REMEMBER", "OLD MAUD", "KEPT GROVE",
                "The Warden's carving speaks of a compact older than the walls. The Kept Grove, west of Brackenford, still remembers it.",
                "THE WAY TO THE PAST",
                "FIND THE KEPT AT KEPT GROVE, WEST OF BRACKENFORD.",
                "STEP THROUGH THE STANDING STONE WEST OF TOWN."));
        // side
        add(new Quest("s1_recruit", 1, false, CONCORDQ(), "RECRUITING THE HUNGRY", "CAPTAIN VALE", "BRACKENFORD",
                "A Concord captain offers a loaf of bread for every boy who signs on to march against the Beast.",
                "DEPENDS ON YOUR CHOICE",
                "DECIDE WHAT TO DO ABOUT CAPTAIN VALE'S OFFER.",
                "WARN THE MOTHERS: TALK TO BESS IN THE SQUARE."));
        add(new Quest("s1_tithe", 1, false, CHORUSQ(), "THE TITHE BASKET", "SISTER MIREL", "GRANARY CLOISTER",
                "The Chorus collects a tithe of bread for the rite. Someone has to carry the basket to Brother Ansel.",
                "DEPENDS ON YOUR CHOICE",
                "CARRY THE TITHE BASKET TO BROTHER ANSEL."));
        add(new Quest("s1_bury", 1, false, KEPTQ(), "BURY THE WRETCHES", "ELSA", "BARREN FIELDS",
                "The Starving Wretches were people once. Elsa of the Kept wants something of each brought back to bury.",
                "60 GOLD",
                "TAKE TOKENS FROM STARVING WRETCHES YOU DEFEAT (%n/5).",
                "BRING THE TOKENS TO ELSA IN THE BARREN FIELDS."));
        add(new Quest("s1_names", 1, false, -1, "NAMES ON THE WALL", "THE WALL", "BRACKENFORD",
                "A wall in the square is covered in scratched names: the famine dead. Each one has a story.",
                "A TABLET PIECE",
                "READ THE NAMES ON THE WALL (%n/6)."));
    }


    // ---------------------------------------------------------------- World 2: The Long Erosion (the past: the compact is broken)
    static {
        // main
        add(new Quest("w2_reeve", 2, true, -1, "STRANGER IN ELDEREMERE", "REEVE ALDOUS", "ELDEREMERE",
                "You stepped out of the standing stone into a green, busy Elderemere. The reeve says the Baron wants the whole forest cut, and someone has to tell his foreman the druids are cursing the axes.",
                "50 GOLD",
                "FIND FOREMAN GARTH AT THE WOODCUTTERS' CLEARING, WEST OF ELDEREMERE."));
        add(new Quest("w2_druid", 2, true, KEPTQ(), "THE KEPT CIRCLE", "FOREMAN GARTH", "OLD WOOD & KEPT CIRCLE",
                "The Baron's axemen have gone into the Old Wood, where the druids still keep an older promise.",
                "70 GOLD",
                "GO TO THE KEPT CIRCLE IN THE OLD WOOD, FAR WEST.",
                "DRIVE THE BARON'S MEN OUT OF THE OLD WOOD (%n/3).",
                "SPEAK TO THE DRUID ROWAN AT THE STANDING STONES."));
        add(new Quest("w2_minster", 2, true, CONCORDQ(), "WHAT THE SCRIBES WROTE", "DRUID ROWAN", "MINSTER & SCRIPTORIUM",
                "Rowan says the scribes at the Minster are writing a new law over the old one. The compact is being scraped off the page.",
                "DEPENDS ON YOUR CHOICE",
                "FIND BROTHER OSRIC IN THE SCRIPTORIUM, EAST OF ELDEREMERE."));
        add(new Quest("w2_marsh", 2, true, KEPTQ(), "THE DROWNED WARDENS", "BROTHER OSRIC", "MARSH & DRAINAGE",
                "The marsh south-east of Elderemere is being drained for fields. The river-wardens who lived in it are dying with it.",
                "DEPENDS ON YOUR CHOICE",
                "GO TO THE MARSH, SOUTH-EAST OF ELDEREMERE.",
                "SPEAK TO BRYN, THE LAST RIVER-WARDEN.",
                "DECIDE WHAT TO DO WITH THE SLUICE."));
        add(new Quest("w2_baron", 2, true, -1, "THE CLEARED WOOD", "BRYN", "BARON'S HOLD",
                "Every axe, every ditch, every page traces back to one man. The Baron of the Cleared Wood waits in his hold.",
                "THE TABLET'S KEYSTONE, 150 GOLD",
                "GO TO THE BARON'S HOLD, NORTH-EAST.",
                "FACE THE BARON OF THE CLEARED WOOD."));
        add(new Quest("w2_fracture", 2, true, -1, "THE FRACTURE", "THE KEYSTONE", "THE FRACTURE",
                "With the Baron gone the ember grate in the scorched ground to the south has woken. It leads further on in time.",
                "THE WAY FORWARD",
                "STEP THROUGH THE EMBER GRATE IN THE FRACTURE, FAR SOUTH."));
        // side
        add(new Quest("s2_tax", 2, false, -1, "THE BARON'S TAX", "WIDOW ELSPETH", "BARON'S HOLD",
                "The Baron's men took Elspeth's seed money as 'forest tax'. It sits in a strongbox at the hold.",
                "A TABLET PIECE, GOLD",
                "WIN FIGHTS AROUND THE BARON'S HOLD (%n/3).",
                "BRING THE TAX BACK TO WIDOW ELSPETH IN ELDEREMERE."));
        add(new Quest("s2_boars", 2, false, -1, "BOARS IN THE BARLEY", "FARMER HOB", "ELDEREMERE",
                "Boars have been tearing up Hob's barley. They never came out of the wood before the wood started coming down.",
                "60 GOLD",
                "DEFEAT BLIGHTED BOARS IN WORLD 2 (%n/4).",
                "RETURN TO FARMER HOB."));
    }

    // ---------------------------------------------------------------- World 3: The Age of Watching (Fen's story)
    static {
        // main
        add(new Quest("w3_fair", 3, true, -1, "THE HARVEST FAIR", "EDDA", "HARVEST FAIR",
                "Bread goes missing from Edda's stall every night of the fair, and the witch-hunters are asking questions.",
                "60 GOLD",
                "FOLLOW THE TRAIL OF CRUMBS TO FEN'S PASTURE, SOUTH-WEST.",
                "SPEAK TO THE BOY IN THE PASTURE."));
        add(new Quest("w3_wedding", 3, true, -1, "THE WEDDING GREEN", "EDDA", "WEDDING GREEN",
                "The witch-hunters have stopped a wedding on the green. Someone has been seen feeding a beast, and they want a name.",
                "DEPENDS ON YOUR CHOICE",
                "GO TO THE WEDDING GREEN, WEST OF THE FAIR.",
                "SPEAK TO THE BRIDE."));
        add(new Quest("w3_warroad", 3, true, CONCORDQ(), "THE WAR ROAD", "THE BRIDE", "WAR ROAD",
                "The witch-hunters keep a ledger of names at their camp on the War Road. Fen's might already be in it.",
                "DEPENDS ON YOUR CHOICE",
                "GO TO THE WITCH-HUNTERS' CAMP ON THE WAR ROAD, EAST.",
                "SPEAK TO CAPTAIN MATTIAS.",
                "CLEAR THE WAR ROAD FOR THE CAPTAIN (%n/3).",
                "RETURN TO CAPTAIN MATTIAS."));
        add(new Quest("w3_plague", 3, true, -1, "THE PLAGUE VILLAGE", "CAPTAIN MATTIAS", "PLAGUE VILLAGE",
                "The hunters say the beast brought the sickness to the village in the south-east. The healer there says otherwise.",
                "80 GOLD",
                "GO TO THE PLAGUE VILLAGE, SOUTH-EAST.",
                "CLEAR THE SICK ROAD (%n/3).",
                "SPEAK TO HEALER AGNES."));
        add(new Quest("w3_fen", 3, true, -1, "THE NAILED GATE", "HEALER AGNES", "FEN'S VILLAGE",
                "The hunters marched north to Fen's village with a name. You have to get there first.",
                "-",
                "GO TO FEN'S VILLAGE, NORTH OF THE FAIR."));
        add(new Quest("w3_watcher", 3, true, -1, "THE WATCHER IN THE ASH", "THE NAILED GATE", "HATCHING HOLLOW",
                "Something saw what was done to Fen. It is waiting where the beasts hatch, south of the fair.",
                "THE TABLET'S KEYSTONE, 200 GOLD",
                "GO TO THE HATCHING HOLLOW, SOUTH OF THE FAIR.",
                "FACE THE WATCHER IN THE ASH."));
        add(new Quest("w3_hollow", 3, true, -1, "THE LAST GATE", "THE KEYSTONE", "HATCHING HOLLOW",
                "The Watcher's ash has opened a gate. Beyond it is Brackenford again, burning, and the Hollow open in the north.",
                "WORLD 4",
                "STEP THROUGH THE ASH-GATE IN THE HATCHING HOLLOW."));
        // side
        add(new Quest("s3_ribbon", 3, false, -1, "THE BRIDE'S RIBBON", "THE BRIDE", "WEDDING GREEN",
                "In the struggle the bride's ribbon was torn away and carried off. She wants it back before she is married in it.",
                "A TABLET PIECE, GOLD",
                "WIN FIGHTS AROUND THE WEDDING GREEN (%n/3).",
                "RETURN THE RIBBON TO THE BRIDE."));
        add(new Quest("s3_fair", 3, false, -1, "THE CHAMPION OF THE FAIR", "THE CRIER", "HARVEST FAIR",
                "The fair's crier is offering a purse to anyone brave enough to clear the roads around the fairground.",
                "100 GOLD",
                "WIN FIGHTS AROUND THE HARVEST FAIR (%n/4).",
                "CLAIM YOUR PURSE FROM THE CRIER."));
    }

    // ---------------------------------------------------------------- World 4: the Reckoning (StoryDirector, WORLD 4)
    static {
        // main
        add(new Quest("w4_road", 4, true, -1, "THE LAST ROAD", "ELSA", "BRACKENFORD",
                "The Hollow has opened in the north. All three factions have come to Brackenford for the end, and each of them wants the knight.",
                "300 GOLD",
                "HEAR OUT THE THREE CAMPS: VALE (NORTH), ANSEL (EAST), MAUD (WEST) (%n/3)."));
        add(new Quest("w4_altar", 4, true, -1, "THE ALTAR", "ELSA", "DRY RIVER",
                "The Hollow Chorus has gathered at the old altar in the Dry River, where the Beast once drank. Something is wrong there.",
                "DEPENDS ON YOUR CHOICE",
                "GO TO THE ALTAR IN THE DRY RIVER, SOUTH-EAST."));
        add(new Quest("w4_heart", 4, true, -1, "THE CONVERGENCE", "THE FACTION THAT TRUSTS YOU MOST", "DABBAH'S HOLLOW",
                "Whoever trusts you most waits at the Hollow's gate. Beyond it, the judge that has counted Brackenford's debts for generations.",
                "A LEGENDARY GIFT",
                "GO TO THE HOLLOW'S GATE, FAR NORTH. SPEAK TO WHO WAITS THERE.",
                "FACE DABBAH."));
        // side
        add(new Quest("w4_steel", 4, false, CONCORDQ(), "STEEL FOR THE BEAST", "CAPTAIN VALE", "THE NORTH ROAD",
                "The Concord siege line cannot move while the Hollow's beasts roam the roads. Captain Vale wants them thinned out.",
                "CRUSADER'S LONGSWORD, 250 GOLD",
                "DEFEAT ENEMIES IN WORLD 4 (%n/5).",
                "RETURN TO CAPTAIN VALE ON THE NORTH ROAD."));
        add(new Quest("w4_offering", 4, false, CHORUSQ(), "THE OFFERING", "BROTHER ANSEL", "GRANARY CLOISTER",
                "The last of the Chorus's seed, to be given back to the earth at the altar in the Dry River.",
                "DEPENDS ON YOUR CHOICE",
                "CARRY THE SEED-GRAIN TO THE ALTAR IN THE DRY RIVER."));
        add(new Quest("w4_fen", 4, false, KEPTQ(), "WHAT FEN SAW", "OLD MAUD", "KEPT GROVE",
                "The Kept cut the true story of Fen, the boy who was kind to the Beast, into three stones and hid them far apart.",
                "MARKED RECKONER'S RAIMENT, 250 GOLD",
                "READ THE KEPT'S STONES: FIELDS, BARROWS, CLOISTER (%n/3).",
                "RETURN TO OLD MAUD AT KEPT GROVE."));
    }

    private static int CONCORDQ() { return StoryState.CONCORD; }
    private static int CHORUSQ() { return StoryState.CHORUS; }
    private static int KEPTQ() { return StoryState.KEPT; }

    private static void add(Quest q) { ALL.add(q); }

    public static List<Quest> all() { return ALL; }

    public static Quest get(String id) {
        for (Quest q : ALL) if (q.id.equals(id)) return q;
        return null;
    }

    // ---------------------------------------------------------------- directions (main quests only)
    // where the story goes after a main quest is finished: shown as "NEXT: ..." when it completes, and in the journal
    public static String nextAfter(String id) {
        switch (id) {
            case "w1_ration": return "FIND IDA BY THE OLD CART, ON THE EAST SIDE OF THE BRACKENFORD SQUARE.";
            case "w1_salt": return "THE GRANARY CLOISTER. FOLLOW THE ROAD EAST OUT OF BRACKENFORD.";
            case "w1_seed": return "THE DRY RIVER, SOUTH-EAST OF BRACKENFORD, PAST THE BARREN FIELDS.";
            case "w1_water": return "THE BARROWS, FAR TO THE NORTH-EAST, UP THE VALLEY.";
            case "w1_graves": return "ASHWOOD, FAR TO THE NORTH-WEST, ACROSS THE VALLEY.";
            case "w1_warden": return "OLD MAUD AT KEPT GROVE, WEST OF BRACKENFORD ALONG THE WEST ROAD.";
            case "w1_kept": return "WORLD 2: THE PAST. FIND REEVE ALDOUS IN THE ELDEREMERE PLAZA.";
            case "w2_reeve": return "THE KEPT CIRCLE IN THE OLD WOOD, FAR WEST OF ELDEREMERE.";
            case "w2_druid": return "THE MINSTER & SCRIPTORIUM, EAST OF ELDEREMERE.";
            case "w2_minster": return "THE MARSH, SOUTH-EAST OF ELDEREMERE.";
            case "w2_marsh": return "THE BARON'S HOLD, NORTH-EAST OF ELDEREMERE.";
            case "w2_baron": return "THE FRACTURE, FAR SOUTH. THE EMBER GRATE HAS WOKEN.";
            case "w2_fracture": return "WORLD 3: THE HARVEST FAIR. FIND EDDA AT HER BREAD STALL.";
            case "w3_fair": return "THE WEDDING GREEN, WEST OF THE FAIR.";
            case "w3_wedding": return "THE WITCH-HUNTERS' CAMP ON THE WAR ROAD, EAST.";
            case "w3_warroad": return "THE PLAGUE VILLAGE, SOUTH-EAST.";
            case "w3_plague": return "FEN'S VILLAGE, NORTH OF THE FAIR. HURRY.";
            case "w3_fen": return "THE HATCHING HOLLOW, SOUTH OF THE FAIR.";
            case "w3_watcher": return "THE ASH-GATE IN THE HATCHING HOLLOW.";
            case "w3_hollow": return "WORLD 4: BRACKENFORD. FIND ELSA IN THE SQUARE.";
            case "w4_road": return "THE ALTAR IN THE DRY RIVER, SOUTH-EAST OF BRACKENFORD.";
            case "w4_altar": return "THE HOLLOW'S GATE, FAR TO THE NORTH. SOMEONE WILL BE WAITING.";
            case "w4_heart": return "IT IS OVER. FOR NOW. (ACT II / NEW GAME+ IS COMING.)";
            default: return null;
        }
    }

    // where the current step of a main quest takes place (the journal's WHERE line); null for side quests
    public static String whereNow(Quest q) {
        if (!q.main) return null;
        int s = StoryState.stage(q.id);
        switch (q.id) {
            case "w1_ration": return "BRACKENFORD SQUARE (WHERE YOU START)";
            case "w1_salt": return s >= 2 ? "BRACKENFORD SQUARE: IDA" : "THE BARREN FIELDS, SOUTH OF BRACKENFORD";
            case "w1_seed": return s >= 2 ? "BRACKENFORD, BY THE DRY WELL" : "THE GRANARY CLOISTER, EAST OF BRACKENFORD";
            case "w1_water": return "THE DRY RIVER, SOUTH-EAST OF BRACKENFORD";
            case "w1_graves": return "THE BARROWS, NORTH-EAST";
            case "w1_warden": return "ASHWOOD, NORTH-WEST";
            case "w1_kept": return s >= 1 ? "THE STANDING STONE, WEST OF BRACKENFORD" : "KEPT GROVE, WEST OF BRACKENFORD";
            case "w2_reeve": return "THE WOODCUTTERS' CLEARING, WEST OF ELDEREMERE";
            case "w2_druid": return s >= 2 ? "THE STANDING STONES IN THE OLD WOOD: ROWAN" : "THE OLD WOOD, FAR WEST";
            case "w2_minster": return "THE SCRIPTORIUM, EAST OF ELDEREMERE";
            case "w2_marsh": return "THE MARSH, SOUTH-EAST OF ELDEREMERE";
            case "w2_baron": return "THE BARON'S HOLD, NORTH-EAST";
            case "w2_fracture": return "THE EMBER GRATE IN THE FRACTURE, FAR SOUTH";
            case "w3_fair": return s >= 1 ? "FEN'S PASTURE, SOUTH-WEST" : "THE HARVEST FAIR: EDDA'S STALL";
            case "w3_wedding": return "THE WEDDING GREEN, WEST";
            case "w3_warroad": return "THE WAR ROAD CAMP, EAST";
            case "w3_plague": return "THE PLAGUE VILLAGE, SOUTH-EAST";
            case "w3_fen": return "THE NAILED GATE OF FEN'S VILLAGE, NORTH";
            case "w3_watcher": return "THE HATCHING HOLLOW, SOUTH";
            case "w3_hollow": return "THE ASH-GATE IN THE HATCHING HOLLOW";
            case "w4_road": return "BRACKENFORD: NORTH ROAD, GRANARY CLOISTER, KEPT GROVE";
            case "w4_altar": return "THE DRY RIVER, SOUTH-EAST OF BRACKENFORD";
            case "w4_heart": return "THE HOLLOW'S GATE, FAR NORTH";
            default: return null;
        }
    }

    // the counter shown in an objective's "%n"
    public static String progress(Quest q, String objective) {
        if (!objective.contains("%n")) return objective;
        String counter;
        switch (q.id) {
            case "w1_salt": counter = "w1_salt_kills"; break;
            case "w1_graves": counter = "w1_graves_kills"; break;
            case "s1_bury": counter = "s1_bury_tokens"; break;
            case "w2_druid": counter = "w2_druid_kills"; break;
            case "s2_tax": counter = "s2_tax_kills"; break;
            case "s2_boars": counter = "s2_boar_kills"; break;
            case "w3_warroad": counter = "w3_road_kills"; break;
            case "w3_plague": counter = "w3_plague_kills"; break;
            case "s3_ribbon": counter = "s3_ribbon_kills"; break;
            case "s3_fair": counter = "s3_fair_kills"; break;
            case "w4_road": counter = "w4_camps"; break;
            case "w4_steel": counter = "w4_steel_kills"; break;
            case "w4_fen": counter = "w4_fen_stones"; break;
            default: counter = "s1_names_read"; break;
        }
        return objective.replace("%n", String.valueOf(StoryState.count(counter)));
    }
}