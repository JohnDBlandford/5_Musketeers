package Pets;

// PETS: the 48 pets. Worlds 1-4: 5 in each world's egg (one of each rarity). The DRAGON EGG (egg 5, sold after Dabbah
// falls) holds 28 Dragon Ball fighters (5 common, 5 uncommon, 5 rare, 7 epic, 6 legendary). Each pet has a family (CAT, BEAST, HORROR, SAIYAN, ALIEN, MAJIN).
// Their pictures are Resources/Pets/<NAME>.png (PetArt loads them). Dragon Ball pets also have <NAME>_anim.png (8 frames
// from their sprite sheet) and <NAME>_beam.png (their beam). Sprites: "Dragon Ball Z: Legendary Super Warriors" (GBC),
// ripped by Bonzai and Grim (sdb.neuropod.net); Goku and Vegeta edits by Son Goharotto; Goku Black (LSW-style) from
// The Spriters Resource. See Resources/Pets/CREDITS.txt.
// What a pet gives:
//   two main stats       e.g. ATK and SPD: +X% each to the knight
//   a passive            its own special effect (PetState.has + the battle screen), e.g. SCAVENGER: bonus gold after a win
//   four moves           what it uses when it fights beside the knight (power = share of its attack, 0 = support)
// Equipping certain mixes of pets (3 cats, 3 from one egg, ...) turns on SYNERGIES (see Synergy).
// How big the bonuses are is in PetState.
public enum PetSpecies {
    // ---- World 1: the ASHEN EGG
    SOOT_KITTEN(1, Rarity.COMMON, Family.CAT, "SOOT KITTEN",
            Stat.SPD, Stat.ATK, "SCAVENGER", "AFTER A WIN, 25% CHANCE TO FIND HALF THE GOLD AGAIN.",
            mv("SCRATCH", 30), mv("MEW", 0), mv("POUNCE", 45), mv("SOOT SWIPE", 60)),
    FROSTEYE(1, Rarity.UNCOMMON, Family.CAT, "FROSTEYE",
            Stat.DEF, Stat.SPD, "COLD STARE", "EVERY ENEMY STARTS THE FIGHT WITH ITS SPD LOWERED.",
            mv("NIP", 40), mv("STARE", 0), mv("FROST PAW", 55), mv("ICY LEAP", 75)),
    STARDUST_CALICO(1, Rarity.RARE, Family.CAT, "STARDUST CALICO",
            Stat.SPD, Stat.GOLD, "LUCKY TAIL", "EGGS OPEN AS IF YOU HAD 100 MORE LUCK.",
            mv("CLAW", 50), mv("PURR", 0), mv("STARDUST", 65), mv("COMET TAIL", 85)),
    PALE_STALKER(1, Rarity.EPIC, Family.CAT, "PALE STALKER",
            Stat.ATK, Stat.SPD, "THE HUNT", "THE KNIGHT'S FIRST HIT IN EVERY FIGHT IS A CRITICAL HIT.",
            mv("REND", 70), mv("CREEP", 0), mv("PALE POUNCE", 90), mv("LAST LIGHT", 115)),
    GLITCH_CAT(1, Rarity.LEGENDARY, Family.CAT, "GLITCH CAT",
            Stat.SPD, Stat.ATK, "ERROR", "15% CHANCE EACH ROUND THAT YOUR FIGHTING PET ACTS TWICE.",
            mv("DESYNC", 0), mv("CLIP", 80), mv("NULL POUNCE", 110), mv("STACK OVERFLOW", 140)),

