package Story;

import BattleSystem.Balance;
import BattleSystem.BattleUI;
import Encounters.EnemyFactory;
import Engine.GraphicsHandler;
import Engine.Key;
import Engine.KeyLocker;
import Engine.Keyboard;
import Engine.ScreenManager;
import Item.Item;
import Level.Player;
import NPCs.Enemy;
import Story.NPCArt.Look;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// STORY: the whole story: World 1 first, then WORLD 2 and WORLD 3 (search for those), then WORLD 4 at the end. Every conversation, every choice and what it changes, every quest step, the tablet pieces, and
// the little notices at the top of the screen ("NEW QUEST", "+1 KEPT GROVE", "TABLET PIECE 3/6").
//
// PlayLevelScreen owns one and calls it:
//   updateOverlays(canOpenLog)   every frame first; true = a conversation / the quest log (Q) / a tablet is open, so the
//                                world stays frozen
//   openStoryDialogue(id)        a story character was talked to
//   onPlaceEntered(name)         the knight walked into a named place
//   onVictory(enemy, place)      a battle was won (kill counts)
//   onStoryBattleEnd(tag, won)   a fight the story started has ended
//   drawToasts / drawOverlays    after the map is drawn
//
// The World 1 quests (see Quest.java and the Quest & Travel Plan doc): 7 main quests in order, 4 side quests, the World 1
// tablet "The Sentence" in 6 pieces (piece 5, the keystone, is the Famine Warden's).
public final class StoryDirector {
    // the director of the running game (story characters ask it for their quest markers, the portal asks it if it may open)
    static StoryDirector current;

    // the standing stone west of Brackenford (the World 2 portal) only wakes once Old Maud has spoken. false = always open
    public static boolean LOCK_WORLD2_PORTAL = true;
    // the ember grate in The Fracture (World 2 -> 3) wakes once the Baron has fallen. false = always open
    public static boolean LOCK_WORLD3_PORTAL = true;
    // the ash-gate in the Hatching Hollow (World 3 -> 4) wakes once the Watcher has fallen. false = always open
    public static boolean LOCK_WORLD4_PORTAL = true;

    // the named places of World 4 (Locations.NamedLocations): walking into any of them unlocks World 4 on the world map
    private static final String[] W4_PLACES = { "Ashen Brackenford", "Concord Siege Camp", "The Last Grove", "Chorus Cloister",
            "The Altar", "Burnt Barrows", "Salted Fields", "Cinder Wood", "The Hollow's Gate" };

    private final StoryHost host;
    private final DialogueBox box = new DialogueBox();
    private final QuestLogScreen log = new QuestLogScreen();
    private final TabletScreen tablet = new TabletScreen();
    private final KeyLocker keys = new KeyLocker();
    private final Random rng = new Random();

    // what happens when the conversation closes
    private Enemy pendingEnemy;
    private boolean pendingBoss;
    private String pendingTag;
    private int pendingTablet;     // a world whose tablet was just completed (0 = none)

    private static final class Toast {
        final String text;
        final Color color;
        final int life;   // frames it stays up
        int t;
        Toast(String text, Color color, int life) { this.text = text; this.color = color; this.life = life; }
    }
    private final List<Toast> toasts = new ArrayList<>();

    private static final Color C_NEXT = new Color(240, 110, 100);
    private static final Color C_QUEST = new Color(255, 210, 58), C_DONE = new Color(150, 220, 150), C_PIECE = new Color(230, 200, 140);
    private static final Color[] C_FACTION = { new Color(220, 210, 180), new Color(220, 70, 70), new Color(130, 200, 120) };

    public StoryDirector(StoryHost host) {
        this.host = host;
        current = this;
        keys.lockKey(Key.Q);
        keys.lockKey(Key.ESC);
    }

    // ================================================================= every frame

    // runs the open overlay (conversation, tablet, quest log). Q opens the quest log when the knight is free to move.
    public boolean updateOverlays(boolean canOpenLog) {
        for (Toast t : toasts) t.t++;
        toasts.removeIf(t -> t.t > t.life);
        if (tablet.isOpen()) {
            if (!tablet.update()) afterOverlay();
            return true;
        }
        if (box.isOpen()) {
            box.update();
            return true;
        }
        if (log.isOpen()) {
            int view = log.update();
            if (view > 0) { tablet.open(view, false); return true; }   // ENTER on a tablet in the log
            if (!log.isOpen()) afterOverlay();
            return true;
        }
        if (Keyboard.isKeyUp(Key.Q)) keys.unlockKey(Key.Q);
        if (canOpenLog && Keyboard.isKeyDown(Key.Q) && !keys.isKeyLocked(Key.Q)) {
            keys.lockKey(Key.Q);
            host.getStoryPlayer().lock();
            log.open();
            return true;
        }
        return false;
    }

    public boolean isBusy() { return tablet.isOpen() || box.isOpen() || log.isOpen(); }

    // a conversation / tablet / the log has closed: start the fight it asked for, show the finished tablet, or free the knight
    private void afterOverlay() {
        if (box.isOpen() || tablet.isOpen() || log.isOpen()) return;
        if (pendingEnemy != null) {
            Enemy e = pendingEnemy;
            pendingEnemy = null;
            host.startStoryBattle(e, pendingBoss, pendingTag);
            return;
        }
        if (pendingTablet > 0) {
            int w = pendingTablet;
            pendingTablet = 0;
            tablet.open(w, true);
            return;
        }
        if (log.wasOpen()) keys.lockKey(Key.Q);   // the Q that closed the log must not reopen it
        host.getStoryPlayer().unlock();
    }

    public void drawToasts(GraphicsHandler gh) {
        int W = ScreenManager.getScreenWidth(), y = 132;
        for (Toast t : toasts) {
            int a = Math.min(255, Math.min(t.t * 12, (t.life - t.t) * 6));
            if (a <= 0) continue;
            List<String> lines = BattleUI.wrap(t.text, Math.max(20, (W - 80) / 12));
            int w = 0;
            for (String l : lines) w = Math.max(w, BattleUI.textW(l, 2));
            w += 30;
            int x = W / 2 - w / 2, h = 12 + lines.size() * 20;
            Color c = new Color(t.color.getRed(), t.color.getGreen(), t.color.getBlue(), a);
            gh.drawFilledRectangle(x, y, w, h, new Color(14, 10, 12, a * 200 / 255));
            gh.drawRectangle(x, y, w, h, c, 1);
            for (int i = 0; i < lines.size(); i++) BattleUI.textCenter(gh, lines.get(i), W / 2, y + 8 + i * 20, 2, c);
            y += h + 6;
        }
    }

    public void drawOverlays(GraphicsHandler gh) {
        if (log.isOpen()) log.draw(gh);
        if (box.isOpen()) box.draw(gh);
        if (tablet.isOpen()) tablet.draw(gh);
    }

    private void toast(String text, Color c) { toasts.add(new Toast(text, c, 200)); }

    // a long notice (about 7 seconds) for where to go next
    private void toastLong(String text, Color c) { toasts.add(new Toast(text, c, 420)); }

    // ================================================================= quest helpers

    private void start(String id) {
        if (StoryState.started(id)) return;
        StoryState.setStage(id, 0);
        Quest q = Quest.get(id);
        toast((q.main ? "NEW QUEST: " : "SIDE QUEST: ") + q.title, C_QUEST);
    }

    private void stage(String id, int s) {
        StoryState.setStage(id, s);
        Quest q = Quest.get(id);
        if (q != null && s < q.objectives.length) toast(Quest.progress(q, q.objectives[s]), new Color(220, 214, 196));
    }

    private void complete(String id) {
        if (StoryState.done(id)) return;
        StoryState.setStage(id, StoryState.DONE);
        Quest q = Quest.get(id);
        toast("QUEST COMPLETE: " + q.title, C_DONE);
        Player p = host.getStoryPlayer();
        int xp = (int) Math.max(5, Balance.xpToNextLevel(p.getLevel()) * (q.main ? 0.6 : 0.35));
        p.addXP(xp);
        toast("+" + xp + " EXP", C_DONE);
        gearXp(xp);   // GEAR XP: equipped gear gets the quest's XP too, like the knight
        // a main quest is done: where the story goes next (also shown in the journal)
        String next = Quest.nextAfter(id);
        if (next != null) toastLong("NEXT: " + next, C_NEXT);
    }

    // GEAR XP: every equipped item gains the same XP as the knight (they share his curve, see ItemStats)
    private void gearXp(int xp) {
        inventory.Inventory inv = host.getInventory();
        if (inv == null || xp <= 0) return;
        for (inventory.Inventory.EquipSlot slot : inventory.Inventory.EquipSlot.values()) {
            Item it = inv.getEquippedItem(slot);
            if (it != null && !it.getItemStats().isMaxLvl() && it.getItemStats().addXp(xp) > 0)
                toast(BattleUI.prettyName(it.getItemName()).toUpperCase() + " GREW TO LV " + it.getItemStats().getLvl(), C_DONE);
        }
    }

    private void gold(int n) {
        host.getStoryPlayer().addGold(n);
        toast("+" + n + " GOLD", C_QUEST);
    }

    // gives an item by its class name (the item packages differ, so each likely one is tried)
    private void item(String simpleName, String shownName) {
        String[] pkgs = { "Item.Sword.World1.", "Item.Sword.World2.", "Item.Sword.World3.", "Item.Sword.World4.", "Item.Sword.",
                "Item.Shield.World1.", "Item.Shield.World2.", "Item.Shield.World3.", "Item.Shield.World4.", "Item.Shield.",
                "Item.RangedWeapon.World1.", "Item.RangedWeapon.World2.", "Item.RangedWeapon.World3.", "Item.RangedWeapon.World4.",
                "Item.RangedWeapon.", "Item.Armor.World1.", "Item.Armor.World2.", "Item.Armor.World3.", "Item.Armor.World4.", "Item.Armor." };
        for (String p : pkgs) {
            try {
                Item it = Class.forName(p + simpleName).asSubclass(Item.class)
                        .getConstructor(GameObject.SpriteSheet.class).newInstance((Object) null);
                host.getInventory().addItem(it);
                toast("RECEIVED " + shownName, C_QUEST);
                return;
            } catch (ReflectiveOperationException | ClassCastException | LinkageError ignored) { }
        }
        System.err.println("Story: no item class named " + simpleName);
    }

    private void standing(int faction, int delta) {
        StoryState.shift(faction, delta);
        toast((delta > 0 ? "+" : "") + delta + " " + StoryState.FACTIONS[faction], C_FACTION[faction]);
    }

    private void choice(String line) { StoryState.logChoice(line); }

    private void piece(int world, int index) {
        if (!StoryState.givePiece(world, index)) return;
        toast((index == StoryState.KEYSTONE ? "THE KEYSTONE! " : "TABLET PIECE FOUND ") + StoryState.pieceCount(world) + "/6", C_PIECE);
        if (StoryState.tabletComplete(world)) pendingTablet = world;
    }

    private void fight(Enemy e, boolean boss, String tag) {
        pendingEnemy = e;
        pendingBoss = boss;
        pendingTag = tag;
    }

    private void show(Dialogue d) {
        host.getStoryPlayer().lock();
        d.onEnd(this::afterOverlay);
        box.open(d);
    }

    private static Dialogue talk(String who, Look look) { return new Dialogue(who, look); }

    private static Dialogue narration() { return new Dialogue("", null); }

    // ================================================================= events from the game

    public void onPlaceEntered(String place) {
        for (String w4 : W4_PLACES) if (w4.equals(place)) unlockWorld4();   // STORY: World 4 is reached
        w23OnPlaceEntered(place);   // STORY: Worlds 2 and 3
        switch (place) {
            case "Barren Fields": if (StoryState.at("w1_salt", 0)) stage("w1_salt", 1); break;
            case "Dry River": if (StoryState.at("w1_water", 0)) stage("w1_water", 1); break;
            case "Barrows": if (StoryState.at("w1_graves", 0)) stage("w1_graves", 1); break;
            case "Ashwood": if (StoryState.at("w1_warden", 0)) stage("w1_warden", 1); break;
            default: break;
        }
    }

    // a battle was won on a map (World 4 counts its kills by map; PlayLevelScreen passes currentMapName)
    public void onVictory(String enemy, String place, String map) {
        onVictory(enemy, place);
        w23OnVictory(enemy, place);   // STORY: Worlds 2 and 3 (counted by place)
        w4OnVictory(map);
    }

    // a battle was won. enemy = its name, place = the named place it was fought in (or null)
    public void onVictory(String enemy, String place) {
        String e = enemy == null ? "" : enemy.toUpperCase();
        if (e.equals("STARVING WRETCH")) {
            if (StoryState.at("w1_salt", 1) && "Barren Fields".equals(place)) {
                int n = StoryState.add("w1_salt_kills", 1);
                if (n >= 3) {
                    stage("w1_salt", 2);
                    piece(1, 0);
                    show(narration()
                            .narrate("AMONG THE LAST WRETCH'S RAGS: A WEDDING RING, ENGRAVED 'T + I'.")
                            .narrate("AND, TIED TO THE SAME STRING, A PIECE OF CARVED STONE.")
                            .as("KNIGHT", Look.KNIGHT).say("...Tomas."));
                } else toast("STARVING WRETCHES " + n + "/3", new Color(220, 214, 196));
            }
            if (StoryState.at("s1_bury", 0)) {
                int n = StoryState.add("s1_bury_tokens", 1);
                toast("WRETCH TOKENS " + Math.min(n, 5) + "/5", new Color(220, 214, 196));
                if (n >= 5) stage("s1_bury", 1);
            }
        }
        if (StoryState.at("w1_graves", 1) && "Barrows".equals(place)) {
            int n = StoryState.add("w1_graves_kills", 1);
            if (n >= 3) stage("w1_graves", 2);
            else toast("RECKONERS DRIVEN OFF " + n + "/3", new Color(220, 214, 196));
        }
    }

