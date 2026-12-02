package Item;

import BattleSystem.Balance;
import xp.XP;

import java.util.*;

// Per-item level, XP and durability, plus the scaling rules that turn an item's level 1 values into its
// current values. Every Item owns exactly one of these, so two copies of the same sword track their own state.
//
// BALANCE CHANGES (search for "BALANCE:"): only the two growth numbers below (attack and defense, 0.03 -> 0.05).
// Items now also gain XP from battles (PlayBattleScreen gives every equipped item a share of the battle's XP), so these
// growth rates finally matter in play.
// GEAR XP CHANGE: gear now levels EXACTLY like the knight: the same XP curve (Balance.xpToNextLevel, Medium Fast:
// (L+1)^3 - L^3, so level 1 -> 2 needs 7 XP) and the same level cap (Balance.MAX_LEVEL). It was 100 x L^1.5 (100 XP for
// level 2), so gear lagged far behind the knight. Gear gets the full battle XP (Balance.ITEM_XP_SHARE = 1.0) and the
// quests' XP too (StoryDirector.complete), so equipped gear keeps pace with the knight.
public final class ItemStats {
    private static final int MAX_LVL = Balance.MAX_LEVEL;   // GEAR XP: the knight's cap (100)

    // a buff or ability can never be worth more than 6 times its base stat buff (its lvl one value)
    private static final double MAX_SCALE = 6.0;

    // cap on chance type buffs since a chance type buff at 100% is meaningless
    private static final double CHANCE_CEILING = 0.95;

    // chance buffs are stored here inside a unmodifiable set, these have the CHANCE_CEILING applied to them
    private static final Set<Item.ItemBuffs> CHANCE_BUFFS = Collections.unmodifiableSet(EnumSet.of(
            Item.ItemBuffs.CRIT_CHANCE, Item.ItemBuffs.ACCURACY,
            Item.ItemBuffs.DMG_REDUCTION, Item.ItemBuffs.PIERCING));

    private static final double EPSILON = 1e-9;

    // growth rate formula -> scaled value = level 1 value * (1 + growth * (level - 1))
    // BALANCE: attack and defense growth 0.03 -> 0.05 (a level 30 sword now hits 2.45x its level 1 damage, was 1.87x)
    private static final double DEFAULT_ATTACK_GROWTH = 0.05;
    private static final double DEFAULT_DEFENSE_GROWTH = 0.05;
    private static final double DEFAULT_BUFF_GROWTH = 0.02;
    private static final double DEFAULT_ABILITY_GROWTH = 0.02;
    private static final double DEFAULT_DURABILITY_GROWTH = 0.02;

    // fixed per item stats
    private final int baseMaxDurability;
    private final double attackGrowth;
    private final double defenseGrowth;
    private final double buffGrowth;
    private final double abilityGrowth;
    private final double durabilityGrowth;
    // this map lets one ability scale differently from the rest
    private final Map<Item.ItemAbilities, Double> abilityGrowthOverrides;

    // changes over the life of the item - lvl and xp are a part of the XP class
    // durability modifier is only for items to track when they will break
    private final XP progress = new XP(MAX_LVL, ItemStats::xpRequiredToLeaveLvl);
    private int itemDurability;

    public ItemStats(final int baseMaxDurability, double attackGrowth, double defenseGrowth, double buffGrowth,
                     double abilityGrowth, double durabilityGrowth, Map<Item.ItemAbilities, Double> abilityGrowthOverrides) {
        // disallow baseMaxDurability be less than or equal to 0
        if (baseMaxDurability <= 0) {
            throw new IllegalArgumentException("Base max durability must be positive, but got: " + baseMaxDurability);
        }
        // disallow negative growth rate values
        if (attackGrowth < 0 || defenseGrowth < 0 || buffGrowth < 0 || abilityGrowth < 0 || durabilityGrowth < 0) {
            throw new IllegalArgumentException("Growth rates cannot be negative");
        }
        this.baseMaxDurability = baseMaxDurability;
        this.attackGrowth = attackGrowth;
        this.defenseGrowth = defenseGrowth;
        this.buffGrowth = buffGrowth;
        this.abilityGrowth = abilityGrowth;
        this.durabilityGrowth = durabilityGrowth;
        this.abilityGrowthOverrides = abilityGrowthOverrides.isEmpty() ? Map.of()
                : Collections.unmodifiableMap(new EnumMap<>(abilityGrowthOverrides));
        this.itemDurability = baseMaxDurability;
    }

    // constructor for initializing the default values
    public ItemStats(final int baseMaxDurability) {
        this(baseMaxDurability, DEFAULT_ATTACK_GROWTH, DEFAULT_DEFENSE_GROWTH, DEFAULT_BUFF_GROWTH,
                DEFAULT_ABILITY_GROWTH, DEFAULT_DURABILITY_GROWTH, Map.of());
    }