    // ---- World 2: the VERDANT EGG
    BARN_OWL(2, Rarity.COMMON, Family.BEAST, "BARN OWL",
            Stat.XP, Stat.SPD, "NIGHT EYES", "+20% XP FROM FIGHTS AT NIGHT.",
            mv("PECK", 30), mv("HOOT", 0), mv("TALON", 45), mv("SILENT DIVE", 60)),
    MARSH_SERPENT(2, Rarity.UNCOMMON, Family.BEAST, "MARSH SERPENT",
            Stat.DEF, Stat.HP, "COIL", "THE FIRST HIT THE KNIGHT TAKES IN EVERY FIGHT IS HALVED.",
            mv("BITE", 40), mv("COIL", 0), mv("VENOM", 60), mv("CONSTRICT", 80)),
    THORN_HARE(2, Rarity.RARE, Family.BEAST, "THORN HARE",
            Stat.SPD, Stat.ATK, "BRAMBLE RUN", "RUNNING AWAY ALWAYS WORKS (NOT FROM BOSSES).",
            mv("KICK", 55), mv("BOLT", 0), mv("THORN LASH", 70), mv("BRIAR STORM", 95)),
    SPIRIT_STAG(2, Rarity.EPIC, Family.BEAST, "SPIRIT STAG",
            Stat.HP, Stat.DEF, "OLD WOOD", "THE KNIGHT HEALS 5% OF HIS MAX HP AT THE END OF EVERY ROUND.",
            mv("ANTLER RAM", 70), mv("BLESSING", 0), mv("GLOWING HOOF", 85), mv("FOREST SPIRIT", 115)),
    SUNWING_MOTH(2, Rarity.LEGENDARY, Family.BEAST, "SUNWING MOTH",
            Stat.GOLD, Stat.XP, "DRAWN TO LIGHT", "ONE EXTRA HEAL IN EVERY FIGHT.",
            mv("WING DUST", 60), mv("RADIANCE", 0), mv("SUNFLARE", 100), mv("CATHEDRAL", 135)),

    // ---- World 3: the LANTERN EGG
    DRIFTING_CAT(3, Rarity.COMMON, Family.CAT, "DRIFTING CAT",
            Stat.SPD, Stat.XP, "WEIGHTLESS", "10% CHANCE THE KNIGHT SLIPS OUT OF ANY ENEMY ATTACK.",
            mv("BAT", 30), mv("FLOAT", 0), mv("DRIFT", 45), mv("PHANTOM PAW", 60)),
    HOLLOW_SHADE(3, Rarity.UNCOMMON, Family.HORROR, "HOLLOW SHADE",
            Stat.DEF, Stat.HP, "QUIET", "ONCE PER FIGHT, A BLOW THAT WOULD KILL THE KNIGHT LEAVES HIM AT 1 HP.",
            mv("LOOM", 0), mv("SMOTHER", 45), mv("DARK HAND", 60), mv("SWALLOW", 80)),
    EYE_SWARM(3, Rarity.RARE, Family.HORROR, "EYE SWARM",
            Stat.ATK, Stat.XP, "MANY EYES", "THE KNIGHT'S ATTACKS NEVER MISS AND CAN'T BE DODGED.",
            mv("STARE", 50), mv("BLINK", 0), mv("GAZE BEAM", 75), mv("THOUSAND EYES", 95)),
    CRESCENT_WRAITH(3, Rarity.EPIC, Family.HORROR, "CRESCENT WRAITH",
            Stat.ATK, Stat.SPD, "NEW MOON", "+20% ATK AT NIGHT.",
            mv("SHADOW CLAW", 70), mv("ECLIPSE", 0), mv("CRESCENT", 90), mv("MOONLESS NIGHT", 120)),
    STARCALLER(3, Rarity.LEGENDARY, Family.HORROR, "STARCALLER",
            Stat.ATK, Stat.XP, "ARCANE", "EVERY FIGHT OPENS WITH A FALLING STAR: 10% OF THE ENEMY'S MAX HP.",
            mv("HEX", 70), mv("WARD", 0), mv("STARFALL", 105), mv("CONSTELLATION", 140)),

