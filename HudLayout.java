package dev.catalman.pulse;

import java.util.HashMap;
import java.util.Map;

/** User-defined offsets of HUD elements (set in the HUD editor) and their last drawn bounds. */
public class HudLayout {
    public static final String[] ELEMENTS = {"Watermark", "ArrayList", "Info", "Coordinates", "Target HUD", "Armor HUD", "Effects", "Cooldowns", "Keystrokes", "Saturation"};

    private static final Map<String, int[]> OFFSET = new HashMap<>();
    private static final Map<String, int[]> BOUNDS = new HashMap<>();

    public static int dx(String name) {
        int[] o = OFFSET.get(name);
        return o == null ? 0 : o[0];
    }

    public static int dy(String name) {
        int[] o = OFFSET.get(name);
        return o == null ? 0 : o[1];
    }

    public static void set(String name, int dx, int dy) {
        OFFSET.put(name, new int[] {dx, dy});
    }

    public static void reset() {
        OFFSET.clear();
    }

    /** Called by Hud every frame an element is drawn. */
    public static void bounds(String name, int x, int y, int w, int h) {
        int[] b = BOUNDS.get(name);
        if (b == null) {
            BOUNDS.put(name, new int[] {x, y, w, h, 1});
        } else {
            b[0] = x; b[1] = y; b[2] = w; b[3] = h; b[4] = 1;
        }
    }

    /** Bounds if the element was drawn in the last frame, otherwise null. */
    public static int[] boundsOf(String name) {
        int[] b = BOUNDS.get(name);
        return (b != null && b[4] == 1) ? b : null;
    }

    /** Marks all bounds stale; Hud re-marks the ones it draws. */
    public static void beginFrame() {
        for (int[] b : BOUNDS.values()) b[4] = 0;
    }
}
