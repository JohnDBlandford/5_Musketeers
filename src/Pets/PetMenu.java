package Pets;

import BattleSystem.Balance;
import BattleSystem.BattleUI;
import Engine.GraphicsHandler;
import Engine.Key;
import Engine.KeyLocker;
import Engine.MouseInput;
import Engine.Keyboard;
import Engine.ScreenManager;
import Pets.PetSpecies.Stat;
import Pets.PetState.OwnedPet;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// PETS: every pet screen, in one overlay that PlayLevelScreen runs like the story's journal:
//   openKeeper()   THE PET KEEPER (talk to him in a guild hall): tabs EGGS / LUCK. Open 1, 3 or 8 eggs for gold, buy
//                  luck (0..999)
//   (hatching)     the egg animation: the eggs shake, crack, burst in their rarity's colour and reveal what was inside
//   openPets()     the P key: tabs PETS / PET INDEX / SYNERGY
//                    PETS       1 / 2 / 3 equip (slot 1 = the fighter), 0 unequip, N rename, X release
//                    PET INDEX  every pet in the game; ones you haven't found are dark shapes
//                    SYNERGY    the bonuses for the mix of pets equipped (3 cats, 3 from one egg, ...) and which are on
// Keys everywhere: arrows or WASD to move, Q / E to change tab, ENTER to choose, ESC (or P) to close.
// update() returns true while something is open, so the world waits. drawFollower() draws the fighting pet trotting
// after the knight on the map; drawNotices() shows "EMBER FOX REACHED LV 5" and the like.
public final class PetMenu {
    public interface Host {
        void closePetMenu();   // unlock the knight
    }

    private enum Mode { CLOSED, KEEPER, HATCH, PETS, NAMING, CONFIRM }

    private final Host host;
    private final KeyLocker keys = new KeyLocker();
    private final Random rng = new Random();
    private Mode mode = Mode.CLOSED, back = Mode.CLOSED;
    private int frame;

    // keeper
    private int keeperTab, eggSel = 1, countSel;      // countSel: 0 = 1, 1 = 3, 2 = 8
    private static final int[] COUNTS = { 1, 3, 8 };
    private static final int[] LUCK_STEPS = { 1, 10, 100, 999 };   // the last one = MAX (as much as the gold pays for)

    // pet screen
    private int petTab, petSel, indexSel, listScroll;
    private static final String[] PET_TABS = { "PETS", "PET INDEX", "SYNERGY" };
    private int synSel;
    private static final String[] KEEPER_TABS = { "EGGS", "LUCK", "STORAGE" };

    // the pet list's order: by name (A-Z), by rarity (legendary first) or by level (highest first). F changes it
    private int sortMode;
    private static final String[] SORTS = { "NAME", "RARITY", "LEVEL" };

    // hatching
    private List<OwnedPet> hatchedPets;
    private int hatchWorld, hatchT;
    private boolean[] hatchNew;

    // naming
    private final StringBuilder typed = new StringBuilder();
    private final Object typedLock = new Object();
    private KeyEventDispatcher typing;
    private int namingUid;

    // confirm release / scrap
    private String confirmText;
    private Runnable confirmYes;

    // notices at the bottom of the screen
    private final List<String> notices = new ArrayList<>();
    private int noticeT;
    private String message;
    private int messageT;

    // the follower: the knight's last positions in the world
    private final float[] trailX = new float[24], trailY = new float[24];
    private int trailN;
    private boolean followerLeft;

    private static final Color PANEL = new Color(14, 12, 14), FRAME = new Color(214, 178, 110), IRON = new Color(52, 46, 44);
    private static final Color TEXT = new Color(230, 222, 205), DIM = new Color(150, 140, 125), GOLD = new Color(230, 190, 60);
    private static final Color SEL = new Color(70, 52, 24), CARD = new Color(24, 20, 20), BAD = new Color(230, 90, 80);

    private static final Key[] ALL_KEYS = { Key.UP, Key.DOWN, Key.LEFT, Key.RIGHT, Key.W, Key.A, Key.S, Key.D, Key.ENTER,
            Key.ESC, Key.O, Key.Q, Key.E, Key.N, Key.H, Key.X, Key.F, Key.U, Key.Y, Key.ONE, Key.TWO, Key.THREE, Key.ZERO, Key.SPACE };

    public PetMenu(Host host) {
        this.host = host;
        for (Key k : ALL_KEYS) keys.lockKey(k);
    }

    public boolean isOpen() { return mode != Mode.CLOSED; }

    public void openKeeper() { open(Mode.KEEPER); }

    public void openPets() { open(Mode.PETS); }

    private void open(Mode m) {
        mode = m;
        for (Key k : ALL_KEYS) keys.lockKey(k);   // the key that opened it must not act straight away
        holdT.clear();
        MouseInput.pollWheel();   // forget wheel turns from before it opened
    }

    private void close() {
        stopTyping();
        mode = Mode.CLOSED;
        host.closePetMenu();
    }

    // a key pressed this frame (not held over from before)
    private boolean pressed(Key k) {
        if (Keyboard.isKeyDown(k) && !keys.isKeyLocked(k)) {
            keys.lockKey(k);
            return true;
        }
        return false;
    }

    private boolean up() { return repeat(Key.UP) | repeat(Key.W); }
    private boolean down() { return repeat(Key.DOWN) | repeat(Key.S); }
    private boolean left() { return repeat(Key.LEFT) | repeat(Key.A); }
    private boolean right() { return repeat(Key.RIGHT) | repeat(Key.D); }

    // QOL: holding an arrow (or WASD) keeps moving: once on the press, then after REPEAT_DELAY frames every REPEAT_EVERY frames
    private static final int REPEAT_DELAY = 16, REPEAT_EVERY = 4;   // at 60 fps: a quarter second, then 15 steps a second
    private final java.util.EnumMap<Key, Integer> holdT = new java.util.EnumMap<>(Key.class);

    private boolean repeat(Key k) {
        if (!Keyboard.isKeyDown(k)) { holdT.remove(k); return false; }
        if (keys.isKeyLocked(k) && !holdT.containsKey(k)) return false;   // still held from before (e.g. the key that opened this)
        int t = holdT.merge(k, 1, Integer::sum);
        if (t == 1) { keys.lockKey(k); return true; }
        return t > REPEAT_DELAY && (t - REPEAT_DELAY) % REPEAT_EVERY == 0;
    }

    // QOL: mouse-wheel notches this frame (down = positive)
    private int wheel;

    private void say(String m) { message = m; messageT = 150; }

    // a line at the bottom of the map: level-ups, new eggs unlocked
    public void notice(String line) { notices.add(line); if (notices.size() == 1) noticeT = 180; }

    // ================================================================= update

