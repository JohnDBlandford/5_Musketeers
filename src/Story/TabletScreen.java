package Story;

import BattleSystem.BattleUI;
import Engine.GraphicsHandler;
import Engine.Key;
import Engine.KeyLocker;
import Engine.Keyboard;
import Engine.ScreenManager;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

// STORY: the hieroglyph tablet. Each of Worlds 1-4 has one carved stone tablet broken into 6 pieces: five from quests and
// secrets and the large centre KEYSTONE that only the world's boss drops. The pieces fit along jagged cracks.
//
// When the last piece is found (assemble = true):
//   1. the empty tablet appears, then the pieces fly in one by one and lock into place, the keystone last with a thud
//   2. a band of light sweeps across the carving and its colours wake up
//   3. the carving is READ: the world's exposition, page by page under the tablet (ENTER = next page)
// Opened from the quest log (assemble = false) it shows the pieces you have; a finished one can be read again.
//
// World 1's tablet is "THE SENTENCE": the gods' eye over the land, a hooded warden carrying the harvest away, kneeling
// villagers in withered fields, and in the middle a dragon rising out of a cracked, dry riverbed.
// OMINOUS: the tablets are black basalt now, not sandstone: the carvings are pale relief on dark stone, every glyph is
// inlaid with dried blood, red veins run through the slab, and the KEYSTONE holds DABBAH itself: the same model as the final
// fight, rendered to pixel art (see DabbahCarving). World 1's keystone: the black dragon. World 4's: the five-headed hydra.
// PIXEL: the tablets are drawn in pixel art like the sprites and bosses: drawn small, then blown up 2x with no smoothing,
// with a small sandstone palette, dithering, grain, chips and cracks, bevelled breaks, and shaded paint (see PIXEL).
// World 2's tablet is "THE BREAKING": the great oak with the axe in it, the Kept's standing stones, the scribe writing over
// the compact, the drained marsh with its warden lying down, the Baron on a throne of stumps, and Dabbah watching from the
// crack in the middle. World 3's is "THE VERDICT": Fen and the little beast, the stopped wedding, the witch-hunters' ledger,
// the poisoned river, the nailed gate with the stones in front of it, and Dabbah, young, in the middle.
// World 4's tablet is "THE RECKONING": the three factions' banners, the Concord marching, the altar of the Chorus, Fen
// offering bread to the small beast, the Hollow's gate with the knight before it, and in the middle the five-headed judge.
public final class TabletScreen {
    private static final int PW = 480, PH = 300;   // the carving, in tablet pixels
    private static final int ASSEMBLE = 150, SWEEP = 60;

    private boolean open, assembling;
    private int world, t, page;
    private float typed;
    private final KeyLocker keys = new KeyLocker();
    private final List<float[]> dust = new ArrayList<>();
    private final Random rng = new Random();

    private static final String[] TITLES = { "", "THE SENTENCE", "THE BREAKING", "THE VERDICT", "THE RECKONING" };
    private static final String[][] READING = { {},
            { "BEFORE THE WALLS THERE WAS THE COMPACT. THE BEASTS KEPT THE WATER AND THE SOIL, AND THE PEOPLE TOOK ONLY WHAT THEY NEEDED.",
                    "THE PEOPLE BROKE IT. THE GODS OF THE COUNCIL OF MERCY DID NOT STRIKE THEM DOWN. THEY ASKED A QUESTION INSTEAD, AND SENT A CHILD WITH NO PAST TO ANSWER IT.",
                    "THE CHILD ANSWERED. ITS SENTENCE BEGAN WITH HUNGER, BECAUSE HUNGER GIVES BACK WHAT WAS TAKEN: THE GRAIN RETURNS TO THE EARTH, THE WATER RETURNS TO THE DEEP, AND THE PEOPLE LEARN WHAT THE LAND FELT.",
                    "THE ONE WHO CARRIES THE BASKETS BELIEVES HE SERVES THE JUDGE. HE SERVES ONLY THE HUNGER.",
                    "THIS IS NOT THE END OF THE SENTENCE. IT IS THE FIRST WORD OF IT." },
            { "THE COMPACT WAS NOT BROKEN IN A DAY. IT WAS BROKEN ONE TREE AT A TIME, ONE DITCH AT A TIME, ONE PAGE AT A TIME.",
                    "THE PEOPLE WROTE A NEW LAW OVER THE OLD ONE AND CALLED IT DOMINION. THE FEW WHO REMEMBERED THE OLD WORDS CALLED THEMSELVES THE KEPT.",
                    "THE WARDENS OF THE MARSH LAY DOWN IN THE MUD. THE BEASTS OF THE WOOD CAME OUT INTO THE FIELDS. NOTHING WAS PUNISHED. EVERYTHING WAS COUNTED.",
                    "THE ONE WHO CLEARED THE WOOD BELIEVED HE WAS BUILDING A KINGDOM. HE WAS BUILDING A DEBT.",
                    "THE EARTH CRACKED WHERE THE FIRES BURNED LONGEST. THROUGH THE CRACK, THE JUDGE WAS ALREADY WATCHING." },
            { "IN THE AGE OF WATCHING THE PEOPLE FEARED THE BEASTS, AND HUNTED ONE ANOTHER FOR THEM. EVERY VILLAGE KEPT A LEDGER OF NAMES.",
                    "ONE CHILD FED A BEAST THAT HAD NO MOTHER. HE GAVE IT BREAD, WHICH WAS ALL HE HAD. HIS NAME WAS FEN.",
                    "THE SICKNESS CAME DOWN THE RIVER FROM THE DRAINED MARSH, AS THE COMPACT SAID IT WOULD. THE PEOPLE BLAMED THE BEAST, AND THEN THE BOY.",
                    "THEY NAILED THE GATE AND THREW THE STONES. THE LITTLE BEAST WATCHED FROM THE HOLLOW, AND LEARNED WHAT KINDNESS IS PAID WITH HERE.",
                    "THE VERDICT WAS GIVEN. THE BEAST WENT DOWN INTO THE DARK TO GROW, AND TO COUNT. WHEN IT RISES, ITS NAME WILL BE DABBAH." },
            { "THE SENTENCE WAS NEVER HUNGER. HUNGER WAS ONLY THE QUESTION, ASKED SLOWLY: WHAT WILL YOU DO WHEN THE LAND TAKES BACK WHAT YOU TOOK?",
                    "THE CONCORD ANSWERED WITH STEEL. THE CHORUS ANSWERED WITH SURRENDER. THE KEPT ANSWERED WITH MEMORY. THE JUDGE COUNTED EVERY ANSWER.",
                    "ONCE, ONE CHILD ANSWERED WITH BREAD. HIS NAME WAS FEN. THE VILLAGE STONED HIM FOR IT, AND THE JUDGE LEARNED THAT HERE, KINDNESS IS PUNISHED.",
                    "SO IT WAITED IN THE HOLLOW FOR A KNIGHT WITH NO PAST, TO SEE WHICH ANSWER THE LAST OF THEM WOULD CARRY THROUGH THE GATE.",
                    "THE JUDGE HAS FALLEN. THE QUESTION HAS NOT. ABOVE THE CLOUDS, THE COUNCIL OF MERCY IS STILL WAITING FOR AN ANSWER." } };

    public boolean isOpen() { return open; }

    public void open(int world, boolean assemble) {
        this.world = world;
        this.assembling = assemble && StoryState.tabletComplete(world);
        t = assembling ? 0 : ASSEMBLE + SWEEP;
        page = 0;
        typed = 0;
        dust.clear();
        open = true;
        keys.lockKey(Key.ENTER);
        keys.lockKey(Key.SPACE);
        keys.lockKey(Key.ESC);
        keys.lockKey(Key.Q);
    }

    private boolean tap(Key k) {
        if (Keyboard.isKeyUp(k)) keys.unlockKey(k);
        if (Keyboard.isKeyDown(k) && !keys.isKeyLocked(k)) { keys.lockKey(k); return true; }
        return false;
    }

    // returns false once it has closed
    public boolean update() {
        if (!open) return false;
        t++;
        for (float[] d : dust) { d[0] += d[2]; d[1] += d[3]; d[3] += 0.05f; d[4]--; }
        dust.removeIf(d -> d[4] <= 0);
        boolean complete = StoryState.tabletComplete(world);
        boolean reading = complete && t >= ASSEMBLE + SWEEP;
        String[] pages = READING[world];
        if (reading && page < pages.length) typed = Math.min(pages[page].length(), typed + 1.4f);
        boolean enter = tap(Key.ENTER) | tap(Key.SPACE), esc = tap(Key.ESC) | tap(Key.Q);
        if (esc && !assembling) { open = false; return false; }
        if (enter) {
            if (!reading) {
                if (t < ASSEMBLE + SWEEP && assembling) t = ASSEMBLE + SWEEP;   // skip the animation
                else if (!complete) { open = false; return false; }
            } else if (typed < pages[page].length()) typed = pages[page].length();
            else if (page < pages.length - 1) { page++; typed = 0; }
            else { open = false; return false; }
        }
        // the moment each piece lands: a puff of dust
        if (assembling) for (int i = 0; i < 6; i++) if (t == landAt(i)) puff(i);
        return true;
    }

    private static int landAt(int i) { return i == StoryState.KEYSTONE ? 128 : 20 + order(i) * 20; }

    private static int order(int i) { return i == 4 ? 4 : i; }

    // ================================================================= drawing

    public void draw(GraphicsHandler gh) {
        if (!open) return;
        int W = ScreenManager.getScreenWidth(), H = ScreenManager.getScreenHeight();
        Graphics2D g = gh.getGraphics();
        gh.drawFilledRectangle(0, 0, W, H, new Color(3, 1, 3, 238));
        // the tablet, scaled to fit the top ~62% of the screen
        float s = Math.min((W - 80) / (float) (PW + 80), (H * 0.62f) / (PH + 70));
        int tw = Math.round((PW + 80) * s), th = Math.round((PH + 70) * s);
        int tx = (W - tw) / 2, ty = 18;
        int shake = assembling && t >= landAt(StoryState.KEYSTONE) && t < landAt(StoryState.KEYSTONE) + 10 ? (t % 2 == 0 ? 4 : -4) : 0;
        tx += shake;
        drawTablet(g, world, tx, ty, tw, th, s, true);

        // dust
        for (float[] d : dust) {
            int a = Math.max(0, Math.min(255, (int) (d[4] * 6)));
            g.setColor(((int) d[2] & 1) == 0 ? new Color(90, 84, 92, a) : new Color(200, 50, 30, a));   // OMINOUS: ash and embers
            g.fillRect(Math.round(tx + d[0] * s), Math.round(ty + d[1] * s), 3, 3);
        }

        // the light sweep after the keystone lands
        int sw = t - ASSEMBLE;
        if (sw >= 0 && sw < SWEEP && StoryState.tabletComplete(world)) {
            int px0 = tx + Math.round((40 + (PW + 60) * sw / (float) SWEEP - 40) * s);
            Composite oc = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
            g.setPaint(new GradientPaint(px0 - 60, 0, new Color(220, 40, 20, 0), px0, 0, new Color(255, 90, 40, 200), true));   // OMINOUS: a red wake
            g.fillRect(px0 - 60, ty, 120, th);
            g.setPaint(null);
            g.setComposite(oc);
        }

        // the title cartouche
        String title = TITLES[world];
        int cw = BattleUI.textW(title, 2) + 40, cy = ty + th + 8;
        g.setColor(new Color(14, 10, 14));
        g.fillRoundRect(W / 2 - cw / 2, cy, cw, 30, 26, 26);
        g.setColor(new Color(120, 20, 20));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(W / 2 - cw / 2, cy, cw, 30, 26, 26);
        g.setStroke(new BasicStroke(1));
        BattleUI.textCenter(gh, title, W / 2, cy + 8, 2, new Color(214, 52, 40));

        // the reading
        int py = cy + 40, ph = H - py - 14;
        gh.drawFilledRectangle(30, py, W - 60, ph, new Color(8, 6, 9, 245));
        gh.drawRectangle(30, py, W - 60, ph, new Color(96, 18, 18), 2);
        int n = StoryState.pieceCount(world);
        if (n < 6) {
            BattleUI.textCenter(gh, n + " OF 6 PIECES", W / 2, py + 18, 2, new Color(200, 60, 48));
            BattleUI.textCenter(gh, "THE CARVING CANNOT BE READ UNTIL IT IS WHOLE.", W / 2, py + 46, 1, new Color(140, 128, 134));
            BattleUI.textCenter(gh, "THE KEYSTONE IS CARRIED BY THIS WORLD'S BOSS.", W / 2, py + 62, 1, new Color(140, 128, 134));
            BattleUI.textCenter(gh, "ENTER / ESC: CLOSE", W / 2, py + ph - 20, 1, BattleUI.GREY);
            return;
        }
        if (t < ASSEMBLE + SWEEP) {
            if ((t / 20) % 2 == 0) BattleUI.textCenter(gh, "...", W / 2, py + 20, 2, new Color(140, 128, 134));
            BattleUI.textCenter(gh, "ENTER: SKIP", W / 2, py + ph - 20, 1, BattleUI.GREY);
            return;
        }
        String[] pages = READING[world];
        String text = pages[page].substring(0, Math.min(pages[page].length(), (int) typed));
        int chars = Math.max(20, (W - 100) / 12), ly = py + 16;
        for (String line : BattleUI.wrap(pages[page], chars)) {
            String part = line.substring(0, Math.max(0, Math.min(line.length(), text.length())));
            text = text.length() > line.length() ? text.substring(Math.min(text.length(), line.length() + 1)) : "";
            BattleUI.text(gh, part, 50, ly, 2, new Color(222, 210, 204));
            ly += 24;
        }
        BattleUI.textRight(gh, (page + 1) + "/" + pages.length, W - 46, py + ph - 20, 1, BattleUI.GREY);
        if (typed >= pages[page].length() && (t / 20) % 2 == 0)
            BattleUI.textCenter(gh, page < pages.length - 1 ? "ENTER: NEXT" : "ENTER: CLOSE", W / 2, py + ph - 20, 1, new Color(190, 50, 40));
    }

