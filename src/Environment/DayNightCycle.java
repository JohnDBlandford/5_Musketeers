package Environment;

import BattleSystem.BattleUI;
import Engine.GraphicsHandler;
import Engine.ScreenManager;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;

// DAY/NIGHT: the world's clock. A whole day (24 in-game hours) lasts DAY_MINUTES real minutes, and the clock only runs
// while the knight is exploring (PlayLevelScreen ticks it next to the shop clock), so fights, menus and conversations
// don't use up daylight.
//
//   00:00 - 04:00  NIGHT     dark blue, the knight carries a small circle of light
//   04:00 - 06:00  DAWN      the dark lifts, with a warm orange glow
//   06:00 - 18:00  DAY
//   18:00 - 20:00  DUSK      warm orange glow, then the dark comes down
//   20:00 - 24:00  NIGHT
//
// Inside buildings (the guild halls) it is never dark. The clock and the day count are saved with the game.
// draw() puts the darkness over the map; drawClock() shows the small sun / moon clock in the top-right corner.
public final class DayNightCycle {
    // how long a full day lasts, in real minutes of exploring
    public static final int DAY_MINUTES = 20;
    // how dark the middle of the night gets (0 = not at all, 1 = black). The circle around the knight stays lit
    public static final float NIGHT_DARKNESS = 0.72f;
    // the radius of the light around the knight at night, in screen pixels
    public static final int LIGHT_RADIUS = 170;
    // a new game starts at 8 in the morning
    public static final float START_TIME = 8f / 24f;

    private final int framesPerDay;
    private float time = START_TIME;   // 0..1 through the day, 0 = midnight
    private int day = 1;

    private static final Color NIGHT = new Color(8, 12, 36);
    private static final Color WARM = new Color(255, 120, 40);

    public DayNightCycle(int framesPerSecond) {
        framesPerDay = Math.max(1, DAY_MINUTES * 60 * framesPerSecond);
    }

    // ---------------------------------------------------------------- the clock

    // one frame of exploring
    public void tick() {
        time += 1f / framesPerDay;
        if (time >= 1f) {
            time -= 1f;
            day++;
        }
    }

    public void reset() {
        time = START_TIME;
        day = 1;
    }

    // for the save file
    public float getTime() { return time; }
    public int getDay() { return day; }

    public void restore(float time, int day) {
        this.time = ((time % 1f) + 1f) % 1f;
        this.day = Math.max(1, day);
    }

    // jumps the clock forward (a rest, or a test key). hours can be fractional
    public void advanceHours(float hours) {
        float t = time + hours / 24f;
        while (t >= 1f) { t -= 1f; day++; }
        time = t;
    }

    public float hour() { return time * 24f; }

    public enum Phase { NIGHT, DAWN, DAY, DUSK }

    public Phase phase() {
        float h = hour();
        if (h < 4f || h >= 20f) return Phase.NIGHT;
        if (h < 6f) return Phase.DAWN;
        if (h < 18f) return Phase.DAY;
        return Phase.DUSK;
    }

    public boolean isNight() { return phase() == Phase.NIGHT; }

    // 0 = full daylight, 1 = the middle of the night, smooth through dawn and dusk
    public float nightAmount() {
        float h = hour();
        if (h >= 6f && h < 18f) return 0f;
        if (h < 4f || h >= 20f) return 1f;
        if (h < 6f) return smooth(1f - (h - 4f) / 2f);   // dawn: 1 -> 0
        return smooth((h - 18f) / 2f);                     // dusk: 0 -> 1
    }

    // the orange glow of dawn and dusk: strongest half-way through
    public float warmAmount() {
        float n = nightAmount();
        if (n <= 0f || n >= 1f) return 0f;
        return 4f * n * (1f - n);
    }

    private static float smooth(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return x * x * (3f - 2f * x);
    }

    // "21:40"
    public String clockText() {
        int minutes = (int) (time * 24 * 60);
        int h = minutes / 60, m = (minutes % 60) / 10 * 10;   // in steps of 10 minutes, so it doesn't flicker
        return (h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m;
    }

    // ---------------------------------------------------------------- drawing

    // the darkness over the map. lightX / lightY = the centre of the knight on the screen. indoors = never dark
    public void draw(GraphicsHandler gh, float lightX, float lightY, boolean indoors) {
        if (indoors) return;
        Graphics2D g = gh.getGraphics();
        int w = ScreenManager.getScreenWidth(), h = ScreenManager.getScreenHeight();
        float n = nightAmount();
        float warm = warmAmount();
        if (warm > 0.01f) {   // dawn / dusk: an orange wash over everything
            g.setColor(alpha(WARM, warm * 0.16f));
            g.fillRect(0, 0, w, h);
        }
        if (n <= 0.01f) return;
        int a = Math.round(255 * NIGHT_DARKNESS * n);
        // the dark, with a soft circle of light around the knight (a little light even at the centre's edge)
        float r = LIGHT_RADIUS * (1.15f - 0.15f * n);
        Color clear = new Color(NIGHT.getRed(), NIGHT.getGreen(), NIGHT.getBlue(), 0);
        Color mid = alpha(NIGHT, a / 255f * 0.45f);
        Color full = alpha(NIGHT, a / 255f);
        RadialGradientPaint light = new RadialGradientPaint(new Point2D.Float(lightX, lightY), r,
                new float[]{ 0f, 0.55f, 1f }, new Color[]{ clear, mid, full }, MultipleGradientPaint.CycleMethod.NO_CYCLE);
        java.awt.Paint old = g.getPaint();
        g.setPaint(light);
        g.fillRect(0, 0, w, h);
        g.setPaint(old);
    }

    // the clock in the top-right corner: a sun or a moon, the day and the time
    public void drawClock(GraphicsHandler gh) {
        Graphics2D g = gh.getGraphics();
        int w = ScreenManager.getScreenWidth();
        String text = "DAY " + day + "  " + clockText();
        int tw = BattleUI.textW(text, 2);
        int bw = tw + 40, bx = w - bw - 10, by = 8, bh = 26;
        g.setColor(new Color(14, 10, 12, 190));
        g.fillRect(bx, by, bw, bh);
        g.setColor(new Color(150, 120, 70));
        g.drawRect(bx, by, bw, bh);
        int ix = bx + 8, iy = by + 5;
        Phase p = phase();
        if (p == Phase.NIGHT) {          // the moon
            g.setColor(new Color(220, 226, 240));
            g.fillOval(ix, iy, 16, 16);
            g.setColor(new Color(14, 10, 12));
            g.fillOval(ix + 5, iy - 2, 15, 15);
        } else {                          // the sun, orange at dawn and dusk
            Color sun = p == Phase.DAY ? new Color(255, 214, 80) : new Color(255, 140, 60);
            g.setColor(sun);
            g.fillOval(ix + 3, iy + 3, 10, 10);
            for (int k = 0; k < 8; k++) {
                double ang = k * Math.PI / 4;
                int x1 = ix + 8 + (int) Math.round(Math.cos(ang) * 7), y1 = iy + 8 + (int) Math.round(Math.sin(ang) * 7);
                int x2 = ix + 8 + (int) Math.round(Math.cos(ang) * 9), y2 = iy + 8 + (int) Math.round(Math.sin(ang) * 9);
                g.drawLine(x1, y1, x2, y2);
            }
        }
        BattleUI.text(gh, text, ix + 24, by + 6, 2, p == Phase.NIGHT ? new Color(190, 200, 240) : new Color(255, 236, 190));
    }

    private static Color alpha(Color c, float a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, Math.round(a * 255))));
    }
}