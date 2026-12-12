package dev.catalman.pulse;

public class ColorUtil {
    public static final String[] NAMES = {"Pulse", "Ocean", "Sunset", "Toxic", "Mono"};
    public static final int[][] THEMES = {
        {0xFF8A2BE2, 0xFF00D4FF},
        {0xFF0077FF, 0xFF00FFD5},
        {0xFFFF5F6D, 0xFFFFC371},
        {0xFF00FF87, 0xFF60EFFF},
        {0xFFFFFFFF, 0xFF888888}
    };
    public static int theme = 0;

    // Real settings (used by tick() and Hud)
    public static float speed = 1f;   // pulse speed, 0.4 .. 2.5
    public static float glow = 1f;    // edge glow intensity, 0 .. 2

    private static double phase;
    private static long lastTick = System.currentTimeMillis();

    /** Advance the pulse phase. Safe to call several times per frame. */
    public static void tick() {
        long n = System.currentTimeMillis();
        phase += Math.min(n - lastTick, 100L) / 400.0 * speed;
        lastTick = n;
    }

    public static int pulse(double offset) {
        double t = (Math.sin(phase + offset) + 1) / 2;
        return lerp(THEMES[theme][0], THEMES[theme][1], t);
    }

    public static int lerp(int a, int b, double t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    public static int alpha(int color, int a) {
        return (a << 24) | (color & 0xFFFFFF);
    }

    /** Scale the alpha channel of an ARGB colour by f (0..1). */
    public static int fade(int argb, float f) {
        int a = (int) (((argb >>> 24) & 255) * Math.max(0f, Math.min(1f, f)));
        return (a << 24) | (argb & 0xFFFFFF);
    }
}
