package dev.catalman.pulse;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class ClickGuiScreen extends Screen {
    private static final String[] PANELS = {"Hud", "Effects", "World", "Theme", "Settings"};
    private static final String[] SLIDERS = {"Pulse speed", "Glow", "Zoom", "Aspect"};
    private static final String[] ACTIONS = {"Edit HUD layout", "Reset HUD layout"};
    private static final float[] S_MIN = {0.4f, 0f, 1.5f, 0.6f};
    private static final float[] S_MAX = {2.5f, 2f, 8f, 1.6f};
    private static final int PW = 116, GAP = 4, TOP = 36, HEAD = 18, RH = 18, SH = 26;

    private final long opened = System.currentTimeMillis();
    private final float[][] hover = new float[PANELS.length][12];
    private final float[] themeAnim = new float[ColorUtil.NAMES.length];
    private long lastFrame = opened;

    public ClickGuiScreen() {
        super(Text.literal("Pulse"));
        themeAnim[ColorUtil.theme] = 1f;
    }

    @Override
    public boolean shouldPause() { return false; }

    // no vanilla blur, we draw our own dim
    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {}

    // ---------- layout: one row of panels, or 2x2 grid on narrow (phone) screens
    private boolean grid() { return width < PANELS.length * (PW + GAP) + 24; }

    private boolean isSettings(int p) { return PANELS[p].equals("Settings"); }

    private int rowH(int p, int i) { return isSettings(p) && i < SLIDERS.length ? SH : RH; }

    private int rowOff(int p, int i) {
        int o = 0;
        for (int k = 0; k < i; k++) o += rowH(p, k);
        return o;
    }

    private int panelH(int p) { return HEAD + rowOff(p, rows(p).size()); }

    private int px(int p) {
        if (!grid()) {
            int total = PANELS.length * (PW + GAP) - GAP;
            return (width - total) / 2 + p * (PW + GAP);
        }
        int total = 2 * (PW + GAP) - GAP;
        return (width - total) / 2 + (p % 2) * (PW + GAP);
    }

    private int py(int p) {
        if (!grid() || p < 2) return TOP;
        return TOP + Math.max(panelH(0), panelH(1)) + GAP;
    }

    private List<String> rows(int p) {
        List<String> r = new ArrayList<>();
        String panel = PANELS[p];
        if (panel.equals("Theme")) {
            for (String n : ColorUtil.NAMES) r.add(n);
        } else if (panel.equals("Settings")) {
            for (String n : SLIDERS) r.add(n);
            for (String n : ACTIONS) r.add(n);
            r.add("Crosshair: " + Crosshair.STYLES[Crosshair.style]);
            r.add("Swing: " + HandSettings.SWINGS[HandSettings.swing]);
            r.add("Hand: " + HandSettings.PRESETS[HandSettings.preset]);
        } else {
            for (Module m : ModuleManager.MODULES) if (m.category.equals(panel)) r.add(m.name);
        }
        return r;
    }

    private static float sliderValue(int i) {
        if (i == 0) return ColorUtil.speed;
        if (i == 1) return ColorUtil.glow;
        return i == 2 ? View.zoomLevel : View.aspect;
    }

    private static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }

    private static void setSlider(int i, float v) {
        if (i == 0) ColorUtil.speed = v;
        else if (i == 1) ColorUtil.glow = v;
        else if (i == 2) View.zoomLevel = v;
        else View.aspect = v;
    }

    // ---------- render
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long now = System.currentTimeMillis();
        ColorUtil.tick();
        ModuleManager.tick();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        float hk = 1f - (float) Math.exp(-dt * 16f);
        float t = now - opened;

        ctx.fill(0, 0, width, height, ((int) (Math.min(1f, t / 250f) * 140) << 24));

        // close button
        ctx.fill(width - 26, 6, width - 6, 26, 0xE0101018);
        ctx.fill(width - 26, 6, width - 6, 8, ColorUtil.pulse(0));
        ctx.drawTextWithShadow(textRenderer, "X", width - 19, 13, 0xFFFFFFFF);

        for (int p = 0; p < PANELS.length; p++) {
            float pa = clamp01((t - p * 45f) / 260f);
            float e = 1f - (1f - pa) * (1f - pa) * (1f - pa);
            if (e < 0.05f) continue;

            int x = px(p);
            int y = py(p) + (int) ((1f - e) * -14f);
            List<String> rows = rows(p);
            ctx.fill(x, y, x + PW, y + HEAD, ColorUtil.fade(0xE0101018, e));
            ctx.fill(x, y, x + PW, y + 2, ColorUtil.fade(ColorUtil.pulse(p), e));
            ctx.drawTextWithShadow(textRenderer, PANELS[p], x + 6, y + 6, ColorUtil.fade(ColorUtil.pulse(p), e));

            for (int i = 0; i < rows.size(); i++) {
                int rh = rowH(p, i);
                int ry = y + HEAD + rowOff(p, i);
                boolean hov = mx >= x && mx < x + PW && my >= ry && my < ry + rh;
                hover[p][i] += ((hov ? 1f : 0f) - hover[p][i]) * hk;
                int bg = (ColorUtil.lerp(0xFF181822, 0xFF252535, hover[p][i]) & 0xFFFFFF) | 0xE0000000;
                ctx.fill(x, ry, x + PW, ry + rh, ColorUtil.fade(bg, e));
                double ph = i * 0.5;

                if (PANELS[p].equals("Theme")) {
                    float target = ColorUtil.theme == i ? 1f : 0f;
                    themeAnim[i] += (target - themeAnim[i]) * hk;
                    float a = themeAnim[i];
                    if (a > 0.02f) ctx.fill(x, ry, x + 2, ry + rh, ColorUtil.fade(ColorUtil.pulse(ph), e * a));
                    ctx.drawTextWithShadow(textRenderer, rows.get(i), x + 8, ry + 5,
                            ColorUtil.fade(ColorUtil.lerp(0xFFAAAAAA, ColorUtil.pulse(ph), a), e));
                    int sx = x + PW - 26;
                    ctx.fill(sx, ry + 5, sx + 9, ry + 13, ColorUtil.fade(ColorUtil.THEMES[i][0], e));
                    ctx.fill(sx + 9, ry + 5, sx + 18, ry + 13, ColorUtil.fade(ColorUtil.THEMES[i][1], e));
                } else if (isSettings(p) && i < SLIDERS.length) {
                    float v = sliderValue(i);
                    float n = clamp01((v - S_MIN[i]) / (S_MAX[i] - S_MIN[i]));
                    String val = i == 1 ? Math.round(v * 100) + "%" : i == 3 ? String.valueOf(Math.round(v * 100) / 100.0) : (Math.round(v * 10) / 10.0) + "x";
                    ctx.drawTextWithShadow(textRenderer, rows.get(i), x + 8, ry + 4, ColorUtil.fade(0xFFAAAAAA, e));
                    ctx.drawTextWithShadow(textRenderer, val, x + PW - 8 - textRenderer.getWidth(val), ry + 4,
                            ColorUtil.fade(ColorUtil.pulse(ph), e));
                    int tx = x + 8, tw = PW - 16;
                    int fw = (int) (tw * n);
                    ctx.fill(tx, ry + 16, tx + tw, ry + 20, ColorUtil.fade(0xFF2A2A33, e));
                    if (fw > 0) ctx.fillGradient(tx, ry + 16, tx + fw, ry + 20,
                            ColorUtil.fade(ColorUtil.pulse(0), e), ColorUtil.fade(ColorUtil.pulse(1.5), e));
                    ctx.fill(tx + fw - 1, ry + 14, tx + fw + 2, ry + 22, ColorUtil.fade(0xFFFFFFFF, e));
                } else if (isSettings(p)) {
                    // action row (opens the HUD editor / resets the layout)
                    ctx.drawTextWithShadow(textRenderer, rows.get(i), x + 8, ry + 5,
                            ColorUtil.fade(ColorUtil.lerp(0xFFAAAAAA, ColorUtil.pulse(ph), hover[p][i]), e));
                    ctx.drawTextWithShadow(textRenderer, ">", x + PW - 14, ry + 5,
                            ColorUtil.fade(ColorUtil.pulse(ph + 1), e));
                } else {
                    Module mod = ModuleManager.get(rows.get(i));
                    float a = mod == null ? 0f : mod.anim;
                    if (a > 0.02f) ctx.fill(x, ry, x + 2, ry + rh, ColorUtil.fade(ColorUtil.pulse(ph), e * a));
                    ctx.drawTextWithShadow(textRenderer, rows.get(i), x + 8, ry + 5,
                            ColorUtil.fade(ColorUtil.lerp(0xFFAAAAAA, ColorUtil.pulse(ph), a), e));
                    // toggle switch with sliding knob
                    int sx = x + PW - 26, sy = ry + 5;
                    ctx.fill(sx, sy, sx + 18, sy + 8,
                            ColorUtil.fade(ColorUtil.lerp(0xFF2A2A33, ColorUtil.pulse(ph + 1), a), e));
                    int kx = sx + 1 + (int) (10 * a);
                    ctx.fill(kx, sy + 1, kx + 6, sy + 7, ColorUtil.fade(0xFFFFFFFF, e));
                }
            }
        }

        // footer hint + toasts
        String hint = "Pulse Visuals";
        String tip = "  |  tap a row to change";
        int fx = (width - textRenderer.getWidth(hint + tip)) / 2;
        Hud.drawPulse(ctx, textRenderer, hint, fx, height - 14, 255);
        ctx.drawTextWithShadow(textRenderer, tip, fx + textRenderer.getWidth(hint), height - 14, 0xFF777788);
        Notifications.render(ctx, textRenderer, width, height - 60);
    }

    // ---------- input (tap/click only: works the same on touch)
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (mx >= width - 26 && mx <= width - 6 && my >= 6 && my <= 26) { close(); return true; }

        for (int p = 0; p < PANELS.length; p++) {
            int x = px(p);
            List<String> rows = rows(p);
            for (int i = 0; i < rows.size(); i++) {
                int rh = rowH(p, i);
                int ry = py(p) + HEAD + rowOff(p, i);
                if (mx < x || mx >= x + PW || my < ry || my >= ry + rh) continue;

                if (PANELS[p].equals("Theme")) {
                    ColorUtil.theme = i;
                    Notifications.push("Theme: " + ColorUtil.NAMES[i]);
                } else if (isSettings(p) && i < SLIDERS.length) {
                    float n = clamp01((float) ((mx - (x + 8)) / (PW - 16)));
                    float v = S_MIN[i] + (S_MAX[i] - S_MIN[i]) * n;
                    setSlider(i, Math.round(v * 20f) / 20f); // snap to 0.05
                } else if (isSettings(p)) {
                    if (i == SLIDERS.length) {
                        Config.save();
                        MinecraftClient.getInstance().setScreen(new HudEditScreen());
                        return true;
                    }
                    if (i == SLIDERS.length + 1) {
                        HudLayout.reset();
                        Notifications.push("HUD layout reset");
                    } else if (i == SLIDERS.length + 3) {
                        HandSettings.swing = (HandSettings.swing + 1) % HandSettings.SWINGS.length;
                        Notifications.push("Swing: " + HandSettings.SWINGS[HandSettings.swing]
                                + (ModuleManager.on("Custom Hand") ? "" : " (enable Custom Hand)"));
                    } else if (i == SLIDERS.length + 4) {
                        HandSettings.preset = (HandSettings.preset + 1) % HandSettings.PRESETS.length;
                        Notifications.push("Hand: " + HandSettings.PRESETS[HandSettings.preset]
                                + (ModuleManager.on("Custom Hand") ? "" : " (enable Custom Hand)"));
                    } else {
                        Crosshair.style = (Crosshair.style + 1) % Crosshair.STYLES.length;
                        Notifications.push("Crosshair: " + Crosshair.STYLES[Crosshair.style]
                                + (ModuleManager.on("Crosshair") ? "" : " (enable Crosshair)"));
                    }
                } else {
                    Module mod = ModuleManager.get(rows.get(i));
                    if (mod != null) {
                        mod.toggle();
                        Notifications.push(mod.name + (mod.enabled ? " enabled" : " disabled"));
                    }
                }
                Config.save();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }
}
