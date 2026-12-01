package Pets;

import BattleSystem.Balance;
import Game.PlayerData;
import Pets.PetSpecies.Stat;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// PETS: everything the pet system remembers for the whole game. Like StoryState it is static and lives
// outside the maps, so it survives portals, doors, battles and loading a save (serialize() / load()).
//
//   pets                  what the knight owns (up to storage(), 50 at first, upgradable to 500), each with its own level (cap = the
//                         knight's cap, Balance.MAX_LEVEL = 100)
//   equipped[0..2]        up to 3 pets. equipped[0] is the one that FIGHTS beside the knight (and follows him on the
//                         map); all 3 give their bonuses
//   luck                  0..999, bought with gold, makes rarer pets more likely
//   unlocked[1..5]        which egg can be opened (worlds 1-4 unlock the first time the knight gets there; the DRAGON
//                         EGG (5) unlocks when Dabbah is defeated)
//   seen pets             for the Pet Index
//
// Every number that changes balance is marked BALANCE: so it can be tuned in one place.
public final class PetState {
    private PetState() {}

    public static final int MAX_LUCK = 999;
    // STORAGE: how many pets the knight can keep. Starts at START_STORAGE and is upgraded at the Pet Keeper with gold,
    // STORAGE_STEP more each time, up to MAX_STORAGE. BALANCE: all four numbers.
    public static final int START_STORAGE = 50, STORAGE_STEP = 25, MAX_STORAGE = 500;
    public static final int STORAGE_COST_BASE = 1000, STORAGE_COST_GROWTH = 500;   // upgrade n costs 1000 + 500 x n
    private static int storage = START_STORAGE;

    public static int storage() { return storage; }

    // the gold for the next upgrade (0 = already full size)
    public static int storageCost() {
        if (storage >= MAX_STORAGE) return 0;
        int done = (storage - START_STORAGE) / STORAGE_STEP;
        return STORAGE_COST_BASE + STORAGE_COST_GROWTH * done;
    }

    // buys the next upgrade; false = no gold or already full size
    public static boolean upgradeStorage() {
        if (storage >= MAX_STORAGE || !spend(storageCost())) return false;
        storage = Math.min(MAX_STORAGE, storage + STORAGE_STEP);
        return true;
    }

    // ---------------------------------------------------------------- BALANCE: the numbers
    // gold to open 1 egg in each world (index = world)
    private static final int[] EGG_COST = { 0, 150, 600, 1800, 5000, 10000 };     // BALANCE: index 5 = the DRAGON EGG
    // opening 3 costs 2.7 eggs, opening 8 costs 6.5 eggs
    private static float multiCost(int count) { return count >= 8 ? 6.5f : count >= 3 ? 2.7f : 1f; }   // BALANCE
    // a pet's main stats: +2% per rarity power at level 1 (common +2%, legendary +12%), growing 2% per level
    private static final float STAT_PCT = 2.0f;         // BALANCE
    private static final float LEVEL_GROWTH = 0.02f;    // BALANCE: level 100 = about 3x level 1

    // ---------------------------------------------------------------- what is owned
    public static final class OwnedPet {
        public final int uid;
        public final PetSpecies species;
        public String nickname;   // "" = no nickname
        public int level = 1;
        public long xp;

        OwnedPet(int uid, PetSpecies species) { this.uid = uid; this.species = species; this.nickname = ""; }

        public String displayName() { return nickname.isEmpty() ? species.name : nickname; }

        public long xpToNext() { return level >= Balance.MAX_LEVEL ? 0 : Balance.xpToNextLevel(level); }
    }

    private static final List<OwnedPet> pets = new ArrayList<>();
    private static final int[] equipped = { -1, -1, -1 };
    private static int luck;
    private static final boolean[] unlocked = new boolean[PetSpecies.EGGS + 1];
    private static final boolean[] seenPets = new boolean[PetSpecies.values().length];
    private static int nextUid = 1;

