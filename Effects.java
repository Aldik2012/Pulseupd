package dev.catalman.pulse;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.particle.DustParticleEffect;

import java.util.Random;

/** Small particle effects (ambient sparks). The big 3D visuals live in World3D. */
public class Effects {
    private static final Random RNG = new Random();
    private static int tickCount;

    /** Hit Bubble: handled by the 3D renderer. */
    public static void hitBubble(Entity e) {
        World3D.bubble(e);
    }

    private static int color(int i) {
        return ColorUtil.THEMES[ColorUtil.theme][i & 1] & 0xFFFFFF;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        tickCount++;
        World3D.tick(mc);

        // World Particles: sparse ambient sparks around the player
        if (ModuleManager.on("World Particles") && tickCount % 3 == 0) {
            for (int i = 0; i < 2; i++) {
                mc.world.addParticleClient(new DustParticleEffect(color(RNG.nextInt(2)), 0.7f),
                        mc.player.getX() + (RNG.nextDouble() - 0.5) * 16, mc.player.getY() + RNG.nextDouble() * 5,
                        mc.player.getZ() + (RNG.nextDouble() - 0.5) * 16, 0, 0, 0);
            }
        }
    }
}
