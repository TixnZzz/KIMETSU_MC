package com.kimetsu.eternalnight.client.sheath.mixin;

import com.kimetsu.eternalnight.client.sheath.SheathClient;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First person: no blade in view while it is sheathed; the first swing brings it out. */
@Mixin(ItemInHandRenderer.class)
public abstract class FirstPersonSheathMixin {

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void kimetsu$sheathed(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                  float swing, ItemStack stack, float equip, PoseStack poseStack,
                                  SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (hand == InteractionHand.MAIN_HAND && !SheathClient.bladeInHand(player)) {
            ci.cancel();
        }
    }
}