    // a fight the story started has ended
    public void onStoryBattleEnd(String tag, boolean won) {
        if (tag == null) return;
        if (tag.startsWith("w4_")) { w4OnBattleEnd(tag, won); return; }   // STORY: World 4
        if (tag.startsWith("w2_") || tag.startsWith("w3_")) { w23OnBattleEnd(tag, won); return; }   // STORY: Worlds 2 and 3
        if (tag.equals("w1_seed_cellar")) {
            if (!won) return;
            StoryState.setStage("w1_seed", 2);
            StoryState.set("wren_dead");
            show(narration().narrate("THE ZEALOT FALLS AMONG THE GRAIN SACKS. YOU TAKE ONE AND RUN.")
                    .run(() -> toast(Quest.get("w1_seed").objectives[2], new Color(220, 214, 196))));
        }
        if (tag.equals("w1_warden") && won) wardenFalls();
    }

    // may the story portal in this world open? (KeptPortalScript) 1 = the standing stone, 2 = the ember grate, 3 = the ash-gate.
    // The PLAY TEST run opens its own portals, so the story never holds it back.
    static boolean portalOpen(int world) {
        if (Game.PlayTest.ON) return true;
        switch (world) {
            case 2: return !LOCK_WORLD3_PORTAL || StoryState.done("w2_baron");
            case 3: return !LOCK_WORLD4_PORTAL || StoryState.done("w3_watcher");
            default: return !LOCK_WORLD2_PORTAL || StoryState.stage("w1_kept") >= 1;
        }
    }

    static boolean portalOpen() { return portalOpen(1); }

    // the knight stepped through a story portal (it finishes that world's last quest)
    static void onPortalUsed(int world) {
        if (current == null) return;
        if (world == 1 && StoryState.at("w1_kept", 1)) current.complete("w1_kept");
        if (world == 2 && StoryState.active("w2_fracture")) current.complete("w2_fracture");
        if (world == 3) {
            if (StoryState.active("w3_hollow")) current.complete("w3_hollow");
            current.unlockWorld4();
        }
    }

    static void onPortalUsed() { onPortalUsed(1); }

    // WORLD 4 is open (the knight has reached it): the world map shows its tab and the Hollow as OPEN, and its places can be
    // travelled to. Saved with the story.
    public static boolean world4Unlocked() { return StoryState.flag("w4_unlocked"); }

    private void unlockWorld4() {
        if (StoryState.flag("w4_unlocked")) return;
        StoryState.set("w4_unlocked");
        toastLong("WORLD 4 UNLOCKED: DABBAH'S HOLLOW IS OPEN. FAST TRAVEL THERE FROM THE WORLD MAP (M).", C_NEXT);
    }

    // ================================================================= quest markers over heads

    // the marker over a story character: '!' (has a new quest) or '?' (part of a quest you are on) followed by that quest's
    // id, e.g. "!w1_ration". StoryNPC colours it RED for a main quest and BLUE for a side quest. null = no marker.
    static String markerFor(String id) {
        if (id.startsWith("w4_")) return w4Marker(id);   // STORY: World 4
        if (id.startsWith("w2_") || id.startsWith("w3_")) return w23Marker(id);   // STORY: Worlds 2 and 3
        switch (id) {
            case "wren": return !StoryState.started("w1_ration") ? "!w1_ration" : StoryState.at("w1_ration", 1) ? "?w1_ration" : null;
            case "hester": return StoryState.at("w1_ration", 0) ? "?w1_ration" : StoryState.at("w1_seed", 2) ? "?w1_seed" : null;
            case "ida": return StoryState.done("w1_ration") && !StoryState.started("w1_salt") ? "!w1_salt" : StoryState.at("w1_salt", 2) ? "?w1_salt" : null;
            case "ansel": return StoryState.at("w1_seed", 0) || StoryState.at("w1_seed", 1) ? "?w1_seed" : StoryState.at("s1_tithe", 0) ? "?s1_tithe" : null;
            case "mirel": return !StoryState.started("s1_tithe") ? "!s1_tithe" : null;
            case "joss": return StoryState.at("s1_tithe", 0) && !StoryState.flag("w1_tithe_decided") ? "?s1_tithe" : null;
            case "vale": return !StoryState.started("s1_recruit") ? "!s1_recruit" : null;
            case "bess": return StoryState.at("s1_recruit", 1) ? "?s1_recruit" : null;
            case "elsa": return !StoryState.started("s1_bury") ? "!s1_bury" : StoryState.at("s1_bury", 1) ? "?s1_bury" : null;
            case "maud": return StoryState.at("w1_kept", 0) ? "?w1_kept" : null;
            case "hale": return StoryState.at("w1_graves", 2) ? "?w1_graves" : null;
            case "warden": return StoryState.at("w1_warden", 1) ? "?w1_warden" : null;
            case "mark": return StoryState.at("w1_water", 1) ? "?w1_water" : null;
            case "mound": return StoryState.at("w1_graves", 3) ? "?w1_graves" : null;
            case "wall": return !StoryState.started("s1_names") ? "!s1_names" : !StoryState.done("s1_names") ? "?s1_names" : null;
            case "cache": return !StoryState.hasPiece(1, 4) ? "?w1_tablet" : null;
            default: return null;
        }
    }

    // ================================================================= conversations

    public void openStoryDialogue(String id) {
        Dialogue d;
        if (id.startsWith("w4_")) { show(w4Open(id)); return; }   // STORY: World 4
        if (id.startsWith("w2_") || id.startsWith("w3_")) { show(w23Open(id)); return; }   // STORY: Worlds 2 and 3
        switch (id) {
            case "wren": d = wren(); break;
            case "hester": d = hester(); break;
            case "ida": d = ida(); break;
            case "bess": d = bess(); break;
            case "joss": d = joss(); break;
            case "vale": d = vale(); break;
            case "ansel": d = ansel(); break;
            case "mirel": d = mirel(); break;
            case "maud": d = maud(); break;
            case "elsa": d = elsa(); break;
            case "hale": d = hale(); break;
            case "warden": d = warden(); break;
            case "grave": d = grave(); break;
            case "wall": d = wall(); break;
            case "mark": d = mark(); break;
            case "mound": d = mound(); break;
            case "cache": d = cache(); break;
            default: d = narration().narrate("..."); break;
        }
        show(d);
    }

    // ---- Wren, the girl in the square (THE LAST RATION)
    private Dialogue wren() {
        Dialogue d = talk("WREN", Look.WREN);
        if (!StoryState.started("w1_ration")) {
            return d.say("Sir knight? You walked through the square like you meant to stay. Nobody stays.")
                    .say("Ma says bread is a prayer now. This is our ration for the week.")
                    .say("Hester, by the well, hasn't eaten in four days. Ma would beat me if I gave it away.")
                    .say("But if YOU carried it... then it isn't me giving it. Is it?")
                    .choose("I'LL CARRY IT", () -> start("w1_ration"), b -> b.say("She's the one in grey. Please hurry."))
                    .choose("NOT NOW", null, b -> b.say("...She might not have four more days."));
        }
        if (StoryState.at("w1_ration", 0)) return d.say("Hester's the one in grey, by the well. Please hurry.");
        if (StoryState.at("w1_ration", 1)) {
            if (StoryState.flag("w1_ration_whole")) {
                d.say("She ate it? All of it?").say("Then... here. Half of mine. Ma won't know.")
                        .narrateThen("WREN PRESSES HALF A HARD LITTLE LOAF INTO YOUR HAND.", () -> StoryState.set("w1_wren_bread"));
            } else {
                d.say("Half is still something. Ma says something is the most anyone gets now.");
            }
            return d.run(() -> { complete("w1_ration"); item("RustedShortSword", "RUSTED SHORTSWORD"); gold(25); })
                    .say("Oh, and Ida keeps asking everyone about her husband. He went to the fields and didn't come home.")
                    .say("She's by the old cart. Maybe a knight could find him.");
        }
        if (StoryState.active("w1_seed")) {
            return d.say("Is that you, sir? Everything's so far away today.").say("The Chorus has grain. They'll give it. Won't they?");
        }
        return d.say("The preacher says we deserve the hunger.").say("I don't think I did anything.");
    }

    // ---- Hester, the widow by the well
    private Dialogue hester() {
        Dialogue d = talk("HESTER", Look.HESTER);
        if (StoryState.at("w1_ration", 0)) {
            return d.say("Is that... bread? Wren sent it? That child.")
                    .say("I can't take all of it. You've a long road. Can I?")
                    .choose("GIVE HER ALL OF IT", () -> { StoryState.set("w1_ration_whole"); choice("GAVE HESTER THE WHOLE RATION"); },
                            b -> b.say("All of it. God keep you, sir. Somebody should pray for that girl.")
                                    .run(() -> stage("w1_ration", 1)))
                    .choose("GIVE HER HALF", () -> { StoryState.set("w1_ration_half"); choice("GAVE HESTER HALF THE RATION"); },
                            b -> b.say("Half. Of course. Half is a kindness too, these days.").run(() -> stage("w1_ration", 1)));
        }
        if (StoryState.at("w1_seed", 2)) {
            d.say("You're too late, sir.").say("She went in the night. The fever took her quick, at least.");
            if (StoryState.flag("w1_wren_bread")) d.say("She'd saved her other half for you. Said the knight would need it more than she would.");
            else d.say("She kept asking if the knight came back. I told her you would.");
            return d.say("We buried her where she fell. By the well.")
                    .narrateThen("YOU GIVE HESTER THE GRAIN. SHE LOOKS AT IT FOR A LONG TIME.", () -> { complete("w1_seed"); gold(60); })
                    .say("She drew the river in the dirt, before the end. Over and over.")
                    .say("She said it didn't dry up. It went DOWN. Into the ground.")
                    .say("Find out what took it, sir. For her.")
                    .run(() -> start("w1_water"));
        }
        if (StoryState.flag("wren_dead")) return d.say("Follow the river, sir. South-east, past the fields.");
        if (StoryState.done("w1_ration")) return d.say("The well's been dry since spring. I come here anyway. Habit.");
        return d.say("Leave an old woman be, sir. I've nothing left to take.");
    }

    // ---- Ida, Tomas's wife (SALT IN THE FURROWS)
    private Dialogue ida() {
        Dialogue d = talk("IDA", Look.IDA);
        if (!StoryState.done("w1_ration")) return d.say("Not now. I'm waiting for Tomas. He'll be back by dark.");
        if (!StoryState.started("w1_salt")) {
            return d.say("You're the knight who helped Wren. Please.")
                    .say("My Tomas went to the Barren Fields to dig for roots. That was three days ago.")
                    .say("The hungry ones are out there. The Wretches. Please find him.")
                    .choose("I'LL FIND HIM", () -> start("w1_salt"), b -> b.say("South of the square. Bring him home."))
                    .choose("I CAN'T", null, b -> b.say("...No one can, anymore."));
        }
        if (StoryState.active("w1_salt") && StoryState.stage("w1_salt") < 2) return d.say("The fields are south of the square. Please.");
        if (StoryState.at("w1_salt", 2)) {
            return d.say("You're back. Did you... did you find him?")
                    .choose("TELL HER THE TRUTH", () -> { StoryState.set("w1_ida_truth"); choice("TOLD IDA HER HUSBAND HAD BECOME A WRETCH"); },
                            b -> b.narrate("YOU GIVE HER THE RING.")
                                    .say("He was one of them. The hungry ones. And you...")
                                    .say("...You did right. He'd have hated being that. He'd have hated it."))
                    .choose("SAY HE WENT SOUTH", () -> { StoryState.set("w1_ida_lie"); choice("TOLD IDA HER HUSBAND WENT SOUTH FOR WORK"); },
                            b -> b.say("South. Yes. He always said there was work in the south.")
                                    .say("He'll send for me. You'll see."))
                    .run(() -> { complete("w1_salt"); item("WarpedBucklerShield", "WARPED BUCKLER"); gold(40); })
                    .say("Sir... Wren took a fever last night. Bad.")
                    .say("The Hollow Chorus keeps seed grain in the cellars of the Granary Cloister, east along the road.")
                    .say("They won't open them for the likes of me. Maybe for a knight.")
                    .run(() -> start("w1_seed"));
        }
        if (StoryState.flag("w1_ida_truth")) return d.say("I buried his ring in the yard. It's something to visit.");
        return d.say("When he comes back I'll have the fire going. Every night, just in case.");
    }

