package com.kimetsu.eternalnight.client.camera.mixin;

import com.kimetsu.eternalnight.client.camera.CameraFade;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * When a wall pushes the third-person camera into the local player, draw the body
 * as a see-through ghost (vanilla's invisible-but-seen look) and skip the layers
 * (clothes, hair, sword), so the player never fills the screen.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class PlayerGhostMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void kimetsu$ghost(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        if (entity != Minecraft.getInstance().player || state.isInvisible) {
            return;
        }
        if (CameraFade.ghostPlayer(entity.getPosition(partialTick).add(0, entity.getBbHeight() * 0.6, 0))) {
            state.isInvisible = true;
            state.isInvisibleToPlayer = false;
        }
    }
}
