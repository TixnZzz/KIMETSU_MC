package com.kimetsu.eternalnight.client.mixin;

import com.kimetsu.eternalnight.client.CameraShake;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Inject(method = "bobHurt", at = @At("TAIL"))
    private void kimetsu$onBobHurt(PoseStack poseStack, float partialTick, CallbackInfo ci) {
        CameraShake.apply(poseStack, partialTick);
    }
}
