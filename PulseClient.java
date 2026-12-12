package dev.catalman.pulse;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.Random;

public class PulseClient implements ClientModInitializer {
    public static KeyBinding guiKey;
    private static final Random RNG = new Random();

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        Config.load();

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.MISC_OVERLAYS, Identifier.of("pulse", "hud"), Hud::render);

        // 3D visuals drawn in the world (rings, bubbles, block overlay, trails, ...)
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(World3D::render);
        // our block overlay replaces the vanilla black outline while it is enabled
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outlineRenderState) -> !ModuleManager.on("Block Overlay"));

        // Custom crosshair replaces the vanilla one only while the module is on
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (ctx, tickCounter) -> {
            if (ModuleManager.on("Crosshair")) Crosshair.render(ctx);
            else original.render(ctx, tickCounter);
        });

        // Wrap the vanilla hotbar: draw it as usual, then add the Pulse accent on top
        HudElementRegistry.replaceElement(VanillaHudElements.HOTBAR, original -> (ctx, tickCounter) -> {
            original.render(ctx, tickCounter);
            if (ModuleManager.on("Hotbar Accent")) Hud.renderHotbarAccent(ctx);
        });

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("pulse", "main"));
        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.pulse.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        View.zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.pulse.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (guiKey.wasPressed()) client.setScreen(new ClickGuiScreen());
            JumpCircles.tick(client);
            Effects.tick(client);
        });

        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            // Pause menu: "Pulse" button opens the ClickGUI (touch friendly)
            if (screen instanceof GameMenuScreen) {
                Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Pulse"),
                        b -> client.setScreen(new ClickGuiScreen())).dimensions(6, 6, 60, 20).build());
            }
            // Inventories and containers: extra dark dim behind the window
            if (screen instanceof HandledScreen) {
                ScreenEvents.beforeRender(screen).register((s, ctx, mx, my, td) -> {
                    if (ModuleManager.on("Screen Dim")) ctx.fill(0, 0, s.width, s.height, 0xAA000000);
                });
            }
            // Main menu: pulse decoration
            if (screen instanceof TitleScreen) {
                ScreenEvents.afterRender(screen).register((s, ctx, mx, my, td) -> {
                    if (!ModuleManager.on("Menu Decor")) return;
                    ColorUtil.tick();
                    TextRenderer tr = client.textRenderer;
                    int sw = s.width, sh = s.height;
                    ctx.fillGradient(0, 0, sw, 34, ColorUtil.alpha(ColorUtil.pulse(0), 110), 0x00000000);
                    ctx.fillGradient(0, sh - 34, sw, sh, 0x00000000, ColorUtil.alpha(ColorUtil.pulse(2), 110));
                    String t = "Pulse Visuals";
                    Hud.drawPulse(ctx, tr, t, sw / 2 - tr.getWidth(t) / 2, 8);
                    String by = "by catalman";
                    ctx.drawTextWithShadow(tr, by, sw / 2 - tr.getWidth(by) / 2, 20, 0xFFAAAAAA);
                });
            }
        });

        // Visual only: combo counter, target tracking, particles on hit
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient()) {
                Hud.combo++;
                Hud.lastHit = System.currentTimeMillis();
                if (entity instanceof LivingEntity) Hud.target = (LivingEntity) entity;
                if (ModuleManager.on("Hit Bubble")) Effects.hitBubble(entity);
                if (ModuleManager.on("Hit Sound")) {
                    world.playSoundClient(player.getX(), player.getY(), player.getZ(),
                            SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.6f, 1.5f, false);
                }
                if (ModuleManager.on("Hit Particles")) {
                    for (int i = 0; i < 10; i++) {
                        world.addParticleClient(ParticleTypes.ENCHANTED_HIT,
                                entity.getX() + (RNG.nextDouble() - 0.5),
                                entity.getY() + entity.getHeight() * RNG.nextDouble(),
                                entity.getZ() + (RNG.nextDouble() - 0.5),
                                0, 0.1, 0);
                    }
                }
            }
            return ActionResult.PASS;
        });
    }
}
