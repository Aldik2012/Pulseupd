package dev.catalman.pulse;

import net.minecraft.client.option.KeyBinding;

/** Camera related settings used by the mixins: zoom (hold a key) and aspect ratio stretch. */
public class View {
    public static float zoomLevel = 4f;  // 1.5 .. 8
    public static float aspect = 1f;     // 0.6 .. 1.6 (horizontal stretch of the picture)
    public static KeyBinding zoomKey;

    private static float zoom = 1f;
    private static long last = System.currentTimeMillis();

    /** Smoothly animated zoom factor (1 = no zoom). */
    public static float zoomFactor() {
        long n = System.currentTimeMillis();
        float dt = Math.min(0.1f, (n - last) / 1000f);
        last = n;
        boolean active = ModuleManager.on("Zoom") && zoomKey != null && zoomKey.isPressed();
        float target = active ? zoomLevel : 1f;
        zoom += (target - zoom) * (1f - (float) Math.exp(-dt * 12f));
        return zoom;
    }
}
