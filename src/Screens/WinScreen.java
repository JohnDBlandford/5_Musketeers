package Screens;

import Engine.*;
import Game.PlayTest;
import SpriteFont.MonoSpriteFont;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;

// VICTORY: the screen after Dabbah falls (the game fades to black first, see PlayLevelScreen "VICTORY").
// It fades in from black with a flash of white into a bright morning: the sun rising behind what is left of Dabbah, a heap
// of its bones on a green hill (the great horned skull, the ribs, the spine, the wing bones, the knight's sword planted on
// top), light motes drifting up, and VICTORY in gold. Drawn in code as pixel art (every pixel is PX x PX on screen).
// SPACE goes back into the game (the world after Dabbah, to keep exploring), ESC goes back to the title screen.
public class WinScreen extends Screen {
    private static final int PX = 3;                 // screen pixels per art pixel
    private static final int FADE_IN = 40, FLASH_END = 100, KEYS_AT = 120;

    // bone, from the outline to the highlight
    private static final Color OUT = new Color(58, 40, 30), SH = new Color(170, 152, 120), MID = new Color(206, 192, 160),
            BASE = new Color(234, 224, 196), HI = new Color(255, 250, 234), HOLE = new Color(44, 26, 22);
    private static final Color GOLD = new Color(255, 204, 64), GOLD_DARK = new Color(122, 64, 12);
    private static final int[][] BAYER = { { 0, 8, 2, 10 }, { 12, 4, 14, 6 }, { 3, 11, 1, 9 }, { 15, 7, 13, 5 } };

    protected KeyLocker keyLocker = new KeyLocker();
    protected PlayLevelScreen playLevelScreen;
    private MonoSpriteFont font;
    private int t, lw, lh, builtW = -1, builtH = -1;
    private BufferedImage scene, rays;

    public WinScreen(PlayLevelScreen playLevelScreen) {
        this.playLevelScreen = playLevelScreen;
        initialize();
    }

    @Override
    public void initialize() {
        t = 0;
        if (font == null) font = new MonoSpriteFont();
        keyLocker.lockKey(Key.SPACE);
        keyLocker.lockKey(Key.ESC);
    }

    @Override
    public void update() {
        t++;
        if (Keyboard.isKeyUp(Key.SPACE)) keyLocker.unlockKey(Key.SPACE);
        if (Keyboard.isKeyUp(Key.ESC)) keyLocker.unlockKey(Key.ESC);
        if (t < KEYS_AT) return;   // let the moment land first
        // if space is pressed, go back into the game. if escape is pressed, go back to main menu
        if (Keyboard.isKeyDown(Key.SPACE) && !keyLocker.isKeyLocked(Key.SPACE)) {
            playLevelScreen.returnToGame();
        } else if (Keyboard.isKeyDown(Key.ESC) && !keyLocker.isKeyLocked(Key.ESC)) {
            playLevelScreen.goBackToMenu();
        }
    }

    // ================================================================= drawing

    public void draw(GraphicsHandler gh) {
        int W = ScreenManager.getScreenWidth(), H = ScreenManager.getScreenHeight();
        if (W != builtW || H != builtH) build(W, H);
        Graphics2D g = gh.getGraphics();
        Object hint = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        drawRays();
        g.drawImage(scene, 0, 0, lw * PX, lh * PX, null);
        g.drawImage(rays, 0, 0, lw * PX, lh * PX, null);
        drawMotes(gh, W, H);
        drawText(gh, W, H);

        // the fade in from black, then a flash of white light that settles into the morning
        if (t < FADE_IN) gh.drawFilledRectangle(0, 0, W, H, new Color(0, 0, 0, 255 - 255 * t / FADE_IN));
        else if (t < FLASH_END) gh.drawFilledRectangle(0, 0, W, H, new Color(255, 252, 240, 230 * (FLASH_END - t) / (FLASH_END - FADE_IN)));
        if (hint != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, hint);
    }

