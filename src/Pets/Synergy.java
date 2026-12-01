package Pets;

import Pets.PetSpecies.Family;
import Pets.PetSpecies.Stat;

import java.util.ArrayList;
import java.util.List;

// PETS: SYNERGIES. Bonuses for the MIX of pets you have equipped (all 3 slots count, not just the fighter): its family
// (cat / beast / horror), its egg, its rarity and its level. They are listed
// in the pet screen's SYNERGY tab, and the ones that are on show under the slots. They stack with the pets' own bonuses and
// are flat (they don't grow with level), so a team of cheap World 1 pets can still be worth running in World 4.
// BALANCE: every number here.
public enum Synergy {
    NINE_LIVES("NINE LIVES", "3 CATS", "THEY HUNT AS ONE.",
            new Stat[]{ Stat.ATK, Stat.SPD }, new float[]{ 12, 10 }),
    THE_WILD("THE WILD", "3 BEASTS", "NOBODY GETS PAST ALL OF THEM.",
            new Stat[]{ Stat.DEF, Stat.HP, Stat.ATK }, new float[]{ 12, 12, 5 }),
    THE_DEEP_DARK("THE DEEP DARK", "3 HORRORS", "THINGS THAT SHOULD NOT BE, ON YOUR SIDE.",
            new Stat[]{ Stat.ATK, Stat.XP }, new float[]{ 14, 12 }),
    HOMEWORLD("HOMEWORLD", "3 PETS FROM THE SAME EGG", "THEY GREW UP TOGETHER.",
            new Stat[]{ Stat.ATK, Stat.DEF, Stat.SPD, Stat.HP }, new float[]{ 8, 8, 8, 8 }),
    KINDRED("KINDRED", "EXACTLY 2 OF ONE FAMILY", "TWO OF A KIND LOOK AFTER EACH OTHER.",
            new Stat[]{ Stat.ATK, Stat.DEF, Stat.SPD, Stat.HP }, new float[]{ 4, 4, 4, 4 }),
    MENAGERIE("MENAGERIE", "3 PETS OF 3 DIFFERENT FAMILIES", "A STRANGE LITTLE ARMY.",
            new Stat[]{ Stat.ATK, Stat.DEF, Stat.SPD, Stat.HP }, new float[]{ 6, 6, 6, 6 }),
    HUMBLE_BEGINNINGS("HUMBLE BEGINNINGS", "3 COMMON PETS", "NOTHING SPECIAL. TOGETHER, SOMETHING.",
            new Stat[]{ Stat.XP, Stat.GOLD, Stat.ATK, Stat.DEF }, new float[]{ 20, 20, 8, 8 }),
    FIRST_AND_LAST("FIRST AND LAST", "A COMMON AND A LEGENDARY", "THE SMALLEST AND THE GREATEST.",
            new Stat[]{ Stat.XP, Stat.GOLD, Stat.SPD }, new float[]{ 10, 10, 6 }),
    OLD_FRIENDS("OLD FRIENDS", "3 PETS AT LV 50 OR MORE", "THEY HAVE COME A LONG WAY WITH YOU.",
            new Stat[]{ Stat.ATK, Stat.DEF, Stat.SPD, Stat.HP }, new float[]{ 10, 10, 10, 10 }),
    THE_HOLLOW_CHOIR("THE HOLLOW CHOIR", "GLITCH CAT, STARCALLER AND SHARD OF DABBAH", "THREE THINGS THAT SHOULD NOT BE.",
            new Stat[]{ Stat.ATK, Stat.DEF, Stat.SPD, Stat.HP, Stat.GOLD, Stat.XP }, new float[]{ 15, 15, 15, 15, 15, 15 }),
    // the DRAGON EGG ("ANY GOKU" = Goku in any form: base, Super Saiyan or Super Saiyan 3)
    SAIYAN_PRIDE("SAIYAN PRIDE", "3 SAIYANS", "A RACE OF WARRIORS.",
            new Stat[]{ Stat.ATK, Stat.SPD }, new float[]{ 15, 10 }),
    MAJIN_MARK("MAJIN MARK", "3 MAJINS", "IT KEEPS COMING BACK.",
            new Stat[]{ Stat.HP, Stat.ATK }, new float[]{ 15, 10 }),
    ETERNAL_RIVALS("ETERNAL RIVALS", "ANY GOKU AND ANY VEGETA", "NEITHER WILL LOSE IN FRONT OF THE OTHER.",
            new Stat[]{ Stat.ATK, Stat.SPD }, new float[]{ 10, 10 }),
    FATHER_AND_SON("FATHER AND SON", "ANY GOKU AND ANY GOHAN", "ONE BEAM, TWO HEARTS.",
            new Stat[]{ Stat.ATK, Stat.DEF, Stat.XP }, new float[]{ 8, 8, 10 }),
    FUSION_DANCE("FUSION DANCE", "ANY GOTEN AND ANY KID TRUNKS", "FU... SION... HA!",
            new Stat[]{ Stat.SPD, Stat.ATK }, new float[]{ 12, 8 }),
    MENTOR("MENTOR", "PICCOLO AND ANY GOHAN", "THE FIRST ONE WHO BELIEVED IN HIM.",
            new Stat[]{ Stat.DEF, Stat.XP }, new float[]{ 10, 15 }),
    MIRROR_MATCH("MIRROR MATCH", "GOKU BLACK AND ANY GOKU", "THE SAME FACE. NOT THE SAME HEART.",
            new Stat[]{ Stat.ATK, Stat.SPD }, new float[]{ 12, 12 });