    private void puff(int i) {
        int[] c = pieceCentre(i);
        int count = i == StoryState.KEYSTONE ? 60 : 18;
        for (int k = 0; k < count; k++) {
            double a = rng.nextDouble() * Math.PI * 2, sp = 1 + rng.nextDouble() * (i == StoryState.KEYSTONE ? 4 : 2);
            dust.add(new float[]{ 40 + c[0], 35 + c[1], (float) (Math.cos(a) * sp), (float) (Math.sin(a) * sp) - 1, 30 + rng.nextInt(30) });
        }
    }

    // draws the stone slab with its border band of glyphs and the carving inside (pieces present, slots for the rest)
    private void drawTablet(Graphics2D g, int world, int x, int y, int w, int h, float s, boolean animate) {
        Object hint = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(slab(), x, y, w, h, null);
        int ix = x + Math.round(40 * s), iy = y + Math.round(35 * s), iw = Math.round(PW * s), ih = Math.round(PH * s);
        g.setColor(new Color(4, 3, 5));
        g.fillRect(ix - 3, iy - 3, iw + 6, ih + 6);
        BufferedImage[] pieces = pieces(world);
        int[][] box = boxes(world);
        for (int i = 0; i < 6; i++) {
            int bx = ix + Math.round(box[i][0] * s), by = iy + Math.round(box[i][1] * s);
            int bw = Math.round(box[i][2] * s), bh = Math.round(box[i][3] * s);
            g.drawImage(slot(world)[i], bx, by, bw, bh, null);   // the empty recess
            if (!StoryState.hasPiece(world, i)) continue;
            float k = 1;
            if (animate && assembling) {
                int start = landAt(i) - 24;
                k = Math.max(0, Math.min(1, (t - start) / 24f));
                if (k <= 0) continue;
            }
            float e = 1 - (1 - k) * (1 - k) * (1 - k);
            int[] from = flyFrom(i);
            int ox = Math.round(from[0] * (1 - e) * s), oy = Math.round(from[1] * (1 - e) * s);
            g.drawImage(pieces[i], bx + ox, by + oy, bw, bh, null);
        }
        // the colours waking up during the sweep: pigment shows only once the tablet has been swept
        if (StoryState.tabletComplete(world) && (!assembling || t >= ASSEMBLE + SWEEP / 2)) {
            float a = !assembling ? 1f : Math.min(1f, (t - ASSEMBLE - SWEEP / 2) / (float) (SWEEP / 2));
            Composite oc = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            g.drawImage(pigment(world), ix, iy, iw, ih, null);
            g.setComposite(oc);
        }
        if (hint != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, hint);
    }

    // a small view of a tablet for the quest log
    static void drawThumbnail(GraphicsHandler gh, int world, int x, int y, int w, int h) {
        Graphics2D g = gh.getGraphics();
        Object hint = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(slab(), x, y, w, h, null);
        float sx = w / (float) (PW + 80), sy = h / (float) (PH + 70);
        int ix = x + Math.round(40 * sx), iy = y + Math.round(35 * sy);
        int[][] box = boxes(world);
        for (int i = 0; i < 6; i++) {
            int bx = ix + Math.round(box[i][0] * sx), by = iy + Math.round(box[i][1] * sy);
            int bw = Math.round(box[i][2] * sx), bh = Math.round(box[i][3] * sy);
            g.drawImage(StoryState.hasPiece(world, i) ? pieces(world)[i] : slot(world)[i], bx, by, bw, bh, null);
        }
        if (world > 1 && StoryState.pieceCount(world) == 0) BattleUI.textCenter(gh, "?", x + w / 2, y + h / 2 - 8, 3, new Color(130, 24, 24));
        if (hint != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, hint);
    }

    // where each piece flies in from (tablet pixels, relative to where it lands)
    private static int[] flyFrom(int i) {
        switch (i) {
            case 0: return new int[]{ -320, -220 };
            case 1: return new int[]{ -340, 260 };
            case 2: return new int[]{ 340, -240 };
            case 3: return new int[]{ 330, 260 };
            case 4: return new int[]{ 0, 340 };
            default: return new int[]{ 0, -420 };
        }
    }

    private static int[] pieceCentre(int i) {
        int[] b = boxes(1)[i];
        return new int[]{ b[0] + b[2] / 2, b[1] + b[3] / 2 };
    }

    // ================================================================= the art (built once)

    private static BufferedImage slabImg;
    private static final BufferedImage[][] PIECES = new BufferedImage[5][], SLOTS = new BufferedImage[5][];
    private static final BufferedImage[] PIGMENT = new BufferedImage[5];
    private static final int[][][] BOXES = new int[5][][];
    private static int[] owner;   // which piece each carving pixel belongs to

    // the jagged crack lines between the pieces (tablet pixels)
    private static int jag(int v, int seed) {
        long h = (v / 6) * 2654435761L + seed * 97L;
        return (int) ((h >>> 7) % 13) - 6;
    }

    // piece of a carving pixel: 0 left-top, 1 left-bottom, 2 right-top, 3 right-bottom, 4 centre-bottom, 5 keystone (centre)
    private static int pieceAt(int x, int y) {
        int left = 144 + jag(y, 1), right = 336 + jag(y, 2);
        if (x < left) return y < 150 + jag(x, 3) ? 0 : 1;
        if (x >= right) return y < 150 + jag(x, 4) ? 2 : 3;
        return y < 214 + jag(x, 5) ? 5 : 4;
    }

    // PIXEL: the cracks follow the pixel grid (each PX x PX block belongs to one piece)
    private static void buildOwner() {
        if (owner != null) return;
        owner = new int[PW * PH];
        for (int y = 0; y < PH; y++) for (int x = 0; x < PW; x++)
            owner[y * PW + x] = pieceAt((x / PX) * PX + PX / 2, (y / PX) * PX + PX / 2);
    }

    private static int[][] boxes(int world) {
        if (BOXES[world] == null) {
            buildOwner();
            int[][] b = new int[6][];
            int[] x0 = { PW, PW, PW, PW, PW, PW }, y0 = { PH, PH, PH, PH, PH, PH }, x1 = new int[6], y1 = new int[6];
            for (int y = 0; y < PH; y++) for (int x = 0; x < PW; x++) {
                int p = owner[y * PW + x];
                x0[p] = Math.min(x0[p], x); y0[p] = Math.min(y0[p], y); x1[p] = Math.max(x1[p], x); y1[p] = Math.max(y1[p], y);
            }
            for (int i = 0; i < 6; i++) b[i] = new int[]{ x0[i], y0[i], x1[i] - x0[i] + 1, y1[i] - y0[i] + 1 };
            BOXES[world] = b;
        }
        return BOXES[world];
    }

    private static BufferedImage[] pieces(int world) {
        if (PIECES[world] == null) cut(world);
        return PIECES[world];
    }

    private static BufferedImage[] slot(int world) {
        if (SLOTS[world] == null) cut(world);
        return SLOTS[world];
    }

    private static BufferedImage pigment(int world) {
        if (PIGMENT[world] == null) cut(world);
        return PIGMENT[world];
    }

    // cuts the carving into its 6 pieces (with a dark crack along each edge) and makes the matching empty slots
    private static void cut(int world) {
        buildOwner();
        int[][] box = boxes(world);
        BufferedImage[] carving = carve(world);
        BufferedImage pic = carving[0];
        BufferedImage[] ps = new BufferedImage[6], ss = new BufferedImage[6];
        for (int i = 0; i < 6; i++) {
            int[] b = box[i];
            BufferedImage p = new BufferedImage(b[2], b[3], BufferedImage.TYPE_INT_ARGB);
            BufferedImage sl = new BufferedImage(b[2], b[3], BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < b[3]; y++) for (int x = 0; x < b[2]; x++) {
                int gx = b[0] + x, gy = b[1] + y;
                if (owner[gy * PW + gx] != i) continue;
                // PIXEL: a bevelled break, one block wide: dark where the crack falls away (right / below),
                // a light chipped lip where it faces the light (left / above)
                boolean dark = other(gx + PX, gy, i) || other(gx, gy + PX, i);
                boolean lip = !dark && (other(gx - PX, gy, i) || other(gx, gy - PX, i));
                int bx = gx / PX, by = gy / PX;
                p.setRGB(x, y, dark ? 0xFF050406 : lip ? S5.getRGB() : pic.getRGB(gx, gy));
                // the empty slot: a dark recess, dithered, its upper-left lip in shadow
                boolean checker = ((bx + by) & 1) == 0;
                int shade = lip || other(gx - PX, gy, i) || other(gx, gy - PX, i) ? 0xFF020203 : checker ? 0xFF09080B : 0xFF110E14;
                sl.setRGB(x, y, shade);
            }
            ps[i] = p;
            ss[i] = sl;
        }
        PIECES[world] = ps;
        SLOTS[world] = ss;
        PIGMENT[world] = carving[1];
    }

    // true if (x, y) is on the carving and belongs to a piece other than i
    private static boolean other(int x, int y, int i) {
        return x >= 0 && y >= 0 && x < PW && y < PH && owner[y * PW + x] != i;
    }

    // ================================================================= PIXEL: the pixel-art pass
    // The slab and the carvings are drawn in a small image (1 pixel = PX x PX tablet pixels, coordinates unchanged:
    // the drawing is scaled down) with no smoothing, a few fixed colours, ordered dithering for the shading and a 1-pixel
    // relief, then blown up with no smoothing. So the tablets have hard, chunky pixels like the sprites and bosses.
    private static final int PX = 2;
    // OMINOUS: black basalt, darkest to lightest, and the dried blood the inscriptions are inlaid with
    private static final Color S0 = new Color(8, 7, 10), S1 = new Color(23, 20, 27), S2 = new Color(38, 33, 41),
            S3 = new Color(55, 48, 58), S4 = new Color(77, 68, 79), S5 = new Color(106, 94, 104), S6 = new Color(142, 128, 136);
    private static final Color BLOOD = new Color(90, 14, 18), BLOOD_LIT = new Color(150, 28, 24), EMBER = new Color(214, 58, 30);
    private static final int[][] BAYER = { { 0, 8, 2, 10 }, { 12, 4, 14, 6 }, { 3, 11, 1, 9 }, { 15, 7, 13, 5 } };

    // a small canvas for pixel drawing: draw with full-size coordinates, it lands on whole pixels
    private static Graphics2D pixelPen(BufferedImage small) {
        Graphics2D g = small.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.scale(1.0 / PX, 1.0 / PX);
        return g;
    }

