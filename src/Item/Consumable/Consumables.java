package Item.Consumable;

import Engine.ImageLoader;
import GameObject.SpriteSheet;
import java.awt.image.BufferedImage;

import static Item.Item.ItemRarity.COMMON;

// Every consumable in the game, defined once. The registrars register these constants and test code references them directly,
// so no consumable is ever looked up by a string. BasicConsumable is immutable, so one shared instance per consumable is safe.
// PLACEHOLDER restore amounts until the hunger/hydration numbers are balanced.
public final class Consumables {
    private Consumables() {}

    // Update "Consumables.png" and the 16, 16 sprite dimensions to match your actual file
    private static final BufferedImage SHEET = ImageLoader.load("Consumables.png");
    private static final int ICON_W = SHEET.getWidth();
    private static final int ICON_H = SHEET.getHeight() / 2;

    private static final SpriteSheet RATION_SPRITE = new SpriteSheet(SHEET, ICON_W, ICON_H, 0, 0, false);
    private static final SpriteSheet WATER_SPRITE = new SpriteSheet(SHEET, ICON_W, ICON_H, 1, 0, false);

    public static final BasicConsumable HARDTACK_RATION = BasicConsumable.food("HardtackRation", RATION_SPRITE, COMMON, 30);
    public static final BasicConsumable REGULAR_RATION = BasicConsumable.food("RegularRation", RATION_SPRITE, COMMON, 30);
    public static final BasicConsumable WATER_BOTTLE = BasicConsumable.water("WaterBottle", WATER_SPRITE, COMMON, 40);
}
