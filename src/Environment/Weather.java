package Environment;

import Engine.GraphicsHandler;
import Engine.ScreenManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.Stroke;
import java.awt.geom.Point2D;
import java.util.Random;

// WEATHER: each world has its own, all drawn in code (no image files). A dying world, so it is never pleasant:
//   World 1  ASH STORM     thick brown smog rolling over the land, ash falling in sheets, burning flakes in the gusts
//   World 2  THUNDERSTORM  driving slanted rain, a black sky, gusts that bend the rain, forked lightning and its flash
//   World 3  MIASMA        heavy fog with a sick green tint, dark shapes drifting through it, spores in the air
//   the Hollow  EMBER STORM  sparks and ash pouring up out of the ground, a red sky that pulses like a heartbeat
//   indoors  nothing
// Every world also darkens the edges of the screen (a vignette) so the light feels smaller than it should.
// The weather changes strength every 40-100 seconds ("spells"), but it never really clears: at its calmest it is still
// grim. Particles live in screen space but are pushed back by the knight's movement, so they stay put in the world.
public final class Weather {
    public enum Kind { NONE, ASH, RAIN, FOG, EMBERS }

    private static final int MAX = 420;
    private final float[] px = new float[MAX], py = new float[MAX], vx = new float[MAX], vy = new float[MAX], size = new float[MAX];
    private final float[] phase = new float[MAX];
    private final Random rng = new Random();

    private Kind kind = Kind.NONE;
    private float intensity, target;   // 0..1
    private int spellTimer;            // frames until the next change of strength
    private float gust, gustTarget;    // wind: bends rain and ash sideways
    private float lightning;           // 1 = the flash, fading to 0
    private int[] boltX, boltY;        // the jagged bolt of the last strike
    private int tick;
    private float lastWorldX = Float.NaN, lastWorldY = Float.NaN;

    // banks of smog / fog / miasma: x, y (screen), radius, speed
    private final float[][] banks = new float[12][4];

    // which weather a map has. hollow = the knight is inside Dabbah's Hollow
    public static Kind kindFor(String mapName, boolean hollow) {
        if (mapName == null) return Kind.NONE;
        if (mapName.contains("guild") || mapName.contains("hall")) return Kind.NONE;
        if (hollow) return Kind.EMBERS;
        if (mapName.equals("world1")) return Kind.ASH;
        if (mapName.startsWith("world2")) return Kind.RAIN;
        if (mapName.startsWith("world3")) return Kind.FOG;
        return Kind.NONE;
    }

    public Kind getKind() { return kind; }

    // true while it is actually raining (for sound later)
    public boolean isRaining() { return kind == Kind.RAIN && intensity > 0.15f; }

    // true for a moment after lightning strikes (for a thunder sound later)
    public boolean justStruck() { return lightning > 0.97f; }

    // ---------------------------------------------------------------- update

