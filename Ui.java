package dev.catalman.pulse;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Shared drawing helpers: near-black rounded panels like the original Pulse Visuals HUD. */
public class Ui {
    public static final int PANEL = 0xE60B0B10;
    public static final int TEXT = 0xFFEDEDF5;
    public static final int MUTED = 0xFF8C8C9C;

    public static void roundRect(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) {
            ctx.fill(x, y, x + w, y + h, color);
            return;
        }
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
            ctx.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            ctx.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
        ctx.fill(x, y + r, x + w, y + h - r, color);
    }

    public static void panel(DrawContext ctx, int x, int y, int w, int h) {
        roundRect(ctx, x, y, w, h, 3, PANEL);
    }

    /** Panel title: small accent icon + white title. Header height is 14. */
    public static void header(DrawContext ctx, TextRenderer tr, int x, int y, String title) {
        roundRect(ctx, x + 5, y + 4, 6, 6, 3, ColorUtil.pulse(0));
        ctx.drawTextWithShadow(tr, title, x + 15, y + 3, TEXT);
    }
}