    // VICTORY in gold, what fell under it, and the keys
    private void drawText(GraphicsHandler gh, int W, int H) {
        String title = "VICTORY";
        int scale = 1;
        while (font.getTextWidth(title, scale + 1, (scale + 1) * 2) <= W * 0.6) scale++;
        int tr = scale * 2, x = (W - font.getTextWidth(title, scale, tr)) / 2, y = (int) (H * 0.07);
        int bob = (int) Math.round(Math.sin(t * 0.05) * scale * 0.5);
        int sh = Math.max(2, scale / 2);
        font.draw(gh, title, x + sh, y + sh + bob, scale, tr, GOLD_DARK);
        font.draw(gh, title, x, y + bob, scale, tr, (t / 8) % 12 == 0 ? new Color(255, 244, 190) : GOLD);   // a glint now and then

        int s2 = Math.max(2, scale / 3);
        String sub = PlayTest.ON ? "PLAY TEST COMPLETE" : "DABBAH HAS FALLEN";
        int sx = (W - font.getTextWidth(sub, s2, s2)) / 2, sy = y + font.getCapHeight(scale) + scale * 4;
        font.draw(gh, sub, sx + 1, sy + 1, s2, s2, new Color(120, 70, 30));
        font.draw(gh, sub, sx, sy, s2, s2, new Color(90, 50, 20));

        if (t >= KEYS_AT && (t / 30) % 2 == 0) {
            String keys = "SPACE: RETURN TO THE GAME     ESC: MAIN MENU";
            int s3 = Math.max(1, s2 - 1);
            int kx = (W - font.getTextWidth(keys, s3, s3)) / 2, ky = H - font.getCapHeight(s3) - 16;
            gh.drawFilledRectangle(kx - 10, ky - 8, font.getTextWidth(keys, s3, s3) + 20, font.getCapHeight(s3) + 16, new Color(40, 30, 20, 150));
            font.draw(gh, keys, kx, ky, s3, s3, new Color(255, 246, 220));
        }
    }

    // light motes rising off the bones
    private void drawMotes(GraphicsHandler gh, int W, int H) {
        for (int i = 0; i < 40; i++) {
            float speed = 0.25f + (i % 5) * 0.08f;
            float y = H - ((t * speed + i * 61) % (H * 0.9f));
            float x = W * (0.25f + 0.5f * ((i * 37) % 100) / 100f) + (float) Math.sin(t * 0.02 + i) * 14;
            int a = (int) (200 * Math.min(1f, (H - y) / (H * 0.3f)) * Math.max(0f, (y - H * 0.1f) / (H * 0.5f)));
            if (a <= 0) continue;
            gh.drawFilledRectangle(((int) x / PX) * PX, ((int) y / PX) * PX, PX * (i % 3 == 0 ? 2 : 1), PX * (i % 3 == 0 ? 2 : 1),
                    new Color(255, i % 2 == 0 ? 250 : 220, i % 2 == 0 ? 220 : 140, Math.min(255, a)));
        }
    }

    // slow sunbeams fanning out from behind the bones (redrawn every frame on their own layer)
    private void drawRays() {
        int[] px = ((java.awt.image.DataBufferInt) rays.getRaster().getDataBuffer()).getData();
        java.util.Arrays.fill(px, 0);
        float cx = lw / 2f, cy = lh * 0.56f;
        float spin = t * 0.0025f;
        for (int y = 0; y < (int) (lh * 0.66f); y++) for (int x = 0; x < lw; x++) {
            double a = Math.atan2(y - cy, x - cx) + spin;
            double band = Math.sin(a * 9);
            if (band < 0.55) continue;
            float d = (float) Math.hypot(x - cx, y - cy) / (lh * 0.9f);
            int alpha = (int) (90 * (1 - Math.min(1f, d)) * (band - 0.55) / 0.45);
            if (alpha > BAYER[y & 3][x & 3] * 4) px[y * lw + x] = (Math.min(255, alpha + 40) << 24) | 0xFFF6D0;
        }
    }

    // ================================================================= the still picture (built once per window size)

