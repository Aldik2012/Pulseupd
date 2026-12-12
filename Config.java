package dev.catalman.pulse;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Loads and saves Pulse settings without allowing one bad value to reset the rest. */
public final class Config {
    private static final String FILE_NAME = "pulse-visuals.properties";

    private Config() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    public static void load() {
        Path path = file();
        if (!Files.isRegularFile(path)) return; // first launch: keep defaults

        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            p.load(in);
        } catch (IOException e) {
            System.err.println("[Pulse] Could not read config: " + e.getMessage());
            return;
        }

        for (Module m : ModuleManager.MODULES) {
            String value = p.getProperty("module." + m.name);
            if (value != null) {
                if ("true".equalsIgnoreCase(value.trim())) m.enabled = true;
                else if ("false".equalsIgnoreCase(value.trim())) m.enabled = false;
            }
            m.anim = m.enabled ? 1f : 0f;
        }

        for (String n : HudLayout.ELEMENTS) {
            HudLayout.set(n,
                    integer(p, "pos." + n + ".dx", HudLayout.dx(n)),
                    integer(p, "pos." + n + ".dy", HudLayout.dy(n)));
        }

        ColorUtil.theme = boundedInt(p, "theme", ColorUtil.theme, 0, ColorUtil.NAMES.length - 1);
        HandSettings.swing = boundedInt(p, "swing", HandSettings.swing, 0, HandSettings.SWINGS.length - 1);
        HandSettings.preset = boundedInt(p, "hand", HandSettings.preset, 0, HandSettings.PRESETS.length - 1);
        Crosshair.style = boundedInt(p, "crosshair", Crosshair.style, 0, Crosshair.STYLES.length - 1);
        View.zoomLevel = boundedFloat(p, "zoom", View.zoomLevel, 1.5f, 8f);
        View.aspect = boundedFloat(p, "aspect", View.aspect, 0.6f, 1.6f);
        ColorUtil.speed = boundedFloat(p, "speed", ColorUtil.speed, 0.4f, 2.5f);
        ColorUtil.glow = boundedFloat(p, "glow", ColorUtil.glow, 0f, 2f);
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("config.version", "2");
        for (Module m : ModuleManager.MODULES) {
            p.setProperty("module." + m.name, Boolean.toString(m.enabled));
        }
        for (String n : HudLayout.ELEMENTS) {
            p.setProperty("pos." + n + ".dx", Integer.toString(HudLayout.dx(n)));
            p.setProperty("pos." + n + ".dy", Integer.toString(HudLayout.dy(n)));
        }
        p.setProperty("swing", Integer.toString(HandSettings.swing));
        p.setProperty("hand", Integer.toString(HandSettings.preset));
        p.setProperty("zoom", Float.toString(View.zoomLevel));
        p.setProperty("aspect", Float.toString(View.aspect));
        p.setProperty("crosshair", Integer.toString(Crosshair.style));
        p.setProperty("theme", Integer.toString(ColorUtil.theme));
        p.setProperty("speed", Float.toString(ColorUtil.speed));
        p.setProperty("glow", Float.toString(ColorUtil.glow));

        Path target = file();
        Path temporary = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            Files.createDirectories(target.getParent());
            try (OutputStream out = Files.newOutputStream(temporary)) {
                p.store(out, "Pulse Visuals settings");
            }
            try {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            System.err.println("[Pulse] Could not save config: " + e.getMessage());
            try { Files.deleteIfExists(temporary); } catch (IOException ignored) {}
        }
    }

    private static int integer(Properties p, String key, int fallback) {
        try { return Integer.parseInt(p.getProperty(key, Integer.toString(fallback)).trim()); }
        catch (RuntimeException ignored) { return fallback; }
    }

    private static int boundedInt(Properties p, String key, int fallback, int min, int max) {
        return Math.max(min, Math.min(max, integer(p, key, fallback)));
    }

    private static float boundedFloat(Properties p, String key, float fallback, float min, float max) {
        try {
            float value = Float.parseFloat(p.getProperty(key, Float.toString(fallback)).trim());
            if (!Float.isFinite(value)) return fallback;
            return Math.max(min, Math.min(max, value));
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }
}
