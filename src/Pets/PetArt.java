package Pets;

import Engine.Config;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

// PETS: the pictures. Each pet is Resources/Pets/<NAME>.png, 64 x 64, standing at the bottom (NAME = the PetSpecies
// name, e.g. GLITCH_CAT). A picture that is missing is replaced by a plain "?" card (the game still runs).
// ANIMATION: frame 0 is the picture, frame 1 is its idle bob (the whole pet one pixel higher); flash() is the pet in solid
// white (the attack flash in battle). The eggs are painted in code (the Canvas painter below).
// Menus draw everything SIZE x scale on screen (so scale 2 = 64 px).
public final class PetArt {
    public static final int SIZE = 32;      // the on-screen unit: drawn size = SIZE x scale
    public static final int RES = 64;       // pets and eggs are 64 x 64

    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    // drawn once, then kept (not computeIfAbsent: one picture is made from another, which fills the cache too)
    private static BufferedImage cached(String key, java.util.function.Function<String, BufferedImage> make) {
        BufferedImage im = CACHE.get(key);
        if (im == null) { im = make.apply(key); CACHE.put(key, im); }
        return im;
    }

    // ================================================================= public

    // a pet. frame 0 or 1 (1 = its idle "breath")
    public static BufferedImage pet(PetSpecies s, int frame) {
        return cached("p" + s.name() + "_" + (frame & 1), k -> {
            BufferedImage base = file("Pets/" + s.name() + ".png", RES);
            return (frame & 1) == 1 ? breathe(base) : base;
        });
    }

    // the pet as a dim shape (the index shows these for pets not found yet)
    public static BufferedImage silhouette(PetSpecies s) { return cached("s" + s.name(), k -> shadow(pet(s, 0))); }

    // the pet in solid white (the flash when it attacks)
    public static BufferedImage flash(PetSpecies s) { return cached("f" + s.name(), k -> tint(pet(s, 0), Color.WHITE)); }

    // ---- DRAGON EGG pets: real frames from their sprite sheets
    // Resources/Pets/<NAME>_anim.png is a strip of 12 frames, 64 x 64 each:
    //   0 idle   1 flying (the dash)   2-6 a 5-hit melee combo   7 ki blast pose   8-10 power-up aura
    //   (blank = drawn in code, e.g. Goku Black)   11 idle again
    // Resources/Pets/<NAME>_beam.png (optional) is the pet firing its beam, character on the left, feet on the 64px line.
    public static final int F_IDLE = 0, F_FLY = 1, F_ATK = 2, ATK_FRAMES = 5, F_BLAST = 7, F_AURA = 8;

    // does this pet have sheet frames? (checked once per pet; a DRAGON EGG pet without its file says so in the console)
    private static final Map<PetSpecies, Boolean> HAS_ANIM = new java.util.EnumMap<>(PetSpecies.class);
    public static boolean hasAnim(PetSpecies s) {
        Boolean has = HAS_ANIM.get(s);
        if (has == null) {
            has = res("Pets/" + s.name() + "_anim.png") != null;
            if (!has && s.world == PetSpecies.DRAGON) System.out.println("PETS: missing sheet frames " + Config.RESOURCES_PATH + "Pets/" + s.name() + "_anim.png");
            HAS_ANIM.put(s, has);
        }
        return has;
    }

    // one frame of the strip (0..7)
    public static BufferedImage frame(PetSpecies s, int i) {
        return cached("a" + s.name() + "_" + i, k -> {
            BufferedImage strip = cached("A" + s.name(), k2 -> file("Pets/" + s.name() + "_anim.png", RES * 12));
            int n = Math.max(1, strip.getWidth() / RES), f = Math.max(0, Math.min(n - 1, i));
            return strip.getSubimage(f * RES, 0, RES, Math.min(RES, strip.getHeight()));
        });
    }

    // the pet firing its beam, or null when the sheet had none (then the battle draws one in code)
    public static BufferedImage beam(PetSpecies s) {
        if (res("Pets/" + s.name() + "_beam.png") == null) return null;
        return cached("b" + s.name(), k -> file("Pets/" + s.name() + "_beam.png", RES));
    }

    // ---- DRAGON EGG effects, all at sprite resolution (the battle draws them 2x, like the pets, so every pixel matches)

