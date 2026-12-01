package Pets;

import java.awt.Color;

// PETS: how rare a pet is. Each egg holds one of each rarity.
//   weight     the base chance out of 100 (luck 0)
//   luckBoost  how much luck 999 multiplies that weight by (1 + luckBoost); commons get LESS likely as luck goes up
//   power      the rarity's share of bonuses (a legendary's bonuses are 6x a common's)
public enum Rarity {
    COMMON("COMMON", new Color(196, 196, 186), 55, -0.6f, 1.0f),
    UNCOMMON("UNCOMMON", new Color(110, 200, 110), 27, 0.2f, 1.7f),
    RARE("RARE", new Color(90, 150, 245), 12, 1.5f, 2.7f),
    EPIC("EPIC", new Color(190, 100, 240), 5, 3.5f, 4.0f),
    LEGENDARY("LEGENDARY", new Color(255, 196, 60), 1, 7.0f, 6.0f);

    public final String label;
    public final Color color;
    public final float weight;     // BALANCE: base odds (55 / 27 / 12 / 5 / 1 out of 100)
    public final float luckBoost;  // BALANCE: at luck 999 the odds become about 19% / 28% / 26% / 20% / 7%
    public final float power;      // BALANCE: how strong this rarity's bonuses are

    Rarity(String label, Color color, float weight, float luckBoost, float power) {
        this.label = label;
        this.color = color;
        this.weight = weight;
        this.luckBoost = luckBoost;
        this.power = power;
    }
}