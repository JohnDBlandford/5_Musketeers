package Pets;

import Builders.FrameBuilder;
import Engine.GraphicsHandler;
import GameObject.Frame;
import GameObject.ImageEffect;
import Level.GameListener;
import Level.Map;
import Level.MapTile;
import Level.NPC;
import Level.Script;
import Level.ScriptState;
import Level.TileType;
import ScriptActions.LockPlayerScriptAction;
import ScriptActions.NPCFacePlayerScriptAction;
import ScriptActions.ScriptAction;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;

// PETS: the Pet Keeper. He stands in every guild hall (PlayLevelScreen adds him when a map whose name has "guild" in it is
// built, so the guild hall maps need no changes). Talking to him opens his shop (PetMenu): eggs and luck.
// He is drawn in code (a hooded old keeper holding an egg) and a little pet sits at his feet, so there are no image files.
// WHERE HE STANDS: SPOTS below (tile x, y per map name); a map not listed there gets him near where the knight came in.
public class PetKeeperNPC extends NPC {
    public static final int NPC_ID = 9100;

    // put a map's exact tile here to move him, e.g. SPOTS.put("guild_hall_map", new int[]{ 4, 6 });
    private static final HashMap<String, int[]> SPOTS = new HashMap<>();

    private int tick;

    private PetKeeperNPC(float x, float y) {
        super(NPC_ID, x, y, animations(), "STAND_RIGHT");
        setInteractScript(new KeeperScript());
    }

    // a keeper for this map, or null if it isn't a guild hall. arriveX / arriveY: where the knight came in (pixels)
    public static PetKeeperNPC forMap(String mapName, Map map, float arriveX, float arriveY) {
        if (mapName == null || !mapName.contains("guild")) return null;
        int tile = 48;
        int[] spot = SPOTS.get(mapName);
        int tx, ty;
        if (spot != null) { tx = spot[0]; ty = spot[1]; }
        else { tx = Math.round(arriveX / tile) + 3; ty = Math.round(arriveY / tile) - 2; }   // a little up and to the right of the door
        float[] p = place(map, tx, ty, tile);
        return new PetKeeperNPC(p[0], p[1]);
    }

    // the nearest walkable tile to (tx, ty); returns the sprite's top-left with his feet on that tile
    private static float[] place(Map map, int tx, int ty, int tile) {
        float ox = tile / 2f - W * SCALE / 2f, oy = tile - H * SCALE;
        for (int r = 0; r <= 8; r++)
            for (int dy = -r; dy <= r; dy++)
                for (int dx = -r; dx <= r; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                    MapTile t = map.getMapTile(tx + dx, ty + dy);
                    if (t != null && t.getTileType() != TileType.NOT_PASSABLE) return new float[]{ t.getX() + ox, t.getY() + oy };
                }
        return new float[]{ tx * tile + ox, ty * tile + oy };
    }

    @Override
    public void update(Level.Player player) {
        tick++;
        super.update(player);
    }

    @Override
    public void draw(GraphicsHandler gh) {
        super.draw(gh);
        // a little soot kitten at his feet, and a pale "PETS" sign over his head so he is easy to find
        int x = Math.round(getCalibratedXLocation()), y = Math.round(getCalibratedYLocation());
        BufferedImage cat = PetArt.half(PetArt.half(PetArt.pet(PetSpecies.SOOT_KITTEN, (tick / 30) % 2)));   // 32 x 32
        Graphics2D g = gh.getGraphics();
        g.drawImage(cat, x + W * SCALE - 10, y + H * SCALE - 30, null);
        int bob = (int) Math.round(Math.sin(tick * 0.06) * 2);
        int cx = x + W * SCALE / 2;
        gh.drawFilledRectangle(cx - 22, y - 22 + bob, 44, 16, new Color(14, 12, 14, 200));
        gh.drawRectangle(cx - 22, y - 22 + bob, 44, 16, new Color(214, 178, 110), 1);
        BattleSystem.BattleUI.textCenter(gh, "PETS", cx, y - 18 + bob, 1, new Color(230, 190, 60));
    }

    // ---------------------------------------------------------------- his look (16 x 24 pixels, drawn x3)
    private static final int W = 16, H = 24, SCALE = 3;

