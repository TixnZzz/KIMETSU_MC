package com.kimetsu.eternalnight.client.anim.mixin;

import com.kimetsu.eternalnight.client.anim.PlayerAnimator;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs the animator again after PlayerModel's own additions, so it has the last word. */
@Mixin(PlayerModel.class)
public abstract class PlayerModelAnimMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void kimetsu$animate(AvatarRenderState state, CallbackInfo ci) {
        PlayerAnimator.apply((PlayerModel) (Object) this, state);
    }
}