    // ---- Brother Ansel of the Hollow Chorus (SEED FOR THE LAST WINTER, THE TITHE BASKET)
    private Dialogue ansel() {
        Dialogue d = talk("BROTHER ANSEL", Look.ANSEL);
        int h = StoryState.standing(StoryState.CHORUS);
        if (StoryState.at("s1_tithe", 0)) {
            d.say("The tithe. Sister Mirel sent you? Give it here.");
            if (StoryState.flag("w1_tithe_slipped"))
                d.say("...This basket is light, knight. The Chorus counts its bread.")
                        .run(() -> { standing(StoryState.CHORUS, -1); complete("s1_tithe"); gold(15); });
            else d.say("All of it. Good. The Chorus remembers those who carry.")
                    .run(() -> { standing(StoryState.CHORUS, 1); complete("s1_tithe"); gold(30); });
            if (!StoryState.active("w1_seed")) return d;
        }
        if (StoryState.at("w1_seed", 0)) {
            d.say(h >= 2 ? "Brother knight. The Chorus remembers your service." : "The hunger is a sermon, knight. Have you come to hear it?")
                    .say("Grain? For a fevered child? Everyone has a fevered child.")
                    .say("The seed in our cellars is for the LAST winter. When it comes, the faithful will eat. Kneel, and we will see.")
                    .choose("KNEEL AND ASK", () -> { standing(StoryState.CHORUS, 1); choice("KNELT TO THE HOLLOW CHORUS FOR GRAIN"); },
                            b -> b.say("Good. Humility first. The rite is about to begin. Wait through it.")
                                    .narrate("THE CHORUS SINGS FOR A LONG TIME. NOBODY SINGS ABOUT FOOD.")
                                    .run(() -> stage("w1_seed", 1)))
                    .choose("BREAK INTO THE CELLAR", () -> {
                                standing(StoryState.KEPT, 1);
                                standing(StoryState.CHORUS, -2);
                                choice("BROKE INTO THE CHORUS CELLAR");
                                fight(zealot(), false, "w1_seed_cellar");
                            },
                            b -> b.say("Then you are a thief, and the Chorus defends its altar."));
            return d;
        }
        if (StoryState.at("w1_seed", 1)) {
            return d.say("The rite is sung. The Chorus is merciful.")
                    .narrateThen("A ZEALOT DROPS A SMALL SACK OF SEED GRAIN AT YOUR FEET.", () -> {
                        StoryState.setStage("w1_seed", 2);
                        StoryState.set("wren_dead");
                        toast(Quest.get("w1_seed").objectives[2], new Color(220, 214, 196));
                    })
                    .say("Go quickly. Fevers do not wait for knights. Neither does the beast.");
        }
        if (h <= -2) return d.say("Thief. The Chorus remembers you too.");
        if (h >= 2) return d.say("Brother knight. When the last winter comes, there will be a place for you.");
        return d.say("The hunger is deserved, knight. Everything is deserved.");
    }

    // a Hollow Chorus Zealot at the knight's level (World 1's band), for the cellar
    private Enemy zealot() {
        Enemy z = new NPCs.World1.HollowChorusZealot(0, new Utils.Point(0, 0));
        int lvl = Balance.spawnLevel(1, Balance.Archetype.ELITE, host.getStoryPlayer().getLevel(), rng);
        return Balance.scale(z, Balance.Archetype.ELITE, lvl);
    }

    // ---- Sister Mirel collects the tithe in the square (THE TITHE BASKET)
    private Dialogue mirel() {
        Dialogue d = talk("SISTER MIREL", Look.MIREL);
        if (!StoryState.started("s1_tithe")) {
            return d.say("The rite needs bread, knight. The Chorus takes a tithe from every hearth that still has one.")
                    .say("Brother Ansel waits at the Granary Cloister. Carry the basket for me? I am needed here.")
                    .choose("CARRY IT", () -> start("s1_tithe"), b -> b.narrate("SHE HANDS YOU A BASKET OF SMALL, HARD LOAVES."))
                    .choose("NOT NOW", null, b -> b.say("The hungry will still be hungry later. So will the Chorus."));
        }
        if (StoryState.active("s1_tithe")) return d.say("Brother Ansel is at the Cloister, east along the road.");
        if (StoryState.flag("w1_tithe_slipped")) return d.say("Brother Ansel says the basket was light. I hope whoever ate it was hungry.");
        return d.say("The Chorus thanks you, knight.");
    }

    // ---- Joss, a starving father (the choice inside THE TITHE BASKET)
    private Dialogue joss() {
        Dialogue d = talk("JOSS", Look.JOSS);
        if (StoryState.at("s1_tithe", 0) && !StoryState.flag("w1_tithe_decided")) {
            return d.say("Is that bread? In a basket? For the Chorus?")
                    .say("My girls haven't eaten since... I don't remember since when.")
                    .choose("GIVE HIM A LOAF", () -> {
                                StoryState.set("w1_tithe_slipped");
                                StoryState.set("w1_tithe_decided");
                                standing(StoryState.KEPT, 1);
                                choice("GAVE A TITHE LOAF TO JOSS'S FAMILY");
                            },
                            b -> b.say("I... thank you. They'll never know it came from the Chorus. Good."))
                    .choose("KEEP WALKING", () -> { StoryState.set("w1_tithe_decided"); choice("KEPT THE TITHE BASKET WHOLE"); },
                            b -> b.say("No. Of course not. It's for the rite."));
        }
        if (StoryState.flag("w1_tithe_slipped")) return d.say("My girls ate today. First time this week. I won't forget it.");
        return d.say("Nothing to spare, knight. Nothing to sell either.");
    }

    // ---- Captain Vale of the Concord (RECRUITING THE HUNGRY)
    private Dialogue vale() {
        Dialogue d = talk("CAPTAIN VALE", Look.VALE);
        if (!StoryState.started("s1_recruit")) {
            return d.say("A knight! The Concord could use steel like yours.")
                    .say("We march against the Beast. A loaf of bread for every boy who signs on. They eat, the Beast dies. Fair trade.")
                    .say("Help me fill the ranks. The mothers listen to a knight.")
                    .choose("HELP HIM RECRUIT", () -> {
                                StoryState.setStage("s1_recruit", 0);
                                StoryState.set("w1_vale_helped");
                                standing(StoryState.CONCORD, 1);
                                choice("HELPED CAPTAIN VALE RECRUIT BOYS FOR BREAD");
                            },
                            b -> b.say("Good man. Three signed today. Here, your share.")
                                    .run(() -> { complete("s1_recruit"); gold(60); }))
                    .choose("WARN THE MOTHERS", () -> {
                                start("s1_recruit");
                                StoryState.setStage("s1_recruit", 1);
                                choice("WENT TO WARN THE MOTHERS ABOUT THE RECRUITER");
                            },
                            b -> b.say("Suit yourself, knight. The Beast won't kill itself."))
                    .choose("NOT NOW", null, b -> b.say("The offer stands. So does the Beast."));
        }
        if (StoryState.at("s1_recruit", 1)) return d.say("Seen any likely lads?");
        if (StoryState.flag("w1_vale_warned")) return d.say("Somebody's been talking to the mothers. Half my recruits vanished overnight.");
        int c = StoryState.standing(StoryState.CONCORD);
        return d.say(c >= 2 ? "Knight! The Concord won't forget you. When we march on the Hollow, you'll ride in front."
                : "The Beast burns hotter every year. Only the Concord stands against it.");
    }

    // ---- Bess, a mother in the square
    private Dialogue bess() {
        Dialogue d = talk("BESS", Look.BESS);
        if (StoryState.at("s1_recruit", 1)) {
            return d.say("Vale's bread? For my Tam? He's twelve.")
                    .say("...Thank you, sir. I'll keep him home. I'll tell the others.")
                    .run(() -> {
                        StoryState.set("w1_vale_warned");
                        standing(StoryState.KEPT, 1);
                        standing(StoryState.CONCORD, -1);
                        complete("s1_recruit");
                    });
        }
        if (StoryState.flag("w1_vale_warned")) return d.say("Tam's home. Hungry, but home.");
        if (StoryState.flag("w1_vale_helped")) return d.say("They took Tam yesterday. For one loaf. You were standing right there.");
        return d.say("Have you seen the recruiters? They took Mary's boy for one loaf of bread.");
    }

    // ---- Elsa of the Kept, in the Barren Fields (BURY THE WRETCHES)
    private Dialogue elsa() {
        Dialogue d = talk("ELSA", Look.ELSA);
        if (!StoryState.started("s1_bury")) {
            return d.say("Those things you've been killing, knight. The Wretches. They were farmers. Neighbours.")
                    .say("Bring me something from each one. A button, a ring, a thread. I'll give them graves.")
                    .choose("I WILL", () -> start("s1_bury"), b -> b.say("Five will do. Five is a start."))
                    .choose("NOT NOW", null, b -> b.say("They'll wait. They've nowhere else to be."));
        }
        if (StoryState.at("s1_bury", 0)) return d.say("Tokens: " + Math.min(5, StoryState.count("s1_bury_tokens")) + " of 5. Bring them when you have them.");
        if (StoryState.at("s1_bury", 1)) {
            return d.narrate("YOU GIVE HER FIVE SMALL THINGS: A BUTTON, A RING, A RIBBON, A WOODEN SPOON, A CHILD'S TOOTH.")
                    .say("They're people again. Here, at least.")
                    .run(() -> { standing(StoryState.KEPT, 1); choice("BURIED THE STARVING WRETCHES"); complete("s1_bury"); gold(60); });
        }
        return d.say("The graves are the only thing growing in these fields.");
    }

    // ---- Hale, a wounded Reckoner at the Barrows (GRAVES THAT WALK)
    private Dialogue hale() {
        Dialogue d = talk("HALE", Look.HALE);
        if (StoryState.at("w1_graves", 2)) {
            return d.say("Don't. I'm done fighting. Look at me.")
                    .say("You're hunting the beast? Fool. We don't serve the beast. We serve the Warden.")
                    .say("He takes the last of every harvest and says the beast is owed. Lives in Ashwood with his baskets.")
                    .say("There's something in the oldest mound. Glows at night. We don't go near it.")
                    .run(() -> stage("w1_graves", 3));
        }
        return d.say("Leave me to the graves, knight. I'll be in one soon enough.");
    }

    // ---- the Famine Warden in Ashwood (THE FAMINE WARDEN)
    private Dialogue warden() {
        Dialogue d = talk("THE FAMINE WARDEN", Look.WARDEN);
        if (!StoryState.at("w1_warden", 1)) return d.say("Not your harvest yet, knight. Come back hungrier.");
        return d.say("Another mouth.")
                .say("I take what is owed, knight. The last of every harvest. The beast in the river is owed, and I am its basket.")
                .choose("THEN TAKE IT FROM ME", () -> fight(EnemyFactory.boss("famine warden"), true, "w1_warden"),
                        b -> b.say("Gladly."))
                .choose("NOT YET", null, b -> b.say("Hunger keeps. I'll be here."));
    }

    // the Warden is beaten: he speaks (or not), the keystone, then Old Maud's quest
    private void wardenFalls() {
        Dialogue d = talk("THE FAMINE WARDEN", Look.WARDEN)
                .say("...Owed. It was all... owed.")
                .choose("LET HIM SPEAK", () -> { StoryState.set("w1_warden_spoke"); choice("LET THE FAMINE WARDEN SPEAK BEFORE HE DIED"); },
                        b -> b.say("You think I wanted this? I counted the baskets. Someone had to.")
                                .say("The beast counts too, knight. It counts EVERYTHING.")
                                .say("There's a stone in my coat. It came out of the river the day the water went. Read it. Then tell me I was wrong."))
                .choose("FINISH IT", () -> { StoryState.set("w1_warden_finished"); choice("FINISHED THE FAMINE WARDEN WITHOUT A WORD"); },
                        b -> b.narrate("THE WARDEN FALLS SILENT. A HEAVY CARVED STONE SLIPS FROM HIS COAT."))
                .narrateThen("THE KEYSTONE OF THE TABLET: THE LARGEST PIECE, CARVED WITH A DRAGON RISING FROM A RIVER.", () -> {
                    piece(1, StoryState.KEYSTONE);
                    complete("w1_warden");
                    item("FamineEdgeBlade", "FAMINE-EDGE BLADE");
                    gold(120);
                })
                .narrate("ITS CARVING SPEAKS OF A COMPACT OLDER THAN THE WALLS. THE KEPT GROVE, WEST OF BRACKENFORD, STILL REMEMBERS IT.")
                .run(() -> start("w1_kept"));
        show(d);
    }

    // ---- Old Maud of the Kept (THE KEPT REMEMBER)
    private Dialogue maud() {
        Dialogue d = talk("OLD MAUD", Look.MAUD);
        int k = StoryState.standing(StoryState.KEPT);
        if (StoryState.at("w1_kept", 0)) {
            d.say(k >= 2 ? "The Kept have heard of you, knight. You bury what others leave in the road." : "A knight. In the Grove. That's new.")
                    .say("You carry the Warden's stone. Let me see.");
            int n = StoryState.pieceCount(1);
            if (n < 6) d.say("Broken. " + n + " pieces of 6. Even broken, it says enough: the compact, the hunger, the judge.");
            else d.say("Whole. Then you have read the first word of the sentence.");
            return d.say("Long ago the people swore to take only what they needed. The beasts kept the water and the soil. The people broke it.")
                    .say("The gods did not strike us down. They sent a judge. The famine is its sentence.")
                    .say("The Kept still tend the old standing stone, west of town. It can show you what was done, if you promise to remember it.")
                    .choose("I SWEAR TO REMEMBER", () -> { StoryState.set("w1_sworn"); standing(StoryState.KEPT, 1); choice("SWORE TO OLD MAUD TO REMEMBER THE COMPACT"); },
                            b -> b.say("Then the stone will wake for you. Go west, knight. Mind what you see."))
                    .choose("I SWEAR NOTHING", () -> { StoryState.set("w1_silent"); choice("REFUSED TO SWEAR TO OLD MAUD"); },
                            b -> b.say("Honest, at least. The stone wakes for honest men too. Go west."))
                    .run(() -> stage("w1_kept", 1));
        }
        if (StoryState.at("w1_kept", 1)) return d.say("West, knight. The stone is awake.");
        if (StoryState.done("w1_kept")) return d.say(StoryState.flag("w1_sworn") ? "Remember, knight. You swore." : "Still here? The past won't wait forever.");
        return d.say(k >= 2 ? "The Kept remember kindness, knight. Few enough do." : "You've the look of someone carrying a question. Come back when you've carried it further.");
    }