    public boolean update() {
        frame++;
        for (String n : PetState.takeNotices()) notice(n);
        if (messageT > 0) messageT--;
        if (!notices.isEmpty() && --noticeT <= 0) { notices.remove(0); noticeT = 180; }
        for (Key k : ALL_KEYS) if (Keyboard.isKeyUp(k)) keys.unlockKey(k);
        wheel = mode == Mode.CLOSED ? 0 : MouseInput.pollWheel();   // QOL
        switch (mode) {
            case KEEPER: updateKeeper(); return true;
            case HATCH: updateHatch(); return true;
            case PETS: updatePets(); return true;
            case NAMING: updateNaming(); return true;
            case CONFIRM: updateConfirm(); return true;
            default: return false;
        }
    }

    // ---------------------------------------------------------------- the keeper's shop
    private void updateKeeper() {
        if (pressed(Key.ESC) || pressed(Key.O)) { close(); return; }
        if (pressed(Key.Q)) { keeperTab = (keeperTab + 2) % 3; countSel = Math.min(countSel, 2); }
        if (pressed(Key.E)) { keeperTab = (keeperTab + 1) % 3; countSel = Math.min(countSel, 2); }
        if (keeperTab == 2) {   // STORAGE
            if (pressed(Key.ENTER)) {
                if (PetState.storage() >= PetState.MAX_STORAGE) say("STORAGE IS ALREADY " + PetState.MAX_STORAGE);
                else if (PetState.upgradeStorage()) say("STORAGE IS NOW " + PetState.storage());
                else say("NOT ENOUGH GOLD (" + PetState.storageCost() + ")");
            }
            return;
        }
        if (keeperTab == 0) {
            if (left()) eggSel = Math.max(1, eggSel - 1);
            if (right()) eggSel = Math.min(PetSpecies.EGGS, eggSel + 1);
            if (up()) countSel = Math.max(0, countSel - 1);
            if (down()) countSel = Math.min(2, countSel + 1);
            if (pressed(Key.ENTER)) {
                int n = COUNTS[countSel];
                String why = PetState.cantOpenEgg(eggSel, n);
                if (why != null) { say(why); return; }
                startHatch(PetState.hatch(eggSel, n, rng), eggSel);
            }
        } else {
            if (up()) countSel = Math.max(0, countSel - 1);
            if (down()) countSel = Math.min(3, countSel + 1);
            if (pressed(Key.ENTER)) {
                if (PetState.luck() >= PetState.MAX_LUCK) { say("LUCK IS ALREADY 999"); return; }
                int got = PetState.buyLuck(LUCK_STEPS[countSel]);
                say(got > 0 ? "+" + got + " LUCK" : "NOT ENOUGH GOLD");
            }
        }
    }

    // ---------------------------------------------------------------- hatching
    private void startHatch(List<OwnedPet> pets, int world) {
        hatchedPets = pets;
        hatchWorld = world;
        hatchT = 0;
        hatchNew = new boolean[pets.size()];
        back = Mode.KEEPER;
        mode = Mode.HATCH;
    }

    private int hatchCount() { return hatchedPets.size(); }

    private static final int SHAKE = 70, BURST = 16, STAGGER = 14;

    // when item i reveals
    private int revealAt(int i) { return i * STAGGER + SHAKE + BURST; }

    private void updateHatch() {
        hatchT++;
        // mark each one seen the moment it is revealed (so "NEW!" shows for first finds)
        for (int i = 0; i < hatchCount(); i++)
            if (hatchT == revealAt(i)) {
                hatchNew[i] = PetState.markSeen(hatchedPets.get(i).species);
            }
        boolean allDone = hatchT >= revealAt(hatchCount() - 1) + 20;
        if (pressed(Key.ENTER) || pressed(Key.SPACE) || pressed(Key.ESC)) {
            if (!allDone) {   // skip to the end
                for (int i = 0; i < hatchCount(); i++)
                    if (hatchT < revealAt(i))
                        hatchNew[i] = PetState.markSeen(hatchedPets.get(i).species);
                hatchT = revealAt(hatchCount() - 1) + 20;
            } else mode = back;
        }
    }

    // ---------------------------------------------------------------- the pet screen
    private void updatePets() {
        if (pressed(Key.ESC) || pressed(Key.O)) { close(); return; }
        if (pressed(Key.Q)) { petTab = (petTab + 2) % 3; listScroll = 0; }
        if (pressed(Key.E)) { petTab = (petTab + 1) % 3; listScroll = 0; }
        List<OwnedPet> pets = sortedPets();
        if (petTab == 0 && pressed(Key.F)) {   // change the order, keeping the same pet selected
            OwnedPet keep = pets.isEmpty() ? null : pets.get(Math.min(petSel, pets.size() - 1));
            sortMode = (sortMode + 1) % SORTS.length;
            pets = sortedPets();
            if (keep != null) petSel = pets.indexOf(keep);
            say("SORTED BY " + SORTS[sortMode]);
        }
        switch (petTab) {
            case 0: {
                if (pets.isEmpty()) return;
                if (up()) petSel = Math.max(0, petSel - 1);
                if (down()) petSel = Math.min(pets.size() - 1, petSel + 1);
                if (wheel != 0) petSel = Math.max(0, Math.min(pets.size() - 1, petSel + wheel));   // QOL: the mouse wheel
                petSel = Math.min(petSel, pets.size() - 1);
                OwnedPet p = pets.get(petSel);
                if (pressed(Key.ONE)) { PetState.equip(p.uid, 0); say(p.displayName() + " WILL FIGHT BESIDE YOU"); }
                if (pressed(Key.TWO)) { PetState.equip(p.uid, 1); say(p.displayName() + " EQUIPPED (SLOT 2)"); }
                if (pressed(Key.THREE)) { PetState.equip(p.uid, 2); say(p.displayName() + " EQUIPPED (SLOT 3)"); }
                if (pressed(Key.ZERO)) { PetState.unequip(p.uid); say(p.displayName() + " UNEQUIPPED"); }
                if (pressed(Key.N)) startNaming(p);
                if (pressed(Key.X)) {
                    int uid = p.uid;
                    confirm("RELEASE " + p.displayName() + " FOR " + PetState.releaseValue(p) + " GOLD?", () -> {
                        int g = PetState.release(uid);
                        say("RELEASED. +" + g + " GOLD");
                    });
                }
                break;
            }
            case 2: {   // the synergy list
                if (up()) synSel = Math.max(0, synSel - 1);
                if (down()) synSel = Math.min(Synergy.values().length - 1, synSel + 1);
                if (wheel != 0) synSel = Math.max(0, Math.min(Synergy.values().length - 1, synSel + wheel));   // QOL
                break;
            }
            default: {   // the pet index: a 5 x 4 grid
                moveIndex();
                if (wheel != 0) indexSel = Math.max(0, Math.min(indexOrder().length - 1, indexSel + wheel * (indexSel < FIRST_PAGE ? 5 : DRAGON_COLS)));   // QOL: a row per notch
                break;
            }
        }
    }

    private void confirm(String text, Runnable yes) {
        confirmText = text;
        confirmYes = yes;
        back = mode;
        mode = Mode.CONFIRM;
    }

    private void updateConfirm() {
        if (pressed(Key.Y) || pressed(Key.ENTER)) { confirmYes.run(); mode = back; }
        else if (pressed(Key.N) || pressed(Key.ESC)) mode = back;
    }

