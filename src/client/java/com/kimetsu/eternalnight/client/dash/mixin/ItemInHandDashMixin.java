package com.kimetsu.eternalnight.client.dash.mixin;

import com.kimetsu.eternalnight.client.dash.DashFirstPerson;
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

/** First-person hand drag of the dash (see {@link DashFirstPerson}). */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandDashMixin {

    @Unique
    private boolean kimetsu$dashPushed;

    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void kimetsu$dashIn(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                float swing, ItemStack stack, float equip, PoseStack pose,
                                SubmitNodeCollector collector, int light, CallbackInfo ci) {
        kimetsu$dashPushed = false;
        if (hand != InteractionHand.MAIN_HAND) {
            return;
        }
        HumanoidArm arm = player.getMainArm();
        kimetsu$dashPushed = DashFirstPerson.push(player, arm, partialTick, pose);
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void kimetsu$dashOut(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                 float swing, ItemStack stack, float equip, PoseStack pose,
                                 SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (kimetsu$dashPushed) {
            kimetsu$dashPushed = false;
            pose.popPose();
        }
    }
}