    // ---- Wren's grave by the well
    private Dialogue grave() {
        Dialogue d = narration().narrate("A SMALL MOUND BY THE DRY WELL. A STICK CROSS. SOMEONE HAS SCRATCHED 'WREN' INTO IT.");
        if (StoryState.flag("w1_wren_bread")) d.narrate("ON THE GRAVE LIES HALF A HARD LITTLE LOAF. NOBODY HAS TAKEN IT.");
        return d;
    }

    // ---- the Wall of Names (NAMES ON THE WALL)
    private static final String[] NAMES = {
            "MARY ASHBY, 9. SHE GAVE HER SHARE TO HER LITTLE BROTHER. HE LIVED A WEEK LONGER.",
            "OLD PIET THE MILLER. HE GROUND ACORNS AND BARK UNTIL HIS HANDS GAVE OUT.",
            "'THE TWINS'. NO NAMES. THE CHORUS SAID UNNAMED CHILDREN ARE NOT OWED A PRAYER.",
            "GARRET COOPER. WENT TO THE CONCORD FOR BREAD. CAME HOME IN A CART.",
            "SISTER ODA OF THE CHORUS. SHE OPENED THE CELLAR ONCE. ONCE.",
            "A NAME SCRATCHED OUT. UNDER IT, SOMEONE HAS CARVED: HE STOLE." };

    private Dialogue wall() {
        Dialogue d = narration();
        if (!StoryState.started("s1_names")) {
            d.narrate("A STRETCH OF WALL COVERED IN SCRATCHED NAMES. THE FAMINE DEAD. SOME HAVE A FEW WORDS BESIDE THEM.");
            d.run(() -> start("s1_names"));
        }
        if (!StoryState.done("s1_names")) {
            int n = StoryState.count("s1_names_read");
            d.narrateThen(NAMES[Math.min(n, NAMES.length - 1)], () -> {
                int read = StoryState.add("s1_names_read", 1);
                if (read < NAMES.length) toast("NAMES READ " + read + "/6", new Color(220, 214, 196));
            });
            if (n + 1 >= NAMES.length)
                d.narrate("BEHIND THE LAST NAME A STONE IS LOOSE. SOMEONE HID A CARVED PIECE OF STONE BEHIND IT.")
                        .run(() -> { piece(1, 3); complete("s1_names"); choice("READ EVERY NAME ON THE WALL"); });
            return d;
        }
        d.narrate("THE WALL OF NAMES.");
        if (StoryState.flag("wren_dead")) d.narrate("SOMEONE HAS ADDED A NEW NAME, LOW DOWN, IN A CHILD'S HAND: WREN.");
        return d;
    }

    // ---- Dabbah's mark in the Dry River (WHERE THE WATER WENT)
    private Dialogue mark() {
        Dialogue d = narration();
        if (StoryState.at("w1_water", 1)) {
            return d.narrate("THE RIVERBED IS TORN OPEN FROM BELOW. THREE GOUGES, EACH WIDE ENOUGH TO LIE DOWN IN.")
                    .narrate("THE STONE AT THE BOTTOM IS STILL WARM.")
                    .as("???", null).glitch("...COUNTING. COUNTING. COUNTING...")
                    .as("", null).narrate("THE AIR SNAPS BACK. WHATEVER THAT WAS, IT IS GONE.")
                    .narrateThen("IN THE DEEPEST GOUGE LIES A CARVED PIECE OF STONE.", () -> {
                        piece(1, 1);
                        complete("w1_water");
                        item("CrackedHuntingBow", "CRACKED HUNTING BOW");
                        gold(50);
                    })
                    .narrate("GREAT CLAW MARKS LEAD AWAY FROM THE RIVER, NORTH, TOWARD THE OLD BURIAL MOUNDS.")
                    .run(() -> start("w1_graves"));
        }
        if (StoryState.done("w1_water")) return d.narrate("THE GOUGES STILL FEEL WARM. THEY ALWAYS WILL.");
        return d.narrate("CRACKED WHITE GROUND. SOMETHING ENORMOUS MOVED HERE, A LONG TIME AGO OR YESTERDAY.");
    }

    // ---- the oldest burial mound at the Barrows (GRAVES THAT WALK)
    private Dialogue mound() {
        Dialogue d = narration();
        if (StoryState.at("w1_graves", 3)) {
            return d.narrate("INSIDE THE MOUND, AMONG VERY OLD BONES, A CARVED STONE GLOWS FAINTLY.")
                    .narrateThen("IT SHOWS A HOODED FIGURE CARRYING A BASKET AWAY FROM A KNEELING VILLAGE.", () -> {
                        piece(1, 2);
                        complete("w1_graves");
                        item("ScavengersHideArmor", "SCAVENGER'S HIDE");
                        gold(70);
                    })
                    .narrate("THE WARDEN. ASHWOOD IS NORTH-WEST, ACROSS THE VALLEY.")
                    .run(() -> start("w1_warden"));
        }
        if (StoryState.done("w1_graves")) return d.narrate("THE MOUND IS QUIET NOW.");
        return d.narrate("AN OLD BURIAL MOUND. THE DOOR IS SEALED WITH STONE, BUT SOMETHING INSIDE GLINTS.");
    }

    // ---- the Kept's stone cache at Kept Grove
    private Dialogue cache() {
        Dialogue d = narration();
        if (!StoryState.hasPiece(1, 4)) {
            return d.narrate("A STONE BOX CARVED WITH AN OPEN EYE. INSIDE, WRAPPED IN MOSS, IS A CARVED PIECE OF STONE.")
                    .run(() -> piece(1, 4));
        }
        return d.narrate("THE BOX IS EMPTY. THE CARVED EYE IS STILL OPEN.");
    }

    // ================================================================= WORLD 2: THE LONG EROSION
    // World 2 is the past: Elderemere, green and growing, while the forest and the marsh are cut away. The characters stand on
    // the map in World2Map.loadNPCs (ids 201+, story ids starting "w2_").
    //   STRANGER IN ELDEREMERE (main)  Reeve Aldous sends you to Foreman Garth at the Woodcutters' Clearing     -> piece 0
    //   THE KEPT CIRCLE (main)         drive the Baron's men out of the Old Wood (3 wins), then the druid Rowan  -> piece 1
    //   WHAT THE SCRIBES WROTE (main)  Brother Osric: COPY THE DOCTRINE (+2 CONCORD) or SAVE THE OLD PAGE (+2 KEPT) -> piece 2
    //   THE DROWNED WARDENS (main)     Bryn, then the sluice: OPEN IT (+2 KEPT) or LEAVE IT SHUT (+1 CONCORD)  -> piece 3
    //   THE CLEARED WOOD (main)        the Baron of the Cleared Wood (boss fight)                              -> KEYSTONE
    //   THE FRACTURE (main)            step through the ember grate (KeptPortalScript(2)) to World 3
    //   THE BARON'S TAX (side)         Widow Elspeth: 3 wins at the Baron's Hold, bring the tax back          -> piece 4
    //   BOARS IN THE BARLEY (side)     Farmer Hob: defeat 4 Blighted Boars
    // TABLET "THE BREAKING" (World 2).
    //
    // ================================================================= WORLD 3: THE AGE OF WATCHING
    // World 3 is Fen's story. You arrive in the middle of the Harvest Fair. World3Map.loadNPCs (ids 301+, story ids "w3_").
    //   THE HARVEST FAIR (main)        Edda's missing bread leads to Fen and the little beast: KEEP HIS SECRET or TELL -> piece 0
    //   THE WEDDING GREEN (main)       the witch-hunters want a name: PROTECT FEN (a fight) or GIVE A FALSE NAME  -> piece 1
    //   THE WAR ROAD (main)            Captain Mattias, 3 wins, the ledger: TEAR OUT THE PAGE or LEAVE IT         -> piece 2
    //   THE PLAGUE VILLAGE (main)      3 wins, Healer Agnes: the sickness came down the river from World 2's marsh -> piece 3
    //   THE NAILED GATE (main)         too late: Fen's village
    //   THE WATCHER IN THE ASH (main)  the Watcher (boss fight)                                                  -> KEYSTONE
    //   THE LAST GATE (main)           step through the ash-gate (KeptPortalScript(3)) to World 4, which unlocks it
    //   THE BRIDE'S RIBBON (side)      3 wins at the Wedding Green                                                -> piece 4
    //   THE CHAMPION OF THE FAIR (side) the crier: 4 wins at the Harvest Fair
    // TABLET "THE VERDICT" (World 3).

    private static final Color C_COUNT = new Color(220, 214, 196);

    // ================================================================= quest markers

    private static String w23Marker(String id) {
        switch (id) {
            // ---- World 2
            case "w2_reeve": return !StoryState.started("w2_reeve") ? "!w2_reeve" : null;
            case "w2_garth": return StoryState.at("w2_reeve", 0) ? "?w2_reeve" : null;
            case "w2_rowan": return StoryState.active("w2_druid") ? "?w2_druid" : null;
            case "w2_osric": return StoryState.at("w2_minster", 0) ? "?w2_minster" : null;
            case "w2_bryn": return StoryState.at("w2_marsh", 0) || StoryState.at("w2_marsh", 1) ? "?w2_marsh" : null;
            case "w2_sluice": return StoryState.at("w2_marsh", 2) ? "?w2_marsh" : null;
            case "w2_baron": return StoryState.active("w2_baron") ? "?w2_baron" : null;
            case "w2_elspeth": return !StoryState.started("s2_tax") ? "!s2_tax" : StoryState.at("s2_tax", 1) ? "?s2_tax" : null;
            case "w2_hob": return !StoryState.started("s2_boars") ? "!s2_boars" : StoryState.at("s2_boars", 1) ? "?s2_boars" : null;
            // ---- World 3
            case "w3_edda": return !StoryState.started("w3_fair") ? "!w3_fair" : null;
            case "w3_fen": return StoryState.active("w3_fair") ? "?w3_fair" : null;
            case "w3_bride":
                if (StoryState.active("w3_wedding")) return "?w3_wedding";
                if (StoryState.done("w3_wedding") && !StoryState.started("s3_ribbon")) return "!s3_ribbon";
                return StoryState.at("s3_ribbon", 1) ? "?s3_ribbon" : null;
            case "w3_mattias": return StoryState.active("w3_warroad") && !StoryState.at("w3_warroad", 2) ? "?w3_warroad" : null;
            case "w3_agnes": return StoryState.active("w3_plague") ? "?w3_plague" : null;
            case "w3_gate": return StoryState.at("w3_fen", 0) ? "?w3_fen" : null;
            case "w3_watcher": return StoryState.active("w3_watcher") ? "?w3_watcher" : null;
            case "w3_crier": return !StoryState.started("s3_fair") ? "!s3_fair" : StoryState.at("s3_fair", 1) ? "?s3_fair" : null;
            default: return null;
        }
    }

    // ================================================================= events

    private void w23OnPlaceEntered(String place) {
        switch (place) {
            case "Old Wood & Kept Circle": if (StoryState.at("w2_druid", 0)) stage("w2_druid", 1); break;
            case "Marsh & Drainage": if (StoryState.at("w2_marsh", 0)) stage("w2_marsh", 1); break;
            case "Baron's Hold": if (StoryState.at("w2_baron", 0)) stage("w2_baron", 1); break;
            case "Fen's Pasture": if (StoryState.at("w3_fair", 0)) stage("w3_fair", 1); break;
            case "Wedding Green": if (StoryState.at("w3_wedding", 0)) stage("w3_wedding", 1); break;
            case "War Road": if (StoryState.at("w3_warroad", 0)) stage("w3_warroad", 1); break;
            case "Plague Village": if (StoryState.at("w3_plague", 0)) stage("w3_plague", 1); break;
            case "Hatching Hollow": if (StoryState.at("w3_watcher", 0)) stage("w3_watcher", 1); break;
            default: break;
        }
    }

    // a won fight, counted by the place it was fought in (BALANCE: the counts below)
    private void w23OnVictory(String enemy, String place) {
        String e = enemy == null ? "" : enemy.toUpperCase();
        if (StoryState.at("w2_druid", 1) && "Old Wood & Kept Circle".equals(place))
            count("w2_druid_kills", 3, "THE BARON'S MEN DRIVEN OUT", () -> stage("w2_druid", 2));   // BALANCE: 3 wins
        if (StoryState.at("s2_tax", 0) && "Baron's Hold".equals(place))
            count("s2_tax_kills", 3, "THE HOLD'S GUARDS", () -> {   // BALANCE: 3 wins
                stage("s2_tax", 1);
                toast("YOU FIND ELSPETH'S MONEY IN THE STRONGBOX", C_QUEST);
            });
        if (StoryState.at("s2_boars", 0) && e.contains("BOAR"))
            count("s2_boar_kills", 4, "BLIGHTED BOARS", () -> stage("s2_boars", 1));   // BALANCE: 4 boars
        if (StoryState.at("w3_warroad", 2) && "War Road".equals(place))
            count("w3_road_kills", 3, "THE WAR ROAD", () -> stage("w3_warroad", 3));   // BALANCE: 3 wins
        if (StoryState.at("w3_plague", 1) && "Plague Village".equals(place))
            count("w3_plague_kills", 3, "THE SICK ROAD", () -> stage("w3_plague", 2));   // BALANCE: 3 wins
        if (StoryState.at("s3_ribbon", 0) && "Wedding Green".equals(place))
            count("s3_ribbon_kills", 3, "THE RIBBON'S THIEF", () -> {   // BALANCE: 3 wins
                stage("s3_ribbon", 1);
                toast("YOU FIND THE BRIDE'S RIBBON, MUDDY BUT WHOLE", C_QUEST);
            });
        if (StoryState.at("s3_fair", 0) && "Harvest Fair".equals(place))
            count("s3_fair_kills", 4, "THE FAIR'S ROADS", () -> stage("s3_fair", 1));   // BALANCE: 4 wins
    }