    // ---- World 4: the HOLLOW EGG
    VOID_CAT(4, Rarity.COMMON, Family.CAT, "VOID CAT",
            Stat.SPD, Stat.GOLD, "NAPS IN SPACE", "AFTER EVERY WIN THE KNIGHT HEALS 25% OF HIS MAX HP.",
            mv("SWAT", 35), mv("NAP", 0), mv("STAR POUNCE", 50), mv("VOID YAWN", 65)),
    DRIPPING_SKULL(4, Rarity.UNCOMMON, Family.HORROR, "DRIPPING SKULL",
            Stat.ATK, Stat.DEF, "DECAY", "ENEMIES LOSE 3% OF THEIR MAX HP AT THE END OF EVERY ROUND.",
            mv("BITE", 40), mv("RATTLE", 0), mv("ACID DRIP", 60), mv("MELT", 80)),
    HORNED_FIEND(4, Rarity.RARE, Family.HORROR, "HORNED FIEND",
            Stat.ATK, Stat.HP, "PACT", "THE KNIGHT DEALS 25% MORE DAMAGE, BUT TAKES 10% MORE.",
            mv("GORE", 55), mv("PACT", 0), mv("HELLFIRE", 80), mv("DAMNATION", 100)),
    VOID_GATE(4, Rarity.EPIC, Family.HORROR, "VOID GATE",
            Stat.DEF, Stat.HP, "THE OPEN DOOR", "20% CHANCE AN ENEMY'S ATTACK GOES THROUGH THE DOOR AND HITS IT INSTEAD.",
            mv("PULL", 65), mv("CLOSE", 0), mv("VOID GRASP", 100), mv("SWALLOW WHOLE", 125)),
    SHARD_OF_DABBAH(4, Rarity.LEGENDARY, Family.BEAST, "SHARD OF DABBAH",
            Stat.ATK, Stat.HP, "THE JUDGE'S SHARD", "THE KNIGHT DEALS 30% MORE DAMAGE TO BOSSES.",
            mv("REND", 85), mv("JUDGEMENT", 0), mv("RECKONING", 120), mv("GOLDEN RUIN", 160)),