    // ---------------------------------------------------------------- a new game
    public static void reset() {
        pets.clear();
        java.util.Arrays.fill(equipped, -1);
        luck = 0;
        storage = START_STORAGE;
        java.util.Arrays.fill(unlocked, false);
        unlocked[1] = true;   // World 1's egg is open from the start
        java.util.Arrays.fill(seenPets, false);
        nextUid = 1;
    }

    static { reset(); }

    public static List<OwnedPet> pets() { return pets; }
    public static int luck() { return luck; }
    public static boolean isUnlocked(int world) { return world >= 1 && world <= PetSpecies.EGGS && unlocked[world]; }
    public static boolean seen(PetSpecies s) { return seenPets[s.ordinal()]; }

    // the knight reached a world: its egg can be opened. true = it was locked until now
    public static boolean unlockWorld(int world) {
        if (world < 1 || world > PetSpecies.EGGS || unlocked[world]) return false;
        unlocked[world] = true;
        NOTICES.add("THE " + PetSpecies.eggName(world) + " IS NOW SOLD AT THE PET KEEPER");
        return true;
    }

    public static OwnedPet pet(int uid) {
        for (OwnedPet p : pets) if (p.uid == uid) return p;
        return null;
    }

    // ---------------------------------------------------------------- gold
    public static int gold() { return PlayerData.getCurrency(); }

    private static boolean spend(int cost) {
        if (cost > gold()) return false;
        PlayerData.setCurrency(gold() - cost);
        return true;
    }

    public static int eggCost(int world, int count) { return Math.round(EGG_COST[world] * multiCost(count)); }

    // BALANCE: each point of luck costs 5 gold + 1 for every 10 points you already have (about 55,000 for all 999;
    // was 25 + 3 per point, about 1.5 million)
    public static int luckCost(int points) {
        long total = 0;
        for (int i = 0; i < points && luck + i < MAX_LUCK; i++) total += LUCK_BASE + (luck + i) / LUCK_STEP;
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    private static final int LUCK_BASE = 5, LUCK_STEP = 10;   // BALANCE

    // buys up to `points` luck, as many as the gold pays for. returns how many were bought (0 = not enough gold, or 999)
    public static int buyLuck(int points) {
        int n = affordableLuck(points);
        if (n <= 0 || !spend(luckCost(n))) return 0;
        luck += n;
        return n;
    }

    // how many of the next `points` luck the knight can pay for right now
    public static int affordableLuck(int points) {
        int n = 0;
        long total = 0, g = gold();
        while (n < points && luck + n < MAX_LUCK) {
            long next = LUCK_BASE + (luck + n) / LUCK_STEP;
            if (total + next > g) break;
            total += next;
            n++;
        }
        return n;
    }

    // BALANCE: releasing a pet gives back a tenth of its egg's price x its rarity power
    public static int releaseValue(OwnedPet p) { return Math.round(EGG_COST[p.species.world] * 0.1f * p.species.rarity.power); }

    // ---------------------------------------------------------------- odds and opening
    // the chance of each rarity (in %, common first) at the current luck
    public static float[] odds() {
        Rarity[] r = Rarity.values();
        float[] w = new float[r.length];
        float total = 0;
        float l = Math.min(MAX_LUCK, luck + (has(PetSpecies.STARDUST_CALICO) ? LUCKY_TAIL_LUCK : 0)) / (float) MAX_LUCK;   // LUCKY TAIL
        for (int i = 0; i < r.length; i++) {
            w[i] = Math.max(0.01f, r[i].weight * (1 + l * r[i].luckBoost));
            total += w[i];
        }
        for (int i = 0; i < r.length; i++) w[i] = w[i] * 100f / total;
        return w;
    }

    private static Rarity roll(Random rng) {
        float[] o = odds();
        float x = rng.nextFloat() * 100f;
        for (int i = 0; i < o.length; i++) {
            if (x < o[i]) return Rarity.values()[i];
            x -= o[i];
        }
        return Rarity.COMMON;
    }

    // why opening failed (shown by the shop), or null
    public static String cantOpenEgg(int world, int count) {
        if (!isUnlocked(world)) return lockedText(world);
        if (pets.size() + count > storage) return "NO ROOM (" + pets.size() + "/" + storage + "): UPGRADE STORAGE OR RELEASE PETS";
        if (eggCost(world, count) > gold()) return "NOT ENOUGH GOLD";
        return null;
    }

    // what a locked egg needs
    public static String lockedText(int world) { return world == PetSpecies.DRAGON ? "DEFEAT DABBAH FIRST" : "REACH WORLD " + world + " FIRST"; }

    // opens `count` eggs of a world (pays for them). null = not allowed (see cantOpenEgg)
    public static List<OwnedPet> hatch(int world, int count, Random rng) {
        if (cantOpenEgg(world, count) != null || !spend(eggCost(world, count))) return null;
        List<OwnedPet> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            // the rarity first (luck decides), then one of that rarity's pets (the DRAGON EGG has 5 of each)
            PetSpecies[] pool = PetSpecies.ofWorld(world, roll(rng));
            PetSpecies s = pool[rng.nextInt(pool.length)];
            OwnedPet p = new OwnedPet(nextUid++, s);
            pets.add(p);
            out.add(p);
        }
        // the first pet ever goes straight into the fighting slot
        if (equipped[0] < 0 && !out.isEmpty()) equipped[0] = out.get(0).uid;
        return out;
    }