    // adds one to a kill counter: a toast with the count, or the reward once it reaches the goal
    private void count(String counter, int goal, String label, Runnable reached) {
        int n = StoryState.add(counter, 1);
        if (n >= goal) reached.run();
        else toast(label + " " + n + "/" + goal, C_COUNT);
    }

    // a fight this story started has ended
    private void w23OnBattleEnd(String tag, boolean won) {
        switch (tag) {
            case "w2_baron":
                if (won) baronFalls();
                else toast("THE BARON IS STILL IN HIS HOLD. RETURN WHEN YOU ARE READY.", C_NEXT);
                break;
            case "w3_wedding_fight":
                if (won) show(weddingEnd(narration().narrate("THE WITCH-HUNTER GOES DOWN IN THE WEDDING FLOWERS. THE OTHERS BACK AWAY, MUTTERING.")
                        .narrate("THEY WILL REMEMBER YOUR FACE. AND THE BOY YOU STOOD FOR.")));
                else toast("THE WITCH-HUNTERS STILL HOLD THE WEDDING GREEN.", C_NEXT);
                break;
            case "w3_watcher":
                if (won) watcherFalls();
                else toast("THE WATCHER IS STILL WATCHING. RETURN TO THE HATCHING HOLLOW WHEN YOU ARE READY.", C_NEXT);
                break;
            default: break;
        }
    }

    // ================================================================= conversations

    private Dialogue w23Open(String id) {
        switch (id) {
            case "w2_reeve": return reeve();
            case "w2_garth": return garth();
            case "w2_rowan": return rowan();
            case "w2_osric": return osric();
            case "w2_bryn": return bryn();
            case "w2_sluice": return sluice();
            case "w2_baron": return baron();
            case "w2_elspeth": return elspeth();
            case "w2_hob": return hob();
            case "w3_edda": return edda();
            case "w3_fen": return fen();
            case "w3_bride": return bride();
            case "w3_mattias": return mattias();
            case "w3_agnes": return agnes();
            case "w3_gate": return nailedGate();
            case "w3_watcher": return watcher();
            case "w3_crier": return crier();
            default: return narration().narrate("...");
        }
    }

    // ---- Reeve Aldous in the Elderemere plaza (STRANGER IN ELDEREMERE)
    private Dialogue reeve() {
        Dialogue d = talk("REEVE ALDOUS", Look.REEVE);
        if (!StoryState.started("w2_reeve")) {
            return d.say("You came out of the old stone? Nobody comes out of the old stone. Things go IN, sometimes. Sheep. Children, once.")
                    .say("Well. Welcome to Elderemere. Every spring the fields go wider and the forest goes back a little further.")
                    .say("The Baron wants the Old Wood cut for the king's ships. The druids curse every axe that goes in.")
                    .say("His foreman, Garth, works the Woodcutters' Clearing, west of here. Tell him the reeve wants no blood in my village.")
                    .choose("I'LL GO", () -> start("w2_reeve"), b -> b.say("West, past the last field. Follow the sound of axes."))
                    .choose("NOT NOW", null, b -> b.say("The axes won't wait for you, stranger."));
        }
        if (StoryState.active("w2_reeve")) return d.say("Garth is at the clearing, west of the plaza. Follow the sound of axes.");
        if (StoryState.done("w2_baron"))
            return d.say("The Baron is dead? Then who decides how much is enough?").say("...I suppose we do. That's what frightens me.");
        if (StoryState.flag("w2_sluice_open")) return d.say("Half the south fields are under water. The farmers want your head. The fishermen want to buy you a drink.");
        return d.say("More fields, more mouths, more fields. It's called progress, they tell me.");
    }

    // ---- Foreman Garth at the Woodcutters' Clearing (STRANGER IN ELDEREMERE -> THE KEPT CIRCLE)
    private Dialogue garth() {
        Dialogue d = talk("FOREMAN GARTH", Look.GARTH);
        if (StoryState.at("w2_reeve", 0)) {
            return d.say("The reeve sent you? Course he did. 'No blood in my village.' Tell that to the Baron.")
                    .say("Quota's a hundred oaks by harvest. Then a hundred more. There's always a hundred more.")
                    .say("Funny thing, though. Felled the great oak yesterday, the one at the heart of the clearing. My axe went in and hit STONE.")
                    .narrateThen("GARTH HANDS YOU A PIECE OF CARVED STONE. THE OAK HAD GROWN AROUND IT, RING BY RING, FOR CENTURIES.", () -> piece(2, 0))
                    .say("The druids say that tree was older than the village. Said we'd broken a promise by cutting it.")
                    .say("Baron's sent men into the Old Wood to clear the druids out. Far west. If you want to see what's what, go and look.")
                    .run(() -> { complete("w2_reeve"); gold(50); start("w2_druid"); });
        }
        if (StoryState.done("w2_baron")) return d.say("No Baron, no quota. The lads don't know what to do with their hands.").say("...Some of them are planting.");
        return d.say("A hundred oaks. Then a hundred more.");
    }

    // ---- the druid Rowan at the standing stones (THE KEPT CIRCLE)
    private Dialogue rowan() {
        Dialogue d = talk("ROWAN", Look.ROWAN);
        if (StoryState.at("w2_druid", 0) || StoryState.at("w2_druid", 1))
            return d.say("The Baron's axes are in my wood. Drive his men out, and then we will talk.");
        if (StoryState.at("w2_druid", 2)) {
            return d.say("You fought for trees. Few would.")
                    .say("Before the walls there was a compact. The beasts keep the water and the soil. The people take only what they need. That is all of it.")
                    .say("Every tree cut past need is a word struck out of it. And something is keeping count.")
                    .say("My circle will keep the promise, even if no one else does. We have started calling ourselves the Kept.")
                    .choose("SWEAR TO KEEP IT", () -> { standing(StoryState.KEPT, 2); StoryState.set("w2_swore"); choice("SWORE TO KEEP THE COMPACT WITH ROWAN"); },
                            b -> b.say("Then you are one of us, whatever you are and wherever you came from."))
                    .choose("IT'S ONLY TREES", () -> { standing(StoryState.KEPT, -1); StoryState.set("w2_scoffed"); choice("TOLD ROWAN IT WAS ONLY TREES"); },
                            b -> b.say("Only trees. Only water. Only beasts.").say("That is how a promise dies, knight. One 'only' at a time."))
                    .narrateThen("ROWAN PRESSES A CARVED STONE INTO YOUR HAND. IT LAY AT THE FOOT OF THE TALLEST STANDING STONE.", () -> {
                        piece(2, 1);
                        complete("w2_druid");
                        gold(70);
                    })
                    .say("The scribes at the Minster, east of Elderemere, are writing a new law over the old one.")
                    .say("Find Brother Osric. Read what they are scraping away.")
                    .run(() -> start("w2_minster"));
        }
        if (StoryState.flag("w2_scoffed")) return d.say("Only trees. Remember you said it.");
        return d.say("Remember the compact, knight. Someone has to.");
    }

    // ---- Brother Osric in the scriptorium (WHAT THE SCRIBES WROTE)
    private Dialogue osric() {
        Dialogue d = talk("BROTHER OSRIC", Look.OSRIC);
        if (StoryState.at("w2_minster", 0)) {
            return d.say("A knight in the scriptorium. Mind the ink.")
                    .say("The Abbot has us copy the new doctrine: the earth is given to man, to subdue it. Field and forest and beast.")
                    .say("We write it over the old pages. Vellum is dear.")
                    .say("This one is older than the Minster. A compact: beasts and men, water and soil. I am told to scrape it clean.")
                    .choose("COPY THE DOCTRINE", () -> {
                                standing(StoryState.CONCORD, 2);
                                standing(StoryState.KEPT, -1);
                                StoryState.set("w2_doctrine");
                                choice("HELPED THE SCRIBES WRITE THE NEW DOCTRINE OVER THE COMPACT");
                            },
                            b -> b.say("Then it shall be law, and law lasts. In time this body will call itself the Concord, I think."))
                    .choose("SAVE THE OLD PAGE", () -> {
                                standing(StoryState.KEPT, 2);
                                standing(StoryState.CONCORD, -1);
                                StoryState.set("w2_page");
                                choice("SAVED THE PAGE OF THE COMPACT FROM THE SCRIBES");
                            },
                            b -> b.say("...I did not see you take it. And I will not see what is folded inside it either."))
                    .narrateThen("BETWEEN THE LEAVES: A SLIVER OF CARVED STONE, PRESSED FLAT LIKE A FLOWER.", () -> {
                        piece(2, 2);
                        complete("w2_minster");
                        gold(70);
                    })
                    .say("They are draining the marsh south-east of the village for more fields. The river-wardens live there.")
                    .say("Lived there. Go and see, before it's gone.")
                    .run(() -> start("w2_marsh"));
        }
        if (StoryState.flag("w2_page")) return d.say("The Abbot asked where the old page went. I told him the mice ate it. God forgive me.");
        if (StoryState.flag("w2_doctrine")) return d.say("Dominion over field and beast. It reads so cleanly in a good hand.");
        return d.say("Quiet, please. The ink is still wet.");
    }

    // ---- Bryn, the last river-warden (THE DROWNED WARDENS)
    private Dialogue bryn() {
        Dialogue d = talk("BRYN", Look.BRYN);
        if (StoryState.at("w2_marsh", 0) || StoryState.at("w2_marsh", 1)) {
            return d.say("You walk loud for a knight. Good. The wardens hear you coming.")
                    .say("My people kept this marsh. We kept the river slow, the water clean, the eels fat.")
                    .say("The Baron's ditches pull the water out to his fields. The great wardens, the beasts of the marsh, lie down in the mud and don't get up.")
                    .say("There's the sluice on his channel. Open it, and the fields flood and the marsh lives. Leave it, and Elderemere eats well this year.")
                    .say("It's your hand on the wheel. Not mine.")
                    .run(() -> stage("w2_marsh", 2));
        }
        if (StoryState.at("w2_marsh", 2)) return d.say("The sluice, knight. It's your hand on the wheel.");
        if (StoryState.flag("w2_sluice_open")) return d.say("The wardens are moving again. Slowly. They remember how.");
        if (StoryState.flag("w2_sluice_shut"))
            return d.say("The water's gone sour where the channel runs dry.").say("It'll go downstream, you know. Years from now, someone will drink it.");
        return d.say("Mind the mud.");
    }

    // ---- the Baron's sluice on the marsh (THE DROWNED WARDENS)
    private Dialogue sluice() {
        if (!StoryState.at("w2_marsh", 2)) return narration().narrate("A WOODEN SLUICE ACROSS THE BARON'S DRAINAGE CHANNEL. IT CREAKS IN THE CURRENT.");
        return narration()
                .narrate("A WOODEN SLUICE ACROSS THE BARON'S DRAINAGE CHANNEL. AN IRON WHEEL WINDS IT UP OR DOWN.")
                .choose("OPEN THE SLUICE", () -> {
                            standing(StoryState.KEPT, 2);
                            standing(StoryState.CONCORD, -1);
                            StoryState.set("w2_sluice_open");
                            choice("OPENED THE SLUICE AND LET THE MARSH LIVE");
                        },
                        b -> b.narrate("THE WATER ROARS BACK INTO THE MARSH. OUT IN THE REEDS, SOMETHING HUGE BREATHES OUT."))
                .choose("LEAVE IT SHUT", () -> {
                            standing(StoryState.CONCORD, 1);
                            StoryState.set("w2_sluice_shut");
                            choice("LEFT THE SLUICE SHUT AND LET THE MARSH DRAIN");
                        },
                        b -> b.narrate("THE CHANNEL RUNS ON, CARRYING THE MARSH AWAY TOWARD ELDEREMERE'S FIELDS."))
                .narrateThen("WEDGED IN THE GATE OF THE SLUICE: A PIECE OF CARVED STONE, SLICK WITH WEED.", () -> {
                    piece(2, 3);
                    complete("w2_marsh");
                    gold(60);
                })
                .as("BRYN", Look.BRYN).say("Every ditch leads back to one man. The Baron. His hold is north-east of the village.")
                .run(() -> start("w2_baron"));
    }

    // ---- the Baron of the Cleared Wood in his hold (THE CLEARED WOOD)
    private Dialogue baron() {
        Dialogue d = talk("THE BARON", Look.BARON);
        if (!StoryState.active("w2_baron")) return d.say("Who let you into my hold? Out. I have a forest to finish.");
        return d.say("So you are the one undoing my work. Trees. Ditches. Pages.")
                .say("Do you know what a kingdom is, knight? Timber and grain. That is all it ever was.")
                .say("The beasts had their age. This one is ours.")
                .choose("THEN I END IT", () -> fight(EnemyFactory.boss("baron"), true, "w2_baron"), b -> b.say("Come, then. I have cut down older things than you."))
                .choose("NOT YET", null, b -> b.say("Take your time. The wood will be gone by then."));
    }

