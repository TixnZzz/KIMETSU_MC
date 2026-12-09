package com.kimetsu.eternalnight.client.dash.mixin;

import com.kimetsu.eternalnight.client.dash.DashCamera;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Dash camera feel: FOV kick (world FOV only) and a lean, both views. */
@Mixin(GameRenderer.class)
public abstract class GameRendererDashMixin {

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void kimetsu$dashFov(Camera camera, float partialTick, boolean useFovSetting,
                                 CallbackInfoReturnable<Float> cir) {
        if (useFovSetting) {
            float mul = DashCamera.fov(partialTick, !camera.isDetached());
            if (mul != 1.0F) {
                cir.setReturnValue(cir.getReturnValueF() * mul);
            }
        }
    }

    @Inject(method = "bobHurt", at = @At("TAIL"))
    private void kimetsu$dashLean(PoseStack pose, float partialTick, CallbackInfo ci) {
        DashCamera.lean(pose, partialTick);
    }
}