    // marks a pet as seen (the hatching screen does this as each one is revealed, so the index shows "NEW!")
    public static boolean markSeen(PetSpecies s) { boolean n = !seenPets[s.ordinal()]; seenPets[s.ordinal()] = true; return n; }

    // ---------------------------------------------------------------- equipping
    public static int equippedUid(int slot) { return equipped[slot]; }

    public static OwnedPet equippedPet(int slot) { return equipped[slot] < 0 ? null : pet(equipped[slot]); }

    // the pet that fights beside the knight (and follows him on the map), or null
    public static OwnedPet fighter() { return equippedPet(0); }

    // which slot a pet is in (-1 = not equipped)
    public static int slotOf(int uid) {
        for (int i = 0; i < 3; i++) if (equipped[i] == uid) return i;
        return -1;
    }

    // puts a pet in a slot (moving it out of any other slot; whatever was there is unequipped)
    public static void equip(int uid, int slot) {
        for (int i = 0; i < 3; i++) if (equipped[i] == uid) equipped[i] = -1;
        equipped[slot] = uid;
    }

    public static void unequip(int uid) {
        for (int i = 0; i < 3; i++) if (equipped[i] == uid) equipped[i] = -1;
    }

    // releases a pet for a little gold. returns the gold given
    public static int release(int uid) {
        OwnedPet p = pet(uid);
        if (p == null) return 0;
        unequip(uid);
        pets.remove(p);
        int g = releaseValue(p);
        PlayerData.setCurrency(gold() + g);
        return g;
    }

    // ---------------------------------------------------------------- levelling
    // XP the knight earned: every equipped pet earns the same. returns lines like "EMBER FOX REACHED LV 5"
    public static List<String> giveXP(long amount) {
        List<String> ups = new ArrayList<>();
        if (amount <= 0) return ups;
        for (int s = 0; s < 3; s++) {
            OwnedPet p = equippedPet(s);
            if (p == null || p.level >= Balance.MAX_LEVEL) continue;
            p.xp += amount;
            int before = p.level;
            while (p.level < Balance.MAX_LEVEL && p.xp >= p.xpToNext()) {
                p.xp -= p.xpToNext();
                p.level++;
            }
            if (p.level >= Balance.MAX_LEVEL) p.xp = 0;
            if (p.level > before) ups.add(p.displayName() + " REACHED LV " + p.level);
        }
        NOTICES.addAll(ups);   // PetMenu shows these on the map
        return ups;
    }

