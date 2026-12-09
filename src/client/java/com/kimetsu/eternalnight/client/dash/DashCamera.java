package com.kimetsu.eternalnight.client.dash;

import com.kimetsu.eternalnight.dash.DashFxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;

/**
 * Camera feel of the local dash, first and third person:
 * a short FOV kick (speed), a lean into the direction (roll for side dashes,
 * a small dip forward / lift back). First person gets the stronger curve;
 * third person stays calm so the pose is what you read.
 */
public final class DashCamera {

    private static final float LENGTH = 0.45F;
    private static final float RISE = 0.06F;

    private DashCamera() {
    }

    /** 0..1 envelope: fast rise, slow ease-out. */
    private static float envelope(float partialTick) {
        float t = DashClient.sinceStart(partialTick);
        if (t < 0.0F || t >= LENGTH) {
            return 0.0F;
        }
        if (t < RISE) {
            float k = t / RISE;
            return k * k * (3.0F - 2.0F * k);
        }
        float k = 1.0F - (t - RISE) / (LENGTH - RISE);
        return k * k;
    }

    /** FOV multiplier (1 = none). */
    public static float fov(float partialTick, boolean firstPerson) {
        float e = envelope(partialTick);
        if (e <= 0.0F) {
            return 1.0F;
        }
        float amp = firstPerson ? 0.075F : 0.045F;
        if (DashClient.lastDir() == DashFxPayload.BACK) {
            amp *= 0.5F;
        }
        return 1.0F + amp * e;
    }

    /** Lean applied after vanilla hurt bob (GameRenderer.bobHurt TAIL). */
    public static void lean(PoseStack pose, float partialTick) {
        float e = envelope(partialTick);
        if (e <= 0.0F) {
            return;
        }
        boolean firstPerson = Minecraft.getInstance().options.getCameraType().isFirstPerson();
        float scale = firstPerson ? 1.0F : 0.55F;
        switch (DashClient.lastDir()) {
            case DashFxPayload.LEFT -> pose.mulPose(Axis.ZP.rotationDegrees(-3.5F * e * scale));
            case DashFxPayload.RIGHT -> pose.mulPose(Axis.ZP.rotationDegrees(3.5F * e * scale));
            case DashFxPayload.BACK -> pose.mulPose(Axis.XP.rotationDegrees(-1.4F * e * scale));
            default -> pose.mulPose(Axis.XP.rotationDegrees(1.2F * e * scale));
        }
    }
}
