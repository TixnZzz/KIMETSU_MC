package com.kimetsu.eternalnight.client.guard.mixin;

import com.kimetsu.eternalnight.client.guard.GuardFirstPerson;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First-person guard pose of the main hand (see {@link GuardFirstPerson}). */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandGuardMixin {

    @Unique
    private boolean kimetsu$guardPushed;

    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void kimetsu$guardIn(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                 float swing, ItemStack stack, float equip, PoseStack pose,
                                 SubmitNodeCollector collector, int light, CallbackInfo ci) {
        kimetsu$guardPushed = false;
        if (hand != InteractionHand.MAIN_HAND) {
            return;
        }
        HumanoidArm arm = player.getMainArm();
        kimetsu$guardPushed = GuardFirstPerson.push(player, arm, partialTick, pose);
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void kimetsu$guardOut(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                  float swing, ItemStack stack, float equip, PoseStack pose,
                                  SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (kimetsu$guardPushed) {
            kimetsu$guardPushed = false;
            pose.popPose();
        }
    }
}
