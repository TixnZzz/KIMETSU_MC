package com.kimetsu.eternalnight.client.camera.mixin;

import com.kimetsu.eternalnight.client.camera.SkillCamera;
import com.kimetsu.eternalnight.client.camera.ThirdPersonCrosshair;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Skill FOV curve, world FOV only and only while the camera is in third person. */
@Mixin(GameRenderer.class)
public abstract class GameRendererFovMixin {

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void kimetsu$skillFov(Camera camera, float partialTick, boolean useFovSetting,
                                  CallbackInfoReturnable<Float> cir) {
        if (!useFovSetting) {
            return;
        }
        if (camera.isDetached() && SkillCamera.isActive()) {
            cir.setReturnValue(cir.getReturnValueF() * SkillCamera.fov(partialTick));
        }
        ThirdPersonCrosshair.worldFov(cir.getReturnValueF());
    }
}
