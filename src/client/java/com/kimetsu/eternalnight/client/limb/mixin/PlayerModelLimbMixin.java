package com.kimetsu.eternalnight.client.limb.mixin;

import com.kimetsu.eternalnight.client.limb.LimbClient;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the sleeve of a severed arm. PlayerModel sets sleeve visibility itself
 * every frame (after the arm itself is handled in {@link HumanoidModelLimbMixin}).
 */
@Mixin(value = PlayerModel.class, priority = 1500)
public abstract class PlayerModelLimbMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void kimetsu$hideSeveredSleeves(AvatarRenderState state, CallbackInfo ci) {
        int mask = LimbClient.mask(state.id);
        PlayerModel model = (PlayerModel) (Object) this;
        if ((mask & 1) != 0) {
            model.rightSleeve.visible = false;
        }
        if ((mask & 2) != 0) {
            model.leftSleeve.visible = false;
        }
    }
}