    // the Baron is beaten: the keystone, and the ember grate wakes
    private void baronFalls() {
        show(narration()
                .narrate("THE BARON FALLS AMONG HIS LEDGERS OF TIMBER AND GRAIN.")
                .narrateThen("SET INTO THE FLOOR UNDER HIS CHAIR, LIKE A HEARTHSTONE: THE KEYSTONE OF THE TABLET.", () -> {
                    piece(2, StoryState.KEYSTONE);
                    complete("w2_baron");
                    gold(150);
                    item("BaronsBroadsword", "BARON'S BROADSWORD");
                })
                .narrate("FAR TO THE SOUTH, IN THE FRACTURE, THE EMBER GRATE BEGINS TO GLOW.")
                .run(() -> start("w2_fracture")));
    }

    // ---- Widow Elspeth in the plaza (THE BARON'S TAX)
    private Dialogue elspeth() {
        Dialogue d = talk("WIDOW ELSPETH", Look.ELSPETH);
        if (!StoryState.started("s2_tax")) {
            return d.say("They took my seed money. 'Forest tax', they called it. There's no forest left near my field to tax!")
                    .say("It's in a strongbox at the Baron's Hold, north-east. His guards sit on it.")
                    .choose("I'LL GET IT BACK", () -> start("s2_tax"), b -> b.say("Bless you. Mind his guards."))
                    .choose("NOT NOW", null, b -> b.say("No. Nobody ever has the time for a widow."));
        }
        if (StoryState.at("s2_tax", 0)) return d.say("The Baron's Hold, north-east. The strongbox is guarded.");
        if (StoryState.at("s2_tax", 1)) {
            return d.say("You found it? My money?")
                    .choose("ALL OF IT", () -> choice("GAVE ELSPETH ALL OF HER MONEY BACK"), b -> b.say("Every coin. You're a strange sort of knight."))
                    .choose("KEEP A CUT", () -> { StoryState.set("s2_tax_cut"); gold(40); choice("KEPT A CUT OF ELSPETH'S MONEY"); },
                            b -> b.say("...A knight's fee. I see. The Baron called it a tax."))
                    .narrateThen("SHE PRESSES SOMETHING INTO YOUR HAND: A CARVED STONE HER HUSBAND PLOUGHED UP, YEARS AGO.", () -> {
                        piece(2, 4);
                        complete("s2_tax");
                        gold(40);
                    });
        }
        return d.say("My barley will come up. Something will.");
    }

    // ---- Farmer Hob at the edge of the fields (BOARS IN THE BARLEY)
    private Dialogue hob() {
        Dialogue d = talk("FARMER HOB", Look.HOB);
        if (!StoryState.started("s2_boars")) {
            return d.say("Boars in my barley! Black ones, with sick eyes. They never came out of the wood before.")
                    .say("Now the wood's half gone, they come for the fields.")
                    .choose("I'LL HUNT THEM", () -> start("s2_boars"), b -> b.say("Four of them would do it. Blighted things."))
                    .choose("NOT NOW", null, b -> b.say("Then I'll be eating boar-trampled barley all winter."));
        }
        if (StoryState.at("s2_boars", 0)) return d.say("Four of them, knight. They're all over the place since the wood came down.");
        if (StoryState.at("s2_boars", 1)) {
            return d.say("Four! Here, for your trouble.")
                    .run(() -> { complete("s2_boars"); gold(60); })
                    .say("Funny. The druids always said the wood kept the boars and the boars kept the wood.")
                    .say("I thought it was just a saying.");
        }
        return d.say("Barley's coming up straight now. Thank you.");
    }

    // ---- Edda's bread stall at the Harvest Fair (THE HARVEST FAIR)
    private Dialogue edda() {
        Dialogue d = talk("EDDA", Look.EDDA);
        if (!StoryState.started("w3_fair")) {
            return d.say("Fresh loaves! ...Well. Fresh this morning. Every night of the fair, bread goes missing from my stall.")
                    .say("The witch-hunters say it's a beast, crept out of the Hollow in the dark.")
                    .say("But beasts don't leave crumbs in a line, do they? It runs south-west, toward the old pasture.")
                    .choose("I'LL FOLLOW IT", () -> start("w3_fair"), b -> b.say("South-west. And if it IS a beast... run."))
                    .choose("NOT MY CONCERN", null, b -> b.say("No. It never is anyone's."));
        }
        if (StoryState.active("w3_fair")) return d.say("South-west, to the old pasture. Follow the crumbs.");
        if (StoryState.done("w3_fen")) return d.say("I sold the hunters bread the morning they went north.").say("I don't think I'll bake again.");
        if (StoryState.flag("w3_told")) return d.say("A boy? Little Fen? ...I told the hunters. I thought they'd just give him a talking to.");
        return d.say("Bread's still going missing. I've stopped minding.");
    }

    // ---- Fen in the pasture, feeding the little beast (THE HARVEST FAIR)
    private Dialogue fen() {
        Dialogue d = talk("FEN", Look.FEN);
        if (!StoryState.active("w3_fair")) return d.say("Ember's getting bigger. He likes the crust best.");
        return d.say("Don't tell! Please don't tell!")
                .narrate("A THIN BOY CROUCHES BY A FLAT ROCK. ON THE ROCK, A HEEL OF EDDA'S BREAD. BEHIND IT, SOMETHING SMALL AND BLACK, WITH SLIT EYES, EATING.")
                .say("He was all alone in the Hollow. The hunters killed his mother. He was just sitting there in the ash.")
                .say("His name is Ember. Mine's Fen.")
                .say("If they find out, they'll say I'm a witch. They'll say HE did the sickness.")
                .choose("KEEP HIS SECRET", () -> { standing(StoryState.KEPT, 2); StoryState.set("w3_secret"); choice("KEPT FEN'S SECRET"); },
                        b -> b.say("You won't tell? Not anyone?").say("...Here. I found it under his rock. You have it."))
                .choose("TELL EDDA", () -> { standing(StoryState.CONCORD, 1); StoryState.set("w3_told"); choice("TOLD EDDA ABOUT FEN AND THE BEAST"); },
                        b -> b.say("...You'd tell. Course you would. Everyone tells.").narrate("HE THROWS SOMETHING AT YOUR FEET AND RUNS."))
                .narrateThen("A PIECE OF CARVED STONE, WARM FROM THE LITTLE BEAST'S BELLY.", () -> {
                    piece(3, 0);
                    complete("w3_fair");
                    gold(60);
                })
                .narrate("MUSIC DRIFTS OVER FROM THE WEDDING GREEN TO THE WEST. THEN, ALL AT ONCE, IT STOPS.")
                .run(() -> start("w3_wedding"));
    }

    // ---- the bride on the Wedding Green (THE WEDDING GREEN, THE BRIDE'S RIBBON)
    private Dialogue bride() {
        Dialogue d = talk("THE BRIDE", Look.BRIDE);
        if (StoryState.active("w3_wedding")) {
            if (StoryState.at("w3_wedding", 0)) StoryState.setStage("w3_wedding", 1);
            d.say("Sir knight! They stopped my wedding. The witch-hunters.")
                    .say("Someone's been seen at night feeding a beast. They say nobody marries until they have a name.");
            if (StoryState.flag("w3_told")) d.say("Edda said something about a boy in the pasture. They have half a name already.");
            return d.as("A WITCH-HUNTER", Look.MATTIAS).say("You. Stranger. You came up from the pasture. Give us the name.")
                    .choose("PROTECT FEN", () -> {
                                standing(StoryState.KEPT, 1);
                                standing(StoryState.CONCORD, -1);
                                StoryState.set("w3_protected");
                                choice("STOOD BETWEEN THE WITCH-HUNTERS AND FEN");
                            },
                            b -> b.say("Then you'll answer for him.").run(() -> fight(hunter(), false, "w3_wedding_fight")))
                    .choose("GIVE A FALSE NAME", () -> {
                                standing(StoryState.CONCORD, 1);
                                StoryState.set("w3_false_name");
                                choice("GAVE THE WITCH-HUNTERS A FALSE NAME");
                            },
                            b -> weddingEnd(b.as("KNIGHT", Look.KNIGHT).say("...A drifter. Gone south yesterday.")
                                    .as("A WITCH-HUNTER", Look.MATTIAS).say("Hm. Then we'll find him.")
                                    .narrate("THEY MOVE ON. YOU WONDER WHO THEY WILL FIND IN HIS PLACE.")));
        }
        if (StoryState.done("w3_wedding") && !StoryState.started("s3_ribbon")) {
            return d.say("My ribbon. My mother's ribbon. It was torn off in the struggle, and something out there carried it away.")
                    .choose("I'LL FIND IT", () -> start("s3_ribbon"), b -> b.say("Thank you. It'll be somewhere around the green."))
                    .choose("NOT NOW", null, b -> b.say("I'll marry without it, then. I suppose."));
        }
        if (StoryState.at("s3_ribbon", 0)) return d.say("Somewhere around the green. Please.");
        if (StoryState.at("s3_ribbon", 1)) {
            return d.say("My ribbon! You found it!")
                    .narrateThen("TIED INTO THE RIBBON'S KNOT, WHERE HER MOTHER HID IT FOR LUCK: A PIECE OF CARVED STONE.", () -> {
                        piece(3, 4);
                        complete("s3_ribbon");
                        gold(50);
                    })
                    .say("Mother said it was from the old days, before the walls. I think it wants to go with you.");
        }
        return d.say("We'll be married next week. If they let anyone marry anymore.");
    }

    // the wedding is over, whichever way it went: the piece, and on to the War Road (added to the end of a conversation)
    private Dialogue weddingEnd(Dialogue d) {
        return d
                .narrateThen("THE BRIDE'S FATHER PRESSES A STONE INTO YOUR HAND. 'FOR THE TROUBLE,' HE SAYS. IT IS CARVED.", () -> {
                    piece(3, 1);
                    complete("w3_wedding");
                    gold(70);
                })
                .narrate("THE WITCH-HUNTERS KEEP THEIR LEDGER OF NAMES AT THEIR CAMP ON THE WAR ROAD, EAST.")
                .run(() -> start("w3_warroad"));
    }

    // a witch-hunter for the Wedding Green fight: a World 3 Corrupted Sentinel at the knight's level
    private Enemy hunter() {
        Enemy e = new NPCs.World3.CorruptedSentinel(0, new Utils.Point(0, 0));
        int lvl = Balance.spawnLevel(3, Balance.Archetype.BRUTE, host.getStoryPlayer().getLevel(), rng);
        return Balance.scale(e, Balance.Archetype.BRUTE, lvl);
    }

    // ---- Captain Mattias at the witch-hunters' camp (THE WAR ROAD)
    private Dialogue mattias() {
        Dialogue d = talk("CAPTAIN MATTIAS", Look.MATTIAS);
        if (StoryState.at("w3_warroad", 0) || StoryState.at("w3_warroad", 1)) {
            return d.say("A knight. Good. The road is thick with things out of the Hollow, and my men are tired.")
                    .say("We keep the ledger here. Every name the villages give us. Every name gets a hearing.")
                    .say("Clear the road for my men, and I'll let you read it, if reading's what you came for.")
                    .run(() -> stage("w3_warroad", 2));
        }
        if (StoryState.at("w3_warroad", 2)) return d.say("The road first, knight. Three of them.");
        if (StoryState.at("w3_warroad", 3)) {
            d.say("You're good with that blade. Here. Read, if you must.")
                    .narrate("THE LEDGER LIES OPEN ON A WAR DRUM. NAMES, AND BESIDE EACH ONE, A MARK.");
            if (StoryState.flag("w3_false_name"))
                d.narrate("THE LAST LINE READS 'A DRIFTER, GONE SOUTH.' UNDER IT, IN A NEWER HAND: 'NO. THE BAKER'S CRUMB-BOY. FEN. THE PASTURE.'");
            else d.narrate("THE LAST LINE, STILL WET: 'FEN. A BOY. THE PASTURE. FEEDS THE BEAST.'");
            return d.choose("TEAR OUT THE PAGE", () -> {
                                standing(StoryState.KEPT, 1);
                                standing(StoryState.CONCORD, -2);
                                StoryState.set("w3_page_torn");
                                choice("TORE FEN'S NAME OUT OF THE WITCH-HUNTERS' LEDGER");
                            },
                            b -> b.say("...I saw that.").say("It doesn't matter, knight. I have a very good memory."))
                    .choose("LEAVE THE LEDGER", () -> { standing(StoryState.CONCORD, 2); choice("LEFT THE WITCH-HUNTERS' LEDGER AS IT WAS"); },
                            b -> b.say("Good. Order is all that stands between us and the Hollow."))
                    .narrateThen("USED AS A WEIGHT ON THE LEDGER'S PAGES: A PIECE OF CARVED STONE. NOBODY STOPS YOU TAKING IT.", () -> {
                        piece(3, 2);
                        complete("w3_warroad");
                        gold(80);
                    })
                    .say("There's sickness in the village to the south-east. The beast's doing. Go and see, if you doubt me.")
                    .run(() -> start("w3_plague"));
        }
        if (StoryState.done("w3_fen")) return d.say("Justice was done in the north. You'll understand one day.");
        return d.say("Every name gets a hearing.");
    }