    // every frame while exploring. worldX / worldY = the knight's position in the world (pixels)
    public void update(Kind now, float worldX, float worldY) {
        tick++;
        int w = ScreenManager.getScreenWidth(), h = ScreenManager.getScreenHeight();
        if (now != kind) {   // a new map / walked into the Hollow: start this weather fresh, already at strength
            kind = now;
            target = pickTarget();
            intensity = target;
            spellTimer = 60 * (40 + rng.nextInt(60));
            for (int i = 0; i < MAX; i++) spawn(i, w, h, true);
            for (float[] b : banks) newBank(b, w, h, true);
            lastWorldX = Float.NaN;
        }
        if (kind == Kind.NONE) return;

        // a new spell every 40-100 seconds of exploring; the strength eases toward it
        if (--spellTimer <= 0) {
            target = pickTarget();
            spellTimer = 60 * (40 + rng.nextInt(60));
        }
        intensity += (target - intensity) * 0.004f;

        // gusts of wind come and go
        if (tick % 180 == 0) gustTarget = (rng.nextFloat() < 0.4f) ? (rng.nextFloat() * 2f - 0.5f) * intensity : 0f;
        gust += (gustTarget - gust) * 0.02f;

        // the world scrolls under the particles as the knight walks (big jumps = a portal, ignored)
        float dx = 0, dy = 0;
        if (!Float.isNaN(lastWorldX)) {
            dx = worldX - lastWorldX;
            dy = worldY - lastWorldY;
            if (Math.abs(dx) > 200 || Math.abs(dy) > 200) { dx = 0; dy = 0; }
        }
        lastWorldX = worldX;
        lastWorldY = worldY;

        int n = count();
        for (int i = 0; i < n; i++) {
            float wind = (kind == Kind.RAIN ? 3f : kind == Kind.ASH ? 2f : 0.6f) * gust;
            px[i] += vx[i] + wind - dx;
            py[i] += vy[i] - dy;
            phase[i] += 0.05f;
            if (kind == Kind.ASH) px[i] += (float) Math.sin(phase[i]) * 0.4f;     // flakes tumble
            if (kind == Kind.EMBERS) px[i] += (float) Math.sin(phase[i] * 1.7f) * 0.6f;
            if (kind == Kind.FOG) { px[i] += (float) Math.sin(phase[i] * 0.7f) * 0.2f; py[i] += (float) Math.cos(phase[i] * 0.5f) * 0.15f; }
            if (px[i] < -40 || px[i] > w + 40 || py[i] < -50 || py[i] > h + 40) spawn(i, w, h, false);
        }
        for (float[] b : banks) {
            b[0] += b[3] + gust * 0.4f - dx;
            b[1] -= dy;
            if (b[0] - b[2] > w + 60 || b[0] + b[2] < -60 || b[1] - b[2] > h + 60 || b[1] + b[2] < -60) newBank(b, w, h, false);
        }

        // lightning: often in the storm, now and then a dry strike over the ash wastes and the Hollow
        if (lightning > 0) lightning -= 0.035f;
        int chance = kind == Kind.RAIN ? (intensity > 0.6f ? 60 * 7 : 60 * 18) : (kind == Kind.ASH || kind == Kind.EMBERS) ? 60 * 45 : 0;
        if (chance > 0 && rng.nextInt(chance) == 0) strike(w, h);
    }

    private float pickTarget() {
        switch (kind) {
            case ASH: return 0.55f + rng.nextFloat() * 0.45f;
            case RAIN: return rng.nextFloat() < 0.2f ? 0.3f : 0.6f + rng.nextFloat() * 0.4f;   // a drizzle at best, mostly a storm
            case FOG: return 0.6f + rng.nextFloat() * 0.4f;
            case EMBERS: return 0.75f + rng.nextFloat() * 0.25f;
            default: return 0f;
        }
    }

    // how many particles are in use for the current strength
    private int count() {
        switch (kind) {
            case ASH: return (int) (300 * intensity);
            case RAIN: return (int) (MAX * intensity);
            case FOG: return (int) (70 * intensity);      // spores
            case EMBERS: return (int) (220 * intensity);
            default: return 0;
        }
    }

    // a particle (re)appears: anywhere on screen at the start, else just outside the edge it drifts in from
    private void spawn(int i, int w, int h, boolean anywhere) {
        switch (kind) {
            case ASH:
                px[i] = rng.nextFloat() * (w + 120) - 100;
                py[i] = anywhere ? rng.nextFloat() * h : -10 - rng.nextFloat() * 30;
                vx[i] = 0.5f + rng.nextFloat() * 0.8f;
                vy[i] = 0.6f + rng.nextFloat() * 0.9f;
                size[i] = 2f + rng.nextFloat() * 3f;
                break;
            case RAIN:
                px[i] = rng.nextFloat() * (w + 200) - 60;
                py[i] = anywhere ? rng.nextFloat() * h : -20 - rng.nextFloat() * 40;
                vx[i] = -3.5f - rng.nextFloat() * 1.2f;
                vy[i] = 13f + rng.nextFloat() * 5f;
                size[i] = 12f + rng.nextFloat() * 10f;
                break;
            case FOG:
                px[i] = rng.nextFloat() * w;
                py[i] = rng.nextFloat() * h;
                vx[i] = 0.1f + rng.nextFloat() * 0.2f;
                vy[i] = -0.05f - rng.nextFloat() * 0.1f;
                size[i] = 1.5f + rng.nextFloat() * 2f;
                break;
            case EMBERS:
                px[i] = rng.nextFloat() * w;
                py[i] = anywhere ? rng.nextFloat() * h : h + 10 + rng.nextFloat() * 20;
                vx[i] = -0.5f + rng.nextFloat() * 1.0f;
                vy[i] = -0.9f - rng.nextFloat() * 1.8f;
                size[i] = 2f + rng.nextFloat() * 3.5f;
                break;
            default:
                px[i] = -100;
                py[i] = -100;
                vx[i] = vy[i] = 0;
                break;
        }
        phase[i] = rng.nextFloat() * 6.28f;
    }