    // ---------------------------------------------------------------- PASSIVES
    // Every pet has its own passive. It works while the pet is EQUIPPED (any of the 3 slots). Most of them act in battle
    // (PlayBattleScreen, search "PASSIVE:"); the rest are here. BALANCE: every number below.
    //   SOOT KITTEN      SCAVENGER       after a win, SCAVENGER_CHANCE to find SCAVENGER_SHARE of the gold again
    //   FROSTEYE         COLD STARE      the enemy starts every fight one SPD stage down
    //   STARDUST CALICO  LUCKY TAIL      eggs open as if you had LUCKY_TAIL_LUCK more luck
    //   PALE STALKER     THE HUNT        the knight's first hit in a fight is a critical hit
    //   GLITCH CAT       ERROR           ERROR_CHANCE each round that the fighting pet acts twice
    //   BARN OWL         NIGHT EYES      +NIGHT_EYES_PCT% XP at night
    //   MARSH SERPENT    COIL            the first hit the knight takes in a fight is halved
    //   THORN HARE       BRAMBLE RUN     running away always works (not from bosses)
    //   SPIRIT STAG      OLD WOOD        the knight heals OLD_WOOD_HEAL of his max HP at the end of every round
    //   SUNWING MOTH     DRAWN TO LIGHT  one extra HEAL per fight
    //   DRIFTING CAT     WEIGHTLESS      WEIGHTLESS_CHANCE that an enemy attack misses the knight
    //   HOLLOW SHADE     QUIET           once per fight, a killing blow leaves the knight at 1 HP
    //   EYE SWARM        MANY EYES       the knight's attacks never miss and can't be dodged
    //   CRESCENT WRAITH  NEW MOON        +NEW_MOON_PCT% ATK at night
    //   STARCALLER       ARCANE          every fight opens with a star: ARCANE_SHARE of the enemy's max HP
    //   VOID CAT         NAPS IN SPACE   after a win the knight heals NAP_HEAL of his max HP
    //   DRIPPING SKULL   DECAY           enemies lose DECAY_SHARE of their max HP at the end of every round
    //   HORNED FIEND     PACT            the knight deals PACT_DEAL more damage and takes PACT_TAKE more
    //   VOID GATE        THE OPEN DOOR   OPEN_DOOR_CHANCE that an enemy attack hits the enemy instead
    //   SHARD OF DABBAH  JUDGE'S SHARD   the knight deals JUDGE_BOSS more damage to bosses
    public static final float SCAVENGER_CHANCE = 0.25f, SCAVENGER_SHARE = 0.5f;   // BALANCE
    public static final int LUCKY_TAIL_LUCK = 100;                                 // BALANCE
    public static final float ERROR_CHANCE = 0.15f;                                // BALANCE
    public static final float NIGHT_EYES_PCT = 20f, NEW_MOON_PCT = 20f;            // BALANCE
    public static final float OLD_WOOD_HEAL = 0.05f;                               // BALANCE
    public static final float WEIGHTLESS_CHANCE = 0.10f;                           // BALANCE
    public static final float ARCANE_SHARE = 0.10f;                                // BALANCE
    public static final float NAP_HEAL = 0.25f;                                    // BALANCE
    public static final float DECAY_SHARE = 0.03f;                                 // BALANCE
    public static final float PACT_DEAL = 0.25f, PACT_TAKE = 0.10f;                // BALANCE
    public static final float OPEN_DOOR_CHANCE = 0.20f;                            // BALANCE
    public static final float JUDGE_BOSS = 0.30f;                                  // BALANCE
    // the DRAGON EGG
    //   GOTEN            PLAYFUL             the pet's support moves raise two of the knight's stats
    //   KID TRUNKS       SHOW-OFF            the pet's first attack in a fight deals SHOW_OFF_MULT damage
    //   YOUNG GOHAN      HIDDEN POTENTIAL    once per fight under POTENTIAL_HP: the knight's ATK +2 stages
    //   GOKU             SAIYAN APPETITE     the knight's HEAL also raises his ATK one stage
    //   VEGETA           PRINCE'S PRIDE      the knight's crits deal PRIDE_CRIT more
    //   PICCOLO          REGENERATION        once per fight, end of a round under REGEN_HP: heal REGEN_HEAL of max HP
    //   FUTURE TRUNKS    FROM THE FUTURE     the knight moves first in round 1
    //   TEEN GOHAN       UNLOCKED            the fighting pet deals UNLOCKED_MULT damage
    //   SSJ GOTEN        SPARK               SPARK_CHANCE that the pet's attacks stun
    //   SSJ KID TRUNKS   FINISH BUSTER       the pet deals BUSTER_MULT damage to enemies under BUSTER_HP
    //   SSJ GOHAN        PROTECTIVE RAGE     a hit of over RAGE_HIT of max HP raises the knight's ATK
    //   SSJ TRUNKS       OPENING STRIKE      fights open with the fighting pet's strongest move
    //   SSJ TEEN GOHAN   MASENKO             MASENKO_CHANCE that the pet's attacks lower the enemy's DEF
    //   FAT BUU          RUBBER BODY         the knight takes RUBBER_CUT less damage
    //   GOTENKS          GHOST KAMIKAZE      end of round GHOST_ROUND: GHOST_SHARE of every enemy's max HP
    //   SSJ GOKU         SUPER SAIYAN        once per fight under SSJ_HP: the knight's ATK, DEF and SPD rise
    //   SSJ VEGETA       FINAL FLASH         the knight deals FLASH_MULT more damage to enemies at full HP
    //   SSJ2 GOHAN       ASCENDED            the knight's crit chance x ASCENDED_CRIT
    //   FRIEZA           DEATH BEAM          the pet's attacks ignore half the enemy's DEF
    //   SUPER BUU        ABSORB              the knight heals ABSORB_SHARE of the damage he deals
    //   SSJ2 GOKU        ELECTRIC AURA       an enemy that hits the knight takes ELECTRIC_SHARE of that damage back
    //   MAJIN VEGETA     BERSERK             the knight deals up to BERSERK_MAX more damage, scaling with missing HP
    //   GOKU BLACK       GOD'S SPEED         the knight moves first every round (not against bosses)
    //   SSJ3 GOKU        SUPER SAIYAN 3      the knight's ATK rises one stage at the end of every round
    //   SSJ3 GOTENKS     GALACTICA DONUT     every enemy loses its first turn
    //   KID BUU          UNSTOPPABLE         enemies can't lower the knight's stats
    //   SUPER BUU (GOTENKS) STOLEN POWER     the fighting pet uses the enemy's ATK if it is higher
    //   SUPER BUU (GOHAN) ULTIMATE ABSORPTION  equipped pets' own stat bonuses x (1 + ABSORPTION_BOOST)
    public static final float SHOW_OFF_MULT = 2f;                                  // BALANCE
    public static final float POTENTIAL_HP = 0.30f;                                // BALANCE
    public static final float PRIDE_CRIT = 0.50f;                                  // BALANCE
    public static final float REGEN_HP = 0.25f, REGEN_HEAL = 0.40f;                // BALANCE
    public static final float UNLOCKED_MULT = 1.5f;                                // BALANCE
    public static final float SPARK_CHANCE = 0.20f;                                // BALANCE
    public static final float BUSTER_MULT = 2f, BUSTER_HP = 0.30f;                 // BALANCE
    public static final float RAGE_HIT = 0.20f;                                    // BALANCE
    public static final float MASENKO_CHANCE = 0.30f;                              // BALANCE
    public static final float RUBBER_CUT = 0.15f;                                  // BALANCE
    public static final int GHOST_ROUND = 3;                                       // BALANCE
    public static final float GHOST_SHARE = 0.15f;                                 // BALANCE
    public static final float SSJ_HP = 0.50f;                                      // BALANCE
    public static final float FLASH_MULT = 0.40f;                                  // BALANCE
    public static final float ASCENDED_CRIT = 2f;                                  // BALANCE
    public static final float ABSORB_SHARE = 0.15f;                                // BALANCE
    public static final float ABSORPTION_BOOST = 0.50f;                            // BALANCE
    public static final float ELECTRIC_SHARE = 0.25f;                              // BALANCE
    public static final float BERSERK_MAX = 0.50f;                                 // BALANCE