    public final String name, need, flavour;
    public final Stat[] stats;
    public final float[] pct;

    Synergy(String name, String need, String flavour, Stat[] stats, float[] pct) {
        this.name = name;
        this.need = need;
        this.flavour = flavour;
        this.stats = stats;
        this.pct = pct;
    }

    // a secret one shows "???" until you have found all its pets
    public boolean secret() { return this == THE_HOLLOW_CHOIR; }

    public boolean revealed() {
        return !secret() || (PetState.seen(PetSpecies.GLITCH_CAT) && PetState.seen(PetSpecies.STARCALLER) && PetState.seen(PetSpecies.SHARD_OF_DABBAH));
    }

    // the bonus to one stat (0 = none)
    public float pctFor(Stat s) {
        for (int i = 0; i < stats.length; i++) if (stats[i] == s) return pct[i];
        return 0;
    }

    // e.g. "+12% ATK  +8% SPD"
    public String bonusText() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < stats.length; i++) b.append(i > 0 ? "  " : "").append("+").append(Math.round(pct[i])).append("% ").append(stats[i].label);
        return b.toString();
    }

    // is it on for these equipped pets?
    public boolean active(List<PetState.OwnedPet> team) {
        int n = team.size();
        int[] fam = new int[Family.values().length];
        int[] egg = new int[PetSpecies.EGGS + 1];
        int commons = 0, legends = 0, veterans = 0;
        for (PetState.OwnedPet p : team) {
            fam[p.species.family.ordinal()]++;
            egg[p.species.world]++;
            if (p.species.rarity == Rarity.COMMON) commons++;
            if (p.species.rarity == Rarity.LEGENDARY) legends++;
            if (p.level >= 50) veterans++;
        }
        int families = 0, maxFam = 0, maxEgg = 0;
        for (int f : fam) { if (f > 0) families++; maxFam = Math.max(maxFam, f); }
        for (int e : egg) maxEgg = Math.max(maxEgg, e);
        switch (this) {
            case NINE_LIVES: return fam[Family.CAT.ordinal()] == 3;
            case THE_WILD: return fam[Family.BEAST.ordinal()] == 3;
            case THE_DEEP_DARK: return fam[Family.HORROR.ordinal()] == 3;
            case HOMEWORLD: return maxEgg == 3;
            case KINDRED: return maxFam == 2;
            case MENAGERIE: return n == 3 && families == 3;
            case HUMBLE_BEGINNINGS: return commons == 3;
            case FIRST_AND_LAST: return commons > 0 && legends > 0;
            case OLD_FRIENDS: return veterans == 3;
            case SAIYAN_PRIDE: return fam[Family.SAIYAN.ordinal()] == 3;
            case MAJIN_MARK: return fam[Family.MAJIN.ordinal()] == 3;
            case ETERNAL_RIVALS: return hasLine(team, "GOKU") && hasLine(team, "VEGETA");
            case FATHER_AND_SON: return hasLine(team, "GOKU") && hasLine(team, "GOHAN");
            case FUSION_DANCE: return hasLine(team, "GOTEN") && hasLine(team, "KID_TRUNKS");
            case MENTOR: return hasLine(team, "PICCOLO") && hasLine(team, "GOHAN");
            case MIRROR_MATCH: return hasLine(team, "GOKU_BLACK") && hasLine(team, "GOKU");
            default: {
                boolean a = false, b = false, c = false;
                for (PetState.OwnedPet p : team) {
                    a |= p.species == PetSpecies.GLITCH_CAT;
                    b |= p.species == PetSpecies.STARCALLER;
                    c |= p.species == PetSpecies.SHARD_OF_DABBAH;
                }
                return a && b && c;
            }
        }
    }

    // the character a DRAGON EGG pet is, whatever its form: SSJ3_GOKU -> GOKU, SSJ_TEEN_GOHAN -> GOHAN
    static String line(PetSpecies s) {
        String n = s.name();
        String before;
        do {
            before = n;
            for (String pre : new String[]{ "SSJ_", "SSJ2_", "SSJ3_", "YOUNG_", "MYSTIC_", "TEEN_", "MAJIN_" })
                if (n.startsWith(pre)) n = n.substring(pre.length());
        } while (!n.equals(before));
        return n;
    }

    private static boolean hasLine(List<PetState.OwnedPet> team, String who) {
        for (PetState.OwnedPet p : team) if (line(p.species).equals(who)) return true;
        return false;
    }

    // the synergies that are on right now
    public static List<Synergy> activeNow() {
        List<PetState.OwnedPet> team = new ArrayList<>();
        for (int s = 0; s < 3; s++) {
            PetState.OwnedPet p = PetState.equippedPet(s);
            if (p != null) team.add(p);
        }
        List<Synergy> out = new ArrayList<>();
        for (Synergy y : values()) if (y.active(team)) out.add(y);
        return out;
    }
}