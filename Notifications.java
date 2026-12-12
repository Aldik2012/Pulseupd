package dev.catalman.pulse;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

public class Notifications {
    private static final class Toast {
        final String text;
        final long born;
        Toast(String text, long born) { this.text = text; this.born = born; }
    }

    private static final List<Toast> LIST = new ArrayList<>();
    private static final long IN = 180, HOLD = 1700, OUT = 350;

    public static void push(String text) {
        long now = System.currentTimeMillis();
        for (int i = LIST.size() - 1; i >= 0; i--) if (LIST.get(i).text.equals(text)) LIST.remove(i);
        LIST.add(new Toast(text, now));
        if (LIST.size() > 4) LIST.remove(0);
    }

    /** Draws toasts stacked downwards from topY, centered horizontally. */
    public static void render(DrawContext ctx, TextRenderer tr, int w, int topY) {
        if (LIST.isEmpty()) return;
        long now = System.currentTimeMillis();
        for (int i = LIST.size() - 1; i >= 0; i--) {
            if (now - LIST.get(i).born > IN + HOLD + OUT) LIST.remove(i);
        }
        int y = topY;
        for (Toast t : LIST) {
            long age = now - t.born;
            float a;
            if (age < IN) a = age / (float) IN;
            else if (age > IN + HOLD) a = 1f - (age - IN - HOLD) / (float) OUT;
            else a = 1f;
            a = Math.max(0f, Math.min(1f, a));
            float e = 1f - (1f - a) * (1f - a);
            int al = (int) (255 * e);
            if (al >= 8) {
                int tw = tr.getWidth(t.text) + 16;
                int x = (w - tw) / 2;
                int yy = y + (int) ((1f - e) * -6f);
                ctx.fill(x, yy, x + tw, yy + 14, ColorUtil.alpha(0x101018, (int) (200 * e)));
                ctx.fill(x, yy + 13, x + tw, yy + 14, ColorUtil.alpha(ColorUtil.pulse(0), al));
                ctx.drawTextWithShadow(tr, t.text, x + 8, yy + 3, ColorUtil.alpha(0xFFFFFF, al));
            }
            y += 17;
        }
    }
}
