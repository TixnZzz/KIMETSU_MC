package com.kimetsu.eternalnight.client.anim.mixin;

import com.kimetsu.eternalnight.client.anim.PlayerAnimator;

import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While a player reads the book both hands hold it: hide the held items. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererAnimMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"))
    private void kimetsu$hideItemsWhileReading(Avatar entity, AvatarRenderState state, float partialTick,
                                               CallbackInfo ci) {
        if (PlayerAnimator.bookOpen(state.id, state.ageInTicks / 20.0F) >= 0.0F) {
            state.rightHandItem.clear();
            state.leftHandItem.clear();
        }
    }
}