    // ---- the DRAGON EGG (egg 5). Move order for these: 0 = melee, 1 = support (power-up aura), 2 = ki blast, 3 = beam
    // COMMON
    GOTEN(5, Rarity.COMMON, Family.SAIYAN, "GOTEN",
            Stat.SPD, Stat.XP, "PLAYFUL", "YOUR PET'S SUPPORT MOVES RAISE TWO OF THE KNIGHT'S STATS, NOT ONE.",
            mv("PUNCH", 30), mv("POWER UP", 0), mv("KI BLAST", 45), mv("KAMEHAMEHA", 60)),
    KID_TRUNKS(5, Rarity.COMMON, Family.SAIYAN, "KID TRUNKS",
            Stat.ATK, Stat.SPD, "SHOW-OFF", "YOUR PET'S FIRST ATTACK IN EVERY FIGHT DEALS DOUBLE DAMAGE.",
            mv("KICK", 30), mv("POWER UP", 0), mv("KI BLAST", 45), mv("BURNING ATTACK", 60)),
    YOUNG_GOHAN(5, Rarity.COMMON, Family.SAIYAN, "YOUNG GOHAN",
            Stat.XP, Stat.DEF, "HIDDEN POTENTIAL", "ONCE PER FIGHT, WHEN THE KNIGHT FALLS UNDER 30% HP, HIS ATK SHARPLY RISES.",
            mv("PUNCH", 30), mv("FOCUS", 0), mv("KI BLAST", 45), mv("MASENKO", 60)),
    GOKU(5, Rarity.COMMON, Family.SAIYAN, "GOKU",
            Stat.HP, Stat.ATK, "SAIYAN APPETITE", "THE KNIGHT'S HEAL ALSO RAISES HIS ATK.",
            mv("PUNCH", 30), mv("KAIOKEN", 0), mv("SPIRIT BOMB", 45), mv("KAMEHAMEHA", 60)),
    VEGETA(5, Rarity.COMMON, Family.SAIYAN, "VEGETA",
            Stat.ATK, Stat.DEF, "PRINCE'S PRIDE", "THE KNIGHT'S CRITICAL HITS DEAL 50% MORE DAMAGE.",
            mv("ELBOW", 30), mv("PRIDE", 0), mv("DESTRUCTO DISK", 45), mv("GALLICK GUN", 60)),
    // UNCOMMON
    PICCOLO(5, Rarity.UNCOMMON, Family.ALIEN, "PICCOLO",
            Stat.DEF, Stat.HP, "REGENERATION", "ONCE PER FIGHT, AT THE END OF A ROUND UNDER 25% HP, THE KNIGHT HEALS 40% OF HIS MAX HP.",
            mv("SONIC KICK", 40), mv("MEDITATE", 0), mv("LIGHTBOMB", 60), mv("SPECIAL BEAM CANNON", 80)),
    FUTURE_TRUNKS(5, Rarity.UNCOMMON, Family.SAIYAN, "FUTURE TRUNKS",
            Stat.SPD, Stat.ATK, "FROM THE FUTURE", "THE KNIGHT ALWAYS MOVES FIRST IN THE FIRST ROUND OF A FIGHT.",
            mv("RUSH", 40), mv("POWER UP", 0), mv("MASENKO", 60), mv("BURNING ATTACK", 80)),
    MYSTIC_GOHAN(5, Rarity.UNCOMMON, Family.SAIYAN, "TEEN GOHAN",
            Stat.ATK, Stat.XP, "UNLOCKED", "YOUR FIGHTING PET DEALS 50% MORE DAMAGE.",
            mv("PUNCH", 40), mv("UNLOCK", 0), mv("MASENKO", 60), mv("SUPER KAMEHAMEHA", 80)),
    SSJ_GOTEN(5, Rarity.UNCOMMON, Family.SAIYAN, "SUPER SAIYAN GOTEN",
            Stat.SPD, Stat.HP, "SPARK", "YOUR PET'S ATTACKS HAVE A 20% CHANCE TO STUN.",
            mv("RUSH", 40), mv("POWER UP", 0), mv("KAMEHAMEHA", 60), mv("SUPER KAMEHAMEHA", 80)),
    SSJ_KID_TRUNKS(5, Rarity.UNCOMMON, Family.SAIYAN, "SUPER SAIYAN KID TRUNKS",
            Stat.ATK, Stat.GOLD, "FINISH BUSTER", "YOUR PET'S ATTACKS DEAL DOUBLE DAMAGE TO ENEMIES UNDER 30% HP.",
            mv("KICK", 40), mv("POWER UP", 0), mv("FINISH BUSTER", 60), mv("BURNING ATTACK", 80)),
    // RARE
    SSJ_GOHAN(5, Rarity.RARE, Family.SAIYAN, "SUPER SAIYAN GOHAN",
            Stat.HP, Stat.ATK, "PROTECTIVE RAGE", "WHEN ONE HIT TAKES OVER 20% OF THE KNIGHT'S MAX HP, HIS ATK RISES.",
            mv("RUSH", 55), mv("RAGE", 0), mv("MASENKO", 75), mv("SUPER KAMEHAMEHA", 95)),
    SSJ_FUTURE_TRUNKS(5, Rarity.RARE, Family.SAIYAN, "SUPER SAIYAN TRUNKS",
            Stat.ATK, Stat.SPD, "OPENING STRIKE", "EVERY FIGHT OPENS WITH YOUR FIGHTING PET'S STRONGEST MOVE.",
            mv("RUSH", 55), mv("POWER UP", 0), mv("FINISH BUSTER", 75), mv("BURNING ATTACK", 95)),
    SSJ_TEEN_GOHAN(5, Rarity.RARE, Family.SAIYAN, "SUPER SAIYAN TEEN GOHAN",
            Stat.ATK, Stat.DEF, "MASENKO", "YOUR PET'S ATTACKS HAVE A 30% CHANCE TO LOWER THE ENEMY'S DEF.",
            mv("RUSH", 55), mv("FOCUS", 0), mv("MASENKO", 75), mv("SUPER KAMEHAMEHA", 95)),
    FAT_BUU(5, Rarity.RARE, Family.MAJIN, "FAT BUU",
            Stat.HP, Stat.DEF, "RUBBER BODY", "THE KNIGHT TAKES 15% LESS DAMAGE FROM EVERY HIT.",
            mv("POT BELLY ATTACK", 50), mv("BREATH", 0), mv("SUPER E. BALL", 70), mv("SWEET BEAM", 90)),
    SSJ_GOTENKS(5, Rarity.RARE, Family.SAIYAN, "GOTENKS",
            Stat.SPD, Stat.ATK, "GHOST KAMIKAZE", "AT THE END OF ROUND 3, GHOSTS BURST ON EVERY ENEMY FOR 15% OF ITS MAX HP.",
            mv("KICK", 55), mv("SHOW OFF", 0), mv("GALACTICA DONUTS", 75), mv("SUPER KAMEHAMEHA", 95)),
    // EPIC
    SSJ_GOKU(5, Rarity.EPIC, Family.SAIYAN, "SUPER SAIYAN GOKU",
            Stat.ATK, Stat.HP, "SUPER SAIYAN", "ONCE PER FIGHT, WHEN THE KNIGHT FALLS UNDER HALF HP, HIS ATK, DEF AND SPD ALL RISE.",
            mv("RUSH", 70), mv("POWER UP", 0), mv("SPIRIT BOMB", 90), mv("SUPER KAMEHAMEHA", 120)),
    SSJ_VEGETA(5, Rarity.EPIC, Family.SAIYAN, "SUPER SAIYAN VEGETA",
            Stat.ATK, Stat.SPD, "FINAL FLASH", "THE KNIGHT DEALS 40% MORE DAMAGE TO ENEMIES AT FULL HP.",
            mv("ELBOW", 70), mv("PRIDE", 0), mv("BIG BANG", 90), mv("FINAL FLASH", 120)),
    SSJ2_GOHAN(5, Rarity.EPIC, Family.SAIYAN, "SUPER SAIYAN 2 GOHAN",
            Stat.ATK, Stat.DEF, "ASCENDED", "THE KNIGHT'S CHANCE TO LAND A CRITICAL HIT IS DOUBLED.",
            mv("RUSH", 70), mv("ASCEND", 0), mv("MASENKO", 90), mv("SUPER KAMEHAMEHA", 120)),
    FRIEZA(5, Rarity.EPIC, Family.ALIEN, "FRIEZA",
            Stat.ATK, Stat.GOLD, "DEATH BEAM", "YOUR PET'S ATTACKS IGNORE HALF OF THE ENEMY'S DEF.",
            mv("TAIL WHIP", 70), mv("SNEER", 0), mv("DESTRUCTO DISK", 90), mv("FINGER BEAM", 115)),
    SUPER_BUU(5, Rarity.EPIC, Family.MAJIN, "SUPER BUU",
            Stat.HP, Stat.ATK, "ABSORB", "THE KNIGHT HEALS 15% OF THE DAMAGE HIS ATTACKS DEAL.",
            mv("GRAB", 70), mv("BREATH", 0), mv("SUPER E. BALL", 90), mv("KAMEHAMEHA", 120)),
    SSJ2_GOKU(5, Rarity.EPIC, Family.SAIYAN, "SUPER SAIYAN 2 GOKU",
            Stat.SPD, Stat.ATK, "ELECTRIC AURA", "EVERY ENEMY THAT HITS THE KNIGHT TAKES 25% OF THAT DAMAGE BACK.",
            mv("RUSH", 70), mv("POWER UP", 0), mv("SPIRIT BOMB", 90), mv("SUPER KAMEHAMEHA", 120)),
    MAJIN_VEGETA(5, Rarity.EPIC, Family.MAJIN, "MAJIN VEGETA",
            Stat.ATK, Stat.HP, "BERSERK", "THE LOWER THE KNIGHT'S HP, THE HARDER HE HITS (UP TO +50% NEAR 0 HP).",
            mv("ELBOW", 70), mv("MAJIN MARK", 0), mv("BIG BANG", 90), mv("FINAL FLASH", 120)),
    // LEGENDARY
    SSJ3_GOKU(5, Rarity.LEGENDARY, Family.SAIYAN, "SUPER SAIYAN 3 GOKU",
            Stat.ATK, Stat.SPD, "SUPER SAIYAN 3", "THE KNIGHT'S ATK RISES AT THE END OF EVERY ROUND.",
            mv("RUSH", 85), mv("TAIYOKEN", 0), mv("SPIRIT BOMB", 120), mv("SUPER KAMEHAMEHA", 155)),
    SSJ3_GOTENKS(5, Rarity.LEGENDARY, Family.SAIYAN, "SUPER SAIYAN 3 GOTENKS",
            Stat.SPD, Stat.HP, "GALACTICA DONUT", "EVERY ENEMY IS TRAPPED IN A RING AND LOSES ITS FIRST TURN.",
            mv("KICK", 80), mv("SHOW OFF", 0), mv("GALACTICA DONUTS", 115), mv("SUPER KAMEHAMEHA", 150)),
    KID_BUU(5, Rarity.LEGENDARY, Family.MAJIN, "KID BUU",
            Stat.ATK, Stat.HP, "UNSTOPPABLE", "ENEMIES CAN'T LOWER THE KNIGHT'S STATS.",
            mv("SCREAM", 85), mv("BREATH", 0), mv("SUPER E. BALL", 115), mv("SUPER KAMEHAMEHA", 155)),
    SUPER_BUU_GOTENKS(5, Rarity.LEGENDARY, Family.MAJIN, "SUPER BUU (GOTENKS)",
            Stat.ATK, Stat.SPD, "STOLEN POWER", "YOUR FIGHTING PET USES THE ENEMY'S ATK WHEN IT IS HIGHER THAN ITS OWN.",
            mv("GRAB", 85), mv("BREATH", 0), mv("GALACTICA DONUTS", 115), mv("KAMEHAMEHA", 150)),
    SUPER_BUU_GOHAN(5, Rarity.LEGENDARY, Family.MAJIN, "SUPER BUU (GOHAN)",
            Stat.ATK, Stat.DEF, "ULTIMATE ABSORPTION", "THE STAT BONUSES OF ALL YOUR EQUIPPED PETS ARE 50% BIGGER.",
            mv("GRAB", 85), mv("BREATH", 0), mv("SUPER E. BALL", 120), mv("SUPER KAMEHAMEHA", 160)),
    GOKU_BLACK(5, Rarity.LEGENDARY, Family.ALIEN, "GOKU BLACK",
            Stat.ATK, Stat.SPD, "GOD'S SPEED", "THE KNIGHT MOVES FIRST EVERY ROUND (NOT AGAINST BOSSES).",
            mv("CHOP", 85), mv("DARK AURA", 0), mv("DARK KI BLAST", 120), mv("BLACK KAMEHAMEHA", 155));