    // the sheet's own ki ball (Resources/Pets/<NAME>_ki.png), or a pixel ball in the pet's ki colour
    public static BufferedImage kiBall(PetSpecies s) {
        return cached("k" + s.name(), k -> res("Pets/" + s.name() + "_ki.png") != null
                ? file("Pets/" + s.name() + "_ki.png", 16) : pixelBall(kiColor(s), 6));
    }

    // a round ki ball: dark rim, ki colour, white core. r = radius in sprite pixels
    public static BufferedImage pixelBall(Color ki, int r) {
        return cached("o" + ki.getRGB() + "_" + r, k -> {
            int d = r * 2 + 1;
            BufferedImage im = new BufferedImage(d, d, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = im.createGraphics();
            g.setColor(ki.darker()); g.fillOval(0, 0, d, d);
            g.setColor(ki); g.fillOval(1, 1, d - 2, d - 2);
            g.setColor(mix(ki, Color.WHITE, 0.6f)); g.fillOval(r / 2, r / 2, d - r, d - r);
            g.setColor(Color.WHITE); g.fillOval(r - r / 3, r - r / 3, r / 3 * 2 + 1, r / 3 * 2 + 1);
            g.dispose();
            return im;
        });
    }

    private static Color mix(Color a, Color b, float t) {
        return new Color(Math.round(a.getRed() + (b.getRed() - a.getRed()) * t), Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    // where the hand is in the ki blast pose (its frontmost pixel), in frame pixels: ki balls and code beams start there
    public static int[] handPoint(PetSpecies s) {
        BufferedImage f = frame(s, F_BLAST);
        int bx = RES / 2, by = RES / 2;
        for (int y = 12; y < RES - 8; y++)
            for (int x = RES - 1; x > bx; x--)
                if ((f.getRGB(x, y) >>> 24) > 0) { bx = x; by = y; break; }
        return new int[]{ bx, by };
    }

    // the beam frame's first BEAM_HEAD columns are the fighter; the rest is the beam
    public static final int BEAM_HEAD = 36;

    // the fighter firing (the left part of the beam frame), or null when the sheet has no beam
    public static BufferedImage beamFighter(PetSpecies s) {
        BufferedImage b = beam(s);
        if (b == null) return null;
        return cached("bf" + s.name(), k -> b.getSubimage(0, 0, Math.min(BEAM_HEAD, b.getWidth()), b.getHeight()));
    }

    // the row (in the beam picture) the beam runs along: its hands
    public static int beamMidY(PetSpecies s) {
        BufferedImage b = beam(s);
        if (b == null) return CODE_BEAM_H / 2;
        int col = BEAM_HEAD + beamStart(b) + 2, top = -1, bottom = -1;
        for (int y = 0; y < b.getHeight(); y++) if ((b.getRGB(Math.min(col, b.getWidth() - 1), y) >>> 24) > 0) { if (top < 0) top = y; bottom = y; }
        return top < 0 ? b.getHeight() / 2 : (top + bottom) / 2;
    }

    private static final int CODE_BEAM_H = 21;
    private static int beamTip(BufferedImage b) { int w = b.getWidth() - BEAM_HEAD; return w > 140 ? 48 : Math.min(18, w / 3); }
    private static int beamStart(BufferedImage b) { int w = b.getWidth() - BEAM_HEAD; return w > 140 ? 50 : Math.min(14, w / 3); }

    // the beam alone (no fighter), len sprite pixels long: the sheet's start, one slice of its middle repeated, its head.
    // Pets whose sheet has no beam (Goku Black) get one drawn in pixels in their ki colour.
    public static BufferedImage beamBody(PetSpecies s, int len) {
        BufferedImage b = beam(s);
        if (b == null) {
            len = Math.max(len, 24);
            Color ki = kiColor(s);
            BufferedImage im = new BufferedImage(len, CODE_BEAM_H, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = im.createGraphics();
            int body = len - 10;
            g.setColor(ki.darker()); g.fillRect(0, 4, body, 13);
            g.setColor(ki); g.fillRect(0, 5, body, 11);
            g.setColor(mix(ki, Color.WHITE, 0.6f)); g.fillRect(0, 7, body, 7);
            g.setColor(Color.WHITE); g.fillRect(0, 9, body, 3);
            g.drawImage(pixelBall(ki, 10), len - 21, 0, null);
            g.dispose();
            return im;
        }
        int start = beamStart(b), tip = beamTip(b), w = b.getWidth() - BEAM_HEAD;
        int mid = BEAM_HEAD + start + (w - tip - start) / 2;   // the slice that repeats
        len = Math.max(len, start + tip);
        BufferedImage im = new BufferedImage(len, b.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        g.drawImage(b, 0, 0, start, b.getHeight(), BEAM_HEAD, 0, BEAM_HEAD + start, b.getHeight(), null);
        for (int x = start; x < len - tip; x += 2) g.drawImage(b, x, 0, x + 2, b.getHeight(), mid, 0, mid + 2, b.getHeight(), null);
        g.drawImage(b, len - tip, 0, len, b.getHeight(), b.getWidth() - tip, 0, b.getWidth(), b.getHeight(), null);
        g.dispose();
        return im;
    }

    // a flickering aura in pixels (pets whose sheet has none, e.g. Goku Black), 64 x 64, behind the pet
    public static BufferedImage codeAura(PetSpecies s, int t) {
        Color ki = kiColor(s);
        BufferedImage im = new BufferedImage(RES, RES, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        for (int layer = 0; layer < 2; layer++) {
            g.setColor(layer == 0 ? new Color(ki.getRed(), ki.getGreen(), ki.getBlue(), 150) : new Color(255, 255, 255, 110));
            int half = layer == 0 ? 26 : 18, tall = layer == 0 ? 58 : 46;
            for (int x = 32 - half; x < 32 + half; x += 2) {
                double u = (x + 1 - 32) / (double) half;
                double dome = Math.sqrt(Math.max(0, 1 - u * u));                       // a rounded flame, tallest in the middle
                int spike = ((x / 2 + t / 3) % 3 == 0) ? 6 : ((x / 2 + t / 3) % 3 == 1 ? 2 : 0);   // flame tips that crawl upward
                int h = (int) (dome * (tall - 10) + 10 + spike + Math.sin(x * 0.9 + t * 0.5) * 2);
                if (h > 0) g.fillRect(x, 62 - h, 2, h);
            }
        }
        g.dispose();
        return im;
    }

    // does the sheet have real power-up aura frames?
    public static boolean hasAura(PetSpecies s) {
        BufferedImage f = frame(s, F_AURA);
        for (int y = 0; y < f.getHeight(); y += 2) for (int x = 0; x < f.getWidth(); x += 2) if ((f.getRGB(x, y) >>> 24) > 0) return true;
        return false;
    }

    // any picture in solid white (the hit flash), kept
    private static final Map<BufferedImage, BufferedImage> WHITE = new java.util.IdentityHashMap<>();
    public static BufferedImage flashOf(BufferedImage src) {
        BufferedImage done = WHITE.get(src);
        if (done == null) { done = tint(src, Color.WHITE); WHITE.put(src, done); }
        return done;
    }

    // the colour of a DRAGON EGG pet's ki (the code-drawn ki ball, and the aura and beam of pets whose sheet has none)
    public static Color kiColor(PetSpecies s) {
        switch (s) {
            case GOKU_BLACK: return new Color(236, 80, 170);
            case VEGETA: case FRIEZA: return new Color(190, 110, 255);
            case FAT_BUU: case SUPER_BUU: case SUPER_BUU_GOTENKS: case SUPER_BUU_GOHAN: case KID_BUU: return new Color(255, 120, 190);
            case PICCOLO: return new Color(255, 230, 120);
            default: return new Color(120, 190, 255);
        }
    }

    // an egg of a world. crack 0..3 (how far it has hatched)
    public static BufferedImage egg(int world, int crack) {
        return cached("e" + world + "_" + crack, k -> paintEgg(world, crack));
    }

    // ================================================================= picture files

    // finds Resources/<path> on the classpath (null if missing)
    private static java.net.URL res(String path) { return PetArt.class.getClassLoader().getResource(Config.RESOURCES_PATH + path); }

    // loads Resources/<path>; a missing file becomes a "?" card so the game keeps running
    private static BufferedImage file(String path, int size) {
        try {
            BufferedImage raw = javax.imageio.ImageIO.read(res(path));
            BufferedImage im = new BufferedImage(raw.getWidth(), raw.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = im.createGraphics();
            g.drawImage(raw, 0, 0, null);
            g.dispose();
            return im;
        } catch (Exception e) {
            System.out.println("PETS: missing picture " + Config.RESOURCES_PATH + path);
            BufferedImage im = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = im.createGraphics();
            g.setColor(new Color(60, 50, 56));
            g.fillRect(size / 6, size / 6, size * 2 / 3, size * 2 / 3);
            g.setColor(new Color(230, 190, 60));
            g.drawString("?", size / 2 - 3, size / 2 + 4);
            g.dispose();
            return im;
        }
    }

    // the smallest box around the visible pixels
    private static java.awt.Rectangle bounds(BufferedImage im) {
        int x0 = im.getWidth(), y0 = im.getHeight(), x1 = -1, y1 = -1;
        for (int y = 0; y < im.getHeight(); y++)
            for (int x = 0; x < im.getWidth(); x++)
                if ((im.getRGB(x, y) >>> 24) > 0) { x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y); }
        if (x1 < 0) return new java.awt.Rectangle(0, 0, im.getWidth(), im.getHeight());
        return new java.awt.Rectangle(x0, y0, x1 - x0 + 1, y1 - y0 + 1);
    }

    // the idle bob: the whole pet rises one pixel (frame 1), then settles back (frame 0)
    private static BufferedImage breathe(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = out.createGraphics();
        g.drawImage(src, 0, -1, null);
        g.dispose();
        return out;
    }

    private static BufferedImage tint(BufferedImage src, Color c) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        int rgb = c.getRGB() & 0xFFFFFF;
        for (int y = 0; y < src.getHeight(); y++)
            for (int x = 0; x < src.getWidth(); x++) {
                int a = src.getRGB(x, y) >>> 24;
                if (a > 0) out.setRGB(x, y, (a << 24) | rgb);
            }
        return out;
    }

    // ================================================================= the painter

    // the surface pattern painted into a part's shading
    enum Tex { NONE, FUR, SCALE, FEATHER, METAL, WOOD, STRAW, CLOTH }

    private static final class Part {
        final boolean[] mask;
        final Color[] ramp;   // shadow, base, light, highlight, deep shadow
        final Tex tex;
        int x0 = 9999, y0 = 9999, x1 = -1, y1 = -1;
        Part(int n, Color[] ramp, Tex tex) { mask = new boolean[n]; this.ramp = ramp; this.tex = tex; }
    }

    // The egg painter: shapes on a 64 x 64 grid, each shaded with a 5-colour ramp and outlined.
    private static final class Canvas {
        static final int K = 1;
        final int S;            // fine pixels across
        final int[] top;        // the part seen at each fine pixel (-1 = none)
        final int[] over;       // detail pixels (ARGB, 0 = none)
        final boolean[] glow;   // glowing detail pixels
        final List<Part> parts = new ArrayList<>();
        Tex tex = Tex.NONE;     // the pattern for parts added from now on

        Canvas(int grid) {
            S = grid * K;
            top = new int[S * S];
            over = new int[S * S];
            glow = new boolean[S * S];
            java.util.Arrays.fill(top, -1);
        }

        Part add(Shape sh, Color[] ramp) { return add(sh, ramp, tex); }

        Part add(Shape grid, Color[] ramp, Tex t) {
            Shape sh = AffineTransform.getScaleInstance(K, K).createTransformedShape(grid);
            Part p = new Part(S * S, ramp.length >= 5 ? ramp : ramp(ramp[1]), t);
            int id = parts.size();
            parts.add(p);
            java.awt.Rectangle b = sh.getBounds();
            for (int y = Math.max(0, b.y - 1); y < Math.min(S, b.y + b.height + 1); y++)
                for (int x = Math.max(0, b.x - 1); x < Math.min(S, b.x + b.width + 1); x++)
                    if (sh.contains(x + 0.5, y + 0.5)) {
                        int i = y * S + x;
                        p.mask[i] = true;
                        top[i] = id;
                        over[i] = 0;   // a part drawn later covers earlier details
                        glow[i] = false;
                        p.x0 = Math.min(p.x0, x); p.y0 = Math.min(p.y0, y); p.x1 = Math.max(p.x1, x); p.y1 = Math.max(p.y1, y);
                    }
            return p;
        }

        Part stroke(Shape path, float width, Color[] ramp) {
            return add(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(path), ramp);
        }

        // ---- details, in grid units (one grid pixel = K x K fine pixels)
        void px(int x, int y, Color c) { block(x, y, c, false, false); }

        void glowPx(int x, int y, Color c) { block(x, y, c, true, false); }

        // a detail only where a part is already drawn (markings stay on the body)
        void onPx(int x, int y, Color c) { block(x, y, c, false, true); }

        boolean has(int x, int y) { return x >= 0 && y >= 0 && x * K < S && y * K < S && top[(y * K + K / 2) * S + x * K + K / 2] >= 0; }

        private void block(int x, int y, Color c, boolean g, boolean onlyOnBody) {
            for (int dy = 0; dy < K; dy++)
                for (int dx = 0; dx < K; dx++) {
                    int fx = x * K + dx, fy = y * K + dy;
                    if (fx < 0 || fy < 0 || fx >= S || fy >= S) continue;
                    if (onlyOnBody && top[fy * S + fx] < 0) continue;
                    over[fy * S + fx] = c.getRGB();
                    glow[fy * S + fx] = g;
                }
        }

        // one fine pixel (a glint in an eye, a whisker end)
        void fine(int fx, int fy, Color c) {
            if (fx < 0 || fy < 0 || fx >= S || fy >= S) return;
            over[fy * S + fx] = c.getRGB();
            glow[fy * S + fx] = false;
        }

        // a thin line (one fine pixel wide) between two grid points
        void line(int x0, int y0, int x1, int y1, Color c, boolean glowing, boolean onlyOnBody) {
            int a = x0 * K + K / 2, b = y0 * K + K / 2, e = x1 * K + K / 2, f = y1 * K + K / 2;
            int dx = Math.abs(e - a), dy = -Math.abs(f - b), sx = a < e ? 1 : -1, sy = b < f ? 1 : -1, err = dx + dy;
            while (true) {
                if (a >= 0 && b >= 0 && a < S && b < S && (!onlyOnBody || top[b * S + a] >= 0)) {
                    over[b * S + a] = c.getRGB();
                    glow[b * S + a] = glowing;
                }
                if (a == e && b == f) break;
                int e2 = 2 * err;
                if (e2 >= dy) { err += dy; a += sx; }
                if (e2 <= dx) { err += dx; b += sy; }
            }
        }

        boolean in(Part p, int x, int y) { return x >= 0 && y >= 0 && x < S && y < S && p.mask[y * S + x]; }

        // how many steps from (x, y) in direction (dx, dy) until leaving the part (up to max + 1)
        int dist(Part p, int x, int y, int dx, int dy, int max) {
            for (int k = 1; k <= max; k++) if (!in(p, x + dx * k, y + dy * k)) return k;
            return max + 1;
        }

        // ---- shading
        // tones: 4 = deep shadow, 0 = shadow, 1 = base, 2 = light, 3 = highlight (indexes into the ramp)
        private int tone(Part p, int id, int x, int y) {
            int h = Math.max(1, p.y1 - p.y0), w = Math.max(1, p.x1 - p.x0);
            int deep = Math.max(3, Math.min(w, h) / 7);
            int tl = dist(p, x, y, -1, -1, 8), up = dist(p, x, y, 0, -1, 8), lf = dist(p, x, y, -1, 0, 8);
            int br = dist(p, x, y, 1, 1, 16), dn = dist(p, x, y, 0, 1, 16), rt = dist(p, x, y, 1, 0, 16);
            float fy = (y - p.y0) / (float) h, fx = (x - p.x0) / (float) w;
            int t;
            int shadowD = Math.min(br, Math.min(dn, fy > 0.35f ? rt : 99));
            if (shadowD <= 1) t = 4;
            else if (shadowD <= deep) t = 0;
            else if (shadowD == deep + 1 && ((x + y) & 1) == 0) t = 0;   // a dithered edge between shadow and base
            else if (tl <= 1 || up <= 1) t = 2;
            else if ((up <= 3 || tl <= 3 || lf <= 2) && fx < 0.55f && fy < 0.55f) t = 2;
            else t = 1;
            if (t == 2 && fx < 0.42f && fy < 0.42f && (up <= 2 || tl <= 2) && h > 10) t = 3;   // the shine
            // the surface pattern
            switch (p.tex) {
                case FUR: {   // short strands
                    boolean strand = ((x + (y >> 1) * 3) % 9 == 0) && ((y % 6) < 3);
                    if (strand && t == 1) t = fy > 0.5f ? 0 : 2;
                    else if (strand && t == 2) t = 1;
                    break;
                }
                case SCALE: {   // rows of little arcs
                    int row = y / 5, u = (x + (row % 2) * 3) % 6, v = y % 5;
                    if (v == 4 && u >= 1 && u <= 4 && (t == 1 || t == 2)) t = 0;
                    else if (v == 1 && u == 2 && t == 1) t = 2;
                    break;
                }
                case FEATHER: {   // overlapping chevrons
                    int v = (y + Math.abs((x % 10) - 5)) % 7;
                    if (v == 0 && (t == 1 || t == 2)) t = 0;
                    break;
                }
                case METAL: {   // a diagonal glint and rivet-like specks
                    int d = Math.floorMod(x - y, 23);
                    if ((d == 0 || d == 1) && t == 1 && fy < 0.7f) t = 2;
                    break;
                }
                case WOOD: {   // grain
                    if (Math.floorMod(y + (x / 11) % 2, 4) == 0 && t == 1) t = 0;
                    break;
                }
                case STRAW: {   // weave
                    if (((x + y) % 4 == 0 || Math.floorMod(x - y, 4) == 0) && t == 1) t = 0;
                    break;
                }
                case CLOTH: {   // a loose weave
                    if (((x * 3 + y * 5) % 9 == 0) && t == 1) t = 0;
                    break;
                }
                default: break;
            }
            // a dark line where a part in front sits over this one, and a soft shadow next to it
            for (int[] d : N4) {
                int nx = x + d[0], ny = y + d[1];
                if (nx < 0 || ny < 0 || nx >= S || ny >= S) continue;
                int q = top[ny * S + nx];
                if (q > id && !p.mask[ny * S + nx]) return -1;
            }
            for (int[] d : N4) {
                int nx = x + d[0] * 2, ny = y + d[1] * 2;
                if (nx < 0 || ny < 0 || nx >= S || ny >= S) continue;
                int q = top[ny * S + nx];
                if (q > id && !p.mask[ny * S + nx] && (t == 1 || t == 2 || t == 3)) { t = 0; break; }
            }
            return t;
        }

        BufferedImage render() {
            int[] col = new int[S * S];
            int[] owner = new int[S * S];   // which part's ramp tints the outline next to it
            java.util.Arrays.fill(owner, -1);
            for (int y = 0; y < S; y++)
                for (int x = 0; x < S; x++) {
                    int i = y * S + x, id = top[i];
                    if (id < 0) continue;
                    Part p = parts.get(id);
                    int t = tone(p, id, x, y);
                    Color c = t < 0 ? mix(p.ramp[4], Color.BLACK, 0.3) : p.ramp[t];
                    col[i] = c.getRGB();
                    owner[i] = id;
                }
            // details on top
            for (int i = 0; i < S * S; i++) if (over[i] != 0) { col[i] = over[i]; if (top[i] < 0) owner[i] = -1; }
            // the outline: dark, tinted by the part it surrounds
            int[] out = col.clone();
            for (int y = 0; y < S; y++)
                for (int x = 0; x < S; x++) {
                    int i = y * S + x;
                    if (col[i] != 0) continue;
                    for (int[] d : N4) {
                        int nx = x + d[0], ny = y + d[1];
                        if (nx < 0 || ny < 0 || nx >= S || ny >= S) continue;
                        int j = ny * S + nx;
                        if (col[j] == 0) continue;
                        boolean loose = owner[j] < 0;   // a detail pixel floating off the body
                        if (loose && glow[j]) break;    // glowing specks get a halo instead
                        Color base = loose ? new Color(col[j]) : parts.get(owner[j]).ramp[4];
                        out[i] = mix(base, OUTLINE, loose ? 0.55 : 0.75).getRGB();
                        break;
                    }
                }
            // a soft halo around glowing pixels (only on empty pixels)
            for (int y = 0; y < S; y++)
                for (int x = 0; x < S; x++) {
                    int i = y * S + x;
                    if (!glow[i]) continue;
                    Color g = new Color(over[i]);
                    for (int dy = -4; dy <= 4; dy++)
                        for (int dx = -4; dx <= 4; dx++) {
                            int nx = x + dx, ny = y + dy;
                            if (nx < 0 || ny < 0 || nx >= S || ny >= S) continue;
                            int j = ny * S + nx;
                            int dd = Math.abs(dx) + Math.abs(dy);
                            if (dd > 5) continue;
                            int a = dd <= 2 ? 110 : dd <= 4 ? 60 : 28;
                            int cur = out[j] >>> 24;
                            if (cur >= a) continue;
                            if (cur == 0) out[j] = new Color(g.getRed(), g.getGreen(), g.getBlue(), a).getRGB();
                        }
                }
            BufferedImage im = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
            im.setRGB(0, 0, S, S, out, 0, S);
            return im;
        }
    }

    private static final int[][] N4 = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
    private static final Color OUTLINE = new Color(14, 10, 16);

    // ================================================================= colours

    static Color mix(Color a, Color b, double t) {
        return new Color(clamp(a.getRed() + (b.getRed() - a.getRed()) * t), clamp(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                clamp(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    private static int clamp(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }

    // a 4-colour ramp from a base colour: the shadow leans cool, the lights lean warm (like hand-picked pixel art palettes)
    static Color[] ramp(Color base) {
        Color shadow = mix(mix(base, Color.BLACK, 0.32), new Color(46, 30, 84), 0.16);
        Color deep = mix(mix(base, Color.BLACK, 0.58), new Color(40, 24, 72), 0.26);
        Color light = mix(base, new Color(255, 246, 214), 0.2);
        Color high = mix(base, new Color(255, 252, 236), 0.48);
        return new Color[]{ shadow, base, light, high, deep };
    }

    static Color[] ramp(int r, int g, int b) { return ramp(new Color(r, g, b)); }

    static Color darker(Color c) { return mix(c, Color.BLACK, 0.35); }

    static Color lighter(Color c) { return mix(c, Color.WHITE, 0.3); }

    // ================================================================= shapes

    private static Shape ell(double x, double y, double w, double h) { return new Ellipse2D.Double(x, y, w, h); }

    private static Shape rr(double x, double y, double w, double h, double r) { return new RoundRectangle2D.Double(x, y, w, h, r, r); }

    private static Shape rect(double x, double y, double w, double h) { return new Rectangle2D.Double(x, y, w, h); }

    // a five-pointed star
    private static Shape star(double cx, double cy, double r) {
        double[] xy = new double[20];
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5, rr = i % 2 == 0 ? r : r * 0.45;
            xy[i * 2] = cx + Math.cos(a) * rr; xy[i * 2 + 1] = cy + Math.sin(a) * rr;
        }
        return poly(xy);
    }

    private static Shape poly(double... xy) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
        p.closePath();
        return p;
    }

    // a smooth curve through points (for tails, plumes, horns): start, then (control, end) pairs
    private static Shape curve(double... xy) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i + 3 < xy.length; i += 4) p.quadTo(xy[i], xy[i + 1], xy[i + 2], xy[i + 3]);
        return p;
    }

    private static Shape mirror(Shape s, double cx) {
        AffineTransform t = new AffineTransform();
        t.translate(cx * 2, 0);
        t.scale(-1, 1);
        return t.createTransformedShape(s);
    }

    private static Shape rot(Shape s, double deg, double cx, double cy) {
        return AffineTransform.getRotateInstance(Math.toRadians(deg), cx, cy).createTransformedShape(s);
    }

    private static Shape clip(Shape a, Shape b) {
        Area r = new Area(a);
        r.intersect(new Area(b));
        return r;
    }

    // ================================================================= eggs

    private static BufferedImage paintEgg(int world, int crack) {
        Canvas c = new Canvas(RES);
        Color shell, spot, crk;
        switch (world) {
            case 1: shell = new Color(150, 142, 134); spot = new Color(232, 116, 44); crk = new Color(255, 170, 60); break;   // ash, embers
            case 2: shell = new Color(150, 192, 118); spot = new Color(86, 128, 64); crk = new Color(210, 255, 160); break;   // moss
            case 3: shell = new Color(232, 214, 160); spot = new Color(190, 140, 60); crk = new Color(255, 236, 140); break;  // lantern gold
            case 5: shell = new Color(248, 150, 36); spot = new Color(214, 36, 30); crk = new Color(255, 236, 150); break;    // dragon orange
            default: shell = new Color(44, 36, 46); spot = new Color(220, 50, 40); crk = new Color(255, 110, 40); break;     // hollow black
        }
        c.add(ell(16, 8, 32, 50), ramp(shell));
        Random r = new Random(world * 101L);
        for (int k = 0; k < (world == 5 ? 0 : 7); k++) {   // spots (the DRAGON EGG has stars instead)
            int x = 20 + r.nextInt(22), y = 14 + r.nextInt(38), sz = 2 + r.nextInt(3);
            c.add(ell(x, y, sz + 1, sz), ramp(spot));
        }
        if (world == 1) for (int k = 0; k < 4; k++) c.glowPx(20 + r.nextInt(24), 20 + r.nextInt(30), crk);
        if (world == 4) { c.line(26, 20, 30, 30, crk, true, true); c.line(30, 30, 28, 40, crk, true, true); c.line(38, 16, 36, 26, crk, true, true); }
        if (world == 5) {   // four red stars and a shine, like a dragon ball
            c.add(star(27, 26, 4.5), ramp(spot)); c.add(star(37, 28, 4.5), ramp(spot));
            c.add(star(28, 37, 4.5), ramp(spot)); c.add(star(38, 39, 4.5), ramp(spot));
            c.add(ell(22, 14, 6, 9), ramp(new Color(255, 214, 140)));
            c.glowPx(24, 16, crk);
        }
        if (world == 3) for (int k = 0; k < 5; k++) c.glowPx(20 + r.nextInt(24), 16 + r.nextInt(36), new Color(255, 240, 170));
        // cracks as it hatches
        if (crack >= 1) { c.line(30, 14, 33, 20, OUTLINE, false, true); c.line(33, 20, 30, 25, OUTLINE, false, true); }
        if (crack >= 2) { c.line(30, 25, 36, 29, OUTLINE, false, true); c.line(36, 29, 42, 26, OUTLINE, false, true); c.line(30, 25, 24, 29, OUTLINE, false, true); }
        if (crack >= 3) {
            c.line(42, 26, 46, 31, OUTLINE, false, true); c.line(24, 29, 19, 33, OUTLINE, false, true);
            c.line(31, 21, 32, 24, crk, true, true); c.line(34, 28, 38, 28, crk, true, true); c.line(26, 28, 23, 30, crk, true, true);
        }
        return c.render();
    }

    // ================================================================= helpers

    private static final Map<BufferedImage, BufferedImage> HALF = new java.util.IdentityHashMap<>();

    // the sprite at half size, crisp (each 2 x 2 block becomes one pixel of its average colour). Menus use this instead of
    // a blurry scale when they draw a sprite smaller than it was painted.
    public static BufferedImage half(BufferedImage src) {
        BufferedImage done = HALF.get(src);
        if (done != null) return done;
        int w = src.getWidth() / 2, h = src.getHeight() / 2;
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int n = 0, r = 0, g = 0, b = 0, a = 0;
                for (int dy = 0; dy < 2; dy++)
                    for (int dx = 0; dx < 2; dx++) {
                        int p = src.getRGB(x * 2 + dx, y * 2 + dy), al = p >>> 24;
                        a += al;
                        if (al > 128) { n++; r += (p >> 16) & 255; g += (p >> 8) & 255; b += p & 255; }
                    }
                if (n >= 2) out.setRGB(x, y, new Color(r / n, g / n, b / n).getRGB());
                else if (n == 1) out.setRGB(x, y, new Color(r, g, b, 200).getRGB());
                else if (a > 0) {
                    int p = src.getRGB(x * 2, y * 2);
                    out.setRGB(x, y, (p & 0xFFFFFF) | ((a / 4) << 24));
                }
            }
        HALF.put(src, out);
        return out;
    }

    private static BufferedImage shadow(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        int fill = new Color(62, 56, 60).getRGB();   // a dim shape you can still make out
        for (int y = 0; y < src.getHeight(); y++)
            for (int x = 0; x < src.getWidth(); x++)
                if ((src.getRGB(x, y) >>> 24) > 120) out.setRGB(x, y, fill);
        return out;
    }
}