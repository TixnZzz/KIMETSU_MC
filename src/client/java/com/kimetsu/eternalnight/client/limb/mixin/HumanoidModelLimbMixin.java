package com.kimetsu.eternalnight.client.limb.mixin;

import com.kimetsu.eternalnight.client.limb.LimbClient;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides a severed arm on every humanoid model drawn for a player: the body and
 * the armour layers. Models are shared, so arms hidden for one player are
 * shown again before the next one is posed.
 */
@Mixin(value = HumanoidModel.class, priority = 1500)
public abstract class HumanoidModelLimbMixin {

    @Unique
    private boolean kimetsu$hidRight;
    @Unique
    private boolean kimetsu$hidLeft;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("HEAD"))
    private void kimetsu$restoreArms(HumanoidRenderState state, CallbackInfo ci) {
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        if (kimetsu$hidRight) {
            model.rightArm.visible = true;
            kimetsu$hidRight = false;
        }
        if (kimetsu$hidLeft) {
            model.leftArm.visible = true;
            kimetsu$hidLeft = false;
        }
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void kimetsu$hideSevered(HumanoidRenderState state, CallbackInfo ci) {
        if (!(state instanceof AvatarRenderState avatar)) {
            return;
        }
        int mask = LimbClient.mask(avatar.id);
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        if ((mask & 1) != 0) {
            model.rightArm.visible = false;
            kimetsu$hidRight = true;
        }
        if ((mask & 2) != 0) {
            model.leftArm.visible = false;
            kimetsu$hidLeft = true;
        }
    }
}