    // ---- Healer Agnes at the Plague Village (THE PLAGUE VILLAGE)
    private Dialogue agnes() {
        Dialogue d = talk("HEALER AGNES", Look.AGNES);
        if (StoryState.at("w3_plague", 0) || StoryState.at("w3_plague", 1))
            return d.say("Keep back. The road is full of the sick, and the things that feed on the sick. Clear it, and then we'll talk.");
        if (StoryState.at("w3_plague", 2)) {
            d.say("You cleared the road. Thank you. I can reach the far houses again.")
                    .say("The hunters say the beast brought the sickness. But the beasts drink from the same river we do. They're sick too.")
                    .say("The river comes down from the old marshland, far up the valley. Generations ago, they drained it for fields.")
                    .say("The ground there has been rotting ever since. The water carries the rot here.");
            if (StoryState.flag("w2_sluice_shut"))
                d.say("Someone, long ago, could have let that marsh live. They didn't. And we drink the answer.");
            else if (StoryState.flag("w2_sluice_open"))
                d.say("There's an old story that a knight once opened the marsh again. It wasn't enough. The Baron's heirs dug new ditches.");
            return d.narrateThen("SHE HANDS YOU THE STONE SHE GRINDS HER HERBS WITH. ITS UNDERSIDE IS CARVED.", () -> {
                        piece(3, 3);
                        complete("w3_plague");
                        gold(80);
                    })
                    .say("Wait. The hunters marched north an hour ago, to the village at the head of the valley.")
                    .say("They had a name. A boy's name. Go!")
                    .run(() -> start("w3_fen"));
        }
        return d.say("Boil the water. Always boil the water.");
    }

    // ---- the nailed gate of Fen's village (THE NAILED GATE)
    private Dialogue nailedGate() {
        if (!StoryState.at("w3_fen", 0)) return narration().narrate("THE NAILS IN THE GATE ARE ALREADY RUSTING.");
        Dialogue d = narration()
                .narrate("THE GATE OF FEN'S VILLAGE IS NAILED SHUT. NOT FROM THE INSIDE.")
                .narrate("BEYOND IT THE VILLAGE IS SILENT. THE GROUND BY THE GATE IS SCATTERED WITH STONES THE SIZE OF A CHILD'S FIST.")
                .narrate("AND A HEEL OF BREAD.");
        if (StoryState.flag("w3_secret")) d.narrate("YOU KEPT HIS SECRET. IT DID NOT MATTER. THEY KNEW HIS FACE.");
        if (StoryState.flag("w3_page_torn")) d.narrate("YOU TORE OUT THE PAGE. THEY DID NOT NEED IT.");
        if (StoryState.flag("w3_told")) d.narrate("YOU TOLD. THEY LISTENED.");
        return d.narrate("FAR TO THE SOUTH, IN THE HATCHING HOLLOW, SOMETHING HAS BEGUN TO SCREAM.")
                .as("KNIGHT", Look.KNIGHT).say("...Fen.")
                .run(() -> {
                    StoryState.set("w3_fen_dead");
                    choice("ARRIVED TOO LATE FOR FEN");
                    complete("w3_fen");
                    start("w3_watcher");
                });
    }

    // ---- the Watcher in the Ash, in the Hatching Hollow (THE WATCHER IN THE ASH)
    private Dialogue watcher() {
        Dialogue d = talk("THE WATCHER IN THE ASH", Look.WATCHER);
        if (!StoryState.active("w3_watcher")) return d.say("...").narrate("IT DOES NOT LOOK AT YOU. IT IS LOOKING AT THE VILLAGES. ALL OF THEM.");
        return d.say("I watched.")
                .say("I watched the boy bring bread. I watched them bring stones.")
                .say("The little one he fed has gone down into the Hollow to grow. It will remember. It will count.")
                .say("And you, knight with no past. You watched too.")
                .choose("THEN WATCH THIS", () -> fight(EnemyFactory.boss("watcher"), true, "w3_watcher"), b -> b.say("I have seen this before as well."))
                .choose("NOT YET", null, b -> b.say("I will be here. Watching is all I do."));
    }

    // the Watcher is beaten: the keystone, and the ash-gate to World 4 opens
    private void watcherFalls() {
        show(narration()
                .narrate("THE WATCHER COLLAPSES INTO ASH. FOR A MOMENT, THE WHOLE VALLEY FEELS UNOBSERVED.")
                .narrateThen("IN THE ASH: THE KEYSTONE OF THE TABLET, WARM AS A HEARTH.", () -> {
                    piece(3, StoryState.KEYSTONE);
                    complete("w3_watcher");
                    gold(200);
                    item("BeastbaneBarrier", "BEASTBANE BARRIER");
                })
                .narrate("THE ASH HEAPED AT THE BACK OF THE HOLLOW STIRS, AND PARTS LIKE A CURTAIN. BEYOND IT: BRACKENFORD, BURNING.")
                .run(() -> start("w3_hollow")));
    }

    // ---- the crier at the Harvest Fair (THE CHAMPION OF THE FAIR)
    private Dialogue crier() {
        Dialogue d = talk("THE CRIER", Look.CRIER);
        if (!StoryState.started("s3_fair")) {
            return d.say("Hear ye, hear ye! A purse of gold for whoever clears the roads around the fairground!")
                    .say("The merchants won't come if the roads aren't safe. And the merchants pay me.")
                    .choose("I'LL CLEAR THEM", () -> start("s3_fair"), b -> b.say("A champion! Four of the brutes, and the purse is yours."))
                    .choose("NOT NOW", null, b -> b.say("Hear ye! Anyone? Anyone braver?"));
        }
        if (StoryState.at("s3_fair", 0)) return d.say("Four of the brutes around the fairground, champion!");
        if (StoryState.at("s3_fair", 1)) {
            return d.say("Hear ye! The Champion of the Fair!")
                    .run(() -> { complete("s3_fair"); gold(100); })
                    .say("Mind you don't spend it all on Edda's bread. Ha!");
        }
        return d.say("Hear ye! The roads are safe! Mostly!");
    }

    // ================================================================= WORLD 4: THE RECKONING
    // World 4 is World 1's map again (World4Map), burnt, with Dabbah's Hollow open in the north. The characters stand on
    // the map in World4Map.loadNPCs (ids 401+, story ids starting "w4_").
    //   THE LAST ROAD (main)      Elsa in the square: hear out the three camps (Vale north, Ansel east, Maud west)
    //   STEEL FOR THE BEAST       Captain Vale (Concord): win 5 fights in World 4, come back             -> +2 CONCORD
    //   THE OFFERING              Brother Ansel (Hollow Chorus): carry the seed-grain to the Dry River altar
    //   WHAT FEN SAW              Old Maud (Kept Grove): read 3 hidden stones, come back                  -> +2 KEPT, Fen's story
    //   THE ALTAR (main)          STOP THE RITE (a fight: +1 CONCORD +1 KEPT -2 CHORUS) or LET IT FINISH (+2 CHORUS -1 -1)
    //   THE CONVERGENCE (main)    the faction that trusts you most waits at the Hollow's gate with a legendary gift, then Dabbah
    // TABLET "THE RECKONING" (World 4): piece 0 THE LAST ROAD, 1 STEEL FOR THE BEAST, 2 THE ALTAR, 3 WHAT FEN SAW,
    //   4 the Hollow's gate, and the KEYSTONE from Dabbah.

    // the faction that trusts the knight most (ties: the Kept, then the Concord, then the Chorus)
    public static int w4Leader() {
        int best = StoryState.KEPT;
        for (int f : new int[]{ StoryState.CONCORD, StoryState.CHORUS })
            if (StoryState.standing(f) > StoryState.standing(best)) best = f;
        return best;
    }

    public static boolean w4AtGate(int faction) { return StoryState.active("w4_heart") && w4Leader() == faction; }

    public static boolean w4StoneShows(int n) { return StoryState.at("w4_fen", 0) && !StoryState.flag("w4_stone" + n); }

    // ================================================================= quest markers

    private static String w4Marker(String id) {
        switch (id) {
            case "w4_elsa": return !StoryState.started("w4_road") ? "!w4_road" : null;
            case "w4_vale":
                if (!StoryState.started("w4_steel")) return "!w4_steel";
                if (StoryState.at("w4_steel", 1)) return "?w4_steel";
                return null;
            case "w4_ansel":
                if (!StoryState.started("w4_offering") && !StoryState.done("w4_altar")) return "!w4_offering";
                return null;
            case "w4_maud":
                if (!StoryState.started("w4_fen")) return "!w4_fen";
                if (StoryState.at("w4_fen", 1)) return "?w4_fen";
                return null;
            case "w4_altar":
                if (StoryState.active("w4_altar")) return "?w4_altar";
                if (StoryState.at("w4_offering", 0)) return "?w4_offering";
                return null;
            case "w4_stone1": case "w4_stone2": case "w4_stone3": return "?w4_fen";
            case "w4_gate": return StoryState.active("w4_heart") ? "?w4_heart" : null;
            default: return null;
        }
    }

    // ================================================================= events

    // a won fight. map = the map it was fought on
    private void w4OnVictory(String map) {
        if (map == null || !map.toLowerCase().contains("world4")) return;
        if (StoryState.at("w4_steel", 0)) {
            int n = StoryState.add("w4_steel_kills", 1);
            if (n >= 5) stage("w4_steel", 1);
            else toast("CONCORD SIEGE LINE: " + n + "/5", new Color(220, 214, 196));
        }
    }

    // a fight this story started has ended
    private void w4OnBattleEnd(String tag, boolean won) {
        if (tag.equals("w4_altar_fight") && won) {
            show(narration()
                    .narrate("THE LAST ZEALOT FALLS ACROSS THE ALTAR. THE CHANT STOPS. FAR TO THE NORTH, SOMETHING HUGE TURNS AWAY.")
                    .run(this::w4AltarDone));
        }
        if (tag.equals("w4_dabbah")) {
            if (won) {
                StoryState.set("w4_dabbah_beaten");
                complete("w4_heart");
                piece(4, StoryState.KEYSTONE);   // TABLET: Dabbah's keystone (a whole tablet opens when this text closes)
                show(narration()
                        .narrate("THE HOLLOW IS SILENT. FOR THE FIRST TIME IN GENERATIONS, NOTHING IS COUNTING.")
                        .narrate(StoryState.flag("w4_fen_known")
                                ? "SOMEWHERE IN THE DARK, A VERY OLD VOICE SAYS ONE WORD: FEN."
                                : "THE JUDGE IS GONE. NOBODY WILL EVER KNOW WHAT IT WOULD HAVE SAID.")
                        .narrate("BUT ABOVE THE CLOUDS, THE GODS WHO SENT IT ARE STILL WATCHING."));
            } else toast("THE JUDGE IS STILL WAITING. RETURN TO THE GATE WHEN YOU ARE READY.", new Color(240, 110, 100));
        }
    }

    // ================================================================= conversations

    private Dialogue w4Open(String id) {
        switch (id) {
            case "w4_elsa": return w4Elsa();
            case "w4_vale": return w4Vale();
            case "w4_ansel": return w4Ansel();
            case "w4_maud": return w4Maud();
            case "w4_altar": return w4Altar();
            case "w4_stone1": return w4Stone(1);
            case "w4_stone2": return w4Stone(2);
            case "w4_stone3": return w4Stone(3);
            case "w4_gate": return w4Gate();
            default: return narration().narrate("...");
        }
    }

    // a camp has been heard out (THE LAST ROAD counts three)
    private void w4Heard(String camp) {
        if (StoryState.flag("w4_heard_" + camp)) return;
        StoryState.set("w4_heard_" + camp);
        if (StoryState.active("w4_road")) w4CountCamps();
    }

    private void w4CountCamps() {
        int n = 0;
        for (String c : new String[]{ "vale", "ansel", "maud" }) if (StoryState.flag("w4_heard_" + c)) n++;
        StoryState.add("w4_camps", n - StoryState.count("w4_camps"));
        if (n >= 3) {
            complete("w4_road");
            gold(300);
            piece(4, 0);   // TABLET: Elsa's piece
            start("w4_altar");
        } else toast("CAMPS HEARD " + n + "/3", new Color(220, 214, 196));
    }

    // ---- Elsa of the Kept, in the square (THE LAST ROAD)
    private Dialogue w4Elsa() {
        Dialogue t = talk("ELSA", Look.ELSA);
        if (!StoryState.started("w4_road")) {
            return t.say("Knight. You came back. Most people who go into the past don't.")
                    .say("Look north. The Hollow has opened. You can feel it counting from here.")
                    .say("Everyone has come for the end. The Concord camps on the north road, the Chorus in the Granary Cloister, the Kept in the grove.")
                    .say("Each of them wants you. Hear them all before you choose who walks beside you.")
                    .choose("I'LL HEAR THEM OUT", () -> { start("w4_road"); w4CountCamps(); },
                            b -> b.say("Vale is north, Ansel is east, Maud is west. Mind what they ask of you."))
                    .choose("NOT NOW", null, b -> b.say("The Hollow will wait. It is very good at waiting."));
        }
        if (StoryState.active("w4_road")) return t.say("Vale to the north, Ansel to the east, Maud to the west. Hear them all.");
        if (StoryState.active("w4_altar")) return t.say("The Chorus has gone to the old altar in the Dry River. Something is wrong there. Go.");
        if (StoryState.active("w4_heart")) return t.say("Whoever trusts you most is waiting at the Hollow's gate. Far north. Go, knight.");
        if (StoryState.flag("w4_dabbah_beaten")) return t.say("It's quiet. I don't trust quiet.");
        return t.say("The ash is warm today. That's never a good sign.");
    }

