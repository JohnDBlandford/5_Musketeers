package Game;

import BattleSystem.Balance;
import BattleSystem.BattleUI;
import Encounters.EnemyFactory;
import Engine.GraphicsHandler;
import Level.Player;
import NPCs.Enemy;

import java.awt.Color;

// PLAY TEST: the "PLAY TEST" option on the title screen. Its own short run through all four worlds, kept apart from the
// main game: it has its own quests (shown in a box under the gold, not in the journal), and it never touches the story,
// the quest log or the save. The main story is still there in a play test, it just isn't needed.
//
//   every world:  THE HUNT (win 3 fights)  ->  the world's boss finds you outside town  ->  a portal to the next world
//   bosses:       World 1 the Famine Warden, World 2 the Baron of the Cleared Wood, World 3 the Watcher in the Ash,
//                 World 4 Dabbah (then the win screen)
//
// To keep up with the bosses the knight is raised to each world's level when he arrives and to the boss's level when the
// boss is coming (catchUp: real level-ups), wins pay more XP and gold, and fights come more often.
//
// PlayLevelScreen makes one when ON is true and calls it (search for "PLAY TEST"):
//   bossFor(map)     before a random encounter: the boss, if it is coming (else null)
//   onBattleEnd(...) after every fight
//   update()         every frame: the name of a map to travel to (through the portal), or null
//   arrived(player)  after the travel
//   won()            Dabbah has fallen: show the win screen
//   draw(gh)         the play test box
public final class PlayTest {
    // set by the title screen: true = PLAY TEST, false = a normal game
    public static boolean ON = false;

    // BALANCE: play test only
    public static final float XP_MULT = 3f;       // BALANCE: every win pays 3x XP
    public static final float GOLD_MULT = 2f;     // BALANCE: and 2x gold
    public static final int GRACE_STEPS = 12;     // BALANCE: steps between fights (30 in a normal game)
    public static final int HUNT_WINS = 3;        // BALANCE: fights to win in each world before its boss comes
    public static final int[] ARRIVE_LEVEL = { 0, 1, 14, 32, 52 };   // BALANCE: the knight's level on arriving in each world
    public static final int[] BOSS_LEVEL = { 0, 12, 30, 50, 68 };    // BALANCE: and when its boss is coming

    private static final String[] BOSS = { "", "famine warden", "baron", "watcher", "dabbah" };
    private static final String[] BOSS_NAME = { "", "THE FAMINE WARDEN", "THE BARON OF THE CLEARED WOOD", "THE WATCHER IN THE ASH", "DABBAH" };
    private static final String[] NEXT_MAP = { "", "world2_map", "world3_map", "world4_map", "" };

    private int world = 1, wins;
    private boolean bossComing, won;
    private int portalTimer = -1;      // frames until the portal takes the knight (-1 = no portal open)
    private String message = "";
    private int messageTimer;

    // ---------------------------------------------------------------- the battle

    // the boss, if it is coming in this world (the fight starts instead of a random one)
    public Enemy bossFor(String map) {
        if (!bossComing || worldOf(map) != world) return null;
        return EnemyFactory.boss(BOSS[world]);
    }

    // a fight has ended. boss = it was the play test's boss. goldBefore / xpBefore = the knight's gold and lifetime XP
    // when it began (for the play test's XP and gold bonus)
    public void onBattleEnd(Player p, boolean victory, boolean boss, String map, int goldBefore, long xpBefore) {
        if (!victory) {
            if (boss) say(BOSS_NAME[world] + " WILL FIND YOU AGAIN.");
            return;
        }
        int gold = PlayerData.getCurrency() - goldBefore;
        if (gold > 0) PlayerData.addCurrency(Math.round(gold * (GOLD_MULT - 1)));
        long xp = totalXp(p) - xpBefore;
        if (xp > 0) p.addXP((int) Math.min(Integer.MAX_VALUE, Math.round(xp * (XP_MULT - 1))));
        if (boss) {
            bossComing = false;
            if (world >= 4) { won = true; return; }
            say(BOSS_NAME[world] + " FALLS. A PORTAL TEARS OPEN...");
            portalTimer = 150;
            return;
        }
        if (bossComing || worldOf(map) != world) return;
        wins++;
        if (wins >= HUNT_WINS) {
            bossComing = true;
            catchUp(p, BOSS_LEVEL[world]);
            say(BOSS_NAME[world] + " IS HUNTING YOU. LV " + p.getLevel());
        } else say("FIGHTS WON " + wins + "/" + HUNT_WINS);
    }

    // ---------------------------------------------------------------- every frame

    // the map to travel to this frame (the portal has finished opening), or null
    public String update() {
        if (messageTimer > 0) messageTimer--;
        if (portalTimer > 0 && --portalTimer == 0) {
            portalTimer = -1;
            return NEXT_MAP[world];
        }
        return null;
    }

    // through the portal: the next world's hunt begins
    public void arrived(Player p) {
        world++;
        wins = 0;
        catchUp(p, ARRIVE_LEVEL[world]);
        say("WORLD " + world + ". LV " + p.getLevel());
    }

    public boolean won() { return won; }

    // ---------------------------------------------------------------- drawing: the play test box, under the gold

    public void draw(GraphicsHandler gh) {
        String goal = portalTimer > 0 ? "STEP THROUGH THE PORTAL..."
                : bossComing ? "LEAVE TOWN: " + BOSS_NAME[world] + " WILL FIND YOU"
                : "WIN FIGHTS " + wins + "/" + HUNT_WINS;
        String head = "PLAY TEST - WORLD " + world;
        int w = Math.max(BattleUI.textW(head, 1), BattleUI.textW(goal, 1)) + 20;
        gh.drawFilledRectangle(8, 64, w, messageTimer > 0 ? 54 : 38, new Color(10, 6, 8, 200));
        gh.drawRectangle(8, 64, w, messageTimer > 0 ? 54 : 38, new Color(150, 30, 30), 1);
        BattleUI.text(gh, head, 18, 70, 1, new Color(240, 90, 70));
        BattleUI.text(gh, goal, 18, 86, 1, Color.WHITE);
        if (messageTimer > 0) BattleUI.text(gh, message, 18, 102, 1, new Color(255, 214, 90));
    }

    // ---------------------------------------------------------------- helpers

    private void say(String text) {
        message = text;
        messageTimer = 240;
    }

    // raises the knight to at least this level (real level-ups: stats, HP and the pets' XP all go up as normal)
    public static void catchUp(Player p, int level) {
        int guard = 0;
        while (p.getLevel() < Math.min(level, Balance.MAX_LEVEL) && p.getXpToNextLevel() > 0 && guard++ < 200)
            p.addXP(Math.max(1, p.getXpToNextLevel() - p.getCurrentXP()));
    }

    // the knight's XP over his whole life (to see how much a battle gave)
    public static long totalXp(Player p) {
        long t = p.getCurrentXP();
        for (int l = 1; l < p.getLevel(); l++) t += (long) Balance.xpToNextLevel(l);
        return t;
    }

    // the world a map belongs to (1-4)
    public static int worldOf(String map) {
        if (map == null) return 1;
        String m = map.toLowerCase();
        return m.startsWith("world4") ? 4 : m.startsWith("world3") ? 3 : m.startsWith("world2") ? 2 : 1;
    }
}