    // is this pet equipped (any slot)? = is its passive on
    public static boolean has(PetSpecies s) {
        for (int i = 0; i < 3; i++) {
            OwnedPet p = equippedPet(i);
            if (p != null && p.species == s) return true;
        }
        return false;
    }

    // set every frame by PlayLevelScreen from the day/night clock (NIGHT EYES and NEW MOON)
    private static boolean night;

    public static void setNight(boolean isNight) { night = isNight; }

    public static boolean isNight() { return night; }

    // ---------------------------------------------------------------- the fighting pet in battle
    // BALANCE: the pet's ATK is the knight's ATK formula at the pet's own level x PET_ATK_SHARE, then x1 / 1.15 / 1.3 /
    // 1.45 / 1.6 by rarity. Its SPD is the knight's SPD formula at its level (+5% per rarity step).
    public static final float PET_ATK_SHARE = 0.45f;   // BALANCE

    public static float petAtk(OwnedPet p) {
        return Balance.playerAtk(p.level) * PET_ATK_SHARE * (1f + 0.15f * p.species.rarity.ordinal());
    }

    public static float petSpd(OwnedPet p) {
        return Balance.playerSpd(p.level) * (1f + 0.05f * p.species.rarity.ordinal());
    }

    // lines for the bottom of the map (pet level-ups, new eggs). PetMenu takes them each frame
    private static final List<String> NOTICES = new ArrayList<>();