    private void newBank(float[] b, int w, int h, boolean anywhere) {
        b[2] = 140 + rng.nextFloat() * 200;                           // radius
        b[0] = anywhere ? rng.nextFloat() * w : -b[2] + 10;            // banks roll in from the left
        b[1] = rng.nextFloat() * h;
        b[3] = 0.2f + rng.nextFloat() * 0.35f;
    }

    // a forked bolt from the top of the screen down to somewhere in the upper half
    private void strike(int w, int h) {
        lightning = 1f;
        int steps = 12;
        boltX = new int[steps];
        boltY = new int[steps];
        int x = 80 + rng.nextInt(Math.max(1, w - 160)), y = -10;
        int bottom = h / 3 + rng.nextInt(h / 3);
        for (int k = 0; k < steps; k++) {
            boltX[k] = x;
            boltY[k] = y;
            x += rng.nextInt(41) - 20;
            y += bottom / steps + rng.nextInt(10);
        }
    }

    // ---------------------------------------------------------------- drawing

    // draws the weather over the map. night = 0..1 (DayNightCycle.nightAmount)
    public void draw(GraphicsHandler gh, float night) {
        if (kind == Kind.NONE) return;
        Graphics2D g = gh.getGraphics();
        int w = ScreenManager.getScreenWidth(), h = ScreenManager.getScreenHeight();
        float dim = 1f - 0.3f * night;
        switch (kind) {
            case ASH: drawAshStorm(g, w, h, dim); break;
            case RAIN: drawThunderstorm(g, w, h, dim); break;
            case FOG: drawMiasma(g, w, h, night); break;
            case EMBERS: drawEmberStorm(g, w, h); break;
            default: break;
        }
        vignette(g, w, h);
        if (lightning > 0) flash(g, w, h);
    }

    // soft banks of smog / fog: a colour, how thick
    private void drawBanks(Graphics2D g, Color c, int maxAlpha) {
        java.awt.Paint old = g.getPaint();
        for (float[] b : banks) {
            int a = (int) (maxAlpha * intensity);
            RadialGradientPaint p = new RadialGradientPaint(new Point2D.Float(b[0], b[1]), b[2],
                    new float[]{ 0f, 1f },
                    new Color[]{ new Color(c.getRed(), c.getGreen(), c.getBlue(), a), new Color(c.getRed(), c.getGreen(), c.getBlue(), 0) },
                    MultipleGradientPaint.CycleMethod.NO_CYCLE);
            g.setPaint(p);
            g.fillRect(Math.round(b[0] - b[2]), Math.round(b[1] - b[2]), Math.round(b[2] * 2), Math.round(b[2] * 2));
        }
        g.setPaint(old);
    }

    // WORLD 1: brown smog over everything, banks of it rolling past, ash falling in sheets
    private void drawAshStorm(Graphics2D g, int w, int h, float dim) {
        java.awt.Paint old = g.getPaint();   // the smog that never lifts: thickest toward the burning north (the top)
        g.setPaint(new GradientPaint(0, 0, new Color(58, 44, 34, (int) (150 * intensity)), 0, h, new Color(80, 64, 50, (int) (90 * intensity))));
        g.fillRect(0, 0, w, h);
        g.setPaint(old);
        drawBanks(g, new Color(92, 76, 62), 150);
        int n = count();
        for (int i = 0; i < n; i++) {
            boolean burning = i % 13 == 0;   // flakes that are still burning
            int a = (int) (230 * dim);
            float flicker = burning ? 0.6f + 0.4f * (float) Math.sin(phase[i] * 4) : 1f;
            g.setColor(burning ? new Color(255, 120, 40, (int) (a * flicker)) : new Color(200 - (i % 3) * 25, 192 - (i % 3) * 25, 186 - (i % 3) * 25, a));
            int s = Math.round(size[i]);
            g.fillRect(Math.round(px[i]), Math.round(py[i]), s, Math.max(1, s - 1));
        }
        // dust kicked along the ground in the gusts
        if (Math.abs(gust) > 0.2f) {
            g.setColor(new Color(110, 92, 74, (int) (60 * Math.min(1f, Math.abs(gust)))));
            g.fillRect(0, h - 120, w, 120);
        }
    }

