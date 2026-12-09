package com.kimetsu.eternalnight.client.anim.mixin;

import com.kimetsu.eternalnight.client.anim.PlayerAnimator;
import com.kimetsu.eternalnight.client.anim.SlashVfx;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;

import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A wrist for Minecraft: turns the held item about the hand by the animator's
 * {@code right_wrist} / {@code left_wrist} bone. The rotation is given in the
 * arm's own space; vanilla has already turned the item frame by
 * Rx(-90) Ry(180) and moved it to the hand, so the arm-space rotation is
 * applied conjugated: Q^-1 W Q.
 */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerAnimMixin {

    @Unique
    private static final Quaternionf KIMETSU$Q = new Quaternionf().rotationX((float) Math.toRadians(-90.0))
            .rotateY((float) Math.toRadians(180.0));
    @Unique
    private static final Quaternionf KIMETSU$Q_INV = new Quaternionf(KIMETSU$Q).conjugate();
    @Unique
    private static final Quaternionf KIMETSU$TMP = new Quaternionf();

    @Inject(method = "submitArmWithItem(Lnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;"
            + "Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/entity/HumanoidArm;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit("
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void kimetsu$wrist(ArmedEntityRenderState state, ItemStackRenderState item, HumanoidArm arm,
                               PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (!(state instanceof AvatarRenderState avatar)) {
            return;
        }
        float[] w = PlayerAnimator.wrists(avatar.id);
        int o = arm == HumanoidArm.RIGHT ? 0 : 3;
        if (w[o] != 0.0F || w[o + 1] != 0.0F || w[o + 2] != 0.0F) {
            KIMETSU$TMP.set(KIMETSU$Q_INV).mul(new Quaternionf().rotationZYX(w[o + 2], w[o + 1], w[o]))
                    .mul(KIMETSU$Q);
            // Pivot = where the arm's axis crosses the grip, not the item origin (vanilla
            // puts the origin 1 px sideways, 2 px toward the tip and 2 px past the grip),
            // so the turned sword stays in the fist instead of swinging out of it.
            float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
            float gx = -side / 16.0F;
            float gy = -2.0F / 16.0F;
            float gz = 2.0F / 16.0F;
            poseStack.translate(gx, gy, gz);
            poseStack.mulPose(KIMETSU$TMP);
            poseStack.translate(-gx, -gy, -gz);
        }
        if (arm == avatar.mainArm && SlashVfx.recording(avatar.id)) {
            // A point on the blade's centre line near the tip, for the slash trail.
            float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
            Vector3f tip = poseStack.last().pose().transformPosition(-side / 16.0F, KIMETSU$TIP, 2.0F / 16.0F,
                    new Vector3f());
            Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            SlashVfx.sample(avatar.id, cam.x + tip.x, cam.y + tip.y, cam.z + tip.z);
        }
    }

    /** Distance from the grip to the trail point along the blade, in item-frame blocks. */
    @Unique
    private static final float KIMETSU$TIP = 1.0F;
}