    // ---------------------------------------------------------------- naming (typed straight from the keyboard)
    private void startNaming(OwnedPet p) {
        namingUid = p.uid;
        synchronized (typedLock) { typed.setLength(0); typed.append(p.nickname); }
        typing = e -> {
            if (e.getID() == KeyEvent.KEY_TYPED) {
                char c = e.getKeyChar();
                synchronized (typedLock) {
                    if (c == '\b') { if (typed.length() > 0) typed.setLength(typed.length() - 1); }
                    else if (c >= 32 && typed.length() < PetState.NICK_MAX) {
                        String ok = PetState.cleanNick(String.valueOf(c).equals(" ") ? "A" : String.valueOf(c));
                        if (c == ' ') typed.append(' ');
                        else if (!ok.isEmpty()) typed.append(ok);
                    }
                }
            }
            return false;
        };
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(typing);
        back = Mode.PETS;
        mode = Mode.NAMING;
    }

    private void stopTyping() {
        if (typing != null) KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(typing);
        typing = null;
    }

    private void updateNaming() {
        if (pressed(Key.ESC)) { stopTyping(); mode = back; return; }
        if (pressed(Key.ENTER)) {
            OwnedPet p = PetState.pet(namingUid);
            String name;
            synchronized (typedLock) { name = PetState.cleanNick(typed.toString()); }
            if (p != null) { p.nickname = name; say(name.isEmpty() ? "NICKNAME REMOVED" : "NOW CALLED " + name); }
            stopTyping();
            mode = back;
        }
    }

    // ================================================================= drawing

    public void draw(GraphicsHandler gh) {
        switch (mode) {
            case KEEPER: drawKeeper(gh); break;
            case HATCH: drawHatch(gh); break;
            case PETS: drawPets(gh); break;
            case NAMING: drawPets(gh); drawNaming(gh); break;
            case CONFIRM: if (back == Mode.KEEPER) drawKeeper(gh); else drawPets(gh); drawConfirm(gh); break;
            default: return;
        }
        if (messageT > 0 && message != null) {
            int w = ScreenManager.getScreenWidth(), h = ScreenManager.getScreenHeight();
            int tw = BattleUI.textW(message, 2) + 30;
            gh.drawFilledRectangleWithBorder(w / 2 - tw / 2, h - 86, tw, 28, new Color(30, 22, 16), FRAME, 2);
            BattleUI.textCenter(gh, message, w / 2, h - 78, 2, GOLD);
        }
    }

    private Graphics2D g2(GraphicsHandler gh) { return gh.getGraphics(); }

    private void img(GraphicsHandler gh, BufferedImage im, int x, int y, int scale, boolean flip) {
        Graphics2D g = g2(gh);
        int w = PetArt.SIZE * scale, h = Math.round(PetArt.SIZE * scale * im.getHeight() / (float) im.getWidth());
        while (w * 2 <= im.getWidth()) im = PetArt.half(im);   // drawn at half size or less: use the crisp smaller copy
        boolean shrink = w < im.getWidth();   // drawn smaller than it was painted: smooth it so no pixels are lost
        if (shrink) g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if (flip) g.drawImage(im, x + w, y, -w, h, null);
        else g.drawImage(im, x, y, w, h, null);
        if (shrink) g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    }

    private void frameAndTitle(GraphicsHandler gh, String title, String[] tabs, int tab) {
        int w = ScreenManager.getScreenWidth(), h = ScreenManager.getScreenHeight();
        gh.drawFilledRectangle(0, 0, w, h, new Color(0, 0, 0, 170));
        gh.drawFilledRectangleWithBorder(30, 30, w - 60, h - 60, PANEL, FRAME, 3);
        BattleUI.text(gh, title, 54, 48, 3, TEXT);
        String goldText = PetState.gold() + " GOLD";
        BattleUI.textRight(gh, goldText, w - 54, 52, 2, GOLD);
        int x = 54;
        for (int i = 0; i < tabs.length; i++) {
            int tw = BattleUI.textW(tabs[i], 2) + 20;
            gh.drawFilledRectangleWithBorder(x, 84, tw, 26, i == tab ? SEL : CARD, i == tab ? FRAME : IRON, 2);
            BattleUI.text(gh, tabs[i], x + 10, 91, 2, i == tab ? GOLD : DIM);
            x += tw + 8;
        }
        BattleUI.textRight(gh, "Q / E: TAB", w - 54, 92, 1, DIM);
    }

    private void hint(GraphicsHandler gh, String text) {
        int w = ScreenManager.getScreenWidth(), h = ScreenManager.getScreenHeight();
        BattleUI.textCenter(gh, text, w / 2, h - 50, 1, DIM);
    }

    // ---------------------------------------------------------------- the keeper
    private void drawKeeper(GraphicsHandler gh) {
        int w = ScreenManager.getScreenWidth();
        frameAndTitle(gh, "THE PET KEEPER", KEEPER_TABS, keeperTab);
        if (keeperTab == 1) { drawLuck(gh); return; }
        if (keeperTab == 2) { drawStorage(gh); return; }
        // the 5 eggs
        int eggs = PetSpecies.EGGS;
        int cw = (w - 120 - (eggs - 1) * 12) / eggs;
        for (int world = 1; world <= eggs; world++) {
            int x = 60 + (world - 1) * (cw + 12), y = 124;
            boolean sel = world == eggSel, open = PetState.isUnlocked(world);
            gh.drawFilledRectangleWithBorder(x, y, cw, 150, sel ? SEL : CARD, sel ? FRAME : IRON, 2);
            int bob = sel ? (int) Math.round(Math.sin(frame * 0.12) * 3) : 0;
            BufferedImage im = PetArt.egg(world, 0);
            if (open) img(gh, im, x + cw / 2 - 32, y + 10 + bob, 2, false);
            else { img(gh, im, x + cw / 2 - 32, y + 10, 2, false); gh.drawFilledRectangle(x + 2, y + 2, cw - 4, 80, new Color(14, 12, 14, 200)); }
            BattleUI.textCenter(gh, PetSpecies.ofWorld(world).length + " PETS", x + cw / 2, y + 86, 1, DIM);
            String name = PetSpecies.eggName(world);
            BattleUI.textCenter(gh, name, x + cw / 2, y + 104, 1, open ? TEXT : DIM);
            BattleUI.textCenter(gh, open ? PetState.eggCost(world, 1) + " GOLD EACH" : PetState.lockedText(world),
                    x + cw / 2, y + 122, 1, open ? GOLD : BAD);
        }
        // how many
        int y = 290;
        for (int i = 0; i < 3; i++) {
            int n = COUNTS[i], cost = PetState.eggCost(eggSel, n);
            boolean sel = i == countSel;
            gh.drawFilledRectangleWithBorder(60, y + i * 36, 250, 30, sel ? SEL : CARD, sel ? FRAME : IRON, 2);
            BattleUI.text(gh, "OPEN " + n, 74, y + i * 36 + 8, 2, sel ? GOLD : TEXT);
            BattleUI.textRight(gh, cost + " G", 300, y + i * 36 + 8, 2, cost <= PetState.gold() ? GOLD : BAD);
        }
        // what's inside, at the current luck
        int ox = 340;
        gh.drawFilledRectangleWithBorder(ox, y, w - 60 - ox + 30 - 30, 160, CARD, IRON, 2);
        BattleUI.text(gh, "INSIDE (LUCK " + PetState.luck() + ")", ox + 12, y + 10, 1, DIM);
        float[] odds = PetState.odds();
        for (int r = 0; r < 5; r++) {
            int ry = y + 30 + r * 25;
            String nm;
            BufferedImage icon;
            Rarity rar = Rarity.values()[r];
            PetSpecies[] pool = PetSpecies.ofWorld(eggSel, rar);
            if (pool.length == 1) {
                PetSpecies s = pool[0];
                nm = PetState.seen(s) ? s.name : "???";
                icon = PetState.seen(s) ? PetArt.pet(s, 0) : PetArt.silhouette(s);
            } else {   // the DRAGON EGG: several pets per rarity. Their icons take turns; the text counts the ones found
                PetSpecies s = pool[(frame / 50) % pool.length];
                int found = 0;
                for (PetSpecies q : pool) if (PetState.seen(q)) found++;
                nm = pool.length + " PETS  (" + found + " FOUND)";
                icon = PetState.seen(s) ? PetArt.pet(s, 0) : PetArt.silhouette(s);
            }
            img(gh, icon, ox + 10, ry - 6, 1, false);
            BattleUI.text(gh, rar.label, ox + 48, ry + 2, 1, rar.color);
            BattleUI.text(gh, nm, ox + 140, ry + 2, 1, TEXT);
            BattleUI.textRight(gh, String.format("%.1f%%", odds[r]), ox + w - 60 - ox - 12, ry + 2, 1, GOLD);
        }
        hint(gh, "LEFT / RIGHT: EGG   UP / DOWN: HOW MANY   ENTER: OPEN   ESC: LEAVE");
    }

