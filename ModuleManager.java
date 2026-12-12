package dev.catalman.pulse;

import java.util.ArrayList;
import java.util.List;

public class ModuleManager {
    public static final List<Module> MODULES = new ArrayList<>();

    public static void init() {
        if (!MODULES.isEmpty()) return; // safe if initialization is requested more than once
        lastTick = System.currentTimeMillis();
        // Hud
        MODULES.add(new Module("Watermark", "Hud", true));
        MODULES.add(new Module("ArrayList", "Hud", true));
        MODULES.add(new Module("Info", "Hud", true));
        MODULES.add(new Module("Coordinates", "Hud", true));
        MODULES.add(new Module("Combo", "Hud", true));
        MODULES.add(new Module("Target HUD", "Hud", true));
        MODULES.add(new Module("Armor HUD", "Hud", true));
        MODULES.add(new Module("Effects HUD", "Hud", true));
        MODULES.add(new Module("Cooldowns HUD", "Hud", true));
        MODULES.add(new Module("Keystrokes", "Hud", true));
        MODULES.add(new Module("Saturation HUD", "Hud", true));
        MODULES.add(new Module("Streamer Mode", "Hud", false));
        // Effects (screen)
        MODULES.add(new Module("Pulse Glow", "Effects", true));
        MODULES.add(new Module("Hit Particles", "Effects", true));
        MODULES.add(new Module("Menu Decor", "Effects", true));
        MODULES.add(new Module("Hotbar Accent", "Effects", true));
        MODULES.add(new Module("Screen Dim", "Effects", true));
        MODULES.add(new Module("Crosshair", "Effects", false));
        MODULES.add(new Module("Hit Sound", "Effects", false));
        MODULES.add(new Module("Custom Hand", "Effects", false));
        MODULES.add(new Module("Zoom", "Effects", true));
        MODULES.add(new Module("Aspect Ratio", "Effects", false));
        MODULES.add(new Module("No Hurt Cam", "Effects", false));
        MODULES.add(new Module("No Totem Pop", "Effects", false));
        // World (particles)
        MODULES.add(new Module("Jump Circles", "World", true));
        MODULES.add(new Module("Hit Bubble", "World", true));
        MODULES.add(new Module("Target ESP", "World", true));
        MODULES.add(new Module("Block Overlay", "World", true));
        MODULES.add(new Module("Trails", "World", false));
        MODULES.add(new Module("World Particles", "World", false));
        MODULES.add(new Module("Nimbus", "World", false));
        MODULES.add(new Module("China Hat", "World", false));
    }

    private static long lastTick = System.currentTimeMillis();

    /** Frame-rate independent animation of module slide/toggle state. */
    public static void tick() {
        long n = System.currentTimeMillis();
        float dt = Math.min(0.1f, (n - lastTick) / 1000f);
        lastTick = n;
        float k = 1f - (float) Math.exp(-dt * 14f);
        for (Module m : MODULES) m.anim += ((m.enabled ? 1f : 0f) - m.anim) * k;
    }

    public static Module get(String name) {
        for (Module m : MODULES) if (m.name.equals(name)) return m;
        return null;
    }

    public static boolean on(String name) {
        for (Module m : MODULES) if (m.name.equals(name)) return m.enabled;
        return false;
    }
}
