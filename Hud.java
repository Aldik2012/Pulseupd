package dev.catalman.pulse;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

public class Hud {
    public static int combo;
    public static long lastHit;
    public static LivingEntity target;

    private static final List<Module> SHOWN = new ArrayList<>();
    private static final Comparator<Module> BY_WIDTH = (a, b) -> b.width - a.width;
    private static LivingEntity lastShown;
    private static float shownHp;
    private static int frames, fps;
    private static long lastSec = System.currentTimeMillis();

    public static void drawPulse(DrawContext ctx, TextRenderer tr, String text, int x, int y) {
        drawPulse(ctx, tr, text, x, y, 255);
    }

    public static void drawPulse(DrawContext ctx, TextRenderer tr, String text, int x, int y, int alpha) {
        for (int i = 0; i < text.length(); i++) {
            String c = String.valueOf(text.charAt(i));
            ctx.drawTextWithShadow(tr, c, x, y, ColorUtil.alpha(ColorUtil.pulse(i * 0.35), alpha));
            x += tr.getWidth(c);
        }
    }

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;

        long now = System.currentTimeMillis();
        frames++;
        if (now - lastSec >= 1000) { fps = frames; frames = 0; lastSec = now; }

        ColorUtil.tick();
        ModuleManager.tick();
        HudLayout.beginFrame();

        TextRenderer tr = mc.textRenderer;
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();

        // Pulse glow on screen edges
        if (ModuleManager.on("Pulse Glow") && ColorUtil.glow > 0.02f) {
            int a = Math.max(0, Math.min(255, (int) ((40 + 35 * (Math.sin(now / 500.0) + 1) / 2) * ColorUtil.glow)));
            int c = ColorUtil.alpha(ColorUtil.pulse(0), a);
            ctx.fillGradient(0, 0, w, 26, c, 0x00000000);
            ctx.fillGradient(0, h - 26, w, h, 0x00000000, c);
        }