    // the STORAGE tab: how many pets fit, and the next upgrade
    private void drawStorage(GraphicsHandler gh) {
        int w = ScreenManager.getScreenWidth();
        int have = PetState.pets().size(), room = PetState.storage(), max = PetState.MAX_STORAGE;
        BattleUI.text(gh, "PET STORAGE", 60, 130, 3, TEXT);
        BattleUI.textRight(gh, room + " / " + max, w - 60, 130, 3, GOLD);
        gh.drawFilledRectangleWithBorder(60, 170, w - 120, 18, CARD, IRON, 2);
        gh.drawFilledRectangle(62, 172, (w - 124) * room / max, 14, new Color(110, 150, 230));
        gh.drawFilledRectangle(62, 172, (w - 124) * Math.min(have, room) / max, 14, new Color(200, 170, 90));
        BattleUI.text(gh, "YOU HAVE " + have + " PETS. ROOM FOR " + room + ". EACH UPGRADE ADDS " + PetState.STORAGE_STEP + ".", 60, 200, 1, DIM);
        boolean full = room >= max;
        int cost = PetState.storageCost();
        gh.drawFilledRectangleWithBorder(60, 230, 360, 40, SEL, FRAME, 2);
        BattleUI.text(gh, full ? "STORAGE IS FULL SIZE" : "+" + PetState.STORAGE_STEP + " ROOM", 74, 243, 2, GOLD);
        if (!full) BattleUI.textRight(gh, cost + " G", 410, 243, 2, cost <= PetState.gold() ? GOLD : BAD);
        hint(gh, full ? "ESC: LEAVE" : "ENTER: UPGRADE   Q / E: TAB   ESC: LEAVE");
    }

    private void drawLuck(GraphicsHandler gh) {
        int w = ScreenManager.getScreenWidth();
        int luck = PetState.luck();
        BattleUI.text(gh, "LUCK", 60, 130, 3, TEXT);
        BattleUI.textRight(gh, luck + " / " + PetState.MAX_LUCK, w - 60, 130, 3, GOLD);
        gh.drawFilledRectangleWithBorder(60, 170, w - 120, 18, CARD, IRON, 2);
        gh.drawFilledRectangle(62, 172, (w - 124) * luck / PetState.MAX_LUCK, 14, new Color(90, 200, 120));
        BattleUI.text(gh, "LUCK MAKES RARER PETS MORE LIKELY. IT IS KEPT FOREVER.", 60, 200, 1, DIM);
        for (int i = 0; i < 4; i++) {
            boolean max = i == 3;
            // MAX: as much as the gold pays for (at least 1, so the price shows even when broke)
            int n = max ? Math.max(1, PetState.affordableLuck(PetState.MAX_LUCK)) : LUCK_STEPS[i];
            n = Math.min(n, PetState.MAX_LUCK - luck);
            int cost = PetState.luckCost(Math.max(1, n));
            boolean sel = i == countSel;
            gh.drawFilledRectangleWithBorder(60, 230 + i * 40, 300, 32, sel ? SEL : CARD, sel ? FRAME : IRON, 2);
            BattleUI.text(gh, max ? "MAX (+" + Math.max(0, n) + ")" : "+" + LUCK_STEPS[i] + " LUCK", 74, 240 + i * 40, 2, sel ? GOLD : TEXT);
            BattleUI.textRight(gh, n <= 0 ? "FULL" : cost + " G", 350, 240 + i * 40, 2, n > 0 && cost <= PetState.gold() ? GOLD : BAD);
        }
        float[] odds = PetState.odds();
        int ox = 400;
        gh.drawFilledRectangleWithBorder(ox, 230, w - 60 - ox, 196, CARD, IRON, 2);
        BattleUI.text(gh, "THE ODDS NOW", ox + 12, 240, 1, DIM);
        // the bars stop well before the numbers (the biggest chance fills the bar area)
        float most = 1f;
        for (float o : odds) most = Math.max(most, o);
        int barX = ox + 150, barMax = (w - 60 - 12 - 56) - barX;
        for (int r = 0; r < 5; r++) {
            Rarity rar = Rarity.values()[r];
            int ry = 266 + r * 30;
            BattleUI.text(gh, rar.label, ox + 12, ry, 2, rar.color);
            int bw = Math.round(barMax * odds[r] / most);
            gh.drawFilledRectangle(barX, ry + 2, Math.max(2, bw), 12, rar.color);
            BattleUI.textRight(gh, String.format("%.1f%%", odds[r]), w - 72, ry + 2, 1, TEXT);
        }
        hint(gh, "UP / DOWN: AMOUNT   ENTER: BUY   ESC: LEAVE");
    }