    public static int getMaxLvl() { return MAX_LVL; }

    // gets the default for any item that does not set its own
    // these are placeholders for now before testing
    public static ItemStats getDefaultsForItemRarity(final Item.ItemRarity itemRarity) {
        Objects.requireNonNull(itemRarity, "item rarity cannot be null");
        return new ItemStats(switch (itemRarity) {
            case COMMON -> 50;
            case UNCOMMON -> 75;
            case EPIC -> 110;
            case LEGENDARY -> 160;
        });
    }

    // the counting of the xp, lvls, and max lvl is done by the XP class
    // item specific is the curve and what happens with the durability
    public int getLvl() { return progress.getLvl(); }
    public boolean isMaxLvl() { return progress.isMaxLvl(); }
    public long getXp() { return progress.getCurrXP(); }

    // xp needed to go from one lvl to the next
    // GEAR XP: the knight's own curve (Balance.xpToNextLevel, Medium Fast). Was Math.round(100 * lvl^1.5).
    public static long xpRequiredToLeaveLvl(final int lvl) {
        return Math.max(1, Balance.xpToNextLevel(lvl));   // never 0 (the XP class needs a positive number below the cap)
    }

    // gets the xp still needed to advance up one lvl
    public long getXpToNextLvl() { return progress.getXpToNextLvl(); }

    // track how full the xp bar is - a max lvl item's bar does not change
    public double getXpBarFullness() { return progress.getXpFraction(); }

    // adds the xp + returns how many lvls gained
    public int addXp(final long amount) {
        int maxBefore = getItemMaxDurability();
        int xpGained = progress.addXP(amount);

        // growing max durability also grows current durability by the same amount, so leveling up doesn't leave
        // an item stuck at a lower percentage.
        if (xpGained > 0 && itemDurability > 0) {
            itemDurability = Math.min(getItemMaxDurability(), itemDurability + (getItemMaxDurability() - maxBefore));
        }
        return xpGained;
    }

    // puts the level, xp and durability back to saved values, used when loading a save
    public void restore(final int lvl, final long xp, final int durability) {
        progress.restore(lvl, xp);
        itemDurability = Math.max(0, Math.min(durability, getItemMaxDurability()));
    }

    // gets the max durability of an item
    public int getItemMaxDurability() { return (int)Math.round(scale(baseMaxDurability, durabilityGrowth)); }
    public int getDurability() { return this.itemDurability; }
    public boolean isBroken() { return itemDurability <= 0; }
    public double getDurabilityFraction() { return (double) itemDurability / getItemMaxDurability(); }

    // damages the item
    public void damageItem(final int amount) {
        if (amount > 0) itemDurability = Math.max(0, itemDurability - amount);
    }

    // repairs the item
    public void repairItem(final int amount) {
        if (amount > 0) itemDurability = Math.min(getItemMaxDurability(), itemDurability + amount);
    }

    // scales item atk and def
    public int scaleAttack(final int baseAttack) { return (int) Math.round(scale(baseAttack, attackGrowth)); }
    public int scaleDefense(final int baseDefense) { return (int) Math.round(scale(baseDefense, defenseGrowth)); }

    // scales the item buff, capped at MAX_SCALE * its lvl 1 value
    // chance-type buffs are held under their cap unless the raw value starts above that cap
    public double scaleBuff(final Item.ItemBuffs buff, final double baseValue) {
        double value = Math.min(scale(baseValue, buffGrowth), baseValue * MAX_SCALE);
        if (CHANCE_BUFFS.contains(buff)) //noinspection MathClampMigration
            value = Math.min(value, Math.max(CHANCE_CEILING, baseValue));
        return value;
    }

    // gets the buff's cap, returns true if the cap is reached
    public boolean isBuffCapped(final Item.ItemBuffs buff, final double baseValue) {
        // cant have a value less than zero
        if (baseValue <= 0) return false;
        double value = scaleBuff(buff, baseValue);
        if (value >= baseValue * MAX_SCALE - EPSILON) return true;
        return CHANCE_BUFFS.contains(buff) && value >= Math.max(CHANCE_CEILING, baseValue) - EPSILON;
    }

    // scale the item's ability using the same rules as the buffs
    public double scaleAbility(final Item.ItemAbilities ability, final double baseValue) {
        double growth = abilityGrowthOverrides.getOrDefault(ability, abilityGrowth);
        return Math.min(scale(baseValue, growth), baseValue * MAX_SCALE);
    }

    private double scale(final double base, final double growth) {
        return base * (1.0 + growth * (getLvl() - 1));
    }
}