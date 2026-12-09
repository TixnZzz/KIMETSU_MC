package com.kimetsu.eternalnight.client.guard;

import com.kimetsu.eternalnight.guard.GuardFxPayload;
import com.kimetsu.eternalnight.guard.GuardStatePayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.HumanoidArm;

/**
 * First-person guard: moves the main hand (and the sword in it) into the
 * guard before vanilla draws it. Turns happen about the hand, so the hand
 * stays where the eye expects it.
 *
 * <ul>
 *   <li>Sword: the blade rolls flat across the view, raised to the eyes,
 *       edge out (uke).</li>
 *   <li>Fist: the forearm comes up and across the face.</li>
 *   <li>Block: a short push back towards the camera. Perfect: a sharp
 *       outward snap (deflect) that settles back into the guard.</li>
 * </ul>
 */
public final class GuardFirstPerson {

    // Vanilla first-person hand origin (right hand), see ItemInHandRenderer.applyItemArmTransform.
    private static final float HAND_X = 0.56F;
    private static final float HAND_Y = -0.52F;
    private static final float HAND_Z = -0.72F;

    private GuardFirstPerson() {
    }

    /** @return true if a pose was pushed (the caller must pop it) */
    public static boolean push(AbstractClientPlayer player, HumanoidArm arm, float partialTick, PoseStack pose) {
        float now = (player.tickCount + partialTick) / 20.0F;
        float w = GuardAnimLayer.weight(player.getId(), now);
        if (w <= 0.0F) {
            return false;
        }
        int stance = GuardAnimLayer.shownStance(player.getId());
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float e = GuardAnimLayer.smooth(w);

        // Hit react: block = push in, perfect = outward snap. Both decay fast (ease-out).
        float hitT = GuardAnimLayer.sinceHit(player.getId(), now);
        boolean perfect = GuardAnimLayer.lastHitKind(player.getId()) == GuardFxPayload.PERFECT;
        float len = perfect ? 0.35F : 0.22F;
        float k = Math.min(1.0F, Math.max(0.0F, hitT / len));
        float kick = hitT >= 0.0F && hitT < len ? Math.min(1.0F, hitT / 0.03F) * (1.0F - k) * (1.0F - k) : 0.0F;

        pose.pushPose();
        if (stance == GuardStatePayload.SWORD) {
            // Hand up and in, then roll the blade flat across the view.
            pose.translate(-0.26F * side * e, 0.20F * e, 0.06F * e + (perfect ? 0.0F : 0.10F * kick));
            pivot(pose, side, () -> {
                pose.mulPose(Axis.ZP.rotationDegrees(62.0F * side * e + (perfect ? -28.0F * side * kick : 0.0F)));
                pose.mulPose(Axis.YP.rotationDegrees(-18.0F * side * e));
                pose.mulPose(Axis.XP.rotationDegrees(10.0F * e + (perfect ? -15.0F * kick : 0.0F)));
            });
        } else {
            // Forearm across the face.
            pose.translate(-0.30F * side * e, 0.34F * e, 0.10F * e + (perfect ? -0.08F * kick : 0.12F * kick));
            pivot(pose, side, () -> {
                pose.mulPose(Axis.ZP.rotationDegrees(70.0F * side * e + (perfect ? -20.0F * side * kick : 0.0F)));
                pose.mulPose(Axis.XP.rotationDegrees(25.0F * e));
            });
        }
        return true;
    }

    private static void pivot(PoseStack pose, float side, Runnable turn) {
        pose.translate(HAND_X * side, HAND_Y, HAND_Z);
        turn.run();
        pose.translate(-HAND_X * side, -HAND_Y, -HAND_Z);
    }
}
