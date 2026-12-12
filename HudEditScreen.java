package dev.catalman.pulse;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class HudEditScreen extends Screen {
    private static final int BTN_W = 56, BTN_H = 16;

    private String dragging;
    private double accX, accY;

    public HudEditScreen() {
        super(Text.literal("HUD layout"));
    }

    @Override
    public boolean shouldPause() { return false; }

    // keep the game (and the HUD we are editing) visible, no vanilla blur
    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {}

    private int doneX() { return width / 2 - BTN_W - 3; }
    private int resetX() { return width / 2 + 3; }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        ColorUtil.tick();
        ctx.fill(0, 0, width, height, 0x40000000);

        for (String n : HudLayout.ELEMENTS) {
            int[] b = HudLayout.boundsOf(n);
            if (b == null) continue;
            boolean active = n.equals(dragging);
            int c = ColorUtil.fade(active ? ColorUtil.pulse(0) : 0xFFFFFFFF, active ? 1f : 0.55f);
            ctx.fill(b[0] - 1, b[1] - 1, b[0] + b[2] + 1, b[1], c);
            ctx.fill(b[0] - 1, b[1] + b[3], b[0] + b[2] + 1, b[1] + b[3] + 1, c);
            ctx.fill(b[0] - 1, b[1], b[0], b[1] + b[3], c);
            ctx.fill(b[0] + b[2], b[1], b[0] + b[2] + 1, b[1] + b[3], c);
            int ly = b[1] > 12 ? b[1] - 10 : b[1] + b[3] + 2;
            ctx.drawTextWithShadow(textRenderer, n, b[0], ly, active ? ColorUtil.pulse(1) : 0xFFCCCCDD);
        }

        // buttons
        drawButton(ctx, doneX(), "Done", mx, my);
        drawButton(ctx, resetX(), "Reset", mx, my);

        String hint = "Drag elements to move them";
        ctx.drawTextWithShadow(textRenderer, hint, (width - textRenderer.getWidth(hint)) / 2, 26, 0xFF9999AA);
    }

    private void drawButton(DrawContext ctx, int x, String label, int mx, int my) {
        boolean hov = in(mx, my, x, 6, BTN_W, BTN_H);
        ctx.fill(x, 6, x + BTN_W, 6 + BTN_H, hov ? 0xE0252535 : 0xE0101018);
        ctx.fill(x, 6, x + BTN_W, 8, ColorUtil.pulse(x * 0.01));
        ctx.drawTextWithShadow(textRenderer, label, x + (BTN_W - textRenderer.getWidth(label)) / 2, 11, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (in(mx, my, doneX(), 6, BTN_W, BTN_H)) {
            Config.save();
            MinecraftClient.getInstance().setScreen(new ClickGuiScreen());
            return true;
        }
        if (in(mx, my, resetX(), 6, BTN_W, BTN_H)) {
            HudLayout.reset();
            Config.save();
            Notifications.push("HUD layout reset");
            return true;
        }
        dragging = null;
        for (int i = HudLayout.ELEMENTS.length - 1; i >= 0; i--) {
            String n = HudLayout.ELEMENTS[i];
            int[] b = HudLayout.boundsOf(n);
            if (b != null && in(mx, my, b[0] - 3, b[1] - 3, b[2] + 6, b[3] + 6)) {
                dragging = n;
                accX = 0;
                accY = 0;
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging == null) return super.mouseDragged(click, offsetX, offsetY);
        int[] b = HudLayout.boundsOf(dragging);
        if (b == null) return true;
        accX += offsetX;
        accY += offsetY;
        int mvx = (int) accX, mvy = (int) accY;
        accX -= mvx;
        accY -= mvy;
        // keep the element fully on screen
        mvx = Math.max(-b[0], Math.min(width - b[2] - b[0], mvx));
        mvy = Math.max(-b[1], Math.min(height - b[3] - b[1], mvy));
        HudLayout.set(dragging, HudLayout.dx(dragging) + mvx, HudLayout.dy(dragging) + mvy);
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null) {
            dragging = null;
            Config.save();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public void close() {
        Config.save();
        MinecraftClient.getInstance().setScreen(new ClickGuiScreen());
    }
}
