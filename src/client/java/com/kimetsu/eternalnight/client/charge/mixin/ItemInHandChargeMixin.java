package com.kimetsu.eternalnight.client.charge.mixin;

import com.kimetsu.eternalnight.client.charge.ChargeFirstPerson;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First-person hold pose of the main hand while a form key is held (see {@link ChargeFirstPerson}). */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandChargeMixin {

    @Unique
    private boolean kimetsu$chargePushed;

    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void kimetsu$chargeIn(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                  float swing, ItemStack stack, float equip, PoseStack pose,
                                  SubmitNodeCollector collector, int light, CallbackInfo ci) {
        kimetsu$chargePushed = hand == InteractionHand.MAIN_HAND && ChargeFirstPerson.push(player.getMainArm(), pose);
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void kimetsu$chargeOut(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                   float swing, ItemStack stack, float equip, PoseStack pose,
                                   SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (kimetsu$chargePushed) {
            kimetsu$chargePushed = false;
            pose.popPose();
        }
    }
}