    // blows a small image up by PX with no smoothing, to w x h
    private static BufferedImage blowUp(BufferedImage small, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++)
            out.setRGB(x, y, small.getRGB(Math.min(small.getWidth() - 1, x / PX), Math.min(small.getHeight() - 1, y / PX)));
        return out;
    }

    // a vertical dithered fade from a to b over [y0, y1) (small-image pixels), only where mask is opaque (mask may be null)
    private static void ditherFill(BufferedImage img, Color[] ramp, BufferedImage mask) {
        int h = img.getHeight();
        for (int y = 0; y < h; y++) {
            float t = y / (float) Math.max(1, h - 1) * (ramp.length - 1);
            int k = Math.min(ramp.length - 2, (int) t);
            float frac = t - k;
            for (int x = 0; x < img.getWidth(); x++) {
                if (mask != null && (mask.getRGB(x, y) >>> 24) == 0) continue;
                Color c = frac * 16 > BAYER[y & 3][x & 3] + 0.5f ? ramp[k + 1] : ramp[k];
                img.setRGB(x, y, c.getRGB());
            }
        }
    }

    // grain: single specks of the next tone up or down
    private static void grain(BufferedImage img, long seed, int count) {
        Random r = new Random(seed);
        for (int i = 0; i < count; i++) {
            int x = r.nextInt(img.getWidth()), y = r.nextInt(img.getHeight());
            int c = img.getRGB(x, y);
            if ((c >>> 24) == 0) continue;
            img.setRGB(x, y, (r.nextBoolean() ? S1 : S4).getRGB());
        }
    }

    // wear: chips (a dark fleck with a lit lip above) and hairline cracks, in small-image pixels
    private static void weather(BufferedImage img, int world) {
        Random r = new Random(40 + world);
        int w = img.getWidth(), h = img.getHeight();
        for (int i = 0; i < 60; i++) {
            int x = 1 + r.nextInt(w - 2), y = 1 + r.nextInt(h - 2);
            img.setRGB(x, y, S1.getRGB());
            if (r.nextBoolean()) img.setRGB(x + 1, y, S2.getRGB());
            img.setRGB(x, y - 1, S6.getRGB());
        }
        for (int i = 0; i < 6; i++) {
            int x = r.nextInt(w), y = r.nextInt(h), dx = r.nextBoolean() ? 1 : -1;
            for (int k = 0; k < 14 + r.nextInt(14); k++) {
                if (x < 0 || y < 0 || x >= w || y >= h) break;
                img.setRGB(x, y, S1.getRGB());
                if (y + 1 < h && x + 1 < w) img.setRGB(x + 1, y + 1, S5.getRGB());   // the crack's lit lower lip
                if (r.nextInt(3) > 0) y++;
                if (r.nextInt(3) > 0) x += dx;
            }
        }
        // OMINOUS: veins of red seeping through the stone, brightest at their heart
        for (int i = 0; i < 4; i++) vein(img, r, r.nextInt(w), r.nextInt(h), 20 + r.nextInt(20));
    }

    // a jagged red vein: a dried-blood line with a burning pixel here and there
    private static void vein(BufferedImage img, Random r, int x, int y, int len) {
        int w = img.getWidth(), h = img.getHeight(), dx = r.nextBoolean() ? 1 : -1;
        for (int k = 0; k < len; k++) {
            if (x < 0 || y < 0 || x >= w || y >= h) break;
            if ((img.getRGB(x, y) >>> 24) != 0) img.setRGB(x, y, (k > len / 3 && k < len * 2 / 3 && k % 3 == 0 ? EMBER : k % 2 == 0 ? BLOOD_LIT : BLOOD).getRGB());
            if (r.nextInt(3) > 0) y++;
            if (r.nextInt(3) > 0) x += dx;
            if (r.nextInt(9) == 0) dx = -dx;
        }
    }

    // a dark outline round every opaque pixel that touches an empty one
    private static void outline(BufferedImage img, Color c) {
        int w = img.getWidth(), h = img.getHeight();
        boolean[] edge = new boolean[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            if ((img.getRGB(x, y) >>> 24) == 0) continue;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = x + d[0], ny = y + d[1];
                if (nx < 0 || ny < 0 || nx >= w || ny >= h || (img.getRGB(nx, ny) >>> 24) == 0) edge[y * w + x] = true;
            }
        }
        for (int i = 0; i < w * h; i++) if (edge[i]) img.setRGB(i % w, i / w, c.getRGB());
    }

    // the paint, shaded from the stone under it: shadow where the relief is cut, base on the faces, a highlight on the lit
    // edges, and a dark rim round each painted shape so it reads like a sprite
    private static boolean[] keep = new boolean[0];   // pixels of pig that DabbahCarving painted (left as they are)

    private static BufferedImage shadePaint(BufferedImage pig, BufferedImage stone) {
        int w = pig.getWidth(), h = pig.getHeight();
        if (keep.length != w * h) keep = new boolean[w * h];
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = pig.getRGB(x, y);
            if ((c >>> 24) == 0) continue;
            int s = stone.getRGB(x, y), L = ((s >> 16 & 255) * 3 + (s >> 8 & 255) * 6 + (s & 255)) / 10;
            int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
            if (keep[y * w + x]) { out.setRGB(x, y, c); continue; }   // Dabbah's own paint is already shaded
            if (L < 30) { r = r * 50 / 100; g = g * 50 / 100; b = b * 50 / 100; }                      // shadow
            else if (L > 120) { r = Math.min(255, r + 40); g = Math.min(255, g + 34); b = Math.min(255, b + 30); }   // highlight
            else if (L < 80 && ((x + y) & 1) == 0) { r = r * 78 / 100; g = g * 78 / 100; b = b * 78 / 100; }     // dithered half-shade
            out.setRGB(x, y, 0xFF000000 | r << 16 | g << 8 | b);
        }
        // the rim
        BufferedImage rimmed = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = out.getRGB(x, y);
            if ((c >>> 24) == 0) continue;
            boolean edge = false;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = x + d[0], ny = y + d[1];
                if (nx < 0 || ny < 0 || nx >= w || ny >= h || (out.getRGB(nx, ny) >>> 24) == 0) edge = true;
            }
            int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
            if (keep[y * w + x]) edge = false;
            rimmed.setRGB(x, y, edge ? 0xFF000000 | (r * 45 / 100) << 16 | (g * 45 / 100) << 8 | (b * 45 / 100) : c);
        }
        return rimmed;
    }

    // the stone slab: weathered sandstone with chipped edges and a border band of small carved glyphs
    private static BufferedImage slab() {
        if (slabImg != null) return slabImg;
        int w = PW + 80, h = PH + 70;
        BufferedImage img = new BufferedImage((w + PX - 1) / PX, (h + PX - 1) / PX, BufferedImage.TYPE_INT_ARGB);   // PIXEL
        Graphics2D g = pixelPen(img);
        Random r = new Random(5);
        Path2D.Float outline = new Path2D.Float();
        outline.moveTo(6, 10);
        for (int x = 6; x < w - 6; x += 14) outline.lineTo(x, 4 + r.nextInt(8));
        for (int y = 10; y < h - 6; y += 14) outline.lineTo(w - 4 - r.nextInt(7), y);
        for (int x = w - 10; x > 6; x -= 14) outline.lineTo(x, h - 3 - r.nextInt(8));
        for (int y = h - 10; y > 10; y -= 14) outline.lineTo(3 + r.nextInt(7), y);
        outline.closePath();
        // PIXEL: the stone, dithered from light at the top to darker at the bottom, with a drop shadow and a dark rim
        BufferedImage shape = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = pixelPen(shape);
        sg.setColor(Color.WHITE);
        sg.fill(outline);
        sg.dispose();
        g.setColor(new Color(0, 0, 0, 200));
        g.translate(3 * PX, 4 * PX);
        g.fill(outline);
        g.translate(-3 * PX, -4 * PX);
        BufferedImage face = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        ditherFill(face, new Color[]{ S4, S3, S2, S2 }, shape);
        grain(face, 5, 900);
        outline(face, S0);
        Random vr = new Random(77);   // OMINOUS: the slab bleeds
        for (int i = 0; i < 7; i++) vein(face, vr, vr.nextInt(face.getWidth()), vr.nextInt(face.getHeight()), 18 + vr.nextInt(26));
        g.drawImage(face, 0, 0, w, h, null);
        // a lit band just inside the top and left of the rim
        for (int y = 1; y < face.getHeight() - 1; y++) for (int x = 1; x < face.getWidth() - 1; x++)
            if (face.getRGB(x, y) != S0.getRGB() && (face.getRGB(x - 1, y) == S0.getRGB() || face.getRGB(x, y - 1) == S0.getRGB()))
                face.setRGB(x, y, S5.getRGB());
        g.drawImage(face, 0, 0, w, h, null);
        // the glyph band: two rows of small carved signs above and below the picture
        int[] rows = { 12, h - 30 };
        for (int ry : rows)
            for (int i = 0, gx = 40; gx < w - 50; gx += 26, i++) glyph(g, i % 9, gx, ry, r);
        // side columns
        for (int gy = 50; gy < h - 50; gy += 26) { glyph(g, (gy / 26) % 9, 8, gy, r); glyph(g, (gy / 26 + 4) % 9, w - 30, gy, r); }
        g.dispose();
        slabImg = blowUp(img, w, h);   // PIXEL
        return slabImg;
    }

    // one small carved sign (20x16): sun, eye, water, reed, bird, hand, a tally of marks, a skull, the dragon's slit eye
    // OMINOUS: cut into the basalt and inlaid with dried blood
    private static void glyph(Graphics2D g, int kind, int x, int y, Random r) {
        Color deep = BLOOD, lite = S5;   // PIXEL
        g.setStroke(new BasicStroke(PX));
        for (int pass = 0; pass < 2; pass++) {
            g.setColor(pass == 0 ? lite : deep);
            int o = pass == 0 ? PX : 0;
            switch (kind) {
                case 0: g.drawOval(x + 4 + o, y + 2 + o, 12, 12); g.fillOval(x + 9 + o, y + 7 + o, 3, 3); break;     // sun
                case 1: g.drawArc(x + 2 + o, y + 4 + o, 16, 10, 0, 180); g.drawArc(x + 2 + o, y + 2 + o, 16, 10, 180, 180);
                    g.fillOval(x + 8 + o, y + 6 + o, 4, 4); break;                                                       // eye
                case 2: for (int k = 0; k < 2; k++) g.drawPolyline(new int[]{ x + 2 + o, x + 6 + o, x + 10 + o, x + 14 + o, x + 18 + o },
                        new int[]{ y + 5 + k * 6 + o, y + 2 + k * 6 + o, y + 5 + k * 6 + o, y + 2 + k * 6 + o, y + 5 + k * 6 + o }, 5); break;   // water
                case 3: g.drawLine(x + 10 + o, y + 1 + o, x + 10 + o, y + 15 + o); g.drawLine(x + 10 + o, y + 4 + o, x + 15 + o, y + 1 + o); break; // reed
                case 4: g.drawArc(x + 3 + o, y + 4 + o, 10, 8, 0, 180); g.drawLine(x + 13 + o, y + 8 + o, x + 18 + o, y + 6 + o);
                    g.drawLine(x + 6 + o, y + 12 + o, x + 6 + o, y + 15 + o); break;                                    // bird
                case 5: g.drawLine(x + 3 + o, y + 8 + o, x + 13 + o, y + 8 + o); for (int k = 0; k < 3; k++)
                    g.drawLine(x + 13 + o, y + 8 + o, x + 18 + o, y + 4 + k * 4 + o); break;                           // hand
                case 7: g.drawOval(x + 4 + o, y + 1 + o, 12, 10); g.fillRect(x + 7 + o, y + 5 + o, 2, 2); g.fillRect(x + 11 + o, y + 5 + o, 2, 2);
                    g.drawLine(x + 7 + o, y + 13 + o, x + 13 + o, y + 13 + o); g.drawLine(x + 8 + o, y + 11 + o, x + 8 + o, y + 15 + o);
                    g.drawLine(x + 12 + o, y + 11 + o, x + 12 + o, y + 15 + o); break;                                  // skull
                case 8: g.drawArc(x + 1 + o, y + 4 + o, 18, 10, 0, 180); g.drawArc(x + 1 + o, y + 2 + o, 18, 10, 180, 180);
                    g.drawLine(x + 10 + o, y + 3 + o, x + 10 + o, y + 13 + o); break;                                   // the dragon's slit eye
                default: for (int k = 0; k < 4; k++) g.drawLine(x + 4 + k * 4 + o, y + 2 + o, x + 4 + k * 4 + o, y + 14 + o);
                    g.drawLine(x + 2 + o, y + 12 + o, x + 18 + o, y + 4 + o); break;                                     // tally
            }
        }
        g.setStroke(new BasicStroke(1));
    }

    // ---------------------------------------------------------------- the carving of each world
    // returns { the carving (sandstone relief), its pigment layer (red ochre / faience blue / gold, shown once read) }
    private static BufferedImage[] carve(int world) {
        // PIXEL: drawn small (PW / PX x PH / PX), then blown up
        BufferedImage pic = new BufferedImage(PW / PX, PH / PX, BufferedImage.TYPE_INT_ARGB);
        BufferedImage pig = new BufferedImage(PW / PX, PH / PX, BufferedImage.TYPE_INT_ARGB);
        ditherFill(pic, new Color[]{ S3, S3, S2, S2, S1 }, null);   // the sunk field, falling into darkness toward the ground
        grain(pic, 11 + world, 700);
        Graphics2D g = pixelPen(pic), p = pixelPen(pig);
        if (world == 1) carveSentence(g, p);
        else if (world == 2) carveBreaking(g, p);
        else if (world == 3) carveVerdict(g, p);
        else if (world == 4) carveReckoning(g, p);
        g.dispose();
        p.dispose();
        keep = new boolean[pig.getWidth() * pig.getHeight()];
        // DABBAH in the keystone (World 1: the dragon rising from the riverbed; World 4: the hydra over the Hollow's gate)
        if (world == 1) new DabbahCarving(false, 136, 102).stamp(pic, pig, false, 120 - 68, 113 - 102, 0, 0);
        if (world == 4) new DabbahCarving(true, 132, 92).stamp(pic, pig, true, 125 - 66, 107 - 92, 125, 122);
        // World 2: the dragon watching through the crack in the earth; World 3: the same dragon, smaller, newly hatched
        if (world == 2) new DabbahCarving(false, 124, 92).stamp(pic, pig, false, 120 - 62, 104 - 92, 0, 0);
        if (world == 3) new DabbahCarving(false, 104, 78).stamp(pic, pig, false, 120 - 52, 100 - 78, 0, 0);
        weather(pic, world);   // PIXEL
        vignette(pic);
        return new BufferedImage[]{ blowUp(pic, PW, PH), blowUp(shadePaint(pig, pic), PW, PH) };
    }

    private static final Color FILL = S5, DEEP = S1, LITE = S6;   // PIXEL: the raised face, its cut shadow, its lit edge

    // OMINOUS: the corners of the field sink into black
    private static void vignette(BufferedImage img) {
        int w = img.getWidth(), h = img.getHeight();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            float dx = (x - w / 2f) / (w / 2f), dy = (y - h / 2f) / (h / 2f), d = dx * dx * 0.8f + dy * dy;
            int c = img.getRGB(x, y);
            if (d > 0.85f && BAYER[y & 3][x & 3] < (d - 0.85f) * 40) img.setRGB(x, y, (c == S2.getRGB() || c == S3.getRGB() ? S1 : S0).getRGB());
        }
    }

    // draws a shape as carved relief: a dark cut below/right, a light edge above/left, the raised face in between
    // PIXEL: a 2-pixel cut shadow (darkest right against the face), a 1-pixel lit edge, and the face
    private static void relief(Graphics2D g, Shape s) {
        g.translate(2 * PX, 2 * PX);
        g.setColor(S0);
        g.fill(s);
        g.translate(-PX, -PX);
        g.setColor(DEEP);
        g.fill(s);
        g.translate(-2 * PX, -2 * PX);
        g.setColor(LITE);
        g.fill(s);
        g.translate(PX, PX);
        g.setColor(FILL);
        g.fill(s);
    }

    // a carved line (an incised groove)
    // PIXEL: whole pixels wide: the cut (dark) with its lit lower lip one pixel down-right
    private static void groove(Graphics2D g, int x0, int y0, int x1, int y1, float w) {
        float pw = w >= 2.5f ? 2 * PX : PX;
        g.setStroke(new BasicStroke(pw, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER));
        g.setColor(LITE);
        g.drawLine(x0 + PX + PX / 2, y0 + PX + PX / 2, x1 + PX + PX / 2, y1 + PX + PX / 2);
        g.setColor(w >= 2.5f ? BLOOD : w >= 2 ? S0 : DEEP);   // OMINOUS: the deep cuts hold dried blood
        g.drawLine(x0 + PX / 2, y0 + PX / 2, x1 + PX / 2, y1 + PX / 2);   // centred on a pixel, so straight lines never vanish
        g.setStroke(new BasicStroke(PX));
    }

    private static Shape poly(int... xy) {
        Path2D.Float s = new Path2D.Float();
        s.moveTo(xy[0], xy[1]);
        for (int i = 2; i + 1 < xy.length; i += 2) s.lineTo(xy[i], xy[i + 1]);
        s.closePath();
        return s;
    }

    private static void paint(Graphics2D p, Shape s, Color c) {
        // PIXEL: black paint as dark slate, so it can be shaded. OMINOUS: every colour a little dimmed, like old pigment
        p.setColor(c.getRed() + c.getGreen() + c.getBlue() < 160 ? new Color(66, 54, 52) : new Color(c.getRed() * 85 / 100, c.getGreen() * 80 / 100, c.getBlue() * 80 / 100));
        p.fill(s);
    }

    // WORLD 1: THE SENTENCE
    private static void carveSentence(Graphics2D g, Graphics2D p) {
        Color OCHRE = new Color(176, 58, 36), BLUE = new Color(52, 98, 142), GOLDP = new Color(214, 170, 64), BLACK = new Color(40, 28, 22);
        // the ground line and the register line under the sky
        groove(g, 8, 268, PW - 8, 268, 3);
        groove(g, 8, 44, PW - 8, 44, 2);
        // the top register: a row of small signs (repeating the border)
        Random r = new Random(3);
        for (int x = 14; x < PW - 20; x += 24) glyph(g, (x / 24) % 7, x, 20, r);

        // PIECE 0 (left top): the gods' eye inside the sun, its rays ending in open hands, reaching down over the land
        Shape sun = new java.awt.geom.Ellipse2D.Float(40, 58, 56, 56);
        relief(g, sun);
        paint(p, sun, GOLDP);
        Shape eyeW = new java.awt.geom.Ellipse2D.Float(50, 76, 36, 18);
        g.setColor(LITE); g.fill(eyeW);
        groove(g, 50, 85, 86, 85, 1);
        g.setColor(DEEP); g.fillOval(62, 78, 12, 12);
        paint(p, new java.awt.geom.Ellipse2D.Float(64, 80, 8, 8), BLUE);
        for (int k = 0; k < 6; k++) {
            int x0 = 52 + k * 7, x1 = 18 + k * 22;
            groove(g, x0, 114, x1, 140, 2);
            relief(g, new java.awt.geom.Ellipse2D.Float(x1 - 4, 138, 9, 7));   // a small open hand at the end of each ray
        }

        // PIECE 1 (left bottom): withered wheat and three villagers kneeling, arms raised
        for (int k = 0; k < 7; k++) {
            int x = 14 + k * 18;
            groove(g, x, 266, x + 4, 200 + (k % 3) * 8, 2);
            groove(g, x + 4, 200 + (k % 3) * 8, x + 10, 212 + (k % 3) * 8, 2);   // the head droops
        }
        for (int k = 0; k < 3; k++) {
            int x = 18 + k * 38, y = 236;
            Shape body = poly(x, y + 30, x + 6, y + 6, x + 18, y + 4, x + 22, y + 30);
            relief(g, body);
            relief(g, new java.awt.geom.Ellipse2D.Float(x + 8, y - 8, 12, 12));
            groove(g, x + 16, y + 6, x + 30, y - 14, 2);   // raised arm
            paint(p, body, k == 1 ? OCHRE : BLUE);
        }

        // KEYSTONE (centre): DABBAH, the black dragon rising out of the river (DabbahCarving, stamped in carve())

        // the water spilling down off its body (the river taken down into the earth)
        for (int k = 0; k < 4; k++) groove(g, 226 - k * 6, 196 + k * 4, 214 - k * 8, 214, 1.5f);
        for (int k = 0; k < 4; k++) groove(g, 274 + k * 6, 196 + k * 4, 286 + k * 8, 214, 1.5f);

        // PIECE 4 (centre bottom): the riverbed, its wave signs broken by cracks
        for (int row = 0; row < 3; row++) {
            int y = 226 + row * 14;
            for (int x = 156; x < 324; x += 16) {
                if ((x / 16 + row) % 4 == 1) continue;   // broken: missing waves
                groove(g, x, y + 4, x + 4, y, 2);
                groove(g, x + 4, y, x + 8, y + 4, 2);
                paint(p, new Rectangle(x, y, 9, 5), BLUE);
            }
        }
        groove(g, 190, 222, 206, 266, 1.5f);
        groove(g, 206, 266, 198, 240, 1);
        groove(g, 290, 220, 276, 264, 1.5f);

        // PIECE 2 (right top): the hooded warden, walking away with the harvest in a basket on his back
        Shape cloak = poly(380, 146, 390, 84, 404, 68, 420, 70, 428, 92, 436, 146);
        relief(g, cloak);
        paint(p, cloak, new Color(90, 60, 40));
        Shape hood = poly(398, 84, 404, 62, 420, 60, 426, 80);
        relief(g, hood);
        Shape basket = poly(422, 72, 458, 70, 454, 102, 426, 104);
        relief(g, basket);
        paint(p, basket, GOLDP);
        for (int k = 0; k < 3; k++) groove(g, 424, 80 + k * 8, 456, 80 + k * 8, 1);
        for (int k = 0; k < 5; k++) relief(g, new java.awt.geom.Ellipse2D.Float(426 + k * 6, 62 - (k % 2) * 3, 7, 7));   // grain heaped up
        groove(g, 384, 146, 376, 146, 2);
        groove(g, 470, 140, 444, 140, 1);   // footprints walking away

        // PIECE 3 (right bottom): the emptied land: a tally of marks (the count), and an empty basket, upturned
        for (int k = 0; k < 12; k++) {
            int x = 352 + (k % 6) * 18, y = 170 + (k / 6) * 40;
            for (int m = 0; m < 4; m++) groove(g, x + m * 3, y, x + m * 3, y + 22, 1.5f);
            groove(g, x - 2, y + 18, x + 12, y + 4, 1.5f);
        }
        Shape empty = poly(380, 266, 384, 246, 420, 246, 424, 266);
        relief(g, empty);
        paint(p, empty, OCHRE);
    }

    // WORLD 2: THE BREAKING
    private static void carveBreaking(Graphics2D g, Graphics2D p) {
        Color OCHRE = new Color(176, 58, 36), BLUE = new Color(52, 98, 142), GOLDP = new Color(214, 170, 64);
        Color GREEN = new Color(70, 130, 70), BARK = new Color(110, 78, 50), BONE = new Color(222, 206, 170);
        groove(g, 8, 268, PW - 8, 268, 3);
        groove(g, 8, 44, PW - 8, 44, 2);
        Random r = new Random(5);
        for (int x = 14; x < PW - 20; x += 24) glyph(g, (x / 24 + 1) % 7, x, 20, r);

        // PIECE 0 (left top): the great oak, an axe bitten into its trunk, and the stone it grew around
        Shape crown = new java.awt.geom.Ellipse2D.Float(24, 52, 96, 54);
        relief(g, crown);
        paint(p, crown, GREEN);
        for (int k = 0; k < 4; k++) relief(g, new java.awt.geom.Ellipse2D.Float(30 + k * 22, 46 + (k % 2) * 6, 24, 20));
        Shape trunk = poly(62, 146, 64, 100, 80, 100, 84, 146);
        relief(g, trunk);
        paint(p, trunk, BARK);
        groove(g, 84, 118, 110, 108, 2);   // the axe handle
        Shape head = poly(76, 112, 86, 106, 88, 124, 78, 124);
        relief(g, head);
        paint(p, head, BONE);
        g.setColor(DEEP); g.fillRect(68, 128, 10, 10);   // the stone in the heartwood
        paint(p, new Rectangle(70, 130, 6, 6), GOLDP);

        // PIECE 1 (left bottom): the Kept's circle: three standing stones and a druid with a staff, arms open
        for (int k = 0; k < 3; k++) {
            Shape st = poly(16 + k * 40, 266, 18 + k * 40, 196 + (k % 2) * 10, 34 + k * 40, 192 + (k % 2) * 10, 36 + k * 40, 266);
            relief(g, st);
            groove(g, 26 + k * 40, 212 + (k % 2) * 10, 26 + k * 40, 236 + (k % 2) * 10, 1.5f);   // the carved eye-line
        }
        Shape druid = poly(66, 266, 70, 228, 84, 226, 88, 266);
        relief(g, druid);
        paint(p, druid, GREEN);
        relief(g, new java.awt.geom.Ellipse2D.Float(69, 212, 13, 13));
        groove(g, 92, 266, 94, 206, 2);   // the staff
        groove(g, 70, 232, 58, 220, 1.5f);

        // PIECE 2 (right top): the scribe at his desk, writing the new law over the old page
        Shape desk = poly(362, 146, 366, 112, 452, 112, 456, 146);
        relief(g, desk);
        Shape book = poly(376, 110, 414, 104, 452, 110, 452, 92, 414, 86, 376, 92);
        relief(g, book);
        paint(p, book, BONE);
        for (int k = 0; k < 3; k++) groove(g, 382, 96 + k * 5, 408, 94 + k * 5, 1);   // the old lines
        for (int k = 0; k < 3; k++) groove(g, 420, 94 + k * 5, 446, 96 + k * 5, 1.5f);   // scraped over with the new
        Shape monk = poly(424, 84, 428, 56, 446, 54, 450, 84);
        relief(g, monk);
        paint(p, monk, OCHRE);
        relief(g, new java.awt.geom.Ellipse2D.Float(429, 42, 14, 14));
        groove(g, 428, 70, 410, 92, 2);   // his arm and quill

        // PIECE 3 (right bottom): the drained marsh: the waves cut by a straight ditch, a great warden lying in the mud
        for (int row = 0; row < 3; row++)
            for (int x = 350; x < 470; x += 16) {
                int y = 172 + row * 14;
                groove(g, x, y + 4, x + 4, y, 1.5f);
                groove(g, x + 4, y, x + 8, y + 4, 1.5f);
                paint(p, new Rectangle(x, y, 9, 5), BLUE);
            }
        groove(g, 344, 214, 470, 214, 3);   // the Baron's ditch, dead straight
        Shape warden = poly(360, 262, 368, 240, 410, 232, 448, 240, 458, 262);
        relief(g, warden);
        paint(p, warden, new Color(60, 70, 60));
        groove(g, 368, 246, 380, 246, 1.5f);   // its closed eye

        // PIECE 4 (centre bottom): the Baron on a throne of stumps, a row of felled trees at his feet
        for (int k = 0; k < 6; k++) {
            int x = 152 + k * 30;
            if (k == 2 || k == 3) continue;
            Shape stump = poly(x, 266, x + 2, 252, x + 16, 252, x + 18, 266);
            relief(g, stump);
            paint(p, stump, BARK);
            g.setColor(DEEP); g.drawOval(x + 5, 252, 8, 4);   // the rings
        }
        Shape throne = poly(214, 266, 216, 228, 266, 228, 268, 266);
        relief(g, throne);
        paint(p, throne, BARK);
        Shape baron = poly(228, 262, 232, 236, 250, 234, 254, 262);
        relief(g, baron);
        paint(p, baron, OCHRE);
        relief(g, new java.awt.geom.Ellipse2D.Float(234, 220, 14, 14));
        for (int k = 0; k < 3; k++) groove(g, 234 + k * 6, 220, 236 + k * 6, 214, 1.5f);   // the crown
        paint(p, new Rectangle(234, 214, 14, 4), GOLDP);

        // KEYSTONE (centre): DABBAH watching through the crack in the earth (DabbahCarving, stamped in carve()), the crack below it
        groove(g, 200, 206, 222, 196, 2);
        groove(g, 222, 196, 240, 210, 2);
        groove(g, 240, 210, 262, 194, 2);
        groove(g, 262, 194, 282, 208, 2);
    }

    // WORLD 3: THE VERDICT
    private static void carveVerdict(Graphics2D g, Graphics2D p) {
        Color OCHRE = new Color(176, 58, 36), BLUE = new Color(52, 98, 142), GOLDP = new Color(214, 170, 64), BLACK = new Color(40, 28, 22);
        Color BONE = new Color(222, 206, 170), SICK = new Color(110, 130, 60);
        groove(g, 8, 268, PW - 8, 268, 3);
        groove(g, 8, 44, PW - 8, 44, 2);
        Random r = new Random(7);
        for (int x = 14; x < PW - 20; x += 24) glyph(g, (x / 24 + 5) % 7, x, 20, r);

        // PIECE 0 (left top): Fen kneeling, holding out bread to the little beast
        Shape boy = poly(28, 146, 32, 112, 46, 110, 50, 146);
        relief(g, boy);
        paint(p, boy, BLUE);
        relief(g, new java.awt.geom.Ellipse2D.Float(31, 96, 14, 14));
        groove(g, 48, 118, 76, 124, 2);   // his arm
        Shape bread = new java.awt.geom.Ellipse2D.Float(74, 118, 14, 9);
        relief(g, bread);
        paint(p, bread, GOLDP);
        Shape beast = poly(92, 146, 96, 124, 112, 118, 124, 128, 126, 146);
        relief(g, beast);
        paint(p, beast, BLACK);
        groove(g, 112, 120, 110, 108, 1.5f);   // a stub of a horn
        g.setColor(BLOOD_LIT); g.fillRect(112, 126, 4, 2);   // its slit eye

        // PIECE 1 (left bottom): the wedding under its arch, and a witch-hunter pointing
        groove(g, 20, 266, 20, 200, 2);
        groove(g, 84, 266, 84, 200, 2);
        groove(g, 20, 200, 52, 186, 2);
        groove(g, 52, 186, 84, 200, 2);
        for (int k = 0; k < 2; k++) {
            int x = 32 + k * 24;
            Shape body = poly(x, 266, x + 4, 230, x + 16, 228, x + 20, 266);
            relief(g, body);
            paint(p, body, k == 0 ? BONE : OCHRE);
            relief(g, new java.awt.geom.Ellipse2D.Float(x + 4, 214, 13, 13));
        }
        Shape hunter = poly(100, 266, 104, 226, 118, 224, 122, 266);
        relief(g, hunter);
        paint(p, hunter, BLACK);
        relief(g, new java.awt.geom.Ellipse2D.Float(104, 210, 13, 13));
        groove(g, 104, 232, 86, 222, 2);   // the pointing arm
        groove(g, 110, 230, 110, 244, 2);  // the cross on his chest
        groove(g, 104, 236, 116, 236, 2);

        // PIECE 2 (right top): the ledger of names, one line struck through
        Shape ledger = poly(360, 140, 362, 62, 410, 56, 412, 134);
        relief(g, ledger);
        paint(p, ledger, BONE);
        Shape ledger2 = poly(412, 134, 410, 56, 458, 62, 460, 140);
        relief(g, ledger2);
        paint(p, ledger2, BONE);
        for (int k = 0; k < 6; k++) {
            groove(g, 368, 70 + k * 11, 402, 68 + k * 11, 1);
            groove(g, 418, 68 + k * 11, 452, 70 + k * 11, 1);
        }
        groove(g, 416, 118, 454, 116, 3);   // the last name, cut deep

        // PIECE 3 (right bottom): the river running sick out of the north, a body laid beside it
        for (int k = 0; k < 4; k++) {
            int y = 168 + k * 14;
            groove(g, 344 + k * 8, y, 470, y + 18, 1.5f);
            paint(p, new Rectangle(380 + k * 12, y + 6, 40, 4), SICK);
        }
        Shape lying = poly(360, 262, 362, 250, 430, 248, 432, 262);
        relief(g, lying);
        paint(p, lying, BONE);
        relief(g, new java.awt.geom.Ellipse2D.Float(434, 246, 13, 13));
        glyph(g, 7, 396, 228, r);   // a skull over them

        // PIECE 4 (centre bottom): the nailed gate, the stones thrown in front of it, and a heel of bread
        Shape gate = poly(206, 266, 206, 220, 274, 220, 274, 266);
        relief(g, gate);
        for (int k = 0; k < 4; k++) groove(g, 206, 228 + k * 10, 274, 228 + k * 10, 1.5f);   // the planks
        groove(g, 212, 224, 268, 262, 2.5f);   // the daubed mark
        groove(g, 268, 224, 212, 262, 2.5f);
        for (int k = 0; k < 7; k++) {
            Shape stone = new java.awt.geom.Ellipse2D.Float(160 + k * 9 + (k % 3) * 2, 256 - (k % 2) * 4, 8, 7);
            relief(g, stone);
        }
        Shape heel = new java.awt.geom.Ellipse2D.Float(290, 254, 16, 10);
        relief(g, heel);
        paint(p, heel, GOLDP);

        // KEYSTONE (centre): DABBAH, young, newly hatched in the ash (DabbahCarving, stamped in carve()), the broken egg under it
        groove(g, 196, 206, 212, 192, 2);
        groove(g, 212, 192, 222, 204, 2);
        groove(g, 258, 204, 270, 190, 2);
        groove(g, 270, 190, 286, 206, 2);
    }

    // WORLD 4: THE RECKONING
    private static void carveReckoning(Graphics2D g, Graphics2D p) {
        Color OCHRE = new Color(176, 58, 36), BLUE = new Color(52, 98, 142), GOLDP = new Color(214, 170, 64), BLACK = new Color(40, 28, 22);
        Color GREEN = new Color(70, 130, 70), BONE = new Color(222, 206, 170);
        groove(g, 8, 268, PW - 8, 268, 3);
        groove(g, 8, 44, PW - 8, 44, 2);
        Random r = new Random(9);
        for (int x = 14; x < PW - 20; x += 24) glyph(g, (x / 24 + 3) % 7, x, 20, r);

        // PIECE 0 (left top): the three banners: the Concord's sword, the Chorus's sheaf, the Kept's open eye
        Color[] flag = { BONE, OCHRE, GREEN };
        for (int k = 0; k < 3; k++) {
            int x = 24 + k * 40;
            groove(g, x, 58, x, 142, 2);   // the pole
            Shape f = poly(x + 1, 60, x + 32, 64, x + 26, 80, x + 32, 96, x + 1, 94);
            relief(g, f);
            paint(p, f, flag[k]);
            if (k == 0) { groove(g, x + 14, 66, x + 14, 90, 2); groove(g, x + 8, 84, x + 20, 84, 2); }        // sword
            else if (k == 1) for (int m = 0; m < 3; m++) groove(g, x + 10 + m * 4, 90, x + 12 + m * 3, 68, 1.5f);   // sheaf
            else { groove(g, x + 6, 78, x + 22, 78, 1.5f); g.setColor(DEEP); g.fillOval(x + 11, 74, 7, 7); } // eye
        }

        // PIECE 1 (left bottom): the Concord marching, spears up, shields forward
        for (int k = 0; k < 3; k++) {
            int x = 20 + k * 40, y = 210;
            Shape body = poly(x + 4, y + 54, x + 8, y + 12, x + 20, y + 10, x + 24, y + 54);
            relief(g, body);
            paint(p, body, BLUE);
            relief(g, new java.awt.geom.Ellipse2D.Float(x + 8, y - 4, 13, 13));
            groove(g, x + 28, y + 50, x + 30, y - 40, 2);   // spear
            groove(g, x + 26, y - 34, x + 30, y - 46, 2);
            groove(g, x + 34, y - 34, x + 30, y - 46, 2);
            Shape shield = new java.awt.geom.Ellipse2D.Float(x - 6, y + 16, 16, 22);
            relief(g, shield);
            paint(p, shield, BONE);
        }

        // KEYSTONE (centre): DABBAH, the five-headed hydra, its beams falling on the gate (DabbahCarving, stamped in carve())

        // PIECE 4 (centre bottom): the Hollow's gate, steps going down into the dark, and the knight standing before it
        Shape arch = poly(206, 266, 206, 234, 220, 220, 280, 220, 294, 234, 294, 266);
        relief(g, arch);
        g.setColor(DEEP);
        g.fill(poly(222, 266, 222, 238, 232, 228, 268, 228, 278, 238, 278, 266));
        for (int k = 0; k < 4; k++) groove(g, 226 + k * 3, 244 + k * 6, 274 - k * 3, 244 + k * 6, 1);   // the steps
        Shape knight = poly(176, 266, 180, 238, 190, 236, 194, 266);
        relief(g, knight);
        paint(p, knight, new Color(150, 150, 160));
        relief(g, new java.awt.geom.Ellipse2D.Float(179, 224, 12, 12));
        groove(g, 196, 262, 200, 232, 2);   // his sword, point down

        // PIECE 2 (right top): the altar of the Chorus, grain heaped on it, flames, two figures kneeling and chanting
        Shape altar = poly(370, 130, 374, 108, 446, 108, 450, 130);
        relief(g, altar);
        paint(p, altar, OCHRE);
        for (int k = 0; k < 6; k++) relief(g, new java.awt.geom.Ellipse2D.Float(384 + k * 9, 100 - (k % 2) * 3, 8, 8));
        paint(p, new Rectangle(384, 97, 54, 11), GOLDP);
        for (int k = 0; k < 3; k++) {   // flames
            Shape fl = poly(394 + k * 16, 96, 400 + k * 16, 70 - (k % 2) * 8, 406 + k * 16, 96);
            relief(g, fl);
            paint(p, fl, new Color(230, 120, 40));
        }
        for (int k = 0; k < 2; k++) {
            int x = k == 0 ? 346 : 456;
            Shape robe = poly(x, 146, x + 4, 120, x + 14, 118, x + 18, 146);
            relief(g, robe);
            paint(p, robe, OCHRE);
            relief(g, new java.awt.geom.Ellipse2D.Float(x + 3, 106, 11, 11));
        }
        for (int k = 0; k < 3; k++) groove(g, 360 + k * 6, 60 - k * 6, 366 + k * 6, 56 - k * 6, 1);   // the chant rising

        // PIECE 3 (right bottom): Fen leaving bread on the flat rock for the small beast, and the stone thrown at him
        Shape rock = poly(398, 266, 402, 248, 452, 248, 456, 266);
        relief(g, rock);
        Shape bread = new java.awt.geom.Ellipse2D.Float(420, 238, 16, 10);
        relief(g, bread);
        paint(p, bread, GOLDP);
        Shape boy = poly(366, 266, 370, 226, 382, 224, 386, 266);
        relief(g, boy);
        paint(p, boy, BLUE);
        relief(g, new java.awt.geom.Ellipse2D.Float(369, 210, 13, 13));
        groove(g, 384, 234, 418, 242, 2);   // his arm, holding out the bread
        Shape beast = poly(436, 236, 446, 214, 462, 212, 470, 222, 462, 236);
        relief(g, beast);
        paint(p, beast, BLACK);
        groove(g, 448, 214, 444, 204, 1.5f);   // a small horn
        // the stone, and the arc it flew along
        relief(g, new java.awt.geom.Ellipse2D.Float(352, 186, 10, 9));
        for (int k = 0; k < 5; k++) groove(g, 466 - k * 22, 170 + k * 2 - (k * k), 456 - k * 22, 172 + k * 2 - (k * k), 1);
    }

    // ================================================================= DABBAH, carved into the keystone
    // The same Dabbah as the final fight (FinalBossPresentation): the same low-poly model, built the same way, frozen in one
    // pose and rendered straight to pixel art at the tablet's pixel size. World 1's keystone shows the BEAST OF THE EARTH
    // (the black dragon rising, wings spread, jaws open); World 4's shows THE UNBOUND RUIN (the five-headed hydra).
    // Unread, it is carved stone (shaded from the model's own lighting, with dark lines where one part passes in front of
    // another, and eyes like dull garnets); read, it is painted: black scales with a red rim light, burning eyes, a red haze
    // (the dragon) or glowing cracks and five beams (the hydra).
    private static final class DabbahCarving {
        private static final int T_SCALE = 0, T_BELLY = 1, T_HORN = 2, T_WING = 3, T_HYDRA = 4, T_MOUTH = 5, T_CLAW = 6, M_VOID = 20, M_EYE = 30;
        private static final int TS = 32, GLOW = 0x01000000;
        // the hydra's five beams, from the title screen: dried blood, bruise, drowned blue, rot, rust
        private static final int[] BEAM = { 0xaa0019, 0x6e00af, 0x0037b4, 0x007d2d, 0xb95500 };

        private final int[][] tex = new int[7][];
        private static final int MAX_TRIS = 7000, VS = 8;
        private final float[] tv = new float[MAX_TRIS * 3 * VS];
        private final int[] tmat = new int[MAX_TRIS];
        private int tris;
        private final float[][] mouths = new float[5][];
        private int mouthCount;
        private final int[] eyeColors = new int[5];
        private final float bossScale = 1f;

        // ---- what a render gives back, per pixel of the w x h box
        int w, h;
        int[] paint;     // the painted colour (0 = empty)
        int[] stone;     // the carved-stone colour (0 = empty)
        int[] mouthX = new int[5], mouthY = new int[5];

        // renders Dabbah (hydra = the third form) to fit a box of w x h pixels
        DabbahCarving(boolean hydra, int w, int h) {
            this.w = w;
            this.h = h;
            buildTextures();
            if (hydra) buildHydra(); else buildDragon();
            render(hydra);
        }

        // ---------------------------------------------------------------- the model (as in FinalBossPresentation)

        private static final class Mat {
            final float[] m;
            Mat(float... m) { this.m = m; }
            static Mat id() { return new Mat(1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0); }
            Mat mul(Mat o) {
                float[] a = m, b = o.m, r = new float[12];
                for (int i = 0; i < 3; i++) {
                    for (int j = 0; j < 3; j++) r[i * 4 + j] = a[i * 4] * b[j] + a[i * 4 + 1] * b[4 + j] + a[i * 4 + 2] * b[8 + j];
                    r[i * 4 + 3] = a[i * 4] * b[3] + a[i * 4 + 1] * b[7] + a[i * 4 + 2] * b[11] + a[i * 4 + 3];
                }
                return new Mat(r);
            }
            Mat t(float x, float y, float z) { return mul(new Mat(1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z)); }
            Mat t(float[] p) { return t(p[0], p[1], p[2]); }
            Mat s(float k) { return mul(new Mat(k, 0, 0, 0, 0, k, 0, 0, 0, 0, k, 0)); }
            Mat rx(float a) { float c = (float) Math.cos(a), s = (float) Math.sin(a); return mul(new Mat(1, 0, 0, 0, 0, c, -s, 0, 0, s, c, 0)); }
            Mat ry(float a) { float c = (float) Math.cos(a), s = (float) Math.sin(a); return mul(new Mat(c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0)); }
            Mat rz(float a) { float c = (float) Math.cos(a), s = (float) Math.sin(a); return mul(new Mat(c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0)); }
            float[] ap(float x, float y, float z) {
                return new float[]{ m[0] * x + m[1] * y + m[2] * z + m[3], m[4] * x + m[5] * y + m[6] * z + m[7], m[8] * x + m[9] * y + m[10] * z + m[11] };
            }
            float[] ap(float[] p) { return ap(p[0], p[1], p[2]); }
            float[] dir(float x, float y, float z) {
                float a = m[0] * x + m[1] * y + m[2] * z, b = m[4] * x + m[5] * y + m[6] * z, c = m[8] * x + m[9] * y + m[10] * z;
                float l = (float) Math.sqrt(a * a + b * b + c * c);
                return l < 1e-9f ? new float[]{ 0, 1, 0 } : new float[]{ a / l, b / l, c / l };
            }
            static Mat align(float[] a, float[] b) {
                float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
                float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (len < 1e-5f) return id().t(a);
                dx /= len; dy /= len; dz /= len;
                float hx = Math.abs(dy) < 0.9f ? 0 : 1, hy = Math.abs(dy) < 0.9f ? 1 : 0;
                float xx = hy * dz, xy = -hx * dz, xz = hx * dy - hy * dx;
                float xl = (float) Math.sqrt(xx * xx + xy * xy + xz * xz);
                xx /= xl; xy /= xl; xz /= xl;
                float zx = xy * dz - xz * dy, zy = xz * dx - xx * dz, zz = xx * dy - xy * dx;
                return new Mat(xx, dx, zx, a[0], xy, dy, zy, a[1], xz, dz, zz, a[2]);
            }
        }

        private static float distance(float[] a, float[] b) {
            float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
            return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
        private static float[] lerp3(float[] a, float[] b, float k) { return new float[]{ a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k }; }
        private static float[] v3(float x, float y, float z) { return new float[]{ x, y, z }; }
        private static float[] add(float[] a, float x, float y, float z) { return new float[]{ a[0] + x, a[1] + y, a[2] + z }; }
        private static float[] bezier(float[] a, float[] b, float[] c, float[] d, float k) {
            float u = 1 - k, w0 = u * u * u, w1 = 3 * u * u * k, w2 = 3 * u * k * k, w3 = k * k * k;
            return new float[]{ a[0] * w0 + b[0] * w1 + c[0] * w2 + d[0] * w3, a[1] * w0 + b[1] * w1 + c[1] * w2 + d[1] * w3, a[2] * w0 + b[2] * w1 + c[2] * w2 + d[2] * w3 };
        }

        private float[] vert(Mat m, float x, float y, float z, float nx, float ny, float nz, float u, float v) {
            float[] p = m.ap(x, y, z), n = m.dir(nx, ny, nz);
            return new float[]{ p[0], p[1], p[2], n[0], n[1], n[2], u, v };
        }

        private void tri(float[] a, float[] b, float[] c, int mat) {
            if (tris >= MAX_TRIS) return;
            int o = tris * 3 * VS;
            System.arraycopy(a, 0, tv, o, VS);
            System.arraycopy(b, 0, tv, o + VS, VS);
            System.arraycopy(c, 0, tv, o + 2 * VS, VS);
            tmat[tris++] = mat;
        }

        private void quad(float[] a, float[] b, float[] c, float[] d, int mat) { tri(a, b, c, mat); tri(a, c, d, mat); }

        private void ellipsoid(Mat m, float rx, float ry, float rz, int lat, int lon, int mat, float uRep, float vRep) {
            float[][][] p = new float[lat + 1][lon + 1][];
            for (int i = 0; i <= lat; i++) {
                double a = -Math.PI / 2 + i / (double) lat * Math.PI;
                float y = (float) Math.sin(a), r = (float) Math.cos(a);
                for (int j = 0; j <= lon; j++) {
                    double b = j * Math.PI * 2 / lon;
                    float x = (float) Math.cos(b) * r, z = (float) Math.sin(b) * r;
                    p[i][j] = vert(m, x * rx, y * ry, z * rz, x / rx, y / ry, z / rz, j / (float) lon * uRep, i / (float) lat * vRep);
                }
            }
            for (int i = 0; i < lat; i++) for (int j = 0; j < lon; j++) quad(p[i][j], p[i][j + 1], p[i + 1][j + 1], p[i + 1][j], mat);
        }

        private void ellipsoidZ(Mat m, float rx, float ry, float rz, int lat, int lon, int mat, float uRep, float vRep) {
            ellipsoid(m.rx((float) Math.PI / 2), rx, rz, ry, lat, lon, mat, uRep, vRep);
        }

        private void tube(Mat m, int n, float r0, float r1, float len, int mat, float vRep, boolean cap) {
            float[][] lo = new float[n + 1][], hi = new float[n + 1][];
            float sl = (r0 - r1) / Math.max(0.01f, len);
            for (int i = 0; i <= n; i++) {
                float a = (float) (i * Math.PI * 2 / n), c = (float) Math.cos(a), s = (float) Math.sin(a);
                lo[i] = vert(m, c * r0, 0, s * r0, c, sl, s, i / (float) n, 0);
                hi[i] = vert(m, c * r1, len, s * r1, c, sl, s, i / (float) n, vRep);
            }
            for (int i = 0; i < n; i++) quad(lo[i], lo[i + 1], hi[i + 1], hi[i], mat);
            if (cap && r1 > 0) {
                float[] c1 = vert(m, 0, len, 0, 0, 1, 0, 0.5f, vRep);
                for (int i = 0; i < n; i++) tri(c1, hi[i], hi[i + 1], mat);
            }
        }

        private void limb(Mat root, float[] a, float[] b, float r0, float r1, int sides, int mat) {
            float len = distance(a, b);
            tube(root.mul(Mat.align(a, b)), sides, r0, r1, len, mat, len * 1.2f, r1 > 0.02f);
        }

        private void curve(Mat root, float[][] pts, float r0, float r1, int sides, int mat) {
            for (int i = 0; i + 1 < pts.length; i++) {
                float k0 = i / (float) (pts.length - 1), k1 = (i + 1) / (float) (pts.length - 1);
                float ra = r0 + (r1 - r0) * k0, rb = r0 + (r1 - r0) * k1;
                limb(root, pts[i], pts[i + 1], ra, rb, sides, mat);
                if (i + 2 < pts.length) ellipsoid(root.t(pts[i + 1]), rb, rb, rb, 3, sides, mat, 1, 0.3f);
            }
        }

        private void fan(Mat m, float[][] outline, int mat) {
            float[] c = vert(m, 0, 0, 0, 0, 0, -1, 0.5f, 0.5f);
            for (int i = 0; i + 1 < outline.length; i++) {
                float[] a = vert(m, outline[i][0], outline[i][1], 0, 0, 0, -1, 0.5f + outline[i][0] * 0.3f, 0.5f + outline[i][1] * 0.3f);
                float[] b = vert(m, outline[i + 1][0], outline[i + 1][1], 0, 0, 0, -1, 0.5f + outline[i + 1][0] * 0.3f, 0.5f + outline[i + 1][1] * 0.3f);
                tri(c, a, b, mat);
            }
        }

        private void membrane(float[] hub, float[][] rim, int mat) {
            for (int i = 0; i + 1 < rim.length; i++) {
                float[] a = rim[i], b = rim[i + 1];
                tri(new float[]{ hub[0], hub[1], hub[2], 0, 0, -1, 0.5f, 0 }, new float[]{ a[0], a[1], a[2], 0, 0, -1, i / 4f, 1 },
                        new float[]{ b[0], b[1], b[2], 0, 0, -1, (i + 1) / 4f, 1 }, mat);
            }
        }

        private void diamond(Mat m, float w, float h, int mat) {
            quad(vert(m, 0, h, 0, 0, 0, -1, 0, 0), vert(m, w, 0, 0, 0, 0, -1, 0, 0), vert(m, 0, -h, 0, 0, 0, -1, 0, 0), vert(m, -w, 0, 0, 0, 0, -1, 0, 0), mat);
        }

        private void leg(float[] a, float[] b, float[] c, float r0, float r1, float yaw) {
            float s = bossScale;
            if (a != b) { limb(Mat.id(), a, b, r0 * 1.25f * s, r0 * s, 7, T_SCALE); ellipsoid(Mat.id().t(b), r0 * s, r0 * s, r0 * s, 3, 6, T_SCALE, 1, 1); }
            limb(Mat.id(), b, c, r0 * s, r1 * s, 6, T_SCALE);
            Mat foot = Mat.id().t(c).ry(yaw).s(s);
            ellipsoidZ(foot.t(0, -0.02f, -0.1f), 0.22f, 0.1f, 0.3f, 3, 7, T_SCALE, 1, 1);
            for (int k = -1; k <= 1; k++) limb(foot, v3(k * 0.12f, 0, -0.3f), v3(k * 0.16f, -0.08f, -0.55f), 0.05f, 0f, 4, T_CLAW);
        }

        private void dragonHead(Mat head, float jaw, int eyeIndex, int eyeColor) {
            eyeColors[eyeIndex] = eyeColor;
            ellipsoidZ(head.t(0, 0.08f, 0), 0.36f, 0.32f, 0.5f, 5, 9, T_SCALE, 2, 2);
            ellipsoidZ(head.t(0, 0.02f, -0.55f), 0.24f, 0.18f, 0.48f, 4, 8, T_SCALE, 2, 2);
            Mat lower = head.t(0, -0.12f, -0.15f).rx(0.55f * jaw);
            ellipsoidZ(lower.t(0, -0.04f, -0.42f), 0.21f, 0.09f, 0.45f, 3, 8, T_SCALE, 2, 1);
            if (jaw > 0.25f) ellipsoidZ(head.t(0, -0.1f, -0.45f), 0.16f, 0.06f, 0.4f, 3, 6, T_MOUTH, 1, 1);
            for (int side = -1; side <= 1; side += 2) {
                curve(head, new float[][]{ v3(side * 0.2f, 0.28f, 0.1f), v3(side * 0.42f, 0.55f, 0.45f), v3(side * 0.5f, 0.75f, 0.95f), v3(side * 0.42f, 0.95f, 1.35f) }, 0.1f, 0.02f, 5, T_HORN);
                limb(head, v3(side * 0.3f, -0.05f, -0.1f), v3(side * 0.52f, -0.2f, 0.15f), 0.07f, 0f, 4, T_HORN);
                limb(lower, v3(side * 0.18f, -0.06f, -0.3f), v3(side * 0.34f, -0.18f, -0.15f), 0.05f, 0f, 4, T_HORN);
                diamond(head.t(side * 0.29f, 0.17f, -0.22f).ry(-side * 0.95f), 0.1f, 0.05f, M_EYE + eyeIndex);
            }
            diamond(head.t(-0.08f, 0.08f, -1.02f), 0.035f, 0.025f, M_VOID);
            diamond(head.t(0.08f, 0.08f, -1.02f), 0.035f, 0.025f, M_VOID);
            mouths[mouthCount++] = head.ap(0, -0.08f, -1.05f);
        }

        // form 1, frozen: rearing up out of the riverbed, wings spread wide, jaws open, head lowered at whoever reads it
        private void buildDragon() {
            float wingSpread = 1.0f, jaw = 0.75f, roar = 0.35f, crouch = -0.3f;
            float curYaw = 0f;   // face on, like a crest
            Mat root = Mat.id().t(0, 0, 0).ry(curYaw).s(bossScale);
            float[] hip = v3(0, 2.0f, 1.0f);
            float pitch = -0.08f * crouch * -1f - 0.18f;
            Mat body = root.mul(Mat.id().t(hip).rx(pitch).t(-hip[0], -hip[1], -hip[2]));
            ellipsoidZ(body.t(0, 2.3f, -0.55f), 0.82f, 0.85f, 1.2f, 7, 10, T_SCALE, 3, 2);
            ellipsoidZ(body.t(0, 2.05f, 0.8f), 0.66f, 0.7f, 1.0f, 6, 10, T_SCALE, 3, 2);
            ellipsoidZ(body.t(0, 1.85f, -0.35f), 0.6f, 0.45f, 1.1f, 5, 8, T_BELLY, 1, 3);
            for (int k = 0; k < 7; k++) {
                float z = -1.2f + k * 0.42f;
                limb(body, v3(0, 3.05f - k * 0.08f, z), v3(0, 3.5f - k * 0.1f, z + 0.25f), 0.12f, 0f, 4, T_HORN);
            }
            for (int side = -1; side <= 1; side += 2) {
                float lift = side < 0 ? 0.55f : 0.15f;   // one foreleg raised, claws out
                float[] sh = v3(side * 0.62f, 2.0f, -1.0f), el = v3(side * 0.78f, 1.15f, -0.85f), wr = v3(side * 0.72f, 0.2f, -1.25f);
                el = add(el, 0, 0.6f * lift, -0.5f * lift);
                wr = add(wr, 0, 1.3f * lift, -0.9f * lift);
                float[] shW = body.ap(sh), elW = body.ap(el), wrW = body.ap(wr);
                if (lift <= 0.05f) wrW[1] = Math.max(0.12f * bossScale, wrW[1]);
                leg(shW, elW, wrW, 0.32f, 0.2f, curYaw);
                float[] hp = v3(side * 0.6f, 2.0f, 1.0f), kn = v3(side * 0.78f, 1.35f, 0.45f), hk = v3(side * 0.7f, 0.7f, 1.25f), ft = v3(side * 0.7f, 0.1f, 0.95f);
                Mat legRoot = root;
                float[] hpW = body.ap(hp), knW = legRoot.ap(kn), hkW = legRoot.ap(hk), ftW = legRoot.ap(ft);
                limb(Mat.id(), hpW, knW, 0.4f * bossScale, 0.26f * bossScale, 7, T_SCALE);
                limb(Mat.id(), knW, hkW, 0.24f * bossScale, 0.15f * bossScale, 6, T_SCALE);
                leg(hkW, hkW, ftW, 0.15f, 0.12f, curYaw);
            }
            float sw = 0.5f;
            float[][] tail = { v3(0, 2.15f, 1.65f), v3(0.1f * sw, 1.6f, 2.6f), v3(0.6f * sw + 0.2f, 0.7f, 3.5f), v3(1.2f * sw + 0.9f, 0.35f, 4.1f), v3(1.6f * sw + 1.8f, 0.4f, 4.3f) };
            curve(body, tail, 0.5f, 0.1f, 7, T_SCALE);
            float[] tip = body.ap(tail[4]);
            fan(Mat.id().t(tip).ry(curYaw + 1.2f).s(bossScale), new float[][]{ { 0, 0 }, { 0.35f, 0.2f }, { 0.5f, 0 }, { 0.35f, -0.2f }, { 0, 0 } }, T_HORN);
            for (int side = -1; side <= 1; side += 2) {
                float up = wingSpread;
                float[] a = v3(side * 0.55f, 2.95f, -0.6f);
                float[] e = v3(side * (1.4f + 0.6f * up), 3.4f + 1.1f * up, 0.1f - 0.2f * up);
                float[] w = v3(side * (1.9f + 1.4f * up), 4.0f + 1.7f * up, 0.6f);
                float[][] tips = new float[4][];
                for (int k = 0; k < 4; k++) {
                    float kk = k / 3f;
                    tips[k] = add(w, side * (0.6f + 0.6f * up) * (1 - kk) - side * 0.2f, -1.2f - 1.6f * kk * (1.2f - 0.4f * up), 0.4f + 1.4f * kk);
                }
                float[] aW = body.ap(a), eW = body.ap(e), wW = body.ap(w);
                limb(Mat.id(), aW, eW, 0.17f * bossScale, 0.12f * bossScale, 5, T_SCALE);
                limb(Mat.id(), eW, wW, 0.12f * bossScale, 0.08f * bossScale, 5, T_SCALE);
                float[][] rim = new float[6][];
                rim[0] = wW;
                for (int k = 0; k < 4; k++) {
                    float[] tW = body.ap(tips[k]);
                    limb(Mat.id(), wW, tW, 0.06f * bossScale, 0.02f * bossScale, 4, T_HORN);
                    rim[k + 1] = tW;
                }
                rim[5] = body.ap(v3(side * 0.6f, 2.6f, 0.9f));
                membrane(eW, rim, T_WING);
            }
            float[] n0 = v3(0, 2.75f, -1.4f), n1 = v3(0, 3.5f, -1.9f), n2 = v3(0, 4.15f - 0.3f * roar, -1.75f - 0.3f * roar);
            float[] n3 = v3(0, 4.45f, -2.1f - 0.5f * roar);
            float[][] neck = new float[7][];
            for (int i = 0; i < 7; i++) neck[i] = bezier(n0, n1, n2, n3, i / 6f);
            curve(body, neck, 0.48f, 0.28f, 8, T_SCALE);
            for (int i = 1; i < 6; i++) limb(body, add(neck[i], 0, 0.3f, 0.05f), add(neck[i], 0, 0.62f, 0.25f), 0.09f, 0f, 4, T_HORN);
            Mat head = body.t(n3).rx(0.3f).s(1.25f);   // staring straight out of the stone, down at the reader
            dragonHead(head, jaw, 0, 0xff2020);
        }

        // form 3, frozen: the five heads fanned out across the stone, every jaw open
        private void buildHydra() {
            float hyaw = 0.25f;
            Mat root = Mat.id().t(0, 0, 0.6f).ry(hyaw).s(bossScale);
            ellipsoidZ(root.t(0, 1.55f, 0.2f), 1.5f, 1.2f, 2.0f, 8, 12, T_HYDRA, 3, 3);
            ellipsoidZ(root.t(0, 2.1f, -1.0f), 1.25f, 0.95f, 1.0f, 6, 10, T_HYDRA, 2, 2);
            for (int side = -1; side <= 1; side += 2) for (int fb = -1; fb <= 1; fb += 2) {
                float[] top = root.ap(side * 1.05f, 1.2f, fb * 1.0f - 0.2f), knee = root.ap(side * 1.45f, 0.6f, fb * 1.0f - 0.3f), foot = root.ap(side * 1.4f, 0.1f, fb * 1.0f - 0.45f);
                limb(Mat.id(), top, knee, 0.5f * bossScale, 0.35f * bossScale, 7, T_HYDRA);
                leg(knee, knee, foot, 0.32f, 0.26f, hyaw);
            }
            curve(root, new float[][]{ v3(0, 1.4f, 2.0f), v3(0.15f, 0.9f, 3.0f), v3(0.7f, 0.45f, 3.9f), v3(1.6f, 0.3f, 4.5f) }, 0.75f, 0.12f, 8, T_HYDRA);
            float[] viewer = v3(0, 3.5f, -20f);
            for (int i = 0; i < 5; i++) {
                float c = i - 2, ac = Math.abs(c);
                float[] base = root.ap(c * 0.48f, 2.6f, -1.55f + 0.15f * ac);
                float[] head = root.ap(c * 1.75f, 5.4f - 0.55f * ac + (i % 2) * 0.35f, -2.3f + 0.45f * ac);
                float[] c1 = add(base, 0, 1.0f, -0.4f), c2 = add(lerp3(base, head, 0.6f), 0, 0.6f, 0.5f);
                float[][] neck = new float[7][];
                for (int k = 0; k < 7; k++) neck[k] = bezier(base, c1, c2, head, k / 6f);
                curve(Mat.id(), neck, 0.44f * bossScale, 0.26f * bossScale, 7, T_HYDRA);
                float dx = viewer[0] - head[0], dz = viewer[2] - head[2];
                float hy = (float) Math.atan2(-dx, -dz) + c * 0.32f;
                dragonHead(Mat.id().t(head).ry(hy).rx(0.18f).s(1.0f * bossScale), 0.6f, i, brighten(BEAM[i]));
            }
        }

        // ---------------------------------------------------------------- rendering to pixels

        private void render(boolean hydra) {
            int n = tris * 3;
            float[] sx = new float[n], sy = new float[n], sz = new float[n];
            // a camera a little below and in front, looking up at it (it towers over the reader)
            float camY = hydra ? 3.4f : 3.0f, camZ = -16f, pitch = 0.06f;
            float cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
            float minX = 1e9f, maxX = -1e9f, minY = 1e9f, maxY = -1e9f;
            for (int i = 0; i < n; i++) {
                int b = i * VS;
                float px = tv[b], py = tv[b + 1] - camY, pz = tv[b + 2] - camZ;
                float vy = py * cp - pz * sp, vz = py * sp + pz * cp;
                sx[i] = px / vz;
                sy[i] = -vy / vz;
                sz[i] = vz;
                minX = Math.min(minX, sx[i]); maxX = Math.max(maxX, sx[i]);
                minY = Math.min(minY, sy[i]); maxY = Math.max(maxY, sy[i]);
            }
            float scale = Math.min((w - 4) / (maxX - minX), (h - 3) / (maxY - minY));
            float ox = (w - (maxX - minX) * scale) / 2 - minX * scale, oy = (h - 2) - maxY * scale;   // standing on the bottom of the box
            for (int i = 0; i < n; i++) { sx[i] = sx[i] * scale + ox; sy[i] = sy[i] * scale + oy; }
            for (int i = 0; i < mouthCount; i++) {
                float px = mouths[i][0], py = mouths[i][1] - camY, pz = mouths[i][2] - camZ;
                float vy = py * cp - pz * sp, vz = py * sp + pz * cp;
                mouthX[i] = Math.round(px / vz * scale + ox);
                mouthY[i] = Math.round(-vy / vz * scale + oy);
            }

            float[] zb = new float[w * h];
            float[] shade = new float[w * h];
            int[] col = new int[w * h], mat = new int[w * h];
            Arrays.fill(mat, -1);
            float lx = -0.5f, ly = 0.75f, lz = -0.45f, ll = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
            lx /= ll; ly /= ll; lz /= ll;
            float qx = 0.55f, qy = 0.25f, qz = 0.8f, ql = (float) Math.sqrt(qx * qx + qy * qy + qz * qz);   // the red rim light, from behind
            qx /= ql; qy /= ql; qz /= ql;
            float[] lit = new float[3], rim = new float[3];
            for (int t = 0; t < tris; t++) {
                int m = tmat[t];
                boolean twoSided = m == T_WING || m == T_HORN;
                for (int k = 0; k < 3; k++) {
                    int b = (t * 3 + k) * VS;
                    float nx = tv[b + 3], ny = tv[b + 4], nz = tv[b + 5];
                    float dl = nx * lx + ny * ly + nz * lz;
                    if (twoSided) dl = Math.abs(dl);
                    lit[k] = 0.3f + 0.85f * Math.max(0f, dl);
                    rim[k] = Math.max(0f, nx * qx + ny * qy + nz * qz);
                }
                int i0 = t * 3, i1 = i0 + 1, i2 = i0 + 2;
                float x0 = sx[i0], y0 = sy[i0], x1 = sx[i1], y1 = sy[i1], x2 = sx[i2], y2 = sy[i2];
                float area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0);
                if (Math.abs(area) < 1e-4f) continue;
                int bx0 = Math.max(0, (int) Math.floor(Math.min(x0, Math.min(x1, x2)))), bx1 = Math.min(w - 1, (int) Math.ceil(Math.max(x0, Math.max(x1, x2))));
                int by0 = Math.max(0, (int) Math.floor(Math.min(y0, Math.min(y1, y2)))), by1 = Math.min(h - 1, (int) Math.ceil(Math.max(y0, Math.max(y1, y2))));
                int[] tx = m < tex.length ? tex[m] : null;
                for (int py = by0; py <= by1; py++) for (int px = bx0; px <= bx1; px++) {
                    float fx = px + 0.5f, fy = py + 0.5f;
                    float w0 = ((x1 - fx) * (y2 - fy) - (x2 - fx) * (y1 - fy)) / area;
                    float w1 = ((fx - x0) * (y2 - y0) - (x2 - x0) * (fy - y0)) / area;
                    float w2 = 1 - w0 - w1;
                    if (w0 < 0 || w1 < 0 || w2 < 0) continue;
                    float iz = w0 / sz[i0] + w1 / sz[i1] + w2 / sz[i2];
                    int idx = py * w + px;
                    if (iz <= zb[idx]) continue;
                    zb[idx] = iz;
                    float l = w0 * lit[0] + w1 * lit[1] + w2 * lit[2], rm = w0 * rim[0] + w1 * rim[1] + w2 * rim[2];
                    rm = rm * rm;
                    shade[idx] = l + 0.35f * rm;
                    mat[idx] = m;
                    int c;
                    if (m == M_VOID) c = 0x080606;
                    else if (m >= M_EYE) c = eyeColors[m - M_EYE];
                    else {
                        int b0 = i0 * VS, b1 = i1 * VS, b2 = i2 * VS;
                        float tu = w0 * tv[b0 + 6] + w1 * tv[b1 + 6] + w2 * tv[b2 + 6], tvv = w0 * tv[b0 + 7] + w1 * tv[b1 + 7] + w2 * tv[b2 + 7];
                        tu *= 0.45f; tvv *= 0.45f;   // bigger scales and cracks: at this size the model's fine texture is only noise
                        int texel = tx[(((int) Math.floor(tvv * TS)) & (TS - 1)) * TS + (((int) Math.floor(tu * TS)) & (TS - 1))];
                        if ((texel & GLOW) != 0) { c = texel & 0xFFFFFF; mat[idx] = 100; }   // a glowing crack
                        else {
                            int r = (int) (((texel >> 16) & 255) * l * 1.25f + 210 * rm), g = (int) (((texel >> 8) & 255) * l * 1.25f + 30 * rm), bb = (int) ((texel & 255) * l * 1.3f + 40 * rm);
                            c = (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, bb);
                        }
                    }
                    col[idx] = c;
                }
            }

            // lines where one part passes in front of another (like a sprite's inner outlines)
            boolean[] line = new boolean[w * h];
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int i = y * w + x;
                if (mat[i] < 0) continue;
                float z = 1 / zb[i];
                for (int[] d : new int[][]{ { 1, 0 }, { 0, 1 }, { -1, 0 }, { 0, -1 } }) {
                    int nx = x + d[0], ny = y + d[1];
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
                    int j = ny * w + nx;
                    if (mat[j] < 0) continue;
                    if (1 / zb[j] < z - 0.55f) line[i] = true;   // a nearer part is next to this pixel: this one is behind it
                }
            }

            paint = new int[w * h];
            stone = new int[w * h];
            int[] ramp = { S1.getRGB(), S2.getRGB(), S3.getRGB(), S4.getRGB(), S5.getRGB(), S6.getRGB() };
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int i = y * w + x;
                if (mat[i] < 0) continue;
                boolean edge = false;
                for (int[] d : new int[][]{ { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } }) {
                    int nx = x + d[0], ny = y + d[1];
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h || mat[ny * w + nx] < 0) edge = true;
                }
                int m = mat[i];
                int bay = BAYER[y & 3][x & 3];
                // the stone: shaded by the model's light, eyes like dull garnets, the hydra's cracks still faintly burning
                int st;
                if (edge) st = S0.getRGB();
                else if (m >= M_EYE && m < 100) st = 0xFF8A1010;
                else if (m == 100) st = 0xFF5A1410;
                else if (m == M_VOID || m == T_MOUTH) st = S0.getRGB();
                else if (line[i]) st = S1.getRGB();
                else {
                    float v = Math.max(0, Math.min(0.999f, (shade[i] - 0.1f) / 1.05f)) * (ramp.length - 1);
                    int k = (int) v;
                    if ((v - k) * 16 > bay + 0.5f && k + 1 < ramp.length) k++;
                    st = ramp[Math.max(1, k)];
                }
                stone[i] = st;
                // the paint: the model's colours, in 3 bits a channel with ordered dithering, inked like a sprite
                int c = col[i];
                if (m >= M_EYE && m < 100) c = 0xff3a20;
                int d = (bay - 8) * 2;
                int r = Math.max(0, Math.min(255, ((c >> 16) & 255) + d)) & 0xF0, g = Math.max(0, Math.min(255, ((c >> 8) & 255) + d)) & 0xF0,
                        b = Math.max(0, Math.min(255, (c & 255) + d)) & 0xF0;
                int pc = 0xFF000000 | r << 16 | g << 8 | b;
                if (m == 100) pc = 0xFF000000 | c;                     // the cracks burn at full brightness
                if (edge) pc = 0xFF050306;
                else if (line[i]) pc = 0xFF0A070C;
                if (m >= M_EYE && m < 100) pc = 0xFFFF4A2A;            // burning eyes
                paint[i] = pc;
            }
            // burning eyes and cracks bleed a little light into the paint around them
            int[] copy = paint.clone();
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int i = y * w + x;
                if (mat[i] < M_EYE || mat[i] >= 100) continue;
                for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                    int nx = x + dx, ny = y + dy;
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h || mat[ny * w + nx] < 0 || (mat[ny * w + nx] >= M_EYE && mat[ny * w + nx] < 100)) continue;
                    copy[ny * w + nx] = 0xFFB01810;
                }
            }
            paint = copy;
        }

        // stamps the carving into the tablet's small images at (x0, y0): the stone, a recess shadow, and the paint with
        // the dragon's red haze or the hydra's five beams (only seen once the tablet is read)
        void stamp(BufferedImage pic, BufferedImage pig, boolean hydra, int x0, int y0, int beamToX, int beamToY) {
            int W = pic.getWidth(), H = pic.getHeight();
            // the recess: Dabbah is cut deep into the stone
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                if (stone[y * w + x] == 0) continue;
                for (int k = 1; k <= 2; k++) {
                    int tx = x0 + x + k, ty = y0 + y + k;
                    if (tx < W && ty < H && (x + k >= w || y + k >= h || stone[(y + k) * w + x + k] == 0)) pic.setRGB(tx, ty, S0.getRGB());
                }
            }
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int i = y * w + x, tx = x0 + x, ty = y0 + y;
                if (tx < 0 || ty < 0 || tx >= W || ty >= H) continue;
                if (stone[i] != 0) pic.setRGB(tx, ty, stone[i]);
                if (paint[i] != 0) { pig.setRGB(tx, ty, paint[i]); keep[ty * W + tx] = true; }
            }
            if (!hydra) {   // the red haze hugging the black dragon, dithered out over 3 pixels
                for (int y = -3; y < h + 3; y++) for (int x = -3; x < w + 3; x++) {
                    if (x >= 0 && y >= 0 && x < w && y < h && paint[y * w + x] != 0) continue;
                    int d = 9;
                    for (int dy = -3; dy <= 3; dy++) for (int dx = -3; dx <= 3; dx++) {
                        int nx = x + dx, ny = y + dy;
                        if (nx >= 0 && ny >= 0 && nx < w && ny < h && paint[ny * w + nx] != 0) d = Math.min(d, Math.max(Math.abs(dx), Math.abs(dy)));
                    }
                    if (d > 3) continue;
                    int tx = x0 + x, ty = y0 + y;
                    if (tx < 0 || ty < 0 || tx >= W || ty >= H) continue;
                    boolean on = d == 1 || (d == 2 && ((tx + ty) & 1) == 0) || (d == 3 && BAYER[ty & 3][tx & 3] < 4);
                    if (on) { pig.setRGB(tx, ty, d == 1 ? 0xFF7A0A0A : 0xFF4A0608); keep[ty * W + tx] = true; }
                }
            } else {        // the five beams, from each mouth down to the gate: a dark core in a coloured sheath
                for (int i = 0; i < mouthCount; i++) {
                    int sx = x0 + mouthX[i], sy = y0 + mouthY[i];
                    int steps = Math.max(Math.abs(beamToX - sx), Math.abs(beamToY - sy));
                    for (int s = 2; s <= steps; s++) {
                        int bx = sx + (beamToX - sx) * s / steps, by = sy + (beamToY - sy) * s / steps;
                        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
                            int tx = bx + dx, ty = by + dy;
                            if (tx < 0 || ty < 0 || tx >= W || ty >= H) continue;
                            int lx = tx - x0, ly = ty - y0;   // the beams pass behind Dabbah's own body
                            if (lx >= 0 && ly >= 0 && lx < w && ly < h && paint[ly * w + lx] != 0) continue;
                            if (dx != 0 && dy != 0) continue;
                            int c = dx == 0 && dy == 0 ? 0xFF0A0A0A : 0xFF000000 | BEAM[i];
                            if (pig.getRGB(tx, ty) >>> 24 == 0 || (dx == 0 && dy == 0)) { pig.setRGB(tx, ty, c); keep[ty * W + tx] = true; }
                        }
                        // carved into the stone too, as a faint groove
                        if (s % 2 == 0 && pic.getRGB(Math.min(W - 1, bx), Math.min(H - 1, by)) != S0.getRGB()) pic.setRGB(Math.min(W - 1, bx), Math.min(H - 1, by), S1.getRGB());
                    }
                    // an orb at each mouth
                    for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++) {
                        if (dx * dx + dy * dy > 5) continue;
                        int tx = sx + dx, ty = sy + dy;
                        if (tx >= 0 && ty >= 0 && tx < W && ty < H) { pig.setRGB(tx, ty, dx * dx + dy * dy <= 1 ? 0xFF0A0A0A : 0xFF000000 | brighten(BEAM[i])); keep[ty * W + tx] = true; }
                    }
                }
            }
        }

        private static int brighten(int c) {
            int r = Math.min(255, ((c >> 16) & 255) * 2), g = Math.min(255, ((c >> 8) & 255) * 2), b = Math.min(255, (c & 255) * 2);
            return (r << 16) | (g << 8) | b | 0x202020;
        }

        // ---------------------------------------------------------------- textures (as in FinalBossPresentation)

        private interface TexFn { int at(int x, int y, float n); }

        private int[] makeTex(int seed, TexFn fn) {
            int[] tx = new int[TS * TS];
            for (int y = 0; y < TS; y++) for (int x = 0; x < TS; x++) tx[y * TS + x] = fn.at(x, y, (float) (0.6 * vn(x * 0.25, y * 0.25, seed) + 0.4 * hash(x, y, seed)));
            return tx;
        }

        private void buildTextures() {
            tex[T_SCALE] = makeTex(11, (x, y, n) -> {
                int row = y / 6, sx = (x + (row & 1) * 4) % 8, sy = y % 6;
                double d = Math.hypot(sx - 3.5, sy * 1.2);
                if (d > 4.2) return 0x100e14;
                if (sy == 0 || d > 3.6) return 0x343040;
                return lerpRGB(0x16141c, 0x2c2836, n);
            });
            tex[T_BELLY] = makeTex(21, (x, y, n) -> y % 6 == 0 ? 0x120e10 : lerpRGB(0x2a2024, 0x463840, n));
            tex[T_HORN] = makeTex(31, (x, y, n) -> lerpRGB(0x4a443e, 0x9a9284, (float) (n * 0.5 + 0.5 * hash(x, 0, 32))));
            tex[T_WING] = makeTex(41, (x, y, n) -> (x % 10 == 0 || (x + y) % 23 == 0) ? 0x14080c : lerpRGB(0x2a0c14, 0x521a26, n));
            tex[T_HYDRA] = makeTex(51, (x, y, n) -> {
                double c = Math.abs(vn(x * 0.21, y * 0.21, 52) - 0.5);
                if (c < 0.016) return GLOW | 0xff5a2a;
                if (c < 0.03) return GLOW | 0xb8160e;
                return lerpRGB(0x121014, 0x262228, n);
            });
            tex[T_MOUTH] = makeTex(61, (x, y, n) -> lerpRGB(0x4a0a0e, 0x8a1c1a, n));
            tex[T_CLAW] = makeTex(71, (x, y, n) -> lerpRGB(0x1a1816, 0x5a5450, n));
        }

        private static float hash(int x, int y, int s) {
            int h = x * 374761393 + y * 668265263 + s * 1442695041;
            h = (h ^ (h >>> 13)) * 1274126177;
            h ^= h >>> 16;
            return (h & 0xFFFFFF) / (float) 0x1000000;
        }

        private static double vn(double x, double y, int seed) {
            int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
            double fx = x - xi, fy = y - yi;
            fx = fx * fx * (3 - 2 * fx);
            fy = fy * fy * (3 - 2 * fy);
            double a = hash(xi, yi, seed), b = hash(xi + 1, yi, seed), c = hash(xi, yi + 1, seed), d = hash(xi + 1, yi + 1, seed);
            double top = a + (b - a) * fx, bot = c + (d - c) * fx;
            return top + (bot - top) * fy;
        }

        private static int lerpRGB(int a, int b, float k) {
            k = k < 0 ? 0 : (k > 1 ? 1 : k);
            int r = (int) (((a >> 16) & 255) * (1 - k) + ((b >> 16) & 255) * k), g = (int) (((a >> 8) & 255) * (1 - k) + ((b >> 8) & 255) * k);
            int bl = (int) ((a & 255) * (1 - k) + (b & 255) * k);
            return (r << 16) | (g << 8) | bl;
        }
    }
}