package Screens;

import BattleSystem.BattleUI;
import Enchantment.Enchantment;
import Enchantment.Enchantment.EnchantmentType;
import Enchantment.EnchantmentConfig;
import Engine.*;
import Item.Consumable.Consumable;
import Item.Item;
import Item.ItemNames;
import SpriteFont.SpriteFont;
import Survival.SurvivalResult;
import inventory.Inventory;
import Item.ItemStats;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.util.*;
import java.util.List;

// The inventory, drawn with the same pixel font (VCR OSD Mono) as the title screen and the battle screens.
public final class InventoryScreen extends Screen {
    private final KeyLocker keyLocker = new KeyLocker();
    private final PlayLevelScreen playLevelScreen;
    private SpriteFont instructions;
    private static final int COLS = 5;
    private static final int ROWS = 4;
    private static final int SLOT = 56;
    private static final int GAP = 8;
    private static final int PITCH = SLOT + GAP;
    private static final Color SLOT_FILL = new Color(35, 35, 35);
    private static final Color SLOT_BORDER = new Color(90, 90, 90);
    private static final Color PANEL_FILL = new Color(60, 60, 60);
    private static final Color DIM = new Color(0, 0, 0, 140);
    private static final Color GOLD = new Color(230, 190, 40); // a value that has stopped growing with level
    private static final Color BAR_BACK = new Color(20, 20, 20);
    private static final Color XP_COLOR = new Color(80, 140, 220);
    private static final Color ENCHANT_COLOR = new Color(175, 130, 235);   // the enchantments on an item, so they stand apart from the base buffs
    private static final Color DURABILITY_HIGH = new Color(80, 170, 80);
    private static final Color DURABILITY_MID = new Color(220, 190, 50);
    private static final Color DURABILITY_LOW = new Color(200, 60, 60);
    private static final Font NAME_FONT = new Font("Arial", Font.BOLD, 18);
    private static final Font BODY_FONT = new Font("Arial", Font.PLAIN, 14);;
    private static final String INSTRUCTIONS = "ARROWS: MOVE   ENTER: EQUIP / USE   ESC: CLOSE";
    private static final int NAME_SCALE = 2;   // item name
    private static final int BODY_SCALE = 2;   // rarity + stats (a line that is too wide for the panel drops to scale 1 by itself)
    private static final int HELP_SCALE = 2;   // instructions line
    private static final int BODY_BASELINE_OFFSET = 12; // top-to-baseline gap between the pixel-font name and the body text
    private int row, col;
    private String resultMessage = "";   // what the last consumable did, shown at the bottom of the panel until the next use or until the screen reopens
    private int panelX, panelY, panelW, panelH, slotsY, equipX, gridX, detailX, detailW, detailH;
    private final int screenWidth = ScreenManager.getScreenWidth();
    private final int screenHeight = ScreenManager.getScreenHeight();
    private static final Key[] INPUT_KEYS = new Key[]{ Key.ESC, Key.UP, Key.DOWN, Key.LEFT, Key.RIGHT, Key.ENTER, Key.I, Key.W };

    public InventoryScreen(PlayLevelScreen playLevelScreen) {
        this.playLevelScreen = playLevelScreen;
        initialize();
    }

    @Override
    public void initialize() {
        instructions = new SpriteFont("Arrows: move   ENTER: equip / use   ESC: close", 80, 70, "Arial", 25, Color.white);
        instructions.setOutlineColor(Color.black);
        resultMessage = "";
        keyLocker.lockKey(Key.ESC);
        keyLocker.lockKey(Key.I);
        keyLocker.lockKey(Key.W);
        panelX = 40;
        panelY = 40;
        panelW = screenWidth - 80;
        panelH = screenHeight - 80;
        slotsY = panelY + 70;
        equipX = panelX + 30;
        gridX = equipX + SLOT + 40;
        detailX = gridX + COLS * PITCH - GAP + 30;
        detailW = panelX + panelW - 30 - detailX;
        detailH = panelY + panelH - 50 - slotsY;
    }