    // the knight's stats a pet can raise
    public enum Stat {
        ATK("ATK"), DEF("DEF"), SPD("SPD"), HP("MAX HP"), GOLD("GOLD"), XP("XP");
        public final String label;
        Stat(String label) { this.label = label; }
    }

    // what kind of creature it is (for SYNERGIES: 3 cats, 3 beasts, 3 horrors...)
    public enum Family {
        CAT("CAT"), BEAST("BEAST"), HORROR("HORROR"), SAIYAN("SAIYAN"), ALIEN("ALIEN"), MAJIN("MAJIN");
        public final String label;
        Family(String label) { this.label = label; }
    }

    // one battle move. power 0 = a support move (it buffs the knight instead of hitting)
    public static final class Move {
        public final String name;
        public final int power;
        Move(String name, int power) { this.name = name; this.power = power; }
    }

    public final int world;
    public final Family family;
    public final Rarity rarity;
    public final String name;
    public final Stat stat1, stat2;
    public final String passiveName, passiveText;
    public final Move[] moves;

    PetSpecies(int world, Rarity rarity, Family family, String name,
               Stat stat1, Stat stat2, String passiveName, String passiveText, Move... moves) {
        this.world = world;
        this.family = family;
        this.rarity = rarity;
        this.name = name;
        this.stat1 = stat1;
        this.stat2 = stat2;
        this.passiveName = passiveName;
        this.passiveText = passiveText;
        this.moves = moves;
    }