    // ---------------------------------------------------------------- hatching
    private void drawHatch(GraphicsHandler gh) {
        int w = ScreenManager.getScreenWidth(), h = ScreenManager.getScreenHeight();
        Graphics2D g = g2(gh);
        gh.drawFilledRectangle(0, 0, w, h, new Color(8, 6, 10, 235));
        int n = hatchCount();
        int scale = n == 1 ? 8 : 4;
        int cell = PetArt.SIZE * scale + (n == 1 ? 40 : 24);
        int cols = n <= 3 ? n : 4, rows = (n + cols - 1) / cols;
        int x0 = w / 2 - cols * cell / 2, y0 = h / 2 - rows * (cell + 30) / 2 - 20;
        for (int i = 0; i < n; i++) {
            int cx = x0 + (i % cols) * cell + cell / 2, cy = y0 + (i / cols) * (cell + 30) + cell / 2;
            int t = hatchT - i * STAGGER;
            Rarity rar = hatchedPets.get(i).species.rarity;
            int size = PetArt.SIZE * scale;
            if (t < SHAKE) {   // shaking harder and cracking
                float k = Math.max(0, t) / (float) SHAKE;
                int shake = (int) Math.round(Math.sin(t * (0.6 + k)) * (1 + k * 6));
                int stage = k < 0.3f ? 0 : k < 0.6f ? 1 : k < 0.85f ? 2 : 3;
                BufferedImage im = PetArt.egg(hatchWorld, stage);
                if (k > 0.6f) glow(g, cx, cy, size * 0.7f * k, rar.color, (int) (90 * k));
                img(gh, im, cx - size / 2 + shake, cy - size / 2, scale, false);
            } else if (t < SHAKE + BURST) {   // the burst
                float k = (t - SHAKE) / (float) BURST;
                rays(g, cx, cy, size * (0.6f + k), rar.color, (int) (255 * (1 - k * 0.5f)), t);
                glow(g, cx, cy, size * (0.5f + k * 0.8f), Color.WHITE, (int) (230 * (1 - k)));
            } else {   // revealed
                int rt = t - SHAKE - BURST;
                float pop = Math.min(1f, rt / 8f);
                int s = Math.max(1, Math.round(scale * (0.6f + 0.4f * pop) + (rt < 6 ? 0.5f : 0)));
                if (rar.ordinal() >= 2) rays(g, cx, cy, size * 0.75f, rar.color, rar.ordinal() >= 3 ? 120 : 60, t);
                glow(g, cx, cy, size * 0.55f, rar.color, 70);
                PetSpecies hs = hatchedPets.get(i).species;
                BufferedImage im = PetArt.pet(hs, (frame / 20) % 2);
                if (rt < 70 && PetArt.hasAnim(hs) && PetArt.hasAura(hs)) im = PetArt.frame(hs, PetArt.F_AURA + (rt / 6) % 3);   // DRAGON EGG: it powers up
                int ds = PetArt.SIZE * s;
                img(gh, im, cx - ds / 2, cy - ds / 2, s, false);
                String name = hatchedPets.get(i).species.name;
                BattleUI.textCenter(gh, name, cx, cy + size / 2 + 4, n == 1 ? 2 : 1, TEXT);
                BattleUI.textCenter(gh, rar.label, cx, cy + size / 2 + (n == 1 ? 26 : 16), 1, rar.color);
                if (hatchNew[i] && (frame / 15) % 2 == 0) BattleUI.textCenter(gh, "NEW!", cx, cy - size / 2 - 6, n == 1 ? 2 : 1, GOLD);
            }
        }
        // a legendary shakes the whole screen with light when it appears
        for (int i = 0; i < n; i++) {
            Rarity rar = hatchedPets.get(i).species.rarity;
            int t = hatchT - revealAt(i);
            if (rar == Rarity.LEGENDARY && t >= 0 && t < 30) gh.drawFilledRectangle(0, 0, w, h, new Color(255, 220, 120, (30 - t) * 5));
        }
        boolean done = hatchT >= revealAt(n - 1) + 20;
        BattleUI.textCenter(gh, done ? "ENTER: CONTINUE" : "ENTER: SKIP", w / 2, h - 50, 2, done ? GOLD : DIM);
        String title = PetSpecies.eggName(hatchWorld) + " x" + n;
        BattleUI.textCenter(gh, title, w / 2, 40, 2, TEXT);
    }

