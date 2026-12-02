package Item;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// LOOT: a random piece of gear (sword, bow, shield or armor) from a world's loot pool, dropped after a won battle
// (PlayBattleScreen.victory). Every world's pool is the 20 items of its folders Item.*.World1-4. A rarer item is less likely:
// the weights are below. The item is built the same way a save loads one (its class name, the SpriteSheet constructor with
// null, which makes it load its own picture), so a new item class only needs a line in POOL.
public final class LootDrops {
    private LootDrops() {}

    // BALANCE: the chance that a won battle drops an item (bosses always drop one)
    public static final double DROP_CHANCE = 0.25;

    // BALANCE: how likely each rarity is, relative to the others (common items are the most common drops)
    private static int weight(String rarity) {
        switch (rarity) {
            case "COMMON": return 50;
            case "UNCOMMON": return 30;
            case "EPIC": return 15;
            default: return 5;   // LEGENDARY
        }
    }

    // { world, rarity, class, the name the player sees }
    private static final String[][] POOL = {
            { "1", "COMMON", "Item.Armor.World1.BeggarsWrapsArmor", "BEGGAR'S WRAPS" },
            { "1", "EPIC", "Item.Armor.World1.FamineEdgeVestmentsArmor", "FAMINE-EDGE VESTMENTS" },
            { "1", "COMMON", "Item.Armor.World1.PatchedLeatherArmor", "PATCHED LEATHER" },
            { "1", "UNCOMMON", "Item.Armor.World1.ScavengersHideArmor", "SCAVENGER'S HIDE" },
            { "1", "LEGENDARY", "Item.Armor.World1.WraithboneMailArmor", "WRAITHBONE MAIL" },
            { "1", "COMMON", "Item.RangedWeapon.World1.CrackedHuntingBow", "CRACKED HUNTING BOW" },
            { "1", "EPIC", "Item.RangedWeapon.World1.FamineEdgeLongbow", "FAMINE-EDGE LONGBOW" },
            { "1", "UNCOMMON", "Item.RangedWeapon.World1.ScavengersCrossBow", "SCAVENGER'S CROSSBOW" },
            { "1", "COMMON", "Item.RangedWeapon.World1.SplinteredSling", "SPLINTERED SLING" },
            { "1", "LEGENDARY", "Item.RangedWeapon.World1.WraithboneRepeater", "WRAITHBONE REPEATER" },
            { "1", "EPIC", "Item.Shield.World1.FamineEdgeAegis", "FAMINE-EDGE AEGIS" },
            { "1", "COMMON", "Item.Shield.World1.PatchedWoodShield", "PATCHED WOOD SHIELD" },
            { "1", "UNCOMMON", "Item.Shield.World1.ScavengersRoundShield", "SCAVENGER'S ROUND SHIELD" },
            { "1", "COMMON", "Item.Shield.World1.WarpedBucklerShield", "WARPED BUCKLER" },
            { "1", "LEGENDARY", "Item.Shield.World1.WraithboneBulwarkShield", "WRAITHBONE BULWARK" },
            { "1", "COMMON", "Item.Sword.World1.BentKitchenCleaver", "BENT KITCHEN CLEAVER" },
            { "1", "EPIC", "Item.Sword.World1.FamineEdgeBlade", "FAMINE-EDGE BLADE" },
            { "1", "COMMON", "Item.Sword.World1.RustedShortSword", "RUSTED SHORTSWORD" },
            { "1", "UNCOMMON", "Item.Sword.World1.ScavengersFalchion", "SCAVENGER'S FALCHION" },
            { "1", "LEGENDARY", "Item.Sword.World1.WraithboneSaber", "WRAITHBONE SABER" },
            { "2", "EPIC", "Item.Armor.World2.BaronsPlateArmor", "BARON'S PLATE" },
            { "2", "LEGENDARY", "Item.Armor.World2.ClearedWoodWarplateArmor", "CLEARED WOOD WARPLATE" },
            { "2", "UNCOMMON", "Item.Armor.World2.EnforcersChainmailArmor", "ENFORCER'S CHAINMAIL" },
            { "2", "COMMON", "Item.Armor.World2.MilitiaLeathers", "MILITIA LEATHERS" },
            { "2", "COMMON", "Item.Armor.World2.WoodmansHide", "WOODMAN'S HIDE" },
            { "2", "EPIC", "Item.RangedWeapon.World2.BaronsRecurve", "BARON'S RECURVE" },
            { "2", "LEGENDARY", "Item.RangedWeapon.World2.ClearedWoodArbalest", "CLEARED WOOD ARBALEST" },
            { "2", "UNCOMMON", "Item.RangedWeapon.World2.EnforcersLongbow", "ENFORCER'S LONGBOW" },
            { "2", "COMMON", "Item.RangedWeapon.World2.MilitiaShortbow", "MILITIA SHORTBOW" },
            { "2", "COMMON", "Item.RangedWeapon.World2.WoodsmansCrossbow", "WOODSMAN'S CROSSBOW" },
            { "2", "EPIC", "Item.Shield.World2.BaronsHeaterShield", "BARON'S HEATER" },
            { "2", "LEGENDARY", "Item.Shield.World2.ClearedWoodBulwarkShield", "CLEARED WOOD BULWARK" },
            { "2", "UNCOMMON", "Item.Shield.World2.EnforcersKiteShield", "ENFORCER'S KITE SHIELD" },
            { "2", "COMMON", "Item.Shield.World2.MilitiaBuckler", "MILITIA BUCKLER" },
            { "2", "COMMON", "Item.Shield.World2.WoodsmansTarge", "WOODSMAN'S TARGE" },
            { "2", "EPIC", "Item.Sword.World2.BaronsBroadsword", "BARON'S BROADSWORD" },
            { "2", "LEGENDARY", "Item.Sword.World2.ClearedWoodZweihander", "CLEARED WOOD ZWEIHANDER" },
            { "2", "UNCOMMON", "Item.Sword.World2.EnforcersLongsword", "ENFORCER'S LONGSWORD" },
            { "2", "COMMON", "Item.Sword.World2.MilitiaShortsword", "MILITIA SHORTSWORD" },
            { "2", "COMMON", "Item.Sword.World2.WoodsmansCleaver", "WOODSMAN'S CLEAVER" },
            { "3", "LEGENDARY", "Item.Armor.World3.BeastbaneAegisPlate", "BEASTBANE AEGIS PLATE" },
            { "3", "EPIC", "Item.Armor.World3.HuntCaptainsWarplate", "HUNT CAPTAIN'S WARPLATE" },
            { "3", "EPIC", "Item.Armor.World3.InquisitorsVestmentsArmor", "INQUISITOR'S VESTMENTS" },
            { "3", "LEGENDARY", "Item.Armor.World3.ShepherdsVigilRaimentArmor", "SHEPHERD'S VIGIL RAIMENT" },
            { "3", "EPIC", "Item.Armor.World3.ZealotsPlateArmor", "ZEALOT'S PLATE" },
            { "3", "LEGENDARY", "Item.RangedWeapon.World3.BeastbaneBallista", "BEASTBANE BALLISTA" },
            { "3", "EPIC", "Item.RangedWeapon.World3.HuntCaptainsArbalest", "HUNT CAPTAIN'S ARBALEST" },
            { "3", "EPIC", "Item.RangedWeapon.World3.InquisitorsCrossbow", "INQUISITOR'S CROSSBOW" },
            { "3", "LEGENDARY", "Item.RangedWeapon.World3.ShepherdsVigilBow", "SHEPHERD'S VIGIL BOW" },
            { "3", "EPIC", "Item.RangedWeapon.World3.ZealotsLongbow", "ZEALOT'S LONGBOW" },
            { "3", "LEGENDARY", "Item.Shield.World3.BeastbaneBarrier", "BEASTBANE BARRIER" },
            { "3", "EPIC", "Item.Shield.World3.HuntCaptainsBulwark", "HUNT CAPTAIN'S BULWARK" },
            { "3", "EPIC", "Item.Shield.World3.InquisitorsKiteShield", "INQUISITOR'S KITE SHIELD" },
            { "3", "LEGENDARY", "Item.Shield.World3.ShepherdsVigilWard", "SHEPHERD'S VIGIL WARD" },
            { "3", "EPIC", "Item.Shield.World3.ZealotsAegis", "ZEALOT'S AEGIS" },
            { "3", "LEGENDARY", "Item.Sword.World3.BeastbaneGreatsword", "BEASTBANE GREATSWORD" },
            { "3", "EPIC", "Item.Sword.World3.HuntCaptainsLongsword", "HUNT CAPTAIN'S LONGSWORD" },
            { "3", "EPIC", "Item.Sword.World3.InquisitorsBlade", "INQUISITOR'S BLADE" },
            { "3", "LEGENDARY", "Item.Sword.World3.ShepherdsVigil", "SHEPHERD'S VIGIL" },
            { "3", "EPIC", "Item.Sword.World3.ZealotsFalchion", "ZEALOT'S FALCHION" },
            { "4", "EPIC", "Item.Armor.World4.BeastSlayerWarplate", "BEAST SLAYER WARPLATE" },
            { "4", "EPIC", "Item.Armor.World4.CrusadersPlateArmor", "CRUSADER'S PLATE" },
            { "4", "LEGENDARY", "Item.Armor.World4.DabbahsJudgmentAegisPlate", "DABBAH'S JUDGMENT AEGIS PLATE" },
            { "4", "EPIC", "Item.Armor.World4.MarkedReckonersRaiment", "MARKED RECKONER'S RAIMENT" },
            { "4", "LEGENDARY", "Item.Armor.World4.WitnesssRequiemMailArmor", "WITNESS'S REQUIEM MAIL" },
            { "4", "EPIC", "Item.RangedWeapon.World4.BeastSlayerLongbow", "BEAST SLAYER LONGBOW" },
            { "4", "EPIC", "Item.RangedWeapon.World4.CrusadersCrossbow", "CRUSADER'S CROSSBOW" },
            { "4", "LEGENDARY", "Item.RangedWeapon.World4.DabbahsJudgmentBow", "DABBAH'S JUDGMENT BOW" },
            { "4", "EPIC", "Item.RangedWeapon.World4.MarkedReckonersBow", "MARKED RECKONER'S BOW" },
            { "4", "LEGENDARY", "Item.RangedWeapon.World4.WitnesssRequiemRepeater", "WITNESS'S REQUIEM REPEATER" },
            { "4", "EPIC", "Item.Shield.World4.BeastSlayerAegis", "BEAST SLAYER AEGIS" },
            { "4", "EPIC", "Item.Shield.World4.CrusadersBulwarkShield", "CRUSADER'S BULWARK SHIELD" },
            { "4", "LEGENDARY", "Item.Shield.World4.DabbahsJudgmentBarrier", "DABBAH'S JUDGMENT BARRIER" },
            { "4", "EPIC", "Item.Shield.World4.MarkedReckonersWard", "MARKED RECKONER'S WARD" },
            { "4", "LEGENDARY", "Item.Shield.World4.WitnesssRequiemShield", "WITNESS'S REQUIEM SHIELD" },
            { "4", "EPIC", "Item.Sword.World4.BeastSlayerGreatsword", "BEAST SLAYER GREATSWORD" },
            { "4", "EPIC", "Item.Sword.World4.CrusadersLongsword", "CRUSADER'S LONGSWORD" },
            { "4", "LEGENDARY", "Item.Sword.World4.DabbahsJudgment", "DABBAH'S JUDGMENT" },
            { "4", "EPIC", "Item.Sword.World4.MarkedReckonersBlade", "MARKED RECKONER'S BLADE" },
            { "4", "LEGENDARY", "Item.Sword.World4.WitnesssRequiem", "WITNESS'S REQUIEM" },
    };

    // one dropped item: the item and its name (or null when nothing could be made)
    public static final class Drop {
        public final Item item;
        public final String name;
        Drop(Item item, String name) { this.item = item; this.name = name; }
    }

    // a random item from this world's pool (world 1-4), weighted by rarity
    public static Drop roll(int world, Random rng) {
        List<String[]> pool = new ArrayList<>();
        int total = 0;
        for (String[] row : POOL) if (Integer.parseInt(row[0]) == world) { pool.add(row); total += weight(row[1]); }
        if (pool.isEmpty()) return null;
        int r = rng.nextInt(total);
        for (String[] row : pool) {
            r -= weight(row[1]);
            if (r < 0) return make(row);
        }
        return make(pool.get(pool.size() - 1));
    }

    private static Drop make(String[] row) {
        try {
            Item it = Class.forName(row[2]).asSubclass(Item.class)
                    .getConstructor(GameObject.SpriteSheet.class).newInstance((Object) null);
            return new Drop(it, row[3]);
        } catch (ReflectiveOperationException | ClassCastException | LinkageError e) {
            System.err.println("Loot: could not make " + row[2] + ": " + e);
            return null;
        }
    }
}