    // WORLD 2: a black sky, driving rain bent by the wind, splashes, and the lightning
    private void drawThunderstorm(Graphics2D g, int w, int h, float dim) {
        java.awt.Paint old = g.getPaint();
        g.setPaint(new GradientPaint(0, 0, new Color(10, 16, 28, (int) (150 * intensity)), 0, h, new Color(26, 36, 52, (int) (80 * intensity))));
        g.fillRect(0, 0, w, h);
        g.setPaint(old);
        Stroke oldStroke = g.getStroke();
        g.setStroke(new BasicStroke(1.5f));
        int n = count();
        float wind = 3f * gust;
        for (int i = 0; i < n; i++) {
            float len = size[i] / 16f;
            int a = (int) ((110 + (i % 3) * 40) * dim);
            g.setColor(new Color(160, 184, 216, Math.min(255, a)));
            g.drawLine(Math.round(px[i]), Math.round(py[i]), Math.round(px[i] - (vx[i] + wind) * len), Math.round(py[i] - vy[i] * len));
        }
        g.setStroke(oldStroke);
        // splashes everywhere the rain lands
        g.setColor(new Color(190, 210, 236, (int) (130 * dim * intensity)));
        for (int k = 0; k < (int) (60 * intensity); k++) {
            int sx = (k * 137 + tick * 7) % w, sy = (k * 89 + (tick / 3) * 13) % h;
            int life = (tick + k * 5) % 12;
            if (life < 6) g.drawOval(sx - life, sy - life / 3, life * 2, Math.max(1, life * 2 / 3));
        }
        // sheets of rain sweeping across in the gusts
        if (Math.abs(gust) > 0.3f) {
            int sweep = (tick * 6) % (w + 400) - 200, a = (int) (45 * Math.min(1f, Math.abs(gust)));
            java.awt.Paint p0 = g.getPaint();
            g.setPaint(new GradientPaint(sweep, 0, new Color(170, 190, 220, 0), sweep + 90, 0, new Color(170, 190, 220, a), true));
            g.fillRect(sweep, 0, 180, h);
            g.setPaint(p0);
        }
    }

    // WORLD 3: thick fog with a sick green cast, darker shapes drifting in it, spores hanging in the air
    private void drawMiasma(Graphics2D g, int w, int h, float night) {
        Color fog = night > 0.5f ? new Color(84, 104, 92) : new Color(170, 190, 160);
        g.setColor(new Color(fog.getRed(), fog.getGreen(), fog.getBlue(), (int) (70 * intensity)));
        g.fillRect(0, 0, w, h);
        drawBanks(g, fog, 140);
        // shapes in the fog: dark smudges that come and go, like something tall standing just out of sight
        for (int k = 0; k < 3; k++) {
            float t = (tick * 0.002f + k * 2.1f) % 6.28f;
            int a = (int) (55 * intensity * Math.max(0, Math.sin(t)));
            if (a <= 2) continue;
            int sx = (int) ((k * 271 + tick * 0.15f) % (w + 200)) - 100, sy = h / 2 - 40 + k * 60;
            g.setColor(new Color(20, 26, 22, a));
            g.fillOval(sx, sy - 70, 34, 140);
            g.fillOval(sx + 4, sy - 96, 26, 30);
        }
        int n = count();
        for (int i = 0; i < n; i++) {   // spores
            float glow = 0.5f + 0.5f * (float) Math.sin(phase[i] * 2);
            g.setColor(new Color(190, 220, 140, (int) (150 * glow)));
            int s = Math.round(size[i]);
            g.fillOval(Math.round(px[i]), Math.round(py[i]), s, s);
        }
    }