    private static Move mv(String name, int power) { return new Move(name, power); }

    // how many eggs there are (4 worlds + the DRAGON EGG)
    public static final int EGGS = 5;
    // the DRAGON EGG's number
    public static final int DRAGON = 5;

    // the pets of an egg, common first (5 for worlds 1-4, 25 for the DRAGON EGG)
    public static PetSpecies[] ofWorld(int world) {
        java.util.List<PetSpecies> out = new java.util.ArrayList<>();
        for (PetSpecies s : values()) if (s.world == world) out.add(s);
        out.sort(java.util.Comparator.comparingInt(s -> s.rarity.ordinal()));
        return out.toArray(new PetSpecies[0]);
    }

    // the pets of one rarity in an egg (one for worlds 1-4, five for the DRAGON EGG)
    public static PetSpecies[] ofWorld(int world, Rarity r) {
        java.util.List<PetSpecies> out = new java.util.ArrayList<>();
        for (PetSpecies s : values()) if (s.world == world && s.rarity == r) out.add(s);
        return out.toArray(new PetSpecies[0]);
    }

    // the eggs' names
    public static String eggName(int world) {
        switch (world) {
            case 1: return "ASHEN EGG";
            case 2: return "VERDANT EGG";
            case 3: return "LANTERN EGG";
            case 4: return "HOLLOW EGG";
            default: return "DRAGON EGG";
        }
    }

    // a short tag for the egg (the index rows)
    public static String eggTag(int world) { return new String[]{ "", "ASH", "VER", "LAN", "HOL", "DRA" }[world]; }
}