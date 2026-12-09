package com.kimetsu.eternalnight.client.anim.mixin;

import com.kimetsu.eternalnight.client.anim.FirstPersonSlash;
import com.llamalad7.mixinextras.sugar.Local;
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
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * First-person sword combo cut (see {@link FirstPersonSlash}): while a cut
 * runs, the main hand drops the vanilla swing and the post-attack dip and
 * follows the cut instead.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandSlashMixin {

    @Unique
    private boolean kimetsu$slashPushed;

    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private float kimetsu$noSwing(float swing, @Local(argsOnly = true) InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND && FirstPersonSlash.active() ? 0.0F : swing;
    }

    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private float kimetsu$noDip(float equip, @Local(argsOnly = true) InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? equip * (1.0F - FirstPersonSlash.weight()) : equip;
    }

    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void kimetsu$slashIn(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                 float swing, ItemStack stack, float equip, PoseStack pose,
                                 SubmitNodeCollector collector, int light, CallbackInfo ci) {
        kimetsu$slashPushed = hand == InteractionHand.MAIN_HAND && FirstPersonSlash.push(player.getMainArm(), pose);
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void kimetsu$slashOut(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                  float swing, ItemStack stack, float equip, PoseStack pose,
                                  SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (kimetsu$slashPushed) {
            kimetsu$slashPushed = false;
            pose.popPose();
        }
    }
}