    public static List<String> takeNotices() {
        if (NOTICES.isEmpty()) return java.util.Collections.emptyList();
        List<String> out = new ArrayList<>(NOTICES);
        NOTICES.clear();
        return out;
    }

    // ---------------------------------------------------------------- bonuses
    // what one pet adds to a stat, in % (0 if it doesn't touch that stat)
    public static float bonusPct(OwnedPet p, Stat stat) {
        PetSpecies s = p.species;
        float level = 1 + LEVEL_GROWTH * (p.level - 1);
        float pct = 0;
        if (s.stat1 == stat) pct += STAT_PCT * s.rarity.power;
        if (s.stat2 == stat) pct += STAT_PCT * s.rarity.power;
        return pct * level;
    }

    // the knight's multiplier for a stat from all 3 equipped pets (1.25 = +25%)
    public static float mult(Stat stat) {
        float pct = 0;
        for (int s = 0; s < 3; s++) {
            OwnedPet p = equippedPet(s);
            if (p != null) pct += bonusPct(p, stat);
        }
        if (has(PetSpecies.SUPER_BUU_GOHAN)) pct *= 1f + ABSORPTION_BOOST;   // ULTIMATE ABSORPTION (the pets' own bonuses only)
        for (Synergy y : Synergy.activeNow()) pct += y.pctFor(stat);   // PETS: synergies (the mix of pets equipped)
        if (night && stat == Stat.XP && has(PetSpecies.BARN_OWL)) pct += NIGHT_EYES_PCT;         // NIGHT EYES
        if (night && stat == Stat.ATK && has(PetSpecies.CRESCENT_WRAITH)) pct += NEW_MOON_PCT;   // NEW MOON
        return 1f + pct / 100f;
    }