    private static void glow(Graphics2D g, int cx, int cy, float r, Color c, int alpha) {
        if (r <= 1 || alpha <= 0) return;
        java.awt.Paint old = g.getPaint();
        g.setPaint(new java.awt.RadialGradientPaint(new java.awt.geom.Point2D.Float(cx, cy), r, new float[]{ 0f, 1f },
                new Color[]{ new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.min(255, alpha)), new Color(c.getRed(), c.getGreen(), c.getBlue(), 0) }));
        g.fillOval(Math.round(cx - r), Math.round(cy - r), Math.round(r * 2), Math.round(r * 2));
        g.setPaint(old);
    }

    private static void rays(Graphics2D g, int cx, int cy, float r, Color c, int alpha, int t) {
        g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha))));
        for (int k = 0; k < 12; k++) {
            double a1 = k * Math.PI / 6 + t * 0.02, a2 = a1 + 0.12;
            g.fillPolygon(new int[]{ cx, cx + (int) (Math.cos(a1) * r), cx + (int) (Math.cos(a2) * r) },
                    new int[]{ cy, cy + (int) (Math.sin(a1) * r), cy + (int) (Math.sin(a2) * r) }, 3);
        }
    }

    // ---------------------------------------------------------------- the pet screen
    private void drawPets(GraphicsHandler gh) {
        frameAndTitle(gh, "PETS", PET_TABS, petTab);
        switch (petTab) {
            case 0: drawPetList(gh); break;
            case 1: drawIndex(gh); break;
            default: drawSynergies(gh); break;
        }
    }

    // a scrolling list on the left; returns the first visible index
    private int listStart(int sel, int count, int rows) {
        if (sel < listScroll) listScroll = sel;
        if (sel >= listScroll + rows) listScroll = sel - rows + 1;
        listScroll = Math.max(0, Math.min(listScroll, Math.max(0, count - rows)));
        return listScroll;
    }

    private void drawPetList(GraphicsHandler gh) {
        int w = ScreenManager.getScreenWidth(), h = ScreenManager.getScreenHeight();
        List<OwnedPet> pets = sortedPets();
        // the 3 slots across the top
        for (int s = 0; s < 3; s++) {
            OwnedPet p = PetState.equippedPet(s);
            int x = 60 + s * 140;
            gh.drawFilledRectangleWithBorder(x, 120, 132, 40, CARD, s == 0 ? FRAME : IRON, 2);
            BattleUI.text(gh, s == 0 ? "1 FIGHTER" : (s + 1) + " BONUS", x + 38, 125, 1, s == 0 ? GOLD : DIM);
            if (p != null) {
                img(gh, PetArt.pet(p.species, 0), x + 2, 128, 1, false);
                String nm = p.displayName();
                BattleUI.text(gh, nm.length() > 14 ? nm.substring(0, 14) : nm, x + 38, 137, 1, TEXT);
                BattleUI.text(gh, "LV " + p.level, x + 38, 148, 1, DIM);
            } else BattleUI.text(gh, "EMPTY", x + 36, 140, 1, DIM);
        }
        BattleUI.text(gh, pets.size() + " / " + PetState.storage(), 488, 128, 1, DIM);
        BattleUI.text(gh, "SORT: " + SORTS[sortMode] + " (F)", 488, 144, 1, GOLD);
        // the synergies that are on
        List<Synergy> on = Synergy.activeNow();
        StringBuilder sy = new StringBuilder(on.isEmpty() ? "NO SYNERGY (SEE THE SYNERGY TAB)" : "SYNERGY: ");
        for (int i = 0; i < on.size(); i++) sy.append(i > 0 ? ", " : "").append(on.get(i).name);
        BattleUI.text(gh, sy.toString(), 60, 164, 1, on.isEmpty() ? DIM : GOLD);
        if (pets.isEmpty()) {
            BattleUI.text(gh, "NO PETS YET.", 60, 190, 2, DIM);
            BattleUI.text(gh, "THE PET KEEPER IN THE GUILD HALL SELLS EGGS.", 60, 220, 1, DIM);
            hint(gh, "ESC / O: CLOSE");
            return;
        }
        int rows = (h - 260) / 22, start = listStart(petSel, pets.size(), rows);
        for (int i = start; i < Math.min(pets.size(), start + rows); i++) {
            OwnedPet p = pets.get(i);
            int y = 182 + (i - start) * 22;
            boolean sel = i == petSel;
            if (sel) gh.drawFilledRectangleWithBorder(56, y - 3, 300, 20, SEL, FRAME, 1);
            int slot = PetState.slotOf(p.uid);
            BattleUI.text(gh, slot < 0 ? " " : String.valueOf(slot + 1), 62, y, 1, GOLD);
            BattleUI.text(gh, p.displayName(), 80, y, 1, p.species.rarity.color);
            BattleUI.textRight(gh, "LV " + p.level, 342, y, 1, TEXT);
        }
        drawScrollBar(gh, 360, 179, rows * 22, start, rows, pets.size());   // QOL
        drawPetDetail(gh, pets.get(petSel), 380, 176, w - 60 - 380 + 30 - 30, h - 260);
        hint(gh, "SCROLL / HOLD UP-DOWN  1/2/3: EQUIP  0: UNEQUIP  N: RENAME  X: RELEASE  F: SORT  O: CLOSE");
    }

    // QOL: a scroll bar beside a list, so it is clear there is more above or below. Bright gold, with arrows at the ends that
    // pulse while there is more to see in that direction. (x, y, height) = the track; first = the top row shown.
    private void drawScrollBar(GraphicsHandler gh, int x, int y, int h, int first, int rows, int count) {
        if (count <= rows) return;   // everything fits: no bar
        int w = 10;
        gh.drawFilledRectangleWithBorder(x, y, w, h, PANEL, IRON, 1);
        int thumbH = Math.max(18, h * rows / count);
        int thumbY = y + (h - thumbH) * first / Math.max(1, count - rows);
        gh.drawFilledRectangleWithBorder(x + 1, thumbY, w - 2, thumbH, GOLD, FRAME, 1);
        int pulse = 140 + (int) (115 * Math.abs(Math.sin(frame * 0.08)));
        Color more = new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), pulse);
        if (first > 0) BattleUI.textCenter(gh, "^", x + w / 2 + 1, y - 12, 1, more);
        if (first + rows < count) {
            BattleUI.textCenter(gh, "v", x + w / 2 + 1, y + h + 3, 1, more);
            BattleUI.textCenter(gh, (count - first - rows) + " MORE", x - 150, y + h + 3, 1, more);
        }
    }

    // the pets in the order chosen with F (the saved order is never changed)
    private List<OwnedPet> sortedPets() {
        List<OwnedPet> out = new ArrayList<>(PetState.pets());
        java.util.Comparator<OwnedPet> byName = java.util.Comparator.comparing(OwnedPet::displayName);
        switch (sortMode) {
            case 1: out.sort(java.util.Comparator.comparingInt((OwnedPet p) -> -p.species.rarity.ordinal()).thenComparing(byName)); break;
            case 2: out.sort(java.util.Comparator.comparingInt((OwnedPet p) -> -p.level).thenComparing(byName)); break;
            default: out.sort(byName.thenComparingInt(p -> -p.level)); break;
        }
        return out;
    }

    private void drawPetDetail(GraphicsHandler gh, OwnedPet p, int x, int y, int dw, int dh) {
        gh.drawFilledRectangleWithBorder(x, y - 6, dw, dh + 4, CARD, IRON, 2);
        PetSpecies s = p.species;
        img(gh, PetArt.pet(s, (frame / 24) % 2), x + 8, y, 4, false);
        int tx = x + 146;
        fit(gh, p.displayName(), tx, y + 4, dw - 156, TEXT);
        if (!p.nickname.isEmpty()) BattleUI.text(gh, s.name, tx, y + 26, 1, DIM);
        BattleUI.text(gh, s.rarity.label + "  -  " + (s.world == PetSpecies.DRAGON ? "DRAGON EGG" : "WORLD " + s.world), tx, y + 40, 1, s.rarity.color);
        BattleUI.text(gh, "LV " + p.level + (p.level >= Balance.MAX_LEVEL ? "  (MAX)" : ""), tx, y + 56, 2, GOLD);
        if (p.level < Balance.MAX_LEVEL) {
            gh.drawFilledRectangleWithBorder(tx, y + 78, dw - 160, 8, PANEL, IRON, 1);
            gh.drawFilledRectangle(tx + 1, y + 79, (int) ((dw - 162) * Math.min(1.0, p.xp / (double) Math.max(1, p.xpToNext()))), 6, new Color(110, 190, 240));
        }
        int ly = y + 136;
        BattleUI.text(gh, "BONUSES TO THE KNIGHT", x + 12, ly, 1, DIM);
        ly += 16;
        for (Stat st : Stat.values()) {
            float b = PetState.bonusPct(p, st);
            if (b <= 0) continue;
            BattleUI.text(gh, "+" + String.format("%.1f", b) + "% " + st.label, x + 12, ly, 1, TEXT);
            ly += 14;
        }
        ly += 6;
        BattleUI.text(gh, s.passiveName, x + 12, ly, 1, GOLD);
        ly += 14;
        for (String line : BattleUI.wrap(s.passiveText, Math.max(10, (dw - 24) / 6))) { BattleUI.text(gh, line, x + 12, ly, 1, DIM); ly += 12; }
        ly += 8;
        BattleUI.text(gh, "MOVES", x + 12, ly, 1, DIM);
        ly += 14;
        for (int i = 0; i < s.moves.length; i++) {
            PetSpecies.Move m = s.moves[i];
            BattleUI.text(gh, m.name + (m.power > 0 ? "  " + m.power : "  (SUPPORT)"), x + 12 + (i % 2) * ((dw - 24) / 2), ly + (i / 2) * 14, 1, TEXT);
        }
    }

    private void drawIndex(GraphicsHandler gh) {
        int w = ScreenManager.getScreenWidth();
        int found = 0;
        for (PetSpecies s : PetSpecies.values()) if (PetState.seen(s)) found++;
        PetSpecies[] order = indexOrder();
        int page = indexSel < FIRST_PAGE ? 0 : 1;
        BattleUI.text(gh, "FOUND " + found + " / " + order.length + "    PAGE " + (page + 1) + " / 2: " + (page == 0 ? "WORLD EGGS" : "DRAGON EGG"), 76, 124, 1, GOLD);
        if (page == 0) {
            int cell = 64;
            for (int i = 0; i < FIRST_PAGE; i++) {
                int world = i / 5 + 1, col = i % 5;
                int x = 76 + col * (cell + 4), y = 140 + (world - 1) * (cell + 6);
                PetSpecies sp = order[i];
                boolean sel = i == indexSel, seen = PetState.seen(sp);
                gh.drawFilledRectangleWithBorder(x, y, cell, cell, sel ? SEL : CARD, sel ? FRAME : (seen ? sp.rarity.color : IRON), 2);
                img(gh, seen ? PetArt.pet(sp, 0) : PetArt.silhouette(sp), x, y, 2, false);
                if (col == 0) BattleUI.textRight(gh, PetSpecies.eggTag(world), x - 4, y + cell / 2 - 4, 1, DIM);
            }
        } else {   // the DRAGON EGG: 6 across, smaller cards; each fighter drawn full size and cropped to its card
            int cell = 52;
            Graphics2D g = g2(gh);
            for (int i = FIRST_PAGE; i < order.length; i++) {
                int k = i - FIRST_PAGE, col = k % DRAGON_COLS, row = k / DRAGON_COLS;
                int x = 76 + col * (cell + 4), y = 140 + row * (cell + 6);
                PetSpecies sp = order[i];
                boolean sel = i == indexSel, seen = PetState.seen(sp);
                gh.drawFilledRectangleWithBorder(x, y, cell, cell, sel ? SEL : CARD, sel ? FRAME : (seen ? sp.rarity.color : IRON), 2);
                java.awt.Shape oldClip = g.getClip();
                g.clipRect(x + 2, y + 2, cell - 4, cell - 4);
                img(gh, seen ? PetArt.pet(sp, 0) : PetArt.silhouette(sp), x + cell / 2 - 32, y + cell - 64, 2, false);
                g.setClip(oldClip);
            }
        }
        // the selected pet
        int x = 424, y = 146, dw = w - 54 - x;
        gh.drawFilledRectangleWithBorder(x, y - 6, dw, 286, CARD, IRON, 2);
        PetSpecies s = order[indexSel];
        boolean seen = PetState.seen(s);
        img(gh, seen ? PetArt.pet(s, (frame / 24) % 2) : PetArt.silhouette(s), x + 8, y, 3, false);
        int tx = x + 112;
        fit(gh, seen ? s.name : "???", tx, y + 6, dw - 120, TEXT);
        BattleUI.text(gh, s.rarity.label, tx, y + 30, 1, s.rarity.color);
        BattleUI.text(gh, PetSpecies.eggName(s.world) + " - " + s.family.label, tx, y + 44, 1, DIM);
        BattleUI.text(gh, String.format("CHANCE NOW: %.1f%%", PetState.odds()[s.rarity.ordinal()] / PetSpecies.ofWorld(s.world, s.rarity).length), tx, y + 58, 1, GOLD);
        if (seen) {
            int ly = y + 110;
            BattleUI.text(gh, "RAISES " + s.stat1.label + " AND " + s.stat2.label, x + 12, ly, 1, TEXT);
            BattleUI.text(gh, "PASSIVE: " + s.passiveName, x + 12, ly + 16, 1, GOLD);
            int yy = ly + 32;
            for (String line : BattleUI.wrap(s.passiveText, Math.max(10, (dw - 24) / 6))) { BattleUI.text(gh, line, x + 12, yy, 1, DIM); yy += 12; }
            yy += 6;
            StringBuilder mv = new StringBuilder("MOVES: ");
            for (int i = 0; i < s.moves.length; i++) mv.append(i > 0 ? ", " : "").append(s.moves[i].name);
            for (String line : BattleUI.wrap(mv.toString(), Math.max(10, (dw - 24) / 6))) { BattleUI.text(gh, line, x + 12, yy, 1, TEXT); yy += 12; }
        } else BattleUI.text(gh, "HATCH IT FROM THE " + PetSpecies.eggName(s.world) + ".", x + 12, y + 110, 1, DIM);
        hint(gh, "ARROWS: LOOK (DOWN PAST THE LAST ROW: NEXT PAGE)   Q / E: TAB   ESC / O: CLOSE");
    }

    // the index's order: the 20 world-egg pets (page 1), then the DRAGON EGG's pets, common first (page 2)
    private static final int FIRST_PAGE = 20, DRAGON_COLS = 6;
    private static PetSpecies[] indexOrderCache;

    private static PetSpecies[] indexOrder() {
        if (indexOrderCache == null) {
            List<PetSpecies> all = new java.util.ArrayList<>();
            for (int w = 1; w < PetSpecies.DRAGON; w++) all.addAll(java.util.Arrays.asList(PetSpecies.ofWorld(w)));
            all.addAll(java.util.Arrays.asList(PetSpecies.ofWorld(PetSpecies.DRAGON)));
            indexOrderCache = all.toArray(new PetSpecies[0]);
        }
        return indexOrderCache;
    }

    // arrows on the index: around the page's grid, and DOWN from page 1's last row / UP from page 2's first row turns the page
    private void moveIndex() {
        int total = indexOrder().length;
        boolean first = indexSel < FIRST_PAGE;
        int start = first ? 0 : FIRST_PAGE, n = first ? FIRST_PAGE : total - FIRST_PAGE, cols = first ? 5 : DRAGON_COLS;
        int local = indexSel - start, col = local % cols, row = local / cols, lastRow = (n - 1) / cols;
        if (left() && local > 0) local--;
        else if (right() && local < n - 1) local++;
        else if (up()) {
            if (row > 0) local -= cols;
            else if (!first) { indexSel = FIRST_PAGE - 5 + Math.min(col, 4); return; }
        } else if (down()) {
            if (row < lastRow) local = Math.min(n - 1, local + cols);
            else if (first) { indexSel = FIRST_PAGE + Math.min(col, DRAGON_COLS - 1); return; }
        }
        indexSel = start + local;
    }

    // text at size 2, or size 1 when it would not fit in maxW
    private void fit(GraphicsHandler gh, String t, int x, int y, int maxW, Color c) {
        BattleUI.text(gh, t, x, BattleUI.textW(t, 2) <= maxW ? y : y + 4, BattleUI.textW(t, 2) <= maxW ? 2 : 1, c);
    }

    // the SYNERGY tab: every synergy, which are on, and what each needs
    private void drawSynergies(GraphicsHandler gh) {
        int w = ScreenManager.getScreenWidth();
        Synergy[] all = Synergy.values();
        List<Synergy> on = Synergy.activeNow();
        BattleUI.text(gh, "BONUSES FOR THE MIX OF PETS YOU HAVE EQUIPPED (ALL 3 SLOTS)", 60, 124, 1, DIM);
        for (int i = 0; i < all.length; i++) {
            Synergy y = all[i];
            int yy = 146 + i * 22;
            boolean sel = i == synSel, act = on.contains(y);
            gh.drawFilledRectangleWithBorder(56, yy - 4, 300, 20, sel ? SEL : CARD, sel ? FRAME : (act ? GOLD : IRON), 1);
            BattleUI.text(gh, y.revealed() ? y.name : "???", 66, yy + 2, 1, act ? GOLD : TEXT);
            if (act) BattleUI.textRight(gh, "ON", 346, yy + 2, 1, new Color(110, 220, 120));
        }
        Synergy y = all[synSel];
        int x = 380, top = 142, dw = w - 54 - x;
        gh.drawFilledRectangleWithBorder(x, top, dw, 290, CARD, IRON, 2);
        boolean known = y.revealed(), act = on.contains(y);
        BattleUI.text(gh, known ? y.name : "???", x + 14, top + 14, 2, act ? GOLD : TEXT);
        BattleUI.text(gh, act ? "ACTIVE" : "NOT ACTIVE", x + 14, top + 40, 1, act ? new Color(110, 220, 120) : DIM);
        BattleUI.text(gh, "NEEDS", x + 14, top + 66, 1, DIM);
        int ly = top + 80;
        for (String line : BattleUI.wrap(known ? y.need : "FIND EVERY LEGENDARY PET TO LEARN THIS ONE.", Math.max(10, (dw - 28) / 6))) { BattleUI.text(gh, line, x + 14, ly, 1, TEXT); ly += 12; }
        ly += 12;
        BattleUI.text(gh, "GIVES", x + 14, ly, 1, DIM);
        ly += 14;
        for (int k = 0; k < y.stats.length; k++) {
            BattleUI.text(gh, "+" + Math.round(y.pct[k]) + "% " + y.stats[k].label, x + 14 + (k % 2) * ((dw - 28) / 2), ly + (k / 2) * 14, 1, known ? GOLD : DIM);
        }
        ly += ((y.stats.length + 1) / 2) * 14 + 14;
        if (known) for (String line : BattleUI.wrap(y.flavour, Math.max(10, (dw - 28) / 6))) { BattleUI.text(gh, line, x + 14, ly, 1, DIM); ly += 12; }
        hint(gh, "UP / DOWN: LOOK   EQUIP PETS IN THE PETS TAB   Q / E: TAB   ESC / O: CLOSE");
    }

    private void drawNaming(GraphicsHandler gh) {
        int w = ScreenManager.getScreenWidth(), h = ScreenManager.getScreenHeight();
        int bw = 420, bh = 120, x = w / 2 - bw / 2, y = h / 2 - bh / 2;
        gh.drawFilledRectangleWithBorder(x, y, bw, bh, PANEL, FRAME, 3);
        BattleUI.text(gh, "NICKNAME (UP TO " + PetState.NICK_MAX + ")", x + 16, y + 14, 1, GOLD);
        String t;
        synchronized (typedLock) { t = typed.toString(); }
        gh.drawFilledRectangleWithBorder(x + 16, y + 40, bw - 32, 30, CARD, IRON, 2);
        BattleUI.text(gh, t + ((frame / 20) % 2 == 0 ? "_" : ""), x + 26, y + 48, 2, TEXT);
        BattleUI.text(gh, "TYPE A NAME   BACKSPACE: DELETE   ENTER: SAVE   ESC: CANCEL", x + 16, y + 90, 1, DIM);
    }

    private void drawConfirm(GraphicsHandler gh) {
        int w = ScreenManager.getScreenWidth(), h = ScreenManager.getScreenHeight();
        int bw = Math.max(360, BattleUI.textW(confirmText, 1) + 40), bh = 80, x = w / 2 - bw / 2, y = h / 2 - bh / 2;
        gh.drawFilledRectangleWithBorder(x, y, bw, bh, PANEL, BAD, 3);
        BattleUI.textCenter(gh, confirmText, w / 2, y + 18, 1, TEXT);
        BattleUI.textCenter(gh, "Y: YES     N: NO", w / 2, y + 48, 2, GOLD);
    }

    // ================================================================= on the map

    // the fighting pet trots after the knight. worldX/Y = the knight's position in the world; screenX/Y = where the
    // knight's feet are on screen (so the pet can be placed in the same space)
    public void drawFollower(GraphicsHandler gh, float worldX, float worldY, float screenX, float screenY) {
        OwnedPet p = PetState.fighter();
        // remember where the knight has been (a trail the pet follows a little behind)
        if (trailN == 0 || Math.abs(trailX[(trailN - 1) % trailX.length] - worldX) + Math.abs(trailY[(trailN - 1) % trailY.length] - worldY) > 0.5f) {
            if (trailN > 0) {
                float dx = worldX - trailX[(trailN - 1) % trailX.length];
                if (Math.abs(dx) > 200 || Math.abs(worldY - trailY[(trailN - 1) % trailY.length]) > 200) trailN = 0;   // a portal
                else if (Math.abs(dx) > 0.2f) followerLeft = dx < 0;
            }
            trailX[trailN % trailX.length] = worldX;
            trailY[trailN % trailY.length] = worldY;
            trailN++;
        }
        if (p == null) return;
        int back = Math.min(trailN - 1, trailX.length - 1);
        int idx = Math.max(0, trailN - 1 - back);
        float fx = trailX[idx % trailX.length], fy = trailY[idx % trailY.length];
        // if the knight hasn't moved far, the pet sits just behind him
        if (Math.hypot(worldX - fx, worldY - fy) < 30) { fx = worldX + (followerLeft ? 34 : -34); fy = worldY + 4; }
        float sx = screenX + (fx - worldX), sy = screenY + (fy - worldY);
        BufferedImage im = PetArt.pet(p.species, (frame / 20) % 2);
        int scale = 2, size = PetArt.SIZE * scale;
        Graphics2D g = g2(gh);
        g.setColor(new Color(0, 0, 0, 70));
        g.fillOval(Math.round(sx - 16), Math.round(sy - 6), 32, 8);   // a shadow
        img(gh, im, Math.round(sx - size / 2f), Math.round(sy - size + 4), scale, followerLeft);
    }

    // level-ups and unlocks, one at a time, above the bottom of the screen
    public void drawNotices(GraphicsHandler gh) {
        if (notices.isEmpty()) return;
        int w = ScreenManager.getScreenWidth(), h = ScreenManager.getScreenHeight();
        String t = notices.get(0);
        int sc = BattleUI.textW(t, 2) > w - 80 ? 1 : 2;
        int tw = BattleUI.textW(t, sc) + 30, a = Math.max(0, Math.min(255, Math.min(noticeT * 8, (180 - noticeT) * 12)));
        if (a <= 0) return;
        gh.drawFilledRectangle(w / 2 - tw / 2, h - 120, tw, 28, new Color(20, 16, 12, a * 210 / 255));
        BattleUI.textCenter(gh, t, w / 2, h - (sc == 2 ? 112 : 108), sc, new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), a));
    }
}