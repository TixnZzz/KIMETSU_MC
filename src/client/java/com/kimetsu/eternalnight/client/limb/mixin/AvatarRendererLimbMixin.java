package com.kimetsu.eternalnight.client.limb.mixin;

import com.kimetsu.eternalnight.client.limb.LimbClient;

import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A severed arm holds nothing: hide the item drawn in that hand. */
@Mixin(value = AvatarRenderer.class, priority = 1500)
public abstract class AvatarRendererLimbMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"))
    private void kimetsu$hideSeveredHandItem(Avatar entity, AvatarRenderState state, float partialTick,
                                             CallbackInfo ci) {
        int mask = LimbClient.mask(state.id);
        if ((mask & 1) != 0) {
            state.rightHandItem.clear();
        }
        if ((mask & 2) != 0) {
            state.leftHandItem.clear();
        }
    }
}
