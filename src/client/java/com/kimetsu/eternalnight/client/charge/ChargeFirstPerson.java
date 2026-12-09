package com.kimetsu.eternalnight.client.charge;

import com.kimetsu.eternalnight.ability.water.DeadCalm;
import com.kimetsu.eternalnight.charge.ChargeRules;
import com.kimetsu.eternalnight.charge.ChargeSpec;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.Util;
import net.minecraft.world.entity.HumanoidArm;

/**
 * First-person hold pose (the third-person one is {@code ChargeAnimLayer}).
 * Turns happen about the hand so the sword pivots in the fist.
 *
 * <ul>
 *   <li>Any form: the blade is drawn back to the right, tip raised, edge
 *       forward, the chest breathing under it: ready to cut.</li>
 *   <li>Dead Calm: the blade comes to the centre and stands straight up,
 *       still. As the charge grows the hand trembles a little; at full power
 *       it is steady again.</li>
 * </ul>
 * On release the hand eases back over {@link #OUT_MS} while the cut plays.
 */
public final class ChargeFirstPerson {

    private static final float HAND_X = 0.56F;
    private static final float HAND_Y = -0.52F;
    private static final float HAND_Z = -0.72F;

    private static final float IN_MS = 110.0F;
    private static final float OUT_MS = 140.0F;

    private static int shownForm;
    private static long changedAt;
    private static boolean wasHolding;
    private static float weightAtChange;

    private ChargeFirstPerson() {
    }

    private static float weight(long ms) {
        int form = ChargeClient.localForm();
        boolean holding = form != 0;
        if (holding != wasHolding) {
            weightAtChange = currentWeight(ms);
            wasHolding = holding;
            changedAt = ms;
        }
        if (holding) {
            shownForm = form;
        }
        return currentWeight(ms);
    }

    private static float currentWeight(long ms) {
        float t = ms - changedAt;
        if (wasHolding) {
            return Math.min(1.0F, weightAtChange + t / IN_MS);
        }
        return Math.max(0.0F, weightAtChange - t / OUT_MS);
    }

    /** @return true if a pose was pushed (the caller pops it) */
    public static boolean push(HumanoidArm arm, PoseStack pose) {
        long ms = Util.getMillis();
        float w = weight(ms);
        if (w <= 0.0F || shownForm == 0) {
            return false;
        }
        float e = w * w * (3.0F - 2.0F * w);
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float breath = (float) Math.sin(ms / 420.0D);

        pose.pushPose();
        if (shownForm == DeadCalm.FORM) {
            ChargeSpec spec = ChargeRules.spec(DeadCalm.FORM);
            double held = Math.max(0.0D, ChargeClient.localHeld());
            float power = spec == null ? 0.0F : (float) spec.power(held);
            // Building up: a fine tremble that settles once the calm is full.
            float shake = power < 1.0F ? power * 0.006F : 0.0F;
            float jx = (float) Math.sin(ms / 23.0D) * shake;
            float jy = (float) Math.cos(ms / 29.0D) * shake;
            pose.translate((-0.50F * side + jx) * e, (0.12F + 0.006F * breath + jy) * e, 0.0F);
            pivot(pose, side, () -> {
                pose.mulPose(Axis.XP.rotationDegrees(34.0F * e)); // blade straight up
                pose.mulPose(Axis.YP.rotationDegrees(-8.0F * side * e));
            });
        } else {
            pose.translate(-0.04F * side * e, (0.02F + 0.008F * breath) * e, 0.05F * e);
            pivot(pose, side, () -> {
                pose.mulPose(Axis.XP.rotationDegrees((12.0F + 1.2F * breath) * e)); // tip up
                pose.mulPose(Axis.YP.rotationDegrees(-10.0F * side * e));            // across the body
                pose.mulPose(Axis.ZP.rotationDegrees(-8.0F * side * e));             // edge forward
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