    // ---------------------------------------------------------------- save / load (one line of text)
    public static String serialize() {
        StringBuilder b = new StringBuilder("p2");
        b.append("|L:").append(luck);
        b.append("|C:").append(storage);
        b.append("|U:");
        for (int w = 1; w <= PetSpecies.EGGS; w++) if (unlocked[w]) b.append(w);
        b.append("|SP:").append(bits(seenPets));
        b.append("|N:").append(nextUid);
        b.append("|E:").append(equipped[0]).append(',').append(equipped[1]).append(',').append(equipped[2]);
        b.append("|P:");
        for (int i = 0; i < pets.size(); i++) {
            OwnedPet p = pets.get(i);
            if (i > 0) b.append('~');
            b.append(p.uid).append('.').append(p.species.name()).append('.').append(p.level).append('.').append(p.xp)
                    .append('.').append(p.nickname);
        }
        return b.toString();
    }

    // an empty or unreadable string starts fresh (saves made before pets existed load fine)
    public static void load(String data) {
        reset();
        if (data == null || !(data.startsWith("p1") || data.startsWith("p2"))) return;
        boolean old = data.startsWith("p1");   // p1 saves (from the helmet version) had one more field in every pet
        try {
            for (String section : data.split("\\|")) {
                int c = section.indexOf(':');
                if (c < 0) continue;
                String key = section.substring(0, c), body = section.substring(c + 1);
                switch (key) {
                    case "L": luck = Math.max(0, Math.min(MAX_LUCK, Integer.parseInt(body))); break;
                    case "C": storage = Math.max(START_STORAGE, Math.min(MAX_STORAGE, Integer.parseInt(body))); break;
                    case "U": for (char ch : body.toCharArray()) if (ch >= '1' && ch <= '0' + PetSpecies.EGGS) unlocked[ch - '0'] = true; break;
                    case "SP": unbits(body, seenPets); break;
                    case "N": nextUid = Integer.parseInt(body); break;
                    case "E": {
                        String[] e = body.split(",");
                        for (int i = 0; i < 3 && i < e.length; i++) equipped[i] = Integer.parseInt(e[i].trim());
                        break;
                    }
                    case "P":
                        for (String one : body.split("~")) {
                            if (one.isEmpty()) continue;
                            String[] f = one.split("\\.", old ? 6 : 5);
                            OwnedPet p = new OwnedPet(Integer.parseInt(f[0]), PetSpecies.valueOf(f[1]));
                            p.level = Math.max(1, Math.min(Balance.MAX_LEVEL, Integer.parseInt(f[2])));
                            p.xp = Long.parseLong(f[3]);
                            int nick = old ? 5 : 4;
                            p.nickname = f.length > nick ? f[nick] : "";
                            pets.add(p);
                        }
                        break;
                    default: break;
                }
            }
            for (OwnedPet p : pets) nextUid = Math.max(nextUid, p.uid + 1);
            for (int i = 0; i < 3; i++) if (equipped[i] >= 0 && pet(equipped[i]) == null) equipped[i] = -1;
        } catch (RuntimeException e) {
            System.err.println("Pets: could not read the saved pets (" + e + "), starting fresh");
            reset();
        }
    }

    private static String bits(boolean[] b) {
        StringBuilder s = new StringBuilder();
        for (boolean x : b) s.append(x ? '1' : '0');
        return s.toString();
    }

    private static void unbits(String s, boolean[] b) {
        for (int i = 0; i < b.length && i < s.length(); i++) b[i] = s.charAt(i) == '1';
    }

    // nicknames: letters, digits, spaces, ' and -, up to 12 characters (nothing that could break the save line)
    public static final int NICK_MAX = 12;

    public static String cleanNick(String raw) {
        StringBuilder b = new StringBuilder();
        for (char ch : raw.toUpperCase().toCharArray()) {
            if ((ch >= 'A' && ch <= 'Z') || (ch >= '0' && ch <= '9') || ch == ' ' || ch == '\'' || ch == '-') b.append(ch);
            if (b.length() >= NICK_MAX) break;
        }
        return b.toString().trim();
    }
}