    private void build(int W, int H) {
        builtW = W;
        builtH = H;
        lw = (W + PX - 1) / PX;
        lh = (H + PX - 1) / PX;
        scene = new BufferedImage(lw, lh, BufferedImage.TYPE_INT_ARGB);
        rays = new BufferedImage(lw, lh, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scene.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        // the morning sky: pale gold at the top, warm toward the horizon, dithered between the tones
        Color[] sky = { new Color(255, 251, 236), new Color(255, 242, 206), new Color(255, 228, 172), new Color(255, 210, 140) };
        int horizon = (int) (lh * 0.66);
        dither(scene, 0, horizon, sky);
        for (int y = horizon; y < lh; y++) for (int x = 0; x < lw; x++) scene.setRGB(x, y, sky[sky.length - 1].getRGB());
        // the sun, just risen behind the pile
        int sx = lw / 2, sy = (int) (lh * 0.56), sr = (int) (lh * 0.2);
        for (int r = sr + 6; r >= 0; r--) {
            Color c = r > sr + 3 ? new Color(255, 236, 180) : r > sr ? new Color(255, 244, 205) : r > sr * 0.7 ? new Color(255, 250, 228) : Color.WHITE;
            g.setColor(c);
            if (r > sr && ((r + sx) & 1) == 0) continue;   // a dithered halo
            g.fillOval(sx - r, sy - r, r * 2, r * 2);
        }
        // far hills, then the near hill the bones lie on
        Random rng = new Random(7);
        g.setColor(new Color(186, 214, 148));
        fillRidge(g, horizon - 6, 10, rng, horizon + 4);
        g.setColor(new Color(150, 192, 106));
        fillRidge(g, horizon + 2, 6, rng, lh);
        Color[] grass = { new Color(126, 178, 86), new Color(108, 160, 72), new Color(88, 140, 60) };
        BufferedImage ground = new BufferedImage(lw, lh, BufferedImage.TYPE_INT_ARGB);
        dither(ground, horizon + 8, lh, grass);
        for (int y = horizon + 8; y < lh; y++) for (int x = 0; x < lw; x++) scene.setRGB(x, y, ground.getRGB(x, y));
        // flowers and tufts
        for (int i = 0; i < 160; i++) {
            int x = rng.nextInt(lw), y = horizon + 10 + rng.nextInt(Math.max(1, lh - horizon - 10));
            int k = rng.nextInt(5);
            scene.setRGB(x, y, (k == 0 ? new Color(255, 255, 255) : k == 1 ? new Color(255, 214, 80) : k == 2 ? new Color(250, 150, 170)
                    : new Color(78, 128, 52)).getRGB());
            if (k >= 3 && y > 0) scene.setRGB(x, y - 1, new Color(96, 150, 62).getRGB());
        }

        drawPile(g, lw / 2, (int) (lh * 0.88), (int) (lw * 0.3));
        g.dispose();
    }

    // a vertical dithered fade through these colours over [y0, y1)
    private void dither(BufferedImage img, int y0, int y1, Color[] ramp) {
        for (int y = y0; y < y1 && y < img.getHeight(); y++) {
            float k = (y - y0) / (float) Math.max(1, y1 - y0 - 1) * (ramp.length - 1);
            int i = Math.min(ramp.length - 2, (int) k);
            float f = k - i;
            for (int x = 0; x < img.getWidth(); x++)
                img.setRGB(x, y, (f * 16 > BAYER[y & 3][x & 3] + 0.5f ? ramp[i + 1] : ramp[i]).getRGB());
        }
    }

    // a rolling line of hills, filled down to `bottom`
    private void fillRidge(Graphics2D g, int base, int amp, Random r, int bottom) {
        double p1 = r.nextDouble() * 6, p2 = r.nextDouble() * 6;
        for (int x = 0; x < lw; x++) {
            int top = base - (int) (amp * (0.6 * Math.sin(x * 0.03 + p1) + 0.4 * Math.sin(x * 0.071 + p2)));
            g.fillRect(x, top, 1, bottom - top);
        }
    }

    // ================================================================= the bones of Dabbah

    // the heap: a mound of small bones, the wing bones and the ribs rising out of it, the spine trailing off to the right,
    // the great skull in front, and the knight's sword driven into the top
    private void drawPile(Graphics2D g, int cx, int baseY, int halfW) {
        Random r = new Random(23);
        // its shadow on the grass
        g.setColor(new Color(70, 112, 50));
        g.fillOval(cx - halfW - 10, baseY - 5, (halfW + 10) * 2, 12);

        // the wing bones, long and broken, leaning out of the back of the heap
        for (int side = -1; side <= 1; side += 2) {
            int bx = cx + side * halfW / 3, by = baseY - halfW / 3;
            int ex = cx + side * (halfW * 3 / 4), ey = baseY - halfW + halfW / 6;
            bone(g, bx, by, ex, ey, 3, true);
            for (int f = 0; f < 3; f++)   // the finger bones that held the membrane, snapped short
                bone(g, ex, ey, ex + side * (5 + f * 6), ey + 8 + f * 7, 1, false);
        }
        // the ribs: great arcs standing up out of the heap
        for (int i = 0; i < 6; i++) {
            float k = i / 5f;
            int rx = cx - halfW / 2 + (int) (k * halfW * 0.9f);
            int h = (int) (halfW * (0.75f - Math.abs(k - 0.5f) * 0.5f));
            rib(g, rx, baseY - halfW / 4, h, i % 2 == 0 ? -1 : 1);
        }
        // the mound itself: a dome of bone, lit from the sun behind and above, darker toward its foot and its right side
        int domeH = (int) (halfW * 0.42f);
        for (int y = baseY - domeH - 2; y <= baseY + 6; y++) for (int x = cx - halfW - 2; x <= cx + halfW + 2; x++) {
            if (x < 0 || y < 0 || x >= lw || y >= lh) continue;
            float lump = 1 + 0.1f * (float) Math.sin(x * 0.35) + 0.07f * (float) Math.sin(x * 0.83 + 1);   // a lumpy, uneven top
            float dx = (x - cx) / (float) halfW, dy = (baseY - y) / (domeH * lump);
            float e = dx * dx + (y > baseY ? 0 : dy * dy);
            if (e > 1.06f) continue;
            Color c;
            if (e > 0.97f) c = OUT;   // its rim
            else {
                float light = (1 - dy) * 0.3f + (0.5f - dx * 0.5f) * 0.4f + dy * 0.6f;   // the top and the left catch the light
                light = Math.max(0, Math.min(1, light - 0.12f * (y > baseY - 4 ? 1 : 0)));
                int b = BAYER[y & 3][x & 3];
                c = light > 0.62f ? (b < 10 ? BASE : MID) : light > 0.45f ? (b < 8 ? MID : SH) : light > 0.3f ? (b < 6 ? SH : new Color(140, 120, 92)) : new Color(118, 98, 74);
            }
            scene.setRGB(x, y, c.getRGB());
        }
        // the mound: a heap of smaller bones on top of it, back rows first (and darker)
        for (int i = 0; i < 140; i++) {
            float row = i / 140f;
            int w = (int) (halfW * (1.05f - 0.35f * (1 - row)));
            int x = cx - w + r.nextInt(Math.max(1, w * 2));
            int y = baseY - (int) (halfW * 0.5f * (1 - row) * (1 - Math.pow((x - cx) / (double) halfW, 2))) + r.nextInt(5) - 2;
            double a = r.nextDouble() * Math.PI;
            int len = 4 + r.nextInt(8);
            bone(g, x, y, x + (int) (Math.cos(a) * len), y + (int) (Math.sin(a) * len * 0.5), 1, row > 0.5f);
        }
        // the spine, trailing out of the heap to the right and down onto the grass, vertebra by vertebra
        for (int i = 0; i < 16; i++) {
            float k = i / 15f;
            int vx = cx + halfW / 2 + (int) (k * halfW * 0.9f);
            int vy = baseY - halfW / 6 + (int) (Math.sin(k * 3.2) * 6 + k * halfW / 5);
            int vr = Math.max(1, (int) (4 * (1 - k * 0.7f)));
            knob(g, vx, vy, vr);
            line(g, vx, vy - vr, vx + 1, vy - vr - 2 - (int) (3 * (1 - k)), OUT, 2);   // the spine's spikes
            g.setColor(MID);
            g.drawLine(vx, vy - vr, vx + 1, vy - vr - 1 - (int) (3 * (1 - k)));
        }
        // the knight's sword, driven into the top of the heap
        sword(g, cx + halfW / 5, baseY - halfW / 2 - 4);
        // and in front of it all, the skull
        skull(g, cx - halfW / 4, baseY - 4, halfW);
    }

    // a bone from (x0, y0) to (x1, y1): outline, body, a lit edge, and a knob at each end
    private void bone(Graphics2D g, int x0, int y0, int x1, int y1, int thick, boolean lit) {
        line(g, x0, y0, x1, y1, OUT, thick + 2);
        line(g, x0, y0, x1, y1, lit ? BASE : MID, thick);
        if (thick >= 2) line(g, x0 - 1, y0 - 1, x1 - 1, y1 - 1, lit ? HI : BASE, 1);
        if (thick >= 2) { knob(g, x0, y0, thick); knob(g, x1, y1, thick); }
        else {   // a small bone: little rounded ends
            g.setColor(lit ? BASE : MID);
            g.fillRect(x0 - 1, y0 - 1, 2, 2);
            g.fillRect(x1 - 1, y1 - 1, 2, 2);
        }
    }

    private void knob(Graphics2D g, int x, int y, int r) {
        g.setColor(OUT);
        g.fillOval(x - r - 1, y - r - 1, r * 2 + 3, r * 2 + 3);
        g.setColor(BASE);
        g.fillOval(x - r, y - r, r * 2 + 1, r * 2 + 1);
        g.setColor(HI);
        g.fillRect(x - r / 2, y - r / 2, Math.max(1, r / 2), Math.max(1, r / 2));
    }

    private void line(Graphics2D g, int x0, int y0, int x1, int y1, Color c, int w) {
        g.setColor(c);
        g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(x0, y0, x1, y1);
        g.setStroke(new BasicStroke(1));
    }

    // one rib: a curved bone rising from the heap, bowing to one side
    private void rib(Graphics2D g, int x, int y, int h, int lean) {
        int n = 12;
        int[] xs = new int[n + 1], ys = new int[n + 1];
        for (int s = 0; s <= n; s++) {
            float k = s / (float) n;
            xs[s] = x + (int) (lean * Math.sin(k * Math.PI * 0.8) * h * 0.35f);
            ys[s] = y - (int) (k * h);
        }
        for (int pass = 0; pass < 3; pass++) {   // outline, bone, the lit edge
            g.setColor(pass == 0 ? OUT : pass == 1 ? BASE : HI);
            g.setStroke(new BasicStroke(pass == 0 ? 5 : pass == 1 ? 3 : 1, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (pass == 2) g.translate(-1, 0);
            g.drawPolyline(xs, ys, n + 1);
            if (pass == 2) g.translate(1, 0);
        }
        g.setStroke(new BasicStroke(1));
        g.setColor(OUT);   // the broken tip
        g.fillRect(xs[n] - 1, ys[n] - 1, 3, 2);
    }

    // the sword: a plain blade with a gold guard, leaning a little
    private void sword(Graphics2D g, int x, int y) {
        line(g, x, y + 22, x + 3, y - 14, OUT, 5);
        line(g, x, y + 22, x + 3, y - 14, new Color(206, 214, 224), 3);
        line(g, x - 1, y + 20, x + 2, y - 12, Color.WHITE, 1);
        line(g, x - 4, y - 14, x + 10, y - 16, OUT, 4);
        line(g, x - 4, y - 14, x + 10, y - 16, GOLD, 2);
        line(g, x + 3, y - 16, x + 4, y - 24, OUT, 4);
        line(g, x + 3, y - 16, x + 4, y - 24, new Color(110, 60, 30), 2);
        knob(g, x + 4, y - 26, 1);
        g.setColor(GOLD);
        g.fillRect(x + 3, y - 27, 2, 2);
    }

    // Dabbah's skull, lying on its side facing left: the long snout full of teeth, the empty eye, the horns sweeping back,
    // the jaw spikes, a crack across the brow, and the lower jaw fallen away beneath it
    private void skull(Graphics2D g, int x, int y, int size) {
        int s = Math.max(30, size * 2 / 3);   // the skull's length
        // the lower jaw, fallen and tilted
        Polygon jaw = poly(x - s / 2, y - 2, x + s / 6, y - 6, x + s / 4, y, x - s / 2 + 4, y + 3);
        fillOutlined(g, jaw, MID);
        for (int i = 0; i < 6; i++) {   // its teeth, pointing up
            int tx = x - s / 2 + 6 + i * s / 9;
            g.setColor(HI);
            g.fillRect(tx, y - 5 - (i % 2), 1, 3 + (i % 2));
        }
        // the cranium and snout
        Polygon head = poly(x - s / 2 - 4, y - s / 5, x - s / 6, y - s / 3, x + s / 6, y - s / 2, x + s / 3, y - s / 3,
                x + s / 3 + 2, y - s / 10, x + s / 8, y - 4, x - s / 2 - 2, y - 8);
        fillOutlined(g, head, BASE);
        // shading: the underside in shadow, the brow lit
        g.setColor(SH);
        g.fillPolygon(poly(x - s / 2, y - 9, x + s / 8, y - 6, x + s / 3, y - s / 9, x + s / 4, y - s / 6, x - s / 6, y - 12));
        g.setColor(HI);
        g.drawLine(x - s / 6, y - s / 3 + 1, x + s / 6, y - s / 2 + 2);
        g.drawLine(x - s / 2 - 2, y - s / 5 + 1, x - s / 6, y - s / 3 + 1);
        // the upper teeth hanging down
        for (int i = 0; i < 7; i++) {
            int tx = x - s / 2 + 2 + i * s / 9;
            g.setColor(OUT);
            g.fillRect(tx - 1, y - 9, 3, 4);
            g.setColor(HI);
            g.fillRect(tx, y - 9, 1, 3 + (i % 2));
        }
        // the eye socket (empty and dark), the nostril, the brow ridge over the eye
        int ex = x + s / 12, ey = y - s / 4;
        g.setColor(OUT);
        g.fillOval(ex - s / 10 - 1, ey - s / 14 - 1, s / 5 + 2, s / 7 + 2);
        g.setColor(HOLE);
        g.fillOval(ex - s / 10, ey - s / 14, s / 5, s / 7);
        g.setColor(new Color(90, 60, 48));
        g.fillRect(ex - s / 16, ey, Math.max(1, s / 10), 1);   // the bottom of the socket, catching a little light
        g.setColor(HOLE);
        g.fillOval(x - s / 2 + 2, y - s / 6, 4, 2);
        line(g, ex - s / 8, ey - s / 10, ex + s / 8, ey - s / 8, OUT, 1);
        // the crack across the brow, where the last blow landed
        line(g, x + s / 8, y - s / 2 + 2, x + s / 12, y - s / 3, OUT, 1);
        line(g, x + s / 12, y - s / 3, x + s / 6, y - s / 4, OUT, 1);
        // the horns: sweeping back from the head and curling up, thick at the root
        horn(g, x + s / 4, y - s / 3, s, 1.0f);
        horn(g, x + s / 6, y - s / 2 + 2, s, 0.8f);
        // the jaw spikes along the cheek
        for (int i = 0; i < 3; i++) {
            int jx = x + s / 8 + i * 4, jy = y - 6;
            fillOutlined(g, poly(jx, jy, jx + 6, jy + 2 + i, jx + 2, jy + 3), MID);
        }
    }

    // a horn: a curve of circles that shrink toward the tip
    private void horn(Graphics2D g, int x, int y, int s, float k) {
        int n = 14;
        float len = s * 0.75f * k;
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i <= n; i++) {
                float u = i / (float) n;
                int hx = x + (int) (u * len * 0.8f), hy = y - (int) (Math.sin(u * Math.PI * 0.6) * len * 0.7f);
                int r = Math.max(1, (int) ((1 - u) * s / 9f * k) + 1);
                g.setColor(pass == 0 ? OUT : (i % 3 == 0 ? MID : BASE));   // the rings of the horn
                int rr = pass == 0 ? r + 1 : r;
                g.fillOval(hx - rr, hy - rr, rr * 2, rr * 2);
                if (pass == 1 && r > 1) { g.setColor(HI); g.fillRect(hx - r / 2, hy - r + 1, 1, 1); }
            }
        }
    }

    private static Polygon poly(int... xy) {
        Polygon p = new Polygon();
        for (int i = 0; i + 1 < xy.length; i += 2) p.addPoint(xy[i], xy[i + 1]);
        return p;
    }

    private void fillOutlined(Graphics2D g, Polygon p, Color c) {
        g.setColor(OUT);
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolygon(p);
        g.setStroke(new BasicStroke(1));
        g.fillPolygon(p);
        g.setColor(c);
        g.fillPolygon(p);
    }
}