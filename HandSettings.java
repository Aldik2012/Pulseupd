package dev.catalman.pulse;

/** First-person hand / item presets and swing styles (applied by HeldItemRendererMixin). */
public class HandSettings {
    public static final String[] SWINGS = {"Vanilla", "Slash", "Spin", "Poke"};
    public static final String[] PRESETS = {"Default", "Low", "Wide", "Close", "Mini"};
    // x (mirrored for the left hand), y, z, scale
    private static final float[][] VALUES = {
        {0f, 0f, 0f, 1f},
        {0f, -0.15f, 0f, 1f},
        {0.2f, 0f, 0f, 1f},
        {0f, 0f, 0.2f, 1f},
        {0.05f, 0.05f, 0f, 0.7f}
    };

    public static int swing = 0;
    public static int preset = 0;

    public static float[] values() {
        return VALUES[preset];
    }
}