        PlayerListEntry selfEntry = mc.getNetworkHandler() != null
                ? mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid()) : null;
        int pingMs = selfEntry != null ? selfEntry.getLatency() : 0;

        // Watermark: rounded pill with icon, nick, ping and FPS (like the original)
        if (ModuleManager.on("Watermark")) {
            String nick = ModuleManager.on("Streamer Mode") ? "streamer" : mc.player.getName().getString();
            String pingS = pingMs + " ms", fpsS = fps + " FPS";
            int nw = tr.getWidth(nick), pw2 = tr.getWidth(pingS), fw2 = tr.getWidth(fpsS);
            int tw = 17 + nw + 9 + pw2 + 9 + fw2 + 8, th = 15;
            int x0 = (w - tw) / 2 + HudLayout.dx("Watermark"), y0 = 34 + HudLayout.dy("Watermark");
            HudLayout.bounds("Watermark", x0, y0, tw, th);
            Ui.roundRect(ctx, x0, y0, tw, th, 7, Ui.PANEL);
            Ui.roundRect(ctx, x0 + 4, y0 + 3, 9, 9, 4, ColorUtil.pulse(0));
            ctx.fill(x0 + 6, y0 + 6, x0 + 7, y0 + 9, 0xFFFFFFFF);
            ctx.fill(x0 + 8, y0 + 4, x0 + 9, y0 + 11, 0xFFFFFFFF);
            ctx.fill(x0 + 10, y0 + 7, x0 + 11, y0 + 9, 0xFFFFFFFF);
            int tx = x0 + 17;
            ctx.drawTextWithShadow(tr, nick, tx, y0 + 4, Ui.TEXT);
            tx += nw + 9;
            ctx.drawTextWithShadow(tr, pingS, tx, y0 + 4, Ui.MUTED);
            tx += pw2 + 9;
            ctx.drawTextWithShadow(tr, fpsS, tx, y0 + 4, Ui.MUTED);
        }

        // ArrayList with slide animation (starts lower so it doesn't hide under buttons)
        List<Module> shown = SHOWN;
        shown.clear();
        for (Module mod : ModuleManager.MODULES) {
            if (mod.anim > 0.02f && !mod.name.equals("ArrayList")) {
                if (mod.width < 0) mod.width = tr.getWidth(mod.name);
                shown.add(mod);
            }
        }
        if (ModuleManager.on("ArrayList")) {
            shown.sort(BY_WIDTH);
            int rx = w + HudLayout.dx("ArrayList");
            int top = 32 + HudLayout.dy("ArrayList");
            int y = top, i = 0;
            for (Module mod : shown) {
                int tw = mod.width + 8;
                int x = (int) (rx - tw * mod.anim);
                ctx.fill(x - 2, y, rx, y + 12, 0x90000000);
                ctx.fill(rx - 2, y, rx, y + 12, ColorUtil.pulse(i * 0.5));
                ctx.drawTextWithShadow(tr, mod.name, x + 2, y + 2, ColorUtil.pulse(i * 0.5));
                y += (int) (12 * mod.anim);
                i++;
            }
            if (!shown.isEmpty()) {
                int mw = shown.get(0).width + 10;
                HudLayout.bounds("ArrayList", rx - mw, top, mw, Math.max(12, y - top));
            }
        }

        // Info: FPS / ping
        if (ModuleManager.on("Info")) {
            PlayerListEntry e = mc.getNetworkHandler() != null
                    ? mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid()) : null;
            int ping = e != null ? e.getLatency() : 0;
            String s = "FPS " + fps + "  |  Ping " + ping + "ms";
            int tw = tr.getWidth(s) + 8;
            int ix = 4 + HudLayout.dx("Info"), iy = h - 16 + HudLayout.dy("Info");
            HudLayout.bounds("Info", ix, iy, tw, 12);
            Ui.roundRect(ctx, ix, iy, tw, 12, 3, Ui.PANEL);
            ctx.drawTextWithShadow(tr, s, ix + 5, iy + 2, Ui.TEXT);
        }

        // Coordinates
        if (ModuleManager.on("Coordinates")) {
            String s = ModuleManager.on("Streamer Mode") ? "XYZ  hidden"
                    : "XYZ  " + Math.round(mc.player.getX()) + "  " + Math.round(mc.player.getY()) + "  " + Math.round(mc.player.getZ());
            int tw = tr.getWidth(s) + 8;
            int cx = 4 + HudLayout.dx("Coordinates"), cy = h - 30 + HudLayout.dy("Coordinates");
            HudLayout.bounds("Coordinates", cx, cy, tw, 12);
            Ui.roundRect(ctx, cx, cy, tw, 12, 3, Ui.PANEL);
            ctx.drawTextWithShadow(tr, s, cx + 5, cy + 2, Ui.TEXT);
        }

        // Armor HUD: armor pieces with durability (vertical stack)
        if (ModuleManager.on("Armor HUD")) {
            boolean editing = mc.currentScreen instanceof HudEditScreen;
            int ax = w / 2 + 98 + HudLayout.dx("Armor HUD"), ay = h - 80 + HudLayout.dy("Armor HUD");
            HudLayout.bounds("Armor HUD", ax, ay, 46, 72);
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < 4; i++) {
                ItemStack st = mc.player.getEquippedStack(slots[i]);
                int yy = ay + i * 18;
                if (st.isEmpty()) {
                    if (editing) ctx.fill(ax, yy, ax + 46, yy + 16, 0x30FFFFFF);
                    continue;
                }
                Ui.roundRect(ctx, ax, yy, 46, 16, 3, Ui.PANEL);
                ctx.drawItem(st, ax + 3, yy);
                ctx.drawStackOverlay(tr, st, ax + 3, yy);
                if (st.isDamageable() && st.getMaxDamage() > 0) {
                    int pct = 100 - st.getDamage() * 100 / st.getMaxDamage();
                    ctx.drawTextWithShadow(tr, pct + "%", ax + 22, yy + 4,
                            ColorUtil.lerp(0xFFFF5555, 0xFF55FF88, pct / 100.0));
                }
            }
        }

        // Potions panel: active effects, level and remaining time
        if (ModuleManager.on("Effects HUD")) {
            Collection<StatusEffectInstance> fx = mc.player.getStatusEffects();
            boolean sample = fx.isEmpty() && mc.currentScreen instanceof HudEditScreen;
            if (!fx.isEmpty() || sample) {
                int ex = 4 + HudLayout.dx("Effects"), ey = h / 2 - 30 + HudLayout.dy("Effects");
                int rows = sample ? 1 : fx.size();
                int pw = 80;
                for (StatusEffectInstance se : fx) pw = Math.max(pw, tr.getWidth(effectLabel(se)) + 49);
                int ph = 14 + rows * 11 + 3;
                HudLayout.bounds("Effects", ex, ey, pw, ph);
                Ui.panel(ctx, ex, ey, pw, ph);
                Ui.header(ctx, tr, ex, ey, "Potions");
                int ry = ey + 14;
                if (sample) {
                    Ui.roundRect(ctx, ex + 6, ry + 3, 5, 5, 2, ColorUtil.pulse(0));
                    ctx.drawTextWithShadow(tr, "Speed II", ex + 15, ry + 1, Ui.TEXT);
                    ctx.drawTextWithShadow(tr, "0:30", ex + pw - 6 - tr.getWidth("0:30"), ry + 1, Ui.MUTED);
                }
                for (StatusEffectInstance se : fx) {
                    int dot = 0xFF000000 | se.getEffectType().value().getColor();
                    String time = effectTime(se);
                    Ui.roundRect(ctx, ex + 6, ry + 3, 5, 5, 2, dot);
                    ctx.drawTextWithShadow(tr, effectLabel(se), ex + 15, ry + 1, Ui.TEXT);
                    ctx.drawTextWithShadow(tr, time, ex + pw - 6 - tr.getWidth(time), ry + 1, Ui.MUTED);
                    ry += 11;
                }
            }
        }

        // Cooldowns panel: items on cooldown (ender pearl, chorus fruit, ...) with a progress bar
        if (ModuleManager.on("Cooldowns HUD")) {
            if (CD_STACKS == null) {
                CD_STACKS = new ItemStack[] {
                    new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.CHORUS_FRUIT),
                    new ItemStack(Items.GOLDEN_APPLE), new ItemStack(Items.ENCHANTED_GOLDEN_APPLE),
                    new ItemStack(Items.SHIELD), new ItemStack(Items.WIND_CHARGE)
                };
            }
            boolean editing = mc.currentScreen instanceof HudEditScreen;
            int count = 0;
            float[] prog = new float[CD_STACKS.length];
            for (int i = 0; i < CD_STACKS.length; i++) {
                prog[i] = mc.player.getItemCooldownManager().getCooldownProgress(CD_STACKS[i], 0f);
                if (prog[i] > 0f) count++;
            }
            boolean sample = count == 0 && editing;
            if (count > 0 || sample) {
                int rows = sample ? 1 : count;
                int pw = 100, ph = 14 + rows * 18 + 3;
                int cdx = 110 + HudLayout.dx("Cooldowns"), cdy = h / 2 - 30 + HudLayout.dy("Cooldowns");
                HudLayout.bounds("Cooldowns", cdx, cdy, pw, ph);
                Ui.panel(ctx, cdx, cdy, pw, ph);
                Ui.header(ctx, tr, cdx, cdy, "Cooldowns");
                int ry = cdy + 14;
                for (int i = 0; i < CD_STACKS.length; i++) {
                    float p = sample ? (i == 0 ? 0.6f : 0f) : prog[i];
                    if (p <= 0f) continue;
                    ctx.drawItem(CD_STACKS[i], cdx + 4, ry);
                    ctx.drawTextWithShadow(tr, CD_STACKS[i].getName().getString(), cdx + 23, ry + 1, Ui.TEXT);
                    int bx = cdx + 23, bw = pw - 29;
                    ctx.fill(bx, ry + 11, bx + bw, ry + 13, 0xFF1D1D26);
                    ctx.fillGradient(bx, ry + 11, bx + (int) (bw * p), ry + 13, ColorUtil.pulse(0), ColorUtil.pulse(1.5));
                    ry += 18;
                }
            }
        }

        // Keystrokes: WASD, space and mouse buttons
        if (ModuleManager.on("Keystrokes")) {
            int kx = w - 58 + HudLayout.dx("Keystrokes"), ky = h - 92 + HudLayout.dy("Keystrokes");
            HudLayout.bounds("Keystrokes", kx, ky, 54, 62);
            key(ctx, tr, kx + 19, ky, 16, 16, "W", mc.options.forwardKey.isPressed());
            key(ctx, tr, kx, ky + 18, 16, 16, "A", mc.options.leftKey.isPressed());
            key(ctx, tr, kx + 19, ky + 18, 16, 16, "S", mc.options.backKey.isPressed());
            key(ctx, tr, kx + 38, ky + 18, 16, 16, "D", mc.options.rightKey.isPressed());
            key(ctx, tr, kx, ky + 36, 54, 11, "SPACE", mc.options.jumpKey.isPressed());
            key(ctx, tr, kx, ky + 49, 26, 13, "LMB", mc.options.attackKey.isPressed());
            key(ctx, tr, kx + 28, ky + 49, 26, 13, "RMB", mc.options.useKey.isPressed());
        }

        // Saturation HUD: hidden saturation next to the hunger bar
        if (ModuleManager.on("Saturation HUD")) {
            float sat = mc.player.getHungerManager().getSaturationLevel();
            String label = "Saturation ";
            String val = String.valueOf(Math.round(sat * 10) / 10.0);
            int tw = tr.getWidth(label + val) + 10;
            int sx = w / 2 + 10 + HudLayout.dx("Saturation"), sy = h - 56 + HudLayout.dy("Saturation");
            HudLayout.bounds("Saturation", sx, sy, tw, 12);
            Ui.roundRect(ctx, sx, sy, tw, 12, 3, Ui.PANEL);
            ctx.drawTextWithShadow(tr, label, sx + 5, sy + 2, Ui.MUTED);
            ctx.drawTextWithShadow(tr, val, sx + 5 + tr.getWidth(label), sy + 2, Ui.TEXT);
        }

        // Combo counter
        if (ModuleManager.on("Combo") && combo > 0) {
            if (now - lastHit > 3000) {
                combo = 0;
            } else {
                long left = 3000 - (now - lastHit);
                int ca = left < 600 ? (int) (255 * left / 600) : 255;
                if (ca >= 8) {
                    String s = "Combo x" + combo;
                    drawPulse(ctx, tr, s, w / 2 - tr.getWidth(s) / 2, h / 2 + 16, ca);
                }
            }
        }

        // Target HUD: name + animated health bar
        if (ModuleManager.on("Target HUD")) {
            LivingEntity t = null;
            Entity te = mc.targetedEntity;
            if (te instanceof LivingEntity && te.isAlive()) {
                t = (LivingEntity) te;
            } else if (target != null && target.isAlive() && now - lastHit < 4000) {
                t = target;
            }
            boolean preview = t == null && mc.currentScreen instanceof HudEditScreen;
            if (t != null || preview) {
                float hp = preview ? 20f : t.getHealth();
                float max = preview ? 20f : Math.max(1f, t.getMaxHealth());
                if (preview) {
                    shownHp = hp;
                } else {
                    if (t != lastShown) { lastShown = t; shownHp = hp; }
                    shownHp += (hp - shownHp) * 0.15f;
                }
                String name = preview ? "Preview" : t.getName().getString();
                String hpText = (int) Math.ceil(hp) + " HP  " + (preview ? "0" : String.valueOf(Math.round(mc.player.distanceTo(t) * 10) / 10.0)) + "m";
                int pw = Math.max(110, tr.getWidth(name) + tr.getWidth(hpText) + 22);
                int x = w / 2 + 34 + HudLayout.dx("Target HUD"), y = h / 2 + 10 + HudLayout.dy("Target HUD");
                HudLayout.bounds("Target HUD", x, y, pw, 30);
                Ui.panel(ctx, x, y, pw, 30);
                ctx.drawTextWithShadow(tr, name, x + 5, y + 5, 0xFFFFFFFF);
                int bx = x + 5, by = y + 18, bw = pw - 10;
                ctx.fill(bx, by, bx + bw, by + 6, 0xFF2A2A33);
                int fw = (int) (bw * Math.max(0f, Math.min(1f, shownHp / max)));
                ctx.fillGradient(bx, by, bx + fw, by + 6, ColorUtil.pulse(0), ColorUtil.pulse(1.5));
                ctx.drawTextWithShadow(tr, hpText, x + pw - 5 - tr.getWidth(hpText), y + 5, ColorUtil.pulse(1));
            }
        }

        // Toasts (when ClickGUI is open it draws them itself, above its dim layer)
        if (!(mc.currentScreen instanceof ClickGuiScreen)) Notifications.render(ctx, tr, w, 52);
    }

    private static void key(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String label, boolean pressed) {
        Ui.roundRect(ctx, x, y, w, h, 2, pressed ? ColorUtil.pulse(x * 0.05) : Ui.PANEL);
        ctx.drawTextWithShadow(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - 8) / 2 + 1,
                pressed ? 0xFF0B0B10 : Ui.MUTED);
    }

    /** The entity we are looking at, or the last one we hit within the last 4 seconds. */
    public static LivingEntity currentTarget(MinecraftClient mc) {
        Entity te = mc.targetedEntity;
        if (te instanceof LivingEntity && te.isAlive()) return (LivingEntity) te;
        if (target != null && target.isAlive() && System.currentTimeMillis() - lastHit < 4000) return target;
        return null;
    }

    private static float hbX = -1f;
    private static long hbLast = System.currentTimeMillis();

    private static ItemStack[] CD_STACKS;
    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private static String effectLabel(StatusEffectInstance se) {
        int lvl = se.getAmplifier();
        String r = lvl >= 0 && lvl < ROMAN.length ? ROMAN[lvl] : String.valueOf(lvl + 1);
        return se.getEffectType().value().getName().getString() + " " + r;
    }

    private static String effectTime(StatusEffectInstance se) {
        if (se.isInfinite()) return "inf";
        int sec = se.getDuration() / 20;
        return (sec / 60) + ":" + (sec % 60 < 10 ? "0" : "") + (sec % 60);
    }

    /** Pulse accent drawn on top of the vanilla hotbar: selected-slot outline, glow and a gradient line. */
    public static void renderHotbarAccent(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        ColorUtil.tick();
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();
        int slot = mc.player.getInventory().getSelectedSlot();
        // smooth slide of the selector between slots
        int tx = w / 2 - 91 - 1 + slot * 20;
        long nowMs = System.currentTimeMillis();
        float dt = Math.min(0.1f, (nowMs - hbLast) / 1000f);
        hbLast = nowMs;
        if (hbX < 0f || Math.abs(hbX - tx) > 400f) hbX = tx;
        hbX += (tx - hbX) * (1f - (float) Math.exp(-dt * 20f));
        int x = Math.round(hbX);
        int y = h - 23;
        int c = ColorUtil.pulse(0);
        ctx.fillGradient(x + 2, y - 8, x + 22, y, 0x00000000, ColorUtil.fade(c, 0.35f));
        ctx.fill(x, y, x + 24, y + 1, c);
        ctx.fill(x, y + 22, x + 24, y + 23, c);
        ctx.fill(x, y, x + 1, y + 23, c);
        ctx.fill(x + 23, y, x + 24, y + 23, c);
        // thin gradient line above the whole hotbar
        int lx = w / 2 - 91;
        for (int i = 0; i < 14; i++) {
            ctx.fill(lx + i * 13, h - 25, lx + Math.min(182, (i + 1) * 13), h - 24, ColorUtil.pulse(i * 0.3));
        }
    }
}
