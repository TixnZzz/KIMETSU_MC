package com.kimetsu.eternalnight.client.dash;

import com.kimetsu.eternalnight.dash.DashFxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.HumanoidArm;

/**
 * First-person hand during the local dash: the hand (blade or fist) drops a
 * little and drags against the move, then catches up with a small overshoot.
 * Turns are about the vanilla hand origin so the hand stays where the eye expects it.
 */
public final class DashFirstPerson {

    private static final float HAND_X = 0.56F;
    private static final float HAND_Y = -0.52F;
    private static final float HAND_Z = -0.72F;
    private static final float LENGTH = 0.42F;

    private DashFirstPerson() {
    }

    /** @return true if a pose was pushed (the caller must pop it) */
    public static boolean push(AbstractClientPlayer player, HumanoidArm arm, float partialTick, PoseStack pose) {
        float t = DashClient.sinceStart(partialTick);
        if (t < 0.0F || t >= LENGTH) {
            return false;
        }
        // Drag in 0.05 s, then settle back with an ease-out and a small overshoot.
        float e;
        if (t < 0.05F) {
            e = t / 0.05F;
        } else {
            float k = (t - 0.05F) / (LENGTH - 0.05F);
            e = (1.0F - k) * (1.0F - k) - 0.12F * (float) Math.sin(k * Math.PI) * k;
        }
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        int dir = DashClient.lastDir();
        float lateral = dir == DashFxPayload.LEFT ? 0.10F : dir == DashFxPayload.RIGHT ? -0.10F : 0.0F;
        float back = dir == DashFxPayload.BACK ? -0.08F : 0.10F;
        float roll = dir == DashFxPayload.LEFT ? 8.0F : dir == DashFxPayload.RIGHT ? -8.0F : 4.0F * side;

        pose.pushPose();
        pose.translate(lateral * e, -0.10F * e, back * e);
        pose.translate(HAND_X * side, HAND_Y, HAND_Z);
        pose.mulPose(Axis.XP.rotationDegrees(-14.0F * e));
        pose.mulPose(Axis.ZP.rotationDegrees(roll * e));
        pose.translate(-HAND_X * side, -HAND_Y, -HAND_Z);
        return true;
    }
}
