package dev.catalman.pulse.mixin;

import dev.catalman.pulse.HandSettings;
import dev.catalman.pulse.ModuleManager;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {

    // Custom Hand: position / size of the held item
    @Inject(method = "applyEquipOffset", at = @At("RETURN"))
    private void pulse$handOffset(MatrixStack matrices, Arm arm, float equipProgress, CallbackInfo ci) {
        if (!ModuleManager.on("Custom Hand")) return;
        float[] p = HandSettings.values();
        float side = arm == Arm.RIGHT ? 1f : -1f;
        matrices.translate(p[0] * side, p[1], p[2]);
        if (p[3] != 1f) matrices.scale(p[3], p[3], p[3]);
    }

    // Custom Hand: extra swing animation on top of the vanilla one
    @Inject(method = "applySwingOffset", at = @At("RETURN"))
    private void pulse$swing(MatrixStack matrices, Arm arm, float swingProgress, CallbackInfo ci) {
        if (!ModuleManager.on("Custom Hand") || HandSettings.swing == 0 || swingProgress <= 0f) return;
        float side = arm == Arm.RIGHT ? 1f : -1f;
        float s = (float) Math.sin(swingProgress * Math.PI);
        int style = HandSettings.swing;
        if (style == 1) { // slash: wide diagonal arc
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -30f * s));
            matrices.translate(-0.12f * side * s, 0.05f * s, 0f);
        } else if (style == 2) { // spin: full roll
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-360f * swingProgress));
        } else if (style == 3) { // poke: thrust forward
            matrices.translate(0f, 0f, -0.45f * s);
        }
    }
}