    // THE HOLLOW: a red sky pulsing like a heartbeat, embers and ash pouring up out of the ground, heat haze
    private void drawEmberStorm(Graphics2D g, int w, int h) {
        float beat = (float) Math.pow(Math.max(0, Math.sin(tick * 0.045)), 6);   // a slow, heavy pulse
        java.awt.Paint old = g.getPaint();
        g.setPaint(new GradientPaint(0, 0, new Color(60, 6, 4, (int) (90 + 50 * beat)), 0, h, new Color(190, 50, 14, (int) (110 * intensity + 40 * beat))));
        g.fillRect(0, 0, w, h);
        g.setPaint(old);
        drawBanks(g, new Color(60, 30, 26), 110);   // black smoke rolling over
        // heat haze: wavering bright bands near the ground
        for (int k = 0; k < 4; k++) {
            int y = h - 40 - k * 30 + (int) (Math.sin(tick * 0.06 + k) * 6);
            g.setPaint(new GradientPaint(0, y, new Color(255, 140, 60, 0), 0, y + 8, new Color(255, 140, 60, 12), true));
            g.fillRect(0, y, w, 16);
        }
        g.setPaint(old);
        int n = count();
        for (int i = 0; i < n; i++) {
            float flicker = 0.6f + 0.4f * (float) Math.sin(phase[i] * 3);
            int s = Math.round(size[i]);
            boolean ash = i % 5 == 0;
            g.setColor(ash ? new Color(60, 54, 52, 200) : new Color(255, 100 + (i % 5) * 28, 30, (int) (235 * flicker)));
            g.fillRect(Math.round(px[i]), Math.round(py[i]), s, s);
            if (!ash && i % 3 == 0) {
                g.setColor(new Color(255, 110, 40, (int) (70 * flicker)));
                g.fillOval(Math.round(px[i]) - 4, Math.round(py[i]) - 4, s + 8, s + 8);
            }
        }
    }

    // dark edges: the world closing in
    private void vignette(Graphics2D g, int w, int h) {
        float strength = kind == Kind.EMBERS ? 0.75f : 0.55f + 0.25f * intensity;
        java.awt.Paint old = g.getPaint();
        RadialGradientPaint p = new RadialGradientPaint(new Point2D.Float(w / 2f, h / 2f), (float) Math.hypot(w, h) * 0.62f,
                new float[]{ 0.5f, 1f },
                new Color[]{ new Color(0, 0, 0, 0), new Color(6, 4, 6, (int) (200 * strength)) },
                MultipleGradientPaint.CycleMethod.NO_CYCLE);
        g.setPaint(p);
        g.fillRect(0, 0, w, h);
        g.setPaint(old);
    }

    // the strike: the bolt itself, then the whole sky lights up and flickers out
    private void flash(Graphics2D g, int w, int h) {
        float a = Math.max(0f, lightning);
        float f = a > 0.85f ? a : (a > 0.7f ? a * 0.25f : a * 0.75f);   // bright, a dip, bright again, then it fades
        Color sky = kind == Kind.EMBERS ? new Color(255, 120, 80) : new Color(226, 232, 255);
        g.setColor(new Color(sky.getRed(), sky.getGreen(), sky.getBlue(), (int) (150 * f)));
        g.fillRect(0, 0, w, h);
        if (boltX != null && a > 0.55f) {
            Stroke old = g.getStroke();
            g.setStroke(new BasicStroke(6f));
            g.setColor(new Color(sky.getRed(), sky.getGreen(), sky.getBlue(), (int) (90 * f)));
            g.drawPolyline(boltX, boltY, boltX.length);
            g.setStroke(new BasicStroke(2f));
            g.setColor(new Color(255, 255, 255, (int) (255 * Math.min(1f, f + 0.2f))));
            g.drawPolyline(boltX, boltY, boltX.length);
            // a fork off the middle
            int m = boltX.length / 2;
            g.drawLine(boltX[m], boltY[m], boltX[m] + 30, boltY[m] + 40);
            g.drawLine(boltX[m] + 30, boltY[m] + 40, boltX[m] + 22, boltY[m] + 70);
            g.setStroke(old);
        }
    }
}