    // this is true once per physical key press
    private boolean isPressed(Key key) {
        // if the key is up, unlock it
        if (Keyboard.isKeyUp(key)) keyLocker.unlockKey(key);
        // if key is down and not yet locked, lock it
        if (Keyboard.isKeyDown(key) && !keyLocker.isKeyLocked(key)) { keyLocker.lockKey(key); return true; }
        return false;
    }

    @Override
    public void update() {
        for (Key key : INPUT_KEYS) {
            if (!isPressed(key)) continue;
            switch (key) {
                case ESC -> { playLevelScreen.closeInventory(); return; }
                case UP -> row = Math.max(0, row - 1);
                case DOWN -> row = Math.min(ROWS - 1, row + 1);
                case LEFT -> col = Math.max(0, col - 1);
                case RIGHT -> col = Math.min(COLS - 1, col + 1);
                case ENTER -> activateSelected();
                default -> {}
            }
        }
    }

    // ENTER: gear is equipped / unequipped, a consumable is used (one of the stack)
    private void activateSelected() {
        Inventory inv = playLevelScreen.getInventory();
        int idx = row * COLS + col;
        if (idx < inv.getAllItems().size()) {
            inv.toggleItemEquip(idx);
            return;
        }
        Inventory.ConsumableStack stack = selectedConsumable();
        if (stack == null) return;
        SurvivalResult result = playLevelScreen.useConsumable(stack.consumable().getItemName());
        resultMessage = result.message();
    }

    // consumable stacks fill the pack grid after the gear, in the order the inventory lists them (they share the same slots)
    private Inventory.ConsumableStack selectedConsumable() {
        Inventory inv = playLevelScreen.getInventory();
        int idx = row * COLS + col - inv.getAllItems().size();
        List<Inventory.ConsumableStack> stacks = inv.getAllConsumables();
        return idx >= 0 && idx < stacks.size() ? stacks.get(idx) : null;
    }

    private Item selectedItem() {
        List<Item> items = playLevelScreen.getInventory().getAllItems();
        int idx = row * COLS + col;
        return idx < items.size() ? items.get(idx) : null;
    }

    @Override
    public void draw(GraphicsHandler graphicsHandler) {
        Inventory inv = playLevelScreen.getInventory();
        graphicsHandler.drawFilledRectangle(0, 0, screenWidth, screenHeight, DIM);
        graphicsHandler.drawFilledRectangleWithBorder(panelX, panelY, panelW, panelH, PANEL_FILL, Color.black, 3);
        BattleUI.shadowText(graphicsHandler, INSTRUCTIONS, panelX + 30, panelY + 24, HELP_SCALE, BattleUI.WHITE);

        for (int i = 0; i < Inventory.EquipSlot.values().length; i++)
            drawEquipSlot(graphicsHandler, inv, equipX, slotsY + i * PITCH, Inventory.EquipSlot.values()[i]);
        List<Item> pack = inv.getAllItems();
        List<Inventory.ConsumableStack> stacks = inv.getAllConsumables();
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c < COLS; c++) {
                int idx = r * COLS + c;
                int x = gridX + c * PITCH, y = slotsY + r * PITCH;
                if (idx < pack.size()) drawSlot(graphicsHandler, inv, x, y, pack.get(idx));
                else if (idx - pack.size() < stacks.size()) drawConsumableSlot(graphicsHandler, x, y, stacks.get(idx - pack.size()));
                else drawSlot(graphicsHandler, inv, x, y, null);
            }

