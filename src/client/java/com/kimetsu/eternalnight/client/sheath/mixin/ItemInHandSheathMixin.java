package com.kimetsu.eternalnight.client.sheath.mixin;

import com.kimetsu.eternalnight.client.sheath.SheathClient;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Third person: a sheathed blade is in the saya (SheathLayer), not in the hand. */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandSheathMixin {

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void kimetsu$sheathed(ArmedEntityRenderState state, ItemStackRenderState item, HumanoidArm arm,
                                  PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (!(state instanceof AvatarRenderState avatar) || arm != avatar.mainArm) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Entity entity = mc.level == null ? null : mc.level.getEntity(avatar.id);
        if (entity != null && !SheathClient.bladeInHand(entity)) {
            ci.cancel();
        }
    }
}
