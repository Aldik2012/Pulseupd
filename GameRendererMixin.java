package dev.catalman.pulse.mixin;

import dev.catalman.pulse.ModuleManager;
import dev.catalman.pulse.View;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    // Zoom: divide the field of view by the animated zoom factor
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void pulse$zoom(Camera camera, float tickProgress, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        float z = View.zoomFactor();
        if (z > 1.001f) cir.setReturnValue(cir.getReturnValue() / z);
    }

    // Aspect Ratio: stretch the picture horizontally
    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"), cancellable = true)
    private void pulse$aspect(float fov, CallbackInfoReturnable<Matrix4f> cir) {
        if (!ModuleManager.on("Aspect Ratio")) return;
        float k = View.aspect;
        if (Math.abs(k - 1f) < 0.01f) return;
        Matrix4f m = cir.getReturnValue();
        m.m00(m.m00() / k);
        cir.setReturnValue(m);
    }

    // No Hurt Cam: skip the camera tilt when taking damage
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void pulse$noHurtCam(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        if (ModuleManager.on("No Hurt Cam")) ci.cancel();
    }

    // No Totem Pop: skip the big floating totem animation
    @Inject(method = "showFloatingItem", at = @At("HEAD"), cancellable = true)
    private void pulse$noTotemPop(ItemStack stack, CallbackInfo ci) {
        if (ModuleManager.on("No Totem Pop")) ci.cancel();
    }
}
