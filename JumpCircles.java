package dev.catalman.pulse;

import net.minecraft.client.MinecraftClient;

/** Detects a jump and hands it to World3D, which draws the expanding 3D rings. */
public class JumpCircles {
    private static boolean wasOnGround = true;

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        boolean ground = mc.player.isOnGround();
        if (wasOnGround && !ground && mc.player.getVelocity().y > 0.1 && ModuleManager.on("Jump Circles")) {
            World3D.jump(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        }
        wasOnGround = ground;
    }
}