        graphicsHandler.drawRectangle(gridX + col * PITCH - 3, slotsY + row * PITCH - 3,
                SLOT + 6, SLOT + 6, Color.white, 3);   // last, so nothing covers it
        Inventory.ConsumableStack stack = selectedConsumable();
        if (stack != null) drawConsumableDetails(graphicsHandler, stack);
        else drawDetails(graphicsHandler, selectedItem());
        if (!resultMessage.isEmpty())
            BattleUI.shadowText(graphicsHandler, resultMessage, panelX + 30, panelY + panelH - 36, HELP_SCALE, BattleUI.WHITE);
    }

    private static final float DETAIL_ZOOM = 1.5f;   // size of every line of text under the item name (1 = small, 2 = big); the longest line only fits up to about 1.55

    // height of one line of body text (a capital letter plus some space)
    private static int lineH() { return Math.round(BattleUI.font().getCapHeight(1) * DETAIL_ZOOM) + 9; }

    // draws one line of pixel-font body text with its capitals' top edge at y, enlarged by DETAIL_ZOOM
    private static void bodyText(GraphicsHandler g, String s, int x, int y, int width, Color color) {
        Graphics2D g2 = g.getGraphics();
        AffineTransform saved = g2.getTransform();
        Object hint = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.translate(x, y);
        g2.scale(DETAIL_ZOOM, DETAIL_ZOOM);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);   // keep the pixels sharp
        BattleUI.text(g, s, 0, 0, 1, color);
        g2.setTransform(saved);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, hint == null ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : hint);
    }

    // draws "LABEL  value" on one line and returns the y where the next line starts
    private static int statLine(GraphicsHandler g, String label, String value, int x, int y, int width, Color color) {
        bodyText(g, label + "  " + value, x, y, width, color);
        return y + lineH();
    }

    private void drawDetails(GraphicsHandler graphicsHandler, Item item) {
        graphicsHandler.drawFilledRectangleWithBorder(detailX, slotsY, detailW, detailH, SLOT_FILL, SLOT_BORDER, 2);
        if (item == null) return;
        int x = detailX + 12;
        int y = slotsY + 12;
        int width = detailW - 24;
        int nameLineH = BattleUI.font().getCapHeight(NAME_SCALE) + 8;
        int nameChars = Math.max(1, width / (6 * NAME_SCALE));   // every letter is 6 px wide at scale 1
        String name = item.getItemName().replaceAll("(?<=[a-z])(?=[A-Z])", " ");
        for (String line : BattleUI.wrap(name, nameChars)) {
            BattleUI.text(graphicsHandler, line, x, y, NAME_SCALE, rarityColor(item));
            y += nameLineH;
        }
        y += 4;
        bodyText(graphicsHandler, item.getItemRarity().name(), x, y, width, Color.lightGray);
        y += lineH();
        for (Map.Entry<Item.ItemBuffs, Double> entry : item.getScaledBuffs().entrySet()) {
            y = statLine(graphicsHandler, entry.getKey().toString().replace('_', ' '), formatBuff(entry.getKey(), entry.getValue()),
                    x, y, width, item.isBuffCapped(entry.getKey()) ? GOLD : Color.white);
        }
        y = drawEnchants(graphicsHandler, item, x, y, width);
        drawStats(graphicsHandler, item, x, y, width);
    }

    // one line per enchantment the item carries, like "Sharpness II  +12%", in enum order. Nothing is drawn (and y does not move)
    // for an item with no enchantments. returns the y where the next line starts
    private static int drawEnchants(GraphicsHandler g, Item item, int x, int y, int width) {
        Objects.requireNonNull(item, "item cannot be null");
        List<Map.Entry<EnchantmentType, Integer>> enchants = item.getEnchants().asMap().entrySet().stream()
                .sorted(Comparator.comparingInt((Map.Entry<EnchantmentType, Integer> entry) -> entry.getKey().ordinal()))
                .toList();
        for (Map.Entry<Enchantment.EnchantmentType, Integer> entry : enchants) {
            y = statLine(g, entry.getKey().getDisplayName() + " " + Enchantment.toRoman(entry.getValue()),
                    "+" + formatPercent(EnchantmentConfig.getEffect(entry.getKey(), entry.getValue())), x, y, width, ENCHANT_COLOR);
        }
        return y;
    }

    // this method draws everything below the dividing line: lvl, xp, durability, then atk, def, spd and bhp
    // y is where the next line starts, so this follows however tall the name and buffs were
    private void drawStats(GraphicsHandler g, Item item, int x, int y, int width) {
        ItemStats stats = item.getItemStats();

        y += 2;
        g.drawFilledRectangle(x, y, width, 2, SLOT_BORDER);   // the divider between the old and the new
        y += 10;

        y = statLine(g, "Level", stats.getLvl() + " / " + ItemStats.getMaxLvl(), x, y, width, Color.white);

        y = statLine(g, "XP", stats.isMaxLvl() ? "MAX" : stats.getXp() + " / " + stats.getXpToNextLvl(), x, y, width, Color.white);
        drawBar(g, x, y - 3, width, 8, stats.getXpBarFullness(), XP_COLOR);   // the bar sits right under the text
        y += 12;

        y = statLine(g, "Durability", stats.getDurability() + " / " + stats.getItemMaxDurability(), x, y, width, Color.white);
        drawBar(g, x, y - 3, width, 8, stats.getDurabilityFraction(), drawDurabilityColor(stats.getDurabilityFraction()));
        y += 12;

        // every stat is always shown, a 0 is a real value and never "N/A"
        y = statLine(g, "Attack", String.valueOf(item.getAttack()), x, y, width, Color.white);
        y = statLine(g, "Defense", String.valueOf(item.getDefense()), x, y, width, Color.white);
        y = statLine(g, "Speed", formatPercent(item.getItemSpeed()), x, y, width,
                item.isBuffCapped(Item.ItemBuffs.SPD_BOOST) ? GOLD : Color.white);
        statLine(g, "Bonus HP", formatBuff(Item.ItemBuffs.BONUS_MAX_HP, item.getItemBonusMaxHp()), x, y, width,
                item.isBuffCapped(Item.ItemBuffs.BONUS_MAX_HP) ? GOLD : Color.white);
    }

    // the name, rarity, how many are owned and what one restores
    private void drawConsumableDetails(GraphicsHandler g, Inventory.ConsumableStack stack) {
        g.drawFilledRectangleWithBorder(detailX, slotsY, detailW, detailH, SLOT_FILL, SLOT_BORDER, 2);
        Consumable consumable = stack.consumable();
        int x = detailX + 12;
        int y = slotsY + 12;
        int width = detailW - 24;
        int nameLineH = BattleUI.font().getCapHeight(NAME_SCALE) + 8;
        int nameChars = Math.max(1, width / (6 * NAME_SCALE));
        for (String line : BattleUI.wrap(ItemNames.getPrettyName(consumable.getItemName()), nameChars)) {
            BattleUI.text(g, line, x, y, NAME_SCALE, rarityColor(consumable.getItemRarity()));
            y += nameLineH;
        }
        y += 4;
        bodyText(g, consumable.getItemRarity().name(), x, y, width, Color.lightGray);
        y += lineH();
        y = statLine(g, "Owned", String.valueOf(stack.count()), x, y, width, Color.white);
        y += 2;
        g.drawFilledRectangle(x, y, width, 2, SLOT_BORDER);
        y += 10;
        if (consumable.getHungerRestore() > 0) y = statLine(g, "Hunger", "+" + consumable.getHungerRestore(), x, y, width, Color.white);
        if (consumable.getHydrationRestore() > 0) y = statLine(g, "Hydration", "+" + consumable.getHydrationRestore(), x, y, width, Color.white);
        if (consumable.getHealthRestore() > 0) statLine(g, "Health", "+" + consumable.getHealthRestore(), x, y, width, Color.white);
    }

    // a consumable has no sprite, so it is a rarity colored box with the item's first letter and how many are in the stack
    private void drawConsumableSlot(GraphicsHandler g, int x, int y, Inventory.ConsumableStack stack) {
        g.drawFilledRectangleWithBorder(x, y, SLOT, SLOT, SLOT_FILL, SLOT_BORDER, 2);
        g.drawFilledRectangle(x + 4, y + 4, SLOT - 8, SLOT - 8, rarityColor(stack.consumable().getItemRarity()));
        if (stack.consumable().getItemLook() != null) {
            g.drawImage(stack.consumable().getItemLook().getSprite(0, 0), x + 4, y + 4, SLOT - 8, SLOT - 8);
        } else {
            int scale = 3;
            BattleUI.textCenter(g, stack.consumable().getItemName().substring(0, 1), x + SLOT / 2,
                    y + (SLOT - BattleUI.font().getCapHeight(scale)) / 2 - 4, scale, Color.white);
        }
        BattleUI.textRight(g, "x" + stack.count(), x + SLOT - 6, y + SLOT - 6 - BattleUI.font().getCapHeight(1) - 2, 1, Color.white);
    }

    // draws the bar  for the lvl and xp for each item
    private static void drawBar(GraphicsHandler g, int x, int y, int width, int height, double fraction, Color fill) {
        g.drawFilledRectangleWithBorder(x, y, width, height, BAR_BACK, SLOT_BORDER, 1);
        int filled = (int) Math.round((width - 2) * Math.clamp(fraction, 0.0, 1.0));
        if (filled > 0) g.drawFilledRectangle(x + 1, y + 1, filled, height - 2, fill);
        y += 4;
    }

    // draws the durability lvls for each item so you can quickly look at it
    private static Color drawDurabilityColor(double fraction) {
        if (fraction > 0.5) return DURABILITY_HIGH;
        if (fraction > 0.25) return DURABILITY_MID;
        return DURABILITY_LOW;
    }

    // formats the buffs to make it easier to see, flat buffs are stored as the buff val / 100, everything else is a percentage
    private static String formatBuff(Item.ItemBuffs buff, double value) {
        return Item.isFlatBuff(buff) ? "+" + Math.round(value * 100.0) : formatPercent(value);
    }

    // formats the percentages to one decimal place and removes the 0.0
    // ask about Locale usage
    private static String formatPercent(double value) {
        String text = String.format(Locale.ROOT, "%.1f", value * 100.0);
        if (text.endsWith(".0")) text = text.substring(0, text.length() - 2);
        return text + "%";
    }

    // draws an individual inventory slot
    private void drawSlot(GraphicsHandler g, Inventory inv, int x, int y, Item item) {
        g.drawFilledRectangleWithBorder(x, y, SLOT, SLOT, SLOT_FILL, SLOT_BORDER, 2);
        if (item == null) return;
        g.drawFilledRectangle(x + 4, y + 4, SLOT - 8, SLOT - 8, rarityColor(item));
        if (item.getItemLook() != null)
            g.drawImage(item.getItemLook().getSprite(0, 0), x + 4, y + 4, SLOT - 8, SLOT - 8);
        if (inv.isItemEquipped(item)) // gold corner marker
            g.drawFilledRectangleWithBorder(x + SLOT - 14, y + 2, 12, 12, new Color(230, 190, 40), Color.black, 1);
    }

    private void drawEquipSlot(GraphicsHandler graphicsHandler, Inventory inv, int x, int y, Inventory.EquipSlot slot) {
        Item item = inv.getEquippedItem(slot);
        drawSlot(graphicsHandler, inv, x, y, item);
        if (item == null) {
            int scale = 3;
            BattleUI.textCenter(graphicsHandler, slot.name().substring(0, 1), x + SLOT / 2, y + (SLOT - BattleUI.font().getCapHeight(scale)) / 2, scale, Color.gray);
        }
    }

    // rarity color assigner
    public static Color rarityColor(Item item) { return rarityColor(item.getItemRarity()); }

    public static Color rarityColor(Item.ItemRarity rarity) {
        return switch (rarity) {
            case UNCOMMON -> new Color(80, 170, 80);
            case EPIC -> new Color(150, 80, 200);
            case LEGENDARY -> new Color(230, 150, 40);
            default -> new Color(130, 130, 130);
        };
    }
}