    // ---- Captain Vale of the Concord (STEEL FOR THE BEAST)
    private Dialogue w4Vale() {
        Dialogue t = talk("CAPTAIN VALE", Look.VALE);
        int c = StoryState.standing(StoryState.CONCORD);
        if (!StoryState.started("w4_steel")) {
            t.run(() -> w4Heard("vale"))
                    .say(c >= 2 ? "The knight who helped me fill the ranks! The Concord never forgets a friend."
                            : c <= -2 ? "You. The one who emptied my ranks with whispers. ...We need every sword. Even yours."
                            : "A knight. Good. The Concord marches on the Hollow at dawn.")
                    .say("Our siege line can't move while the Hollow's beasts roam the roads. Thin them out.")
                    .choose("I'LL CLEAR THE ROAD", () -> start("w4_steel"), b -> b.say("Five of them. Then come back and we'll talk about who leads the charge."))
                    .choose("NOT NOW", null, b -> b.say("The Beast won't wait for you, knight."));
            return t;
        }
        if (StoryState.at("w4_steel", 0)) return t.say("Still " + Math.max(0, 5 - StoryState.count("w4_steel_kills")) + " beasts on the road, by my count.");
        if (StoryState.at("w4_steel", 1)) {
            return t.say("The road is clear. The men are singing for the first time in a month.")
                    .say("Take this. Forged for the Beast-slayers. You've earned it more than most of them.")
                    .run(() -> { complete("w4_steel"); piece(4, 1); standing(StoryState.CONCORD, 2); choice("CLEARED THE ROAD FOR THE CONCORD SIEGE");
                        item("CrusadersLongsword", "CRUSADER'S LONGSWORD"); gold(250); });
        }
        if (StoryState.flag("w4_rite_finished")) return t.say("You let them finish their prayer. I hope it was worth it.");
        return t.say(c >= 3 ? "When we march, knight, you ride at the front." : "Steel ends this. Nothing else ever has.");
    }

    // ---- Brother Ansel of the Hollow Chorus (THE OFFERING)
    private Dialogue w4Ansel() {
        Dialogue t = talk("BROTHER ANSEL", Look.ANSEL);
        int h = StoryState.standing(StoryState.CHORUS);
        if (!StoryState.started("w4_offering") && !StoryState.done("w4_altar")) {
            t.run(() -> w4Heard("ansel"))
                    .say(h >= 2 ? "Brother knight. The Chorus kept a place for you, as I promised." : h <= -2 ? "The thief returns. The Chorus forgives. Once."
                            : "The last winter has come, knight. We were right. We were always right.")
                    .say("This is the last of the seed. The Chorus gives it back to the earth, at the altar in the Dry River, where the Beast drank.")
                    .say("Carry it for us. A knight's hands are steadier than ours tonight.")
                    .choose("I'LL CARRY IT", () -> start("w4_offering"), b -> b.narrate("HE GIVES YOU A SMALL, HEAVY SACK. IT SMELLS OF DUST AND SUMMER."))
                    .choose("NOT NOW", null, b -> b.say("The altar will wait. The Beast, perhaps not."));
            return t;
        }
        if (!StoryState.flag("w4_heard_ansel")) t.run(() -> w4Heard("ansel"));
        if (StoryState.at("w4_offering", 0)) return t.say("The altar is in the Dry River, south-east. Go gently.");
        if (StoryState.flag("w4_rite_finished")) return t.say("The rite was sung. The judge heard. Whatever comes now is deserved.");
        if (StoryState.flag("w4_rite_stopped")) return t.say("You struck down the faithful at the altar. The Chorus will sing about that, too.");
        return t.say("Everything is deserved, knight. Even you.");
    }

    // ---- Old Maud of the Kept (WHAT FEN SAW)
    private Dialogue w4Maud() {
        Dialogue t = talk("OLD MAUD", Look.MAUD);
        if (!StoryState.started("w4_fen")) {
            t.run(() -> w4Heard("maud"))
                    .say(StoryState.flag("w1_sworn") ? "You swore to remember, knight. Now I'll ask you to." : "You came back from the past. Then you saw it. Good.")
                    .say("There was a boy called Fen. The only one who was ever kind to it. The village killed him for it.")
                    .say("We cut the true story into three stones and hid them far apart, so no one could burn all of it.")
                    .say("Read them. If you face the judge knowing what it lost, maybe you can SPEAK to it.")
                    .choose("I'LL FIND THEM", () -> start("w4_fen"), b -> b.say("The Barren Fields. The Barrows. And the last under the Chorus's own cloister."))
                    .choose("NOT NOW", null, b -> b.say("They've waited a long time. They'll wait a little longer."));
            return t;
        }
        if (!StoryState.flag("w4_heard_maud")) t.run(() -> w4Heard("maud"));
        if (StoryState.at("w4_fen", 0)) return t.say("Three stones. Fields, Barrows, Cloister. " + StoryState.count("w4_fen_stones") + " read so far.");
        if (StoryState.at("w4_fen", 1)) {
            return t.say("You've read them. All of it.")
                    .say("Then you know more than the Concord, more than the Chorus. You know what the judge was before it judged.")
                    .say("Take this. It belonged to one of the men who threw stones that day. He wore it for the rest of his life.")
                    .run(() -> { complete("w4_fen"); piece(4, 3); StoryState.set("w4_fen_known"); standing(StoryState.KEPT, 2);
                        choice("READ THE TRUE STORY OF FEN"); item("MarkedReckonersRaiment", "MARKED RECKONER'S RAIMENT"); gold(250); });
        }
        if (StoryState.flag("w4_fen_known")) return t.say("Remember him, knight. When it asks you its question, remember him.");
        return t.say("The Grove is quiet. The Kept are listening.");
    }

    // ---- the Kept's hidden stones (WHAT FEN SAW)
    private static final String[] W4_FEN = {
            "",
            "FEN, A SHEPHERD'S BOY, LEFT BREAD ON A FLAT ROCK EVERY EVENING. EVERY MORNING IT WAS GONE. HE NEVER TOLD ANYONE WHY HE SMILED.",
            "THE VILLAGE SAW THE BEAST AT THE ROCK. THEY SAW THE BOY BESIDE IT. THEY DID NOT SEE THAT HE WAS SMILING, OR THAT IT WAS EATING FROM HIS HAND.",
            "FEN STOOD BETWEEN THE TORCHES AND THE BEAST. THE STONE THAT KILLED HIM WAS THROWN BY A MAN WHO LOVED HIM. THE BEAST WATCHED IT ALL. IT COUNTED." };

    private Dialogue w4Stone(int n) {
        Dialogue t = narration();
        if (!w4StoneShows(n)) return t.narrate("A STONE BOX CARVED WITH AN OPEN EYE. EMPTY.");
        return t.narrate("A STONE BOX CARVED WITH AN OPEN EYE. INSIDE, A CARVING, AND WORDS CUT BENEATH IT:")
                .narrateThen(W4_FEN[n], () -> {
                    StoryState.set("w4_stone" + n);
                    int read = StoryState.add("w4_fen_stones", 1);
                    if (read >= 3) stage("w4_fen", 1);
                    else toast("KEPT STONES READ " + read + "/3", new Color(220, 214, 196));
                });
    }

    // ---- the altar in the Dry River (THE OFFERING / THE ALTAR)
    private Dialogue w4Altar() {
        Dialogue t = narration();
        if (StoryState.active("w4_altar")) {
            if (StoryState.at("w4_offering", 0)) t.narrate("YOU SET THE CHORUS'S SEED-GRAIN ON THE ALTAR.");
            return t.narrate("THE ZEALOTS AT THE ALTAR ARE NOT PRAYING. THEY ARE CHANTING NAMES: STREETS, WELLS, HOUSES. BRACKENFORD'S.")
                    .narrate("THE GROUND ANSWERS. FAR TO THE NORTH, SOMETHING HUGE TURNS ITS HEAD TOWARD THE TOWN.")
                    .as("A ZEALOT", null).say("It is owed, knight. Let it come and take what it is owed.")
                    .as("", null).narrate("WHAT DO YOU DO?")
                    .choose("STOP THE RITE", () -> {
                                StoryState.set("w4_rite_stopped");
                                choice("STOPPED THE CHORUS'S RITE AT THE ALTAR");
                                fight(w4Zealot(), false, "w4_altar_fight");
                            },
                            b -> b.as("A ZEALOT", null).say("Then you are the first of the debt."))
                    .choose("LET IT FINISH", () -> {
                                StoryState.set("w4_rite_finished");
                                choice("LET THE CHORUS FINISH THEIR RITE");
                            },
                            b -> b.narrate("THE CHANT RISES AND BREAKS. THE GROUND GOES STILL.")
                                    .narrate("IN THE NORTH, THE HOLLOW'S GATE BEGINS TO GLOW.")
                                    .run(this::w4AltarDone))
                    .choose("NOT YET", null, b -> b.narrate("YOU STEP BACK. THE CHANT GOES ON."));
        }
        if (StoryState.at("w4_offering", 0))
            return t.narrate("AN OLD FLAT STONE WHERE THE RIVER USED TO BEND. THE CHORUS HAS NOT GATHERED HERE YET.")
                    .narrate("(HEAR OUT ALL THREE CAMPS FIRST: THE LAST ROAD.)");
        if (StoryState.flag("w4_rite_finished")) return t.narrate("THE GRAIN IS GONE FROM THE ALTAR. THE STONE IS WARM.");
        if (StoryState.flag("w4_rite_stopped")) return t.narrate("SCATTERED GRAIN AND DARK STAINS. NOBODY HAS COME BACK FOR EITHER.");
        return t.narrate("AN OLD FLAT STONE WHERE THE RIVER USED TO BEND. THE BEAST DRANK HERE, ONCE.");
    }

    // the altar is settled, whichever way: standing, the offering, then THE CONVERGENCE
    private void w4AltarDone() {
        if (StoryState.flag("w4_rite_finished")) {
            standing(StoryState.CHORUS, 2);
            standing(StoryState.CONCORD, -1);
            standing(StoryState.KEPT, -1);
        } else {
            standing(StoryState.CONCORD, 1);
            standing(StoryState.KEPT, 1);
            standing(StoryState.CHORUS, -2);
        }
        if (StoryState.active("w4_offering")) { complete("w4_offering"); if (StoryState.flag("w4_rite_finished")) gold(250); }
        complete("w4_altar");
        piece(4, 2);   // TABLET: found under the altar stone
        start("w4_heart");
    }

    // a Hollow Chorus Zealot at the knight's level, in World 4's band
    private Enemy w4Zealot() {
        Enemy z = new NPCs.World1.HollowChorusZealot(0, new Utils.Point(0, 0));
        int lvl = Balance.spawnLevel(4, Balance.Archetype.ELITE, host.getStoryPlayer().getLevel(), rng);
        return Balance.scale(z, Balance.Archetype.ELITE, lvl);
    }

    // ---- the leader at the Hollow's gate (THE CONVERGENCE)
    private Dialogue w4Gate() {
        int f = w4Leader();
        String who = f == StoryState.CONCORD ? "CAPTAIN VALE" : f == StoryState.CHORUS ? "BROTHER ANSEL" : "OLD MAUD";
        Look look = f == StoryState.CONCORD ? Look.VALE : f == StoryState.CHORUS ? Look.ANSEL : Look.MAUD;
        Dialogue t = talk(who, look);
        if (StoryState.at("w4_heart", 0)) {
            if (f == StoryState.CONCORD)
                t.say("Every banner the Concord has left is behind you, knight. Every one.")
                        .say("Two hundred years of crusades and none of us ever stood this close. Take this. Finish it.")
                        .run(() -> item("DabbahsJudgment", "DABBAH'S JUDGMENT"));
            else if (f == StoryState.CHORUS)
                t.say("The Chorus has sung you to this gate, brother. Whatever happens beyond it is deserved.")
                        .say("Wear this. If the judge must strike, let it strike something worthy.")
                        .run(() -> item("DabbahsJudgmentAegisPlate", "DABBAH'S JUDGMENT AEGIS PLATE"));
            else
                t.say("The Kept don't fight, knight. We remember. So remember for us, in there.")
                        .say("This was carried by the last witness of the compact. It has waited a long time for a hand.")
                        .run(() -> item("WitnesssRequiem", "WITNESS'S REQUIEM"));
            if (StoryState.flag("w4_fen_known"))
                t.say("And knight... you carry Fen's story. It has never heard it told by anyone but itself.")
                        .run(() -> StoryState.set("w4_speak"));
            t.narrate("SET INTO THE GATE'S ARCH IS A PIECE OF CARVED STONE. IT COMES AWAY IN YOUR HAND.")
                    .run(() -> { piece(4, 4); stage("w4_heart", 1); });   // TABLET: the gate's piece
        }
        if (StoryState.at("w4_heart", 1) || StoryState.at("w4_heart", 0)) {
            t.say("The Hollow is open. Are you ready?")
                    .choose("ENTER THE HOLLOW", () -> fight(new NPCs.World1.Dabbah(0, new Utils.Point(0, 0)), true, "w4_dabbah"),
                            b -> b.narrate("THE GATE CLOSES BEHIND YOU. THE COUNTING STOPS. SOMETHING ENORMOUS RISES OUT OF THE EARTH."))
                    .choose("NOT YET", null, b -> b.say("It will wait. It is very good at waiting."));
        }
        return t;
    }
}