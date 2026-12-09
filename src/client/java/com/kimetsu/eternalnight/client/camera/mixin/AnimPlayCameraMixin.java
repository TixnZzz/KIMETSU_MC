package com.kimetsu.eternalnight.client.camera.mixin;

import com.kimetsu.eternalnight.client.anim.PlayerAnimator;
import com.kimetsu.eternalnight.client.camera.KimetsuCameraClient;

import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Listens to clip starts without editing the animation code: when the local
 * player's {@code skill.*} clip starts (server cast or {@code /kanim play}),
 * the matching camera profile plays.
 */
@Mixin(value = PlayerAnimator.class, remap = false)
public abstract class AnimPlayCameraMixin {

    @Inject(method = "play", at = @At("RETURN"))
    private static void kimetsu$camera(Entity entity, String clipName, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            KimetsuCameraClient.onClipPlayed(entity, clipName);
        }
    }
}