    private static BufferedImage paint(int frame) {
        BufferedImage im = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Color robe = new Color(74, 60, 52), robeD = new Color(52, 42, 38), hood = new Color(96, 78, 64), skin = new Color(206, 170, 136);
        Color beard = new Color(220, 216, 206), eye = new Color(30, 22, 20), egg = new Color(230, 220, 190), eggSpot = new Color(200, 120, 60);
        Color belt = new Color(150, 110, 60), out = new Color(22, 16, 20);
        int b = frame;   // breathing
        // robe
        fill(im, 3, 11 + b, 10, 13 - b, robe);
        fill(im, 2, 14 + b, 12, 10 - b, robe);
        fill(im, 3, 20, 10, 4, robeD);
        fill(im, 3, 17 + b, 10, 1, belt);
        // hood and face
        fill(im, 4, 2 + b, 8, 9, hood);
        fill(im, 3, 4 + b, 10, 6, hood);
        fill(im, 5, 5 + b, 6, 5, skin);
        px(im, 6, 7 + b, eye); px(im, 9, 7 + b, eye);
        fill(im, 5, 9 + b, 6, 3, beard);
        fill(im, 6, 12 + b, 4, 2, beard);
        // the egg in his hands
        fill(im, 10, 13 + b, 4, 5, egg);
        fill(im, 11, 12 + b, 2, 1, egg);
        px(im, 11, 14 + b, eggSpot); px(im, 12, 16 + b, eggSpot);
        fill(im, 9, 16 + b, 2, 2, skin);
        // outline
        BufferedImage o = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++) {
                if ((im.getRGB(x, y) >>> 24) != 0) { o.setRGB(x, y, im.getRGB(x, y)); continue; }
                boolean edge = false;
                for (int[] d : new int[][]{ { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } }) {
                    int nx = x + d[0], ny = y + d[1];
                    if (nx >= 0 && ny >= 0 && nx < W && ny < H && (im.getRGB(nx, ny) >>> 24) != 0) edge = true;
                }
                if (edge) o.setRGB(x, y, out.getRGB());
            }
        return o;
    }

    private static void fill(BufferedImage im, int x, int y, int w, int h, Color c) {
        for (int yy = y; yy < y + h; yy++) for (int xx = x; xx < x + w; xx++) px(im, xx, yy, c);
    }

    private static void px(BufferedImage im, int x, int y, Color c) {
        if (x >= 0 && y >= 0 && x < W && y < H) im.setRGB(x, y, c.getRGB());
    }

    private static HashMap<String, Frame[]> animations() {
        BufferedImage f0 = paint(0), f1 = paint(1);
        int bx = 2, bw = W - 4, bh = H / 3, by = H - bh;   // collision: his feet
        HashMap<String, Frame[]> map = new HashMap<>();
        map.put("STAND_RIGHT", new Frame[]{
                new FrameBuilder(f0, 40).withScale(SCALE).withBounds(bx, by, bw, bh).build(),
                new FrameBuilder(f1, 40).withScale(SCALE).withBounds(bx, by, bw, bh).build() });
        map.put("STAND_LEFT", new Frame[]{
                new FrameBuilder(f0, 40).withScale(SCALE).withBounds(bx, by, bw, bh).withImageEffect(ImageEffect.FLIP_HORIZONTAL).build(),
                new FrameBuilder(f1, 40).withScale(SCALE).withBounds(bx, by, bw, bh).withImageEffect(ImageEffect.FLIP_HORIZONTAL).build() });
        return map;
    }

    // ---------------------------------------------------------------- talking to him
    // lock the knight, turn to face him, open the shop. No unlock here: PetMenu frees the knight when the shop closes.
    private static final class KeeperScript extends Script {
        @Override
        public ArrayList<ScriptAction> loadScriptActions() {
            ArrayList<ScriptAction> actions = new ArrayList<>();
            actions.add(new LockPlayerScriptAction());
            actions.add(new NPCFacePlayerScriptAction());
            actions.add(new OpenKeeper());
            return actions;
        }
    }

    private static final class OpenKeeper extends ScriptAction {
        @Override
        public ScriptState execute() {
            for (GameListener l : map.getListeners())
                if (l instanceof PetHost) ((PetHost) l).openPetKeeper();
            return ScriptState.COMPLETED;
        }
    }
}