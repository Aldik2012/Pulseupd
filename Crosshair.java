package dev.catalman.pulse;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public class Crosshair {
    public static final String[] STYLES = {"Cross", "Dot", "Circle"};
    public static int style = 0;

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        ColorUtil.tick();
        int cx = mc.getWindow().getScaledWidth() / 2;
        int cy = mc.getWindow().getScaledHeight() / 2;
        int c = ColorUtil.pulse(0);
        int shadow = 0x90000000;

        if (style == 0) { // cross with a gap in the middle
            arm(ctx, cx - 7, cy, cx - 2, cy + 1, c, shadow);
            arm(ctx, cx + 2, cy, cx + 7, cy + 1, c, shadow);
            arm(ctx, cx, cy - 7, cx + 1, cy - 2, c, shadow);
            arm(ctx, cx, cy + 2, cx + 1, cy + 7, c, shadow);
        } else if (style == 1) { // dot
            Ui.roundRect(ctx, cx - 2, cy - 2, 5, 5, 2, shadow);
            Ui.roundRect(ctx, cx - 1, cy - 1, 3, 3, 1, c);
        } else { // ring
            for (int i = 0; i < 20; i++) {
                double a = i * Math.PI * 2 / 20;
                int px = cx + (int) Math.round(Math.cos(a) * 5);
                int py = cy + (int) Math.round(Math.sin(a) * 5);
                ctx.fill(px, py, px + 1, py + 1, ColorUtil.pulse(i * 0.3));
            }
        }

        // attack cooldown: thin bar under the crosshair, only while recharging
        float cd = mc.player.getAttackCooldownProgress(0f);
        if (cd < 1f) {
            int bw = 20, bx = cx - bw / 2, by = cy + 11;
            ctx.fill(bx, by, bx + bw, by + 1, 0x90000000);
            ctx.fill(bx, by, bx + (int) (bw * cd), by + 1, c);
        }
    }

    private static void arm(DrawContext ctx, int x1, int y1, int x2, int y2, int c, int shadow) {
        ctx.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, shadow);
        ctx.fill(x1, y1, x2, y2, c);
    }
}
