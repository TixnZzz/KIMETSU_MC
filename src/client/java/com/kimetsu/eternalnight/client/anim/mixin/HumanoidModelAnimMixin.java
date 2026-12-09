package com.kimetsu.eternalnight.client.anim.mixin;

import com.kimetsu.eternalnight.client.anim.PlayerAnimator;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hands the pose to {@link PlayerAnimator} after vanilla posed a player-like
 * humanoid. Runs for the player model and its armour models alike, so armour
 * follows the animation.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelAnimMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void kimetsu$animate(HumanoidRenderState state, CallbackInfo ci) {
        if (state instanceof AvatarRenderState avatar) {
            PlayerAnimator.apply((HumanoidModel<?>) (Object) this, avatar);
        }
    }
}
